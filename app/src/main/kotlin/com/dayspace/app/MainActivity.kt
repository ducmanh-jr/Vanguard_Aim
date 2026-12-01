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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayspace.app.data.notification.DailyReminderWorker
import com.dayspace.app.domain.model.AppThemeMode
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.presentation.DaySpaceViewModel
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
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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

    val activeJournalDate = state.activeJournalDateKey
    if (activeJournalDate != null) {
        BackHandler { viewModel.openJournalForDate(null) }
        DailyJournalScreen(
            initialDateKey = activeJournalDate,
            allJournals = state.journals,
            onSaveJournal = { j, toast -> viewModel.saveJournal(j, toast) },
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
            onOpenJournalDate = { viewModel.openJournalForDate(it) },
            onOpenFolder = { viewModel.openFolder(it) },
            onSelectTab = { viewModel.selectTab(it) }
        )
        return
    }

    // Handle Back button within sub-folders or tabs
    BackHandler(enabled = state.openFolder != null || state.selectedTab != MainTab.HOME) {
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

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                OneDriveTopBar(
                    userInitials = initials,
                    avatarPath = state.settings.avatarPath,
                    selectedTab = state.selectedTab,
                    isEnglish = state.isEnglish,
                    onAvatarClick = { viewModel.selectTab(MainTab.ME) },
                    onQuickSwitchTab = { viewModel.selectTab(it) },
                    onNotificationClick = { viewModel.openJournalForDate(LocalDate.now().toString()) },
                    hasUnreadNotification = state.journals.none { it.dateKey == LocalDate.now().toString() }
                )
                OneDriveBottomNav(
                    selectedTab = state.selectedTab,
                    isEnglish = state.isEnglish,
                    onSelectTab = { viewModel.selectTab(it) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = state.selectedTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
                },
                label = "mainTabTransition"
            ) { currentTab ->
                when (currentTab) {
                    MainTab.HOME -> HomeScreen(
                        state = state,
                        onOpenJournalToday = { viewModel.openJournalForDate(LocalDate.now().toString()) },
                        onToggleTaskDone = { viewModel.toggleTaskDone(it) },
                        onTaskMoreClick = { viewModel.openFolder(com.dayspace.app.domain.model.UtilityFolderType.TASKS) },
                        onOpenFolder = { viewModel.openFolder(it) },
                        onSelectTab = { viewModel.selectTab(it) },
                        onOpenCreateSheet = { viewModel.setCreateSheetOpen(true) },
                        onToggleHabitToday = { id, d, done -> viewModel.toggleHabitToday(id, d, done) }
                    )

                    MainTab.FILES -> FilesScreen(
                        state = state,
                        onOpenFolder = { viewModel.openFolder(it) },
                        onOpenJournalToday = { viewModel.openJournalForDate(LocalDate.now().toString()) },
                        onOpenJournalDate = { viewModel.openJournalForDate(it) },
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
                        onOpenFolder = { viewModel.openFolder(it) }
                    )

                    MainTab.PHOTOS -> PhotosScreen(
                        state = state,
                        onAddPhotoClick = { viewModel.setCreateSheetOpen(true) },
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
                        onClearAllData = { viewModel.clearAllPersonalData() }
                    )
                }
            }

            if (state.selectedTab != MainTab.ME) {
                OneDriveFloatingSearchAndFab(
                    searchPlaceholder = when {
                        state.selectedTab == MainTab.PHOTOS && !state.isEnglish -> "Tìm kiếm ảnh của bạn"
                        state.isEnglish -> "Search DaySpace"
                        else -> "Tìm kiếm trong DaySpace"
                    },
                    onSearchClick = { viewModel.setSearchActive(true) },
                    onFabClick = { viewModel.setCreateSheetOpen(true) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    if (state.isCreateSheetOpen) {
        OneDriveCreateFabSheet(
            state = state,
            onDismiss = { viewModel.setCreateSheetOpen(false) },
            onOpenJournalToday = { viewModel.openJournalForDate(LocalDate.now().toString()) },
            onSaveTask = { viewModel.saveTask(it) },
            onSaveGoal = { viewModel.saveGoal(it) },
            onSaveHabit = { viewModel.saveHabit(it) },
            onSaveEvent = { viewModel.saveEvent(it) },
            onSaveNote = { viewModel.saveNote(it) },
            onSaveExpense = { viewModel.saveExpense(it) },
            onImportImage = { uri, title, desc, tags, colId ->
                viewModel.importImage(uri, title, desc, tags, colId)
            }
        )
    }
}
