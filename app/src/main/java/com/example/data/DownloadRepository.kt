package com.example.data

import com.example.ui.model.DownloadStatus
import kotlinx.coroutines.flow.Flow

class DownloadRepository(private val dao: DownloadDao) {
  val allTasksFlow: Flow<List<DownloadTaskWithDetails>> = dao.observeAllTasks()
  val settingsFlow: Flow<AppSettingsEntity?> = dao.observeSettings()

  suspend fun getAllTasks(): List<DownloadTaskWithDetails> = dao.getAllTasks()

  suspend fun getTaskWithDetails(id: String): DownloadTaskWithDetails? = dao.getTaskWithDetails(id)

  suspend fun getTask(id: String): DownloadTaskEntity? = dao.getTask(id)

  suspend fun upsertTask(task: DownloadTaskEntity) = dao.upsertTask(task)

  suspend fun upsertTasks(tasks: List<DownloadTaskEntity>) = dao.upsertTasks(tasks)

  suspend fun updateTask(task: DownloadTaskEntity) = dao.updateTask(task)

  suspend fun deleteTasksByIds(ids: List<String>) {
    if (ids.isNotEmpty()) dao.deleteTasksByIds(ids)
  }

  suspend fun getSegments(taskId: String): List<DownloadSegmentEntity> = dao.getSegmentsForTask(taskId)

  suspend fun replaceSegments(taskId: String, segments: List<DownloadSegmentEntity>) =
    dao.replaceSegments(taskId, segments)

  suspend fun getTorrentFiles(taskId: String): List<TorrentFileEntity> = dao.getTorrentFilesForTask(taskId)

  suspend fun replaceTorrentFiles(taskId: String, files: List<TorrentFileEntity>) =
    dao.replaceTorrentFiles(taskId, files)

  suspend fun updateTaskStatus(
    id: String,
    status: DownloadStatus,
    seeding: Boolean,
    forced: Boolean,
    note: String?,
  ) = dao.updateTaskStatus(id, status, seeding, forced, note)

  suspend fun updateTaskProgress(
    id: String,
    downloadedBytes: Long,
    totalBytes: Long,
    statusNote: String?,
  ) = dao.updateTaskProgress(id, downloadedBytes, totalBytes, statusNote)

  suspend fun updateTaskTotalBytes(id: String, totalBytes: Long) =
    dao.updateTaskTotalBytes(id, totalBytes)

  suspend fun updateTaskTrackers(id: String, trackersJson: String) =
    dao.updateTaskTrackers(id, trackersJson)

  suspend fun updateTaskSegments(id: String, segments: Int) =
    dao.updateTaskSegments(id, segments)

  suspend fun updateTaskLocation(id: String, savePath: String, saveTreeUri: String?) =
    dao.updateTaskLocation(id, savePath, saveTreeUri)

  suspend fun getSettings(): AppSettingsEntity = dao.getSettings() ?: AppSettingsEntity()

  suspend fun saveSettings(settings: AppSettingsEntity) = dao.upsertSettings(settings)
}

fun formatTransferBytes(bytes: Long): String {
  val b = bytes.coerceAtLeast(0L)
  return when {
    b >= 1_073_741_824L -> "%.2f GB".format(b / 1_073_741_824.0)
    b >= 1_048_576L -> "%.1f MB".format(b / 1_048_576.0)
    b >= 1_024L -> "%.1f KB".format(b / 1_024.0)
    else -> "$b B"
  }
}

fun formatTransferRate(bytesPerSec: Long): String = "${formatTransferBytes(bytesPerSec)}/s"

fun formatEtaSeconds(remainingBytes: Long, speedBps: Long): String {
  if (remainingBytes <= 0L || speedBps <= 0L) return "—"
  val totalSec = (remainingBytes / speedBps).coerceAtLeast(1L)
  val hours = totalSec / 3600L
  val mins = (totalSec % 3600L) / 60L
  val secs = totalSec % 60L
  return when {
    hours > 0L -> "${hours}h ${mins}m"
    mins > 0L -> "${mins}m ${secs}s"
    else -> "${secs}s"
  }
}
