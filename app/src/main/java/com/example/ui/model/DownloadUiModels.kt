package com.example.ui.model

import androidx.compose.runtime.Immutable
import com.example.ui.theme.MiesAccent
import com.example.ui.theme.MiesThemeMode

enum class DownloadStatus(val label: String) {
  DOWNLOADING("Downloading"),
  PAUSED("Paused"),
  STOPPED("Stopped"),
  QUEUED("Queued"),
  COMPLETED("Completed"),
  FAILED("Failed"),
}

enum class DownloadSourceType(val label: String) {
  HTTP("HTTP"),
  TORRENT("Torrent"),
  MAGNET("Magnet"),
}

enum class RibbonTab(val label: String) {
  DOWNLOAD("Download"),
  QUEUE("Queue"),
  VIEW("View"),
}

enum class RibbonState {
  COLLAPSED,
  EXPANDED,
  PINNED,
}

enum class MenuSection {
  SETTINGS,
  APPEARANCE,
  SCHEDULER,
  SPEED_LIMITER,
  SPEED_MONITOR,
  RESOURCE_USAGE,
}

enum class StatusFilter(val label: String) {
  ALL("All"),
  ACTIVE("Active"),
  PAUSED("Paused"),
  COMPLETED("Completed"),
  FAILED("Failed"),
}

enum class SortOption(val label: String) {
  DATE_ADDED("Order Added"),
  NAME("Name"),
  SIZE("Size"),
  TYPE("Type"),
  PROGRESS("Progress"),
}

enum class LayoutMode {
  LIST,
  GRID,
}

enum class SpeedUnit(val label: String) {
  KB_S("KB/s"),
  MB_S("MB/s"),
}

enum class QueueOrderOption(val label: String) {
  ORDER_ADDED("Order Added"),
  NAME("Name"),
  SIZE("Size"),
  TYPE("Type"),
}

enum class ActiveDialog {
  NONE,
  ADD_DOWNLOAD,
  ITEM_DETAILS,
  CHANGE_LOCATION,
  EDIT_TRACKERS,
  DELETE_WITH_FILES,
  EXPORT_LIST,
}

@Immutable
sealed interface PendingHttpPrompt {
  val taskId: String
  val fileName: String
  val sourceUrl: String
  val wasForceStarted: Boolean

  @Immutable
  data class AuthRequired(
    override val taskId: String,
    override val fileName: String,
    override val sourceUrl: String,
    override val wasForceStarted: Boolean,
    val host: String,
    val realm: String?,
    val isProxy: Boolean,
    val wrongCredentials: Boolean,
    val previousUsername: String = "",
  ) : PendingHttpPrompt

  @Immutable
  data class UntrustedSsl(
    override val taskId: String,
    override val fileName: String,
    override val sourceUrl: String,
    override val wasForceStarted: Boolean,
    val host: String,
    val targetUrl: String,
    val reason: String,
    val certSha256: String?,
    val certSubject: String?,
    val certIssuer: String?,
  ) : PendingHttpPrompt

  @Immutable
  data class InsecureRedirect(
    override val taskId: String,
    override val fileName: String,
    override val sourceUrl: String,
    override val wasForceStarted: Boolean,
    val fromUrl: String,
    val toUrl: String,
    val targetHost: String,
  ) : PendingHttpPrompt
}

@Immutable
data class TorrentFileUi(
  val id: String,
  val relativePath: String,
  val sizeLabel: String,
  val selected: Boolean = true,
  val sizeBytes: Long = 0L,
)

@Immutable
data class StagedTorrentPreviewUi(
  val key: String,
  val title: String,
  val sourceUri: String,
  val stagedTorrentPath: String? = null,
  val infoHash: String? = null,
  val trackers: List<String> = emptyList(),
  val files: List<TorrentFileUi> = emptyList(),
  val totalBytes: Long = 0L,
  val isMagnet: Boolean = false,
  val isFetchingMetadata: Boolean = false,
  val metadataError: String? = null,
)

@Immutable
data class DownloadItemUi(
  val id: String,
  val fileName: String,
  val sourceHost: String,
  val sourceUrl: String,
  val savePath: String,
  val sourceType: DownloadSourceType,
  val status: DownloadStatus,
  val downloadedLabel: String,
  val totalLabel: String,
  val totalBytesApprox: Long,
  val progress: Float,
  val speedLabel: String,
  val etaLabel: String,
  val segments: Int,
  val trackers: List<String> = emptyList(),
  val torrentFiles: List<TorrentFileUi> = emptyList(),
  val isSeeding: Boolean = false,
  val forceStarted: Boolean = false,
  val statusNote: String? = null,
)

@Immutable
data class SpeedSamplePoint(
  val avgDownloadBps: Long,
  val avgUploadBps: Long,
)

@Immutable
data class SpeedMonitorHistory(
  val currentAvgDownloadBps: Long = 0L,
  val currentAvgUploadBps: Long = 0L,
  val peakScaleBps: Long = 131_072L,
  val points: List<SpeedSamplePoint> = emptyList(),
)

@Immutable
data class DownloadManagerUiState(
  val isInitialLoading: Boolean = true,
  val themeMode: MiesThemeMode = MiesThemeMode.DARK,
  val accent: MiesAccent = MiesAccent.MUTED_BLUE,
  val language: AppLanguage = AppLanguage.ENGLISH,
  val expandedMenuSection: MenuSection? = MenuSection.SETTINGS,
  val activeTab: RibbonTab = RibbonTab.DOWNLOAD,
  val ribbonState: RibbonState = RibbonState.EXPANDED,
  val showRibbon: Boolean = true,
  val autoHideRibbon: Boolean = false,
  val showStatusBar: Boolean = true,
  val showButtonLabels: Boolean = false,
  val showButtonIcons: Boolean = true,
  val statusFilter: StatusFilter = StatusFilter.ALL,
  val sortOption: SortOption = SortOption.DATE_ADDED,
  val layoutMode: LayoutMode = LayoutMode.LIST,
  val searchActive: Boolean = false,
  val searchQuery: String = "",
  val queueOrder: QueueOrderOption = QueueOrderOption.ORDER_ADDED,
  // Transfer & Storage settings
  val defaultDownloadFolder: String = "Downloads/xDownloader",
  val defaultDownloadTreeUri: String? = null,
  val maxConcurrent: Int = 3,
  val defaultSegments: Int = 8,
  val pauseOnMetered: Boolean = false,
  val autoStartQueue: Boolean = true,
  // Scheduler (Section 3 of Hamburger Menu)
  val schedulerEnabled: Boolean = false,
  val scheduleStartHour: Int = 1,
  val scheduleStartMinute: Int = 0,
  val scheduleEndHour: Int = 7,
  val scheduleEndMinute: Int = 0,
  // Speed Limiter (Section 4 of Hamburger Menu)
  val speedLimiterEnabled: Boolean = false,
  val downloadLimitValue: Int = 2,
  val downloadLimitUnit: SpeedUnit = SpeedUnit.MB_S,
  val uploadLimitValue: Int = 512,
  val uploadLimitUnit: SpeedUnit = SpeedUnit.KB_S,
  // Live aggregated transfer speeds & 8s moving-average chart history
  val totalDownloadBytesPerSec: Long = 0L,
  val totalUploadBytesPerSec: Long = 0L,
  val speedMonitor: SpeedMonitorHistory = SpeedMonitorHistory(),
  // Workspace selection & dialogs
  val selectedIds: Set<String> = emptySet(),
  val inspectedItemId: String? = null,
  val fetchingDetailsItemId: String? = null,
  val detailsMetadataError: String? = null,
  val changeLocationTargetIds: Set<String> = emptySet(),
  val changeLocationDraft: String = "Downloads/xDownloader",
  val changeLocationTreeUriDraft: String? = null,
  val editTrackersItemId: String? = null,
  val editTrackersDraft: String = "",
  val deleteWithFilesTargetIds: Set<String> = emptySet(),
  val items: List<DownloadItemUi> = emptyList(),
  val activeDialog: ActiveDialog = ActiveDialog.NONE,
  val activeHttpPrompt: PendingHttpPrompt? = null,
  val addLinksDraft: String = "",
  val addSegmentsDraft: Int = 8,
  val stagedTorrents: List<StagedTorrentPreviewUi> = emptyList(),
  val addTorrentError: String? = null,
) {
  val scheduleStartFormatted: String
    get() = "%02d:%02d".format(scheduleStartHour, scheduleStartMinute)

  val scheduleEndFormatted: String
    get() = "%02d:%02d".format(scheduleEndHour, scheduleEndMinute)

  val downloadLimitSummary: String
    get() =
      if (!speedLimiterEnabled) "Unlimited"
      else "↓$downloadLimitValue ${downloadLimitUnit.label} · ↑$uploadLimitValue ${uploadLimitUnit.label}"
}
