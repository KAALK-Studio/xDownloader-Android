package com.example.ui.shell

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.ui.DownloadManagerViewModel
import com.example.ui.components.rememberMiesDisplaySafePadding
import com.example.ui.dialogs.DownloadDialogsHost
import com.example.ui.dialogs.HttpPromptDialogHost
import com.example.ui.model.ActiveDialog
import com.example.ui.model.AppBuildFeatures
import com.example.ui.model.DownloadSourceType
import com.example.ui.model.DownloadStatus
import com.example.ui.model.MenuSection
import com.example.ui.model.RibbonState
import com.example.ui.telemetry.AndroidResourceMonitor
import com.example.ui.telemetry.BindAppFrameMetrics
import com.example.ui.telemetry.ResourceTelemetrySnapshot
import com.example.ui.theme.MiesDimens
import com.example.ui.theme.MiesTheme
import com.example.ui.workspace.DownloadWorkspace
import com.example.ui.workspace.filterAndSortDownloads
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MiesDownloadManagerScreen(
  viewModel: DownloadManagerViewModel,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val visibleItems =
    remember(state.items, state.statusFilter, state.sortOption, state.searchQuery) {
      filterAndSortDownloads(state)
    }

  val downloadingCount =
    remember(state.items) { state.items.count { it.status == DownloadStatus.DOWNLOADING } }
  val seedingCount = remember(state.items) { state.items.count { it.isSeeding } }
  val activeCount = downloadingCount + seedingCount

  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  val ensureNotificationPermissionIfNeeded: () -> Unit = remember(context) {
    {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted =
          ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
          runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
      }
    }
  }

  LaunchedEffect(Unit) {
    ensureNotificationPermissionIfNeeded()
  }

  var isResourceUiVisible by remember { mutableStateOf(false) }
  var visibleSnapshot by remember { mutableStateOf(ResourceTelemetrySnapshot()) }

  if (AppBuildFeatures.ENABLE_RESOURCE_USAGE == 1) {
    val resourceMonitor = remember { AndroidResourceMonitor() }
    var isForeground by remember(lifecycleOwner) {
      mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
      val observer = LifecycleEventObserver { _, event ->
        when (event) {
          Lifecycle.Event.ON_START -> isForeground = true
          Lifecycle.Event.ON_STOP -> {
            isForeground = false
            resourceMonitor.resetPendingGpuWindow()
          }
          else -> Unit
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BindAppFrameMetrics(monitor = resourceMonitor, active = isForeground)

    var latestSnapshot by remember { mutableStateOf(ResourceTelemetrySnapshot()) }

    LaunchedEffect(lifecycleOwner, context) {
      lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        while (isActive) {
          val snap = withContext(Dispatchers.IO) { resourceMonitor.sample(context) }
          latestSnapshot = snap
          if (isResourceUiVisible) {
            visibleSnapshot = snap
          }
          delay(500L)
        }
      }
    }

    LaunchedEffect(isResourceUiVisible) {
      if (isResourceUiVisible) {
        visibleSnapshot = latestSnapshot
      }
    }
  }

  val shouldHandleBack =
    state.activeHttpPrompt != null ||
      state.activeDialog != ActiveDialog.NONE ||
      drawerState.isOpen ||
      state.searchActive ||
      state.selectedIds.isNotEmpty() ||
      state.ribbonState == RibbonState.EXPANDED

  BackHandler(enabled = shouldHandleBack) {
    when {
      state.activeHttpPrompt != null ->
        state.activeHttpPrompt?.let { viewModel.dismissHttpPrompt(it.taskId) }
      state.activeDialog != ActiveDialog.NONE -> viewModel.dismissDialog()
      drawerState.isOpen -> scope.launch { drawerState.close() }
      state.searchActive -> viewModel.toggleSearch()
      state.selectedIds.isNotEmpty() -> viewModel.clearSelection()
      state.ribbonState == RibbonState.EXPANDED -> viewModel.collapseTemporaryRibbon()
    }
  }

  MiesTheme(
    themeMode = state.themeMode,
    accent = state.accent,
    language = state.language,
  ) {
    val colors = MiesTheme.colors
    val strings = MiesTheme.strings
    val safePadding = rememberMiesDisplaySafePadding()

    if (state.isInitialLoading) {
      Box(
        modifier = modifier.fillMaxSize().background(colors.background).testTag("splash_loading_view"),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier =
              Modifier.size(88.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated)
                .border(MiesDimens.borderWidth, colors.border, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_brand_logo),
              contentDescription = strings.appName,
              tint = colors.textPrimary,
              modifier = Modifier.size(46.dp),
            )
          }
          Spacer(Modifier.height(MiesDimens.space3))
          Text(
            text = strings.appName,
            style = MiesTheme.typography.sectionTitle.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
          )
        }
      }
      return@MiesTheme
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(colors.background)) {
      val usePersistentSideMenu = maxWidth >= 840.dp
      val menuSafePadding =
        safePadding.copy(cutoutEnd = 0.dp, topEnd = 0.dp, bottomEnd = 0.dp)
      val shellSafePadding =
        if (usePersistentSideMenu) {
          safePadding.copy(cutoutStart = 0.dp, topStart = 0.dp, bottomStart = 0.dp)
        } else {
          safePadding
        }
      val menuVisibleNow =
        usePersistentSideMenu ||
          drawerState.isOpen ||
          drawerState.targetValue == DrawerValue.Open
      val resourceUiNow =
        menuVisibleNow && state.expandedMenuSection == MenuSection.RESOURCE_USAGE
      SideEffect {
        isResourceUiVisible = resourceUiNow
      }

      val menuContent: @Composable () -> Unit = {
        MiesApplicationMenu(
          state = state,
          safePadding = menuSafePadding,
          telemetrySnapshot = visibleSnapshot,
          onToggleSection = viewModel::toggleMenuSection,
          onSelectDownloadFolder = viewModel::setDefaultDownloadFolder,
          onTogglePauseOnMetered = viewModel::togglePauseOnMetered,
          onToggleAutoStart = viewModel::toggleAutoStartQueue,
          onSelectLanguage = viewModel::setLanguage,
          onToggleShowRibbon = viewModel::toggleShowRibbon,
          onToggleShowRibbonIcons = viewModel::toggleShowRibbonIcons,
          onToggleAutoHideRibbon = viewModel::toggleAutoHideRibbon,
          onToggleShowStatusBar = viewModel::toggleShowStatusBar,
          onToggleShowButtonLabels = viewModel::toggleShowButtonLabels,
          onToggleShowButtonIcons = viewModel::toggleShowButtonIcons,
          onSelectDefaultSegments = viewModel::setDefaultSegments,
          onSelectMaxConcurrent = viewModel::setMaxConcurrent,
          onSelectThemeMode = viewModel::setThemeMode,
          onSelectAccent = viewModel::setAccent,
          onToggleScheduler = viewModel::toggleScheduler,
          onAdjustScheduleStart = viewModel::adjustScheduleStart,
          onAdjustScheduleEnd = viewModel::adjustScheduleEnd,
          onToggleSpeedLimiter = viewModel::toggleSpeedLimiter,
          onUpdateDownloadLimit = viewModel::updateDownloadLimit,
          onUpdateUploadLimit = viewModel::updateUploadLimit,
          onExitApp = viewModel::exitApp,
        )
      }

      val shellBody: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
          AnimatedVisibility(
            visible = state.showRibbon,
            enter = expandVertically(tween(220)),
            exit = shrinkVertically(tween(200)),
          ) {
            MiesRibbon(
              state = state,
              safePadding = shellSafePadding,
              showMenuButton = !usePersistentSideMenu,
              onOpenMenu = {
                viewModel.onWorkspaceInteraction()
                scope.launch { drawerState.open() }
              },
              onSelectTab = viewModel::selectRibbonTab,
              onToggleCollapse = viewModel::toggleRibbonCollapse,
              onTogglePin = viewModel::toggleRibbonPin,
              onCommandExecuted = viewModel::onRibbonCommandExecuted,
              onOpenDialog = viewModel::openDialog,
              onChangeLocationSelected = {
                viewModel.openChangeLocationDialog(state.selectedIds)
              },
              onRedownloadSelected = { viewModel.redownloadIdsUi(state.selectedIds) },
              onForceRecheckSelected = { viewModel.forceRecheckIdsUi(state.selectedIds) },
              onEditTrackersSelected = {
                val firstTorrentId =
                  state.items
                    .firstOrNull {
                      it.id in state.selectedIds &&
                        (it.sourceType == DownloadSourceType.TORRENT ||
                          it.sourceType == DownloadSourceType.MAGNET)
                    }
                    ?.id
                if (firstTorrentId != null) {
                  viewModel.openEditTrackersDialog(firstTorrentId)
                }
              },
              onRemoveSelected = { viewModel.removeIdsUi(state.selectedIds) },
              onDeleteWithFilesSelected = {
                viewModel.openDeleteWithFilesDialog(state.selectedIds)
              },
              onStartSelected = {
                ensureNotificationPermissionIfNeeded()
                viewModel.startSelectedUi(forceStart = false)
              },
              onForceStartSelected = {
                ensureNotificationPermissionIfNeeded()
                viewModel.startSelectedUi(forceStart = true)
              },
              onPauseSelected = viewModel::pauseSelectedUi,
              onStopSelected = viewModel::stopSelectedUi,
              onStartAll = {
                ensureNotificationPermissionIfNeeded()
                viewModel.startAllUi()
              },
              onStopAll = viewModel::stopAllUi,
              onSelectQueueOrder = viewModel::setQueueOrder,
              onSelectStatusFilter = viewModel::setStatusFilter,
              onSelectSortOption = viewModel::setSortOption,
              onSelectLayoutMode = viewModel::setLayoutMode,
              onToggleSearch = viewModel::toggleSearch,
              onRefresh = viewModel::refreshQueueAndResetFilters,
            )
          }

          DownloadWorkspace(
            state = state,
            visibleItems = visibleItems,
            safePadding = shellSafePadding,
            showMenuButton = !usePersistentSideMenu,
            onOpenMenu = { scope.launch { drawerState.open() } },
            onWorkspaceInteraction = viewModel::onWorkspaceInteraction,
            onUpdateSearch = viewModel::updateSearchQuery,
            onCloseSearch = viewModel::toggleSearch,
            onSelectStatusFilter = viewModel::setStatusFilter,
            onClickItem = viewModel::openItemDetails,
            onLongPressItem = viewModel::enterSelectionWith,
            onToggleSelect = viewModel::toggleItemSelection,
            onSelectAllVisible = viewModel::selectAllVisible,
            onClearSelection = viewModel::clearSelection,
            onToggleItemStatus = { id ->
              ensureNotificationPermissionIfNeeded()
              viewModel.toggleItemStatusUi(id)
            },
            onPauseItem = viewModel::pauseIdUi,
            onStopItem = viewModel::stopIdUi,
            onForceStartItem = { id ->
              ensureNotificationPermissionIfNeeded()
              viewModel.forceStartIdUi(id)
            },
            onChangeLocationItem = { id -> viewModel.openChangeLocationDialog(setOf(id)) },
            onRedownloadItem = { id ->
              ensureNotificationPermissionIfNeeded()
              viewModel.redownloadIdsUi(setOf(id))
            },
            onForceRecheckItem = { id -> viewModel.forceRecheckIdsUi(setOf(id)) },
            onEditTrackersItem = viewModel::openEditTrackersDialog,
            onMoveToTop = viewModel::moveToTop,
            onMoveToBottom = viewModel::moveToBottom,
            onRemoveItem = { id -> viewModel.removeIdsUi(setOf(id)) },
            onDeleteWithFilesItem = { id -> viewModel.openDeleteWithFilesDialog(setOf(id)) },
            onReorderByIds = viewModel::reorderByIds,
            onOpenAddDialog = { viewModel.openDialog(ActiveDialog.ADD_DOWNLOAD) },
            onResetFilters = viewModel::refreshQueueAndResetFilters,
            modifier = Modifier.weight(1f),
          )

          AnimatedVisibility(
            visible = state.showStatusBar,
            enter = expandVertically(tween(200)),
            exit = shrinkVertically(tween(180)),
          ) {
            MiesStatusBar(
              activeCount = activeCount,
              downloadingCount = downloadingCount,
              seedingCount = seedingCount,
              totalCount = state.items.size,
              selectedCount = state.selectedIds.size,
              totalDownloadBytesPerSec = state.totalDownloadBytesPerSec,
              totalUploadBytesPerSec = state.totalUploadBytesPerSec,
              limitSummary = state.downloadLimitSummary,
              schedulerActive = state.schedulerEnabled,
              schedulerWindowLabel = "${state.scheduleStartFormatted}-${state.scheduleEndFormatted}",
              safePadding = shellSafePadding,
            )
          }
        }
      }

      if (usePersistentSideMenu) {
        Row(modifier = Modifier.fillMaxSize()) {
          menuContent()
          Box(
            modifier =
              Modifier.width(MiesDimens.borderWidth)
                .fillMaxHeight()
                .background(colors.divider)
          )
          Box(modifier = Modifier.weight(1f).fillMaxHeight()) { shellBody() }
        }
      } else {
        ModalNavigationDrawer(
          drawerState = drawerState,
          scrimColor = colors.background.copy(alpha = 0.65f),
          drawerContent = menuContent,
          content = shellBody,
        )
      }
    }

    DownloadDialogsHost(
      state = state,
      onDismiss = viewModel::dismissDialog,
      onUpdateAddLinksDraft = viewModel::updateAddLinksDraft,
      onAppendLinkToDraft = viewModel::appendLinkToDraft,
      onPickTorrentUri = viewModel::onPickTorrentUri,
      onRemoveStagedTorrent = viewModel::removeStagedTorrent,
      onRetryStagedTorrent = viewModel::retryStagedTorrent,
      onToggleStagedTorrentFile = viewModel::toggleStagedTorrentFile,
      onToggleStagedTorrentFolder = viewModel::toggleStagedTorrentFolder,
      onSelectAllStagedTorrentFiles = viewModel::selectAllStagedTorrentFiles,
      onSelectNoStagedTorrentFiles = viewModel::selectNoStagedTorrentFiles,
      onInvertStagedTorrentFiles = viewModel::invertStagedTorrentFiles,
      onUpdateAddSegmentsDraft = viewModel::updateAddSegmentsDraft,
      onConfirmAddToQueue = { viewModel.confirmAddLinks(startImmediately = false) },
      onConfirmAddAndStart = {
        ensureNotificationPermissionIfNeeded()
        viewModel.confirmAddLinks(startImmediately = true)
      },
      onPrefetchDetailsMetadata = viewModel::prefetchDetailsMetadata,
      onToggleItemStatus = { id ->
        ensureNotificationPermissionIfNeeded()
        viewModel.toggleItemStatusUi(id)
      },
      onPauseItem = viewModel::pauseIdUi,
      onStopItem = viewModel::stopIdUi,
      onForceStartItem = { id ->
        ensureNotificationPermissionIfNeeded()
        viewModel.forceStartIdUi(id)
      },
      onUpdateItemSegments = viewModel::updateItemSegments,
      onOpenChangeLocation = viewModel::openChangeLocationDialog,
      onUpdateChangeLocationDraft = viewModel::updateChangeLocationDraft,
      onConfirmChangeLocation = viewModel::confirmChangeLocation,
      onRedownloadIds = viewModel::redownloadIdsUi,
      onForceRecheckIds = viewModel::forceRecheckIdsUi,
      onOpenEditTrackers = viewModel::openEditTrackersDialog,
      onUpdateEditTrackersDraft = viewModel::updateEditTrackersDraft,
      onConfirmEditTrackers = viewModel::confirmEditTrackers,
      onRemoveIds = viewModel::removeIdsUi,
      onRequestDeleteWithFiles = viewModel::openDeleteWithFilesDialog,
      onConfirmDeleteWithFiles = viewModel::confirmDeleteWithFiles,
      onToggleTorrentFile = viewModel::toggleTorrentFile,
      onToggleTorrentFolder = viewModel::toggleTorrentFolder,
      onSelectAllTorrentFiles = viewModel::selectAllTorrentFiles,
      onSelectNoTorrentFiles = viewModel::selectNoTorrentFiles,
      onInvertTorrentFiles = viewModel::invertTorrentFiles,
    )

    HttpPromptDialogHost(
      prompt = state.activeHttpPrompt,
      showIcons = !state.showButtonLabels || state.showButtonIcons,
      onSubmitAuth = viewModel::submitHttpAuth,
      onApproveSecurity = viewModel::approveHttpSecurityPrompt,
      onDismissPrompt = viewModel::dismissHttpPrompt,
    )
  }
}
