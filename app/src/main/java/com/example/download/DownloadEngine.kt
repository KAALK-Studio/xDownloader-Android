package com.example.download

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
import com.example.ui.model.SpeedUnit
import com.example.ui.model.TorrentFileUi
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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
)

/**
 * Application-scoped download engine coordinating:
 * - Room task & settings persistence
 * - Multi-segment HTTP/HTTPS downloads with work-stealing
 * - BitTorrent & Magnet transfers via jlibtorrent
 * - Scheduler active window, max concurrent slots, metered network guard, and speed limits
 * - Android Foreground Service lifecycle while transfers or seeding run
 */
class DownloadEngine private constructor(private val appContext: Context) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  val repository: DownloadRepository = DownloadRepository(AppDatabase.getInstance(appContext).downloadDao())

  private val httpRateLimiter = TokenBucketRateLimiter()
  private val liveMetricsMap = ConcurrentHashMap<String, LiveTransferMetrics>()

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
        repository.upsertTask(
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
        val task = repository.getTask(taskId) ?: return@HttpDownloadRunner
        val exports =
          if (exportedUri != null) (StringListJson.decode(task.exportedUrisJson) + exportedUri).distinct()
          else StringListJson.decode(task.exportedUrisJson)
        repository.upsertTask(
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
        repository.updateTaskStatus(
          id = taskId,
          status = DownloadStatus.FAILED,
          seeding = false,
          forced = false,
          note = errorMessage,
        )
        scheduleReconcile()
      },
      onHandoffToTorrent = { taskId, torrentBytes, fileName ->
        liveMetricsMap.remove(taskId)
        val current = repository.getTask(taskId) ?: return@HttpDownloadRunner
        val localTorrent = DownloadStorageHelper.torrentFileForTask(appContext, taskId)
        localTorrent.parentFile?.mkdirs()
        localTorrent.writeBytes(torrentBytes)
        val updated =
          torrentEngine.prepareTorrentTaskFromSource(
            current.copy(
              sourceType = DownloadSourceType.TORRENT,
              fileName = fileName,
              torrentFilePath = localTorrent.absolutePath,
            )
          )
        repository.upsertTask(updated)
        torrentEngine.startOrResume(updated, startPaused = false)
        scheduleReconcile()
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

    // 500ms telemetry, torrent polling, scheduler, and metered-network coordinator tick
    scope.launch {
      var tickCount = 0
      while (isActive) {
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
                if (
                  stats.downloadedBytes != task.downloadedBytes ||
                    (stats.totalBytes > 0L && stats.totalBytes != task.totalBytes) ||
                    stats.stateNote != task.statusNote
                ) {
                  repository.upsertTask(
                    task.copy(
                      downloadedBytes = stats.downloadedBytes,
                      totalBytes = if (stats.totalBytes > 0L) stats.totalBytes else task.totalBytes,
                      statusNote = stats.stateNote ?: task.statusNote,
                    )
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

        _speedSnapshot.value =
          GlobalSpeedSnapshot(
            totalDownloadBps = totalDl,
            totalUploadBps = totalUl,
            perTask = liveMetricsMap.toMap(),
          )

        if (tickCount % 4 == 0) {
          reconcileQueueNow()
        }
        tickCount++
        delay(500L)
      }
    }
  }

  fun scheduleReconcile() {
    scope.launch { reconcileQueueNow() }
  }

  suspend fun applySettings(settings: AppSettingsEntity) {
    repository.saveSettings(settings)
    applySettingsToLimiters(settings)
    reconcileQueueNow()
  }

  private fun applySettingsToLimiters(settings: AppSettingsEntity) {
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

  suspend fun addTasks(newTasks: List<DownloadTaskEntity>, startImmediately: Boolean) {
    val prepared =
      newTasks.map { task ->
        if (task.sourceType != DownloadSourceType.HTTP) {
          torrentEngine.prepareTorrentTaskFromSource(task)
        } else {
          task
        }
      }
    repository.upsertTasks(prepared)
    if (startImmediately) {
      prepared.forEach { task ->
        startTask(task.id, forceStart = false)
      }
    }
    reconcileQueueNow()
  }

  suspend fun startTask(taskId: String, forceStart: Boolean) {
    val task = repository.getTask(taskId) ?: return
    if (task.status == DownloadStatus.COMPLETED && task.sourceType != DownloadSourceType.HTTP) {
      repository.upsertTask(task.copy(isSeeding = true, forceStarted = forceStart, statusNote = null))
      torrentEngine.startOrResume(task, startPaused = false)
      reconcileQueueNow()
      return
    }
    if (task.status == DownloadStatus.COMPLETED) return

    val settings = repository.getSettings()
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
      reconcileQueueNow()
      return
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
    reconcileQueueNow()
  }

  suspend fun pauseTask(taskId: String) {
    val task = repository.getTask(taskId) ?: return
    liveMetricsMap.remove(taskId)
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
    reconcileQueueNow()
  }

  suspend fun stopTask(taskId: String) {
    val task = repository.getTask(taskId) ?: return
    liveMetricsMap.remove(taskId)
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
    reconcileQueueNow()
  }

  suspend fun startAllEligible() {
    val tasks = repository.getAllTasks().map { it.task }
    val settings = repository.getSettings()
    val blockedByMetered = settings.pauseOnMetered && isMeteredNetwork()
    val blockedByScheduler = settings.schedulerEnabled && !isInsideScheduleWindow(settings)

    var running = tasks.count { it.status == DownloadStatus.DOWNLOADING }
    for (task in tasks) {
      val eligible =
        task.status == DownloadStatus.PAUSED ||
          task.status == DownloadStatus.STOPPED ||
          task.status == DownloadStatus.QUEUED ||
          task.status == DownloadStatus.FAILED
      if (!eligible) continue

      if (!blockedByMetered && !blockedByScheduler && running < settings.maxConcurrent) {
        running++
        repository.upsertTask(
          task.copy(status = DownloadStatus.DOWNLOADING, forceStarted = false, statusNote = null)
        )
        launchActiveTask(task.copy(status = DownloadStatus.DOWNLOADING))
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
    reconcileQueueNow()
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
    taskIds.forEach { id ->
      val task = repository.getTask(id) ?: return@forEach
      liveMetricsMap.remove(id)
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
          status = DownloadStatus.DOWNLOADING,
          downloadedBytes = 0L,
          isSeeding = false,
          forceStarted = false,
          statusNote = null,
        )
      )
      startTask(id, forceStart = false)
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
    val task = repository.getTask(taskId) ?: return
    repository.upsertTask(task.copy(trackersJson = StringListJson.encode(trackers)))
    if (task.sourceType != DownloadSourceType.HTTP) {
      torrentEngine.updateTrackers(taskId, trackers)
    }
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
    repository.replaceTorrentFiles(taskId, updated)
    torrentEngine.updateFileSelection(taskId, updated)
    val selectedTotal = updated.filter { it.selected }.sumOf { it.sizeBytes }
    val task = repository.getTask(taskId)
    if (task != null && selectedTotal > 0L) {
      repository.upsertTask(task.copy(totalBytes = selectedTotal))
    }
  }

  suspend fun updateSegmentsCount(taskId: String, segments: Int) {
    val task = repository.getTask(taskId) ?: return
    repository.upsertTask(task.copy(segments = segments.coerceIn(1, 32)))
  }

  suspend fun updateLocation(targetIds: Set<String>, savePath: String, saveTreeUri: String?) {
    targetIds.forEach { id ->
      val task = repository.getTask(id) ?: return@forEach
      repository.upsertTask(
        task.copy(
          savePath = savePath,
          saveTreeUri = saveTreeUri ?: task.saveTreeUri,
        )
      )
    }
  }

  suspend fun removeTasks(targetIds: Set<String>, deleteFiles: Boolean) {
    targetIds.forEach { id ->
      liveMetricsMap.remove(id)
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
    val settings = repository.getSettings()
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

    val refreshed = repository.getAllTasks().map { it.task }
    var activeNonForcedOrTotal = refreshed.count { it.status == DownloadStatus.DOWNLOADING }

    // Ensure tasks marked DOWNLOADING actually have an active worker running
    refreshed.forEach { task ->
      if (task.status == DownloadStatus.DOWNLOADING) {
        launchActiveTask(task)
      } else if (task.status == DownloadStatus.COMPLETED && task.isSeeding && task.sourceType != DownloadSourceType.HTTP) {
        torrentEngine.startOrResume(task, startPaused = false)
      }
    }

    // Promote QUEUED tasks up to maxConcurrent when network & scheduler allow
    if (settings.autoStartQueue && !shouldPauseRegular) {
      refreshed
        .filter { it.status == DownloadStatus.QUEUED }
        .forEach { queued ->
          if (activeNonForcedOrTotal < settings.maxConcurrent) {
            activeNonForcedOrTotal++
            val promoted = queued.copy(status = DownloadStatus.DOWNLOADING, statusNote = null)
            repository.upsertTask(promoted)
            launchActiveTask(promoted)
          }
        }
    }

    // Manage Foreground Service notification
    val anyActive =
      repository.getAllTasks().any {
        it.task.status == DownloadStatus.DOWNLOADING || it.task.isSeeding
      }
    syncForegroundService(anyActive)
  }

  private suspend fun launchActiveTask(task: DownloadTaskEntity) {
    if (task.sourceType == DownloadSourceType.HTTP) {
      if (!httpRunner.isRunning(task.id)) {
        httpRunner.start(task, scope)
      }
    } else {
      torrentEngine.startOrResume(task, startPaused = false)
    }
  }

  private fun syncForegroundService(active: Boolean) {
    val intent = Intent(appContext, DownloadForegroundService::class.java)
    if (active) {
      intent.action = DownloadForegroundService.ACTION_START
      runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          appContext.startForegroundService(intent)
        } else {
          appContext.startService(intent)
        }
      }
    } else {
      intent.action = DownloadForegroundService.ACTION_STOP
      runCatching { appContext.startService(intent) }
    }
  }

  private fun isMeteredNetwork(): Boolean {
    val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    return cm?.isActiveNetworkMetered == true
  }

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
          )
        },
      isSeeding = entity.isSeeding,
      forceStarted = entity.forceStarted,
      statusNote = live?.note ?: entity.statusNote,
    )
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
