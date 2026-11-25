package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettingsEntity
import com.example.data.DownloadTaskEntity
import com.example.download.DownloadEngine
import com.example.download.DownloadStorageHelper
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
import com.example.ui.model.SortOption
import com.example.ui.model.SpeedUnit
import com.example.ui.model.StatusFilter
import com.example.ui.model.TorrentFileUi
import com.example.ui.theme.MiesAccent
import com.example.ui.theme.MiesThemeMode
import java.net.URLDecoder
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DownloadManagerViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val engine = DownloadEngine.getInstance(appContext)

  private val _uiState = MutableStateFlow(DownloadManagerUiState())
  val uiState: StateFlow<DownloadManagerUiState> = _uiState.asStateFlow()

  private var currentSettings = AppSettingsEntity()

  init {
    viewModelScope.launch {
      combine(
        engine.repository.allTasksFlow,
        engine.repository.settingsFlow,
        engine.speedSnapshot,
      ) { tasks, settingsOrNull, speedSnap ->
        Triple(tasks, settingsOrNull ?: AppSettingsEntity(), speedSnap)
      }.collect { (tasks, settings, speedSnap) ->
        currentSettings = settings
        val uiItems =
          tasks.map { entry ->
            engine.toUiModel(
              entity = entry.task,
              torrentFiles = entry.torrentFiles,
              live = speedSnap.perTask[entry.task.id],
            )
          }
        val validIds = uiItems.map { it.id }.toSet()

        _uiState.update { prev ->
          prev.copy(
            themeMode = settings.themeMode,
            accent = settings.accent,
            language = settings.language,
            showRibbon = settings.showRibbon,
            autoHideRibbon = settings.autoHideRibbon,
            ribbonState = settings.ribbonState,
            showStatusBar = settings.showStatusBar,
            showButtonLabels = settings.showButtonLabels,
            showButtonIcons = settings.showButtonIcons,
            statusFilter = settings.statusFilter,
            sortOption = settings.sortOption,
            layoutMode = settings.layoutMode,
            queueOrder = settings.queueOrder,
            defaultDownloadFolder = settings.defaultDownloadFolder,
            defaultDownloadTreeUri = settings.defaultDownloadTreeUri,
            maxConcurrent = settings.maxConcurrent,
            defaultSegments = settings.defaultSegments,
            pauseOnMetered = settings.pauseOnMetered,
            autoStartQueue = settings.autoStartQueue,
            schedulerEnabled = settings.schedulerEnabled,
            scheduleStartHour = settings.scheduleStartHour,
            scheduleStartMinute = settings.scheduleStartMinute,
            scheduleEndHour = settings.scheduleEndHour,
            scheduleEndMinute = settings.scheduleEndMinute,
            speedLimiterEnabled = settings.speedLimiterEnabled,
            downloadLimitValue = settings.downloadLimitValue,
            downloadLimitUnit = settings.downloadLimitUnit,
            uploadLimitValue = settings.uploadLimitValue,
            uploadLimitUnit = settings.uploadLimitUnit,
            totalDownloadBytesPerSec = speedSnap.totalDownloadBps,
            totalUploadBytesPerSec = speedSnap.totalUploadBps,
            items = uiItems,
            selectedIds = prev.selectedIds.intersect(validIds),
            inspectedItemId = prev.inspectedItemId?.takeIf { it in validIds },
          )
        }
      }
    }
  }

  private fun persistSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
    val updated = transform(currentSettings)
    currentSettings = updated
    viewModelScope.launch { engine.applySettings(updated) }
  }

  fun setThemeMode(mode: MiesThemeMode) {
    _uiState.update { it.copy(themeMode = mode) }
    persistSettings { it.copy(themeMode = mode) }
  }

  fun setAccent(accent: MiesAccent) {
    _uiState.update { it.copy(accent = accent) }
    persistSettings { it.copy(accent = accent) }
  }

  fun setLanguage(language: AppLanguage) {
    _uiState.update { it.copy(language = language) }
    persistSettings { it.copy(language = language) }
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
    persistSettings { it.copy(showStatusBar = enabled) }
  }

  fun toggleShowButtonLabels(enabled: Boolean) {
    _uiState.update { it.copy(showButtonLabels = enabled) }
    persistSettings { it.copy(showButtonLabels = enabled) }
  }

  fun toggleShowButtonIcons(enabled: Boolean) {
    _uiState.update { it.copy(showButtonIcons = enabled) }
    persistSettings { it.copy(showButtonIcons = enabled) }
  }

  fun toggleShowRibbon(enabled: Boolean) {
    val nextRibbon =
      if (enabled && _uiState.value.autoHideRibbon) RibbonState.COLLAPSED
      else if (enabled && _uiState.value.ribbonState == RibbonState.COLLAPSED) RibbonState.EXPANDED
      else _uiState.value.ribbonState
    _uiState.update { it.copy(showRibbon = enabled, ribbonState = nextRibbon) }
    persistSettings { it.copy(showRibbon = enabled, ribbonState = nextRibbon) }
  }

  fun toggleShowRibbonIcons(enabled: Boolean) {
    val next = if (enabled) RibbonState.EXPANDED else RibbonState.COLLAPSED
    _uiState.update { it.copy(ribbonState = next) }
    persistSettings { it.copy(ribbonState = next) }
  }

  fun toggleAutoHideRibbon(enabled: Boolean) {
    val nextRibbon = if (enabled) RibbonState.COLLAPSED else _uiState.value.ribbonState
    _uiState.update { it.copy(autoHideRibbon = enabled, ribbonState = nextRibbon) }
    persistSettings { it.copy(autoHideRibbon = enabled, ribbonState = nextRibbon) }
  }

  fun selectRibbonTab(tab: RibbonTab) {
    _uiState.update { state ->
      val nextRibbonState =
        if (state.ribbonState == RibbonState.COLLAPSED) RibbonState.EXPANDED else state.ribbonState
      state.copy(activeTab = tab, ribbonState = nextRibbonState)
    }
  }

  fun toggleRibbonCollapse() {
    val next =
      when (_uiState.value.ribbonState) {
        RibbonState.COLLAPSED -> RibbonState.EXPANDED
        RibbonState.EXPANDED,
        RibbonState.PINNED -> RibbonState.COLLAPSED
      }
    _uiState.update { it.copy(ribbonState = next) }
    persistSettings { it.copy(ribbonState = next) }
  }

  fun toggleRibbonPin() {
    val next =
      when (_uiState.value.ribbonState) {
        RibbonState.PINNED -> RibbonState.EXPANDED
        RibbonState.EXPANDED,
        RibbonState.COLLAPSED -> RibbonState.PINNED
      }
    val nextAutoHide = if (next == RibbonState.PINNED) false else _uiState.value.autoHideRibbon
    _uiState.update { it.copy(ribbonState = next, autoHideRibbon = nextAutoHide) }
    persistSettings { it.copy(ribbonState = next, autoHideRibbon = nextAutoHide) }
  }

  fun collapseTemporaryRibbon() {
    _uiState.update { state ->
      if (state.ribbonState == RibbonState.EXPANDED) state.copy(ribbonState = RibbonState.COLLAPSED)
      else state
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
    persistSettings { it.copy(statusFilter = filter) }
  }

  fun setSortOption(sort: SortOption) {
    _uiState.update { it.copy(sortOption = sort) }
    persistSettings { it.copy(sortOption = sort) }
  }

  fun setLayoutMode(mode: LayoutMode) {
    _uiState.update { it.copy(layoutMode = mode) }
    persistSettings { it.copy(layoutMode = mode) }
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
    val current = _uiState.value.items
    val reorderedIds =
      when (order) {
        QueueOrderOption.ORDER_ADDED -> current.map { it.id }
        QueueOrderOption.NAME -> current.sortedBy { it.fileName.lowercase() }.map { it.id }
        QueueOrderOption.SIZE -> current.sortedByDescending { it.totalBytesApprox }.map { it.id }
        QueueOrderOption.TYPE ->
          current
            .sortedWith(compareBy<DownloadItemUi> { it.sourceType.name }.thenBy { it.fileName.lowercase() })
            .map { it.id }
      }
    persistSettings { it.copy(queueOrder = order) }
    viewModelScope.launch { engine.reorderTasks(reorderedIds) }
  }

  fun setDefaultDownloadFolder(path: String, treeUri: String? = null) {
    val clean = path.trim().ifEmpty { "Downloads/iGet" }
    _uiState.update { it.copy(defaultDownloadFolder = clean, defaultDownloadTreeUri = treeUri) }
    persistSettings { it.copy(defaultDownloadFolder = clean, defaultDownloadTreeUri = treeUri) }
  }

  fun setMaxConcurrent(count: Int) {
    val clamped = count.coerceIn(1, 32)
    _uiState.update { it.copy(maxConcurrent = clamped) }
    persistSettings { it.copy(maxConcurrent = clamped) }
  }

  fun setDefaultSegments(segments: Int) {
    val clamped = segments.coerceIn(1, 32)
    _uiState.update { it.copy(defaultSegments = clamped) }
    persistSettings { it.copy(defaultSegments = clamped) }
  }

  fun updateItemSegments(id: String, segments: Int) {
    val clamped = segments.coerceIn(1, 32)
    viewModelScope.launch { engine.updateSegmentsCount(id, clamped) }
  }

  fun togglePauseOnMetered(enabled: Boolean) {
    _uiState.update { it.copy(pauseOnMetered = enabled) }
    persistSettings { it.copy(pauseOnMetered = enabled) }
  }

  fun toggleAutoStartQueue(enabled: Boolean) {
    _uiState.update { it.copy(autoStartQueue = enabled) }
    persistSettings { it.copy(autoStartQueue = enabled) }
  }

  fun toggleScheduler(enabled: Boolean) {
    _uiState.update { state ->
      state.copy(
        schedulerEnabled = enabled,
        expandedMenuSection = if (enabled) MenuSection.SCHEDULER else state.expandedMenuSection,
      )
    }
    persistSettings { it.copy(schedulerEnabled = enabled) }
  }

  fun adjustScheduleStart(deltaMinutes: Int) {
    val state = _uiState.value
    val total = ((state.scheduleStartHour * 60 + state.scheduleStartMinute + deltaMinutes) % 1440 + 1440) % 1440
    val h = total / 60
    val m = total % 60
    _uiState.update { it.copy(scheduleStartHour = h, scheduleStartMinute = m) }
    persistSettings { it.copy(scheduleStartHour = h, scheduleStartMinute = m) }
  }

  fun adjustScheduleEnd(deltaMinutes: Int) {
    val state = _uiState.value
    val total = ((state.scheduleEndHour * 60 + state.scheduleEndMinute + deltaMinutes) % 1440 + 1440) % 1440
    val h = total / 60
    val m = total % 60
    _uiState.update { it.copy(scheduleEndHour = h, scheduleEndMinute = m) }
    persistSettings { it.copy(scheduleEndHour = h, scheduleEndMinute = m) }
  }

  fun toggleSpeedLimiter(enabled: Boolean) {
    _uiState.update { state ->
      state.copy(
        speedLimiterEnabled = enabled,
        expandedMenuSection = if (enabled) MenuSection.SPEED_LIMITER else state.expandedMenuSection,
      )
    }
    persistSettings { it.copy(speedLimiterEnabled = enabled) }
  }

  fun updateDownloadLimit(value: Int? = null, unit: SpeedUnit? = null) {
    val state = _uiState.value
    val nextUnit = unit ?: state.downloadLimitUnit
    val maxVal = if (nextUnit == SpeedUnit.KB_S) 50000 else 500
    val nextValue = (value ?: state.downloadLimitValue).coerceIn(1, maxVal)
    _uiState.update { it.copy(downloadLimitValue = nextValue, downloadLimitUnit = nextUnit) }
    persistSettings { it.copy(downloadLimitValue = nextValue, downloadLimitUnit = nextUnit) }
  }

  fun updateUploadLimit(value: Int? = null, unit: SpeedUnit? = null) {
    val state = _uiState.value
    val nextUnit = unit ?: state.uploadLimitUnit
    val maxVal = if (nextUnit == SpeedUnit.KB_S) 50000 else 500
    val nextValue = (value ?: state.uploadLimitValue).coerceIn(1, maxVal)
    _uiState.update { it.copy(uploadLimitValue = nextValue, uploadLimitUnit = nextUnit) }
    persistSettings { it.copy(uploadLimitValue = nextValue, uploadLimitUnit = nextUnit) }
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
    val mutable = _uiState.value.items.map { it.id }.toMutableList()
    val fromIndex = mutable.indexOf(draggedId)
    val toIndex = mutable.indexOf(targetId)
    if (fromIndex < 0 || toIndex < 0) return
    val moved = mutable.removeAt(fromIndex)
    mutable.add(toIndex, moved)
    persistSettings { it.copy(sortOption = SortOption.DATE_ADDED, queueOrder = QueueOrderOption.ORDER_ADDED) }
    viewModelScope.launch { engine.reorderTasks(mutable) }
  }

  fun moveToTop(id: String) {
    val mutable = _uiState.value.items.map { it.id }.toMutableList()
    val idx = mutable.indexOf(id)
    if (idx <= 0) return
    mutable.removeAt(idx)
    mutable.add(0, id)
    persistSettings { it.copy(sortOption = SortOption.DATE_ADDED, queueOrder = QueueOrderOption.ORDER_ADDED) }
    viewModelScope.launch { engine.reorderTasks(mutable) }
  }

  fun moveToBottom(id: String) {
    val mutable = _uiState.value.items.map { it.id }.toMutableList()
    val idx = mutable.indexOf(id)
    if (idx < 0 || idx >= mutable.lastIndex) return
    mutable.removeAt(idx)
    mutable.add(id)
    persistSettings { it.copy(sortOption = SortOption.DATE_ADDED, queueOrder = QueueOrderOption.ORDER_ADDED) }
    viewModelScope.launch { engine.reorderTasks(mutable) }
  }

  private fun isTorrentOrMagnet(item: DownloadItemUi): Boolean =
    item.sourceType == DownloadSourceType.TORRENT || item.sourceType == DownloadSourceType.MAGNET

  fun toggleItemStatusUi(id: String) {
    val item = _uiState.value.items.firstOrNull { it.id == id } ?: return
    viewModelScope.launch {
      when (item.status) {
        DownloadStatus.DOWNLOADING -> engine.pauseTask(id)
        DownloadStatus.PAUSED,
        DownloadStatus.STOPPED,
        DownloadStatus.QUEUED,
        DownloadStatus.FAILED -> engine.startTask(id, forceStart = false)
        DownloadStatus.COMPLETED ->
          if (isTorrentOrMagnet(item)) {
            if (item.isSeeding) engine.stopTask(id) else engine.startTask(id, forceStart = false)
          }
      }
    }
  }

  fun pauseIdUi(id: String) {
    viewModelScope.launch { engine.pauseTask(id) }
  }

  fun stopIdUi(id: String) {
    viewModelScope.launch { engine.stopTask(id) }
  }

  fun startSelectedUi(forceStart: Boolean = false) {
    val selected = _uiState.value.selectedIds.toList()
    if (selected.isEmpty()) return
    viewModelScope.launch {
      selected.forEach { id -> engine.startTask(id, forceStart = forceStart) }
    }
  }

  fun forceStartIdUi(id: String) {
    viewModelScope.launch { engine.startTask(id, forceStart = true) }
  }

  fun pauseSelectedUi() {
    val selected = _uiState.value.selectedIds.toList()
    if (selected.isEmpty()) return
    viewModelScope.launch {
      selected.forEach { id -> engine.pauseTask(id) }
    }
  }

  fun stopSelectedUi() {
    val selected = _uiState.value.selectedIds.toList()
    if (selected.isEmpty()) return
    viewModelScope.launch {
      selected.forEach { id -> engine.stopTask(id) }
    }
  }

  fun startAllUi() {
    viewModelScope.launch { engine.startAllEligible() }
  }

  fun stopAllUi() {
    viewModelScope.launch { engine.stopAllActive() }
  }

  fun redownloadIdsUi(targetIds: Set<String>) {
    if (targetIds.isEmpty()) return
    viewModelScope.launch { engine.redownload(targetIds) }
  }

  fun forceRecheckIdsUi(targetIds: Set<String>) {
    if (targetIds.isEmpty()) return
    viewModelScope.launch { engine.forceRecheck(targetIds) }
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
    val item = _uiState.value.items.firstOrNull { it.id == itemId } ?: return
    val nextFiles = transform(item.torrentFiles)
    viewModelScope.launch { engine.updateTorrentFilesSelection(itemId, nextFiles) }
  }

  fun removeIdsUi(targetIds: Set<String>) {
    if (targetIds.isEmpty()) return
    viewModelScope.launch { engine.removeTasks(targetIds, deleteFiles = false) }
  }

  fun openDeleteWithFilesDialog(targetIds: Set<String>) {
    if (targetIds.isEmpty()) return
    _uiState.update {
      it.copy(deleteWithFilesTargetIds = targetIds, activeDialog = ActiveDialog.DELETE_WITH_FILES)
    }
  }

  fun confirmDeleteWithFiles() {
    val targets = _uiState.value.deleteWithFilesTargetIds
    _uiState.update { it.copy(deleteWithFilesTargetIds = emptySet(), activeDialog = ActiveDialog.NONE) }
    if (targets.isNotEmpty()) {
      viewModelScope.launch { engine.removeTasks(targets, deleteFiles = true) }
    }
  }

  fun openChangeLocationDialog(targetIds: Set<String>) {
    if (targetIds.isEmpty()) return
    _uiState.update { state ->
      val firstPath = state.items.firstOrNull { it.id in targetIds }?.savePath ?: state.defaultDownloadFolder
      state.copy(
        changeLocationTargetIds = targetIds,
        changeLocationDraft = firstPath,
        changeLocationTreeUriDraft = state.defaultDownloadTreeUri,
        activeDialog = ActiveDialog.CHANGE_LOCATION,
      )
    }
  }

  fun updateChangeLocationDraft(path: String, treeUri: String? = null) {
    _uiState.update {
      it.copy(
        changeLocationDraft = path,
        changeLocationTreeUriDraft = treeUri ?: it.changeLocationTreeUriDraft,
      )
    }
  }

  fun confirmChangeLocation() {
    val state = _uiState.value
    val targets = state.changeLocationTargetIds
    val newPath = state.changeLocationDraft.trim().ifEmpty { state.defaultDownloadFolder }
    val newTreeUri = state.changeLocationTreeUriDraft
    _uiState.update {
      it.copy(
        changeLocationTargetIds = emptySet(),
        changeLocationTreeUriDraft = null,
        activeDialog = ActiveDialog.NONE,
      )
    }
    if (targets.isNotEmpty()) {
      viewModelScope.launch { engine.updateLocation(targets, newPath, newTreeUri) }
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
    val state = _uiState.value
    val itemId = state.editTrackersItemId ?: return
    val cleaned = state.editTrackersDraft.lines().map { it.trim() }.filter { it.isNotEmpty() }
    _uiState.update { it.copy(editTrackersItemId = null, activeDialog = ActiveDialog.NONE) }
    viewModelScope.launch { engine.updateTrackers(itemId, cleaned) }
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
    val state = _uiState.value
    val entries = parseMixedLinks(state.addLinksDraft)
    if (entries.isEmpty()) return

    val minSort = (state.items.minOfOrNull { it.hashCode() } ?: 0)
    val baseSortOrder = -state.items.size - entries.size
    val defaultSegments = state.addSegmentsDraft.coerceIn(1, 32)
    val defaultFolder = state.defaultDownloadFolder
    val defaultTreeUri = state.defaultDownloadTreeUri

    _uiState.update { it.copy(activeDialog = ActiveDialog.NONE, addLinksDraft = "") }

    viewModelScope.launch(Dispatchers.IO) {
      val entities =
        entries.mapIndexed { idx, raw ->
          val taskId = UUID.randomUUID().toString()
          val sourceType = detectSourceType(raw)
          val resolvedName =
            if (raw.startsWith("content://")) {
              DownloadStorageHelper.resolveUriDisplayName(appContext, Uri.parse(raw))
                ?: extractDisplayName(raw, sourceType, idx + 1)
            } else {
              extractDisplayName(raw, sourceType, idx + 1)
            }
          val host = extractSourceHost(raw, sourceType)
          DownloadTaskEntity(
            id = taskId,
            sortOrder = baseSortOrder + idx + minSort.coerceAtMost(0) * 0,
            fileName = resolvedName,
            sourceHost = host,
            sourceUrl = raw,
            sourceType = sourceType,
            status = if (startImmediately) DownloadStatus.DOWNLOADING else DownloadStatus.QUEUED,
            savePath = defaultFolder,
            saveTreeUri = defaultTreeUri,
            downloadedBytes = 0L,
            totalBytes = 0L,
            segments = defaultSegments,
            trackersJson = "[]",
            statusNote = if (startImmediately) "Connecting..." else null,
            createdAtMs = System.currentTimeMillis() + idx,
          )
        }
      engine.addTasks(entities, startImmediately = startImmediately)
    }
  }

  fun refreshQueueAndResetFilters() {
    _uiState.update {
      it.copy(
        selectedIds = emptySet(),
        statusFilter = StatusFilter.ALL,
        searchQuery = "",
        sortOption = SortOption.DATE_ADDED,
        queueOrder = QueueOrderOption.ORDER_ADDED,
      )
    }
    persistSettings {
      it.copy(
        statusFilter = StatusFilter.ALL,
        sortOption = SortOption.DATE_ADDED,
        queueOrder = QueueOrderOption.ORDER_ADDED,
      )
    }
    engine.scheduleReconcile()
  }

  companion object {
    fun parseMixedLinks(rawText: String): List<String> =
      rawText
        .split('\n', '\r', ';')
        .flatMap { line -> line.trim().split(Regex("\\s+")) }
        .map { it.trim().trim(',') }
        .filter {
          it.startsWith("http://", ignoreCase = true) ||
            it.startsWith("https://", ignoreCase = true) ||
            it.startsWith("magnet:", ignoreCase = true) ||
            it.startsWith("content://", ignoreCase = true) ||
            it.startsWith("file://", ignoreCase = true)
        }

    fun detectSourceType(link: String): DownloadSourceType {
      val lower = link.lowercase()
      return when {
        lower.startsWith("magnet:") -> DownloadSourceType.MAGNET
        lower.endsWith(".torrent") ||
          lower.contains(".torrent?") ||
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
      val segment =
        runCatching {
          URLDecoder.decode(raw.substringBefore('?').substringAfterLast('/').trim(), "UTF-8")
        }.getOrDefault(raw.substringBefore('?').substringAfterLast('/').trim())
      return segment.ifEmpty {
        if (type == DownloadSourceType.TORRENT) "package-$fallbackIndex.torrent"
        else "download-$fallbackIndex.bin"
      }
    }

    private fun extractSourceHost(raw: String, type: DownloadSourceType): String {
      if (type == DownloadSourceType.MAGNET) return "Magnet / DHT Swarm"
      if (raw.startsWith("content://") || raw.startsWith("file://")) return "Local .torrent file"
      val cleaned = raw.removePrefix("https://").removePrefix("http://").removePrefix("ftp://")
      val host = cleaned.substringBefore('/').trim()
      return host.ifEmpty { "direct" }
    }
  }
}
