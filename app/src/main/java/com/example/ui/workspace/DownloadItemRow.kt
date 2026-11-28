package com.example.ui.workspace

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.components.MiesCard
import com.example.ui.components.MiesCheckbox
import com.example.ui.components.MiesIconButton
import com.example.ui.components.MiesIcons
import com.example.ui.components.MiesLinearProgressBar
import com.example.ui.model.DownloadItemUi
import com.example.ui.model.DownloadSourceType
import com.example.ui.model.DownloadStatus
import com.example.ui.model.downloadStatusLabel
import com.example.ui.model.localizeStatusNote
import com.example.ui.theme.MiesDimens
import com.example.ui.theme.MiesTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DownloadListRow(
  item: DownloadItemUi,
  selected: Boolean,
  selectionMode: Boolean,
  isDragging: Boolean,
  dragTranslationY: Float,
  onDragStart: () -> Unit,
  onDragRootDelta: (Float) -> Unit,
  onDragEnd: () -> Unit,
  onClickRow: () -> Unit,
  onLongPressRow: () -> Unit,
  onToggleSelect: () -> Unit,
  onToggleStatus: () -> Unit,
  onPauseItem: () -> Unit,
  onStopItem: () -> Unit,
  onForceStart: () -> Unit,
  onChangeLocation: () -> Unit,
  onRedownload: () -> Unit,
  onForceRecheck: () -> Unit,
  onEditTrackers: () -> Unit,
  onMoveToTop: () -> Unit,
  onMoveToBottom: () -> Unit,
  onRemove: () -> Unit,
  onDeleteWithFiles: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val haptics = LocalHapticFeedback.current
  var rowMenuExpanded by remember { mutableStateOf(false) }
  var gripCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
  var lastRootY by remember { mutableFloatStateOf(0f) }

  val currentOnDragStart by rememberUpdatedState(onDragStart)
  val currentOnDragRootDelta by rememberUpdatedState(onDragRootDelta)
  val currentOnDragEnd by rememberUpdatedState(onDragEnd)

  val statusColor = statusColorFor(item)
  val progressColor = progressColorFor(item)
  val percent = (item.progress * 100f).roundToInt()

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .zIndex(if (isDragging) 3f else 0f)
        .graphicsLayer {
          translationY = if (isDragging) dragTranslationY else 0f
          alpha = if (isDragging) 0.94f else 1f
        }
        .testTag("download_row_${item.id}")
        .background(
          when {
            isDragging -> colors.surface
            selected -> colors.selectedSurface
            else -> Color.Transparent
          }
        )
        .padding(start = MiesDimens.space1, end = MiesDimens.space1),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Isolated Left Drag Grip Handle (tracks root window Y so LazyColumn swaps never jump)
    Box(
      modifier =
        Modifier.testTag("drag_grip_${item.id}")
          .size(width = 34.dp, height = 56.dp)
          .onGloballyPositioned { gripCoords = it }
          .pointerInput(item.id) {
            detectDragGesturesAfterLongPress(
              onDragStart = { startOffset ->
                lastRootY = gripCoords?.localToRoot(startOffset)?.y ?: 0f
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnDragStart()
              },
              onDragEnd = { currentOnDragEnd() },
              onDragCancel = { currentOnDragEnd() },
              onDrag = { change, _ ->
                change.consume()
                val rootY = gripCoords?.localToRoot(change.position)?.y
                if (rootY != null) {
                  val dy = rootY - lastRootY
                  lastRootY = rootY
                  if (dy != 0f) {
                    currentOnDragRootDelta(dy)
                  }
                }
              },
            )
          }
          .semantics { contentDescription = "${strings.order} ${item.fileName}" },
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = MiesIcons.GripVertical,
        contentDescription = null,
        tint = if (isDragging) colors.accent else colors.iconSecondary,
        modifier = Modifier.size(18.dp),
      )
    }

    // Main tappable / long-pressable row body (isolated from left drag grip)
    Row(
      modifier =
        Modifier.weight(1f)
          .clip(RoundedCornerShape(MiesDimens.radiusButton))
          .combinedClickable(
            role = Role.Button,
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = colors.accent),
            onClick = {
              if (selectionMode) onToggleSelect() else onClickRow()
            },
            onLongClick = {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onLongPressRow()
            },
          )
          .padding(
            start = MiesDimens.space1,
            end = MiesDimens.space1,
            top = MiesDimens.space3,
            bottom = MiesDimens.space3,
          ),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (selectionMode || selected) {
        Box(
          modifier =
            Modifier.size(38.dp)
              .clickable(
                role = Role.Checkbox,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleSelect,
              ),
          contentAlignment = Alignment.Center,
        ) {
          MiesCheckbox(
            checked = selected,
            onCheckedChange = { onToggleSelect() },
            contentDescription = "${strings.select} ${item.fileName}",
            testTag = "checkbox_${item.id}",
          )
        }
      } else {
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(RoundedCornerShape(MiesDimens.radiusButton))
              .background(colors.surface)
              .border(
                MiesDimens.borderWidth,
                colors.border,
                RoundedCornerShape(MiesDimens.radiusButton),
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = itemIconFor(item),
            contentDescription = null,
            tint = colors.iconPrimary,
            modifier = Modifier.size(17.dp),
          )
        }
      }

      Spacer(Modifier.width(MiesDimens.space3))

      // Core Transfer Info & Progress
      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = item.fileName,
            style = MiesTheme.typography.body.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(Modifier.width(MiesDimens.space2))
          StatusBadge(status = item.status, statusColor = statusColor)
        }

        Spacer(Modifier.height(6.dp))

        MiesLinearProgressBar(
          progress = item.progress,
          color = progressColor,
          height = 4.dp,
        )

        Spacer(Modifier.height(6.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val localizedNote = strings.localizeStatusNote(item.statusNote)
          val transferText =
            when {
              localizedNote != null && item.status == DownloadStatus.FAILED -> localizedNote
              item.status == DownloadStatus.DOWNLOADING && item.forceStarted ->
                "${item.downloadedLabel} / ${item.totalLabel} · ${item.speedLabel} · ${strings.forceTag}"
              item.status == DownloadStatus.DOWNLOADING ->
                "${item.downloadedLabel} / ${item.totalLabel} · ${item.speedLabel} · ${item.etaLabel}"
              item.status == DownloadStatus.PAUSED ->
                "${item.downloadedLabel} / ${item.totalLabel} · ${item.speedLabel} · ${strings.statusPaused}"
              item.status == DownloadStatus.STOPPED ->
                "${item.downloadedLabel} / ${item.totalLabel} · ${strings.stoppedTag}"
              item.status == DownloadStatus.QUEUED ->
                if (!localizedNote.isNullOrBlank()) {
                  "${item.totalLabel} · $localizedNote"
                } else {
                  "${item.totalLabel} · ${item.sourceType.label} · ${strings.statusQueued}"
                }
              item.status == DownloadStatus.COMPLETED && item.isSeeding ->
                "${item.totalLabel} · ${item.speedLabel} · ${strings.seeding}"
              item.status == DownloadStatus.COMPLETED ->
                localizedNote ?: "${item.totalLabel} · ${item.sourceType.label}"
              else -> "${item.downloadedLabel} / ${item.totalLabel} · ${strings.statusFailed}"
            }

          Text(
            text = transferText,
            style = MiesTheme.typography.secondary,
            color =
              when {
                item.status == DownloadStatus.COMPLETED && item.isSeeding -> colors.accent
                item.status == DownloadStatus.FAILED -> colors.textPrimary
                else -> colors.textSecondary
              },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(Modifier.width(MiesDimens.space2))
          Text(
            text = "$percent%",
            style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
            color = colors.textSecondary,
          )
        }
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      val isTorrentOrMagnet =
        item.sourceType == DownloadSourceType.TORRENT ||
          item.sourceType == DownloadSourceType.MAGNET
      if (item.status != DownloadStatus.COMPLETED || isTorrentOrMagnet) {
        MiesIconButton(
          icon =
            when {
              item.status == DownloadStatus.COMPLETED && item.isSeeding -> MiesIcons.Stop
              item.status == DownloadStatus.COMPLETED -> MiesIcons.Play
              item.status == DownloadStatus.DOWNLOADING -> MiesIcons.Pause
              item.status == DownloadStatus.FAILED -> MiesIcons.Refresh
              else -> MiesIcons.Play
            },
          contentDescription =
            when {
              item.status == DownloadStatus.COMPLETED && item.isSeeding ->
                "${strings.stopSeeding} ${item.fileName}"
              item.status == DownloadStatus.COMPLETED -> "${strings.startSeeding} ${item.fileName}"
              item.status == DownloadStatus.DOWNLOADING -> "${strings.pause} ${item.fileName}"
              item.status == DownloadStatus.FAILED -> "${strings.retry} ${item.fileName}"
              else -> "${strings.start} ${item.fileName}"
            },
          tint =
            if (item.status == DownloadStatus.DOWNLOADING || item.isSeeding) {
              colors.accent
            } else {
              colors.iconPrimary
            },
          onClick = {
            when {
              item.status == DownloadStatus.COMPLETED && item.isSeeding -> onStopItem()
              item.status == DownloadStatus.DOWNLOADING -> onPauseItem()
              else -> onToggleStatus()
            }
          },
          iconSize = 17.dp,
          touchSize = 38.dp,
          testTag = "row_action_${item.id}",
        )
      }

      Box {
        MiesIconButton(
          icon = MiesIcons.MoreVertical,
          contentDescription = "${strings.details} ${item.fileName}",
          onClick = { rowMenuExpanded = true },
          iconSize = 18.dp,
          touchSize = 38.dp,
          testTag = "row_menu_${item.id}",
        )
        DownloadRowMenu(
          expanded = rowMenuExpanded,
          selected = selected,
          item = item,
          onDismiss = { rowMenuExpanded = false },
          onInspect = onClickRow,
          onToggleSelect = onToggleSelect,
          onToggleStatus = onToggleStatus,
          onPauseItem = onPauseItem,
          onStopItem = onStopItem,
          onForceStart = onForceStart,
          onChangeLocation = onChangeLocation,
          onRedownload = onRedownload,
          onForceRecheck = onForceRecheck,
          onEditTrackers = onEditTrackers,
          onMoveToTop = onMoveToTop,
          onMoveToBottom = onMoveToBottom,
          onRemove = onRemove,
          onDeleteWithFiles = onDeleteWithFiles,
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DownloadGridCard(
  item: DownloadItemUi,
  selected: Boolean,
  selectionMode: Boolean,
  onClickCard: () -> Unit,
  onLongPressCard: () -> Unit,
  onToggleSelect: () -> Unit,
  onToggleStatus: () -> Unit,
  onPauseItem: () -> Unit,
  onStopItem: () -> Unit,
  onForceStart: () -> Unit,
  onChangeLocation: () -> Unit,
  onRedownload: () -> Unit,
  onForceRecheck: () -> Unit,
  onEditTrackers: () -> Unit,
  onMoveToTop: () -> Unit,
  onMoveToBottom: () -> Unit,
  onRemove: () -> Unit,
  onDeleteWithFiles: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val haptics = LocalHapticFeedback.current
  val statusColor = statusColorFor(item)
  val progressColor = progressColorFor(item)
  val percent = (item.progress * 100f).roundToInt()
  var menuExpanded by remember { mutableStateOf(false) }

  MiesCard(
    modifier =
      modifier
        .testTag("download_grid_${item.id}")
        .combinedClickable(
          role = Role.Button,
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(color = colors.accent),
          onClick = { if (selectionMode) onToggleSelect() else onClickCard() },
          onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongPressCard()
          },
        ),
    backgroundColor = if (selected) colors.selectedSurface else colors.surface,
    borderColor = if (selected) colors.accent else colors.border,
    padding = PaddingValues(MiesDimens.space3),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = itemIconFor(item),
        contentDescription = null,
        tint = colors.iconPrimary,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(MiesDimens.space2))
      StatusBadge(status = item.status, statusColor = statusColor)
      Spacer(Modifier.weight(1f))
      if (selectionMode || selected) {
        MiesCheckbox(
          checked = selected,
          onCheckedChange = { onToggleSelect() },
          contentDescription = "${strings.select} ${item.fileName}",
        )
      }
    }

    Spacer(Modifier.height(MiesDimens.space3))

    Text(
      text = item.fileName,
      style = MiesTheme.typography.body.copy(fontWeight = FontWeight.Medium),
      color = colors.textPrimary,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.height(40.dp),
    )

    Spacer(Modifier.height(MiesDimens.space2))

    MiesLinearProgressBar(
      progress = item.progress,
      color = progressColor,
      height = 4.dp,
    )

    Spacer(Modifier.height(MiesDimens.space2))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "${item.downloadedLabel} / ${item.totalLabel}",
        style = MiesTheme.typography.caption,
        color = colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = "$percent%",
        style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
        color = colors.textPrimary,
      )
    }

    Spacer(Modifier.height(MiesDimens.space2))
    HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
    Spacer(Modifier.height(MiesDimens.space1))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val gridNote = strings.localizeStatusNote(item.statusNote)
      Text(
        text =
          when {
            item.status == DownloadStatus.DOWNLOADING || item.isSeeding -> item.speedLabel
            item.status == DownloadStatus.QUEUED && !gridNote.isNullOrBlank() -> gridNote
            else -> strings.downloadStatusLabel(item.status)
          },
        style = MiesTheme.typography.caption,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color =
          when {
            item.isSeeding -> colors.accent
            item.status == DownloadStatus.FAILED -> colors.textPrimary
            else -> colors.textTertiary
          },
        modifier = Modifier.weight(1f),
      )

      val isTorrentOrMagnet =
        item.sourceType == DownloadSourceType.TORRENT ||
          item.sourceType == DownloadSourceType.MAGNET
      if (item.status != DownloadStatus.COMPLETED || isTorrentOrMagnet) {
        MiesIconButton(
          icon =
            when {
              item.status == DownloadStatus.COMPLETED && item.isSeeding -> MiesIcons.Stop
              item.status == DownloadStatus.COMPLETED -> MiesIcons.Play
              item.status == DownloadStatus.DOWNLOADING -> MiesIcons.Pause
              item.status == DownloadStatus.FAILED -> MiesIcons.Refresh
              else -> MiesIcons.Play
            },
          contentDescription =
            when {
              item.status == DownloadStatus.COMPLETED && item.isSeeding -> strings.stopSeeding
              item.status == DownloadStatus.COMPLETED -> strings.startSeeding
              item.status == DownloadStatus.DOWNLOADING -> strings.pause
              else -> strings.start
            },
          onClick = {
            when {
              item.status == DownloadStatus.COMPLETED && item.isSeeding -> onStopItem()
              item.status == DownloadStatus.DOWNLOADING -> onPauseItem()
              else -> onToggleStatus()
            }
          },
          iconSize = 16.dp,
          touchSize = 36.dp,
        )
      }

      Box {
        MiesIconButton(
          icon = MiesIcons.MoreVertical,
          contentDescription = strings.details,
          onClick = { menuExpanded = true },
          iconSize = 18.dp,
          touchSize = 36.dp,
        )
        DownloadRowMenu(
          expanded = menuExpanded,
          selected = selected,
          item = item,
          onDismiss = { menuExpanded = false },
          onInspect = onClickCard,
          onToggleSelect = onToggleSelect,
          onToggleStatus = onToggleStatus,
          onPauseItem = onPauseItem,
          onStopItem = onStopItem,
          onForceStart = onForceStart,
          onChangeLocation = onChangeLocation,
          onRedownload = onRedownload,
          onForceRecheck = onForceRecheck,
          onEditTrackers = onEditTrackers,
          onMoveToTop = onMoveToTop,
          onMoveToBottom = onMoveToBottom,
          onRemove = onRemove,
          onDeleteWithFiles = onDeleteWithFiles,
        )
      }
    }
  }
}

@Composable
private fun DownloadRowMenu(
  expanded: Boolean,
  selected: Boolean,
  item: DownloadItemUi,
  onDismiss: () -> Unit,
  onInspect: () -> Unit,
  onToggleSelect: () -> Unit,
  onToggleStatus: () -> Unit,
  onPauseItem: () -> Unit,
  onStopItem: () -> Unit,
  onForceStart: () -> Unit,
  onChangeLocation: () -> Unit,
  onRedownload: () -> Unit,
  onForceRecheck: () -> Unit,
  onEditTrackers: () -> Unit,
  onMoveToTop: () -> Unit,
  onMoveToBottom: () -> Unit,
  onRemove: () -> Unit,
  onDeleteWithFiles: () -> Unit,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val isTorrentOrMagnet =
    item.sourceType == DownloadSourceType.TORRENT || item.sourceType == DownloadSourceType.MAGNET

  DropdownMenu(
    expanded = expanded,
    onDismissRequest = onDismiss,
    modifier =
      Modifier.background(colors.surfaceElevated)
        .border(MiesDimens.borderWidth, colors.border, RoundedCornerShape(MiesDimens.radiusButton)),
  ) {
    RowMenuEntry(label = strings.details, icon = MiesIcons.Info) {
      onDismiss()
      onInspect()
    }
    if (item.status != DownloadStatus.COMPLETED || isTorrentOrMagnet) {
      if (item.status == DownloadStatus.COMPLETED && isTorrentOrMagnet) {
        if (item.isSeeding) {
          RowMenuEntry(label = strings.stopSeeding, icon = MiesIcons.Stop) {
            onDismiss()
            onStopItem()
          }
        } else {
          RowMenuEntry(label = strings.startSeeding, icon = MiesIcons.Play) {
            onDismiss()
            onToggleStatus()
          }
        }
      } else if (item.status == DownloadStatus.DOWNLOADING) {
        RowMenuEntry(label = strings.pause, icon = MiesIcons.Pause) {
          onDismiss()
          onPauseItem()
        }
        RowMenuEntry(label = strings.stop, icon = MiesIcons.Stop) {
          onDismiss()
          onStopItem()
        }
      } else {
        RowMenuEntry(
          label = if (item.status == DownloadStatus.FAILED) strings.retry else strings.start,
          icon = if (item.status == DownloadStatus.FAILED) MiesIcons.Refresh else MiesIcons.Play,
        ) {
          onDismiss()
          onToggleStatus()
        }
        if (item.status == DownloadStatus.PAUSED) {
          RowMenuEntry(label = strings.stop, icon = MiesIcons.Stop) {
            onDismiss()
            onStopItem()
          }
        }
      }
      RowMenuEntry(label = strings.forceStart, icon = MiesIcons.Zap) {
        onDismiss()
        onForceStart()
      }
    }
    RowMenuEntry(label = strings.setLocation, icon = MiesIcons.Folder) {
      onDismiss()
      onChangeLocation()
    }
    RowMenuEntry(label = strings.redownload, icon = MiesIcons.RotateCcw) {
      onDismiss()
      onRedownload()
    }
    if (isTorrentOrMagnet) {
      RowMenuEntry(label = strings.forceRecheck, icon = MiesIcons.ShieldCheck) {
        onDismiss()
        onForceRecheck()
      }
      RowMenuEntry(label = strings.editTrackers, icon = MiesIcons.EditTrackers) {
        onDismiss()
        onEditTrackers()
      }
    }
    HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
    RowMenuEntry(label = strings.moveToTop, icon = MiesIcons.MoveToTop) {
      onDismiss()
      onMoveToTop()
    }
    RowMenuEntry(label = strings.moveToBottom, icon = MiesIcons.MoveToBottom) {
      onDismiss()
      onMoveToBottom()
    }
    RowMenuEntry(
      label = if (selected) strings.deselect else strings.select,
      icon = MiesIcons.Check,
    ) {
      onDismiss()
      onToggleSelect()
    }
    HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
    RowMenuEntry(label = strings.remove, icon = MiesIcons.Trash) {
      onDismiss()
      onRemove()
    }
    RowMenuEntry(
      label = strings.deleteFiles,
      icon = MiesIcons.TrashFiles,
    ) {
      onDismiss()
      onDeleteWithFiles()
    }
  }
}

@Composable
private fun RowMenuEntry(
  label: String,
  icon: ImageVector,
  tint: Color? = null,
  onClick: () -> Unit,
) {
  val colors = MiesTheme.colors
  val fg = tint ?: colors.textPrimary
  DropdownMenuItem(
    leadingIcon = {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint ?: colors.iconSecondary,
        modifier = Modifier.size(16.dp),
      )
    },
    text = {
      Text(
        text = label,
        style = MiesTheme.typography.body,
        color = fg,
      )
    },
    onClick = onClick,
  )
}

@Composable
private fun StatusBadge(status: DownloadStatus, statusColor: Color) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val shape = RoundedCornerShape(MiesDimens.radiusSmall)
  val icon =
    when (status) {
      DownloadStatus.DOWNLOADING -> MiesIcons.Download
      DownloadStatus.PAUSED -> MiesIcons.Pause
      DownloadStatus.STOPPED -> MiesIcons.Stop
      DownloadStatus.QUEUED -> MiesIcons.Clock
      DownloadStatus.COMPLETED -> MiesIcons.Check
      DownloadStatus.FAILED -> MiesIcons.AlertCircle
    }

  Row(
    modifier =
      Modifier.clip(shape)
        .background(colors.surface)
        .border(MiesDimens.borderWidth, colors.divider, shape)
        .padding(horizontal = 6.dp, vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = statusColor,
      modifier = Modifier.size(11.dp),
    )
    Spacer(Modifier.width(4.dp))
    Text(
      text = strings.downloadStatusLabel(status),
      style = MiesTheme.typography.caption,
      color = statusColor,
      maxLines = 1,
    )
  }
}

/**
 * Strict MIES v2.3 Section 3.2/3.3 color discipline:
 * Only ONE Accent (Downloading / Seeding) and restrained Error (Failed).
 * Paused, Stopped, Queued, and non-seeding Completed use Granite grayscale neutrals.
 */
@Composable
private fun statusColorFor(item: DownloadItemUi): Color {
  val colors = MiesTheme.colors
  return when {
    item.status == DownloadStatus.DOWNLOADING || item.isSeeding -> colors.accent
    item.status == DownloadStatus.FAILED -> colors.textPrimary
    else -> colors.textSecondary
  }
}

@Composable
private fun progressColorFor(item: DownloadItemUi): Color {
  val colors = MiesTheme.colors
  return when {
    item.status == DownloadStatus.DOWNLOADING || item.isSeeding -> colors.accent
    item.status == DownloadStatus.COMPLETED -> colors.textPrimary
    item.status == DownloadStatus.FAILED || item.status == DownloadStatus.PAUSED -> colors.textSecondary
    else -> colors.textTertiary
  }
}

private fun itemIconFor(item: DownloadItemUi): ImageVector {
  if (item.sourceType == DownloadSourceType.MAGNET) return MiesIcons.Magnet
  if (item.sourceType == DownloadSourceType.TORRENT) return MiesIcons.Layers
  val lower = item.fileName.lowercase()
  return when {
    lower.endsWith(".zip") || lower.endsWith(".tar.zst") || lower.endsWith(".tar.gz") || lower.endsWith(".7z") ->
      MiesIcons.FileArchive
    lower.endsWith(".mkv") || lower.endsWith(".mp4") || lower.endsWith(".flac") ->
      MiesIcons.FileVideo
    lower.endsWith(".pdf") || lower.endsWith(".md") || lower.endsWith(".txt") ->
      MiesIcons.FileText
    else -> MiesIcons.FilePackage
  }
}
