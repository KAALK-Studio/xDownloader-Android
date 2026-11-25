package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.ui.model.DownloadStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
  @Transaction
  @Query("SELECT * FROM download_tasks ORDER BY sortOrder ASC, createdAtMs DESC")
  fun observeAllTasks(): Flow<List<DownloadTaskWithDetails>>

  @Transaction
  @Query("SELECT * FROM download_tasks ORDER BY sortOrder ASC, createdAtMs DESC")
  suspend fun getAllTasks(): List<DownloadTaskWithDetails>

  @Transaction
  @Query("SELECT * FROM download_tasks WHERE id = :id")
  suspend fun getTaskWithDetails(id: String): DownloadTaskWithDetails?

  @Query("SELECT * FROM download_tasks WHERE id = :id")
  suspend fun getTask(id: String): DownloadTaskEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTask(task: DownloadTaskEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTasks(tasks: List<DownloadTaskEntity>)

  @Update
  suspend fun updateTask(task: DownloadTaskEntity)

  @Query("DELETE FROM download_tasks WHERE id IN (:ids)")
  suspend fun deleteTasksByIds(ids: List<String>)

  @Query("SELECT * FROM download_segments WHERE taskId = :taskId ORDER BY segmentIndex ASC")
  suspend fun getSegmentsForTask(taskId: String): List<DownloadSegmentEntity>

  @Query("DELETE FROM download_segments WHERE taskId = :taskId")
  suspend fun deleteSegmentsForTask(taskId: String)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSegments(segments: List<DownloadSegmentEntity>)

  @Transaction
  suspend fun replaceSegments(taskId: String, segments: List<DownloadSegmentEntity>) {
    deleteSegmentsForTask(taskId)
    if (segments.isNotEmpty()) {
      insertSegments(segments)
    }
  }

  @Query("SELECT * FROM torrent_files WHERE taskId = :taskId ORDER BY fileIndex ASC")
  suspend fun getTorrentFilesForTask(taskId: String): List<TorrentFileEntity>

  @Query("DELETE FROM torrent_files WHERE taskId = :taskId")
  suspend fun deleteTorrentFilesForTask(taskId: String)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTorrentFiles(files: List<TorrentFileEntity>)

  @Transaction
  suspend fun replaceTorrentFiles(taskId: String, files: List<TorrentFileEntity>) {
    deleteTorrentFilesForTask(taskId)
    if (files.isNotEmpty()) {
      insertTorrentFiles(files)
    }
  }

  @Query("UPDATE download_tasks SET status = :status, isSeeding = :seeding, forceStarted = :forced, statusNote = :note WHERE id = :id")
  suspend fun updateTaskStatus(
    id: String,
    status: DownloadStatus,
    seeding: Boolean,
    forced: Boolean,
    note: String?,
  )

  @Query("SELECT * FROM app_settings WHERE id = 1")
  fun observeSettings(): Flow<AppSettingsEntity?>

  @Query("SELECT * FROM app_settings WHERE id = 1")
  suspend fun getSettings(): AppSettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSettings(settings: AppSettingsEntity)
}
