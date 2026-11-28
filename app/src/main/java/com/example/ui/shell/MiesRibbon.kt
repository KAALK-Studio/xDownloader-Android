package com.example.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.MiesAdaptiveActionButton
import com.example.ui.components.MiesDisplaySafePadding
import com.example.ui.components.MiesIconButton
import com.example.ui.components.MiesIcons
import com.example.ui.model.ActiveDialog
import com.example.ui.model.DownloadItemUi
import com.example.ui.model.DownloadManagerUiState
import com.example.ui.model.DownloadSourceType
import com.example.ui.model.DownloadStatus
import com.example.ui.model.LayoutMode
import com.example.ui.model.QueueOrderOption
import com.example.ui.model.RibbonState
import com.example.ui.model.RibbonTab
import com.example.ui.model.SortOption
import com.example.ui.model.StatusFilter
import com.example.ui.model.queueOrderLabel
import com.example.ui.model.ribbonTabLabel
import com.example.ui.model.sortOptionLabel
import com.example.ui.model.statusFilterLabel
import com.example.ui.theme.MiesDimens
import com.example.ui.theme.MiesTheme

@Composable
fun MiesRibbon(
  state: DownloadManagerUiState,
  safePadding: MiesDisplaySafePadding,
  showMenuButton: Boolean,
  onOpenMenu: () -> Unit,
  onSelectTab: (RibbonTab) -> Unit,
  onToggleCollapse: () -> Unit,
  onTogglePin: () -> Unit,
  onCommandExecuted: () -> Unit,
  onOpenDialog: (ActiveDialog) -> Unit,
  onChangeLocationSelected: () -> Unit,
  onRedownloadSelected: () -> Unit,
  onForceRecheckSelected: () -> Unit,
  onEditTrackersSelected: () -> Unit,
  onRemoveSelected: () -> Unit,
  onDeleteWithFilesSelected: () -> Unit,
  onStartSelected: () -> Unit,
  onForceStartSelected: () -> Unit,
  onPauseSelected: () -> Unit,
  onStopSelected: () -> Unit,
  onStartAll: () -> Unit,
  onStopAll: () -> Unit,
  onSelectQueueOrder: (QueueOrderOption) -> Unit,
  onSelectStatusFilter: (StatusFilter) -> Unit,
  onSelectSortOption: (SortOption) -> Unit,
  onSelectLayoutMode: (LayoutMode) -> Unit,
  onToggleSearch: () -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val isExpanded = state.ribbonState != RibbonState.COLLAPSED
  val isPinned = state.ribbonState == RibbonState.PINNED
  val hasSelection = state.selectedIds.isNotEmpty()
  val selectedItems =
    remember(state.items, state.selectedIds) { state.items.filter { it.id in state.selectedIds } }
  val hasTorrentOrMagnetSelected =
    remember(selectedItems) {
      selectedItems.any {
        it.sourceType == DownloadSourceType.TORRENT ||
          it.sourceType == DownloadSourceType.MAGNET
      }
    }
  val showLabels = state.showButtonLabels
  val showIcons = !state.showButtonLabels || state.showButtonIcons

  Column(modifier = modifier.fillMaxWidth().background(colors.background)) {
    // Upper Row: Hamburger Menu + Tabs (Download, Queue, View) + Pin & Collapse
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .padding(
            top = safePadding.topInset,
            start = maxOf(MiesDimens.space2, safePadding.cutoutStart),
            end = maxOf(MiesDimens.space2, safePadding.cutoutEnd),
          )
          .height(48.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (showMenuButton) {
        MiesIconButton(
          icon = MiesIcons.Menu,
          contentDescription = strings.openMenuDesc,
          onClick = onOpenMenu,
          iconSize = 18.dp,
          touchSize = 36.dp,
          testTag = "app_bar_menu_button",
        )
      }

      Row(
        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        RibbonTab.entries.forEach { tab ->
          val selected = tab == state.activeTab && isExpanded
          RibbonTabItem(
            label = strings.ribbonTabLabel(tab),
            selected = selected,
            onClick = { onSelectTab(tab) },
            testTag = "ribbon_tab_${tab.name.lowercase()}",
          )
        }
      }

      if (isExpanded) {
        MiesIconButton(
          icon = MiesIcons.Pin,
          contentDescription = if (isPinned) strings.unpinRibbonDesc else strings.pinRibbonDesc,
          selected = isPinned,
          onClick = onTogglePin,
          iconSize = 16.dp,
          touchSize = 36.dp,
          testTag = "ribbon_pin_button",
        )
        Spacer(Modifier.width(MiesDimens.space1))
      }

      MiesIconButton(
        icon = if (isExpanded) MiesIcons.ChevronUp else MiesIcons.ChevronDown,
        contentDescription = if (isExpanded) strings.collapseRibbonDesc else strings.expandRibbonDesc,
        onClick = onToggleCollapse,
        iconSize = 18.dp,
        touchSize = 36.dp,
        testTag = "ribbon_collapse_button",
      )
    }

    HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)

    // Lower Single-Row Ribbon Command Area (never wraps; adapts cleanly for icon-only / icon+label / label-only)
    AnimatedVisibility(
      visible = isExpanded,
      enter =
        expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(200)),
      exit =
        shrinkVertically(animationSpec = tween(210)) + fadeOut(animationSpec = tween(170)),
    ) {
      Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .height(48.dp)
              .horizontalScroll(rememberScrollState())
              .padding(
                start = maxOf(MiesDimens.space2, safePadding.cutoutStart),
                end = maxOf(MiesDimens.space2, safePadding.cutoutEnd),
              ),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(MiesDimens.space1),
        ) {
          when (state.activeTab) {
            RibbonTab.DOWNLOAD ->
              DownloadRibbonCommands(
                showLabels = showLabels,
                showIcons = showIcons,
                hasSelection = hasSelection,
                hasTorrentOrMagnetSelected = hasTorrentOrMagnetSelected,
                onAddLinks = {
                  onOpenDialog(ActiveDialog.ADD_DOWNLOAD)
                  onCommandExecuted()
                },
                onExportList = {
                  onOpenDialog(ActiveDialog.EXPORT_LIST)
                  onCommandExecuted()
                },
                onChangeLocation = {
                  onChangeLocationSelected()
                  onCommandExecuted()
                },
                onRedownload = {
                  onRedownloadSelected()
                  onCommandExecuted()
                },
                onForceRecheck = {
                  onForceRecheckSelected()
                  onCommandExecuted()
                },
                onEditTrackers = {
                  onEditTrackersSelected()
                  onCommandExecuted()
                },
                onRemoveDownload = {
                  onRemoveSelected()
                  onCommandExecuted()
                },
                onDeleteWithFiles = {
                  onDeleteWithFilesSelected()
                  onCommandExecuted()
                },
              )
            RibbonTab.QUEUE ->
              QueueRibbonCommands(
                showLabels = showLabels,
                showIcons = showIcons,
                selectedItems = selectedItems,
                queueOrder = state.queueOrder,
                onStartSelected = {
                  onStartSelected()
                  onCommandExecuted()
                },
                onForceStartSelected = {
                  onForceStartSelected()
                  onCommandExecuted()
                },
                onPauseSelected = {
                  onPauseSelected()
                  onCommandExecuted()
                },
                onStopSelected = {
                  onStopSelected()
                  onCommandExecuted()
                },
                onStartAll = {
                  onStartAll()
                  onCommandExecuted()
                },
                onStopAll = {
                  onStopAll()
                  onCommandExecuted()
                },
                onSelectOrder = {
                  onSelectQueueOrder(it)
                  onCommandExecuted()
                },
              )
            RibbonTab.VIEW ->
              ViewRibbonCommands(
                showLabels = showLabels,
                showIcons = showIcons,
                statusFilter = state.statusFilter,
                sortOption = state.sortOption,
                layoutMode = state.layoutMode,
                searchActive = state.searchActive,
                onSelectStatus = {
                  onSelectStatusFilter(it)
                  onCommandExecuted()
                },
                onSelectSort = {
                  onSelectSortOption(it)
                  onCommandExecuted()
                },
                onSelectLayout = {
                  onSelectLayoutMode(it)
                  onCommandExecuted()
                },
                onToggleSearch = {
                  onToggleSearch()
                  onCommandExecuted()
                },
                onRefresh = {
                  onRefresh()
                  onCommandExecuted()
                },
              )
          }
        }

        HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
      }
    }
  }
}

@Composable
private fun RibbonTabItem(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val colors = MiesTheme.colors
  Column(
    modifier =
      Modifier.testTag(testTag)
        .height(48.dp)
        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
        .clickable(
          role = Role.Tab,
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(color = colors.accent),
          onClick = onClick,
        )
        .padding(horizontal = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Spacer(Modifier.height(4.dp))
    Text(
      text = label,
      style =
        MiesTheme.typography.body.copy(
          fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
        ),
      color = if (selected) colors.textPrimary else colors.textSecondary,
      maxLines = 1,
    )
    Box(
      modifier =
        Modifier.width(30.dp)
          .height(2.dp)
          .background(if (selected) colors.accent else Color.Transparent)
    )
  }
}

@Composable
private fun DownloadRibbonCommands(
  showLabels: Boolean,
  showIcons: Boolean,
  hasSelection: Boolean,
  hasTorrentOrMagnetSelected: Boolean,
  onAddLinks: () -> Unit,
  onExportList: () -> Unit,
  onChangeLocation: () -> Unit,
  onRedownload: () -> Unit,
  onForceRecheck: () -> Unit,
  onEditTrackers: () -> Unit,
  onRemoveDownload: () -> Unit,
  onDeleteWithFiles: () -> Unit,
) {
  val strings = MiesTheme.strings
  RibbonCommandButton(
    icon = MiesIcons.Plus,
    label = strings.add,
    contentDescription = strings.addLinksDesc,
    showLabel = showLabels,
    showIcon = showIcons,
    highlighted = true,
    onClick = onAddLinks,
    testTag = "ribbon_add_url",
  )
  RibbonCommandButton(
    icon = MiesIcons.Export,
    label = strings.exportLabel,
    contentDescription = strings.exportDesc,
    showLabel = showLabels,
    showIcon = showIcons,
    onClick = onExportList,
    testTag = "ribbon_export",
  )
  RibbonVerticalDivider()
  RibbonCommandButton(
    icon = MiesIcons.Folder,
    label = strings.location,
    contentDescription = strings.locationDesc,
    showLabel = showLabels,
    showIcon = showIcons,
    enabled = hasSelection,
    onClick = onChangeLocation,
    testTag = "ribbon_change_location",
  )
  RibbonCommandButton(
    icon = MiesIcons.RotateCcw,
    label = strings.redownload,
    contentDescription = strings.redownload,
    showLabel = showLabels,
    showIcon = showIcons,
    enabled = hasSelection,
    onClick = onRedownload,
    testTag = "ribbon_redownload",
  )
  RibbonCommandButton(
    icon = MiesIcons.ShieldCheck,
    label = strings.recheck,
    contentDescription = strings.forceRecheck,
    showLabel = showLabels,
    showIcon = showIcons,
    enabled = hasTorrentOrMagnetSelected,
    onClick = onForceRecheck,
    testTag = "ribbon_force_recheck",
  )
  RibbonCommandButton(
    icon = MiesIcons.EditTrackers,
    label = strings.trackers,
    contentDescription = strings.editTrackers,
    showLabel = showLabels,
    showIcon = showIcons,
    enabled = hasTorrentOrMagnetSelected,
    onClick = onEditTrackers,
    testTag = "ribbon_edit_trackers",
  )
  RibbonVerticalDivider()
  RibbonCommandButton(
    icon = MiesIcons.Trash,
    label = strings.remove,
    contentDescription = strings.removeDownloadDesc,
    showLabel = showLabels,
    showIcon = showIcons,
    enabled = hasSelection,
    onClick = onRemoveDownload,
    testTag = "ribbon_remove",
  )
  RibbonCommandButton(
    icon = MiesIcons.TrashFiles,
    label = strings.deleteFiles,
    contentDescription = strings.deleteDownloadFilesDesc,
    showLabel = showLabels,
    showIcon = showIcons,
    enabled = hasSelection,
    onClick = onDeleteWithFiles,
    testTag = "ribbon_delete_files",
  )
}

@Composable
private fun QueueRibbonCommands(
  showLabels: Boolean,
  showIcons: Boolean,
  selectedItems: List<DownloadItemUi>,
  queueOrder: QueueOrderOption,
  onStartSelected: () -> Unit,
  onForceStartSelected: () -> Unit,
  onPauseSelected: () -> Unit,
  onStopSelected: () -> Unit,
  onStartAll: () -> Unit,
  onStopAll: () -> Unit,
  onSelectOrder: (QueueOrderOption) -> Unit,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  var orderExpanded by remember { mutableStateOf(false) }
  val hasSelection = selectedItems.isNotEmpty()

  val startHighlighted =
    hasSelection &&
      selectedItems.all { (it.status == DownloadStatus.DOWNLOADING || it.isSeeding) && !it.forceStarted }
  val forceStartHighlighted =
    hasSelection &&
      selectedItems.all { (it.status == DownloadStatus.DOWNLOADING || it.isSeeding) && it.forceStarted }
  val pauseHighlighted = hasSelection && selectedItems.all { it.status == DownloadStatus.PAUSED }
  val stopHighlighted =
    hasSelection &&
      selectedItems.all {
        it.status == DownloadStatus.STOPPED ||
          (it.status == DownloadStatus.COMPLETED &&
            (it.sourceType == DownloadSourceType.TORRENT || it.sourceType == DownloadSourceType.MAGNET) &&
            !it.isSeeding)
      }

  RibbonCommandButton(
    icon = MiesIcons.Play,
    label = strings.start,
    contentDescription = strings.start,
    showLabel = showLabels,
    showIcon = showIcons,
    enabled = hasSelection,
    highlighted = startHighlighted,
    onClick = onStartSelected,
    testTag = "ribbon_start_selected",
  )
  RibbonCommandButton(
    icon = MiesIcons.Zap,
    label = strings.forceStart,
    contentDescription = strings.forceStart,
    showLabel = showLabels,
    showIcon = showIcons,
    enabled = hasSelection,
    highlighted = forceStartHighlighted,
    onClick = onForceStartSelected,
    testTag = "ribbon_force_start",
  )
  RibbonCommandButton(
    icon = MiesIcons.Pause,
    label = strings.pause,
    contentDescription = strings.pause,
    showLabel = showLabels,
    showIcon = showIcons,
    enabled = hasSelection,
    highlighted = pauseHighlighted,
    onClick = onPauseSelected,
    testTag = "ribbon_pause_selected",
  )
  RibbonCommandButton(
    icon = MiesIcons.Stop,
    label = strings.stop,
    contentDescription = strings.stop,
    showLabel = showLabels,
    showIcon = showIcons,
    enabled = hasSelection,
    highlighted = stopHighlighted,
    onClick = onStopSelected,
    testTag = "ribbon_stop_selected",
  )

  RibbonVerticalDivider()

  RibbonCommandButton(
    icon = MiesIcons.PlayAll,
    label = strings.startAll,
    contentDescription = strings.startAll,
    showLabel = showLabels,
    showIcon = showIcons,
    onClick = onStartAll,
    testTag = "ribbon_start_all",
  )
  RibbonCommandButton(
    icon = MiesIcons.StopAll,
    label = strings.stopAll,
    contentDescription = strings.stopAll,
    showLabel = showLabels,
    showIcon = showIcons,
    onClick = onStopAll,
    testTag = "ribbon_stop_all",
  )

  RibbonVerticalDivider()

  Box {
    RibbonCommandButton(
      icon = MiesIcons.Sort,
      label = strings.order,
      contentDescription = strings.order,
      showLabel = showLabels,
      showIcon = showIcons,
      highlighted = queueOrder != QueueOrderOption.ORDER_ADDED,
      onClick = { orderExpanded = true },
      testTag = "ribbon_queue_order",
    )
    DropdownMenu(
      expanded = orderExpanded,
      onDismissRequest = { orderExpanded = false },
      modifier =
        Modifier.background(colors.surfaceElevated)
          .border(MiesDimens.borderWidth, colors.border, RoundedCornerShape(MiesDimens.radiusButton)),
    ) {
      QueueOrderOption.entries.forEach { opt ->
        DropdownMenuItem(
          text = {
            Text(
              text = strings.queueOrderLabel(opt),
              style = MiesTheme.typography.body,
              color = if (opt == queueOrder) colors.accent else colors.textPrimary,
            )
          },
          trailingIcon = {
            if (opt == queueOrder) {
              Icon(
                imageVector = MiesIcons.Check,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(16.dp),
              )
            }
          },
          onClick = {
            orderExpanded = false
            onSelectOrder(opt)
          },
        )
      }
    }
  }
}

@Composable
private fun ViewRibbonCommands(
  showLabels: Boolean,
  showIcons: Boolean,
  statusFilter: StatusFilter,
  sortOption: SortOption,
  layoutMode: LayoutMode,
  searchActive: Boolean,
  onSelectStatus: (StatusFilter) -> Unit,
  onSelectSort: (SortOption) -> Unit,
  onSelectLayout: (LayoutMode) -> Unit,
  onToggleSearch: () -> Unit,
  onRefresh: () -> Unit,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  var filterExpanded by remember { mutableStateOf(false) }
  var sortExpanded by remember { mutableStateOf(false) }

  Box {
    RibbonCommandButton(
      icon = MiesIcons.Filter,
      label = strings.filter,
      contentDescription = strings.filter,
      showLabel = showLabels,
      showIcon = showIcons,
      highlighted = statusFilter != StatusFilter.ALL,
      onClick = { filterExpanded = true },
      testTag = "ribbon_filter_dropdown",
    )
    DropdownMenu(
      expanded = filterExpanded,
      onDismissRequest = { filterExpanded = false },
      modifier =
        Modifier.background(colors.surfaceElevated)
          .border(MiesDimens.borderWidth, colors.border, RoundedCornerShape(MiesDimens.radiusButton)),
    ) {
      StatusFilter.entries.forEach { opt ->
        DropdownMenuItem(
          text = {
            Text(
              text = strings.statusFilterLabel(opt),
              style = MiesTheme.typography.body,
              color = if (opt == statusFilter) colors.accent else colors.textPrimary,
            )
          },
          trailingIcon = {
            if (opt == statusFilter) {
              Icon(
                imageVector = MiesIcons.Check,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(16.dp),
              )
            }
          },
          onClick = {
            filterExpanded = false
            onSelectStatus(opt)
          },
        )
      }
    }
  }

  Box {
    RibbonCommandButton(
      icon = MiesIcons.Sort,
      label = strings.sort,
      contentDescription = strings.sort,
      showLabel = showLabels,
      showIcon = showIcons,
      highlighted = sortOption != SortOption.DATE_ADDED,
      onClick = { sortExpanded = true },
      testTag = "ribbon_sort_dropdown",
    )
    DropdownMenu(
      expanded = sortExpanded,
      onDismissRequest = { sortExpanded = false },
      modifier =
        Modifier.background(colors.surfaceElevated)
          .border(MiesDimens.borderWidth, colors.border, RoundedCornerShape(MiesDimens.radiusButton)),
    ) {
      SortOption.entries.forEach { opt ->
        DropdownMenuItem(
          text = {
            Text(
              text = strings.sortOptionLabel(opt),
              style = MiesTheme.typography.body,
              color = if (opt == sortOption) colors.accent else colors.textPrimary,
            )
          },
          trailingIcon = {
            if (opt == sortOption) {
              Icon(
                imageVector = MiesIcons.Check,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(16.dp),
              )
            }
          },
          onClick = {
            sortExpanded = false
            onSelectSort(opt)
          },
        )
      }
    }
  }

  RibbonCommandButton(
    icon = MiesIcons.Search,
    label = strings.search,
    contentDescription = strings.search,
    showLabel = showLabels,
    showIcon = showIcons,
    highlighted = searchActive,
    onClick = onToggleSearch,
    testTag = "ribbon_search_toggle",
  )

  RibbonVerticalDivider()

  RibbonCommandButton(
    icon = MiesIcons.ListLayout,
    label = strings.listView,
    contentDescription = strings.listView,
    showLabel = showLabels,
    showIcon = showIcons,
    highlighted = layoutMode == LayoutMode.LIST,
    onClick = { onSelectLayout(LayoutMode.LIST) },
    testTag = "ribbon_layout_list",
  )
  RibbonCommandButton(
    icon = MiesIcons.GridLayout,
    label = strings.gridView,
    contentDescription = strings.gridView,
    showLabel = showLabels,
    showIcon = showIcons,
    highlighted = layoutMode == LayoutMode.GRID,
    onClick = { onSelectLayout(LayoutMode.GRID) },
    testTag = "ribbon_layout_grid",
  )

  RibbonVerticalDivider()

  RibbonCommandButton(
    icon = MiesIcons.Refresh,
    label = strings.reset,
    contentDescription = strings.reset,
    showLabel = showLabels,
    showIcon = showIcons,
    onClick = onRefresh,
    testTag = "ribbon_refresh",
  )
}

@Composable
private fun RibbonCommandButton(
  icon: ImageVector,
  label: String,
  contentDescription: String,
  showLabel: Boolean,
  showIcon: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  highlighted: Boolean = false,
  tint: Color? = null,
  testTag: String? = null,
) {
  MiesAdaptiveActionButton(
    icon = icon,
    label = label,
    contentDescription = contentDescription,
    showLabel = showLabel,
    showIcon = showIcon,
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    highlighted = highlighted,
    tint = tint,
    buttonSize = 36.dp,
    iconSize = 18.dp,
    surfaceBackground = false,
    testTag = testTag,
  )
}

@Composable
private fun RibbonVerticalDivider() {
  Box(
    modifier =
      Modifier.padding(horizontal = 3.dp)
        .width(MiesDimens.borderWidth)
        .height(22.dp)
        .background(MiesTheme.colors.border)
  )
}
