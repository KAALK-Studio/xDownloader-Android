package com.example.ui.workspace

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.MiesDisplaySafePadding
import com.example.ui.components.MiesIconButton
import com.example.ui.components.MiesIcons
import com.example.ui.components.MiesSecondaryButton
import com.example.ui.components.MiesTextButton
import com.example.ui.components.MiesTextField
import com.example.ui.model.DownloadItemUi
import com.example.ui.model.DownloadManagerUiState
import com.example.ui.model.DownloadStatus
import com.example.ui.model.LayoutMode
import com.example.ui.model.RibbonState
import com.example.ui.model.SortOption
import com.example.ui.model.StatusFilter
import com.example.ui.model.sortOptionLabel
import com.example.ui.model.statusFilterLabel
import com.example.ui.theme.MiesDimens
import com.example.ui.theme.MiesTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DownloadWorkspace(
  state: DownloadManagerUiState,
  visibleItems: List<DownloadItemUi>,
  safePadding: MiesDisplaySafePadding,
  showMenuButton: Boolean,
  onOpenMenu: () -> Unit,
  onWorkspaceInteraction: () -> Unit,
  onUpdateSearch: (String) -> Unit,
  onCloseSearch: () -> Unit,
  onSelectStatusFilter: (StatusFilter) -> Unit,
  onClickItem: (String) -> Unit,
  onLongPressItem: (String) -> Unit,
  onToggleSelect: (String) -> Unit,
  onSelectAllVisible: (List<String>) -> Unit,
  onClearSelection: () -> Unit,
  onToggleItemStatus: (String) -> Unit,
  onPauseItem: (String) -> Unit,
  onStopItem: (String) -> Unit,
  onForceStartItem: (String) -> Unit,
  onChangeLocationItem: (String) -> Unit,
  onRedownloadItem: (String) -> Unit,
  onForceRecheckItem: (String) -> Unit,
  onEditTrackersItem: (String) -> Unit,
  onMoveToTop: (String) -> Unit,
  onMoveToBottom: (String) -> Unit,
  onRemoveItem: (String) -> Unit,
  onDeleteWithFilesItem: (String) -> Unit,
  onReorderByIds: (String, String) -> Unit,
  onOpenAddDialog: () -> Unit,
  onResetFilters: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val panelShape = RoundedCornerShape(MiesDimens.radiusPanel)
  val topPad =
    if (state.showRibbon) MiesDimens.space2 else MiesDimens.space2 + safePadding.topInset
  val bottomPad =
    if (state.showStatusBar) MiesDimens.space2 else MiesDimens.space2 + safePadding.bottomInset

  val lazyListState = rememberLazyListState()
  var draggedItemId by remember { mutableStateOf<String?>(null) }
  var draggedOffsetY by remember { mutableFloatStateOf(0f) }

  val currentVisibleItems by rememberUpdatedState(visibleItems)
  val currentAutoHide by rememberUpdatedState(state.autoHideRibbon)
  val currentRibbonState by rememberUpdatedState(state.ribbonState)
  val currentOnWorkspaceInteraction by rememberUpdatedState(onWorkspaceInteraction)

  // Auto-scroll LazyColumn smoothly when dragging an item near top or bottom viewport edge
  LaunchedEffect(draggedItemId) {
    while (draggedItemId != null) {
      val id = draggedItemId ?: break
      val info = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }
      if (info != null) {
        val visualTop = info.offset + draggedOffsetY
        val visualBottom = visualTop + info.size
        val viewportEnd = lazyListState.layoutInfo.viewportEndOffset
        val scrollDelta =
          when {
            visualTop < 60f -> -14f
            visualBottom > viewportEnd - 60f -> 14f
            else -> 0f
          }
        if (scrollDelta != 0f) {
          val consumed = lazyListState.scrollBy(scrollDelta)
          if (consumed != 0f) {
            draggedOffsetY += consumed
          }
        }
      }
      delay(16L)
    }
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(colors.background)
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent(PointerEventPass.Initial)
              if (
                event.type == PointerEventType.Press &&
                  currentAutoHide &&
                  currentRibbonState == RibbonState.EXPANDED
              ) {
                currentOnWorkspaceInteraction()
              }
            }
          }
        }
        .padding(
          start = maxOf(MiesDimens.space2, safePadding.cutoutStart),
          end = maxOf(MiesDimens.space2, safePadding.cutoutEnd),
          top = topPad,
          bottom = bottomPad,
        ),
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .clip(panelShape)
          .background(colors.surfaceElevated)
          .border(MiesDimens.borderWidth, colors.border, panelShape),
    ) {
      AnimatedVisibility(
        visible = state.searchActive,
        enter = expandVertically(tween(140)),
        exit = shrinkVertically(tween(120)),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          MiesTextField(
            value = state.searchQuery,
            onValueChange = onUpdateSearch,
            placeholder = strings.searchPlaceholder,
            leadingIcon = MiesIcons.Search,
            trailingContent = {
              MiesIconButton(
                icon = MiesIcons.Close,
                contentDescription = strings.clearSearchDesc,
                onClick = onCloseSearch,
                iconSize = 16.dp,
                touchSize = 36.dp,
                testTag = "workspace_search_close",
              )
            },
            modifier = Modifier.fillMaxWidth().padding(MiesDimens.space3),
            testTag = "workspace_search_input",
          )
          HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
        }
      }

      // Fixed-height Workspace Header + Full-Width 5 Status Filter Chips
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 48.dp)
              .padding(horizontal = MiesDimens.space3, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (!state.showRibbon && showMenuButton) {
            MiesIconButton(
              icon = MiesIcons.Menu,
              contentDescription = strings.openMenuDesc,
              onClick = onOpenMenu,
              iconSize = 18.dp,
              touchSize = 36.dp,
              testTag = "workspace_menu_fallback_button",
            )
            Spacer(Modifier.width(MiesDimens.space1))
          }

          if (state.selectedIds.isNotEmpty()) {
            MiesIconButton(
              icon = MiesIcons.Close,
              contentDescription = strings.exitSelectionDesc,
              tint = colors.accent,
              onClick = onClearSelection,
              iconSize = 16.dp,
              touchSize = 32.dp,
              testTag = "workspace_exit_selection_button",
            )
            Spacer(Modifier.width(MiesDimens.space1))
          }

          Text(
            text =
              if (state.selectedIds.isNotEmpty()) {
                "${state.selectedIds.size} ${strings.selectedCountSuffix}"
              } else {
                strings.downloadsTitle
              },
            style = MiesTheme.typography.sectionTitle,
            color = if (state.selectedIds.isNotEmpty()) colors.accent else colors.textPrimary,
          )
          Spacer(Modifier.width(MiesDimens.space2))
          Text(
            text = "${visibleItems.size} ${strings.itemsLabel} · ${strings.sortOptionLabel(state.sortOption)}",
            style = MiesTheme.typography.secondary,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )

          if (visibleItems.isNotEmpty()) {
            val allSelected =
              visibleItems.isNotEmpty() && visibleItems.all { it.id in state.selectedIds }
            MiesTextButton(
              text = if (allSelected) strings.clear else strings.selectAll,
              onClick = {
                if (allSelected) onClearSelection()
                else onSelectAllVisible(visibleItems.map { it.id })
              },
              testTag = "workspace_select_all_button",
            )
          }
        }

        // 5 equal-width filter boxes matching workspace width edge-to-edge
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(
                start = MiesDimens.space3,
                end = MiesDimens.space3,
                bottom = MiesDimens.space2,
              ),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StatusFilter.entries.forEach { filter ->
            val selected = state.statusFilter == filter
            val chipShape = RoundedCornerShape(MiesDimens.radiusButton)
            Box(
              modifier =
                Modifier.weight(1f)
                  .testTag("workspace_filter_${filter.name.lowercase()}")
                  .heightIn(min = 34.dp)
                  .clip(chipShape)
                  .background(if (selected) colors.accentContainer else colors.surface)
                  .border(
                    MiesDimens.borderWidth,
                    if (selected) colors.accent else colors.border,
                    chipShape,
                  )
                  .clickable(
                    role = Role.RadioButton,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = colors.accent),
                    onClick = { onSelectStatusFilter(filter) },
                  )
                  .padding(horizontal = 4.dp, vertical = 6.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = strings.statusFilterLabel(filter),
                style =
                  MiesTheme.typography.caption.copy(
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                  ),
                color = if (selected) colors.textPrimary else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
      }

      // Consistent weight(1f) container guarantees identical height across empty and non-empty filters
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (visibleItems.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxSize().padding(MiesDimens.space6),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = MiesIcons.Download,
                contentDescription = null,
                tint = colors.iconSecondary,
                modifier = Modifier.size(32.dp),
              )
              Spacer(Modifier.height(MiesDimens.space3))
              Text(
                text = strings.noMatchingDownloads,
                style = MiesTheme.typography.sectionTitle,
                color = colors.textPrimary,
              )
              Spacer(Modifier.height(MiesDimens.space1))
              Text(
                text = strings.emptySubtitle,
                style = MiesTheme.typography.secondary,
                color = colors.textSecondary,
              )
              Spacer(Modifier.height(MiesDimens.space4))
              MiesSecondaryButton(
                text = strings.showAllDownloads,
                onClick = onResetFilters,
                testTag = "empty_reset_filter_button",
              )
            }
          }
        } else if (state.layoutMode == LayoutMode.LIST) {
          LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize().testTag("downloads_lazy_column"),
            contentPadding = PaddingValues(bottom = 84.dp),
          ) {
            itemsIndexed(
              items = visibleItems,
              key = { _, item -> item.id },
              contentType = { _, _ -> "download_row" },
            ) { index, item ->
              val isRowDragging = draggedItemId == item.id
              DownloadListRow(
                item = item,
                selected = item.id in state.selectedIds,
                selectionMode = state.selectedIds.isNotEmpty(),
                isDragging = isRowDragging,
                dragTranslationY = if (isRowDragging) draggedOffsetY else 0f,
                onDragStart = {
                  draggedItemId = item.id
                  draggedOffsetY = 0f
                },
                onDragRootDelta = { deltaY ->
                  draggedOffsetY += deltaY
                  val listSnapshot = currentVisibleItems
                  var curIdx = listSnapshot.indexOfFirst { it.id == item.id }
                  val visibleInfo = lazyListState.layoutInfo.visibleItemsInfo
                  val currentInfo = visibleInfo.firstOrNull { it.key == item.id }
                  val defaultH = currentInfo?.size ?: 160

                  // Swap upward continuously across as many rows as the finger crosses
                  while (curIdx > 0) {
                    val prevId = listSnapshot[curIdx - 1].id
                    val prevH = visibleInfo.firstOrNull { it.key == prevId }?.size ?: defaultH
                    if (draggedOffsetY <= -prevH * 0.55f) {
                      onReorderByIds(item.id, prevId)
                      draggedOffsetY += prevH
                      curIdx--
                    } else {
                      break
                    }
                  }

                  // Swap downward continuously across as many rows as the finger crosses
                  while (curIdx >= 0 && curIdx < listSnapshot.lastIndex) {
                    val nextId = listSnapshot[curIdx + 1].id
                    val nextH = visibleInfo.firstOrNull { it.key == nextId }?.size ?: defaultH
                    if (draggedOffsetY >= nextH * 0.55f) {
                      onReorderByIds(item.id, nextId)
                      draggedOffsetY -= nextH
                      curIdx++
                    } else {
                      break
                    }
                  }
                },
                onDragEnd = {
                  draggedItemId = null
                  draggedOffsetY = 0f
                },
                onClickRow = { onClickItem(item.id) },
                onLongPressRow = { onLongPressItem(item.id) },
                onToggleSelect = { onToggleSelect(item.id) },
                onToggleStatus = { onToggleItemStatus(item.id) },
                onPauseItem = { onPauseItem(item.id) },
                onStopItem = { onStopItem(item.id) },
                onForceStart = { onForceStartItem(item.id) },
                onChangeLocation = { onChangeLocationItem(item.id) },
                onRedownload = { onRedownloadItem(item.id) },
                onForceRecheck = { onForceRecheckItem(item.id) },
                onEditTrackers = { onEditTrackersItem(item.id) },
                onMoveToTop = { onMoveToTop(item.id) },
                onMoveToBottom = { onMoveToBottom(item.id) },
                onRemove = { onRemoveItem(item.id) },
                onDeleteWithFiles = { onDeleteWithFilesItem(item.id) },
                modifier = if (isRowDragging) Modifier else Modifier.animateItem(),
              )
              if (index < visibleItems.lastIndex) {
                HorizontalDivider(
                  thickness = MiesDimens.borderWidth,
                  color = colors.border,
                  modifier = Modifier.padding(horizontal = MiesDimens.space3),
                )
              }
            }
          }
        } else {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 250.dp),
            modifier = Modifier.fillMaxSize().testTag("downloads_lazy_grid"),
            contentPadding =
              PaddingValues(
                start = MiesDimens.space3,
                end = MiesDimens.space3,
                top = MiesDimens.space3,
                bottom = 88.dp,
              ),
            verticalArrangement = Arrangement.spacedBy(MiesDimens.space3),
            horizontalArrangement = Arrangement.spacedBy(MiesDimens.space3),
          ) {
            items(
              items = visibleItems,
              key = { it.id },
              contentType = { "download_grid_card" },
            ) { item ->
              DownloadGridCard(
                item = item,
                selected = item.id in state.selectedIds,
                selectionMode = state.selectedIds.isNotEmpty(),
                onClickCard = { onClickItem(item.id) },
                onLongPressCard = { onLongPressItem(item.id) },
                onToggleSelect = { onToggleSelect(item.id) },
                onToggleStatus = { onToggleItemStatus(item.id) },
                onPauseItem = { onPauseItem(item.id) },
                onStopItem = { onStopItem(item.id) },
                onForceStart = { onForceStartItem(item.id) },
                onChangeLocation = { onChangeLocationItem(item.id) },
                onRedownload = { onRedownloadItem(item.id) },
                onForceRecheck = { onForceRecheckItem(item.id) },
                onEditTrackers = { onEditTrackersItem(item.id) },
                onMoveToTop = { onMoveToTop(item.id) },
                onMoveToBottom = { onMoveToBottom(item.id) },
                onRemove = { onRemoveItem(item.id) },
                onDeleteWithFiles = { onDeleteWithFilesItem(item.id) },
              )
            }
          }
        }
      }
    }

    MiesFab(
      onClick = onOpenAddDialog,
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .padding(end = MiesDimens.space4, bottom = MiesDimens.space4),
    )
  }
}

@Composable
private fun MiesFab(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MiesTheme.colors
  val addDownloadDesc = MiesTheme.strings.addDownloadDesc
  Box(
    modifier =
      modifier
        .testTag("workspace_add_fab")
        .size(52.dp)
        .clip(CircleShape)
        .background(colors.accent)
        .border(MiesDimens.borderWidth, colors.border.copy(alpha = 0.25f), CircleShape)
        .clickable(
          role = Role.Button,
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true, color = colors.onAccent),
          onClick = onClick,
        )
        .semantics { contentDescription = addDownloadDesc },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = MiesIcons.Plus,
      contentDescription = null,
      tint = colors.onAccent,
      modifier = Modifier.size(22.dp),
    )
  }
}

fun filterAndSortDownloads(state: DownloadManagerUiState): List<DownloadItemUi> {
  val query = state.searchQuery.trim().lowercase()
  val filtered =
    state.items.filter { item ->
      val statusMatch =
        when (state.statusFilter) {
          StatusFilter.ALL -> true
          StatusFilter.ACTIVE -> item.status == DownloadStatus.DOWNLOADING || item.isSeeding
          StatusFilter.PAUSED ->
            item.status == DownloadStatus.PAUSED ||
              item.status == DownloadStatus.STOPPED ||
              item.status == DownloadStatus.QUEUED
          StatusFilter.COMPLETED -> item.status == DownloadStatus.COMPLETED
          StatusFilter.FAILED -> item.status == DownloadStatus.FAILED
        }
      val searchMatch =
        query.isEmpty() ||
          item.fileName.lowercase().contains(query) ||
          item.sourceHost.lowercase().contains(query) ||
          item.sourceType.label.lowercase().contains(query)

      statusMatch && searchMatch
    }

  return when (state.sortOption) {
    SortOption.DATE_ADDED -> filtered
    SortOption.NAME -> filtered.sortedBy { it.fileName.lowercase() }
    SortOption.SIZE -> filtered.sortedByDescending { it.totalBytesApprox }
    SortOption.TYPE ->
      filtered.sortedWith(
        compareBy<DownloadItemUi> { it.sourceType.name }.thenBy { it.fileName.lowercase() }
      )
    SortOption.PROGRESS -> filtered.sortedByDescending { it.progress }
  }
}
