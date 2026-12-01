package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.TypeConverter
import com.example.ui.model.AppLanguage
import com.example.ui.model.DownloadSourceType
import com.example.ui.model.DownloadStatus
import com.example.ui.model.LayoutMode
import com.example.ui.model.QueueOrderOption
import com.example.ui.model.RibbonState
import com.example.ui.model.SortOption
import com.example.ui.model.SpeedUnit
import com.example.ui.model.StatusFilter
import com.example.ui.theme.MiesAccent
import com.example.ui.theme.MiesThemeMode
import org.json.JSONArray

@Entity(tableName = "download_tasks")
data class DownloadTaskEntity(
  @PrimaryKey val id: String,
  val sortOrder: Int,
  val fileName: String,
  val sourceHost: String,
  val sourceUrl: String,
  val sourceType: DownloadSourceType,
  val status: DownloadStatus,
  val savePath: String,
  val saveTreeUri: String? = null,
  val downloadedBytes: Long = 0L,
  val totalBytes: Long = 0L,
  val segments: Int = 8,
  val acceptRanges: Boolean = false,
  val eTag: String? = null,
  val lastModified: String? = null,
  val trackersJson: String = "[]",
  val infoHash: String? = null,
  val torrentFilePath: String? = null,
  val exportedUrisJson: String = "[]",
  val isSeeding: Boolean = false,
  val forceStarted: Boolean = false,
  val statusNote: String? = null,
  val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "download_segments",
  foreignKeys = [
    ForeignKey(
      entity = DownloadTaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["taskId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("taskId")],
)
data class DownloadSegmentEntity(
  @PrimaryKey(autoGenerate = true) val pk: Long = 0L,
  val taskId: String,
  val segmentIndex: Int,
  val startByte: Long,
  val endByte: Long,
  val downloadedBytes: Long = 0L,
  val completed: Boolean = false,
)

@Entity(
  tableName = "torrent_files",
  foreignKeys = [
    ForeignKey(
      entity = DownloadTaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["taskId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("taskId")],
)
data class TorrentFileEntity(
  @PrimaryKey(autoGenerate = true) val pk: Long = 0L,
  val taskId: String,
  val fileIndex: Int,
  val relativePath: String,
  val sizeBytes: Long,
  val downloadedBytes: Long = 0L,
  val selected: Boolean = true,
)

data class DownloadTaskWithDetails(
  @Embedded val task: DownloadTaskEntity,
  @Relation(parentColumn = "id", entityColumn = "taskId")
  val segmentsList: List<DownloadSegmentEntity>,
  @Relation(parentColumn = "id", entityColumn = "taskId")
  val torrentFiles: List<TorrentFileEntity>,
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
  @PrimaryKey val id: Int = 1,
  val themeMode: MiesThemeMode = MiesThemeMode.DARK,
  val accent: MiesAccent = MiesAccent.MUTED_BLUE,
  val language: AppLanguage = AppLanguage.ENGLISH,
  val showRibbon: Boolean = true,
  val autoHideRibbon: Boolean = false,
  val ribbonState: RibbonState = RibbonState.EXPANDED,
  val showStatusBar: Boolean = true,
  val showButtonLabels: Boolean = false,
  val showButtonIcons: Boolean = true,
  val statusFilter: StatusFilter = StatusFilter.ALL,
  val sortOption: SortOption = SortOption.DATE_ADDED,
  val layoutMode: LayoutMode = LayoutMode.LIST,
  val queueOrder: QueueOrderOption = QueueOrderOption.ORDER_ADDED,
  val defaultDownloadFolder: String = "Downloads/xDownloader",
  val defaultDownloadTreeUri: String? = null,
  val maxConcurrent: Int = 3,
  val defaultSegments: Int = 8,
  val pauseOnMetered: Boolean = false,
  val autoStartQueue: Boolean = true,
  val schedulerEnabled: Boolean = false,
  val scheduleStartHour: Int = 1,
  val scheduleStartMinute: Int = 0,
  val scheduleEndHour: Int = 7,
  val scheduleEndMinute: Int = 0,
  val speedLimiterEnabled: Boolean = false,
  val downloadLimitValue: Int = 2,
  val downloadLimitUnit: SpeedUnit = SpeedUnit.MB_S,
  val uploadLimitValue: Int = 512,
  val uploadLimitUnit: SpeedUnit = SpeedUnit.KB_S,
)

class DownloadConverters {
  @TypeConverter fun fromSourceType(v: DownloadSourceType): String = v.name
  @TypeConverter fun toSourceType(v: String): DownloadSourceType = DownloadSourceType.valueOf(v)

  @TypeConverter fun fromStatus(v: DownloadStatus): String = v.name
  @TypeConverter fun toStatus(v: String): DownloadStatus = DownloadStatus.valueOf(v)

  @TypeConverter fun fromThemeMode(v: MiesThemeMode): String = v.name
  @TypeConverter fun toThemeMode(v: String): MiesThemeMode = MiesThemeMode.valueOf(v)

  @TypeConverter fun fromAccent(v: MiesAccent): String = v.name
  @TypeConverter fun toAccent(v: String): MiesAccent = MiesAccent.valueOf(v)

  @TypeConverter fun fromLanguage(v: AppLanguage): String = v.name
  @TypeConverter fun toLanguage(v: String): AppLanguage = AppLanguage.valueOf(v)

  @TypeConverter fun fromRibbonState(v: RibbonState): String = v.name
  @TypeConverter fun toRibbonState(v: String): RibbonState = RibbonState.valueOf(v)

  @TypeConverter fun fromStatusFilter(v: StatusFilter): String = v.name
  @TypeConverter fun toStatusFilter(v: String): StatusFilter = StatusFilter.valueOf(v)

  @TypeConverter fun fromSortOption(v: SortOption): String = v.name
  @TypeConverter fun toSortOption(v: String): SortOption = SortOption.valueOf(v)

  @TypeConverter fun fromLayoutMode(v: LayoutMode): String = v.name
  @TypeConverter fun toLayoutMode(v: String): LayoutMode = LayoutMode.valueOf(v)

  @TypeConverter fun fromQueueOrder(v: QueueOrderOption): String = v.name
  @TypeConverter fun toQueueOrder(v: String): QueueOrderOption = QueueOrderOption.valueOf(v)

  @TypeConverter fun fromSpeedUnit(v: SpeedUnit): String = v.name
  @TypeConverter fun toSpeedUnit(v: String): SpeedUnit = SpeedUnit.valueOf(v)
}

object StringListJson {
  fun encode(list: List<String>): String {
    val arr = JSONArray()
    list.forEach { arr.put(it) }
    return arr.toString()
  }

  fun decode(json: String): List<String> =
    runCatching {
      val arr = JSONArray(json)
      List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotEmpty() }
    }.getOrDefault(emptyList())
}
