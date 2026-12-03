package com.example.download

import android.content.Context
import com.example.data.DownloadRepository
import com.example.data.DownloadSegmentEntity
import com.example.data.DownloadTaskEntity
import com.example.ui.model.DownloadSourceType
import com.example.ui.model.DownloadStatus
import com.example.ui.model.PendingHttpPrompt
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.URLDecoder
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody

/**
 * Multi-segment HTTP/HTTPS downloader with:
 * - Automatic AIA intermediate certificate chain resolution + user-approved SSL pinning
 * - HTTPS -> HTTP unsafe redirect detection with interactive confirmation
 * - HTTP Basic & Digest authentication prompt support
 * - Server capability probing (HEAD -> Range: bytes=0-0 -> plain GET fallback)
 * - Automatic .torrent URL detection & handoff
 * - Transient error retries, single-connection fallback on range throttling, & work-stealing
 */
class HttpDownloadRunner(
  private val context: Context,
  private val repository: DownloadRepository,
  private val rateLimiter: TokenBucketRateLimiter,
  private val overridesProvider: (taskId: String) -> HttpTaskOverrides,
  private val onTaskProgress: (taskId: String, downloadedBytes: Long, totalBytes: Long, speedBps: Long, note: String?) -> Unit,
  private val onTaskCompleted: suspend (taskId: String, totalBytes: Long, exportedUri: String?) -> Unit,
  private val onTaskFailed: suspend (taskId: String, errorMessage: String) -> Unit,
  private val onPromptRequired: suspend (PendingHttpPrompt) -> Unit,
  private val onHandoffToTorrent: suspend (taskId: String, torrentBytes: ByteArray, fileName: String) -> Unit,
) {
  companion object {
    private const val MIN_STEAL_REMAINING_BYTES = 262_144L // 256 KB minimum tail to split
    private const val MIN_SEGMENT_SIZE_BYTES = 524_288L // 512 KB minimum for multi-segment
    private const val MAX_TORRENT_BYTES = 16L * 1024L * 1024L // 16 MB max .torrent payload
    private const val BUFFER_SIZE = 32_768
    private const val MAX_TRANSIENT_RETRIES = 3
    private const val USER_AGENT =
      "Mozilla/5.0 (Android 14; Mobile; rv:128.0) Gecko/128.0 Firefox/128.0"
  }

  private val securityHelper = HttpSecurityHelper()
  private val httpClient: OkHttpClient = securityHelper.createBaseClient()

  private class MutableSegment(
    val index: Int,
    val startByte: Long,
    initialDownloaded: Long,
    initialEndByte: Long,
  ) {
    val downloaded = AtomicLong(initialDownloaded.coerceAtLeast(0L))
    val endByte = AtomicLong(initialEndByte)
    val completed = AtomicBoolean(false)
    @Volatile var job: Job? = null
    @Volatile var activeCall: Call? = null

    fun currentOffset(): Long = startByte + downloaded.get()

    fun remainingBytes(): Long {
      if (completed.get()) return 0L
      val end = endByte.get()
      if (end < 0L) return 0L
      return (end - currentOffset() + 1L).coerceAtLeast(0L)
    }
  }

  private class RunningHttpJob(
    val scope: CoroutineScope,
    val speedMeter: RollingSpeedMeter,
    val segments: MutableList<MutableSegment>,
    val segmentLock: Any,
    @Volatile var probeCall: Call? = null,
  )

  private val runningTasks = mutableMapOf<String, RunningHttpJob>()
  private val tasksLock = Any()

  fun isRunning(taskId: String): Boolean = synchronized(tasksLock) { runningTasks.containsKey(taskId) }

  fun getSpeedBps(taskId: String): Long =
    synchronized(tasksLock) { runningTasks[taskId]?.speedMeter?.currentBytesPerSec() ?: 0L }

  fun start(task: DownloadTaskEntity, rootScope: CoroutineScope) {
    synchronized(tasksLock) {
      if (runningTasks.containsKey(task.id)) return
      val taskScope = CoroutineScope(rootScope.coroutineContext + SupervisorJob() + Dispatchers.IO)
      val jobHolder = RunningHttpJob(taskScope, RollingSpeedMeter(), mutableListOf(), Any())
      runningTasks[task.id] = jobHolder

      taskScope.launch {
        try {
          runDownloadLoop(task, jobHolder)
        } catch (_: CancellationException) {
          withContext(NonCancellable) {
            runCatching { persistSegmentsSnapshot(task.id, jobHolder) }
          }
        } catch (auth: HttpAuthRequiredException) {
          withContext(NonCancellable) {
            runCatching { persistSegmentsSnapshot(task.id, jobHolder) }
            runCatching {
              onPromptRequired(
                PendingHttpPrompt.AuthRequired(
                  taskId = task.id,
                  fileName = task.fileName,
                  sourceUrl = task.sourceUrl,
                  wasForceStarted = task.forceStarted,
                  host = auth.host,
                  realm = auth.realm,
                  isProxy = auth.isProxy,
                  wrongCredentials = auth.wrongCredentials,
                  previousUsername = auth.previousUsername,
                )
              )
            }
          }
        } catch (ssl: UntrustedSslException) {
          withContext(NonCancellable) {
            runCatching { persistSegmentsSnapshot(task.id, jobHolder) }
            runCatching {
              onPromptRequired(
                PendingHttpPrompt.UntrustedSsl(
                  taskId = task.id,
                  fileName = task.fileName,
                  sourceUrl = task.sourceUrl,
                  wasForceStarted = task.forceStarted,
                  host = ssl.host,
                  targetUrl = ssl.url,
                  reason = ssl.reason,
                  certSha256 = ssl.certSha256,
                  certSubject = ssl.certSubject,
                  certIssuer = ssl.certIssuer,
                )
              )
            }
          }
        } catch (redir: InsecureRedirectException) {
          withContext(NonCancellable) {
            runCatching { persistSegmentsSnapshot(task.id, jobHolder) }
            runCatching {
              onPromptRequired(
                PendingHttpPrompt.InsecureRedirect(
                  taskId = task.id,
                  fileName = task.fileName,
                  sourceUrl = task.sourceUrl,
                  wasForceStarted = task.forceStarted,
                  fromUrl = redir.fromUrl,
                  toUrl = redir.toUrl,
                  targetHost = redir.targetHost,
                )
              )
            }
          }
        } catch (t: Throwable) {
          withContext(NonCancellable) {
            runCatching { persistSegmentsSnapshot(task.id, jobHolder) }
            runCatching { onTaskFailed(task.id, formatFailureMessage(t)) }
          }
        } finally {
          cancelAllCalls(jobHolder)
          synchronized(tasksLock) {
            if (runningTasks[task.id] === jobHolder) {
              runningTasks.remove(task.id)
            }
          }
          taskScope.cancel()
        }
      }
    }
  }

  fun cancel(taskId: String) {
    val jobHolder = synchronized(tasksLock) { runningTasks.remove(taskId) } ?: return
    cancelAllCalls(jobHolder)
    jobHolder.scope.cancel()
  }

  fun cancelAll() {
    val holders =
      synchronized(tasksLock) {
        val copy = runningTasks.values.toList()
        runningTasks.clear()
        copy
      }
    holders.forEach { holder ->
      cancelAllCalls(holder)
      holder.scope.cancel()
    }
  }

  private fun cancelAllCalls(holder: RunningHttpJob) {
    runCatching { holder.probeCall?.cancel() }
    holder.probeCall = null
    synchronized(holder.segmentLock) {
      holder.segments.forEach { seg ->
        runCatching { seg.activeCall?.cancel() }
        seg.job?.cancel()
      }
    }
  }

  private suspend fun runDownloadLoop(initialTask: DownloadTaskEntity, holder: RunningHttpJob) {
    var task = initialTask
    onTaskProgress(task.id, task.downloadedBytes, task.totalBytes, 0L, null)
    val overrides = overridesProvider(task.id)

    val probe = probeRemoteResource(task.sourceUrl.replace(" ", "%20"), overrides, holder)

    // Detect if HTTP URL actually served a .torrent file
    if (probe.isTorrentPayload && probe.torrentBytes != null) {
      onHandoffToTorrent(task.id, probe.torrentBytes, probe.fileName ?: task.fileName)
      return
    }

    val resolvedName = probe.fileName?.takeIf { it.isNotBlank() } ?: task.fileName
    val resolvedTotal = if (probe.totalBytes > 0L) probe.totalBytes else task.totalBytes
    val resolvedHost = probe.finalHost ?: task.sourceHost
    var acceptRanges = probe.acceptRanges && resolvedTotal > 0L

    // Validate resume compatibility with ETag / Last-Modified / TotalBytes
    val existingSegments = repository.getSegments(task.id)
    val partFile = DownloadStorageHelper.partFileForTask(context, task.id, resolvedName)
    val canResumeExisting =
      existingSegments.isNotEmpty() &&
        partFile.exists() &&
        (task.totalBytes <= 0L || task.totalBytes == resolvedTotal) &&
        (task.eTag == null || probe.eTag == null || task.eTag == probe.eTag) &&
        acceptRanges

    if (!canResumeExisting) {
      DownloadStorageHelper.taskStagingDir(context, task.id).listFiles()?.forEach { it.delete() }
    }

    val desiredSegments =
      if (acceptRanges && resolvedTotal >= MIN_SEGMENT_SIZE_BYTES) {
        task.segments.coerceIn(1, 32)
      } else {
        1
      }

    val mutableSegments: List<MutableSegment> =
      if (canResumeExisting) {
        existingSegments.map { e ->
          val seg = MutableSegment(e.segmentIndex, e.startByte, e.downloadedBytes, e.endByte)
          if (e.completed || seg.currentOffset() > seg.endByte.get()) {
            seg.completed.set(true)
          }
          seg
        }
      } else if (acceptRanges && resolvedTotal > 0L && desiredSegments > 1) {
        val chunkSize = resolvedTotal / desiredSegments
        (0 until desiredSegments).map { idx ->
          val start = idx * chunkSize
          val end = if (idx == desiredSegments - 1) resolvedTotal - 1L else ((idx + 1) * chunkSize) - 1L
          MutableSegment(idx, start, 0L, end)
        }
      } else {
        val end = if (resolvedTotal > 0L) resolvedTotal - 1L else -1L
        listOf(MutableSegment(0, 0L, 0L, end))
      }

    task =
      task.copy(
        fileName = resolvedName,
        sourceHost = resolvedHost,
        totalBytes = resolvedTotal,
        acceptRanges = acceptRanges,
        eTag = probe.eTag,
        lastModified = probe.lastModified,
        status = DownloadStatus.DOWNLOADING,
        statusNote = null,
      )
    repository.upsertTask(task)

    synchronized(holder.segmentLock) {
      holder.segments.clear()
      holder.segments.addAll(mutableSegments)
    }
    persistSegmentsSnapshot(task.id, holder)

    partFile.parentFile?.mkdirs()
    val raf = RandomAccessFile(partFile, "rw")
    if (resolvedTotal > 0L && raf.length() < resolvedTotal) {
      raf.setLength(resolvedTotal)
    }
    val channel = raf.channel

    val nextSegmentIdx = AtomicInteger((mutableSegments.maxOfOrNull { it.index } ?: 0) + 1)
    val fatalError = AtomicBoolean(false)
    val fatalThrowable = AtomicReference<Throwable?>(null)
    var forceSingleStreamFallback = false

    try {
      fun launchSegment(seg: MutableSegment, allowRanges: Boolean, allowWorkSteal: Boolean) {
        if (!holder.scope.isActive || fatalError.get() || seg.completed.get()) return
        seg.job =
          holder.scope.launch {
            try {
              executeSegmentTransfer(
                taskUrl = probe.finalUrl,
                seg = seg,
                acceptRanges = allowRanges,
                channel = channel,
                holder = holder,
                overrides = overrides,
                isMultiSegment = allowWorkSteal,
              )
              if (seg.completed.get() && allowRanges && allowWorkSteal && !fatalError.get()) {
                tryStealRemainingTail(
                  holder = holder,
                  nextSegmentIdx = nextSegmentIdx,
                  launchNew = { stolen -> launchSegment(stolen, allowRanges = true, allowWorkSteal = true) },
                )
              }
            } catch (ce: CancellationException) {
              throw ce
            } catch (t: Throwable) {
              if (!fatalError.getAndSet(true)) {
                fatalThrowable.set(t)
              }
              cancelAllCalls(holder)
            }
          }
      }

      synchronized(holder.segmentLock) {
        holder.segments
          .filter { !it.completed.get() }
          .forEach { launchSegment(it, allowRanges = acceptRanges, allowWorkSteal = desiredSegments > 1) }
      }

      // Progress + persistence monitor loop until all segments complete or fail/cancel
      while (holder.scope.isActive && !fatalError.get()) {
        val allDone: Boolean
        val sumDownloaded: Long
        synchronized(holder.segmentLock) {
          allDone = holder.segments.isNotEmpty() && holder.segments.all { it.completed.get() }
          sumDownloaded = holder.segments.sumOf { it.downloaded.get() }
        }
        val effectiveTotal = if (resolvedTotal > 0L) resolvedTotal else sumDownloaded
        val speed = holder.speedMeter.currentBytesPerSec()
        onTaskProgress(task.id, sumDownloaded, effectiveTotal, speed, null)
        persistProgressAndSegments(task.id, sumDownloaded, effectiveTotal, holder)

        if (allDone) break
        delay(450L)
      }

      val err = fatalThrowable.get()
      if (fatalError.get() && err is MultiSegmentRejectedException && desiredSegments > 1) {
        // Server throttled/rejected parallel Range connections: gracefully fall back to 1 clean stream
        forceSingleStreamFallback = true
        cancelAllCalls(holder)
        fatalError.set(false)
        fatalThrowable.set(null)
        acceptRanges = false
        val end = if (resolvedTotal > 0L) resolvedTotal - 1L else -1L
        val singleSeg = MutableSegment(0, 0L, 0L, end)
        synchronized(holder.segmentLock) {
          holder.segments.clear()
          holder.segments.add(singleSeg)
        }
        if (resolvedTotal > 0L) raf.setLength(resolvedTotal) else raf.setLength(0L)
        launchSegment(singleSeg, allowRanges = false, allowWorkSteal = false)

        while (holder.scope.isActive && !fatalError.get()) {
          val allDone: Boolean
          val sumDownloaded: Long
          synchronized(holder.segmentLock) {
            allDone = holder.segments.isNotEmpty() && holder.segments.all { it.completed.get() }
            sumDownloaded = holder.segments.sumOf { it.downloaded.get() }
          }
          val effectiveTotal = if (resolvedTotal > 0L) resolvedTotal else sumDownloaded
          val speed = holder.speedMeter.currentBytesPerSec()
          onTaskProgress(task.id, sumDownloaded, effectiveTotal, speed, null)
          persistProgressAndSegments(task.id, sumDownloaded, effectiveTotal, holder)
          if (allDone) break
          delay(450L)
        }
      }

      if (fatalError.get()) {
        val finalErr = fatalThrowable.get()
        if (
          finalErr is HttpAuthRequiredException ||
            finalErr is UntrustedSslException ||
            finalErr is InsecureRedirectException
        ) {
          throw finalErr
        }
        persistSegmentsSnapshot(task.id, holder)
        onTaskFailed(task.id, formatFailureMessage(finalErr))
        return
      }

      channel.force(true)
      channel.close()
      raf.close()

      val finalTotal = if (resolvedTotal > 0L) resolvedTotal else partFile.length()
      val safeFinalName = DownloadStorageHelper.sanitizeFileName(resolvedName)
      val tempFinal = File(partFile.parentFile, safeFinalName)
      if (tempFinal.exists()) tempFinal.delete()
      if (!partFile.renameTo(tempFinal)) {
        partFile.copyTo(tempFinal, overwrite = true)
        partFile.delete()
      }

      val latestTask = repository.getTask(task.id) ?: task
      val exportedUri =
        DownloadStorageHelper.exportCompletedFile(
          context = context,
          sourceFile = tempFinal,
          relativeSubPath = resolvedName,
          savePathDisplay = latestTask.savePath,
          saveTreeUri = latestTask.saveTreeUri,
        )
      // Remove internal staging copy after exporting to public Downloads / SAF tree
      if (exportedUri != null) {
        tempFinal.delete()
      }
      onTaskCompleted(task.id, finalTotal, exportedUri)
    } finally {
      runCatching { channel.close() }
      runCatching { raf.close() }
    }
  }

  /**
   * Dynamic Connection Work-Stealing:
   * Called the instant any segment finishes its range and closes its HTTP socket.
   * Locates the active segment with the most remaining bytes (>= 256 KB),
   * shrinks its ceiling in half atomically, and launches a brand-new HTTP Range
   * worker for the stolen second half.
   */
  private fun tryStealRemainingTail(
    holder: RunningHttpJob,
    nextSegmentIdx: AtomicInteger,
    launchNew: (MutableSegment) -> Unit,
  ) {
    val spawned: MutableSegment? =
      synchronized(holder.segmentLock) {
        val candidate =
          holder.segments
            .filter { !it.completed.get() }
            .maxByOrNull { it.remainingBytes() }
            ?: return@synchronized null

        val currentPos = candidate.currentOffset()
        val oldEnd = candidate.endByte.get()
        val remaining = oldEnd - currentPos + 1L
        if (remaining < MIN_STEAL_REMAINING_BYTES) return@synchronized null

        // Align split boundary to 4 KB to keep disk writes clean
        val rawMid = currentPos + (remaining / 2L)
        val splitPoint = (rawMid and 0xFFFL.inv()).coerceIn(currentPos + 65_536L, oldEnd - 65_536L)
        if (splitPoint <= currentPos || splitPoint > oldEnd) return@synchronized null

        // Atomically pull down candidate's upper bound so candidate exits cleanly at splitPoint - 1
        candidate.endByte.set(splitPoint - 1L)
        if (candidate.currentOffset() >= splitPoint) {
          // Race edge: candidate just crossed splitPoint while reading; revert cleanly
          candidate.endByte.set(oldEnd)
          return@synchronized null
        }

        val stolen =
          MutableSegment(
            index = nextSegmentIdx.getAndIncrement(),
            startByte = splitPoint,
            initialDownloaded = 0L,
            initialEndByte = oldEnd,
          )
        holder.segments.add(stolen)
        stolen
      }

    if (spawned != null) {
      launchNew(spawned)
    }
  }

  private suspend fun executeSegmentTransfer(
    taskUrl: String,
    seg: MutableSegment,
    acceptRanges: Boolean,
    channel: FileChannel,
    holder: RunningHttpJob,
    overrides: HttpTaskOverrides,
    isMultiSegment: Boolean,
  ) {
    var attempt = 0
    while (holder.scope.isActive) {
      val startOffset = seg.currentOffset()
      val endBound = seg.endByte.get()
      if (acceptRanges && endBound >= 0L && startOffset > endBound) {
        seg.completed.set(true)
        return
      }

      val reqBuilder =
        Request.Builder()
          .url(taskUrl)
          .header("User-Agent", USER_AGENT)
          .header("Accept", "*/*")
      if (acceptRanges && endBound >= 0L) {
        reqBuilder.header("Range", "bytes=$startOffset-$endBound")
      }

      try {
        securityHelper
          .executeGuarded(
            baseClient = httpClient,
            initialRequest = reqBuilder.build(),
            overrides = overrides,
            onCallCreated = { call -> seg.activeCall = call },
          )
          .use { response ->
            val code = response.code
            if (!response.isSuccessful && code != 206) {
              if (code == 404 || code == 410) {
                throw RemoteFileNotFoundException(code, "File not found on server (HTTP $code)")
              }
              if (isMultiSegment && (code == 403 || code == 416 || code == 429 || code == 503)) {
                throw MultiSegmentRejectedException(code, "HTTP $code on parallel range request")
              }
              if ((code == 429 || code == 500 || code == 502 || code == 503 || code == 504) && attempt < MAX_TRANSIENT_RETRIES) {
                val retryAfterSec = response.header("Retry-After")?.toLongOrNull()?.coerceIn(1L, 6L)
                throw TransientRetryableException(retryAfterSec?.times(1000L), "HTTP $code ${response.message}")
              }
              throw IllegalStateException("HTTP $code ${response.message}")
            }

            // If we asked for a non-zero offset Range but the server ignored Range and returned 200 OK,
            // fall back cleanly to single-stream download rather than corrupting segment offsets.
            if (acceptRanges && startOffset > 0L && code == 200) {
              throw MultiSegmentRejectedException(200, "Server ignored Range header")
            }

            val body = response.body ?: throw IllegalStateException("Empty response body")
            val stream = body.byteStream()
            val buffer = ByteArray(BUFFER_SIZE)

            while (holder.scope.isActive) {
              val curEnd = seg.endByte.get()
              val curOff = seg.currentOffset()
              if (acceptRanges && curEnd >= 0L && curOff > curEnd) {
                break
              }

              val maxAllowed =
                if (acceptRanges && curEnd >= 0L) {
                  minOf(buffer.size.toLong(), curEnd - curOff + 1L).toInt()
                } else {
                  buffer.size
                }
              if (maxAllowed <= 0) break

              val read = stream.read(buffer, 0, maxAllowed)
              if (read <= 0) break

              val latestEnd = seg.endByte.get()
              val writeOff = seg.currentOffset()
              val toWrite =
                if (acceptRanges && latestEnd >= 0L) {
                  minOf(read.toLong(), (latestEnd - writeOff + 1L).coerceAtLeast(0L)).toInt()
                } else {
                  read
                }
              if (toWrite <= 0) break

              rateLimiter.acquire(toWrite)

              val byteBuf = ByteBuffer.wrap(buffer, 0, toWrite)
              var pos = writeOff
              while (byteBuf.hasRemaining()) {
                pos += channel.write(byteBuf, pos)
              }
              seg.downloaded.addAndGet(toWrite.toLong())
              holder.speedMeter.record(toWrite.toLong())

              if (acceptRanges && latestEnd >= 0L && seg.currentOffset() > latestEnd) {
                break
              }
            }
          }
        seg.completed.set(true)
        return
      } catch (ce: CancellationException) {
        throw ce
      } catch (p: HttpAuthRequiredException) {
        throw p
      } catch (p: UntrustedSslException) {
        throw p
      } catch (p: InsecureRedirectException) {
        throw p
      } catch (nf: RemoteFileNotFoundException) {
        throw nf
      } catch (ms: MultiSegmentRejectedException) {
        throw ms
      } catch (tr: TransientRetryableException) {
        seg.activeCall = null
        if (attempt >= MAX_TRANSIENT_RETRIES || !holder.scope.isActive) throw tr
        attempt++
        delay(tr.delayMs ?: backoffMs(attempt))
      } catch (io: IOException) {
        seg.activeCall = null
        if (!holder.scope.isActive || attempt >= MAX_TRANSIENT_RETRIES) throw io
        // Only retry mid-stream if server supports Range OR nothing was written yet
        if (!acceptRanges && seg.downloaded.get() > 0L) throw io
        attempt++
        delay(backoffMs(attempt))
      } finally {
        seg.activeCall = null
      }
    }
  }

  private class TransientRetryableException(
    val delayMs: Long?,
    override val message: String,
  ) : IOException(message)

  private fun backoffMs(attempt: Int): Long =
    when (attempt) {
      1 -> 700L
      2 -> 1500L
      else -> 3000L
    }

  private fun formatFailureMessage(t: Throwable?): String =
    when (t) {
      is RemoteFileNotFoundException -> t.message
      null -> "Download interrupted"
      else -> t.message?.takeIf { it.isNotBlank() } ?: t::class.java.simpleName
    }

  private data class ProbeResult(
    val finalUrl: String,
    val finalHost: String?,
    val fileName: String?,
    val totalBytes: Long,
    val acceptRanges: Boolean,
    val eTag: String?,
    val lastModified: String?,
    val isTorrentPayload: Boolean = false,
    val torrentBytes: ByteArray? = null,
  )

  private suspend fun probeRemoteResource(
    rawUrl: String,
    overrides: HttpTaskOverrides,
    holder: RunningHttpJob,
  ): ProbeResult {
    // Attempt HEAD first; propagate interactive SSL/Auth/Redirect exceptions, ignore strict HEAD refusals
    val headReq =
      Request.Builder()
        .url(rawUrl)
        .head()
        .header("User-Agent", USER_AGENT)
        .header("Accept", "*/*")
        .build()

    val headResult: ProbeResult? =
      try {
        securityHelper
          .executeGuarded(httpClient, headReq, overrides) { holder.probeCall = it }
          .use { resp ->
            if (resp.isSuccessful) extractProbeFromResponse(resp, isRangeProbe = false) else null
          }
      } catch (ce: CancellationException) {
        throw ce
      } catch (p: HttpAuthRequiredException) {
        throw p
      } catch (p: UntrustedSslException) {
        throw p
      } catch (p: InsecureRedirectException) {
        throw p
      } catch (_: Throwable) {
        null
      } finally {
        holder.probeCall = null
      }

    if (headResult != null && !headResult.isTorrentPayload && headResult.totalBytes > 0L) {
      return headResult
    }

    // Fall back to GET with Range: bytes=0-0 (and retry plain GET without Range if server rejects 416/400)
    var useRangeProbe = true
    var attempt = 0
    while (true) {
      val getBuilder =
        Request.Builder()
          .url(rawUrl)
          .header("User-Agent", USER_AGENT)
          .header("Accept", "*/*")
      if (useRangeProbe) {
        getBuilder.header("Range", "bytes=0-0")
      }

      try {
        securityHelper
          .executeGuarded(httpClient, getBuilder.build(), overrides) { holder.probeCall = it }
          .use { resp ->
            val code = resp.code
            if (useRangeProbe && (code == 416 || code == 400 || code == 501)) {
              useRangeProbe = false
              return@use
            }
            if (code == 404 || code == 410) {
              throw RemoteFileNotFoundException(code, "File not found on server (HTTP $code)")
            }
            if (!resp.isSuccessful && code != 206) {
              if ((code == 429 || code == 502 || code == 503 || code == 504) && attempt < MAX_TRANSIENT_RETRIES) {
                attempt++
                delay(backoffMs(attempt))
                return@use
              }
              throw IllegalStateException("HTTP $code ${resp.message}")
            }

            val contentType = resp.header("Content-Type").orEmpty().lowercase()
            val dispName = parseContentDispositionFilename(resp.header("Content-Disposition"))
            val urlPath = resp.request.url.encodedPath.lowercase()
            val looksLikeTorrent =
              contentType.contains("bittorrent") ||
                dispName?.lowercase()?.endsWith(".torrent") == true ||
                urlPath.endsWith(".torrent")

            if (looksLikeTorrent) {
              val torrentBytes =
                if (code == 200) {
                  readBoundedBody(resp.body, MAX_TORRENT_BYTES)
                } else {
                  val fullReq =
                    Request.Builder()
                      .url(resp.request.url)
                      .header("User-Agent", USER_AGENT)
                      .build()
                  securityHelper
                    .executeGuarded(httpClient, fullReq, overrides) { holder.probeCall = it }
                    .use { fullResp ->
                      if (fullResp.code == 404 || fullResp.code == 410) {
                        throw RemoteFileNotFoundException(
                          fullResp.code,
                          "File not found on server (HTTP ${fullResp.code})",
                        )
                      }
                      if (!fullResp.isSuccessful) throw IllegalStateException("HTTP ${fullResp.code}")
                      readBoundedBody(fullResp.body, MAX_TORRENT_BYTES)
                    }
                }
              if (torrentBytes != null && torrentBytes.isNotEmpty()) {
                return ProbeResult(
                  finalUrl = resp.request.url.toString(),
                  finalHost = resp.request.url.host,
                  fileName = dispName ?: resp.request.url.pathSegments.lastOrNull()?.takeIf { it.isNotEmpty() },
                  totalBytes = torrentBytes.size.toLong(),
                  acceptRanges = false,
                  eTag = resp.header("ETag"),
                  lastModified = resp.header("Last-Modified"),
                  isTorrentPayload = true,
                  torrentBytes = torrentBytes,
                )
              }
            }

            return extractProbeFromResponse(resp, isRangeProbe = useRangeProbe)
          }
      } catch (ce: CancellationException) {
        throw ce
      } catch (p: HttpAuthRequiredException) {
        throw p
      } catch (p: UntrustedSslException) {
        throw p
      } catch (p: InsecureRedirectException) {
        throw p
      } catch (nf: RemoteFileNotFoundException) {
        throw nf
      } catch (io: IOException) {
        if (attempt >= MAX_TRANSIENT_RETRIES) throw io
        attempt++
        delay(backoffMs(attempt))
      } finally {
        holder.probeCall = null
      }
    }
  }

  private fun extractProbeFromResponse(resp: Response, isRangeProbe: Boolean): ProbeResult {
    val contentRange = resp.header("Content-Range")
    val totalFromRange =
      contentRange?.substringAfterLast('/')?.trim()?.toLongOrNull() ?: -1L
    val contentLength = resp.header("Content-Length")?.trim()?.toLongOrNull() ?: -1L
    val totalBytes =
      when {
        totalFromRange > 0L -> totalFromRange
        !isRangeProbe && contentLength > 0L -> contentLength
        isRangeProbe && resp.code == 200 && contentLength > 0L -> contentLength
        else -> -1L
      }
    val acceptRanges =
      resp.code == 206 ||
        resp.header("Accept-Ranges").orEmpty().contains("bytes", ignoreCase = true)

    val dispName = parseContentDispositionFilename(resp.header("Content-Disposition"))
    val fallbackUrlName =
      resp.request.url.pathSegments.lastOrNull()?.takeIf { it.isNotBlank() && it != "/" }
    val contentType = resp.header("Content-Type").orEmpty().lowercase()
    val looksLikeTorrent =
      contentType.contains("bittorrent") ||
        dispName?.lowercase()?.endsWith(".torrent") == true ||
        fallbackUrlName?.lowercase()?.endsWith(".torrent") == true

    return ProbeResult(
      finalUrl = resp.request.url.toString(),
      finalHost = resp.request.url.host,
      fileName = dispName ?: fallbackUrlName,
      totalBytes = totalBytes,
      acceptRanges = acceptRanges,
      eTag = resp.header("ETag"),
      lastModified = resp.header("Last-Modified"),
      isTorrentPayload = looksLikeTorrent,
    )
  }

  private fun readBoundedBody(body: ResponseBody?, maxBytes: Long): ByteArray? {
    if (body == null) return null
    val declared = body.contentLength()
    if (declared > maxBytes) return null
    return body.byteStream().use { input ->
      val out = java.io.ByteArrayOutputStream()
      val buf = ByteArray(16_384)
      var total = 0L
      while (true) {
        val read = input.read(buf)
        if (read <= 0) break
        total += read
        if (total > maxBytes) return null
        out.write(buf, 0, read)
      }
      out.toByteArray()
    }
  }

  private fun parseContentDispositionFilename(header: String?): String? {
    if (header.isNullOrBlank()) return null
    val starMatch = Regex("""filename\*\s*=\s*(?:UTF-8''|utf-8'')?([^;]+)""").find(header)
    if (starMatch != null) {
      val raw = starMatch.groupValues[1].trim().trim('"')
      val decoded = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
      if (decoded.isNotBlank()) return decoded
    }
    val regularMatch = Regex("""filename\s*=\s*"?([^";]+)"?""").find(header)
    return regularMatch?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
  }

  private suspend fun persistSegmentsSnapshot(taskId: String, holder: RunningHttpJob) {
    val snapshot =
      synchronized(holder.segmentLock) {
        holder.segments.map { seg ->
          DownloadSegmentEntity(
            taskId = taskId,
            segmentIndex = seg.index,
            startByte = seg.startByte,
            endByte = seg.endByte.get(),
            downloadedBytes = seg.downloaded.get(),
            completed = seg.completed.get(),
          )
        }
      }
    repository.replaceSegments(taskId, snapshot)
  }

  private suspend fun persistProgressAndSegments(
    taskId: String,
    downloaded: Long,
    total: Long,
    holder: RunningHttpJob,
  ) {
    val current = repository.getTask(taskId) ?: return
    repository.upsertTask(
      current.copy(
        downloadedBytes = downloaded.coerceAtLeast(0L),
        totalBytes = total.coerceAtLeast(current.totalBytes),
      )
    )
    persistSegmentsSnapshot(taskId, holder)
  }
}
