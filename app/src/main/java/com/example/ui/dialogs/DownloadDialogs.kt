package com.example.ui.dialogs

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.formatTransferBytes
import com.example.download.DownloadStorageHelper
import com.example.ui.DownloadManagerViewModel
import com.example.ui.components.MiesAdaptiveActionButton
import com.example.ui.components.MiesCheckbox
import com.example.ui.components.MiesDialog
import com.example.ui.components.MiesIconButton
import com.example.ui.components.MiesIcons
import com.example.ui.components.MiesLinearProgressBar
import com.example.ui.components.MiesNumericStepper
import com.example.ui.components.MiesPrimaryButton
import com.example.ui.components.MiesSecondaryButton
import com.example.ui.components.MiesTextButton
import com.example.ui.components.MiesTextField
import com.example.ui.model.ActiveDialog
import com.example.ui.model.DownloadItemUi
import com.example.ui.model.DownloadManagerUiState
import com.example.ui.model.DownloadSourceType
import com.example.ui.model.DownloadStatus
import com.example.ui.model.StagedTorrentPreviewUi
import com.example.ui.model.TorrentFileUi
import com.example.ui.model.downloadStatusLabel
import com.example.ui.model.localizeStatusNote
import com.example.ui.theme.MiesDimens
import com.example.ui.theme.MiesTheme
import kotlin.math.roundToInt

@Composable
fun DownloadDialogsHost(
  state: DownloadManagerUiState,
  onDismiss: () -> Unit,
  onUpdateAddLinksDraft: (String) -> Unit,
  onAppendLinkToDraft: (String) -> Unit,
  onPickTorrentUri: (Uri) -> Unit,
  onRemoveStagedTorrent: (String) -> Unit,
  onRetryStagedTorrent: (String) -> Unit,
  onToggleStagedTorrentFile: (String, String) -> Unit,
  onToggleStagedTorrentFolder: (String, String) -> Unit,
  onSelectAllStagedTorrentFiles: (String) -> Unit,
  onSelectNoStagedTorrentFiles: (String) -> Unit,
  onInvertStagedTorrentFiles: (String) -> Unit,
  onUpdateAddSegmentsDraft: (Int) -> Unit,
  onConfirmAddToQueue: () -> Unit,
  onConfirmAddAndStart: () -> Unit,
  onPrefetchDetailsMetadata: (String, Boolean) -> Unit,
  onToggleItemStatus: (String) -> Unit,
  onPauseItem: (String) -> Unit,
  onStopItem: (String) -> Unit,
  onForceStartItem: (String) -> Unit,
  onUpdateItemSegments: (String, Int) -> Unit,
  onOpenChangeLocation: (Set<String>) -> Unit,
  onUpdateChangeLocationDraft: (String, String?) -> Unit,
  onConfirmChangeLocation: () -> Unit,
  onRedownloadIds: (Set<String>) -> Unit,
  onForceRecheckIds: (Set<String>) -> Unit,
  onOpenEditTrackers: (String) -> Unit,
  onUpdateEditTrackersDraft: (String) -> Unit,
  onConfirmEditTrackers: () -> Unit,
  onRemoveIds: (Set<String>) -> Unit,
  onRequestDeleteWithFiles: (Set<String>) -> Unit,
  onConfirmDeleteWithFiles: () -> Unit,
  onToggleTorrentFile: (String, String) -> Unit,
  onToggleTorrentFolder: (String, String) -> Unit,
  onSelectAllTorrentFiles: (String) -> Unit,
  onSelectNoTorrentFiles: (String) -> Unit,
  onInvertTorrentFiles: (String) -> Unit,
) {
  val showLabels = state.showButtonLabels
  val showIcons = !state.showButtonLabels || state.showButtonIcons

  when (state.activeDialog) {
    ActiveDialog.NONE -> Unit
    ActiveDialog.ADD_DOWNLOAD ->
      AddDownloadDialog(
        state = state,
        showLabels = showLabels,
        showIcons = showIcons,
        onDismiss = onDismiss,
        onUpdateLinksDraft = onUpdateAddLinksDraft,
        onAppendLinkToDraft = onAppendLinkToDraft,
        onPickTorrentUri = onPickTorrentUri,
        onRemoveStagedTorrent = onRemoveStagedTorrent,
        onRetryStagedTorrent = onRetryStagedTorrent,
        onToggleStagedTorrentFile = onToggleStagedTorrentFile,
        onToggleStagedTorrentFolder = onToggleStagedTorrentFolder,
        onSelectAllStagedTorrentFiles = onSelectAllStagedTorrentFiles,
        onSelectNoStagedTorrentFiles = onSelectNoStagedTorrentFiles,
        onInvertStagedTorrentFiles = onInvertStagedTorrentFiles,
        onUpdateSegments = onUpdateAddSegmentsDraft,
        onAddToQueue = onConfirmAddToQueue,
        onStartNow = onConfirmAddAndStart,
      )
    ActiveDialog.ITEM_DETAILS -> {
      val item = state.items.firstOrNull { it.id == state.inspectedItemId }
      if (item != null) {
        ItemDetailsDialog(
          item = item,
          isFetchingMetadata = state.fetchingDetailsItemId == item.id,
          metadataError = state.detailsMetadataError,
          showLabels = showLabels,
          showIcons = showIcons,
          onDismiss = onDismiss,
          onPrefetchMetadata = { force -> onPrefetchDetailsMetadata(item.id, force) },
          onToggleStatus = { onToggleItemStatus(item.id) },
          onPauseItem = { onPauseItem(item.id) },
          onStopItem = { onStopItem(item.id) },
          onForceStart = { onForceStartItem(item.id) },
          onUpdateSegments = { segs -> onUpdateItemSegments(item.id, segs) },
          onChangeLocation = { onOpenChangeLocation(setOf(item.id)) },
          onRedownload = { onRedownloadIds(setOf(item.id)) },
          onForceRecheck = { onForceRecheckIds(setOf(item.id)) },
          onEditTrackers = { onOpenEditTrackers(item.id) },
          onRemove = { onRemoveIds(setOf(item.id)) },
          onDeleteWithFiles = { onRequestDeleteWithFiles(setOf(item.id)) },
          onToggleTorrentFile = { fileId -> onToggleTorrentFile(item.id, fileId) },
          onToggleTorrentFolder = { folderPath -> onToggleTorrentFolder(item.id, folderPath) },
          onSelectAllTorrentFiles = { onSelectAllTorrentFiles(item.id) },
          onSelectNoTorrentFiles = { onSelectNoTorrentFiles(item.id) },
          onInvertTorrentFiles = { onInvertTorrentFiles(item.id) },
        )
      }
    }
    ActiveDialog.CHANGE_LOCATION ->
      ChangeLocationDialog(
        targetCount = state.changeLocationTargetIds.size,
        pathDraft = state.changeLocationDraft,
        showIcons = showIcons,
        onUpdatePath = onUpdateChangeLocationDraft,
        onConfirm = onConfirmChangeLocation,
        onDismiss = onDismiss,
      )
    ActiveDialog.EDIT_TRACKERS ->
      EditTrackersDialog(
        trackersDraft = state.editTrackersDraft,
        onUpdateDraft = onUpdateEditTrackersDraft,
        onConfirm = onConfirmEditTrackers,
        onDismiss = onDismiss,
      )
    ActiveDialog.DELETE_WITH_FILES ->
      DeleteWithFilesDialog(
        count = state.deleteWithFilesTargetIds.size,
        showIcons = showIcons,
        onConfirm = onConfirmDeleteWithFiles,
        onDismiss = onDismiss,
      )
    ActiveDialog.EXPORT_LIST ->
      ExportListDialog(
        items = state.items,
        showIcons = showIcons,
        onDismiss = onDismiss,
      )
  }
}

@Composable
private fun AddDownloadDialog(
  state: DownloadManagerUiState,
  showLabels: Boolean,
  showIcons: Boolean,
  onDismiss: () -> Unit,
  onUpdateLinksDraft: (String) -> Unit,
  onAppendLinkToDraft: (String) -> Unit,
  onPickTorrentUri: (Uri) -> Unit,
  onRemoveStagedTorrent: (String) -> Unit,
  onRetryStagedTorrent: (String) -> Unit,
  onToggleStagedTorrentFile: (String, String) -> Unit,
  onToggleStagedTorrentFolder: (String, String) -> Unit,
  onSelectAllStagedTorrentFiles: (String) -> Unit,
  onSelectNoStagedTorrentFiles: (String) -> Unit,
  onInvertStagedTorrentFiles: (String) -> Unit,
  onUpdateSegments: (Int) -> Unit,
  onAddToQueue: () -> Unit,
  onStartNow: () -> Unit,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current

  val torrentPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      if (uri != null) {
        onPickTorrentUri(uri)
      }
    }

  val listImportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      if (uri != null) {
        val text =
          DownloadStorageHelper.readBytesFromUriOrFile(
            context = context,
            rawSource = uri.toString(),
            maxBytes = 2L * 1024L * 1024L,
          )?.decodeToString()
        if (!text.isNullOrBlank()) {
          onAppendLinkToDraft(text)
        }
      }
    }

  val parsedLinks = remember(state.addLinksDraft) {
    DownloadManagerViewModel.parseMixedLinks(state.addLinksDraft)
  }
  val counts = remember(parsedLinks, state.stagedTorrents) {
    val nonMagnetTypes =
      parsedLinks
        .map { DownloadManagerViewModel.detectSourceType(it) }
        .filter { it != DownloadSourceType.MAGNET }
    val httpCount = nonMagnetTypes.count { it == DownloadSourceType.HTTP }
    val magnetCount = state.stagedTorrents.count { it.isMagnet }
    val torrentCount =
      nonMagnetTypes.count { it == DownloadSourceType.TORRENT } +
        state.stagedTorrents.count { !it.isMagnet }
    Triple(httpCount, magnetCount, torrentCount)
  }
  val totalDetected = counts.first + counts.second + counts.third

  MiesDialog(
    title = strings.addDownloadsTitle,
    subtitle = strings.addDownloadsSubtitle,
    onDismiss = onDismiss,
    actions = {
      MiesSecondaryButton(
        text = strings.queueAction,
        icon = if (showIcons) MiesIcons.Plus else null,
        onClick = onAddToQueue,
        enabled = totalDetected > 0,
        testTag = "add_dialog_queue",
      )
      MiesPrimaryButton(
        text = strings.start,
        icon = if (showIcons) MiesIcons.Play else null,
        onClick = onStartNow,
        enabled = totalDetected > 0,
        testTag = "add_dialog_start",
      )
    },
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(MiesDimens.space3),
    ) {
      MiesTextField(
        value = state.addLinksDraft,
        onValueChange = onUpdateLinksDraft,
        label = strings.linksFieldLabel,
        placeholder =
          "https://example.org/archive.tar.zst\nmagnet:?xt=urn:btih:...\nhttps://mirror.org/distro.torrent",
        singleLine = false,
        minLines = 3,
        maxLines = 6,
        leadingIcon = MiesIcons.Link,
        testTag = "add_url_field",
      )

      // Single row honoring Show Button Labels & Show Button Icons
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(MiesDimens.space2),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        MiesAdaptiveActionButton(
          icon = MiesIcons.Clipboard,
          label = strings.paste,
          contentDescription = strings.paste,
          showLabel = showLabels,
          showIcon = showIcons,
          buttonSize = 38.dp,
          onClick = {
            val clipText = runCatching { clipboardManager.getText()?.text.orEmpty() }.getOrDefault("")
            if (clipText.isNotBlank()) {
              onAppendLinkToDraft(clipText)
            }
          },
          testTag = "add_dialog_paste_btn",
        )
        MiesAdaptiveActionButton(
          icon = MiesIcons.Layers,
          label = strings.torrent,
          contentDescription = strings.torrent,
          showLabel = true,
          showIcon = showIcons,
          buttonSize = 38.dp,
          onClick = {
            runCatching {
              torrentPickerLauncher.launch(arrayOf("application/x-bittorrent", "*/*"))
            }
          },
          testTag = "add_dialog_torrent_btn",
        )
        MiesAdaptiveActionButton(
          icon = MiesIcons.Import,
          label = strings.importFile,
          contentDescription = strings.importFile,
          showLabel = true,
          showIcon = showIcons,
          buttonSize = 38.dp,
          onClick = {
            runCatching {
              listImportLauncher.launch(arrayOf("text/plain", "application/json", "*/*"))
            }
          },
          testTag = "add_dialog_import_btn",
        )
      }

      if (state.addTorrentError != null) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(MiesDimens.radiusButton))
              .background(colors.accentContainer)
              .border(
                MiesDimens.borderWidth,
                colors.accent,
                RoundedCornerShape(MiesDimens.radiusButton),
              )
              .padding(horizontal = MiesDimens.space2, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = MiesIcons.AlertCircle,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = state.addTorrentError,
            style = MiesTheme.typography.caption,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
          )
        }
      }

      val summaryText =
        if (totalDetected == 0) {
          strings.linksSummaryEmpty
        } else {
          "$totalDetected ${strings.detectedSuffix} · ${counts.first} HTTP · ${counts.second} Magnet · ${counts.third} Torrent"
        }

      Text(
        text = summaryText,
        style = MiesTheme.typography.caption,
        color = if (totalDetected == 0) colors.textTertiary else colors.accent,
      )

      if (state.stagedTorrents.isNotEmpty()) {
        HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
        Text(
          text = strings.queuedTorrentsHeader,
          style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
          color = colors.textSecondary,
        )
        state.stagedTorrents.forEach { preview ->
          StagedTorrentPreviewCard(
            preview = preview,
            onRemove = { onRemoveStagedTorrent(preview.key) },
            onRetryFetch = { onRetryStagedTorrent(preview.key) },
            onToggleFile = { fid -> onToggleStagedTorrentFile(preview.key, fid) },
            onToggleFolder = { folderPath -> onToggleStagedTorrentFolder(preview.key, folderPath) },
            onSelectAll = { onSelectAllStagedTorrentFiles(preview.key) },
            onSelectNone = { onSelectNoStagedTorrentFiles(preview.key) },
            onInvert = { onInvertStagedTorrentFiles(preview.key) },
          )
        }
      }

      HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = strings.segmentsPerFile,
          style = MiesTheme.typography.body,
          color = colors.textPrimary,
        )
        MiesNumericStepper(
          title = strings.segmentsPerFile,
          value = state.addSegmentsDraft,
          minValue = 1,
          maxValue = 32,
          step = 1,
          onValueChange = onUpdateSegments,
          testTagPrefix = "add_dialog_segments",
        )
      }
    }
  }
}

@Composable
private fun StagedTorrentPreviewCard(
  preview: StagedTorrentPreviewUi,
  onRemove: () -> Unit,
  onRetryFetch: () -> Unit,
  onToggleFile: (String) -> Unit,
  onToggleFolder: (String) -> Unit,
  onSelectAll: () -> Unit,
  onSelectNone: () -> Unit,
  onInvert: () -> Unit,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val shape = RoundedCornerShape(MiesDimens.radiusCard)
  val treeRows = remember(preview.files) { buildTorrentTreeRows(preview.files) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(colors.surface)
        .border(MiesDimens.borderWidth, colors.border, shape)
        .padding(MiesDimens.space2),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = if (preview.isMagnet) MiesIcons.Magnet else MiesIcons.Layers,
        contentDescription = null,
        tint = colors.accent,
        modifier = Modifier.size(16.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = preview.title,
          style = MiesTheme.typography.secondary.copy(fontWeight = FontWeight.SemiBold),
          color = colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val trackerPreview =
          if (preview.trackers.isEmpty()) "${strings.trackersLabel}: ${strings.noneLabel}"
          else {
            val hosts =
              preview.trackers.take(2).joinToString(", ") { url ->
                url.substringAfter("://").substringBefore('/').ifBlank { url }
              }
            val extra = if (preview.trackers.size > 2) " +${preview.trackers.size - 2}" else ""
            "${strings.trackersLabel} (${preview.trackers.size}): $hosts$extra"
          }
        Text(
          text = trackerPreview,
          style = MiesTheme.typography.caption,
          color = colors.textTertiary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (preview.totalBytes > 0L) {
        Text(
          text = formatTransferBytes(preview.totalBytes),
          style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
          color = colors.textSecondary,
        )
      }
      MiesIconButton(
        icon = MiesIcons.Close,
        contentDescription = strings.remove,
        onClick = onRemove,
        iconSize = 15.dp,
        touchSize = 30.dp,
        testTag = "staged_remove_${preview.key}",
      )
    }

    if (preview.isFetchingMetadata) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CircularProgressIndicator(
          modifier = Modifier.size(14.dp),
          strokeWidth = 1.8.dp,
          color = colors.accent,
        )
        Text(
          text = strings.fetchingMetadata,
          style = MiesTheme.typography.caption,
          color = colors.textSecondary,
          modifier = Modifier.weight(1f),
        )
      }
    } else if (preview.metadataError != null && preview.files.isEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = preview.metadataError,
          style = MiesTheme.typography.caption,
          color = colors.textSecondary,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        TreeBatchButton(
          label = strings.retry,
          onClick = onRetryFetch,
          testTag = "staged_retry_${preview.key}",
        )
      }
    }

    if (treeRows.isNotEmpty()) {
      TorrentFileTreeSection(
        files = preview.files,
        treeRows = treeRows,
        onToggleFile = onToggleFile,
        onToggleFolder = onToggleFolder,
        onSelectAll = onSelectAll,
        onSelectNone = onSelectNone,
        onInvert = onInvert,
        testTagPrefix = "staged_${preview.key}",
      )
    }
  }
}

private sealed interface TorrentTreeRow {
  data class Folder(
    val fullPath: String,
    val name: String,
    val depth: Int,
    val allSelected: Boolean,
    val anySelected: Boolean,
    val fileCount: Int,
  ) : TorrentTreeRow

  data class File(
    val file: TorrentFileUi,
    val name: String,
    val depth: Int,
  ) : TorrentTreeRow
}

private fun buildTorrentTreeRows(files: List<TorrentFileUi>): List<TorrentTreeRow> {
  if (files.isEmpty()) return emptyList()
  val rows = mutableListOf<TorrentTreeRow>()
  val emittedFolders = linkedSetOf<String>()

  files.forEach { file ->
    val parts = file.relativePath.split('/').filter { it.isNotEmpty() }
    if (parts.isEmpty()) return@forEach

    for (depth in 0 until parts.lastIndex) {
      val folderPath = parts.subList(0, depth + 1).joinToString("/")
      if (emittedFolders.add(folderPath)) {
        val prefix = "$folderPath/"
        val descendants = files.filter { it.relativePath.startsWith(prefix) }
        val allSel = descendants.isNotEmpty() && descendants.all { it.selected }
        val anySel = descendants.any { it.selected }
        rows.add(
          TorrentTreeRow.Folder(
            fullPath = folderPath,
            name = parts[depth],
            depth = depth,
            allSelected = allSel,
            anySelected = anySel,
            fileCount = descendants.size,
          )
        )
      }
    }

    rows.add(
      TorrentTreeRow.File(
        file = file,
        name = parts.last(),
        depth = parts.lastIndex,
      )
    )
  }

  return rows
}

@Composable
private fun TorrentFileTreeSection(
  files: List<TorrentFileUi>,
  treeRows: List<TorrentTreeRow>,
  onToggleFile: (String) -> Unit,
  onToggleFolder: (String) -> Unit,
  onSelectAll: () -> Unit,
  onSelectNone: () -> Unit,
  onInvert: () -> Unit,
  testTagPrefix: String,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val selectedCount = files.count { it.selected }
  val selectedBytes = remember(files) { files.filter { it.selected }.sumOf { it.sizeBytes } }

  Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
        Text(
          text = "${strings.filesLabel} ($selectedCount/${files.size})",
          style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
          color = colors.textPrimary,
          maxLines = 1,
        )
        if (selectedBytes > 0L || files.any { it.sizeBytes > 0L }) {
          Text(
            text = "${strings.selectedSizePrefix}: ${formatTransferBytes(selectedBytes)}",
            style = MiesTheme.typography.caption,
            color = colors.accent,
            maxLines = 1,
          )
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        TreeBatchButton(
          label = strings.selectAll,
          onClick = onSelectAll,
          testTag = "${testTagPrefix}_select_all",
        )
        TreeBatchButton(
          label = strings.selectNone,
          onClick = onSelectNone,
          testTag = "${testTagPrefix}_select_none",
        )
        TreeBatchButton(
          label = strings.invert,
          onClick = onInvert,
          testTag = "${testTagPrefix}_select_invert",
        )
      }
    }

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(max = 156.dp)
          .clip(RoundedCornerShape(MiesDimens.radiusButton))
          .background(colors.background)
          .border(
            MiesDimens.borderWidth,
            colors.border,
            RoundedCornerShape(MiesDimens.radiusButton),
          )
          .verticalScroll(rememberScrollState())
          .padding(vertical = 4.dp, horizontal = 6.dp),
      verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
      treeRows.forEach { row ->
        when (row) {
          is TorrentTreeRow.Folder -> {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(start = (row.depth * 18).dp)
                  .clip(RoundedCornerShape(MiesDimens.radiusSmall))
                  .clickable(role = Role.Checkbox) { onToggleFolder(row.fullPath) }
                  .padding(vertical = 3.dp, horizontal = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              MiesCheckbox(
                checked = row.allSelected,
                indeterminate = !row.allSelected && row.anySelected,
                onCheckedChange = { onToggleFolder(row.fullPath) },
                contentDescription = row.name,
              )
              Spacer(Modifier.width(7.dp))
              Icon(
                imageVector = MiesIcons.Folder,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(14.dp),
              )
              Spacer(Modifier.width(5.dp))
              Text(
                text = row.name,
                style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${row.fileCount}",
                style = MiesTheme.typography.caption,
                color = colors.textTertiary,
              )
            }
          }

          is TorrentTreeRow.File -> {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(start = (row.depth * 18).dp)
                  .clip(RoundedCornerShape(MiesDimens.radiusSmall))
                  .clickable(role = Role.Checkbox) { onToggleFile(row.file.id) }
                  .padding(vertical = 3.dp, horizontal = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              MiesCheckbox(
                checked = row.file.selected,
                onCheckedChange = { onToggleFile(row.file.id) },
                contentDescription = row.name,
              )
              Spacer(Modifier.width(7.dp))
              Icon(
                imageVector = MiesIcons.FileText,
                contentDescription = null,
                tint = colors.iconSecondary,
                modifier = Modifier.size(13.dp),
              )
              Spacer(Modifier.width(5.dp))
              Text(
                text = row.name,
                style = MiesTheme.typography.caption,
                color = if (row.file.selected) colors.textPrimary else colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = row.file.sizeLabel,
                style = MiesTheme.typography.caption,
                color = colors.textTertiary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ItemDetailsDialog(
  item: DownloadItemUi,
  isFetchingMetadata: Boolean,
  metadataError: String?,
  showLabels: Boolean,
  showIcons: Boolean,
  onDismiss: () -> Unit,
  onPrefetchMetadata: (Boolean) -> Unit,
  onToggleStatus: () -> Unit,
  onPauseItem: () -> Unit,
  onStopItem: () -> Unit,
  onForceStart: () -> Unit,
  onUpdateSegments: (Int) -> Unit,
  onChangeLocation: () -> Unit,
  onRedownload: () -> Unit,
  onForceRecheck: () -> Unit,
  onEditTrackers: () -> Unit,
  onRemove: () -> Unit,
  onDeleteWithFiles: () -> Unit,
  onToggleTorrentFile: (String) -> Unit,
  onToggleTorrentFolder: (String) -> Unit,
  onSelectAllTorrentFiles: () -> Unit,
  onSelectNoTorrentFiles: () -> Unit,
  onInvertTorrentFiles: () -> Unit,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val isTorrentOrMagnet =
    item.sourceType == DownloadSourceType.TORRENT || item.sourceType == DownloadSourceType.MAGNET
  val percent = (item.progress * 100f).roundToInt()
  val treeRows = remember(item.torrentFiles) { buildTorrentTreeRows(item.torrentFiles) }

  LaunchedEffect(item.id, isTorrentOrMagnet, item.torrentFiles.isEmpty()) {
    if (isTorrentOrMagnet && item.torrentFiles.isEmpty()) {
      onPrefetchMetadata(false)
    }
  }

  val progressColor =
    when {
      item.status == DownloadStatus.DOWNLOADING || item.isSeeding -> colors.accent
      item.status == DownloadStatus.COMPLETED -> colors.textPrimary
      else -> colors.textSecondary
    }

  MiesDialog(
    title = item.fileName,
    subtitle = "${item.sourceType.label} · ${strings.downloadStatusLabel(item.status)}",
    compact = true,
    onDismiss = onDismiss,
    actions = {
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(MiesDimens.space2),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        MiesAdaptiveActionButton(
          icon = MiesIcons.Close,
          label = strings.close,
          contentDescription = strings.close,
          showLabel = showLabels,
          showIcon = showIcons,
          buttonSize = 38.dp,
          onClick = onDismiss,
          testTag = "details_close_btn",
        )
        if (item.status != DownloadStatus.COMPLETED || isTorrentOrMagnet) {
          MiesAdaptiveActionButton(
            icon = MiesIcons.Zap,
            label = strings.forceStart,
            contentDescription = strings.forceStart,
            showLabel = showLabels,
            showIcon = showIcons,
            buttonSize = 38.dp,
            onClick = {
              onForceStart()
              onDismiss()
            },
            testTag = "details_force_start_btn",
          )
          if (item.status == DownloadStatus.COMPLETED && isTorrentOrMagnet) {
            if (item.isSeeding) {
              MiesAdaptiveActionButton(
                icon = MiesIcons.Stop,
                label = strings.stopSeeding,
                contentDescription = strings.stopSeeding,
                showLabel = showLabels,
                showIcon = showIcons,
                primary = true,
                buttonSize = 38.dp,
                onClick = onStopItem,
                testTag = "details_stop_btn",
              )
            }
            MiesAdaptiveActionButton(
              icon = MiesIcons.Play,
              label = if (item.isSeeding) strings.seeding else strings.startSeeding,
              contentDescription = if (item.isSeeding) strings.seedingActive else strings.startSeeding,
              showLabel = showLabels,
              showIcon = showIcons,
              primary = !item.isSeeding,
              buttonSize = 38.dp,
              onClick = {
                if (!item.isSeeding) onToggleStatus()
              },
              testTag = "details_start_btn",
            )
          } else if (item.status == DownloadStatus.DOWNLOADING) {
            MiesAdaptiveActionButton(
              icon = MiesIcons.Pause,
              label = strings.pause,
              contentDescription = strings.pause,
              showLabel = showLabels,
              showIcon = showIcons,
              buttonSize = 38.dp,
              onClick = onPauseItem,
              testTag = "details_pause_btn",
            )
            MiesAdaptiveActionButton(
              icon = MiesIcons.Stop,
              label = strings.stop,
              contentDescription = strings.stop,
              showLabel = showLabels,
              showIcon = showIcons,
              primary = true,
              buttonSize = 38.dp,
              onClick = onStopItem,
              testTag = "details_stop_btn",
            )
          } else {
            if (item.status == DownloadStatus.PAUSED) {
              MiesAdaptiveActionButton(
                icon = MiesIcons.Stop,
                label = strings.stop,
                contentDescription = strings.stop,
                showLabel = showLabels,
                showIcon = showIcons,
                buttonSize = 38.dp,
                onClick = onStopItem,
                testTag = "details_stop_btn",
              )
            }
            MiesAdaptiveActionButton(
              icon = MiesIcons.Play,
              label = strings.start,
              contentDescription = strings.start,
              showLabel = showLabels,
              showIcon = showIcons,
              primary = true,
              buttonSize = 38.dp,
              onClick = onToggleStatus,
              testTag = "details_start_btn",
            )
          }
        }
      }
    },
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        MiesLinearProgressBar(
          progress = item.progress,
          color = progressColor,
          height = 4.dp,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "${item.downloadedLabel} / ${item.totalLabel} · ${item.speedLabel}",
            style = MiesTheme.typography.caption,
            color = colors.textSecondary,
          )
          Text(
            text = "$percent%",
            style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
          )
        }
      }

      HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)

      if (isTorrentOrMagnet) {
        if (treeRows.isNotEmpty()) {
          TorrentFileTreeSection(
            files = item.torrentFiles,
            treeRows = treeRows,
            onToggleFile = onToggleTorrentFile,
            onToggleFolder = onToggleTorrentFolder,
            onSelectAll = onSelectAllTorrentFiles,
            onSelectNone = onSelectNoTorrentFiles,
            onInvert = onInvertTorrentFiles,
            testTagPrefix = "torrent",
          )
        } else if (isFetchingMetadata || (item.status == DownloadStatus.DOWNLOADING && metadataError == null)) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(MiesDimens.radiusButton))
                .background(colors.surface)
                .border(
                  MiesDimens.borderWidth,
                  colors.border,
                  RoundedCornerShape(MiesDimens.radiusButton),
                )
                .padding(MiesDimens.space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(15.dp),
              strokeWidth = 2.dp,
              color = colors.accent,
            )
            Text(
              text = strings.fetchingMetadata,
              style = MiesTheme.typography.caption,
              color = colors.textSecondary,
              modifier = Modifier.weight(1f),
            )
          }
        } else {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(MiesDimens.radiusButton))
                .background(colors.surface)
                .border(
                  MiesDimens.borderWidth,
                  colors.border,
                  RoundedCornerShape(MiesDimens.radiusButton),
                )
                .padding(MiesDimens.space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = metadataError ?: strings.metadataUnavailable,
              style = MiesTheme.typography.caption,
              color = colors.textSecondary,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            TreeBatchButton(
              label = strings.retry,
              onClick = { onPrefetchMetadata(true) },
              testTag = "details_retry_metadata_btn",
            )
          }
        }

        HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)
      }

      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        DetailInfoRow(strings.hostLabel, item.sourceHost)
        DetailInfoRow(strings.savePathLabel, item.savePath)
        DetailInfoRow(strings.sourceLabel, item.sourceUrl)
        val localizedNote = strings.localizeStatusNote(item.statusNote)
        if (localizedNote != null) {
          DetailInfoRow(strings.noteLabel, localizedNote)
        }
        if (isTorrentOrMagnet) {
          DetailInfoRow(
            strings.trackersLabel,
            if (item.trackers.isEmpty()) strings.noneLabel
            else "${item.trackers.size} (${item.trackers.first()})",
          )
          if (item.trackers.size > 1) {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .heightIn(max = 76.dp)
                  .clip(RoundedCornerShape(MiesDimens.radiusButton))
                  .background(colors.surface)
                  .border(
                    MiesDimens.borderWidth,
                    colors.border,
                    RoundedCornerShape(MiesDimens.radiusButton),
                  )
                  .verticalScroll(rememberScrollState())
                  .padding(horizontal = 8.dp, vertical = 5.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              item.trackers.forEach { trackerUrl ->
                Text(
                  text = trackerUrl,
                  style = MiesTheme.typography.caption,
                  color = colors.textTertiary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = strings.segments,
          style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
          color = colors.textSecondary,
        )
        MiesNumericStepper(
          title = strings.segmentsPerFile,
          value = item.segments,
          minValue = 1,
          maxValue = 32,
          step = 1,
          compact = true,
          onValueChange = onUpdateSegments,
          testTagPrefix = "details_segments",
        )
      }

      HorizontalDivider(thickness = MiesDimens.borderWidth, color = colors.border)

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(MiesDimens.space2),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        MiesAdaptiveActionButton(
          icon = MiesIcons.Folder,
          label = strings.setLocation,
          contentDescription = strings.setLocation,
          showLabel = showLabels,
          showIcon = showIcons,
          buttonSize = 38.dp,
          onClick = onChangeLocation,
          testTag = "details_location_btn",
        )
        MiesAdaptiveActionButton(
          icon = MiesIcons.RotateCcw,
          label = strings.redownload,
          contentDescription = strings.redownload,
          showLabel = showLabels,
          showIcon = showIcons,
          buttonSize = 38.dp,
          onClick = {
            onRedownload()
            onDismiss()
          },
          testTag = "details_redownload_btn",
        )
        if (isTorrentOrMagnet) {
          MiesAdaptiveActionButton(
            icon = MiesIcons.ShieldCheck,
            label = strings.recheck,
            contentDescription = strings.forceRecheck,
            showLabel = showLabels,
            showIcon = showIcons,
            buttonSize = 38.dp,
            onClick = onForceRecheck,
            testTag = "details_recheck_btn",
          )
          MiesAdaptiveActionButton(
            icon = MiesIcons.EditTrackers,
            label = strings.trackers,
            contentDescription = strings.editTrackers,
            showLabel = showLabels,
            showIcon = showIcons,
            buttonSize = 38.dp,
            onClick = onEditTrackers,
            testTag = "details_trackers_btn",
          )
        }
        if (!showLabels) {
          Spacer(Modifier.weight(1f))
        }
        MiesAdaptiveActionButton(
          icon = MiesIcons.Trash,
          label = strings.remove,
          contentDescription = strings.removeDownloadDesc,
          showLabel = showLabels,
          showIcon = showIcons,
          buttonSize = 38.dp,
          onClick = onRemove,
          testTag = "details_remove_btn",
        )
        MiesAdaptiveActionButton(
          icon = MiesIcons.TrashFiles,
          label = strings.deleteFiles,
          contentDescription = strings.deleteDownloadFilesDesc,
          showLabel = showLabels,
          showIcon = showIcons,
          destructive = true,
          buttonSize = 38.dp,
          onClick = onDeleteWithFiles,
          testTag = "details_delete_files_btn",
        )
      }
    }
  }
}

@Composable
private fun TreeBatchButton(
  label: String,
  onClick: () -> Unit,
  testTag: String,
) {
  val colors = MiesTheme.colors
  val shape = RoundedCornerShape(MiesDimens.radiusSmall)
  Box(
    modifier =
      Modifier.testTag(testTag)
        .clip(shape)
        .background(colors.surface)
        .border(MiesDimens.borderWidth, colors.border, shape)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 7.dp, vertical = 3.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
      color = colors.textSecondary,
      maxLines = 1,
    )
  }
}

@Composable
private fun ChangeLocationDialog(
  targetCount: Int,
  pathDraft: String,
  showIcons: Boolean,
  onUpdatePath: (String, String?) -> Unit,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = MiesTheme.strings
  val context = LocalContext.current
  val folderPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
      if (uri != null) {
        runCatching {
          context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
          )
        }
        val decoded = Uri.decode(uri.lastPathSegment ?: "Downloads/xDownloader")
        onUpdatePath(decoded.substringAfter(':', decoded).ifEmpty { "Downloads/xDownloader" }, uri.toString())
      }
    }

  MiesDialog(
    title = strings.changeLocationTitle,
    subtitle = strings.changeLocationSubtitleFormat.format(targetCount),
    onDismiss = onDismiss,
    actions = {
      MiesTextButton(text = strings.cancel, onClick = onDismiss)
      MiesPrimaryButton(text = strings.apply, onClick = onConfirm, testTag = "change_location_apply")
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(MiesDimens.space3)) {
      MiesTextField(
        value = pathDraft,
        onValueChange = { onUpdatePath(it, null) },
        label = strings.folderPathLabel,
        placeholder = "Downloads/xDownloader",
        leadingIcon = MiesIcons.Folder,
        testTag = "change_location_field",
      )
      MiesSecondaryButton(
        text = strings.browseDeviceFolder,
        icon = if (showIcons) MiesIcons.Folder else null,
        onClick = { folderPicker.launch(null) },
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun EditTrackersDialog(
  trackersDraft: String,
  onUpdateDraft: (String) -> Unit,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = MiesTheme.strings
  MiesDialog(
    title = strings.editTrackersTitle,
    subtitle = strings.editTrackersSubtitle,
    onDismiss = onDismiss,
    actions = {
      MiesTextButton(text = strings.cancel, onClick = onDismiss)
      MiesPrimaryButton(text = strings.save, onClick = onConfirm, testTag = "edit_trackers_save")
    },
  ) {
    MiesTextField(
      value = trackersDraft,
      onValueChange = onUpdateDraft,
      label = strings.announceUrlsLabel,
      placeholder = "udp://tracker.opentrackr.org:1337/announce",
      singleLine = false,
      minLines = 4,
      maxLines = 8,
      testTag = "edit_trackers_field",
    )
  }
}

@Composable
private fun DeleteWithFilesDialog(
  count: Int,
  showIcons: Boolean,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  MiesDialog(
    title = strings.deleteFilesTitle,
    subtitle = strings.deleteFilesSubtitle,
    onDismiss = onDismiss,
    actions = {
      MiesTextButton(text = strings.cancel, onClick = onDismiss)
      MiesPrimaryButton(
        text = strings.deleteFiles,
        destructive = true,
        icon = if (showIcons) MiesIcons.TrashFiles else null,
        onClick = onConfirm,
        testTag = "delete_files_confirm",
      )
    },
  ) {
    Text(
      text = strings.deleteFilesPromptFormat.format(count),
      style = MiesTheme.typography.body,
      color = colors.textPrimary,
    )
  }
}

@Composable
private fun ExportListDialog(
  items: List<DownloadItemUi>,
  showIcons: Boolean,
  onDismiss: () -> Unit,
) {
  val colors = MiesTheme.colors
  val strings = MiesTheme.strings
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val exportPreview = remember(items) { items.joinToString("\n") { it.sourceUrl } }
  val exportFileLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
      if (uri != null && exportPreview.isNotEmpty()) {
        runCatching {
          context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
            it.write(exportPreview)
          }
        }
      }
      onDismiss()
    }

  MiesDialog(
    title = strings.exportQueueTitle,
    subtitle = strings.exportSubtitleFormat.format(items.size),
    onDismiss = onDismiss,
    actions = {
      MiesTextButton(text = strings.close, onClick = onDismiss)
      MiesSecondaryButton(
        text = strings.copyAll,
        icon = if (showIcons) MiesIcons.Clipboard else null,
        onClick = {
          if (exportPreview.isNotEmpty()) {
            clipboardManager.setText(AnnotatedString(exportPreview))
          }
          onDismiss()
        },
      )
      MiesPrimaryButton(
        text = strings.done,
        icon = if (showIcons) MiesIcons.Export else null,
        onClick = {
          if (exportPreview.isNotEmpty()) {
            exportFileLauncher.launch("xdownloader-queue.txt")
          } else {
            onDismiss()
          }
        },
      )
    },
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(max = 180.dp)
          .clip(RoundedCornerShape(MiesDimens.radiusButton))
          .background(colors.surface)
          .border(
            MiesDimens.borderWidth,
            colors.border,
            RoundedCornerShape(MiesDimens.radiusButton),
          )
          .verticalScroll(rememberScrollState())
          .padding(MiesDimens.space3),
    ) {
      Text(
        text = exportPreview.ifEmpty { strings.queueEmpty },
        style = MiesTheme.typography.caption,
        color = colors.textSecondary,
      )
    }
  }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
  val colors = MiesTheme.colors
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(
      text = "$label:",
      style = MiesTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
      color = colors.textTertiary,
      modifier = Modifier.padding(end = MiesDimens.space2),
    )
    Text(
      text = value,
      style = MiesTheme.typography.caption,
      color = colors.textSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
  }
}
