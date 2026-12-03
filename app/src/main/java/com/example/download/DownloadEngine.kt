package com.example.download

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Build
import com.example.data.AppDatabase
import com.example.data.AppSettingsEntity
import com.example.data.DownloadRepository
import com.example.data.DownloadTaskEntity
import com.example.data.StringListJson
import com.example.data.TorrentFileEntity
import com.example.data.formatEtaSeconds
import com.example.data.formatTransferBytes
import com.example.data.formatTransferRate
import com.example.ui.model.DownloadItemUi
import com.example.ui.model.DownloadSourceType
import com.example.ui.model.DownloadStatus
import com.example.ui.model.PendingHttpPrompt
import com.example.ui.model.SpeedMonitorHistory
import com.example.ui.model.SpeedSamplePoint
import com.example.ui.model.SpeedUnit
import com.example.ui.model.TorrentFileUi
import java.util.Calendar
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class LiveTransferMetrics(
  val downloadedBytes: Long = 0L,
  val totalBytes: Long = 0L,
  val downloadSpeedBps: Long = 0L,
  val uploadSpeedBps: Long = 0L,
  val note: String? = null,
)

data class GlobalSpeedSnapshot(
  val totalDownloadBps: Long = 0L,
  val totalUploadBps: Long = 0L,
  val perTask: Map<String, LiveTransferMetrics> = emptyMap(),
  val speedHistory: SpeedMonitorHistory = SpeedMonitorHistory(),
)

enum class MetadataPrefetchResult {
  READY,
  STILL_DOWNLOADING,
  TIMED_OUT,
}

/**
 * Application-scoped download engine coordinating:
 * - Room task & settings persistence
 * - Multi-segment HTTP/HTTPS downloads with work-stealing
 * - BitTorrent & Magnet transfers via jlibtorrent
 * - Scheduler active window, max concurrent slots, metered network guard, and speed limits
 * - Android Foreground Service lifecycle while transfers or seeding run
 */
class DownloadEngine private constructor(private val appContext: Context) {
  private val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
  val repository: DownloadRepository = DownloadRepository(AppDatabase.getInstance(appContext).downloadDao())

  private val httpRateLimiter = TokenBucketRateLimiter()
  private val liveMetricsMap = ConcurrentHashMap<String, LiveTransferMetrics>()
  private val httpOverrides = ConcurrentHashMap<String, HttpTaskOverrides>()
  private val reconcileMutex = Mutex()
  private val activitiesLock = Any()
  private val liveActivities = Collections.newSetFromMap(WeakHashMap<Activity, Boolean>())
  @Volatile private var isUiAlive: Boolean = false
  @Volatile var isShuttingDown: Boolean = false
    private set

  private val _pendingHttpPrompts = MutableStateFlow<List<PendingHttpPrompt>>(emptyList())
  val pendingHttpPrompts: StateFlow<List<PendingHttpPrompt>> = _pendingHttpPrompts.asStateFlow()

  private val _speedSnapshot = MutableStateFlow(GlobalSpeedSnapshot())
  val speedSnapshot: StateFlow<GlobalSpeedSnapshot> = _speedSnapshot.asStateFlow()

  private val torrentEngine: TorrentEngine =
    TorrentEngine(
      context = appContext,
      repository = repository,
      scope = scope,
      onTorrentFinishedCallback = { taskId, totalBytes, exportedUris ->
        val task = repository.getTask(taskId) ?: return@TorrentEngine
        val mergedExports = (StringListJson.decode(task.exportedUrisJson) + exportedUris).distinct()
        repository.updateTask(
          task.copy(
            status = DownloadStatus.COMPLETED,
            downloadedBytes = totalBytes,
            totalBytes = totalBytes,
            isSeeding = true,
            exportedUrisJson = StringListJson.encode(mergedExports),
            statusNote = null,
          )
        )
        scheduleReconcile()
      },
      onTorrentErrorCallback = { taskId, msg ->
        repository.updateTaskStatus(
          id = taskId,
          status = DownloadStatus.FAILED,
          seeding = false,
          forced = false,
          note = msg,
        )
        scheduleReconcile()
      },
    )

  private val httpRunner: HttpDownloadRunner =
    HttpDownloadRunner(
      context = appContext,
      repository = repository,
      rateLimiter = httpRateLimiter,
      overridesProvider = { taskId -> httpOverrides[taskId] ?: HttpTaskOverrides() },
      onTaskProgress = { taskId, downloaded, total, speedBps, note ->
        liveMetricsMap[taskId] =
          LiveTransferMetrics(
            downloadedBytes = downloaded,
            totalBytes = total,
            downloadSpeedBps = speedBps,
            uploadSpeedBps = 0L,
            note = note,
          )
      },
      onTaskCompleted = { taskId, totalBytes, exportedUri ->
        liveMetricsMap.remove(taskId)
        removePendingPrompt(taskId)
        val task = repository.getTask(taskId) ?: return@HttpDownloadRunner
        val exports =
          if (exportedUri != null) (StringListJson.decode(task.exportedUrisJson) + exportedUri).distinct()
          else StringListJson.decode(task.exportedUrisJson)
        repository.updateTask(
          task.copy(
            status = DownloadStatus.COMPLETED,
            downloadedBytes = totalBytes,
            totalBytes = totalBytes,
            isSeeding = false,
            forceStarted = false,
            exportedUrisJson = StringListJson.encode(exports),
            statusNote = null,
          )
        )
        scheduleReconcile()
      },
      onTaskFailed = { taskId, errorMessage ->
        liveMetricsMap.remove(taskId)
        removePendingPrompt(taskId)
        repository.updateTaskStatus(
          id = taskId,
          status = DownloadStatus.FAILED,
          seeding = false,
          forced = false,
          note = errorMessage,
        )
        scheduleReconcile()
      },
      onPromptRequired = { prompt ->
        liveMetricsMap.remove(prompt.taskId)
        val note =
          when (prompt) {
            is PendingHttpPrompt.AuthRequired -> "Waiting for server sign-in"
            is PendingHttpPrompt.UntrustedSsl -> "Waiting for certificate confirmation"
            is PendingHttpPrompt.InsecureRedirect -> "Waiting for redirect confirmation"
          }
        repository.updateTaskStatus(
          id = prompt.taskId,
          status = DownloadStatus.PAUSED,
          seeding = false,
          forced = false,
          note = note,
        )
        _pendingHttpPrompts.update { current ->
          current.filterNot { it.taskId == prompt.taskId } + prompt
        }
        scheduleReconcile()
      },
      onHandoffToTorrent = { taskId, torrentBytes, fileName ->
        liveMetricsMap.remove(taskId)
        removePendingPrompt(taskId)
        withContext(scope.coroutineContext + NonCancellable) {
          reconcileMutex.withLock {
            val current = repository.getTask(taskId) ?: return@withLock
            val localTorrent = DownloadStorageHelper.torrentFileForTask(appContext, taskId)
            runCatching {
              localTorrent.parentFile?.mkdirs()
              localTorrent.writeBytes(torrentBytes)
            }
            val updated =
              torrentEngine.prepareTorrentTaskFromSource(
                current.copy(
                  sourceType = DownloadSourceType.TORRENT,
                  fileName = fileName,
                  torrentFilePath = localTorrent.absolutePath,
                )
              )
            repository.updateTask(updated)
            torrentEngine.startOrResume(updated, startPaused = false)
            reconcileQueueLocked(skipLaunchIds = setOf(updated.id))
          }
        }
      },
    )

  init {
    // On app launch, normalize stale DOWNLOADING flags left after process kill into PAUSED
    // or auto-resume cleanly according to queue settings.
    scope.launch {
      val settings = repository.getSettings()
      applySettingsToLimiters(settings)
      val tasks = repository.getAllTasks()
      var hasActiveTorrents = false
      tasks.forEach { entry ->
        val t = entry.task
        if (t.status == DownloadStatus.DOWNLOADING) {
          val nextStatus = if (settings.autoStartQueue) DownloadStatus.QUEUED else DownloadStatus.PAUSED
          repository.updateTaskStatus(t.id, nextStatus, seeding = false, forced = false, note = null)
        } else if (t.status == DownloadStatus.COMPLETED && t.isSeeding && t.sourceType != DownloadSourceType.HTTP) {
          hasActiveTorrents = true
        }
      }
      if (hasActiveTorrents) {
        torrentEngine.ensureStarted()
      }
      reconcileQueueNow()
    }

    // 500ms telemetry, torrent polling, 8s moving-average speed history, scheduler, and network guard tick
    scope.launch {
      var tickCount = 0
      val windowSamples = 16 // 16 * 500ms = 8 seconds rolling average
      val maxChartPoints = 60 // 30 seconds timeline
      val rawDlWindow = ArrayDeque<Long>(windowSamples)
      val rawUlWindow = ArrayDeque<Long>(windowSamples)
      val chartHistory = ArrayDeque<SpeedSamplePoint>(maxChartPoints)

      while (isActive) {
        try {
          val tasks = repository.getAllTasks().map { it.task }
          var totalDl = 0L
          var totalUl = 0L

          tasks.forEach { task ->
            val isTorrent = task.sourceType != DownloadSourceType.HTTP
            if (isTorrent && (task.status == DownloadStatus.DOWNLOADING || task.isSeeding)) {
              val stats = torrentEngine.queryLiveStats(task)
              if (stats != null) {
                totalDl += stats.downloadBps
                totalUl += stats.uploadBps
                liveMetricsMap[task.id] =
                  LiveTransferMetrics(
                    downloadedBytes = stats.downloadedBytes,
                    totalBytes = stats.totalBytes,
                    downloadSpeedBps = stats.downloadBps,
                    uploadSpeedBps = stats.uploadBps,
                    note = stats.stateNote,
                  )
                if (tickCount % 3 == 0) {
                  val targetTotal = if (stats.totalBytes > 0L) stats.totalBytes else task.totalBytes
                  val targetNote = stats.stateNote ?: task.statusNote
                  if (
                    stats.downloadedBytes != task.downloadedBytes ||
                      targetTotal != task.totalBytes ||
                      targetNote != task.statusNote
                  ) {
                    repository.updateTaskProgress(
                      id = task.id,
                      downloadedBytes = stats.downloadedBytes,
                      totalBytes = targetTotal,
                      statusNote = targetNote,
                    )
                  }
                }
              }
            } else if (task.status == DownloadStatus.DOWNLOADING && !isTorrent) {
              val metrics = liveMetricsMap[task.id]
              if (metrics != null) {
                totalDl += metrics.downloadSpeedBps
              } else {
                totalDl += httpRunner.getSpeedBps(task.id)
              }
            }
          }

          if (rawDlWindow.size >= windowSamples) rawDlWindow.removeFirst()
          if (rawUlWindow.size >= windowSamples) rawUlWindow.removeFirst()
          rawDlWindow.addLast(totalDl)
          rawUlWindow.addLast(totalUl)

          val avgDl = rawDlWindow.sum() / rawDlWindow.size.coerceAtLeast(1)
          val avgUl = rawUlWindow.sum() / rawUlWindow.size.coerceAtLeast(1)

          if (chartHistory.size >= maxChartPoints) chartHistory.removeFirst()
          chartHistory.addLast(SpeedSamplePoint(avgDownloadBps = avgDl, avgUploadBps = avgUl))

          val pointsList = chartHistory.toList()
          val peakScale = computeNiceSpeedScale(pointsList)

          _speedSnapshot.value =
            GlobalSpeedSnapshot(
              totalDownloadBps = totalDl,
              totalUploadBps = totalUl,
              perTask = liveMetricsMap.toMap(),
              speedHistory =
                SpeedMonitorHistory(
                  currentAvgDownloadBps = avgDl,
                  currentAvgUploadBps = avgUl,
                  peakScaleBps = peakScale,
                  points = pointsList,
                ),
            )

          if (tickCount % 4 == 0 && !isShuttingDown) {
            if (reconcileMutex.tryLock()) {
              try {
                reconcileQueueLocked()
              } finally {
                reconcileMutex.unlock()
              }
            }
          }
          tickCount++
        } catch (ce: CancellationException) {
          throw ce
        } catch (_: Throwable) {
          // Keep telemetry and queue reconciler alive across transient failures
        }
        delay(500L)
      }
    }
  }

  fun registerActivity(activity: Activity) {
    isShuttingDown = false
    synchronized(activitiesLock) {
      liveActivities.add(activity)
      isUiAlive = true
    }
  }

  fun onActivityStarted(activity: Activity) {
    isShuttingDown = false
    synchronized(activitiesLock) {
      liveActivities.add(activity)
      isUiAlive = true
    }
    syncForegroundService(true)
  }

  fun unregisterActivity(activity: Activity) {
    synchronized(activitiesLock) {
      liveActivities.remove(activity)
      isUiAlive = liveActivities.any { !it.isFinishing && !it.isDestroyed }
    }
    if (!isUiAlive && !isShuttingDown) {
      scheduleReconcile()
    }
  }

  fun onAppTaskRemoved() {
    synchronized(activitiesLock) {
      liveActivities.clear()
      isUiAlive = false
    }
  }

  suspend fun shouldKeepForegroundServiceAlive(): Boolean {
    if (isShuttingDown) return false
    if (isUiAlive) return true
    return repository.getAllTasks().any {
      it.task.status == DownloadStatus.DOWNLOADING || it.task.isSeeding
    }
  }

  fun requestExit() {
    isShuttingDown = true
    isUiAlive = false
    scope.launch(NonCancellable) { shutdownAndExitInternal() }
  }

  suspend fun shutdownAndExitInternal() {
    isShuttingDown = true
    isUiAlive = false
    reconcileMutex.withLock {
      httpRunner.cancelAll()
      liveMetricsMap.clear()
      _pendingHttpPrompts.value = emptyList()

      val tasks = repository.getAllTasks().map { it.task }
      tasks.forEach { task ->
        if (task.status == DownloadStatus.DOWNLOADING) {
          if (task.sourceType != DownloadSourceType.HTTP) {
            torrentEngine.pause(task.id)
          }
          repository.updateTaskStatus(
            id = task.id,
            status = DownloadStatus.PAUSED,
            seeding = false,
            forced = false,
            note = null,
          )
        } else if (task.isSeeding) {
          if (task.sourceType != DownloadSourceType.HTTP) {
            torrentEngine.stop(task.id)
          }
          repository.updateTaskStatus(
            id = task.id,
            status = task.status,
            seeding = false,
            forced = false,
            note = task.statusNote,
          )
        }
      }

      torrentEngine.stopSession()
    }

    withContext(Dispatchers.Main.immediate) {
      runCatching {
        appContext.stopService(Intent(appContext, DownloadForegroundService::class.java))
      }
      val toFinish =
        synchronized(activitiesLock) {
          val copy = liveActivities.toList()
          liveActivities.clear()
          copy
        }
      toFinish.forEach { activity ->
        runCatching {
          if (!activity.isFinishing && !activity.isDestroyed) {
            activity.finishAndRemoveTask()
          }
        }
      }
    }
  }

  fun scheduleReconcile() {
    if (isShuttingDown) return
    scope.launch { reconcileQueueNow() }
  }

  private fun removePendingPrompt(taskId: String) {
    _pendingHttpPrompts.update { list -> list.filterNot { it.taskId == taskId } }
  }

  suspend fun submitHttpAuth(taskId: String, username: String, password: String) {
    val prompt = _pendingHttpPrompts.value.firstOrNull { it.taskId == taskId }
    val prev = httpOverrides[taskId] ?: HttpTaskOverrides()
    httpOverrides[taskId] = prev.copy(username = username, password = password)
    removePendingPrompt(taskId)
    startTask(taskId, forceStart = prompt?.wasForceStarted == true)
  }

  suspend fun approveHttpSecurityPrompt(taskId: String) {
    val prompt = _pendingHttpPrompts.value.firstOrNull { it.taskId == taskId }
    val prev = httpOverrides[taskId] ?: HttpTaskOverrides()
    when (prompt) {
      is PendingHttpPrompt.UntrustedSsl ->
        httpOverrides[taskId] =
          prev.copy(
            approvedCertHost = prompt.host,
            approvedCertSha256 = prompt.certSha256,
          )
      is PendingHttpPrompt.InsecureRedirect ->
        httpOverrides[taskId] = prev.copy(allowInsecureRedirect = true)
      else -> Unit
    }
    removePendingPrompt(taskId)
    startTask(taskId, forceStart = prompt?.wasForceStarted == true)
  }

  fun dismissHttpPrompt(taskId: String) {
    removePendingPrompt(taskId)
  }

  suspend fun applySettings(settings: AppSettingsEntity) {
    repository.saveSettings(settings)
    applySettingsToLimiters(settings)
    reconcileQueueNow()
  }

  private fun applySettingsToLimiters(settings: AppSettingsEntity) {
    torrentEngine.applyConcurrencySettings(settings.maxConcurrent)
    if (!settings.speedLimiterEnabled) {
      httpRateLimiter.setLimitBytesPerSec(0L)
      torrentEngine.applyRateLimits(0L, 0L)
    } else {
      val dlBps = toBytesPerSec(settings.downloadLimitValue, settings.downloadLimitUnit)
      val ulBps = toBytesPerSec(settings.uploadLimitValue, settings.uploadLimitUnit)
      httpRateLimiter.setLimitBytesPerSec(dlBps)
      torrentEngine.applyRateLimits(dlBps, ulBps)
    }
  }

  private fun toBytesPerSec(value: Int, unit: SpeedUnit): Long {
    val multiplier = if (unit == SpeedUnit.MB_S) 1_048_576L else 1024L
    return value.toLong().coerceAtLeast(1L) * multiplier
  }

  fun parseTorrentBytes(bytes: ByteArray): ParsedTorrentData? =
    torrentEngine.parseTorrentBytes(bytes)

  suspend fun fetchMagnetMetadata(magnetUri: String, timeoutSeconds: Int = 25): ParsedTorrentData? =
    torrentEngine.fetchMagnetMetadata(magnetUri, timeoutSeconds)

  suspend fun prefetchTaskMetadata(taskId: String): MetadataPrefetchResult {
    val task = repository.getTask(taskId) ?: return MetadataPrefetchResult.TIMED_OUT
    if (task.sourceType == DownloadSourceType.HTTP) return MetadataPrefetchResult.TIMED_OUT
    if (repository.getTorrentFiles(taskId).isNotEmpty()) return MetadataPrefetchResult.READY

    if (torrentEngine.syncMetadataFromActiveHandle(task)) {
      return MetadataPrefetchResult.READY
    }

    if (task.sourceType == DownloadSourceType.TORRENT) {
      val updated = runCatching { torrentEngine.prepareTorrentTaskFromSource(task) }.getOrDefault(task)
      repository.upsertTask(updated)
      return if (repository.getTorrentFiles(taskId).isNotEmpty()) {
        MetadataPrefetchResult.READY
      } else if (updated.status == DownloadStatus.DOWNLOADING || torrentEngine.hasActiveHandle(updated)) {
        MetadataPrefetchResult.STILL_DOWNLOADING
      } else {
        MetadataPrefetchResult.TIMED_OUT
      }
    }

    // If this magnet already has an active transfer in SessionManager, never invoke fetchMagnet()
    // (which would conflict with the running infoHash and time out). Wait briefly for the live handle instead.
    if (torrentEngine.hasActiveHandle(task) || task.status == DownloadStatus.DOWNLOADING) {
      repeat(30) {
        if (repository.getTorrentFiles(taskId).isNotEmpty()) {
          return MetadataPrefetchResult.READY
        }
        val current = repository.getTask(taskId) ?: return MetadataPrefetchResult.TIMED_OUT
        if (torrentEngine.syncMetadataFromActiveHandle(current)) {
          return MetadataPrefetchResult.READY
        }
        if (current.status != DownloadStatus.DOWNLOADING && !torrentEngine.hasActiveHandle(current)) {
          return@repeat
        }
        delay(500L)
      }
      val latestAfterWait = repository.getTask(taskId)
      if (
        latestAfterWait != null &&
          (latestAfterWait.status == DownloadStatus.DOWNLOADING ||
            torrentEngine.hasActiveHandle(latestAfterWait))
      ) {
        return MetadataPrefetchResult.STILL_DOWNLOADING
      }
    }

    val parsed = torrentEngine.fetchMagnetMetadata(task.sourceUrl, timeoutSeconds = 25)
    if (parsed == null) {
      val current = repository.getTask(taskId)
      if (current != null && (torrentEngine.syncMetadataFromActiveHandle(current) || repository.getTorrentFiles(taskId).isNotEmpty())) {
        return MetadataPrefetchResult.READY
      }
      if (current != null && (current.status == DownloadStatus.DOWNLOADING || torrentEngine.hasActiveHandle(current))) {
        return MetadataPrefetchResult.STILL_DOWNLOADING
      }
      return MetadataPrefetchResult.TIMED_OUT
    }

    val latestTask = repository.getTask(taskId) ?: return MetadataPrefetchResult.TIMED_OUT
    val torrentFile = DownloadStorageHelper.torrentFileForTask(appContext, taskId)
    runCatching {
      torrentFile.parentFile?.mkdirs()
      torrentFile.writeBytes(parsed.bencodedBytes)
    }

    val existingSelections = repository.getTorrentFiles(taskId).associate { it.fileIndex to it.selected }
    val fileEntities =
      parsed.files.map { entry ->
        TorrentFileEntity(
          taskId = taskId,
          fileIndex = entry.fileIndex,
          relativePath = entry.relativePath,
          sizeBytes = entry.sizeBytes,
          downloadedBytes = 0L,
          selected = existingSelections[entry.fileIndex] ?: true,
        )
      }
    if (fileEntities.isNotEmpty() && existingSelections.isEmpty()) {
      repository.replaceTorrentFiles(taskId, fileEntities)
    }
    val mergedTrackers =
      (StringListJson.decode(latestTask.trackersJson) + parsed.trackers)
        .distinct()
        .ifEmpty { listOf("udp://tracker.opentrackr.org:1337/announce") }
    val selectedTotal =
      repository.getTorrentFiles(taskId).filter { it.selected }.sumOf { it.sizeBytes }
    repository.upsertTask(
      latestTask.copy(
        fileName = parsed.name.ifBlank { latestTask.fileName },
        infoHash = parsed.infoHashHex.ifEmpty { latestTask.infoHash },
        torrentFilePath = if (torrentFile.exists()) torrentFile.absolutePath else latestTask.torrentFilePath,
        totalBytes = if (selectedTotal > 0L) selectedTotal else parsed.totalBytes,
        trackersJson = StringListJson.encode(mergedTrackers),
      )
    )
    return if (fileEntities.isNotEmpty()) MetadataPrefetchResult.READY else MetadataPrefetchResult.TIMED_OUT
  }

  suspend fun addTasks(
    newTasks: List<DownloadTaskEntity>,
    preselectedFilesByTaskId: Map<String, List<TorrentFileEntity>> = emptyMap(),
    startImmediately: Boolean,
  ) {
    // Synchronously normalize magnet hashes/trackers before any Room write so concurrent
    // reconcilers never observe a newly added magnet task with a null infoHash.
    val enrichedInitial =
      newTasks.map { task ->
        if (task.sourceType != DownloadSourceType.HTTP &&
          task.sourceUrl.startsWith("magnet:", ignoreCase = true)
        ) {
          val hash = task.infoHash?.takeIf { it.length == 40 } ?: TorrentEngine.extractMagnetInfoHash(task.sourceUrl)
          val magnetTrackers = TorrentEngine.extractMagnetTrackers(task.sourceUrl)
          val existingTrackers = StringListJson.decode(task.trackersJson)
          val mergedTrackers = (existingTrackers + magnetTrackers).distinct()
          task.copy(
            infoHash = hash ?: task.infoHash,
            trackersJson = if (mergedTrackers.isNotEmpty()) StringListJson.encode(mergedTrackers) else task.trackersJson,
          )
        } else {
          task
        }
      }

    val torrentSourceNeedsPrep =
      enrichedInitial.filter { task ->
        task.sourceType != DownloadSourceType.HTTP &&
          !task.sourceUrl.startsWith("magnet:", ignoreCase = true)
      }

    if (torrentSourceNeedsPrep.isEmpty()) {
      reconcileMutex.withLock {
        repository.upsertTasks(enrichedInitial)
        enrichedInitial.forEach { task ->
          val preselected = preselectedFilesByTaskId[task.id]
          if (!preselected.isNullOrEmpty()) {
            repository.replaceTorrentFiles(task.id, preselected)
          }
        }
        val launchedIds = mutableSetOf<String>()
        if (startImmediately) {
          enrichedInitial.forEach { task ->
            if (startTaskLocked(task.id, forceStart = false)) {
              launchedIds.add(task.id)
            }
          }
        }
        reconcileQueueLocked(skipLaunchIds = launchedIds)
      }
      return
    }

    reconcileMutex.withLock {
      repository.upsertTasks(enrichedInitial)
      enrichedInitial.forEach { task ->
        val preselected = preselectedFilesByTaskId[task.id]
        if (!preselected.isNullOrEmpty()) {
          repository.replaceTorrentFiles(task.id, preselected)
        }
      }
    }

    val preparedTorrents =
      torrentSourceNeedsPrep.map { task ->
        runCatching { torrentEngine.prepareTorrentTaskFromSource(task) }.getOrDefault(task)
      }

    reconcileMutex.withLock {
      val merged =
        preparedTorrents.map { prep ->
          val latest = repository.getTask(prep.id) ?: prep
          latest.copy(
            fileName = prep.fileName,
            infoHash = prep.infoHash ?: latest.infoHash,
            torrentFilePath = prep.torrentFilePath ?: latest.torrentFilePath,
            totalBytes = if (prep.totalBytes > 0L) prep.totalBytes else latest.totalBytes,
            trackersJson = prep.trackersJson,
            statusNote = prep.statusNote ?: latest.statusNote,
          )
        }
      repository.upsertTasks(merged)
      val launchedIds = mutableSetOf<String>()
      if (startImmediately) {
        enrichedInitial.forEach { task ->
          if (startTaskLocked(task.id, forceStart = false)) {
            launchedIds.add(task.id)
          }
        }
      }
      reconcileQueueLocked(skipLaunchIds = launchedIds)
    }
  }

  suspend fun startTask(taskId: String, forceStart: Boolean) {
    if (isShuttingDown) return
    reconcileMutex.withLock {
      val launched = startTaskLocked(taskId, forceStart)
      reconcileQueueLocked(skipLaunchIds = if (launched) setOf(taskId) else emptySet())
    }
  }

  private suspend fun startTaskLocked(taskId: String, forceStart: Boolean): Boolean {
    val task = repository.getTask(taskId) ?: return false
    if (task.status == DownloadStatus.COMPLETED && task.sourceType != DownloadSourceType.HTTP) {
      repository.upsertTask(task.copy(isSeeding = true, forceStarted = forceStart, statusNote = null))
      torrentEngine.startOrResume(task, startPaused = false)
      return true
    }
    if (task.status == DownloadStatus.COMPLETED) return false

    val settings = repository.getSettings()
    val maxSlots = settings.maxConcurrent.coerceIn(1, 32)
    val blockedByMetered = !forceStart && settings.pauseOnMetered && isMeteredNetwork()
    val blockedByScheduler = !forceStart && settings.schedulerEnabled && !isInsideScheduleWindow(settings)

    if (blockedByMetered || blockedByScheduler) {
      repository.upsertTask(
        task.copy(
          status = DownloadStatus.QUEUED,
          forceStarted = false,
          statusNote = if (blockedByMetered) "Waiting for unmetered network" else "Waiting for scheduler",
        )
      )
      return false
    }

    val activeOtherCount =
      repository.getAllTasks().count { it.task.id != taskId && it.task.status == DownloadStatus.DOWNLOADING }

    if (!forceStart && activeOtherCount >= maxSlots) {
      repository.upsertTask(
        task.copy(
          status = DownloadStatus.QUEUED,
          forceStarted = false,
          isSeeding = false,
          statusNote = null,
        )
      )
      return false
    }

    repository.upsertTask(
      task.copy(
        status = DownloadStatus.DOWNLOADING,
        forceStarted = forceStart,
        isSeeding = false,
        statusNote = null,
      )
    )
    launchActiveTask(task.copy(status = DownloadStatus.DOWNLOADING, forceStarted = forceStart))
    return true
  }

  suspend fun pauseTask(taskId: String) {
    reconcileMutex.withLock {
      val task = repository.getTask(taskId) ?: return@withLock
      liveMetricsMap.remove(taskId)
      removePendingPrompt(taskId)
      if (task.sourceType == DownloadSourceType.HTTP) {
        httpRunner.cancel(taskId)
      } else {
        torrentEngine.pause(taskId)
      }
      if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.QUEUED) {
        repository.upsertTask(
          task.copy(
            status = DownloadStatus.PAUSED,
            forceStarted = false,
            isSeeding = false,
          )
        )
      }
      reconcileQueueLocked()
    }
  }

  suspend fun stopTask(taskId: String) {
    reconcileMutex.withLock {
      val task = repository.getTask(taskId) ?: return@withLock
      liveMetricsMap.remove(taskId)
      removePendingPrompt(taskId)
      if (task.sourceType == DownloadSourceType.HTTP) {
        httpRunner.cancel(taskId)
      } else {
        torrentEngine.stop(taskId)
      }
      if (task.status == DownloadStatus.COMPLETED && task.sourceType != DownloadSourceType.HTTP) {
        repository.upsertTask(task.copy(isSeeding = false, forceStarted = false, statusNote = null))
      } else if (task.status != DownloadStatus.COMPLETED) {
        repository.upsertTask(
          task.copy(
            status = DownloadStatus.STOPPED,
            forceStarted = false,
            isSeeding = false,
            statusNote = null,
          )
        )
      }
      reconcileQueueLocked()
    }
  }

  suspend fun startAllEligible() {
    reconcileMutex.withLock {
      val tasks = repository.getAllTasks().map { it.task }
      val settings = repository.getSettings()
      val maxSlots = settings.maxConcurrent.coerceIn(1, 32)
      val blockedByMetered = settings.pauseOnMetered && isMeteredNetwork()
      val blockedByScheduler = settings.schedulerEnabled && !isInsideScheduleWindow(settings)

      var running = tasks.count { it.status == DownloadStatus.DOWNLOADING }
      val launchedIds = mutableSetOf<String>()
      for (task in tasks) {
        val eligible =
          task.status == DownloadStatus.PAUSED ||
            task.status == DownloadStatus.STOPPED ||
            task.status == DownloadStatus.QUEUED ||
            task.status == DownloadStatus.FAILED
        if (!eligible) continue

        if (!blockedByMetered && !blockedByScheduler && running < maxSlots) {
          running++
          val started = task.copy(status = DownloadStatus.DOWNLOADING, forceStarted = false, statusNote = null)
          repository.upsertTask(started)
          launchActiveTask(started)
          launchedIds.add(started.id)
        } else {
          repository.upsertTask(
            task.copy(
              status = DownloadStatus.QUEUED,
              forceStarted = false,
              statusNote =
                when {
                  blockedByMetered -> "Waiting for unmetered network"
                  blockedByScheduler -> "Waiting for scheduler"
                  else -> null
                },
            )
          )
        }
      }
      reconcileQueueLocked(skipLaunchIds = launchedIds)
    }
  }

  suspend fun stopAllActive() {
    val tasks = repository.getAllTasks().map { it.task }
    tasks.forEach { task ->
      if (
        task.status == DownloadStatus.DOWNLOADING ||
          task.status == DownloadStatus.PAUSED ||
          task.status == DownloadStatus.QUEUED ||
          (task.status == DownloadStatus.COMPLETED && task.isSeeding)
      ) {
        stopTask(task.id)
      }
    }
  }

  suspend fun redownload(taskIds: Set<String>) {
    reconcileMutex.withLock {
      val launchedIds = mutableSetOf<String>()
      taskIds.forEach { id ->
        val task = repository.getTask(id) ?: return@forEach
        liveMetricsMap.remove(id)
        removePendingPrompt(id)
        if (task.sourceType == DownloadSourceType.HTTP) {
          httpRunner.cancel(id)
          repository.replaceSegments(id, emptyList())
          DownloadStorageHelper.deleteStagingAndTorrentMetaOnly(appContext, id)
        } else {
          torrentEngine.remove(id, deleteFiles = true)
          DownloadStorageHelper.taskStagingDir(appContext, id).deleteRecursively()
        }
        repository.upsertTask(
          task.copy(
            status = DownloadStatus.QUEUED,
            downloadedBytes = 0L,
            isSeeding = false,
            forceStarted = false,
            statusNote = null,
          )
        )
        if (startTaskLocked(id, forceStart = false)) {
          launchedIds.add(id)
        }
      }
      reconcileQueueLocked(skipLaunchIds = launchedIds)
    }
  }

  suspend fun forceRecheck(taskIds: Set<String>) {
    taskIds.forEach { id ->
      val task = repository.getTask(id) ?: return@forEach
      if (task.sourceType != DownloadSourceType.HTTP) {
        torrentEngine.forceRecheck(id)
      }
    }
  }

  suspend fun updateTrackers(taskId: String, trackers: List<String>) {
    repository.getTask(taskId) ?: return
    repository.updateTaskTrackers(taskId, StringListJson.encode(trackers))
    torrentEngine.updateTrackers(taskId, trackers)
  }

  suspend fun updateTorrentFilesSelection(taskId: String, files: List<TorrentFileUi>) {
    val entities = repository.getTorrentFiles(taskId)
    if (entities.isEmpty()) return
    val map = files.associate { it.id to it.selected }
    val updated =
      entities.map { entity ->
        val uiId = "$taskId:${entity.fileIndex}"
        val sel = map[uiId] ?: map["f-$taskId-${entity.fileIndex}"] ?: entity.selected
        entity.copy(selected = sel)
      }
    val newlyEnabled = entities.zip(updated).any { (old, new) -> !old.selected && new.selected }
    repository.replaceTorrentFiles(taskId, updated)

    val task = repository.getTask(taskId)
    torrentEngine.updateFileSelection(taskId, updated, taskFallback = task)

    val selectedTotal = updated.filter { it.selected }.sumOf { it.sizeBytes }
    if (task != null) {
      repository.updateTaskTotalBytes(taskId, selectedTotal)
      if (newlyEnabled && task.status == DownloadStatus.COMPLETED && selectedTotal > task.downloadedBytes) {
        repository.updateTaskStatus(
          id = taskId,
          status = DownloadStatus.DOWNLOADING,
          seeding = false,
          forced = task.forceStarted,
          note = null,
        )
        torrentEngine.startOrResume(
          task.copy(status = DownloadStatus.DOWNLOADING, totalBytes = selectedTotal),
          startPaused = false,
        )
        reconcileQueueNow()
      }
    }
  }

  suspend fun updateSegmentsCount(taskId: String, segments: Int) {
    repository.getTask(taskId) ?: return
    repository.updateTaskSegments(taskId, segments.coerceIn(1, 32))
  }

  suspend fun updateLocation(targetIds: Set<String>, savePath: String, saveTreeUri: String?) {
    targetIds.forEach { id ->
      val task = repository.getTask(id) ?: return@forEach
      repository.updateTaskLocation(id, savePath, saveTreeUri ?: task.saveTreeUri)
    }
  }

  suspend fun removeTasks(targetIds: Set<String>, deleteFiles: Boolean) {
    targetIds.forEach { id ->
      liveMetricsMap.remove(id)
      removePendingPrompt(id)
      httpOverrides.remove(id)
      val task = repository.getTask(id) ?: return@forEach
      if (task.sourceType == DownloadSourceType.HTTP) {
        httpRunner.cancel(id)
      } else {
        torrentEngine.remove(id, deleteFiles = deleteFiles)
      }
      if (deleteFiles) {
        val exported = StringListJson.decode(task.exportedUrisJson)
        DownloadStorageHelper.deleteTaskFiles(appContext, id, exported)
      } else {
        DownloadStorageHelper.deleteStagingAndTorrentMetaOnly(appContext, id)
      }
    }
    repository.deleteTasksByIds(targetIds.toList())
    reconcileQueueNow()
  }

  suspend fun reorderTasks(orderedIds: List<String>) {
    val current = repository.getAllTasks().map { it.task }.associateBy { it.id }
    val updated =
      orderedIds.mapIndexedNotNull { idx, id ->
        current[id]?.copy(sortOrder = idx)
      }
    if (updated.isNotEmpty()) {
      repository.upsertTasks(updated)
    }
  }

  private suspend fun reconcileQueueNow() {
    reconcileMutex.withLock {
      reconcileQueueLocked()
    }
  }

  private suspend fun reconcileQueueLocked(skipLaunchIds: Set<String> = emptySet()) {
    if (isShuttingDown) return
    val settings = repository.getSettings()
    val maxSlots = settings.maxConcurrent.coerceIn(1, 32)
    torrentEngine.applyConcurrencySettings(maxSlots)
    val tasks = repository.getAllTasks().map { it.task }
    val isMetered = isMeteredNetwork()
    val outsideWindow = settings.schedulerEnabled && !isInsideScheduleWindow(settings)
    val shouldPauseRegular = (settings.pauseOnMetered && isMetered) || outsideWindow

    if (shouldPauseRegular) {
      tasks.forEach { task ->
        if (task.status == DownloadStatus.DOWNLOADING && !task.forceStarted) {
          if (task.sourceType == DownloadSourceType.HTTP) httpRunner.cancel(task.id)
          else torrentEngine.pause(task.id)
          liveMetricsMap.remove(task.id)
          repository.upsertTask(
            task.copy(
              status = DownloadStatus.QUEUED,
              statusNote =
                if (settings.pauseOnMetered && isMetered) "Paused on metered network"
                else "Outside scheduler window",
            )
          )
        }
      }
    }

    var refreshed = repository.getAllTasks().map { it.task }
    val currentDownloading = refreshed.filter { it.status == DownloadStatus.DOWNLOADING }
    if (currentDownloading.size > maxSlots) {
      var excessCount = currentDownloading.size - maxSlots
      val demoteCandidates = currentDownloading.filter { !it.forceStarted }.reversed()
      for (excess in demoteCandidates) {
        if (excessCount <= 0) break
        if (excess.sourceType == DownloadSourceType.HTTP) httpRunner.cancel(excess.id)
        else torrentEngine.pause(excess.id)
        liveMetricsMap.remove(excess.id)
        repository.upsertTask(
          excess.copy(
            status = DownloadStatus.QUEUED,
            forceStarted = false,
            statusNote = null,
          )
        )
        excessCount--
      }
      refreshed = repository.getAllTasks().map { it.task }
    }

    var activeNonForcedOrTotal = refreshed.count { it.status == DownloadStatus.DOWNLOADING }

    // Ensure tasks marked DOWNLOADING actually have an active worker running
    refreshed.forEach { task ->
      if (task.id in skipLaunchIds) return@forEach
      if (task.status == DownloadStatus.DOWNLOADING) {
        launchActiveTask(task)
      } else if (task.status == DownloadStatus.COMPLETED && task.isSeeding && task.sourceType != DownloadSourceType.HTTP) {
        if (!torrentEngine.isAdding(task.id)) {
          torrentEngine.startOrResume(task, startPaused = false)
        }
      }
    }

    // Promote QUEUED tasks up to maxConcurrent when network & scheduler allow
    if (settings.autoStartQueue && !shouldPauseRegular) {
      refreshed
        .filter { it.status == DownloadStatus.QUEUED }
        .forEach { queued ->
          if (activeNonForcedOrTotal < maxSlots) {
            activeNonForcedOrTotal++
            val promoted = queued.copy(status = DownloadStatus.DOWNLOADING, statusNote = null)
            repository.upsertTask(promoted)
            launchActiveTask(promoted)
          }
        }
    }

    // Manage Foreground Service notification: keep alive while app is open OR transfers run
    val anyActive =
      repository.getAllTasks().any {
        it.task.status == DownloadStatus.DOWNLOADING || it.task.isSeeding
      }
    syncForegroundService(!isShuttingDown && (isUiAlive || anyActive))
  }

  private suspend fun launchActiveTask(task: DownloadTaskEntity) {
    if (task.sourceType == DownloadSourceType.HTTP) {
      if (!httpRunner.isRunning(task.id)) {
        httpRunner.start(task, scope)
      }
    } else if (!torrentEngine.isAdding(task.id)) {
      torrentEngine.startOrResume(task, startPaused = false)
    }
  }

  private fun syncForegroundService(shouldRun: Boolean) {
    val intent = Intent(appContext, DownloadForegroundService::class.java)
    if (shouldRun && !isShuttingDown) {
      if (!DownloadForegroundService.isRunning) {
        intent.action = DownloadForegroundService.ACTION_START
        runCatching {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.startForegroundService(intent)
          } else {
            appContext.startService(intent)
          }
        }
      }
    } else if (DownloadForegroundService.isRunning) {
      runCatching { appContext.stopService(intent) }
    }
  }

  private fun isMeteredNetwork(): Boolean =
    runCatching {
      val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      cm?.isActiveNetworkMetered == true
    }.getOrDefault(false)

  private fun isInsideScheduleWindow(settings: AppSettingsEntity): Boolean {
    val cal = Calendar.getInstance()
    val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val startMin = settings.scheduleStartHour * 60 + settings.scheduleStartMinute
    val endMin = settings.scheduleEndHour * 60 + settings.scheduleEndMinute
    return when {
      startMin == endMin -> true
      startMin < endMin -> nowMin in startMin until endMin
      else -> nowMin >= startMin || nowMin < endMin
    }
  }

  fun toUiModel(
    entity: DownloadTaskEntity,
    torrentFiles: List<TorrentFileEntity>,
    live: LiveTransferMetrics?,
  ): DownloadItemUi {
    val dlBytes = live?.downloadedBytes ?: entity.downloadedBytes
    val totalBytes = (live?.totalBytes ?: entity.totalBytes).coerceAtLeast(0L)
    val progress =
      when {
        entity.status == DownloadStatus.COMPLETED -> 1f
        totalBytes > 0L -> (dlBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
        else -> 0f
      }
    val dlSpeed = live?.downloadSpeedBps ?: 0L
    val ulSpeed = live?.uploadSpeedBps ?: 0L

    val speedLabel =
      when {
        entity.status == DownloadStatus.COMPLETED && entity.isSeeding ->
          "↑ ${formatTransferRate(ulSpeed)}"
        entity.status == DownloadStatus.DOWNLOADING -> formatTransferRate(dlSpeed)
        else -> "0 B/s"
      }

    val etaLabel =
      when {
        entity.status == DownloadStatus.COMPLETED && entity.isSeeding ->
          if (entity.forceStarted) "Seeding (Force)" else "Seeding"
        entity.status == DownloadStatus.COMPLETED -> "Completed"
        entity.status == DownloadStatus.DOWNLOADING && totalBytes > 0L ->
          formatEtaSeconds((totalBytes - dlBytes).coerceAtLeast(0L), dlSpeed)
        entity.status == DownloadStatus.DOWNLOADING -> "Downloading"
        entity.status == DownloadStatus.PAUSED -> "Paused"
        entity.status == DownloadStatus.STOPPED -> "Stopped"
        entity.status == DownloadStatus.QUEUED -> "Queued"
        else -> "Failed"
      }

    return DownloadItemUi(
      id = entity.id,
      fileName = entity.fileName,
      sourceHost = entity.sourceHost,
      sourceUrl = entity.sourceUrl,
      savePath = entity.savePath,
      sourceType = entity.sourceType,
      status = entity.status,
      downloadedLabel = formatTransferBytes(dlBytes),
      totalLabel = if (totalBytes > 0L) formatTransferBytes(totalBytes) else "—",
      totalBytesApprox = totalBytes,
      progress = progress,
      speedLabel = speedLabel,
      etaLabel = etaLabel,
      segments = entity.segments,
      trackers = StringListJson.decode(entity.trackersJson),
      torrentFiles =
        torrentFiles.map { tf ->
          TorrentFileUi(
            id = "${entity.id}:${tf.fileIndex}",
            relativePath = tf.relativePath,
            sizeLabel = formatTransferBytes(tf.sizeBytes),
            selected = tf.selected,
            sizeBytes = tf.sizeBytes,
          )
        },
      isSeeding = entity.isSeeding,
      forceStarted = entity.forceStarted,
      statusNote = live?.note ?: entity.statusNote,
    )
  }

  private fun computeNiceSpeedScale(points: List<SpeedSamplePoint>): Long {
    val maxBps = points.maxOfOrNull { maxOf(it.avgDownloadBps, it.avgUploadBps) } ?: 0L
    val target = (maxBps * 1.15).toLong()
    val tiers =
      longArrayOf(
        131_072L, // 128 KB/s
        262_144L, // 256 KB/s
        524_288L, // 512 KB/s
        1_048_576L, // 1 MB/s
        2_097_152L, // 2 MB/s
        5_242_880L, // 5 MB/s
        10_485_760L, // 10 MB/s
        26_214_400L, // 25 MB/s
        52_428_800L, // 50 MB/s
        104_857_600L, // 100 MB/s
        262_144_000L, // 250 MB/s
      )
    return tiers.firstOrNull { it >= target } ?: maxOf(target, 262_144_000L)
  }

  companion object {
    @Volatile private var instance: DownloadEngine? = null

    fun getInstance(context: Context): DownloadEngine =
      instance
        ?: synchronized(this) {
          instance ?: DownloadEngine(context.applicationContext).also { instance = it }
        }
  }
}
