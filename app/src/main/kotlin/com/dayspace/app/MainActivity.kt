package com.dayspace.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.abs
import com.dayspace.app.data.notification.DailyReminderWorker
import com.dayspace.app.data.update.UpdateDownloadState
import com.dayspace.app.domain.model.AppThemeMode
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.presentation.DaySpaceViewModel
import com.dayspace.app.presentation.components.PortalDestination
import com.dayspace.app.presentation.components.SpatialPortalController
import com.dayspace.app.presentation.components.SpatialPortalOverlay
import com.dayspace.app.presentation.components.SpatialPortalPhase
import com.dayspace.app.presentation.screens.DailyJournalScreen
import com.dayspace.app.presentation.screens.FilesScreen
import com.dayspace.app.presentation.screens.GlobalSearchOverlay
import com.dayspace.app.presentation.screens.HomeScreen
import com.dayspace.app.presentation.screens.MeScreen
import com.dayspace.app.presentation.screens.OneDriveCreateFabSheet
import com.dayspace.app.presentation.screens.OneDrivePinLockScreen
import com.dayspace.app.presentation.screens.PhotosScreen
import com.dayspace.app.presentation.screens.PlansScreen
import com.dayspace.app.ui.components.OneDriveBottomNav
import com.dayspace.app.ui.components.OneDriveFloatingSearchAndFab
import com.dayspace.app.ui.components.OneDriveTopBar
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val viewModel: DaySpaceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntentDeepLink(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.settings.themeMode) {
                AppThemeMode.DARK.name -> true
                AppThemeMode.LIGHT.name -> false
                else -> isSystemInDarkTheme()
            }

            DaySpaceTheme(darkTheme = darkTheme) {
                DaySpaceRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkForAppUpdate(manual = false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentDeepLink(intent)
    }

    private fun handleIntentDeepLink(intent: Intent?) {
        val journalDate = intent?.getStringExtra(DailyReminderWorker.EXTRA_OPEN_JOURNAL_DATE)
        if (!journalDate.isNullOrBlank()) {
            viewModel.openJournalForDate(journalDate)
        }
    }
}

@Composable
private fun DaySpaceRoot(viewModel: DaySpaceViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Request POST_NOTIFICATIONS on Android 13+
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    if (!state.isSettingsLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.material3.MaterialTheme.colorScheme.background)
        )
        return
    }

    if (state.isPinLocked) {
        OneDrivePinLockScreen(
            expectedPin = state.settings.pinCode,
            onUnlocked = { viewModel.unlockPin() }
        )
        return
    }

    val activeJournalTarget = state.activeJournalTarget
    if (activeJournalTarget != null) {
        BackHandler { viewModel.openJournalForDate(null) }
        DailyJournalScreen(
            initialTarget = activeJournalTarget,
            allJournals = state.journals,
            state = state,
            onSaveJournal = { j, toast -> viewModel.saveJournalSuspending(j, toast) },
            onFlushSaveJournal = { viewModel.saveJournal(it, false) },
            onDeleteJournal = { viewModel.deleteJournal(it) },
            onImportImage = { uri -> viewModel.importRawImagePath(uri) },
            onBack = { viewModel.openJournalForDate(null) }
        )
        return
    }

    if (state.isSearchActive) {
        BackHandler { viewModel.setSearchActive(false) }
        GlobalSearchOverlay(
            state = state,
            onQueryChange = { viewModel.updateSearchQuery(it) },
            onClose = { viewModel.setSearchActive(false) },
            onOpenJournal = { viewModel.openExistingJournal(it) },
            onOpenFolder = { viewModel.openFolder(it) },
            onSelectTab = { viewModel.selectTab(it) }
        )
        return
    }

    val portalController = remember { SpatialPortalController() }
    val density = LocalDensity.current

    // Handle Back button within sub-folders or tabs; absorb during active world glide
    BackHandler(enabled = portalController.isWorldGliding || state.openFolder != null || state.selectedTab != MainTab.HOME) {
        if (portalController.isWorldGliding) return@BackHandler
        if (state.openFolder != null) {
            viewModel.openFolder(null)
        } else {
            viewModel.selectTab(MainTab.HOME)
        }
    }

    val initials = state.settings.displayName
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.takeIf { ch -> ch.isLetterOrDigit() }?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "DS" }

    LaunchedEffect(portalController.highlightedDestination) {
        if (portalController.highlightedDestination != null) {
            kotlinx.coroutines.delay(1100L)
            portalController.clearHighlight()
        }
    }
    val worldRecedeScaleState = animateFloatAsState(
        targetValue = if (portalController.isLiftedOrFlying) 0.962f else 1f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "worldRecedeScale"
    )
    val worldScrubSettleState = animateFloatAsState(
        targetValue = 0f,
        animationSpec = tween(500, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "worldScrubOffset"
    )
    val chromeParallaxState = animateFloatAsState(
        targetValue = if (portalController.phase == SpatialPortalPhase.GLIDING) -with(density) { 18.dp.toPx() } else 0f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "chromeParallaxOffset"
    )
    val chromeAlphaState = animateFloatAsState(
        targetValue = if (portalController.isWorldGliding) 0.90f else 1f,
        animationSpec = tween(220),
        label = "chromeAlpha"
    )
    val maxWorldScrubPx = with(density) { 42.dp.toPx() }
    val maxChromeScrubPx = with(density) { 12.dp.toPx() }
    var blockMainTabSwipe by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(
                    modifier = Modifier.graphicsLayer {
                        val manualShift = if (portalController.phase == SpatialPortalPhase.LIFTED && !portalController.isCancelZone) {
                            -maxChromeScrubPx * portalController.manualScrubProgress
                        } else 0f
                        translationX = chromeParallaxState.value + manualShift
                        alpha = chromeAlphaState.value
                    }
                ) {
                    OneDriveTopBar(
                        userInitials = initials,
                        avatarPath = state.settings.avatarPath,
                        selectedTab = state.selectedTab,
                        isEnglish = state.isEnglish,
                        onAvatarClick = {
                            if (!portalController.isWorldGliding) viewModel.selectTab(MainTab.ME)
                        },
                        onQuickSwitchTab = {
                            if (!portalController.isWorldGliding) viewModel.selectTab(it)
                        },
                        onNotificationClick = { viewModel.openJournalForDate(LocalDate.now().toString()) },
                        hasUnreadNotification = state.journals.none { it.dateKey == LocalDate.now().toString() }
                    )
                    OneDriveBottomNav(
                        selectedTab = state.selectedTab,
                        isEnglish = state.isEnglish,
                        onSelectTab = {
                            if (!portalController.isWorldGliding) viewModel.selectTab(it)
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .pointerInput(state.selectedTab, portalController.isLiftedOrFlying, blockMainTabSwipe) {
                        if (portalController.isLiftedOrFlying || blockMainTabSwipe) return@pointerInput
                        val triggerPx = with(density) { 64.dp.toPx() }
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var totalDx = 0f
                            var totalDy = 0f
                            var prev = down.position
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                if (event.changes.count { it.pressed } > 1) break
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed || change.isConsumed) break
                                val delta = change.position - prev
                                prev = change.position
                                totalDx += delta.x
                                totalDy += delta.y
                                if (abs(totalDx) > triggerPx && abs(totalDx) > abs(totalDy) * 1.45f) {
                                    val tabs = MainTab.entries
                                    val curIdx = tabs.indexOf(state.selectedTab)
                                    val nextIdx = if (totalDx < 0f) curIdx + 1 else curIdx - 1
                                    if (nextIdx in tabs.indices) {
                                        change.consume()
                                        viewModel.selectTab(tabs[nextIdx])
                                    }
                                    break
                                }
                            }
                        }
                    }
                    .graphicsLayer {
                        val s = worldRecedeScaleState.value
                        scaleX = s
                        scaleY = s
                        translationX = if (portalController.phase == SpatialPortalPhase.LIFTED && !portalController.isCancelZone) {
                            -maxWorldScrubPx * portalController.manualScrubProgress
                        } else {
                            worldScrubSettleState.value
                        }
                    }
            ) {
                AnimatedContent(
                    targetState = state.selectedTab,
                    transitionSpec = {
                        if (portalController.isWorldGliding) {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val slideSpec = tween<IntOffset>(
                                durationMillis = 520,
                                easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                            )
                            (slideInHorizontally(animationSpec = slideSpec) { w -> if (forward) w else -w } +
                                scaleIn(animationSpec = tween(420), initialScale = 0.985f) +
                                fadeIn(animationSpec = tween(220))) togetherWith
                                (slideOutHorizontally(animationSpec = slideSpec) { w -> if (forward) -w else w } +
                                    fadeOut(animationSpec = tween(360)))
                        } else {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val tapSpec = tween<IntOffset>(
                                durationMillis = 220,
                                easing = FastOutSlowInEasing
                            )
                            (slideInHorizontally(animationSpec = tapSpec) { w -> (if (forward) w else -w) / 5 } +
                                scaleIn(animationSpec = tween(220), initialScale = 0.988f) +
                                fadeIn(animationSpec = tween(180))) togetherWith
                                (slideOutHorizontally(animationSpec = tapSpec) { w -> (if (forward) -w else w) / 5 } +
                                    fadeOut(animationSpec = tween(140)))
                        }
                    },
                    label = "mainTabTransition"
                ) { currentTab ->
                    when (currentTab) {
                        MainTab.HOME -> HomeScreen(
                            state = state,
                            onOpenJournalToday = { viewModel.openNewJournal(LocalDate.now().toString()) },
                            onOpenJournal = { viewModel.openExistingJournal(it) },
                            onDeleteJournal = { viewModel.deleteJournal(it) },
                            onSaveFeedPost = { viewModel.saveFeedPost(it) },
                            onDeleteFeedPost = { viewModel.deleteFeedPost(it) },
                            onImportRawImage = { uri -> viewModel.importRawImagePath(uri) },
                            onToggleTaskDone = { viewModel.toggleTaskDone(it) },
                            onSaveTask = { viewModel.saveTask(it) },
                            onDeleteTask = { viewModel.deleteTask(it) },
                            onTaskMoreClick = { viewModel.openFolder(com.dayspace.app.domain.model.UtilityFolderType.TASKS) },
                            onSaveGoal = { viewModel.saveGoal(it) },
                            onDeleteGoal = { viewModel.deleteGoal(it) },
                            onSaveEvent = { viewModel.saveEvent(it) },
                            onDeleteEvent = { viewModel.deleteEvent(it) },
                            onSaveNote = { viewModel.saveNote(it) },
                            onDeleteNote = { viewModel.moveNoteToTrash(it) },
                            onOpenFolder = { viewModel.openFolder(it) },
                            onSelectTab = { viewModel.selectTab(it) },
                            onOpenCreateSheet = { viewModel.setCreateSheetOpen(true) },
                            onToggleHabitToday = { id, d, done -> viewModel.toggleHabitToday(id, d, done) },
                            onHideFeedCard = { viewModel.hideHomeFeedCard(it) },
                            onRestoreHiddenFeedCards = { viewModel.restoreHiddenHomeFeedCards() },
                            portalController = portalController,
                            onPortalNavigate = { dest ->
                                when (dest) {
                                    is PortalDestination.FilesFolder -> viewModel.openFolder(dest.folder)
                                    else -> viewModel.selectTab(dest.targetTab)
                                }
                            }
                        )

                        MainTab.FILES -> FilesScreen(
                            state = state,
                            onOpenFolder = { viewModel.openFolder(it) },
                            onOpenJournalToday = { viewModel.openNewJournal(LocalDate.now().toString()) },
                            onOpenJournal = { viewModel.openExistingJournal(it) },
                            onDeleteJournal = { viewModel.deleteJournal(it) },
                            onNavigatePlans = { viewModel.selectTab(MainTab.PLANS) },
                            onSaveTask = { viewModel.saveTask(it) },
                            onToggleTaskDone = { viewModel.toggleTaskDone(it) },
                            onToggleTaskImportant = { viewModel.toggleTaskImportant(it) },
                            onDeleteTask = { viewModel.deleteTask(it) },
                            onSaveNote = { viewModel.saveNote(it) },
                            onTrashNote = { viewModel.moveNoteToTrash(it) },
                            onSaveExpense = { viewModel.saveExpense(it) },
                            onDeleteExpense = { viewModel.deleteExpense(it) }
                        )

                        MainTab.PLANS -> PlansScreen(
                            state = state,
                            onSaveGoal = { viewModel.saveGoal(it) },
                            onDeleteGoal = { viewModel.deleteGoal(it) },
                            onSaveHabit = { viewModel.saveHabit(it) },
                            onToggleHabitToday = { id, d, done -> viewModel.toggleHabitToday(id, d, done) },
                            onDeleteHabit = { viewModel.deleteHabit(it) },
                            onSaveEvent = { viewModel.saveEvent(it) },
                            onDeleteEvent = { viewModel.deleteEvent(it) },
                            onToggleTaskDone = { viewModel.toggleTaskDone(it) },
                            onSaveTask = { viewModel.saveTask(it) },
                            onOpenFolder = { viewModel.openFolder(it) },
                            onSetCalendarMonthView = { viewModel.setPlansCalendarMonthView(it) },
                            onSwitchAdjacentTab = { delta ->
                                val tabs = MainTab.entries
                                val next = (tabs.indexOf(MainTab.PLANS) + delta).coerceIn(0, tabs.lastIndex)
                                viewModel.selectTab(tabs[next])
                            },
                            portalFocusTarget = portalController.activeFocusDestination,
                            highlightedPortalTarget = portalController.highlightedDestination,
                            onReportTargetRect = { dest, rect -> portalController.reportDestinationRect(dest, rect) }
                        )

                        MainTab.PHOTOS -> PhotosScreen(
                            state = state,
                            onAddPhotoClick = { viewModel.setCreateSheetOpen(true) },
                            onImportMultipleImages = { uris, colId -> viewModel.importMultipleImages(uris, colId) },
                            onImportFolderAsBoard = { treeUri -> viewModel.importFolderAsBoard(treeUri) },
                            onSetGridColumns = { cols -> viewModel.setPhotoGridColumns(cols) },
                            onOverlayActiveChange = { blockMainTabSwipe = it },
                            onCreateCollection = { viewModel.saveCollection(it) },
                            onDeleteCollection = { viewModel.deleteCollection(it) },
                            onUpdateImage = { viewModel.updateImage(it) },
                            onDeleteImage = { viewModel.deleteImage(it) }
                        )

                        MainTab.ME -> MeScreen(
                            state = state,
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onUpdateAvatar = { uri -> viewModel.updateAvatarFromUri(uri) },
                            onClearAvatar = { viewModel.clearAvatar() },
                            onSeedStarterData = { viewModel.seedStarterData() },
                            onExportBackup = { viewModel.exportBackupJson() },
                            onImportBackup = { viewModel.importBackupJson(it) },
                            onExportZipBackup = { viewModel.exportFullBackupToZip(it) },
                            onImportZipBackup = { uri, replace -> viewModel.importFullBackupFromZip(uri, replace) },
                            onRestoreNote = { viewModel.restoreNote(it) },
                            onDeleteNotePermanently = { viewModel.deleteNotePermanently(it) },
                            onClearAllData = { viewModel.clearAllPersonalData() },
                            onCheckUpdate = { viewModel.checkForAppUpdate(manual = true) }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = state.selectedTab != MainTab.ME && !portalController.isLiftedOrFlying,
                    enter = slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(140)),
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    OneDriveFloatingSearchAndFab(
                        searchPlaceholder = when {
                            state.selectedTab == MainTab.PHOTOS && !state.isEnglish -> "Tìm kiếm ảnh của bạn"
                            state.isEnglish -> "Search DaySpace"
                            else -> "Tìm kiếm trong DaySpace"
                        },
                        onSearchClick = { viewModel.setSearchActive(true) },
                        onFabClick = { viewModel.setCreateSheetOpen(true) }
                    )
                }
            }
        }

        SpatialPortalOverlay(
            controller = portalController,
            isEnglish = state.isEnglish
        )
    }

    if (state.isCreateSheetOpen) {
        OneDriveCreateFabSheet(
            state = state,
            onDismiss = { viewModel.setCreateSheetOpen(false) },
            onOpenJournalToday = { viewModel.openNewJournal(LocalDate.now().toString()) },
            onSaveFeedPost = { viewModel.saveFeedPost(it) },
            onImportRawImage = { uri -> viewModel.importRawImagePath(uri) },
            onSaveTask = { viewModel.saveTask(it) },
            onSaveGoal = { viewModel.saveGoal(it) },
            onSaveHabit = { viewModel.saveHabit(it) },
            onSaveEvent = { viewModel.saveEvent(it) },
            onSaveNote = { viewModel.saveNote(it) },
            onSaveExpense = { viewModel.saveExpense(it) },
            onImportImage = { uri, title, desc, tags, colId ->
                viewModel.importImage(uri, title, desc, tags, colId)
            },
            onImportMultipleImages = { uris, colId ->
                viewModel.importMultipleImages(uris, colId)
            },
            onImportFolderAsBoard = { treeUri ->
                viewModel.importFolderAsBoard(treeUri)
            }
        )
    }

    state.availableUpdate?.let { update ->
        val dlState = state.updateDownloadState
        val isDownloading = dlState is UpdateDownloadState.Downloading
        AlertDialog(
            onDismissRequest = { if (!isDownloading) viewModel.dismissUpdateDialog() },
            title = { Text("Đã có bản cập nhật mới (${update.versionName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (update.changelog.isNotBlank()) {
                        Text(
                            text = update.changelog,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text(
                            text = "Phiên bản ${update.versionName} đã sẵn sàng. Nhấn cập nhật để tải và cài đặt đè mà vẫn giữ nguyên dữ liệu của bạn.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    when (dlState) {
                        is UpdateDownloadState.Downloading -> {
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (dlState.progressPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Đang tải bản cập nhật... ${dlState.progressPercent}%",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        is UpdateDownloadState.ReadyToInstall -> {
                            Text(
                                text = "Đã tải xong! Nhấn Cài đặt ngay để cập nhật.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        is UpdateDownloadState.Error -> {
                            Text(
                                text = "Lỗi tải xuống: ${dlState.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        UpdateDownloadState.Idle -> Unit
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isDownloading,
                    onClick = { viewModel.startUpdateDownloadOrInstall() }
                ) {
                    Text(
                        when (dlState) {
                            is UpdateDownloadState.Downloading -> "Đang tải..."
                            is UpdateDownloadState.ReadyToInstall -> "Cài đặt ngay"
                            is UpdateDownloadState.Error -> "Thử lại"
                            UpdateDownloadState.Idle -> "Cập nhật ngay"
                        }
                    )
                }
            },
            dismissButton = {
                if (!isDownloading) {
                    TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
                        Text("Để sau")
                    }
                }
            }
        )
    }

    state.pendingFolderInspection?.let { inspection ->
        var selectedDocIds by remember(inspection.treeUri) {
            mutableStateOf(inspection.subfolders.map { it.docId }.toSet())
        }
        AlertDialog(
            onDismissRequest = { viewModel.dismissFolderInspection() },
            title = { Text("Chọn thư mục tải lên (${inspection.subfolders.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Thư mục \"${inspection.rootName}\" có ${inspection.subfolders.size} thư mục con. Chọn các thư mục để tạo thành từng Bảng riêng:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = {
                                selectedDocIds = if (selectedDocIds.size == inspection.subfolders.size) {
                                    emptySet()
                                } else {
                                    inspection.subfolders.map { it.docId }.toSet()
                                }
                            }
                        ) {
                            Text(
                                if (selectedDocIds.size == inspection.subfolders.size) "Bỏ chọn tất cả"
                                else "Chọn tất cả"
                            )
                        }
                        TextButton(
                            onClick = { viewModel.confirmImportMergedFolder(inspection.treeUri) }
                        ) {
                            Text("Gộp thành 1 Bảng")
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        items(inspection.subfolders, key = { it.docId }) { sub ->
                            val checked = sub.docId in selectedDocIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedDocIds = if (checked) {
                                            selectedDocIds - sub.docId
                                        } else {
                                            selectedDocIds + sub.docId
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedDocIds = if (isChecked) {
                                            selectedDocIds + sub.docId
                                        } else {
                                            selectedDocIds - sub.docId
                                        }
                                    }
                                )
                                Text(
                                    text = sub.name,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedDocIds.isNotEmpty(),
                    onClick = {
                        val chosen = inspection.subfolders.filter { it.docId in selectedDocIds }
                        viewModel.confirmImportSelectedSubfolders(inspection.treeUri, chosen)
                    }
                ) {
                    Text("Tạo ${selectedDocIds.size} Bảng")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissFolderInspection() }) {
                    Text("Hủy")
                }
            }
        )
    }
}
