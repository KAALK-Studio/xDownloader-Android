package com.example.download

import android.content.Context
import com.example.data.DownloadRepository
import com.example.data.DownloadTaskEntity
import com.example.data.StringListJson
import com.example.data.TorrentFileEntity
import com.frostwire.jlibtorrent.AddTorrentParams
import com.frostwire.jlibtorrent.AlertListener
import com.frostwire.jlibtorrent.AnnounceEntry
import com.frostwire.jlibtorrent.Priority
import com.frostwire.jlibtorrent.SessionHandle
import com.frostwire.jlibtorrent.SessionManager
import com.frostwire.jlibtorrent.SessionParams
import com.frostwire.jlibtorrent.SettingsPack
import com.frostwire.jlibtorrent.Sha1Hash
import com.frostwire.jlibtorrent.TorrentFlags
import com.frostwire.jlibtorrent.TorrentHandle
import com.frostwire.jlibtorrent.TorrentInfo
import com.frostwire.jlibtorrent.TorrentStatus
import com.frostwire.jlibtorrent.Vectors
import com.frostwire.jlibtorrent.alerts.AddTorrentAlert
import com.frostwire.jlibtorrent.alerts.Alert
import com.frostwire.jlibtorrent.alerts.AlertType
import com.frostwire.jlibtorrent.alerts.MetadataReceivedAlert
import com.frostwire.jlibtorrent.alerts.SaveResumeDataAlert
import com.frostwire.jlibtorrent.alerts.TorrentErrorAlert
import com.frostwire.jlibtorrent.alerts.TorrentFinishedAlert
import com.frostwire.jlibtorrent.alerts.TrackerErrorAlert
import com.frostwire.jlibtorrent.alerts.TrackerReplyAlert
import com.frostwire.jlibtorrent.swig.error_code
import com.frostwire.jlibtorrent.swig.libtorrent
import com.frostwire.jlibtorrent.swig.settings_pack
import java.io.File
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class TorrentLiveStats(
  val downloadedBytes: Long,
  val totalBytes: Long,
  val downloadBps: Long,
  val uploadBps: Long,
  val peers: Int,
  val seeds: Int,
  val isSeeding: Boolean,
  val isFinished: Boolean,
  val isChecking: Boolean,
  val hasMetadata: Boolean,
  val stateNote: String?,
)

data class ParsedTorrentFileEntry(
  val fileIndex: Int,
  val relativePath: String,
  val sizeBytes: Long,
)

data class ParsedTorrentData(
  val name: String,
  val infoHashHex: String,
  val totalBytes: Long,
  val trackers: List<String>,
  val files: List<ParsedTorrentFileEntry>,
  val bencodedBytes: ByteArray,
)

class TorrentEngine(
  private val context: Context,
  private val repository: DownloadRepository,
  private val scope: CoroutineScope,
  private val onTorrentFinishedCallback: suspend (taskId: String, totalBytes: Long, exportedUris: List<String>) -> Unit,
  private val onTorrentErrorCallback: suspend (taskId: String, message: String) -> Unit,
) {
  private val sessionManager = SessionManager()
  private val startedLock = Any()
  @Volatile private var sessionStarted = false

  // Maps taskId <-> lowercase hex infoHash
  private val taskToHash = ConcurrentHashMap<String, String>()
  private val hashToTask = ConcurrentHashMap<String, String>()
  private val exportedCompletedIds = ConcurrentHashMap.newKeySet<String>()
  private val addingTaskIds = ConcurrentHashMap.newKeySet<String>()
  private val previewFetchThreads = ConcurrentHashMap<String, Thread>()
  private val lastTrackerNote = ConcurrentHashMap<String, String>()
  private val metadataSyncedIds = ConcurrentHashMap.newKeySet<String>()

  private val httpClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()

  private val alertListener =
    object : AlertListener {
      override fun types(): IntArray =
        intArrayOf(
          AlertType.ADD_TORRENT.swig(),
          AlertType.METADATA_RECEIVED.swig(),
          AlertType.TORRENT_FINISHED.swig(),
          AlertType.TORRENT_ERROR.swig(),
          AlertType.SAVE_RESUME_DATA.swig(),
          AlertType.TRACKER_ERROR.swig(),
          AlertType.TRACKER_REPLY.swig(),
        )

      override fun alert(alert: Alert<*>) {
        runCatching {
          when (alert) {
            is AddTorrentAlert -> onAddTorrentAlert(alert)
            is MetadataReceivedAlert -> onMetadataReceived(alert)
            is TorrentFinishedAlert -> onTorrentFinished(alert)
            is TorrentErrorAlert -> onTorrentError(alert)
            is SaveResumeDataAlert -> onSaveResumeData(alert)
            is TrackerErrorAlert -> onTrackerError(alert)
            is TrackerReplyAlert -> onTrackerReply(alert)
          }
        }
      }
    }

  fun ensureStarted(): Boolean {
    if (sessionStarted) return true
    synchronized(startedLock) {
      if (sessionStarted) return true
      return try {
        val pack =
          SettingsPack().apply {
            setEnableDht(true)
            setEnableLsd(true)
            setBoolean(settings_pack.bool_types.enable_upnp.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_natpmp.swigValue(), true)
            // Disable desktop /etc/ssl/certs check inside native OpenSSL so HTTPS trackers work on Android.
            setBoolean(settings_pack.bool_types.validate_https_trackers.swigValue(), false)
            // Avoid dropping trackers behind carrier CGNAT, VPNs, or split DNS.
            setBoolean(settings_pack.bool_types.ssrf_mitigation.swigValue(), false)
            // Query DHT in parallel with trackers instead of waiting for tracker failures first.
            setBoolean(settings_pack.bool_types.use_dht_as_fallback.swigValue(), false)
            setBoolean(settings_pack.bool_types.dht_aggressive_lookups.swigValue(), true)
            // Avoid Android 11+ SELinux Netlink RTM_GETLINK restrictions and fixed :6881 port conflicts.
            setBoolean(settings_pack.bool_types.enable_ip_notifier.swigValue(), false)
            setString(settings_pack.string_types.listen_interfaces.swigValue(), "0.0.0.0:0,[::]:0")
            // Enable both TCP and uTP transports explicitly.
            setBoolean(settings_pack.bool_types.enable_outgoing_tcp.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_incoming_tcp.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_outgoing_utp.swigValue(), true)
            setBoolean(settings_pack.bool_types.enable_incoming_utp.swigValue(), true)
            // Prefer MSE / Protocol Encryption + RC4 to traverse carrier DPI/throttling.
            setInteger(
              settings_pack.int_types.out_enc_policy.swigValue(),
              settings_pack.enc_policy.pe_enabled.swigValue(),
            )
            setInteger(
              settings_pack.int_types.in_enc_policy.swigValue(),
              settings_pack.enc_policy.pe_enabled.swigValue(),
            )
            setInteger(
              settings_pack.int_types.allowed_enc_level.swigValue(),
              settings_pack.enc_level.pe_both.swigValue(),
            )
            setBoolean(settings_pack.bool_types.prefer_rc4.swigValue(), true)
            setBoolean(settings_pack.bool_types.prefer_udp_trackers.swigValue(), false)
            setBoolean(settings_pack.bool_types.announce_to_all_trackers.swigValue(), true)
            setBoolean(settings_pack.bool_types.announce_to_all_tiers.swigValue(), true)
            setInteger(settings_pack.int_types.connection_speed.swigValue(), 60)
            setInteger(settings_pack.int_types.torrent_connect_boost.swigValue(), 30)
            setInteger(settings_pack.int_types.tracker_completion_timeout.swigValue(), 20)
            setInteger(settings_pack.int_types.tracker_receive_timeout.swigValue(), 15)
            // Prevent libtorrent's built-in queue limits (default 3/5) from capping user-configured slots.
            setInteger(settings_pack.int_types.active_downloads.swigValue(), 64)
            setInteger(settings_pack.int_types.active_seeds.swigValue(), 64)
            setInteger(settings_pack.int_types.active_limit.swigValue(), 128)
            allowMultipleConnectionsPerPid(true)
            setDhtBootstrapNodes(
              "router.bittorrent.com:6881,dht.transmissionbt.com:6881,router.utorrent.com:6881,dht.aelitis.com:6881,dht.libtorrent.org:25401",
            )
          }
        sessionManager.addListener(alertListener)
        sessionManager.start(SessionParams(pack))
        sessionStarted = true
        true
      } catch (_: Throwable) {
        runCatching { sessionManager.removeListener(alertListener) }
        sessionStarted = false
        false
      }
    }
  }

  fun stopSession() {
    previewFetchThreads.values.forEach { runCatching { it.interrupt() } }
    previewFetchThreads.clear()
    addingTaskIds.clear()
    synchronized(startedLock) {
      if (!sessionStarted) return
      runCatching {
        sessionManager.removeListener(alertListener)
        sessionManager.stop()
      }
      sessionStarted = false
      taskToHash.clear()
      hashToTask.clear()
      lastTrackerNote.clear()
      metadataSyncedIds.clear()
    }
  }

  fun applyRateLimits(downloadBps: Long, uploadBps: Long) {
    if (!sessionStarted) return
    val dl = downloadBps.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    val ul = uploadBps.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    runCatching {
      sessionManager.downloadRateLimit(dl)
      sessionManager.uploadRateLimit(ul)
    }
  }

  fun applyConcurrencySettings(maxConcurrent: Int) {
    if (!sessionStarted) return
    val cap = maxOf(maxConcurrent.coerceIn(1, 32) + 16, 48)
    runCatching {
      val pack =
        SettingsPack().apply {
          setInteger(settings_pack.int_types.active_downloads.swigValue(), cap)
          setInteger(settings_pack.int_types.active_seeds.swigValue(), cap)
          setInteger(settings_pack.int_types.active_limit.swigValue(), cap * 2)
        }
      sessionManager.applySettings(pack)
    }
  }

  fun parseTorrentBytes(bytes: ByteArray): ParsedTorrentData? {
    if (bytes.isEmpty()) return null
    return try {
      val ti = TorrentInfo.bdecode(bytes)
      if (!ti.isValid) return null
      val hashHex = extractBestHashHex(ti)
      val fs = ti.files()
      val numFiles = fs.numFiles().coerceAtLeast(0)
      val files =
        (0 until numFiles).map { idx ->
          ParsedTorrentFileEntry(
            fileIndex = idx,
            relativePath = fs.filePath(idx).replace('\\', '/'),
            sizeBytes = fs.fileSize(idx).coerceAtLeast(0L),
          )
        }
      val rawTrackers =
        ti.trackers()
          .mapNotNull { it.url()?.takeIf(String::isNotBlank) }
          .distinct()
      val trackers =
        if (rawTrackers.isEmpty() && !ti.isPrivate) {
          listOf("udp://tracker.opentrackr.org:1337/announce")
        } else {
          rawTrackers
        }
      val total = files.sumOf { it.sizeBytes }.takeIf { it > 0L } ?: ti.totalSize().coerceAtLeast(0L)
      ParsedTorrentData(
        name = ti.name().takeIf { !it.isNullOrBlank() } ?: "torrent-transfer",
        infoHashHex = hashHex,
        totalBytes = total,
        trackers = trackers,
        files = files,
        bencodedBytes = bytes,
      )
    } catch (_: Throwable) {
      null
    }
  }

  suspend fun fetchMagnetMetadata(
    magnetUri: String,
    timeoutSeconds: Int = 25,
  ): ParsedTorrentData? =
    withContext(Dispatchers.IO) {
      if (!ensureStarted()) return@withContext null
      val parsedMagnet = runCatching { AddTorrentParams.parseMagnetUri(magnetUri) }.getOrNull()
      val hashHex =
        parsedMagnet?.infoHashes?.best?.toHex()?.lowercase()?.takeIf { it.isNotBlank() }
          ?: extractMagnetInfoHash(magnetUri)
          ?: ""
      val magnetTrackers = extractMagnetTrackers(magnetUri)
      val tempDir = DownloadStorageHelper.magnetPreviewTempDir(context)
      if (hashHex.isNotEmpty()) {
        previewFetchThreads[hashHex] = Thread.currentThread()
      }
      try {
        val rawBytes =
          try {
            sessionManager.fetchMagnet(magnetUri, timeoutSeconds, tempDir)
          } catch (_: Throwable) {
            null
          }
        if (rawBytes == null || rawBytes.isEmpty()) return@withContext null
        val parsed = parseTorrentBytes(rawBytes) ?: return@withContext null
        val mergedTrackers = (magnetTrackers + parsed.trackers).distinct()
        parsed.copy(
          infoHashHex = parsed.infoHashHex.ifEmpty { hashHex },
          trackers = mergedTrackers,
        )
      } finally {
        if (hashHex.isNotEmpty()) {
          previewFetchThreads.remove(hashHex)
        }
      }
    }

  /**
   * Reads a .torrent source (local staged file, content:// URI, file://, or HTTP .torrent URL),
   * validates its bencoded structure before saving, and populates file list + trackers into Room.
   */
  suspend fun prepareTorrentTaskFromSource(
    task: DownloadTaskEntity,
  ): DownloadTaskEntity {
    val localTorrentFile = DownloadStorageHelper.torrentFileForTask(context, task.id)
    val explicitPathFile = task.torrentFilePath?.let { File(it) }?.takeIf { it.exists() }
    val bytes: ByteArray? =
      when {
        localTorrentFile.exists() -> runCatching { localTorrentFile.readBytes() }.getOrNull()
        explicitPathFile != null -> runCatching { explicitPathFile.readBytes() }.getOrNull()
        task.sourceUrl.startsWith("content://") || task.sourceUrl.startsWith("file://") ->
          DownloadStorageHelper.readBytesFromUriOrFile(context, task.sourceUrl)
        task.sourceUrl.startsWith("http://", ignoreCase = true) ||
          task.sourceUrl.startsWith("https://", ignoreCase = true) -> {
          runCatching {
            val req = Request.Builder().url(task.sourceUrl).build()
            httpClient.newCall(req).execute().use { resp ->
              if (resp.isSuccessful) resp.body?.bytes() else null
            }
          }.getOrNull()
        }
        else -> null
      }

    if (bytes != null && bytes.isNotEmpty()) {
      val ti = try {
        TorrentInfo.bdecode(bytes).takeIf { it.isValid }
      } catch (_: Throwable) {
        null
      }
      if (ti != null) {
        runCatching {
          localTorrentFile.parentFile?.mkdirs()
          localTorrentFile.writeBytes(bytes)
        }
        return saveTorrentInfoToRoom(task, ti, localTorrentFile.absolutePath)
      } else {
        runCatching {
          if (localTorrentFile.exists()) localTorrentFile.delete()
        }
      }
    }

    if (task.sourceUrl.startsWith("magnet:", ignoreCase = true)) {
      val hash = extractMagnetInfoHash(task.sourceUrl)
      val trackers = extractMagnetTrackers(task.sourceUrl)
      return task.copy(
        infoHash = hash ?: task.infoHash,
        trackersJson = if (trackers.isNotEmpty()) StringListJson.encode(trackers) else task.trackersJson,
      )
    }

    return task
  }

  suspend fun startOrResume(task: DownloadTaskEntity, startPaused: Boolean = false) {
    try {
      if (!ensureStarted()) {
        onTorrentErrorCallback(task.id, "BitTorrent engine failed to initialize")
        return
      }

      // If a preview fetchMagnet call is currently running for this hash, wake it so its temporary handle clears.
      val preHash = task.infoHash?.lowercase() ?: extractMagnetInfoHash(task.sourceUrl)
      if (!preHash.isNullOrBlank()) {
        previewFetchThreads.remove(preHash)?.interrupt()
        delay(60L)
      }

      val existingHandle = findHandle(task)
      if (existingHandle != null && existingHandle.isValid) {
        val isPreviewOnly = runCatching { existingHandle.flags().and_(TorrentFlags.UPLOAD_MODE).nonZero() }.getOrDefault(false)
        if (!isPreviewOnly) {
          applyFilePrioritiesFromDb(task.id, existingHandle)
          if (startPaused) {
            existingHandle.unsetFlags(TorrentFlags.AUTO_MANAGED)
            existingHandle.pause()
          } else {
            existingHandle.setFlags(TorrentFlags.AUTO_MANAGED)
            existingHandle.resume()
            runCatching { existingHandle.forceReannounce() }
          }
          return
        }
      }

      val saveDir = DownloadStorageHelper.taskStagingDir(context, task.id)
      val resumeFile = DownloadStorageHelper.resumeFileForTask(context, task.id)

      var workingTask = task
      if (!workingTask.sourceUrl.startsWith("magnet:", ignoreCase = true)) {
        workingTask = prepareTorrentTaskFromSource(workingTask)
        repository.upsertTask(workingTask)
      }

      val torrentFile =
        workingTask.torrentFilePath?.let { File(it) }?.takeIf { it.exists() }
          ?: DownloadStorageHelper.torrentFileForTask(context, workingTask.id).takeIf { it.exists() }

      var loadedTorrentInfo: TorrentInfo? = null
      val params: AddTorrentParams =
        if (torrentFile != null) {
          val torrentBytes = runCatching { torrentFile.readBytes() }.getOrNull()
          val ti =
            if (torrentBytes != null && torrentBytes.isNotEmpty()) {
              runCatching { TorrentInfo.bdecode(torrentBytes) }.getOrNull()?.takeIf { it.isValid }
            } else {
              null
            }
          if (ti == null) {
            runCatching { torrentFile.delete() }
            onTorrentErrorCallback(workingTask.id, "Invalid or unreadable .torrent file")
            return
          }
          loadedTorrentInfo = ti
          val resumed =
            if (resumeFile.exists()) {
              runCatching {
                val ec = error_code()
                val swigParams =
                  libtorrent.read_resume_data_ex(
                    Vectors.bytes2byte_vector(resumeFile.readBytes()),
                    ec,
                  )
                if (ec.value() == 0) AddTorrentParams(swigParams).also { it.torrentInfo(ti) } else null
              }.getOrNull()
            } else {
              null
            }
          val p = resumed ?: AddTorrentParams.createInstance().also { it.torrentInfo(ti) }
          val hashHex = extractBestHashHex(ti)
          if (hashHex.isNotEmpty()) registerHash(workingTask.id, hashHex)

          val dbFiles = repository.getTorrentFiles(workingTask.id)
          val numFiles = ti.files().numFiles()
          if (dbFiles.isNotEmpty() && numFiles > 0) {
            val selectedByIdx = dbFiles.associate { it.fileIndex to it.selected }
            val priorities =
              Array(numFiles) { idx ->
                if (selectedByIdx[idx] != false) Priority.NORMAL else Priority.IGNORE
              }
            p.filePriorities(priorities)
          }
          p
        } else if (workingTask.sourceUrl.startsWith("magnet:", ignoreCase = true)) {
          val parsed =
            runCatching { AddTorrentParams.parseMagnetUri(workingTask.sourceUrl) }
              .onFailure { err ->
                onTorrentErrorCallback(workingTask.id, err.message ?: "Invalid magnet URI")
              }
              .getOrNull() ?: return
          val hashHex = parsed.infoHashes.best.toHex().lowercase()
          if (hashHex.isNotEmpty()) registerHash(workingTask.id, hashHex)
          parsed
        } else {
          onTorrentErrorCallback(workingTask.id, "Unable to read .torrent file from storage")
          return
        }

      if (!addingTaskIds.add(task.id)) return

      params.savePath(saveDir.absolutePath)

      val customTrackers = StringListJson.decode(workingTask.trackersJson)
      if (customTrackers.isNotEmpty()) {
        val nativeUrls =
          loadedTorrentInfo
            ?.trackers()
            ?.mapNotNull { it.url()?.takeIf(String::isNotBlank) }
            ?.distinct()
            .orEmpty()
        if (loadedTorrentInfo == null || nativeUrls.isEmpty() || customTrackers != nativeUrls) {
          params.trackers(customTrackers)
        }
      }

      if (startPaused) {
        params.flags(params.flags().and_(TorrentFlags.AUTO_MANAGED.inv()).or_(TorrentFlags.PAUSED))
      } else {
        params.flags(params.flags().or_(TorrentFlags.AUTO_MANAGED).and_(TorrentFlags.PAUSED.inv()))
      }

      SessionHandle(sessionManager.swig()).asyncAddTorrent(params)
    } catch (t: Throwable) {
      addingTaskIds.remove(task.id)
      onTorrentErrorCallback(task.id, t.message ?: "Failed to start torrent transfer")
    }
  }

  fun pause(taskId: String) {
    addingTaskIds.remove(taskId)
    runCatching {
      val handle = findHandleByTaskId(taskId) ?: return
      if (handle.isValid) {
        handle.unsetFlags(TorrentFlags.AUTO_MANAGED)
        handle.pause()
        handle.saveResumeData()
      }
    }
  }

  fun stop(taskId: String) {
    addingTaskIds.remove(taskId)
    runCatching {
      val handle = findHandleByTaskId(taskId) ?: return
      if (handle.isValid) {
        handle.unsetFlags(TorrentFlags.AUTO_MANAGED)
        handle.pause()
        handle.saveResumeData()
      }
    }
  }

  fun forceRecheck(taskId: String) {
    runCatching {
      if (!ensureStarted()) return
      val handle = findHandleByTaskId(taskId) ?: return
      if (handle.isValid) {
        handle.forceRecheck()
        handle.resume()
      }
    }
  }

  fun updateTrackers(taskId: String, trackers: List<String>) {
    runCatching {
      val handle = findHandleByTaskId(taskId) ?: return
      if (handle.isValid) {
        val entries = trackers.map { AnnounceEntry(it) }
        handle.replaceTrackers(entries)
        handle.forceReannounce()
      }
    }
  }

  fun updateFileSelection(
    taskId: String,
    files: List<TorrentFileEntity>,
    taskFallback: DownloadTaskEntity? = null,
  ) {
    runCatching {
      val handle = findHandleByTaskId(taskId) ?: taskFallback?.let { findHandle(it) } ?: return
      if (!handle.isValid) return
      val info = handle.torrentFile() ?: return
      val count = info.files().numFiles()
      if (count <= 0) return
      val selectedByIndex = files.associate { it.fileIndex to it.selected }
      val priorities =
        Array(count) { idx ->
          if (selectedByIndex[idx] != false) Priority.NORMAL else Priority.IGNORE
        }
      handle.prioritizeFiles(priorities)
      if (files.any { it.selected }) {
        exportedCompletedIds.remove(taskId)
      }
      handle.saveResumeData()
    }
  }

  fun hasActiveHandle(task: DownloadTaskEntity): Boolean =
    findHandle(task)?.let { h ->
      h.isValid &&
        !runCatching { h.flags().and_(TorrentFlags.UPLOAD_MODE).nonZero() }.getOrDefault(false)
    } == true

  suspend fun syncMetadataFromActiveHandle(task: DownloadTaskEntity): Boolean {
    val handle = findHandle(task) ?: return false
    if (!handle.isValid) return false
    val isPreview =
      runCatching { handle.flags().and_(TorrentFlags.UPLOAD_MODE).nonZero() }.getOrDefault(false)
    if (isPreview) return false
    val ti = runCatching { handle.torrentFile() }.getOrNull() ?: return false
    if (!ti.isValid) return false
    val latest = repository.getTask(task.id) ?: task
    val torrentFile = DownloadStorageHelper.torrentFileForTask(context, task.id)
    runCatching {
      torrentFile.parentFile?.mkdirs()
      torrentFile.writeBytes(ti.bencode())
    }
    val updated = saveTorrentInfoToRoom(latest, ti, torrentFile.absolutePath)
    repository.upsertTask(updated)
    metadataSyncedIds.add(task.id)
    applyFilePrioritiesFromDb(task.id, handle)
    return true
  }

  fun remove(taskId: String, deleteFiles: Boolean) {
    addingTaskIds.remove(taskId)
    val handle = findHandleByTaskId(taskId)
    val hash = taskToHash.remove(taskId)
    if (hash != null) {
      if (hashToTask[hash] == taskId) {
        hashToTask.remove(hash)
      }
      previewFetchThreads.remove(hash)?.interrupt()
    }
    exportedCompletedIds.remove(taskId)
    lastTrackerNote.remove(taskId)
    metadataSyncedIds.remove(taskId)
    if (handle != null && handle.isValid) {
      runCatching {
        if (deleteFiles) {
          sessionManager.remove(handle, SessionHandle.DELETE_FILES)
        } else {
          sessionManager.remove(handle)
        }
      }
    }
  }

  fun queryLiveStats(task: DownloadTaskEntity): TorrentLiveStats? =
    runCatching {
      val handle = findHandle(task) ?: return null
      if (!handle.isValid) return null
      val status = handle.status()
      val hasMeta = status.hasMetadata()
      if (hasMeta && task.torrentFilePath.isNullOrBlank() && metadataSyncedIds.add(task.id)) {
        scope.launch(Dispatchers.IO) {
          syncMetadataFromActiveHandle(task)
        }
      }
      val state = status.state()
      val checking =
        state == TorrentStatus.State.CHECKING_FILES ||
          state == TorrentStatus.State.CHECKING_RESUME_DATA
      val totalWanted = status.totalWanted().coerceAtLeast(0L)
      val totalWantedDone =
        status.totalWantedDone().coerceIn(0L, totalWanted.coerceAtLeast(Long.MAX_VALUE))
      val peers = status.numPeers()
      val seeds = status.numSeeds()
      val dlRate = status.downloadPayloadRate().toLong().coerceAtLeast(0L)
      val ulRate = status.uploadPayloadRate().toLong().coerceAtLeast(0L)
      val dhtNodes = runCatching { sessionManager.dhtNodes() }.getOrDefault(0L)
      val note =
        when {
          !status.hasMetadata() ->
            lastTrackerNote[task.id]?.takeIf { peers == 0 }
              ?: "Resolving metadata ($peers peers · DHT $dhtNodes)"
          checking -> "Checking pieces (${(status.progress() * 100f).toInt()}%)"
          status.errorCode().value() != 0 -> status.errorCode().message()
          peers == 0 && !status.isFinished ->
            lastTrackerNote[task.id] ?: "0 peers · DHT $dhtNodes nodes"
          peers > 0 && dlRate == 0L && !status.isFinished ->
            "$peers peers ($seeds seeds)"
          else -> null
        }

      TorrentLiveStats(
        downloadedBytes = totalWantedDone,
        totalBytes = totalWanted,
        downloadBps = dlRate,
        uploadBps = ulRate,
        peers = peers,
        seeds = seeds,
        isSeeding = status.isSeeding,
        isFinished = status.isFinished,
        isChecking = checking,
        hasMetadata = status.hasMetadata(),
        stateNote = note,
      )
    }.getOrNull()

  private fun applyFilePrioritiesFromDb(taskId: String, handle: TorrentHandle) {
    scope.launch(Dispatchers.IO) {
      val files = repository.getTorrentFiles(taskId)
      if (files.isNotEmpty() && handle.isValid) {
        updateFileSelection(taskId, files)
      }
    }
  }

  private fun onAddTorrentAlert(alert: AddTorrentAlert) {
    val handle = alert.handle()
    if (!handle.isValid) return
    val hashHex = handle.infoHash().toHex().lowercase()
    val taskId = hashToTask[hashHex] ?: return
    addingTaskIds.remove(taskId)
    scope.launch(Dispatchers.IO) {
      applyFilePrioritiesFromDb(taskId, handle)
    }
  }

  private fun onMetadataReceived(alert: MetadataReceivedAlert) {
    val handle = alert.handle()
    if (!handle.isValid) return
    val hashHex = runCatching { handle.infoHash().toHex().lowercase() }.getOrNull() ?: return
    val taskId = hashToTask[hashHex] ?: return
    val ti = runCatching { handle.torrentFile() }.getOrNull()?.takeIf { it.isValid } ?: return
    scope.launch(Dispatchers.IO) {
      val task = repository.getTask(taskId) ?: return@launch
      val torrentFile = DownloadStorageHelper.torrentFileForTask(context, taskId)
      runCatching {
        torrentFile.parentFile?.mkdirs()
        torrentFile.writeBytes(ti.bencode())
      }
      val updated = saveTorrentInfoToRoom(task, ti, torrentFile.absolutePath)
      repository.updateTask(updated)
      metadataSyncedIds.add(taskId)
      runCatching {
        applyFilePrioritiesFromDb(taskId, handle)
        handle.saveResumeData()
      }
    }
  }

  private fun onTorrentFinished(alert: TorrentFinishedAlert) {
    val handle = alert.handle()
    if (!handle.isValid) return
    val hashHex = runCatching { handle.infoHash().toHex().lowercase() }.getOrNull() ?: return
    val taskId = hashToTask[hashHex] ?: return
    if (!exportedCompletedIds.add(taskId)) return
    runCatching { handle.saveResumeData() }

    val snapshotFiles: List<Pair<Int, String>> =
      runCatching {
        val ti = handle.torrentFile()
        if (ti != null && ti.isValid) {
          val fs = ti.files()
          val count = fs.numFiles().coerceAtLeast(0)
          (0 until count).map { i -> i to fs.filePath(i) }
        } else {
          emptyList()
        }
      }.getOrDefault(emptyList())
    val statusWanted = runCatching { handle.status().totalWanted() }.getOrNull()

    scope.launch(Dispatchers.IO) {
      val task = repository.getTask(taskId) ?: return@launch
      val stagingDir = DownloadStorageHelper.taskStagingDir(context, taskId)
      val dbFiles = repository.getTorrentFiles(taskId)
      val exported = mutableListOf<String>()

      for ((i, relPath) in snapshotFiles) {
        val selected = dbFiles.firstOrNull { it.fileIndex == i }?.selected ?: true
        if (!selected) continue
        val localFile = File(stagingDir, relPath)
        if (localFile.exists() && localFile.isFile) {
          val outUri =
            runCatching {
              DownloadStorageHelper.exportCompletedFile(
                context = context,
                sourceFile = localFile,
                relativeSubPath = relPath,
                savePathDisplay = task.savePath,
                saveTreeUri = task.saveTreeUri,
              )
            }.getOrNull()
          if (outUri != null) exported.add(outUri)
        }
      }

      val finalTotal = statusWanted?.coerceAtLeast(task.totalBytes) ?: task.totalBytes
      onTorrentFinishedCallback(taskId, finalTotal, exported)
    }
  }

  private fun onTorrentError(alert: TorrentErrorAlert) {
    val handle = alert.handle()
    val hashHex = if (handle.isValid) handle.infoHash().toHex().lowercase() else return
    val taskId = hashToTask[hashHex] ?: return
    addingTaskIds.remove(taskId)
    val msg = alert.error()?.message() ?: "Torrent transfer error"
    scope.launch(Dispatchers.IO) {
      onTorrentErrorCallback(taskId, msg)
    }
  }

  private fun onSaveResumeData(alert: SaveResumeDataAlert) {
    val handle = alert.handle()
    if (!handle.isValid) return
    val hashHex = handle.infoHash().toHex().lowercase()
    val taskId = hashToTask[hashHex] ?: return
    val params = alert.params() ?: return
    runCatching {
      val bytes = AddTorrentParams.writeResumeData(params).bencode()
      if (bytes != null && bytes.isNotEmpty()) {
        val resumeFile = DownloadStorageHelper.resumeFileForTask(context, taskId)
        resumeFile.parentFile?.mkdirs()
        resumeFile.writeBytes(bytes)
      }
    }
  }

  private fun onTrackerError(alert: TrackerErrorAlert) {
    val handle = alert.handle()
    if (!handle.isValid) return
    val hashHex = handle.infoHash().toHex().lowercase()
    val taskId = hashToTask[hashHex] ?: return
    val reason =
      alert.errorMessage()?.takeIf { it.isNotBlank() }
        ?: alert.error()?.message()?.takeIf { it.isNotBlank() }
        ?: "Tracker error"
    lastTrackerNote[taskId] = "Tracker: $reason"
  }

  private fun onTrackerReply(alert: TrackerReplyAlert) {
    val handle = alert.handle()
    if (!handle.isValid) return
    val hashHex = handle.infoHash().toHex().lowercase()
    val taskId = hashToTask[hashHex] ?: return
    if (alert.numPeers() > 0) {
      lastTrackerNote.remove(taskId)
    }
  }

  private suspend fun saveTorrentInfoToRoom(
    task: DownloadTaskEntity,
    ti: TorrentInfo,
    torrentFilePath: String,
  ): DownloadTaskEntity {
    val hashHex = extractBestHashHex(ti)
    if (hashHex.isNotEmpty()) registerHash(task.id, hashHex)

    val fs = ti.files()
    val numFiles = fs.numFiles().coerceAtLeast(0)
    val existingSelections = repository.getTorrentFiles(task.id).associate { it.fileIndex to it.selected }
    val entities =
      (0 until numFiles).map { idx ->
        TorrentFileEntity(
          taskId = task.id,
          fileIndex = idx,
          relativePath = fs.filePath(idx).replace('\\', '/'),
          sizeBytes = fs.fileSize(idx).coerceAtLeast(0L),
          downloadedBytes = 0L,
          selected = existingSelections[idx] ?: true,
        )
      }
    repository.replaceTorrentFiles(task.id, entities)

    val existingTrackers = StringListJson.decode(task.trackersJson)
    val metaTrackers = ti.trackers().mapNotNull { it.url()?.takeIf(String::isNotBlank) }
    val combinedTrackers = (existingTrackers + metaTrackers).distinct()
    val mergedTrackers =
      if (combinedTrackers.isEmpty() && !ti.isPrivate) {
        listOf("udp://tracker.opentrackr.org:1337/announce")
      } else {
        combinedTrackers
      }

    val selectedTotal = entities.filter { it.selected }.sumOf { it.sizeBytes }
    return task.copy(
      fileName = ti.name().takeIf { !it.isNullOrBlank() } ?: task.fileName,
      infoHash = hashHex.ifEmpty { task.infoHash },
      torrentFilePath = torrentFilePath,
      totalBytes = if (selectedTotal > 0L) selectedTotal else ti.totalSize(),
      trackersJson = StringListJson.encode(mergedTrackers),
      statusNote = null,
    )
  }

  private fun findHandle(task: DownloadTaskEntity): TorrentHandle? {
    if (!sessionStarted) return null
    val candidates =
      listOfNotNull(
        taskToHash[task.id],
        task.infoHash?.lowercase(),
        if (task.sourceUrl.startsWith("magnet:", ignoreCase = true)) {
          runCatching {
            AddTorrentParams.parseMagnetUri(task.sourceUrl).infoHashes.best.toHex().lowercase()
          }.getOrNull()
        } else {
          null
        },
      ).distinct()

    for (knownHash in candidates) {
      if (knownHash.length == 40) {
        val h = runCatching { sessionManager.find(Sha1Hash(knownHash)) }.getOrNull()
        if (h != null && h.isValid) {
          registerHash(task.id, knownHash)
          return h
        }
      }
    }
    return null
  }

  private fun findHandleByTaskId(taskId: String): TorrentHandle? {
    val hash = taskToHash[taskId] ?: return null
    if (!sessionStarted || hash.length != 40) return null
    return runCatching { sessionManager.find(Sha1Hash(hash)) }.getOrNull()?.takeIf { it.isValid }
  }

  private fun registerHash(taskId: String, hashHex: String) {
    val clean = hashHex.lowercase()
    taskToHash[taskId] = clean
    hashToTask[clean] = taskId
  }

  private fun extractBestHashHex(ti: TorrentInfo): String {
    val v1 = runCatching { ti.infoHashV1() }.getOrNull()
    if (v1 != null && !v1.isAllZeros) {
      return v1.toHex().lowercase()
    }
    val v2 = runCatching { ti.infoHashV2() }.getOrNull()
    return v2?.toHex()?.lowercase().orEmpty()
  }

  companion object {
    fun extractMagnetInfoHash(magnet: String): String? {
      val match = Regex("""urn:btih:([a-fA-F0-9]{40}|[A-Za-z2-7]{32})""").find(magnet)
      return match?.groupValues?.getOrNull(1)?.lowercase()
    }

    fun extractMagnetTrackers(magnet: String): List<String> {
      val parts = magnet.split('&', '?')
      return parts
        .filter { it.startsWith("tr=", ignoreCase = true) }
        .mapNotNull { raw ->
          runCatching { URLDecoder.decode(raw.substringAfter('='), "UTF-8") }.getOrNull()
        }
        .filter { it.isNotBlank() }
        .distinct()
    }
  }
}
