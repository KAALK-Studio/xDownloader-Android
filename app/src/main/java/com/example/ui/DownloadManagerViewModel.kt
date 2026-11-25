package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.ui.model.ActiveDialog
import com.example.ui.model.AppLanguage
import com.example.ui.model.DownloadItemUi
import com.example.ui.model.DownloadManagerUiState
import com.example.ui.model.DownloadSourceType
import com.example.ui.model.DownloadStatus
import com.example.ui.model.LayoutMode
import com.example.ui.model.MenuSection
import com.example.ui.model.QueueOrderOption
import com.example.ui.model.RibbonState
import com.example.ui.model.RibbonTab
import com.example.ui.model.SampleDownloadItems
import com.example.ui.model.SortOption
import com.example.ui.model.SpeedUnit
import com.example.ui.model.StatusFilter
import com.example.ui.model.TorrentFileUi
import com.example.ui.theme.MiesAccent
import com.example.ui.theme.MiesThemeMode
import java.net.URLDecoder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class DownloadManagerViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(DownloadManagerUiState())
  val uiState: StateFlow<DownloadManagerUiState> = _uiState.asStateFlow()

  private var nextSampleCounter = 7

  fun setThemeMode(mode: MiesThemeMode) {
    _uiState.update { it.copy(themeMode = mode) }
  }

  fun setAccent(accent: MiesAccent) {
    _uiState.update { it.copy(accent = accent) }
  }

  fun setLanguage(language: AppLanguage) {
    _uiState.update { it.copy(language = language) }
  }

  fun toggleMenuSection(section: MenuSection) {
    _uiState.update { state ->
      state.copy(
        expandedMenuSection = if (state.expandedMenuSection == section) null else section
      )
    }
  }

  fun toggleShowStatusBar(enabled: Boolean) {
    _uiState.update { it.copy(showStatusBar = enabled) }
  }

  fun toggleShowButtonLabels(enabled: Boolean) {
    _uiState.update { it.copy(showButtonLabels = enabled) }
  }

  fun toggleShowButtonIcons(enabled: Boolean) {
    _uiState.update { it.copy(showButtonIcons = enabled) }
  }

  fun toggleShowRibbon(enabled: Boolean) {
    _uiState.update { state ->
      state.copy(
        showRibbon = enabled,
        ribbonState =
          if (enabled && state.autoHideRibbon) RibbonState.COLLAPSED
          else if (enabled && state.ribbonState == RibbonState.COLLAPSED) RibbonState.EXPANDED
          else state.ribbonState,
      )
    }
  }

  fun toggleShowRibbonIcons(enabled: Boolean) {
    _uiState.update { state ->
      val next =
        if (enabled) {
          if (state.autoHideRibbon) RibbonState.EXPANDED else RibbonState.EXPANDED
        } else {
          RibbonState.COLLAPSED
        }
      state.copy(ribbonState = next)
    }
  }

  fun toggleAutoHideRibbon(enabled: Boolean) {
    _uiState.update { state ->
      state.copy(
        autoHideRibbon = enabled,
        ribbonState = if (enabled) RibbonState.COLLAPSED else state.ribbonState,
      )
    }
  }

  fun selectRibbonTab(tab: RibbonTab) {
    _uiState.update { state ->
      val nextRibbonState =
        if (state.ribbonState == RibbonState.COLLAPSED) {
          RibbonState.EXPANDED
        } else {
          state.ribbonState
        }
      state.copy(activeTab = tab, ribbonState = nextRibbonState)
    }
  }

  fun toggleRibbonCollapse() {
    _uiState.update { state ->
      val next =
        when (state.ribbonState) {
          RibbonState.COLLAPSED -> RibbonState.EXPANDED
          RibbonState.EXPANDED,
          RibbonState.PINNED -> RibbonState.COLLAPSED
        }
      state.copy(ribbonState = next)
    }
  }

  fun toggleRibbonPin() {
    _uiState.update { state ->
      val next =
        when (state.ribbonState) {
          RibbonState.PINNED -> RibbonState.EXPANDED
          RibbonState.EXPANDED,
          RibbonState.COLLAPSED -> RibbonState.PINNED
        }
      state.copy(
        ribbonState = next,
        autoHideRibbon = if (next == RibbonState.PINNED) false else state.autoHideRibbon,
      )
    }
  }

  fun collapseTemporaryRibbon() {
    _uiState.update { state ->
      if (state.ribbonState == RibbonState.EXPANDED) {
        state.copy(ribbonState = RibbonState.COLLAPSED)
      } else {
        state
      }
    }
  }

  fun onRibbonCommandExecuted() {
    _uiState.update { state ->
      if (state.autoHideRibbon && state.ribbonState == RibbonState.EXPANDED) {
        state.copy(ribbonState = RibbonState.COLLAPSED)
      } else {
        state
      }
    }
  }

  fun onWorkspaceInteraction() {
    _uiState.update { state ->
      if (state.autoHideRibbon && state.ribbonState == RibbonState.EXPANDED) {
        state.copy(ribbonState = RibbonState.COLLAPSED)
      } else {
        state
      }
    }
  }

  fun setStatusFilter(filter: StatusFilter) {
    _uiState.update { it.copy(statusFilter = filter) }
  }

  fun setSortOption(sort: SortOption) {
    _uiState.update { it.copy(sortOption = sort) }
  }

  fun setLayoutMode(mode: LayoutMode) {
    _uiState.update { it.copy(layoutMode = mode) }
  }

  fun toggleSearch() {
    _uiState.update { state ->
      val nextActive = !state.searchActive
      state.copy(
        searchActive = nextActive,
        searchQuery = if (nextActive) state.searchQuery else "",
      )
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun setQueueOrder(order: QueueOrderOption) {
    _uiState.update { state ->
      val reordered =
        when (order) {
          QueueOrderOption.ORDER_ADDED -> state.items
          QueueOrderOption.NAME -> state.items.sortedBy { it.fileName.lowercase() }
          QueueOrderOption.SIZE -> state.items.sortedByDescending { it.totalBytesApprox }
          QueueOrderOption.TYPE ->
            state.items.sortedWith(
              compareBy<DownloadItemUi> { it.sourceType.name }.thenBy { it.fileName.lowercase() }
            )
        }
      state.copy(queueOrder = order, items = reordered)
    }
  }

  fun setDefaultDownloadFolder(path: String) {
    val clean = path.trim().ifEmpty { "Downloads/iGet" }
    _uiState.update { it.copy(defaultDownloadFolder = clean) }
  }

  fun setMaxConcurrent(count: Int) {
    _uiState.update { it.copy(maxConcurrent = count.coerceIn(1, 32)) }
  }

  fun setDefaultSegments(segments: Int) {
    _uiState.update { it.copy(defaultSegments = segments.coerceIn(1, 32)) }
  }

  fun updateItemSegments(id: String, segments: Int) {
    val clamped = segments.coerceIn(1, 32)
    _uiState.update { state ->
      state.copy(
        items = state.items.map { item -> if (item.id == id) item.copy(segments = clamped) else item }
      )
    }
  }

  fun togglePauseOnMetered(enabled: Boolean) {
    _uiState.update { it.copy(pauseOnMetered = enabled) }
  }

  fun toggleAutoStartQueue(enabled: Boolean) {
    _uiState.update { it.copy(autoStartQueue = enabled) }
  }

  fun toggleScheduler(enabled: Boolean) {
    _uiState.update { state ->
      state.copy(
        schedulerEnabled = enabled,
        expandedMenuSection = if (enabled) MenuSection.SCHEDULER else state.expandedMenuSection,
      )
    }
  }

  fun adjustScheduleStart(deltaMinutes: Int) {
    _uiState.update { state ->
      val total =
        ((state.scheduleStartHour * 60 + state.scheduleStartMinute + deltaMinutes) % 1440 + 1440) %
          1440
      state.copy(scheduleStartHour = total / 60, scheduleStartMinute = total % 60)
    }
  }

  fun adjustScheduleEnd(deltaMinutes: Int) {
    _uiState.update { state ->
      val total =
        ((state.scheduleEndHour * 60 + state.scheduleEndMinute + deltaMinutes) % 1440 + 1440) %
          1440
      state.copy(scheduleEndHour = total / 60, scheduleEndMinute = total % 60)
    }
  }

  fun toggleSpeedLimiter(enabled: Boolean) {
    _uiState.update { state ->
      state.copy(
        speedLimiterEnabled = enabled,
        expandedMenuSection =
          if (enabled) MenuSection.SPEED_LIMITER else state.expandedMenuSection,
      )
    }
  }

  fun updateDownloadLimit(value: Int? = null, unit: SpeedUnit? = null) {
    _uiState.update { state ->
      val nextUnit = unit ?: state.downloadLimitUnit
      val maxVal = if (nextUnit == SpeedUnit.KB_S) 50000 else 500
      val nextValue = (value ?: state.downloadLimitValue).coerceIn(1, maxVal)
      state.copy(downloadLimitValue = nextValue, downloadLimitUnit = nextUnit)
    }
  }

  fun updateUploadLimit(value: Int? = null, unit: SpeedUnit? = null) {
    _uiState.update { state ->
      val nextUnit = unit ?: state.uploadLimitUnit
      val maxVal = if (nextUnit == SpeedUnit.KB_S) 50000 else 500
      val nextValue = (value ?: state.uploadLimitValue).coerceIn(1, maxVal)
      state.copy(uploadLimitValue = nextValue, uploadLimitUnit = nextUnit)
    }
  }

  fun toggleItemSelection(id: String) {
    _uiState.update { state ->
      val next = state.selectedIds.toMutableSet()
      if (!next.add(id)) next.remove(id)
      state.copy(selectedIds = next)
    }
  }

  fun enterSelectionWith(id: String) {
    _uiState.update { state ->
      val next = state.selectedIds.toMutableSet()
      next.add(id)
      state.copy(selectedIds = next)
    }
  }

  fun selectAllVisible(visibleIds: List<String>) {
    _uiState.update { it.copy(selectedIds = visibleIds.toSet()) }
  }

  fun clearSelection() {
    _uiState.update { it.copy(selectedIds = emptySet()) }
  }

  fun openItemDetails(id: String) {
    _uiState.update { it.copy(inspectedItemId = id, activeDialog = ActiveDialog.ITEM_DETAILS) }
  }

  fun reorderByIds(draggedId: String, targetId: String) {
    if (draggedId == targetId) return
    _uiState.update { state ->
      val mutable = state.items.toMutableList()
      val fromIndex = mutable.indexOfFirst { it.id == draggedId }
      val toIndex = mutable.indexOfFirst { it.id == targetId }
      if (fromIndex < 0 || toIndex < 0) return@update state
      val moved = mutable.removeAt(fromIndex)
      mutable.add(toIndex, moved)
      state.copy(
        items = mutable,
        sortOption = SortOption.DATE_ADDED,
        queueOrder = QueueOrderOption.ORDER_ADDED,
      )
    }
  }

  fun moveToTop(id: String) {
    _uiState.update { state ->
      val mutable = state.items.toMutableList()
      val idx = mutable.indexOfFirst { it.id == id }
      if (idx <= 0) return@update state
      val item = mutable.removeAt(idx)
      mutable.add(0, item)
      state.copy(
        items = mutable,
        sortOption = SortOption.DATE_ADDED,
        queueOrder = QueueOrderOption.ORDER_ADDED,
      )
    }
  }

  fun moveToBottom(id: String) {
    _uiState.update { state ->
      val mutable = state.items.toMutableList()
      val idx = mutable.indexOfFirst { it.id == id }
      if (idx < 0 || idx >= mutable.lastIndex) return@update state
      val item = mutable.removeAt(idx)
      mutable.add(item)
      state.copy(
        items = mutable,
        sortOption = SortOption.DATE_ADDED,
        queueOrder = QueueOrderOption.ORDER_ADDED,
      )
    }
  }

  private fun isTorrentOrMagnet(item: DownloadItemUi): Boolean =
    item.sourceType == DownloadSourceType.TORRENT || item.sourceType == DownloadSourceType.MAGNET

  private fun pauseItem(item: DownloadItemUi): DownloadItemUi {
    val isTorrent = isTorrentOrMagnet(item)
    return item.copy(
      status = DownloadStatus.PAUSED,
      speedLabel = if (isTorrent) "0 B/s" else "1 KB/s",
      etaLabel = if (isTorrent) "Paused (swarm)" else "Paused (keep-alive)",
      isSeeding = false,
      forceStarted = false,
    )
  }

  private fun stopItem(item: DownloadItemUi): DownloadItemUi =
    if (item.status == DownloadStatus.COMPLETED && isTorrentOrMagnet(item)) {
      item.copy(
        isSeeding = false,
        forceStarted = false,
        speedLabel = "Done",
        etaLabel = "Completed",
        statusNote = null,
      )
    } else {
      item.copy(
        status = DownloadStatus.STOPPED,
        speedLabel = "0 B/s",
        etaLabel = "Stopped",
        isSeeding = false,
        forceStarted = false,
      )
    }

  private fun startCompletedTorrentSeeding(item: DownloadItemUi, forceStart: Boolean): DownloadItemUi =
    item.copy(
      status = DownloadStatus.COMPLETED,
      isSeeding = true,
      forceStarted = forceStart,
      speedLabel = if (forceStart) "↑ 220 KB/s" else "↑ 180 KB/s",
      etaLabel = if (forceStart) "Seeding (Force)" else "Seeding",
      statusNote = if (forceStart) "Bypassing scheduler window" else null,
    )

  fun toggleItemStatusUi(id: String) {
    _uiState.update { state ->
      val updated =
        state.items.map { item ->
          if (item.id != id) {
            item
          } else {
            when (item.status) {
              DownloadStatus.DOWNLOADING -> pauseItem(item)
              DownloadStatus.PAUSED,
              DownloadStatus.STOPPED,
              DownloadStatus.QUEUED,
              DownloadStatus.FAILED ->
                item.copy(
                  status = DownloadStatus.DOWNLOADING,
                  speedLabel = "3.4 MB/s",
                  etaLabel = "2m 10s",
                  isSeeding = false,
                  forceStarted = false,
                  statusNote = null,
                )
              DownloadStatus.COMPLETED ->
                if (isTorrentOrMagnet(item)) {
                  if (item.isSeeding) stopItem(item) else startCompletedTorrentSeeding(item, forceStart = false)
                } else {
                  item
                }
            }
          }
        }
      state.copy(items = updated)
    }
  }

  fun pauseIdUi(id: String) {
    _uiState.update { state ->
      val updated =
        state.items.map { item ->
          if (item.id == id && item.status == DownloadStatus.DOWNLOADING) pauseItem(item) else item
        }
      state.copy(items = updated)
    }
  }

  fun stopIdUi(id: String) {
    _uiState.update { state ->
      val updated =
        state.items.map { item ->
          if (
            item.id == id &&
              (item.status == DownloadStatus.DOWNLOADING ||
                item.status == DownloadStatus.PAUSED ||
                (item.status == DownloadStatus.COMPLETED && item.isSeeding))
          ) {
            stopItem(item)
          } else {
            item
          }
        }
      state.copy(items = updated)
    }
  }

  fun startSelectedUi(forceStart: Boolean = false) {
    _uiState.update { state ->
      val selected = state.selectedIds
      if (selected.isEmpty()) return@update state
      val updated =
        state.items.map { item ->
          if (item.id !in selected) {
            item
          } else if (item.status == DownloadStatus.COMPLETED) {
            if (isTorrentOrMagnet(item)) {
              startCompletedTorrentSeeding(item, forceStart = forceStart)
            } else {
              item
            }
          } else {
            item.copy(
              status = DownloadStatus.DOWNLOADING,
              speedLabel = if (forceStart) "3.8 MB/s" else "3.2 MB/s",
              etaLabel = if (forceStart) "Force started" else "2m 45s",
              isSeeding = false,
              forceStarted = forceStart,
              statusNote = if (forceStart) "Bypassing scheduler window" else null,
            )
          }
        }
      state.copy(items = updated)
    }
  }

  fun forceStartIdUi(id: String) {
    _uiState.update { state ->
      val updated =
        state.items.map { item ->
          if (item.id != id) {
            item
          } else if (item.status == DownloadStatus.COMPLETED) {
            if (isTorrentOrMagnet(item)) {
              startCompletedTorrentSeeding(item, forceStart = true)
            } else {
              item
            }
          } else {
            item.copy(
              status = DownloadStatus.DOWNLOADING,
              speedLabel = "3.8 MB/s",
              etaLabel = "Force started",
              isSeeding = false,
              forceStarted = true,
              statusNote = "Bypassing scheduler window",
            )
          }
        }
      state.copy(items = updated)
    }
  }

  fun pauseSelectedUi() {
    _uiState.update { state ->
      val selected = state.selectedIds
      if (selected.isEmpty()) return@update state
      val updated =
        state.items.map { item ->
          if (item.id in selected && item.status == DownloadStatus.DOWNLOADING) {
            pauseItem(item)
          } else {
            item
          }
        }
      state.copy(items = updated)
    }
  }

  fun stopSelectedUi() {
    _uiState.update { state ->
      val selected = state.selectedIds
      if (selected.isEmpty()) return@update state
      val updated =
        state.items.map { item ->
          if (
            item.id in selected &&
              (item.status == DownloadStatus.DOWNLOADING ||
                item.status == DownloadStatus.PAUSED ||
                (item.status == DownloadStatus.COMPLETED && item.isSeeding))
          ) {
            stopItem(item)
          } else {
            item
          }
        }
      state.copy(items = updated)
    }
  }

  fun startAllUi() {
    _uiState.update { state ->
      var activeSlots = state.items.count { it.status == DownloadStatus.DOWNLOADING }
      val updated =
        state.items.map { item ->
          if (
            item.status == DownloadStatus.PAUSED ||
              item.status == DownloadStatus.STOPPED ||
              item.status == DownloadStatus.QUEUED ||
              item.status == DownloadStatus.FAILED
          ) {
            if (activeSlots < state.maxConcurrent) {
              activeSlots++
              item.copy(
                status = DownloadStatus.DOWNLOADING,
                speedLabel = "2.6 MB/s",
                etaLabel = "4m 15s",
                isSeeding = false,
                forceStarted = false,
                statusNote = null,
              )
            } else {
              item.copy(
                status = DownloadStatus.QUEUED,
                speedLabel = "0 B/s",
                etaLabel = "Queued",
                isSeeding = false,
                forceStarted = false,
                statusNote = null,
              )
            }
          } else {
            item
          }
        }
      state.copy(items = updated)
    }
  }

  fun stopAllUi() {
    _uiState.update { state ->
      val updated =
        state.items.map { item ->
          if (
            item.status == DownloadStatus.DOWNLOADING ||
              item.status == DownloadStatus.PAUSED ||
              (item.status == DownloadStatus.COMPLETED && item.isSeeding)
          ) {
            stopItem(item)
          } else {
            item
          }
        }
      state.copy(items = updated)
    }
  }

  fun redownloadIdsUi(targetIds: Set<String>) {
    if (targetIds.isEmpty()) return
    _uiState.update { state ->
      val updated =
        state.items.map { item ->
          if (item.id in targetIds) {
            item.copy(
              status = DownloadStatus.DOWNLOADING,
              downloadedLabel = "0 B",
              progress = 0f,
              speedLabel = "0 B/s",
              etaLabel = "Starting...",
              isSeeding = false,
              forceStarted = false,
              statusNote = null,
            )
          } else {
            item
          }
        }
      state.copy(items = updated)
    }
  }

  fun forceRecheckIdsUi(targetIds: Set<String>) {
    if (targetIds.isEmpty()) return
    _uiState.update { state ->
      val updated =
        state.items.map { item ->
          if (
            item.id in targetIds &&
              (item.sourceType == DownloadSourceType.TORRENT ||
                item.sourceType == DownloadSourceType.MAGNET)
          ) {
            item.copy(statusNote = "Piece integrity rechecked · 100% verified")
          } else {
            item
          }
        }
      state.copy(items = updated)
    }
  }

  fun toggleTorrentFile(itemId: String, fileId: String) {
    updateTorrentFiles(itemId) { files ->
      files.map { f -> if (f.id == fileId) f.copy(selected = !f.selected) else f }
    }
  }

  fun toggleTorrentFolder(itemId: String, folderPrefix: String) {
    updateTorrentFiles(itemId) { files ->
      val prefix = "$folderPrefix/"
      val matching = files.filter { it.relativePath.startsWith(prefix) }
      val allSelected = matching.isNotEmpty() && matching.all { it.selected }
      val targetState = !allSelected
      files.map { f ->
        if (f.relativePath.startsWith(prefix)) f.copy(selected = targetState) else f
      }
    }
  }

  fun selectAllTorrentFiles(itemId: String) {
    updateTorrentFiles(itemId) { files -> files.map { it.copy(selected = true) } }
  }

  fun selectNoTorrentFiles(itemId: String) {
    updateTorrentFiles(itemId) { files -> files.map { it.copy(selected = false) } }
  }

  fun invertTorrentFiles(itemId: String) {
    updateTorrentFiles(itemId) { files -> files.map { it.copy(selected = !it.selected) } }
  }

  private fun updateTorrentFiles(itemId: String, transform: (List<TorrentFileUi>) -> List<TorrentFileUi>) {
    _uiState.update { state ->
      val updated =
        state.items.map { item ->
          if (item.id == itemId) item.copy(torrentFiles = transform(item.torrentFiles)) else item
        }
      state.copy(items = updated)
    }
  }

  fun removeIdsUi(targetIds: Set<String>) {
    if (targetIds.isEmpty()) return
    _uiState.update { state ->
      state.copy(
        items = state.items.filterNot { it.id in targetIds },
        selectedIds = state.selectedIds - targetIds,
        inspectedItemId = if (state.inspectedItemId in targetIds) null else state.inspectedItemId,
        activeDialog =
          if (state.activeDialog == ActiveDialog.ITEM_DETAILS && state.inspectedItemId in targetIds) {
            ActiveDialog.NONE
          } else {
            state.activeDialog
          },
      )
    }
  }

  fun openDeleteWithFilesDialog(targetIds: Set<String>) {
    if (targetIds.isEmpty()) return
    _uiState.update {
      it.copy(deleteWithFilesTargetIds = targetIds, activeDialog = ActiveDialog.DELETE_WITH_FILES)
    }
  }

  fun confirmDeleteWithFiles() {
    _uiState.update { state ->
      val targets = state.deleteWithFilesTargetIds
      state.copy(
        items = state.items.filterNot { it.id in targets },
        selectedIds = state.selectedIds - targets,
        deleteWithFilesTargetIds = emptySet(),
        inspectedItemId = if (state.inspectedItemId in targets) null else state.inspectedItemId,
        activeDialog = ActiveDialog.NONE,
      )
    }
  }

  fun openChangeLocationDialog(targetIds: Set<String>) {
    if (targetIds.isEmpty()) return
    _uiState.update { state ->
      val firstPath =
        state.items.firstOrNull { it.id in targetIds }?.savePath ?: state.defaultDownloadFolder
      state.copy(
        changeLocationTargetIds = targetIds,
        changeLocationDraft = firstPath,
        activeDialog = ActiveDialog.CHANGE_LOCATION,
      )
    }
  }

  fun updateChangeLocationDraft(path: String) {
    _uiState.update { it.copy(changeLocationDraft = path) }
  }

  fun confirmChangeLocation() {
    _uiState.update { state ->
      val targets = state.changeLocationTargetIds
      val newPath = state.changeLocationDraft.trim().ifEmpty { state.defaultDownloadFolder }
      val updated =
        state.items.map { item ->
          if (item.id in targets) item.copy(savePath = newPath) else item
        }
      state.copy(
        items = updated,
        changeLocationTargetIds = emptySet(),
        activeDialog = ActiveDialog.NONE,
      )
    }
  }

  fun openEditTrackersDialog(itemId: String) {
    _uiState.update { state ->
      val item = state.items.firstOrNull { it.id == itemId } ?: return@update state
      state.copy(
        editTrackersItemId = itemId,
        editTrackersDraft = item.trackers.joinToString("\n"),
        activeDialog = ActiveDialog.EDIT_TRACKERS,
      )
    }
  }

  fun updateEditTrackersDraft(text: String) {
    _uiState.update { it.copy(editTrackersDraft = text) }
  }

  fun confirmEditTrackers() {
    _uiState.update { state ->
      val itemId = state.editTrackersItemId ?: return@update state
      val cleaned =
        state.editTrackersDraft
          .lines()
          .map { it.trim() }
          .filter { it.isNotEmpty() }
      val updated =
        state.items.map { item ->
          if (item.id == itemId) item.copy(trackers = cleaned) else item
        }
      state.copy(
        items = updated,
        editTrackersItemId = null,
        activeDialog = ActiveDialog.NONE,
      )
    }
  }

  fun openDialog(dialog: ActiveDialog) {
    _uiState.update {
      if (dialog == ActiveDialog.ADD_DOWNLOAD) {
        it.copy(activeDialog = dialog, addSegmentsDraft = it.defaultSegments)
      } else {
        it.copy(activeDialog = dialog)
      }
    }
  }

  fun dismissDialog() {
    _uiState.update { it.copy(activeDialog = ActiveDialog.NONE) }
  }

  fun updateAddLinksDraft(text: String) {
    _uiState.update { it.copy(addLinksDraft = text) }
  }

  fun appendLinkToDraft(text: String) {
    val clean = text.trim()
    if (clean.isEmpty()) return
    _uiState.update { state ->
      val existing = state.addLinksDraft.trimEnd()
      val next = if (existing.isEmpty()) clean else "$existing\n$clean"
      state.copy(addLinksDraft = next)
    }
  }

  fun updateAddSegmentsDraft(segments: Int) {
    _uiState.update { it.copy(addSegmentsDraft = segments.coerceIn(1, 32)) }
  }

  fun confirmAddLinks(startImmediately: Boolean) {
    _uiState.update { state ->
      val tokens = parseMixedLinks(state.addLinksDraft)
      val entries =
        if (tokens.isEmpty()) {
          listOf("https://cdn.example.org/release-archive-${nextSampleCounter}.tar.zst")
        } else {
          tokens
        }

      val newItems =
        entries.map { raw ->
          val idx = nextSampleCounter++
          val sourceType = detectSourceType(raw)
          val fileName = extractDisplayName(raw, sourceType, idx)
          val host = extractSourceHost(raw, sourceType)
          val status = if (startImmediately) DownloadStatus.DOWNLOADING else DownloadStatus.QUEUED
          val speed = "0 B/s"
          val eta = if (startImmediately) "Starting..." else "Queued"
          val isTorrent = sourceType == DownloadSourceType.TORRENT || sourceType == DownloadSourceType.MAGNET
          val defaultTrackers =
            if (isTorrent) listOf("udp://tracker.opentrackr.org:1337/announce") else emptyList()
          val defaultTorrentFiles =
            if (isTorrent) {
              val root = fileName.removeSuffix(".torrent")
              listOf(
                TorrentFileUi("f-$idx-1", "$root/README.txt", "8.4 KB", true),
                TorrentFileUi("f-$idx-2", "$root/payload/archive-part1.bin", "124.0 MB", true),
                TorrentFileUi("f-$idx-3", "$root/payload/archive-part2.bin", "60.0 MB", true),
                TorrentFileUi("f-$idx-4", "$root/checksums/sha256.txt", "1.2 KB", true),
              )
            } else {
              emptyList()
            }

          DownloadItemUi(
            id = "dl-$idx",
            fileName = fileName,
            sourceHost = host,
            sourceUrl = raw,
            savePath = state.defaultDownloadFolder,
            sourceType = sourceType,
            status = status,
            downloadedLabel = "0 B",
            totalLabel = "184.0 MB",
            totalBytesApprox = 184L,
            progress = 0f,
            speedLabel = speed,
            etaLabel = eta,
            segments = state.addSegmentsDraft,
            trackers = defaultTrackers,
            torrentFiles = defaultTorrentFiles,
          )
        }

      state.copy(
        items = newItems + state.items,
        activeDialog = ActiveDialog.NONE,
        addLinksDraft = "",
      )
    }
  }

  fun resetSampleListUi() {
    _uiState.update {
      it.copy(
        items = SampleDownloadItems.initial,
        selectedIds = emptySet(),
        statusFilter = StatusFilter.ALL,
        searchQuery = "",
        sortOption = SortOption.DATE_ADDED,
        queueOrder = QueueOrderOption.ORDER_ADDED,
      )
    }
  }

  companion object {
    fun parseMixedLinks(rawText: String): List<String> =
      rawText
        .split('\n', '\r', ';')
        .flatMap { line -> line.trim().split(Regex("\\s+")) }
        .map { it.trim().trim(',') }
        .filter { it.isNotEmpty() }

    fun detectSourceType(link: String): DownloadSourceType {
      val lower = link.lowercase()
      return when {
        lower.startsWith("magnet:") -> DownloadSourceType.MAGNET
        lower.endsWith(".torrent") ||
          lower.contains(".torrent?") ||
          lower.contains("/torrent") ||
          lower.startsWith("content://") -> DownloadSourceType.TORRENT
        else -> DownloadSourceType.HTTP
      }
    }

    private fun extractDisplayName(
      raw: String,
      type: DownloadSourceType,
      fallbackIndex: Int,
    ): String {
      if (type == DownloadSourceType.MAGNET) {
        val dnParam = raw.substringAfter("dn=", "").substringBefore('&')
        if (dnParam.isNotEmpty()) {
          return runCatching { URLDecoder.decode(dnParam, "UTF-8") }.getOrDefault(dnParam)
        }
        val hash = raw.substringAfter("btih:", "").substringBefore('&').take(10)
        return if (hash.isNotEmpty()) "magnet-$hash.torrent" else "magnet-transfer-$fallbackIndex"
      }
      val segment = raw.substringBefore('?').substringAfterLast('/').trim()
      return segment.ifEmpty {
        if (type == DownloadSourceType.TORRENT) "package-$fallbackIndex.torrent"
        else "download-$fallbackIndex.bin"
      }
    }

    private fun extractSourceHost(raw: String, type: DownloadSourceType): String {
      if (type == DownloadSourceType.MAGNET) return "Magnet / DHT Swarm"
      if (raw.startsWith("content://")) return "Local .torrent file"
      val cleaned = raw.removePrefix("https://").removePrefix("http://").removePrefix("ftp://")
      val host = cleaned.substringBefore('/').trim()
      return host.ifEmpty { "local.torrent" }
    }
  }
}
