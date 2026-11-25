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
data class TorrentFileUi(
  val id: String,
  val relativePath: String,
  val sizeLabel: String,
  val selected: Boolean = true,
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
data class DownloadManagerUiState(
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
  val defaultDownloadFolder: String = "Downloads/iGet",
  val maxConcurrent: Int = 3,
  val defaultSegments: Int = 8,
  val pauseOnMetered: Boolean = true,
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
  // Workspace selection & dialogs
  val selectedIds: Set<String> = emptySet(),
  val inspectedItemId: String? = null,
  val changeLocationTargetIds: Set<String> = emptySet(),
  val changeLocationDraft: String = "Downloads/iGet",
  val editTrackersItemId: String? = null,
  val editTrackersDraft: String = "",
  val deleteWithFilesTargetIds: Set<String> = emptySet(),
  val items: List<DownloadItemUi> = SampleDownloadItems.initial,
  val activeDialog: ActiveDialog = ActiveDialog.NONE,
  val addLinksDraft: String = "",
  val addSegmentsDraft: Int = 8,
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

object SampleDownloadItems {
  val initial =
    listOf(
      DownloadItemUi(
        id = "dl-1",
        fileName = "ubuntu-24.04.2-desktop-amd64.iso",
        sourceHost = "releases.ubuntu.com",
        sourceUrl = "https://releases.ubuntu.com/24.04/ubuntu-24.04.2-desktop-amd64.iso",
        savePath = "Downloads/iGet",
        sourceType = DownloadSourceType.HTTP,
        status = DownloadStatus.DOWNLOADING,
        downloadedLabel = "2.41 GB",
        totalLabel = "5.80 GB",
        totalBytesApprox = 5800L,
        progress = 0.42f,
        speedLabel = "4.8 MB/s",
        etaLabel = "11m 48s",
        segments = 8,
      ),
      DownloadItemUi(
        id = "dl-2",
        fileName = "MIES_Design_System_Assets_v2.3.tar.zst",
        sourceHost = "cdn.studio-archive.org",
        sourceUrl = "https://cdn.studio-archive.org/releases/MIES_Design_System_Assets_v2.3.tar.zst",
        savePath = "Downloads/iGet",
        sourceType = DownloadSourceType.HTTP,
        status = DownloadStatus.DOWNLOADING,
        downloadedLabel = "142.8 MB",
        totalLabel = "210.0 MB",
        totalBytesApprox = 210L,
        progress = 0.68f,
        speedLabel = "1.9 MB/s",
        etaLabel = "35s",
        segments = 4,
      ),
      DownloadItemUi(
        id = "dl-3",
        fileName = "debian-12.9.0-amd64-DVD.torrent",
        sourceHost = "Magnet / DHT Swarm",
        sourceUrl = "magnet:?xt=urn:btih:c8e9b71a2d4f0a9120fe1108f2&dn=debian-12.9.0-amd64-DVD",
        savePath = "Downloads/iGet",
        sourceType = DownloadSourceType.MAGNET,
        status = DownloadStatus.PAUSED,
        downloadedLabel = "486.0 MB",
        totalLabel = "1.24 GB",
        totalBytesApprox = 1240L,
        progress = 0.39f,
        speedLabel = "0 B/s",
        etaLabel = "Paused (swarm)",
        segments = 8,
        trackers =
          listOf(
            "udp://tracker.opentrackr.org:1337/announce",
            "https://bttracker.debian.org:443/announce",
          ),
        torrentFiles =
          listOf(
            TorrentFileUi("f-3-1", "debian-12.9.0/README.txt", "14.2 KB", true),
            TorrentFileUi("f-3-2", "debian-12.9.0/SHA256SUMS", "2.1 KB", true),
            TorrentFileUi("f-3-3", "debian-12.9.0/iso/debian-12.9.0-amd64-DVD-1.iso", "1.12 GB", true),
            TorrentFileUi("f-3-4", "debian-12.9.0/iso/debian-12.9.0-amd64-DVD-1.iso.sig", "833 B", true),
            TorrentFileUi("f-3-5", "debian-12.9.0/docs/install-guide.pdf", "48.4 MB", false),
            TorrentFileUi("f-3-6", "debian-12.9.0/docs/release-notes.html", "1.4 MB", false),
            TorrentFileUi("f-3-7", "debian-12.9.0/tools/loadlin.exe", "72.0 KB", false),
          ),
      ),
      DownloadItemUi(
        id = "dl-4",
        fileName = "android-ndk-r28-linux-x86_64.zip",
        sourceHost = "dl.google.com",
        sourceUrl = "https://dl.google.com/android/repository/android-ndk-r28-linux.zip",
        savePath = "Downloads/iGet",
        sourceType = DownloadSourceType.HTTP,
        status = DownloadStatus.QUEUED,
        downloadedLabel = "0 B",
        totalLabel = "712.4 MB",
        totalBytesApprox = 712L,
        progress = 0f,
        speedLabel = "0 B/s",
        etaLabel = "Waiting for schedule",
        segments = 8,
      ),
      DownloadItemUi(
        id = "dl-5",
        fileName = "archlinux-2026.11.01-x86_64.iso.torrent",
        sourceHost = "archlinux.org",
        sourceUrl = "https://archlinux.org/releng/releases/2026.11.01/torrent/",
        savePath = "Downloads/iGet",
        sourceType = DownloadSourceType.TORRENT,
        status = DownloadStatus.COMPLETED,
        downloadedLabel = "948.6 MB",
        totalLabel = "948.6 MB",
        totalBytesApprox = 949L,
        progress = 1f,
        speedLabel = "↑ 180 KB/s",
        etaLabel = "Seeding",
        segments = 4,
        isSeeding = true,
        trackers =
          listOf(
            "https://archlinux.org:443/announce",
            "udp://tracker.torrent.eu.org:451/announce",
          ),
        torrentFiles =
          listOf(
            TorrentFileUi("f-5-1", "archlinux-2026.11/archlinux-2026.11.01-x86_64.iso", "932.0 MB", true),
            TorrentFileUi("f-5-2", "archlinux-2026.11/checksums/sha256sums.txt", "1.8 KB", true),
            TorrentFileUi("f-5-3", "archlinux-2026.11/checksums/b2sums.txt", "2.4 KB", true),
            TorrentFileUi("f-5-4", "archlinux-2026.11/bootstrap/archlinux-bootstrap.tar.zst", "16.6 MB", true),
          ),
      ),
      DownloadItemUi(
        id = "dl-6",
        fileName = "field-recordings-flac-pack.zip",
        sourceHost = "mirrors.audio-commons.org",
        sourceUrl = "https://mirrors.audio-commons.org/packs/field-recordings.zip",
        savePath = "Downloads/iGet",
        sourceType = DownloadSourceType.HTTP,
        status = DownloadStatus.FAILED,
        downloadedLabel = "18.4 MB",
        totalLabel = "96.0 MB",
        totalBytesApprox = 96L,
        progress = 0.19f,
        speedLabel = "0 B/s",
        etaLabel = "Interrupted",
        segments = 4,
        statusNote = "Connection reset by peer",
      ),
    )
}
