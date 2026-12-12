package com.dayspace.app.presentation

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dayspace.app.data.database.AppSettingsEntity
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.CollectionEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.data.notification.DailyNotificationManager
import com.dayspace.app.data.repository.DaySpaceRepository
import com.dayspace.app.data.storage.ImageCropSpec
import com.dayspace.app.data.update.AppUpdateInfo
import com.dayspace.app.data.update.AppUpdateManager
import com.dayspace.app.data.update.UpdateCheckResult
import com.dayspace.app.data.update.UpdateDownloadState
import com.dayspace.app.domain.model.AppLanguage
import com.dayspace.app.domain.model.AppThemeMode
import com.dayspace.app.domain.model.CustomGestureLetter
import com.dayspace.app.domain.model.CustomHomeSpace
import com.dayspace.app.domain.model.CustomHomeSpaceCodec
import com.dayspace.app.domain.model.CustomSpacePurpose
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.UtilityFolderType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

internal fun normalizePinInput(raw: String): String = raw.filter { it.isDigit() }.take(6)

internal fun isValidSavedPin(pin: String): Boolean = pin.length == 6 && pin.all { it.isDigit() }

sealed interface JournalEditorTarget {
    val dateKey: String
    data class NewForDate(override val dateKey: String) : JournalEditorTarget
    data class Existing(val journalId: Long, override val dateKey: String) : JournalEditorTarget
}

@Immutable
data class IncomingSharePayload(
    val text: String = "",
    val imageUri: Uri? = null
)

@Immutable
data class FocusSessionState(
    val taskId: Long? = null,
    val taskTitle: String = "",
    val targetSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isStopwatch: Boolean = false
) {
    val remainingSeconds: Int
        get() = (targetSeconds - elapsedSeconds).coerceAtLeast(0)
}

@Immutable
data class DaySpaceUiState(
    val selectedTab: MainTab = MainTab.HOME,
    val openFolder: UtilityFolderType? = null,
    val activeJournalTarget: JournalEditorTarget? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val isCreateSheetOpen: Boolean = false,
    val isAccountSheetOpen: Boolean = false,
    val isPinLocked: Boolean = false,
    val isSettingsLoaded: Boolean = false,
    val hasPinLockHint: Boolean = false,
    val tasks: List<TaskEntity> = emptyList(),
    val journals: List<DailyJournalEntity> = emptyList(),
    val feedPosts: List<FeedPostEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitRecords: List<HabitRecordEntity> = emptyList(),
    val calendarEvents: List<CalendarEventEntity> = emptyList(),
    val collections: List<CollectionEntity> = emptyList(),
    val collectionImages: List<CollectionImageEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val trashedNotes: List<NoteEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val storageBytes: Long = 0L,
    val feedbackMessage: String? = null,
    val availableUpdate: AppUpdateInfo? = null,
    val updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    val photoGridColumns: Int = 2,
    val plansCalendarMonthView: Boolean = false,
    val pendingFolderInspection: DaySpaceRepository.FolderInspectionResult? = null,
    val hiddenHomeFeedKeys: Set<String> = emptySet(),
    val pendingSharePayload: IncomingSharePayload? = null,
    val focusSession: FocusSessionState? = null,
    val reduceMotion: Boolean = false,
    val celebrationCounter: Int = 0,
    val activeHomePage: Int = 1,
    val customSpaces: List<CustomHomeSpace> = emptyList()
) {
    val isEnglish: Boolean get() = settings.language == AppLanguage.EN.code
}

class DaySpaceViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = DaySpaceRepository(application)
    private val uiPrefs = application.getSharedPreferences("dayspace_ui_prefs", Context.MODE_PRIVATE)
    private val initialHasPinLockHint = uiPrefs.getBoolean("has_pin_lock", false)

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    private val _openFolder = MutableStateFlow<UtilityFolderType?>(null)
    private val _activeJournalTarget = MutableStateFlow<JournalEditorTarget?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _isSearchActive = MutableStateFlow(false)
    private val _isCreateSheetOpen = MutableStateFlow(false)
    private val _isAccountSheetOpen = MutableStateFlow(false)
    private val _isPinUnlocked = MutableStateFlow(false)
    private val _isSettingsLoaded = MutableStateFlow(false)
    private val _feedbackMessage = MutableStateFlow<String?>(null)
    private val _storageBytes = MutableStateFlow(0L)
    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    private val _updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    private val _isUpdateDialogOpen = MutableStateFlow(false)
    val isUpdateDialogOpen: kotlinx.coroutines.flow.StateFlow<Boolean> = _isUpdateDialogOpen
    private val _photoGridColumns = MutableStateFlow(uiPrefs.getInt("photo_grid_columns", 2).coerceIn(2, 4))
    private val _plansCalendarMonthView = MutableStateFlow(uiPrefs.getBoolean("plans_calendar_month_view", false))
    private val _pendingFolderInspection = MutableStateFlow<DaySpaceRepository.FolderInspectionResult?>(null)
    private val _hiddenHomeFeedKeys = MutableStateFlow(
        uiPrefs.getStringSet("hidden_home_feed_keys", emptySet())?.toSet() ?: emptySet()
    )
    private val _pendingSharePayload = MutableStateFlow<IncomingSharePayload?>(null)
    private val _focusSession = MutableStateFlow<FocusSessionState?>(null)
    private val _reduceMotion = MutableStateFlow(uiPrefs.getBoolean("reduce_motion", false))
    private val _celebrationCounter = MutableStateFlow(0)
    private val _activeHomePage = MutableStateFlow(1)
    private val _customSpaces = MutableStateFlow(
        CustomHomeSpaceCodec.decode(uiPrefs.getString("custom_home_spaces_json", null))
    )
    private var focusTickerJob: Job? = null
    private var focusSegmentStartElapsedMs: Long = 0L
    private var focusAccumulatedBeforeSegmentSec: Int = 0
    private var lastUpdateCheckMillis = 0L

    init {
        viewModelScope.launch {
            runCatching {
                val currentSettings = repo.getSettingsOnce()
                val hasPin = isValidSavedPin(currentSettings.pinCode)
                uiPrefs.edit().putBoolean("has_pin_lock", hasPin).apply()
                if (!hasPin) {
                    _isPinUnlocked.value = true
                }
                _isSettingsLoaded.value = true
                DailyNotificationManager.scheduleAll(getApplication(), currentSettings)
                repo.completeExpiredDailyItems()
                repo.seedHomeSpacesIfNeeded()
                repo.cleanupOrphanedStorage()
                _storageBytes.value = repo.getImageStorageBytes()
            }.onFailure {
                _isSettingsLoaded.value = true
            }
        }
        checkForAppUpdate(manual = false)
    }

    private val coreDataFlow = combine(
        combine(repo.tasks, repo.journals, repo.feedPosts) { t, j, p -> Triple(t, j, p) },
        repo.goals,
        repo.habits,
        repo.habitRecords
    ) { (tasks, journals, feedPosts), goals, habits, records ->
        CoreData(tasks, journals, feedPosts, goals, habits, records)
    }

    private val secondaryDataFlow = combine(
        repo.calendarEvents,
        repo.collections,
        repo.collectionImages,
        repo.notes,
        repo.trashedNotes
    ) { events, collections, images, notes, trashed ->
        SecondaryData(events, collections, images, notes, trashed)
    }

    private val uiFlagsFlow = combine(
        _selectedTab,
        _openFolder,
        _activeJournalTarget,
        _searchQuery,
        combine(
            _isSearchActive,
            _pendingSharePayload,
            _focusSession,
            _reduceMotion,
            combine(_celebrationCounter, _activeHomePage, _customSpaces) { c, page, spaces -> Triple(c, page, spaces) }
        ) { searchActive, sharePayload, focus, reduceMotion, (celebrationCounter, activeHomePage, customSpaces) ->
            UiExtraFlags(searchActive, sharePayload, focus, reduceMotion, celebrationCounter, activeHomePage, customSpaces)
        }
    ) { tab, folder, journalTarget, query, extra ->
        UiFlags(
            tab = tab,
            folder = folder,
            journalTarget = journalTarget,
            query = query,
            searchActive = extra.searchActive,
            pendingSharePayload = extra.pendingSharePayload,
            focusSession = extra.focusSession,
            reduceMotion = extra.reduceMotion,
            celebrationCounter = extra.celebrationCounter,
            activeHomePage = extra.activeHomePage,
            customSpaces = extra.customSpaces
        )
    }

    private val modalFlagsFlow = combine(
        _isCreateSheetOpen,
        _isAccountSheetOpen,
        _isPinUnlocked,
        _isSettingsLoaded,
        combine(
            _feedbackMessage,
            _storageBytes,
            _availableUpdate,
            _updateDownloadState,
            combine(
                _photoGridColumns,
                _plansCalendarMonthView,
                _pendingFolderInspection,
                _hiddenHomeFeedKeys
            ) { cols, monthView, folder, hidden ->
                QuadFlags(cols, monthView, folder, hidden)
            }
        ) { f, s, u, d, quad ->
            ExtraFlags(f, s, u, d, quad.photoGridColumns, quad.plansCalendarMonthView, quad.pendingFolderInspection, quad.hiddenHomeFeedKeys)
        }
    ) { createOpen, accountOpen, pinUnlocked, settingsLoaded, extra ->
        ModalFlags(
            createOpen,
            accountOpen,
            pinUnlocked,
            settingsLoaded,
            extra.feedback,
            extra.storage,
            extra.update,
            extra.downloadState,
            extra.photoGridColumns,
            extra.plansCalendarMonthView,
            extra.pendingFolderInspection,
            extra.hiddenHomeFeedKeys
        )
    }

    val uiState: StateFlow<DaySpaceUiState> = combine(
        coreDataFlow,
        secondaryDataFlow,
        repo.expenses,
        repo.settings,
        combine(uiFlagsFlow, modalFlagsFlow) { u, m -> u to m }
    ) { core, sec, expenses, settings, (ui, modal) ->
        DaySpaceUiState(
            selectedTab = ui.tab,
            openFolder = ui.folder,
            activeJournalTarget = ui.journalTarget,
            searchQuery = ui.query,
            isSearchActive = ui.searchActive,
            isCreateSheetOpen = modal.createOpen,
            isAccountSheetOpen = modal.accountOpen,
            isPinLocked = modal.settingsLoaded && isValidSavedPin(settings.pinCode) && !modal.pinUnlocked,
            isSettingsLoaded = modal.settingsLoaded,
            hasPinLockHint = if (modal.settingsLoaded) isValidSavedPin(settings.pinCode) else initialHasPinLockHint,
            tasks = core.tasks,
            journals = core.journals,
            feedPosts = core.feedPosts,
            goals = core.goals,
            habits = core.habits,
            habitRecords = core.records,
            calendarEvents = sec.events,
            collections = sec.collections,
            collectionImages = sec.images,
            notes = sec.notes,
            trashedNotes = sec.trashed,
            expenses = expenses,
            settings = settings,
            storageBytes = modal.storage,
            feedbackMessage = modal.feedback,
            availableUpdate = modal.availableUpdate,
            updateDownloadState = modal.updateDownloadState,
            photoGridColumns = modal.photoGridColumns,
            plansCalendarMonthView = modal.plansCalendarMonthView,
            pendingFolderInspection = modal.pendingFolderInspection,
            hiddenHomeFeedKeys = modal.hiddenHomeFeedKeys,
            pendingSharePayload = ui.pendingSharePayload,
            focusSession = ui.focusSession,
            reduceMotion = ui.reduceMotion,
            celebrationCounter = ui.celebrationCounter,
            activeHomePage = ui.activeHomePage,
            customSpaces = ui.customSpaces
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        DaySpaceUiState(hasPinLockHint = initialHasPinLockHint)
    )

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        if (tab != MainTab.FILES) _openFolder.value = null
    }

    fun openFolder(folder: UtilityFolderType?) {
        _selectedTab.value = MainTab.FILES
        _openFolder.value = folder
    }

    fun hideHomeFeedCard(key: String) {
        val updated = _hiddenHomeFeedKeys.value + key
        _hiddenHomeFeedKeys.value = updated
        // Pass a fresh copy because Android SharedPreferences mutates/caches returned StringSet instances.
        uiPrefs.edit().putStringSet("hidden_home_feed_keys", updated.toSet()).apply()
        postFeedback("Đã xóa tin khỏi Trang chủ")
    }

    fun openJournalForDate(dateKey: String?) {
        _activeJournalTarget.value = dateKey?.let { JournalEditorTarget.NewForDate(it) }
    }

    fun openNewJournal(dateKey: String = LocalDate.now().toString()) {
        _activeJournalTarget.value = JournalEditorTarget.NewForDate(dateKey)
    }

    fun openExistingJournal(journal: DailyJournalEntity) {
        _activeJournalTarget.value = JournalEditorTarget.Existing(journal.id, journal.dateKey)
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCreateSheetOpen(open: Boolean) {
        _isCreateSheetOpen.value = open
    }

    fun setAccountSheetOpen(open: Boolean) {
        _isAccountSheetOpen.value = open
    }

    fun unlockPin() {
        _isPinUnlocked.value = true
    }

    fun setIncomingSharePayload(payload: IncomingSharePayload?) {
        _pendingSharePayload.value = payload
    }

    fun clearIncomingSharePayload() {
        _pendingSharePayload.value = null
    }

    fun setReduceMotion(enabled: Boolean) {
        _reduceMotion.value = enabled
        uiPrefs.edit().putBoolean("reduce_motion", enabled).apply()
    }

    fun triggerCelebration() {
        _celebrationCounter.value += 1
    }

    fun setActiveHomePage(page: Int) {
        _activeHomePage.value = page.coerceAtLeast(1)
        _selectedTab.value = MainTab.HOME
    }

    fun createCustomHomeSpace(
        name: String,
        purpose: CustomSpacePurpose,
        letter: CustomGestureLetter
    ) {
        val existing = _customSpaces.value.filterNot { it.gestureLetter == letter }
        val nextId = ((_customSpaces.value.maxOfOrNull { it.spaceId } ?: 99) + 1).coerceAtLeast(100)
        val created = CustomHomeSpace(
            spaceId = nextId,
            name = name,
            purpose = purpose,
            gestureLetter = letter
        )
        val updated = existing + created
        _customSpaces.value = updated
        uiPrefs.edit().putString("custom_home_spaces_json", CustomHomeSpaceCodec.encode(updated)).apply()
        setActiveHomePage(nextId)
        postFeedback("Đã tạo trang '$name' (vẽ ${letter.letter} để mở)")
    }

    fun deleteCustomHomeSpace(spaceId: Int) {
        val updated = _customSpaces.value.filterNot { it.spaceId == spaceId }
        _customSpaces.value = updated
        uiPrefs.edit().putString("custom_home_spaces_json", CustomHomeSpaceCodec.encode(updated)).apply()
        if (_activeHomePage.value == spaceId) {
            _activeHomePage.value = 1
        }
        postFeedback("Đã xóa trang tùy chỉnh")
    }

    fun startFocusSession(task: TaskEntity?, durationMinutes: Int = 25, isStopwatch: Boolean = false) {
        val safeMinutes = durationMinutes.coerceIn(1, 180)
        focusTickerJob?.cancel()
        focusAccumulatedBeforeSegmentSec = 0
        focusSegmentStartElapsedMs = SystemClock.elapsedRealtime()
        val initial = FocusSessionState(
            taskId = task?.id,
            taskTitle = task?.title ?: "Deep Work",
            targetSeconds = safeMinutes * 60,
            elapsedSeconds = 0,
            isRunning = true,
            isStopwatch = isStopwatch
        )
        _focusSession.value = initial
        launchFocusTicker()
    }

    fun toggleFocusPause() {
        val current = _focusSession.value ?: return
        if (current.isRunning) {
            focusTickerJob?.cancel()
            val segSec = ((SystemClock.elapsedRealtime() - focusSegmentStartElapsedMs) / 1000L).toInt().coerceAtLeast(0)
            val totalElapsed = focusAccumulatedBeforeSegmentSec + segSec
            focusAccumulatedBeforeSegmentSec = totalElapsed
            _focusSession.value = current.copy(elapsedSeconds = totalElapsed, isRunning = false)
        } else {
            focusAccumulatedBeforeSegmentSec = current.elapsedSeconds
            focusSegmentStartElapsedMs = SystemClock.elapsedRealtime()
            _focusSession.value = current.copy(isRunning = true)
            launchFocusTicker()
        }
    }

    fun stopFocusSession(saveProgress: Boolean = true) {
        focusTickerJob?.cancel()
        val current = _focusSession.value ?: return
        val totalElapsed = if (current.isRunning) {
            val segSec = ((SystemClock.elapsedRealtime() - focusSegmentStartElapsedMs) / 1000L).toInt().coerceAtLeast(0)
            focusAccumulatedBeforeSegmentSec + segSec
        } else {
            current.elapsedSeconds
        }
        _focusSession.value = null
        val loggedMinutes = totalElapsed / 60
        if (saveProgress && loggedMinutes > 0 && current.taskId != null) {
            viewModelScope.launch {
                repo.addTaskFocusMinutes(current.taskId, loggedMinutes)
                postFeedback("Đã lưu ${loggedMinutes} phút Deep Work cho \"${current.taskTitle}\"")
            }
        } else if (saveProgress && loggedMinutes > 0) {
            postFeedback("Đã hoàn thành phiên Deep Work (${loggedMinutes} phút)")
        }
    }

    private fun launchFocusTicker() {
        focusTickerJob?.cancel()
        focusTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val current = _focusSession.value ?: break
                if (!current.isRunning) break
                val segSec = ((SystemClock.elapsedRealtime() - focusSegmentStartElapsedMs) / 1000L).toInt().coerceAtLeast(0)
                val totalElapsed = focusAccumulatedBeforeSegmentSec + segSec
                if (!current.isStopwatch && totalElapsed >= current.targetSeconds) {
                    val completedMinutes = (current.targetSeconds / 60).coerceAtLeast(1)
                    _focusSession.value = null
                    if (current.taskId != null) {
                        repo.addTaskFocusMinutes(current.taskId, completedMinutes)
                    }
                    DailyNotificationManager.showFocusCompleteNotification(
                        context = getApplication(),
                        taskTitle = current.taskTitle,
                        minutes = completedMinutes
                    )
                    triggerCelebration()
                    postFeedback("Hoàn thành phiên Deep Work ($completedMinutes phút)!")
                    break
                } else {
                    _focusSession.value = current.copy(elapsedSeconds = totalElapsed)
                }
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun checkForAppUpdate(manual: Boolean = false) {
        val now = System.currentTimeMillis()
        if (manual && _availableUpdate.value != null) {
            _isUpdateDialogOpen.value = true
            return
        }
        if (!manual && (_availableUpdate.value != null || now - lastUpdateCheckMillis < 30_000L)) {
            return
        }
        lastUpdateCheckMillis = now
        viewModelScope.launch {
            when (val result = AppUpdateManager.checkForUpdate(getApplication())) {
                is UpdateCheckResult.Available -> {
                    _availableUpdate.value = result.info
                    if (manual) {
                        _isUpdateDialogOpen.value = true
                    }
                    startSilentUpdateDownload(result.info, autoPromptInstall = false)
                }
                UpdateCheckResult.UpToDate -> {
                    if (manual) postFeedback("Bạn đang dùng phiên bản mới nhất")
                }
                UpdateCheckResult.Failed -> {
                    if (manual) postFeedback("Không thể kiểm tra cập nhật. Hãy kiểm tra kết nối mạng.")
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _isUpdateDialogOpen.value = false
    }

    private fun startSilentUpdateDownload(update: AppUpdateInfo, autoPromptInstall: Boolean) {
        val current = _updateDownloadState.value
        if (current is UpdateDownloadState.Downloading || current is UpdateDownloadState.ReadyToInstall) return
        viewModelScope.launch {
            _updateDownloadState.value = UpdateDownloadState.Downloading(0)
            AppUpdateManager.downloadApk(
                context = getApplication(),
                apkUrl = update.apkUrl,
                onProgress = { pct -> _updateDownloadState.value = UpdateDownloadState.Downloading(pct) }
            ).onSuccess { apkFile ->
                _updateDownloadState.value = UpdateDownloadState.ReadyToInstall(apkFile)
                if (autoPromptInstall) {
                    val launched = AppUpdateManager.installApk(getApplication(), apkFile)
                    if (!launched) {
                        postFeedback("Vui lòng bật quyền cài đặt ứng dụng từ nguồn này rồi nhấn Cài đặt")
                    }
                } else {
                    postFeedback("Đã tải xong bản mới v${update.versionName}! Chạm chuông thông báo để cài đặt.")
                }
            }.onFailure { err ->
                _updateDownloadState.value = UpdateDownloadState.Error(err.message ?: "Tải xuống thất bại")
            }
        }
    }

    fun startUpdateDownloadOrInstall() {
        val update = _availableUpdate.value ?: return
        val currentDownload = _updateDownloadState.value
        if (currentDownload is UpdateDownloadState.Downloading) return
        if (currentDownload is UpdateDownloadState.ReadyToInstall) {
            val launched = AppUpdateManager.installApk(getApplication(), currentDownload.apkFile)
            if (!launched) {
                postFeedback("Vui lòng bật quyền cài đặt ứng dụng từ nguồn này rồi nhấn Cài đặt lại")
            }
            return
        }
        startSilentUpdateDownload(update, autoPromptInstall = true)
    }

    private fun postFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    // Tasks
    fun saveTask(task: TaskEntity) {
        viewModelScope.launch {
            repo.upsertTask(task)
            postFeedback("Đã lưu công việc")
        }
    }

    fun toggleTaskDone(task: TaskEntity) {
        viewModelScope.launch {
            val nextStatus = if (task.status == TaskStatus.DONE.name) TaskStatus.TODO.name else TaskStatus.DONE.name
            repo.upsertTask(task.copy(status = nextStatus))
            if (nextStatus == TaskStatus.DONE.name) {
                val allTasks = uiState.value.tasks
                val remainingOpen = allTasks.count { it.id != task.id && it.status != TaskStatus.DONE.name && it.status != TaskStatus.FAILED.name }
                if (allTasks.isNotEmpty() && remainingOpen == 0) {
                    triggerCelebration()
                }
            }
        }
    }

    fun toggleTaskImportant(task: TaskEntity) {
        viewModelScope.launch {
            repo.upsertTask(task.copy(isImportant = !task.isImportant))
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repo.deleteTask(task)
            postFeedback("Đã xóa công việc")
        }
    }

    // Journals
    suspend fun saveJournalSuspending(journal: DailyJournalEntity, showToast: Boolean = false): Long {
        val savedId = repo.upsertJournal(journal)
        if (journal.id == 0L && savedId > 0L) {
            val current = _activeJournalTarget.value
            if (current is JournalEditorTarget.NewForDate && current.dateKey == journal.dateKey) {
                _activeJournalTarget.value = JournalEditorTarget.Existing(savedId, journal.dateKey)
            }
        }
        if (showToast) postFeedback("Đã lưu nhật ký ngày ${journal.dateKey}")
        return savedId
    }

    fun saveJournal(journal: DailyJournalEntity, showToast: Boolean = false) {
        viewModelScope.launch {
            saveJournalSuspending(journal, showToast)
        }
    }

    fun deleteJournal(journal: DailyJournalEntity) {
        viewModelScope.launch {
            repo.deleteJournal(journal)
            _storageBytes.value = repo.getImageStorageBytes()
            val current = _activeJournalTarget.value
            if (current is JournalEditorTarget.Existing && current.journalId == journal.id) {
                _activeJournalTarget.value = JournalEditorTarget.NewForDate(journal.dateKey)
            }
            postFeedback("Đã xóa nhật ký ngày ${journal.dateKey}")
        }
    }

    // Feed Posts
    fun saveFeedPost(post: FeedPostEntity) {
        viewModelScope.launch {
            val isNew = post.id == 0L
            val targetPost = if (isNew && post.spaceId == 1) {
                post.copy(spaceId = _activeHomePage.value)
            } else {
                post
            }
            repo.upsertFeedPost(targetPost)
            _storageBytes.value = repo.getImageStorageBytes()
            val pageLabel = when (targetPost.spaceId) {
                2 -> "Trang chủ 2"
                3 -> "Trang chủ 3"
                else -> "Trang chủ"
            }
            postFeedback(if (isNew) "Đã đăng tin lên $pageLabel" else "Đã cập nhật bài đăng")
        }
    }

    fun deleteFeedPost(post: FeedPostEntity) {
        viewModelScope.launch {
            repo.deleteFeedPost(post)
            _storageBytes.value = repo.getImageStorageBytes()
            postFeedback("Đã xóa bài đăng")
        }
    }

    // Goals
    fun saveGoal(goal: GoalEntity) {
        viewModelScope.launch {
            val previous = uiState.value.goals.find { it.id == goal.id }
            val wasDone = previous != null && (previous.status == TaskStatus.DONE.name || previous.progressPercent >= 100)
            val isNowDone = goal.status == TaskStatus.DONE.name || goal.progressPercent >= 100
            repo.upsertGoal(goal)
            if (isNowDone && !wasDone) {
                triggerCelebration()
            }
            postFeedback("Đã lưu mục tiêu")
        }
    }

    fun deleteGoal(goal: GoalEntity) {
        viewModelScope.launch {
            repo.deleteGoal(goal)
            postFeedback("Đã xóa mục tiêu")
        }
    }

    // Habits
    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repo.upsertHabit(habit)
            postFeedback("Đã lưu thói quen")
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repo.deleteHabit(habit)
            postFeedback("Đã xóa thói quen")
        }
    }

    fun toggleHabitToday(habitId: Long, dateKey: String = LocalDate.now().toString(), isCurrentlyDone: Boolean) {
        viewModelScope.launch {
            repo.toggleHabitRecord(habitId, dateKey, isCurrentlyDone)
            if (!isCurrentlyDone) {
                val allHabits = uiState.value.habits
                if (allHabits.isNotEmpty()) {
                    val doneHabitIds = uiState.value.habitRecords
                        .filter { it.dateKey == dateKey && it.completed }
                        .map { it.habitId }
                        .toSet() + habitId
                    if (allHabits.all { it.id in doneHabitIds }) {
                        triggerCelebration()
                    }
                }
            }
        }
    }

    // Calendar Events
    fun saveEvent(event: CalendarEventEntity) {
        viewModelScope.launch {
            repo.upsertEvent(event)
            postFeedback("Đã lưu sự kiện")
        }
    }

    fun deleteEvent(event: CalendarEventEntity) {
        viewModelScope.launch {
            repo.deleteEvent(event)
            postFeedback("Đã xóa sự kiện")
        }
    }

    // Collections & Images
    fun saveCollection(collection: CollectionEntity) {
        viewModelScope.launch {
            repo.upsertCollection(collection)
            postFeedback("Đã lưu bộ sưu tập")
        }
    }

    fun deleteCollection(collection: CollectionEntity) {
        viewModelScope.launch {
            repo.deleteCollection(collection)
            postFeedback("Đã xóa bộ sưu tập")
        }
    }

    fun importImage(
        uri: Uri,
        title: String,
        description: String,
        tags: String,
        collectionId: Long?,
        cropSpec: ImageCropSpec? = null
    ) {
        viewModelScope.launch {
            val id = repo.importCollectionImage(uri, title, description, tags, collectionId, cropSpec = cropSpec)
            _storageBytes.value = repo.getImageStorageBytes()
            if (id != null) {
                postFeedback("Đã thêm ảnh vào Bộ sưu tập")
            } else {
                postFeedback("Không thể đọc tệp ảnh")
            }
        }
    }

    fun importMultipleImages(uris: List<Uri>, collectionId: Long?) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var imported = 0
            uris.forEach { uri ->
                val id = repo.importCollectionImage(uri, "", "", "", collectionId)
                if (id != null) imported++
            }
            _storageBytes.value = repo.getImageStorageBytes()
            postFeedback(
                if (imported > 0) "Đã thêm $imported ảnh vào Bộ sưu tập"
                else "Không thể đọc các tệp ảnh đã chọn"
            )
        }
    }

    fun setPhotoGridColumns(columns: Int) {
        val clamped = columns.coerceIn(2, 4)
        _photoGridColumns.value = clamped
        uiPrefs.edit().putInt("photo_grid_columns", clamped).apply()
    }

    fun setPlansCalendarMonthView(isMonthView: Boolean) {
        _plansCalendarMonthView.value = isMonthView
        uiPrefs.edit().putBoolean("plans_calendar_month_view", isMonthView).apply()
    }

    fun dismissFolderInspection() {
        _pendingFolderInspection.value = null
    }

    fun importFolderAsBoard(treeUri: Uri) {
        viewModelScope.launch {
            runCatching { repo.inspectFolderSubfolders(treeUri) }
                .onSuccess { inspection ->
                    if (inspection.subfolders.isEmpty()) {
                        confirmImportMergedFolder(treeUri)
                    } else {
                        _pendingFolderInspection.value = inspection
                    }
                }
                .onFailure {
                    postFeedback("Không thể đọc thư mục đã chọn")
                }
        }
    }

    fun confirmImportMergedFolder(treeUri: Uri) {
        _pendingFolderInspection.value = null
        viewModelScope.launch {
            postFeedback("Đang nhập ảnh từ thư mục...")
            runCatching { repo.importFolderAsBoard(treeUri) }
                .onSuccess { (folderName, count) ->
                    _storageBytes.value = repo.getImageStorageBytes()
                    postFeedback(
                        if (count > 0) "Đã tạo Bảng \"$folderName\" với $count ảnh"
                        else "Không tìm thấy ảnh nào trong thư mục \"$folderName\""
                    )
                }
                .onFailure {
                    postFeedback("Không thể đọc thư mục đã chọn")
                }
        }
    }

    fun confirmImportSelectedSubfolders(
        treeUri: Uri,
        selected: List<DaySpaceRepository.SubfolderEntry>
    ) {
        _pendingFolderInspection.value = null
        if (selected.isEmpty()) return
        viewModelScope.launch {
            postFeedback("Đang nhập ${selected.size} thư mục...")
            runCatching { repo.importSelectedSubfolders(treeUri, selected) }
                .onSuccess { (boards, count) ->
                    _storageBytes.value = repo.getImageStorageBytes()
                    postFeedback(
                        if (count > 0) "Đã tạo $boards Bảng với tổng cộng $count ảnh"
                        else "Không tìm thấy ảnh nào trong các thư mục đã chọn"
                    )
                }
                .onFailure {
                    postFeedback("Không thể nhập các thư mục đã chọn")
                }
        }
    }

    suspend fun importRawImagePath(uri: Uri, cropSpec: ImageCropSpec? = null): String? {
        val path = repo.importRawImagePath(uri, cropSpec)
        _storageBytes.value = repo.getImageStorageBytes()
        return path
    }

    suspend fun cropExistingRawImage(path: String, cropSpec: ImageCropSpec): String? {
        val cropped = repo.cropExistingRawImage(path, cropSpec)
        _storageBytes.value = repo.getImageStorageBytes()
        return cropped
    }

    fun updateAvatarFromUri(uri: Uri) {
        viewModelScope.launch {
            val path = repo.updateAvatarFromUri(uri)
            _storageBytes.value = repo.getImageStorageBytes()
            postFeedback(if (path != null) "Đã cập nhật ảnh đại diện" else "Không thể đọc ảnh đại diện")
        }
    }

    fun clearAvatar() {
        viewModelScope.launch {
            repo.clearAvatar()
            _storageBytes.value = repo.getImageStorageBytes()
            postFeedback("Đã gỡ ảnh đại diện")
        }
    }

    fun updateImage(image: CollectionImageEntity) {
        viewModelScope.launch {
            repo.updateCollectionImage(image)
        }
    }

    fun deleteImage(image: CollectionImageEntity) {
        viewModelScope.launch {
            repo.deleteCollectionImage(image)
            _storageBytes.value = repo.getImageStorageBytes()
            postFeedback("Đã xóa ảnh")
        }
    }

    // Notes & Utilities
    fun saveNote(note: NoteEntity) {
        viewModelScope.launch {
            repo.upsertNote(note)
            postFeedback("Đã lưu ghi chú")
        }
    }

    fun moveNoteToTrash(note: NoteEntity) {
        viewModelScope.launch {
            repo.moveNoteToTrash(note)
            postFeedback("Đã chuyển vào Thùng rác")
        }
    }

    fun restoreNote(note: NoteEntity) {
        viewModelScope.launch {
            repo.restoreNote(note)
            postFeedback("Đã khôi phục")
        }
    }

    fun deleteNotePermanently(note: NoteEntity) {
        viewModelScope.launch {
            repo.deleteNotePermanently(note)
            postFeedback("Đã xóa vĩnh viễn")
        }
    }

    // Expenses
    fun saveExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repo.upsertExpense(expense)
            postFeedback("Đã lưu khoản thu/chi")
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repo.deleteExpense(expense)
            postFeedback("Đã xóa giao dịch")
        }
    }

    // Settings, Backup, Clear Data
    fun updateSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
        viewModelScope.launch {
            val current = repo.getSettingsOnce()
            val updated = transform(current)
            repo.updateSettings(updated)
            uiPrefs.edit().putBoolean("has_pin_lock", isValidSavedPin(updated.pinCode)).apply()
            DailyNotificationManager.scheduleAll(getApplication(), updated)
        }
    }

    fun updatePinCode(rawPin: String) {
        val normalized = normalizePinInput(rawPin)
        if (normalized.isNotEmpty() && !isValidSavedPin(normalized)) return
        _isPinUnlocked.value = true
        viewModelScope.launch {
            val current = repo.getSettingsOnce()
            val updated = current.copy(pinCode = normalized)
            repo.updateSettings(updated)
            uiPrefs.edit().putBoolean("has_pin_lock", isValidSavedPin(normalized)).apply()
            val isEn = current.language == AppLanguage.EN.code
            postFeedback(
                when {
                    isValidSavedPin(normalized) -> if (isEn) "Security PIN saved" else "Đã bật khóa mật khẩu 6 số"
                    else -> if (isEn) "Security PIN removed" else "Đã hủy đặt mật khẩu"
                }
            )
        }
    }

    fun toggleThemeMode(mode: AppThemeMode) {
        updateSettings { it.copy(themeMode = mode.name) }
    }

    fun toggleLanguage(lang: AppLanguage) {
        updateSettings { it.copy(language = lang.code) }
    }

    fun seedStarterData() {
        viewModelScope.launch {
            repo.seedStarterDataIfRequested()
            postFeedback("Đã tạo dữ liệu mẫu khởi đầu")
        }
    }

    suspend fun exportBackupJson(): String = repo.exportBackupJson()

    fun exportFullBackupToZip(destUri: Uri) {
        viewModelScope.launch {
            val ok = repo.exportFullBackupToZip(destUri)
            postFeedback(if (ok) "Đã xuất bản sao lưu .zip (gồm dữ liệu & ảnh)" else "Không thể xuất tệp sao lưu")
        }
    }

    fun exportMarkdownVaultToZip(destUri: Uri) {
        viewModelScope.launch {
            val count = repo.exportMarkdownVaultToZip(destUri)
            postFeedback(
                if (count > 0) "Đã xuất $count tệp Markdown (.md) vào kho lưu trữ .zip"
                else "Không thể xuất Markdown Vault"
            )
        }
    }

    fun importFullBackupFromZip(sourceUri: Uri, replaceExisting: Boolean = true) {
        viewModelScope.launch {
            runCatching { repo.importFullBackupFromZip(sourceUri, replaceExisting) }
                .onSuccess { count ->
                    _storageBytes.value = repo.getImageStorageBytes()
                    uiPrefs.edit().putBoolean("has_pin_lock", isValidSavedPin(repo.getSettingsOnce().pinCode)).apply()
                    postFeedback("Đã khôi phục $count mục và toàn bộ ảnh")
                }
                .onFailure { postFeedback("Tệp sao lưu .zip không hợp lệ") }
        }
    }

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            runCatching { repo.importBackupJson(json) }
                .onSuccess { count ->
                    uiPrefs.edit().putBoolean("has_pin_lock", isValidSavedPin(repo.getSettingsOnce().pinCode)).apply()
                    postFeedback("Đã khôi phục $count mục")
                }
                .onFailure { postFeedback("Tệp sao lưu không hợp lệ") }
        }
    }

    fun clearAllPersonalData() {
        viewModelScope.launch {
            repo.clearAllPersonalData()
            _isPinUnlocked.value = true
            uiPrefs.edit().putBoolean("has_pin_lock", false).apply()
            _storageBytes.value = 0L
            postFeedback("Đã xóa toàn bộ dữ liệu cá nhân")
        }
    }

    private data class CoreData(
        val tasks: List<TaskEntity>,
        val journals: List<DailyJournalEntity>,
        val feedPosts: List<FeedPostEntity>,
        val goals: List<GoalEntity>,
        val habits: List<HabitEntity>,
        val records: List<HabitRecordEntity>
    )

    private data class SecondaryData(
        val events: List<CalendarEventEntity>,
        val collections: List<CollectionEntity>,
        val images: List<CollectionImageEntity>,
        val notes: List<NoteEntity>,
        val trashed: List<NoteEntity>
    )

    private data class UiExtraFlags(
        val searchActive: Boolean,
        val pendingSharePayload: IncomingSharePayload?,
        val focusSession: FocusSessionState?,
        val reduceMotion: Boolean,
        val celebrationCounter: Int,
        val activeHomePage: Int,
        val customSpaces: List<CustomHomeSpace>
    )

    private data class UiFlags(
        val tab: MainTab,
        val folder: UtilityFolderType?,
        val journalTarget: JournalEditorTarget?,
        val query: String,
        val searchActive: Boolean,
        val pendingSharePayload: IncomingSharePayload?,
        val focusSession: FocusSessionState?,
        val reduceMotion: Boolean,
        val celebrationCounter: Int,
        val activeHomePage: Int,
        val customSpaces: List<CustomHomeSpace>
    )

    private data class QuadFlags(
        val photoGridColumns: Int,
        val plansCalendarMonthView: Boolean,
        val pendingFolderInspection: DaySpaceRepository.FolderInspectionResult?,
        val hiddenHomeFeedKeys: Set<String>
    )

    private data class ExtraFlags(
        val feedback: String?,
        val storage: Long,
        val update: AppUpdateInfo?,
        val downloadState: UpdateDownloadState,
        val photoGridColumns: Int,
        val plansCalendarMonthView: Boolean,
        val pendingFolderInspection: DaySpaceRepository.FolderInspectionResult?,
        val hiddenHomeFeedKeys: Set<String>
    )

    private data class ModalFlags(
        val createOpen: Boolean,
        val accountOpen: Boolean,
        val pinUnlocked: Boolean,
        val settingsLoaded: Boolean,
        val feedback: String?,
        val storage: Long,
        val availableUpdate: AppUpdateInfo?,
        val updateDownloadState: UpdateDownloadState,
        val photoGridColumns: Int,
        val plansCalendarMonthView: Boolean,
        val pendingFolderInspection: DaySpaceRepository.FolderInspectionResult?,
        val hiddenHomeFeedKeys: Set<String>
    )
}
