package com.dayspace.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.notification.DailyReminderWorker
import com.dayspace.app.data.update.UpdateDownloadState
import com.dayspace.app.domain.model.AppThemeMode
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.domain.model.buildDailyStandupMarkdown
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.presentation.DaySpaceViewModel
import com.dayspace.app.presentation.IncomingSharePayload
import com.dayspace.app.presentation.components.PortalDestination
import com.dayspace.app.presentation.screens.CustomHomeSpaceDesignerDialog
import com.dayspace.app.ui.components.HomeGestureOverlay
import com.dayspace.app.ui.components.RecognizedHomeGesture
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
import com.dayspace.app.presentation.screens.PlanGoalEditorDialog
import com.dayspace.app.presentation.screens.PlansScreen
import com.dayspace.app.ui.components.AnimatedCounterText
import com.dayspace.app.ui.components.CelebrationConfettiOverlay
import com.dayspace.app.ui.components.LocalCelebrationOrigin
import com.dayspace.app.ui.components.DailyMissionType
import com.dayspace.app.ui.components.DailyNotificationSheet
import com.dayspace.app.ui.components.LocalReduceMotion
import com.dayspace.app.ui.components.OneDriveBottomNav
import com.dayspace.app.ui.components.OneDriveFloatingSearchAndFab
import com.dayspace.app.ui.components.OneDriveTopBar
import com.dayspace.app.ui.components.buildDailyNotificationMissions
import com.dayspace.app.ui.components.rememberHomeHeaderScrollState
import com.dayspace.app.ui.theme.DaySpaceTheme
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private val viewModel: DaySpaceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntentDeepLink(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.settings.themeMode) {
                AppThemeMode.DARK.name,
                AppThemeMode.MIDNIGHT_AURORA.name -> true
                AppThemeMode.LIGHT.name,
                AppThemeMode.WARM_PAPER.name -> false
                else -> isSystemInDarkTheme()
            }

            DaySpaceTheme(
                darkTheme = darkTheme,
                themeModeName = state.settings.themeMode
            ) {
                CompositionLocalProvider(LocalReduceMotion provides state.reduceMotion) {
                    DaySpaceRoot(
                        viewModel = viewModel,
                        state = state,
                        darkTheme = darkTheme
                    )
                }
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
        val openHomePage = intent?.getIntExtra(DailyReminderWorker.EXTRA_OPEN_HOME_PAGE, -1) ?: -1
        if (openHomePage in 1..3) {
            viewModel.setActiveHomePage(openHomePage)
        }
        val journalDate = intent?.getStringExtra(DailyReminderWorker.EXTRA_OPEN_JOURNAL_DATE)
        if (!journalDate.isNullOrBlank()) {
            viewModel.openJournalForDate(journalDate)
        }
        if (intent?.action == Intent.ACTION_SEND) {
            val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().trim()
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
            val mergedText = listOf(sharedSubject, sharedText).filter { it.isNotBlank() }.distinct().joinToString("\n")
            val sharedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (mergedText.isNotBlank() || sharedUri != null) {
                viewModel.setIncomingSharePayload(
                    IncomingSharePayload(text = mergedText, imageUri = sharedUri)
                )
            }
        }
    }
}

@Composable
private fun DaySpaceRoot(
    viewModel: DaySpaceViewModel,
    state: DaySpaceUiState,
    darkTheme: Boolean
) {
    val context = LocalContext.current
    val view = LocalView.current

    val showPinWhiteSplash = !state.isSettingsLoaded && state.hasPinLockHint
    val showPinOverlay = state.isSettingsLoaded && state.isPinLocked
    val useLightSystemBars = showPinWhiteSplash || showPinOverlay || !darkTheme

    LaunchedEffect(view, useLightSystemBars) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = useLightSystemBars
        controller.isAppearanceLightNavigationBars = useLightSystemBars
    }

    if (!state.isSettingsLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (state.hasPinLockHint) Color.White else MaterialTheme.colorScheme.background)
        )
        return
    }

    // Mount active tab underneath after Frame 1 of the PIN overlay so the lock screen appears instantaneously
    // and unlocking only runs a GPU fade-out without cold-composing the main screen on the last digit.
    var mainContentMounted by remember { mutableStateOf(!state.isPinLocked) }
    LaunchedEffect(state.isPinLocked) {
        if (!state.isPinLocked) {
            mainContentMounted = true
        } else if (!mainContentMounted) {
            withFrameNanos { }
            delay(80L)
            mainContentMounted = true
        }
    }

    // Stage offscreen pager warmup strictly after the 180ms unlock fade-out finishes.
    var pagerBeyondViewportCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.isPinLocked, mainContentMounted) {
        if (!state.isPinLocked && mainContentMounted && pagerBeyondViewportCount < 4) {
            delay(240L)
            withFrameNanos { }
            pagerBeyondViewportCount = 1
            delay(80L)
            withFrameNanos { }
            pagerBeyondViewportCount = 4
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (mainContentMounted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (state.isPinLocked) Modifier.clearAndSetSemantics {} else Modifier)
            ) {
                DaySpaceUnlockedContent(
                    viewModel = viewModel,
                    state = state,
                    pagerBeyondViewportCount = pagerBeyondViewportCount,
                    allowDialogs = !state.isPinLocked
                )
            }
        }

        AnimatedVisibility(
            visible = state.isPinLocked,
            enter = EnterTransition.None,
            exit = fadeOut(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)),
            modifier = Modifier.fillMaxSize()
        ) {
            BackHandler(enabled = state.isPinLocked) {
                (context as? Activity)?.moveTaskToBack(true)
            }
            OneDrivePinLockScreen(
                expectedPin = state.settings.pinCode,
                isEnglish = state.isEnglish,
                onUnlocked = { viewModel.unlockPin() }
            )
        }
    }
}

@Composable
private fun DaySpaceUnlockedContent(
    viewModel: DaySpaceViewModel,
    state: DaySpaceUiState,
    pagerBeyondViewportCount: Int,
    allowDialogs: Boolean
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val dialogScope = rememberCoroutineScope()
    val isUpdateDialogOpen by viewModel.isUpdateDialogOpen.collectAsStateWithLifecycle()

    // Request POST_NOTIFICATIONS on Android 13+ only once unlocked
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(allowDialogs) {
        if (allowDialogs && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    LaunchedEffect(state.feedbackMessage, allowDialogs) {
        val msg = state.feedbackMessage
        if (allowDialogs && !msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val activeJournalTarget = state.activeJournalTarget
    val hasOverlayScreen = activeJournalTarget != null || state.isSearchActive

    val portalController = remember { SpatialPortalController() }
    val density = LocalDensity.current
    val hazeState = rememberHazeState()
    val reduceMotion = LocalReduceMotion.current

    // Handle Back button within sub-folders or tabs; absorb during active world glide
    BackHandler(enabled = allowDialogs && !hasOverlayScreen && (portalController.isWorldGliding || state.openFolder != null || state.selectedTab != MainTab.HOME)) {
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
        .ifBlank { "CD" }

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
    var isHomeGesturePadOpen by remember { mutableStateOf(false) }
    var plansSubSection by remember { mutableIntStateOf(0) }
    var goalScopeFilter by remember { mutableStateOf("ALL") }
    var showGoalScopeQuickStrip by remember { mutableStateOf(false) }
    var showCustomSpaceDesigner by remember { mutableStateOf(false) }

    val todayDate = LocalDate.now()
    val todayKey = todayDate.toString()
    val todayStartMillis = remember(todayKey) {
        todayDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    val dailyMissions = remember(
        state.goals,
        state.journals,
        state.tasks,
        state.isEnglish,
        todayKey,
        todayStartMillis
    ) {
        buildDailyNotificationMissions(
            goals = state.goals,
            journals = state.journals,
            tasks = state.tasks,
            todayKey = todayKey,
            todayStartMillis = todayStartMillis,
            isEnglish = state.isEnglish
        )
    }
    val pendingNotificationCount = dailyMissions.count { !it.isCompleted }
    val allMissionsCompleted = dailyMissions.isNotEmpty() && pendingNotificationCount == 0
    var showNotificationSheet by remember { mutableStateOf(false) }
    var showQuickCreateGoalDialog by remember { mutableStateOf(false) }

    val mainTabs = MainTab.entries
    val mainPagerState = rememberPagerState(
        initialPage = state.selectedTab.ordinal,
        pageCount = { mainTabs.size }
    )
    val coroutineScope = rememberCoroutineScope()

    fun navigateToTab(tab: MainTab) {
        if (portalController.isWorldGliding) return
        val targetPage = tab.ordinal
        if (mainPagerState.currentPage != targetPage || abs(mainPagerState.currentPageOffsetFraction) > 0.01f) {
            coroutineScope.launch {
                mainPagerState.animateScrollToPage(
                    page = targetPage,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                )
            }
        }
        if (state.selectedTab != tab) {
            viewModel.selectTab(tab)
        }
    }

    // Programmatic external tab switches (portal, search, folder open, Back button)
    LaunchedEffect(state.selectedTab) {
        val targetPage = state.selectedTab.ordinal
        if (!mainPagerState.isScrollInProgress &&
            (mainPagerState.currentPage != targetPage || abs(mainPagerState.currentPageOffsetFraction) > 0.01f)
        ) {
            val spec = if (portalController.isWorldGliding) {
                tween<Float>(durationMillis = 440, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            } else {
                tween<Float>(durationMillis = 240, easing = FastOutSlowInEasing)
            }
            mainPagerState.animateScrollToPage(page = targetPage, animationSpec = spec)
        }
    }

    // Watchdog: when scroll finishes or is interrupted mid-page, always snap cleanly to integer page and sync VM
    LaunchedEffect(mainPagerState.isScrollInProgress) {
        if (!mainPagerState.isScrollInProgress) {
            if (abs(mainPagerState.currentPageOffsetFraction) > 0.01f) {
                mainPagerState.animateScrollToPage(
                    page = mainPagerState.currentPage,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
            }
            val settledTab = mainTabs[mainPagerState.currentPage]
            if (settledTab != state.selectedTab) {
                viewModel.selectTab(settledTab)
            }
        }
    }
    val displayTab by remember {
        derivedStateOf { mainTabs[mainPagerState.targetPage] }
    }
    // Normalize isPinLocked = false so HomeScreen/pages do not recompose when unlocking
    val pageUiState = remember(state) {
        state.copy(
            selectedTab = MainTab.HOME,
            isPinLocked = false
        )
    }
    val layoutDirection = LocalLayoutDirection.current
    val homeHeaderScrollState = rememberHomeHeaderScrollState()
    val headerHeightDp by remember(density) {
        derivedStateOf { with(density) { homeHeaderScrollState.headerHeightPx.toDp() } }
    }
    val homeTabWeight by remember {
        derivedStateOf {
            val pageFraction = mainPagerState.currentPage + mainPagerState.currentPageOffsetFraction
            (1f - pageFraction).coerceIn(0f, 1f)
        }
    }
    LaunchedEffect(mainPagerState.currentPage, mainPagerState.isScrollInProgress) {
        if (!mainPagerState.isScrollInProgress && mainPagerState.currentPage != MainTab.HOME.ordinal) {
            homeHeaderScrollState.resetVisible()
        }
    }

    var rootSizePx by remember { mutableStateOf(IntSize.Zero) }
    var celebrationOriginPx by remember { mutableStateOf<Offset?>(null) }
    var celebrationOriginTimeMs by remember { mutableLongStateOf(0L) }
    var lastTapInRootPx by remember { mutableStateOf<Offset?>(null) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }

    CompositionLocalProvider(
        LocalCelebrationOrigin provides { origin ->
            celebrationOriginPx = origin
            celebrationOriginTimeMs = System.currentTimeMillis()
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { rootSizePx = it }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val down = event.changes.firstOrNull { it.pressed }
                            if (down != null) {
                                lastTapInRootPx = down.position
                                lastTapTimeMs = System.currentTimeMillis()
                            }
                        }
                    }
                }
        ) {
            Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            val statusBarTopPadding = innerPadding.calculateTopPadding()
            val bottomInsetPadding = innerPadding.calculateBottomPadding()
            val startInsetPadding = innerPadding.calculateStartPadding(layoutDirection)
            val endInsetPadding = innerPadding.calculateEndPadding(layoutDirection)

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (!reduceMotion) Modifier.hazeSource(state = hazeState) else Modifier)
                        .padding(
                            top = statusBarTopPadding,
                            bottom = bottomInsetPadding,
                            start = startInsetPadding,
                            end = endInsetPadding
                        )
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
                    HorizontalPager(
                        state = mainPagerState,
                        beyondViewportPageCount = pagerBeyondViewportCount,
                        userScrollEnabled = !portalController.isLiftedOrFlying && !blockMainTabSwipe,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val currentTab = mainTabs[page]
                        when (currentTab) {
                            MainTab.HOME -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationY = homeHeaderScrollState.contentTranslationY(homeTabWeight)
                                    }
                            ) {
                                HomeScreen(
                                    state = pageUiState,
                                    onOpenJournalToday = { viewModel.openNewJournal(LocalDate.now().toString()) },
                                    onOpenJournal = { viewModel.openExistingJournal(it) },
                                    onDeleteJournal = { viewModel.deleteJournal(it) },
                                    onSaveFeedPost = { viewModel.saveFeedPost(it) },
                                    onDeleteFeedPost = { viewModel.deleteFeedPost(it) },
                                    onImportRawImage = { uri -> viewModel.importRawImagePath(uri) },
                                    onImportCroppedRawImage = { uri, spec -> viewModel.importRawImagePath(uri, spec) },
                                    onCropSavedRawImage = { path, spec -> viewModel.cropExistingRawImage(path, spec) },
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
                                    onDeleteHabit = { viewModel.deleteHabit(it) },
                                    onDeleteExpense = { viewModel.deleteExpense(it) },
                                    onOpenFolder = { viewModel.openFolder(it) },
                                    onSelectTab = { viewModel.selectTab(it) },
                                    onOpenCreateSheet = { viewModel.setCreateSheetOpen(true) },
                                    onToggleHabitToday = { id, d, done -> viewModel.toggleHabitToday(id, d, done) },
                                    onHideFeedCard = { viewModel.hideHomeFeedCard(it) },
                                    onSwitchHomePage = { viewModel.setActiveHomePage(it) },
                                    onDeleteCustomHomeSpace = { viewModel.deleteCustomHomeSpace(it) },
                                    portalController = portalController,
                                    onPortalNavigate = { dest ->
                                        when (dest) {
                                            is PortalDestination.FilesFolder -> viewModel.openFolder(dest.folder)
                                            else -> viewModel.selectTab(dest.targetTab)
                                        }
                                    },
                                    headerScrollState = homeHeaderScrollState
                                )
                            }

                            MainTab.FILES -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = headerHeightDp)
                            ) {
                                FilesScreen(
                                    state = pageUiState,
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
                                    onDeleteExpense = { viewModel.deleteExpense(it) },
                                    onStartFocusTask = { task -> viewModel.startFocusSession(task, 25, false) },
                                    onOpenSearch = { viewModel.setSearchActive(true) },
                                    onCopyDailyStandup = {
                                        val md = buildDailyStandupMarkdown(
                                            dateKey = LocalDate.now().toString(),
                                            tasks = state.tasks,
                                            journals = state.journals,
                                            isEnglish = state.isEnglish
                                        )
                                        clipboard.setText(AnnotatedString(md))
                                        dialogScope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (state.isEnglish) "Daily Standup copied (Markdown)" else "Đã sao chép Daily Standup (Markdown)"
                                            )
                                        }
                                    }
                                )
                            }

                            MainTab.PLANS -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = headerHeightDp)
                            ) {
                                PlansScreen(
                                    state = pageUiState,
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
                                        if (!mainPagerState.isScrollInProgress) {
                                            val next = (mainTabs.indexOf(MainTab.PLANS) + delta).coerceIn(0, mainTabs.lastIndex)
                                            viewModel.selectTab(mainTabs[next])
                                        }
                                    },
                                    onStartFocusSession = { task, mins, stopwatch ->
                                        viewModel.startFocusSession(task, mins, stopwatch)
                                    },
                                    portalFocusTarget = portalController.activeFocusDestination,
                                    highlightedPortalTarget = portalController.highlightedDestination,
                                    onReportTargetRect = { dest, rect -> portalController.reportDestinationRect(dest, rect) },
                                    goalScopeFilter = goalScopeFilter,
                                    onPlansSectionChanged = {
                                        plansSubSection = it
                                        if (it != 1) showGoalScopeQuickStrip = false
                                    }
                                )
                            }

                            MainTab.PHOTOS -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = headerHeightDp)
                            ) {
                                PhotosScreen(
                                    state = pageUiState,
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
                            }

                            MainTab.ME -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = headerHeightDp)
                            ) {
                                MeScreen(
                                    state = pageUiState,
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
                                    onCheckUpdate = { viewModel.checkForAppUpdate(manual = true) },
                                    onUpdatePinCode = { viewModel.updatePinCode(it) },
                                    onExportMarkdownVault = { uri -> viewModel.exportMarkdownVaultToZip(uri) },
                                    onToggleReduceMotion = { enabled -> viewModel.setReduceMotion(enabled) }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = displayTab == MainTab.PLANS && plansSubSection == 1 && showGoalScopeQuickStrip && !portalController.isLiftedOrFlying,
                        enter = slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(180)),
                        exit = slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(140)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 82.dp, bottom = 18.dp, start = 16.dp)
                    ) {
                        val scopeItems = buildList {
                            add("ALL" to (if (state.isEnglish) "All" else "Tất cả"))
                            com.dayspace.app.domain.model.GoalScope.entries.forEach { s ->
                                add(s.name to (if (state.isEnglish) s.labelEn else s.labelVi))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 6.dp,
                            modifier = Modifier.border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(24.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                scopeItems.forEach { (key, label) ->
                                    val selected = goalScopeFilter == key
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                goalScopeFilter = key
                                                showGoalScopeQuickStrip = false
                                            }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else DaySpaceTheme.colors.textSecondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = displayTab != MainTab.ME && !portalController.isLiftedOrFlying,
                        enter = slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(180)),
                        exit = slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(140)),
                        modifier = Modifier.align(Alignment.BottomEnd)
                    ) {
                        OneDriveFloatingSearchAndFab(
                            searchPlaceholder = when {
                                displayTab == MainTab.PHOTOS && !state.isEnglish -> "Tìm kiếm ảnh của bạn"
                                state.isEnglish -> "Search Continental DM"
                                else -> "Tìm kiếm trong Continental DM"
                            },
                            onSearchClick = { viewModel.setSearchActive(true) },
                            onFabClick = {
                                showGoalScopeQuickStrip = false
                                viewModel.setCreateSheetOpen(true)
                            },
                            onFabSwipeLeft = when {
                                displayTab == MainTab.HOME -> { { isHomeGesturePadOpen = true } }
                                displayTab == MainTab.PLANS && plansSubSection == 1 -> { { showGoalScopeQuickStrip = !showGoalScopeQuickStrip } }
                                else -> null
                            },
                            isCreateOpen = state.isCreateSheetOpen
                        )
                    }
                }

                // Header + Tab Navigation overlay clipped cleanly below the system status bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = statusBarTopPadding,
                            start = startInsetPadding,
                            end = endInsetPadding
                        )
                        .clipToBounds()
                        .graphicsLayer {
                            val manualShift = if (portalController.phase == SpatialPortalPhase.LIFTED && !portalController.isCancelZone) {
                                -maxChromeScrubPx * portalController.manualScrubProgress
                            } else 0f
                            translationX = chromeParallaxState.value + manualShift
                            alpha = chromeAlphaState.value
                        }
                ) {
                    val headerBg = MaterialTheme.colorScheme.background
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { size ->
                                if (size.height > 0) {
                                    homeHeaderScrollState.updateHeaderHeightPx(size.height.toFloat())
                                }
                            }
                            .graphicsLayer {
                                translationY = homeHeaderScrollState.headerTranslationY(homeTabWeight)
                            }
                            .then(
                                if (!reduceMotion) {
                                    Modifier.hazeEffect(
                                        state = hazeState,
                                        style = HazeStyle(
                                            backgroundColor = headerBg,
                                            tint = HazeTint(headerBg.copy(alpha = 0.84f)),
                                            blurRadius = 18.dp
                                        )
                                    )
                                } else {
                                    Modifier.background(headerBg)
                                }
                            )
                    ) {
                        OneDriveTopBar(
                            userInitials = initials,
                            avatarPath = state.settings.avatarPath,
                            selectedTab = displayTab,
                            isEnglish = state.isEnglish,
                            onAvatarClick = { navigateToTab(MainTab.ME) },
                            onAvatarHoldActivate = { isHomeGesturePadOpen = true },
                            enableAvatarTripleTap = displayTab == MainTab.HOME && state.activeHomePage != 1,
                            onAvatarTripleTap = { viewModel.setActiveHomePage(1) },
                            onQuickSwitchTab = { navigateToTab(it) },
                            onNotificationClick = { showNotificationSheet = true },
                            pendingNotificationCount = pendingNotificationCount,
                            allMissionsCompleted = allMissionsCompleted,
                            updateDownloadState = state.updateDownloadState,
                            includeStatusBarPadding = false,
                            containerColor = if (reduceMotion) headerBg else Color.Transparent,
                            modifier = Modifier.testTag("home_top_header")
                        )
                        OneDriveBottomNav(
                            selectedTab = displayTab,
                            isEnglish = state.isEnglish,
                            selectedTabFractionProvider = {
                                mainPagerState.currentPage + mainPagerState.currentPageOffsetFraction
                            },
                            onSelectTab = { navigateToTab(it) },
                            containerColor = if (reduceMotion) MaterialTheme.colorScheme.surface else Color.Transparent
                        )
                    }
                }

                // Pinned status bar background so the sliding header never overlaps status bar icons
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(statusBarTopPadding)
                        .background(MaterialTheme.colorScheme.background)
                )

                state.focusSession?.let { focus ->
                    val displaySeconds = if (focus.isStopwatch) focus.elapsedSeconds else focus.remainingSeconds
                    val mm = displaySeconds / 60
                    val ss = displaySeconds % 60
                    val pillShape = RoundedCornerShape(24.dp)
                    val containerTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (reduceMotion) 1f else 0.78f)
                    Surface(
                        shape = pillShape,
                        color = if (reduceMotion) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, bottom = bottomInsetPadding + 20.dp)
                            .clip(pillShape)
                            .then(
                                if (!reduceMotion) {
                                    Modifier.hazeEffect(
                                        state = hazeState,
                                        style = HazeStyle(
                                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                            tint = HazeTint(containerTint),
                                            blurRadius = 18.dp
                                        )
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.padding(end = 4.dp)) {
                                AnimatedCounterText(
                                    value = "%02d:%02d".format(mm, ss),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = focus.taskTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 120.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.toggleFocusPause() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = if (focus.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (focus.isRunning) "Pause" else "Resume",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.stopFocusSession(saveProgress = true) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stop,
                                    contentDescription = "Stop",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        SpatialPortalOverlay(
            controller = portalController,
            isEnglish = state.isEnglish
        )

        if (isHomeGesturePadOpen) {
            BackHandler(enabled = allowDialogs) { isHomeGesturePadOpen = false }
            HomeGestureOverlay(
                enabledCustomLetters = state.customSpaces.map { it.gestureLetter }.toSet(),
                onGestureRecognized = { gesture ->
                    when (gesture) {
                        RecognizedHomeGesture.CIRCLE_O -> viewModel.setActiveHomePage(2)
                        RecognizedHomeGesture.CROSS_X -> viewModel.setActiveHomePage(3)
                        RecognizedHomeGesture.LETTER_L -> showCustomSpaceDesigner = true
                        RecognizedHomeGesture.NONE -> Unit
                        else -> {
                            val letter = gesture.toCustomLetter()
                            val target = state.customSpaces.find { it.gestureLetter == letter }
                            if (target != null) {
                                viewModel.setActiveHomePage(target.spaceId)
                            }
                        }
                    }
                },
                onDismiss = { isHomeGesturePadOpen = false }
            )
        }

        if (showCustomSpaceDesigner) {
            CustomHomeSpaceDesignerDialog(
                usedLetters = state.customSpaces.map { it.gestureLetter }.toSet(),
                isEnglish = state.isEnglish,
                onDismiss = { showCustomSpaceDesigner = false },
                onCreate = { name, purpose, letter ->
                    showCustomSpaceDesigner = false
                    viewModel.createCustomHomeSpace(name, purpose, letter)
                }
            )
        }

        AnimatedVisibility(
            visible = state.isSearchActive && activeJournalTarget == null,
            enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(190)) + scaleIn(tween(210, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = if (reduceMotion) fadeOut(tween(1)) else fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.97f),
            modifier = Modifier.fillMaxSize()
        ) {
            BackHandler(enabled = allowDialogs && state.isSearchActive && activeJournalTarget == null) {
                viewModel.setSearchActive(false)
            }
            GlobalSearchOverlay(
                state = state,
                onQueryChange = { viewModel.updateSearchQuery(it) },
                onClose = { viewModel.setSearchActive(false) },
                onOpenJournal = { viewModel.openExistingJournal(it) },
                onOpenFolder = { viewModel.openFolder(it) },
                onSelectTab = { viewModel.selectTab(it) },
                onToggleTaskDone = { viewModel.toggleTaskDone(it) },
                onSaveTask = { viewModel.saveTask(it) },
                onSaveGoal = { viewModel.saveGoal(it) },
                onSaveNote = { viewModel.saveNote(it) },
                onSaveExpense = { viewModel.saveExpense(it) }
            )
        }

        AnimatedVisibility(
            visible = activeJournalTarget != null,
            enter = if (reduceMotion) EnterTransition.None else slideInVertically(tween(230, easing = FastOutSlowInEasing)) { it / 10 } + fadeIn(tween(190)),
            exit = if (reduceMotion) fadeOut(tween(1)) else slideOutVertically(tween(170, easing = FastOutSlowInEasing)) { it / 10 } + fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            activeJournalTarget?.let { target ->
                BackHandler(enabled = allowDialogs) { viewModel.openJournalForDate(null) }
                DailyJournalScreen(
                    initialTarget = target,
                    allJournals = state.journals,
                    state = state,
                    onSaveJournal = { j, toast -> viewModel.saveJournalSuspending(j, toast) },
                    onFlushSaveJournal = { viewModel.saveJournal(it, false) },
                    onDeleteJournal = { viewModel.deleteJournal(it) },
                    onImportImage = { uri -> viewModel.importRawImagePath(uri) },
                    onBack = { viewModel.openJournalForDate(null) }
                )
            }
        }

        val nowMs = System.currentTimeMillis()
        val effectiveOriginPx = when {
            celebrationOriginPx != null && (nowMs - celebrationOriginTimeMs) <= 2000L -> celebrationOriginPx
            lastTapInRootPx != null && (nowMs - lastTapTimeMs) <= 2000L -> lastTapInRootPx
            else -> null
        }
        val originFraction = effectiveOriginPx?.let { pt ->
            if (rootSizePx.width > 0 && rootSizePx.height > 0) {
                Pair(
                    (pt.x / rootSizePx.width).coerceIn(0.05f, 0.95f),
                    (pt.y / rootSizePx.height).coerceIn(0.05f, 0.95f)
                )
            } else null
        }
        CelebrationConfettiOverlay(
            triggerCount = state.celebrationCounter,
            originFraction = originFraction,
            modifier = Modifier.fillMaxSize()
        )
    }
    }

    if (allowDialogs && state.isCreateSheetOpen) {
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
            onImportImage = { uri, title, desc, tags, colId, cropSpec ->
                viewModel.importImage(uri, title, desc, tags, colId, cropSpec)
            },
            onImportMultipleImages = { uris, colId ->
                viewModel.importMultipleImages(uris, colId)
            },
            onImportFolderAsBoard = { treeUri ->
                viewModel.importFolderAsBoard(treeUri)
            },
            onImportCroppedRawImage = { uri, cropSpec -> viewModel.importRawImagePath(uri, cropSpec) },
            onCropSavedRawImage = { path, cropSpec -> viewModel.cropExistingRawImage(path, cropSpec) }
        )
    }

    if (allowDialogs && showNotificationSheet) {
        DailyNotificationSheet(
            missions = dailyMissions,
            isEnglish = state.isEnglish,
            onDismiss = { showNotificationSheet = false },
            onMissionClick = { missionType ->
                when (missionType) {
                    DailyMissionType.GOAL_TODAY -> showQuickCreateGoalDialog = true
                    DailyMissionType.JOURNAL_TODAY -> viewModel.openNewJournal(LocalDate.now().toString())
                    DailyMissionType.TASKS_TODAY -> viewModel.openFolder(UtilityFolderType.TASKS)
                }
            },
            availableUpdate = state.availableUpdate,
            updateDownloadState = state.updateDownloadState,
            onInstallUpdateClick = { viewModel.startUpdateDownloadOrInstall() }
        )
    }

    if (allowDialogs && showQuickCreateGoalDialog) {
        PlanGoalEditorDialog(
            initialGoal = GoalEntity(title = "", scope = GoalScope.DAILY.name),
            isEnglish = state.isEnglish,
            onDismiss = { showQuickCreateGoalDialog = false },
            onSave = { goal ->
                viewModel.saveGoal(goal.copy(id = 0L))
                showQuickCreateGoalDialog = false
            }
        )
    }

    if (allowDialogs && isUpdateDialogOpen) {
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
    }

    if (allowDialogs) {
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

    if (allowDialogs) {
        state.pendingSharePayload?.let { payload ->
            var shareText by remember(payload) { mutableStateOf(payload.text) }
            var shareTitle by remember(payload) {
                val firstLine = payload.text.lines().firstOrNull { it.isNotBlank() }?.take(60).orEmpty()
                mutableStateOf(firstLine.ifBlank { if (state.isEnglish) "Shared item" else "Nội dung đã chia sẻ" })
            }
            AlertDialog(
                onDismissRequest = { viewModel.clearIncomingSharePayload() },
                title = { Text(if (state.isEnglish) "Save to Continental DM" else "Lưu nhanh vào Continental DM") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = shareTitle,
                            onValueChange = { shareTitle = it },
                            label = { Text(if (state.isEnglish) "Title (for Note/Snippet)" else "Tiêu đề (cho Ghi chú/Snippet)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = shareText,
                            onValueChange = { shareText = it },
                            label = { Text(if (state.isEnglish) "Content / URL" else "Nội dung / Đường link") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (payload.imageUri != null) {
                            Text(
                                text = if (state.isEnglish) "Includes shared image attachment" else "Kèm 1 ảnh được chia sẻ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = {
                                viewModel.saveNote(
                                    NoteEntity(
                                        title = shareTitle.trim().ifBlank { "Snippet" },
                                        content = shareText.trim(),
                                        noteType = "SNIPPET",
                                        folderName = "Code Snippets",
                                        tags = "#shared"
                                    )
                                )
                                viewModel.clearIncomingSharePayload()
                            }
                        ) { Text("Snippet") }
                        TextButton(
                            onClick = {
                                viewModel.saveNote(
                                    NoteEntity(
                                        title = shareTitle.trim().ifBlank { "Ghi chú" },
                                        content = shareText.trim(),
                                        noteType = "NOTE",
                                        folderName = "Ghi chú",
                                        tags = "#shared"
                                    )
                                )
                                viewModel.clearIncomingSharePayload()
                            }
                        ) { Text(if (state.isEnglish) "Note" else "Ghi chú") }
                        Button(
                            onClick = {
                                val capturedText = shareText.trim()
                                val capturedUri = payload.imageUri
                                viewModel.clearIncomingSharePayload()
                                dialogScope.launch {
                                    val savedPath = capturedUri?.let { viewModel.importRawImagePath(it) }.orEmpty()
                                    viewModel.saveFeedPost(
                                        FeedPostEntity(
                                            content = capturedText,
                                            imagePaths = savedPath
                                        )
                                    )
                                }
                            }
                        ) { Text(if (state.isEnglish) "Post" else "Đăng tin") }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.clearIncomingSharePayload() }) {
                        Text(if (state.isEnglish) "Cancel" else "Hủy")
                    }
                }
            )
        }
    }
}
