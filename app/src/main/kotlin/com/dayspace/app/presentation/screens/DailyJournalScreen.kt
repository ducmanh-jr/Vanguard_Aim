package com.dayspace.app.presentation.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.domain.model.buildDailyActivitySummary
import com.dayspace.app.domain.model.buildDailyStandupMarkdown
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.presentation.JournalEditorTarget
import com.dayspace.app.ui.components.AnimatedStarRatingRow
import com.dayspace.app.ui.components.LocalReduceMotion
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DailyJournalScreen(
    initialTarget: JournalEditorTarget,
    allJournals: List<DailyJournalEntity>,
    state: DaySpaceUiState = DaySpaceUiState(),
    onSaveJournal: suspend (DailyJournalEntity, Boolean) -> Long,
    onFlushSaveJournal: (DailyJournalEntity) -> Unit = {},
    onDeleteJournal: (DailyJournalEntity) -> Unit = {},
    onImportImage: suspend (android.net.Uri) -> String?,
    onBack: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedDateKey by remember { mutableStateOf(initialTarget.dateKey) }
    var editingJournalId by remember {
        mutableStateOf(
            when (initialTarget) {
                is JournalEditorTarget.Existing -> initialTarget.journalId
                is JournalEditorTarget.NewForDate -> 0L
            }
        )
    }
    var showHistory by remember { mutableStateOf(false) }
    var historyQuery by remember { mutableStateOf("") }
    var overflowHistoryItem by remember { mutableStateOf<DailyJournalEntity?>(null) }
    var deleteConfirmEntry by remember { mutableStateOf<DailyJournalEntity?>(null) }

    val initialEntry = remember(initialTarget) {
        when (initialTarget) {
            is JournalEditorTarget.Existing -> allJournals.find { it.id == initialTarget.journalId }
            is JournalEditorTarget.NewForDate -> null
        }
    }

    var journalContent by remember {
        val merged = initialEntry?.let { entry ->
            entry.freeNotes.ifBlank {
                listOf(entry.completedSummary, entry.achievements)
                    .filter { it.isNotBlank() }
                    .joinToString("\n\n")
            }
        } ?: ""
        mutableStateOf(merged)
    }
    var lessonsLearned by remember { mutableStateOf(initialEntry?.lessonsLearned ?: "") }
    var tomorrowGoal by remember { mutableStateOf(initialEntry?.tomorrowGoal1 ?: "") }
    var showExtraReflection by remember {
        mutableStateOf(
            !initialEntry?.lessonsLearned.isNullOrBlank() || !initialEntry?.tomorrowGoal1.isNullOrBlank()
        )
    }
    var attachedPaths by remember {
        mutableStateOf(
            initialEntry?.attachedImagePaths?.split("|")?.filter { it.isNotBlank() } ?: emptyList()
        )
    }
    var rating by remember { mutableIntStateOf(initialEntry?.rating ?: 0) }
    var createdAtMillis by remember { mutableStateOf(initialEntry?.createdAt ?: System.currentTimeMillis()) }

    val loadEntry: (String, DailyJournalEntity?) -> Unit = { dateKey, entry ->
        selectedDateKey = dateKey
        editingJournalId = entry?.id ?: 0L
        journalContent = entry?.let {
            it.freeNotes.ifBlank {
                listOf(it.completedSummary, it.achievements)
                    .filter { part -> part.isNotBlank() }
                    .joinToString("\n\n")
            }
        } ?: ""
        lessonsLearned = entry?.lessonsLearned ?: ""
        tomorrowGoal = entry?.tomorrowGoal1 ?: ""
        showExtraReflection = !entry?.lessonsLearned.isNullOrBlank() || !entry?.tomorrowGoal1.isNullOrBlank()
        attachedPaths = entry?.attachedImagePaths?.split("|")?.filter { it.isNotBlank() } ?: emptyList()
        rating = entry?.rating ?: 0
        createdAtMillis = entry?.createdAt ?: System.currentTimeMillis()
    }

    val sameDayJournals = remember(selectedDateKey, allJournals) {
        allJournals
            .filter { it.dateKey == selectedDateKey }
            .sortedByDescending { it.createdAt }
    }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = onImportImage(uri)
                if (savedPath != null) {
                    attachedPaths = attachedPaths + savedPath
                }
            }
        }
    }

    // Auto-save debounce without overwriting earlier entries of the same date
    var lastPersistedSignature by remember { mutableStateOf("") }
    val buildSnapshot: () -> DailyJournalEntity = {
        val base = allJournals.find { it.id == editingJournalId }
            ?: DailyJournalEntity(dateKey = selectedDateKey, createdAt = 0L)
        base.copy(
            id = editingJournalId,
            dateKey = selectedDateKey,
            freeNotes = journalContent,
            lessonsLearned = lessonsLearned,
            tomorrowGoal1 = tomorrowGoal,
            attachedImagePaths = attachedPaths.joinToString("|"),
            rating = rating,
            createdAt = if (editingJournalId == 0L) 0L else base.createdAt
        )
    }
    val currentSignature = "$selectedDateKey|$editingJournalId|$journalContent|$lessonsLearned|$tomorrowGoal|${attachedPaths.joinToString("|")}|$rating"

    val latestHasContent by rememberUpdatedState(
        journalContent.isNotBlank() ||
            lessonsLearned.isNotBlank() ||
            tomorrowGoal.isNotBlank() ||
            attachedPaths.isNotEmpty() ||
            rating > 0
    )
    val latestSnapshot by rememberUpdatedState(buildSnapshot())
    val latestSignature by rememberUpdatedState(currentSignature)

    DisposableEffect(Unit) {
        onDispose {
            if (latestHasContent && latestSignature != lastPersistedSignature) {
                onFlushSaveJournal(latestSnapshot)
            }
        }
    }

    LaunchedEffect(currentSignature) {
        if (latestHasContent) {
            delay(500)
            val snapshot = buildSnapshot()
            val savedId = onSaveJournal(snapshot, false)
            if (editingJournalId == 0L && savedId > 0L) {
                editingJournalId = savedId
                lastPersistedSignature = "$selectedDateKey|$savedId|$journalContent|$lessonsLearned|$tomorrowGoal|${attachedPaths.joinToString("|")}|$rating"
            } else {
                lastPersistedSignature = currentSignature
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nhật ký mỗi ngày",
                                style = MaterialTheme.typography.titleMedium,
                                color = DaySpaceTheme.colors.textPrimary
                            )
                            Text(
                                text = "$selectedDateKey · ${sameDayJournals.size} bài trong ngày · Tổng ${allJournals.size} bài",
                                style = MaterialTheme.typography.bodySmall,
                                color = DaySpaceTheme.colors.textSecondary
                            )
                        }
                        if (!showHistory && editingJournalId != 0L) {
                            IconButton(
                                onClick = {
                                    allJournals.find { it.id == editingJournalId }?.let {
                                        deleteConfirmEntry = it
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Xóa bài nhật ký",
                                    tint = DaySpaceTheme.colors.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { loadEntry(selectedDateKey, null) }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Viết bài mới",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val md = buildDailyStandupMarkdown(
                                    dateKey = selectedDateKey,
                                    tasks = state.tasks,
                                    journals = allJournals,
                                    isEnglish = state.isEnglish
                                )
                                clipboard.setText(AnnotatedString(md))
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (state.isEnglish) "Daily Standup copied (Markdown)" else "Đã sao chép Daily Standup (Markdown)"
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy Daily Standup",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { showHistory = !showHistory }) {
                            Icon(
                                imageVector = if (showHistory) Icons.Filled.CalendarMonth else Icons.Filled.History,
                                contentDescription = "History",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                val hasAnyContent = journalContent.isNotBlank() ||
                                    lessonsLearned.isNotBlank() ||
                                    tomorrowGoal.isNotBlank() ||
                                    attachedPaths.isNotEmpty() || rating > 0
                                if (!hasAnyContent) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Hãy viết vài dòng nhật ký hoặc chọn ảnh trước khi lưu")
                                    }
                                    return@IconButton
                                }
                                scope.launch {
                                    val snapshot = buildSnapshot()
                                    val savedId = onSaveJournal(snapshot, true)
                                    if (editingJournalId == 0L && savedId > 0L) {
                                        editingJournalId = savedId
                                        lastPersistedSignature = "$selectedDateKey|$savedId|$journalContent|$lessonsLearned|$tomorrowGoal|${attachedPaths.joinToString("|")}|$rating"
                                    } else {
                                        lastPersistedSignature = currentSignature
                                    }
                                    onBack()
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = "Save", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                }
            }
        }
    ) { innerPadding ->
        val reduceMotion = LocalReduceMotion.current
        AnimatedContent(
            targetState = showHistory,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                }
            },
            label = "journalHistoryToggle"
        ) { historyMode ->
            if (historyMode) {
            val filtered = allJournals.filter {
                historyQuery.isBlank() ||
                    it.dateKey.contains(historyQuery, true) ||
                    it.completedSummary.contains(historyQuery, true) ||
                    it.achievements.contains(historyQuery, true) ||
                    it.tomorrowGoal1.contains(historyQuery, true) ||
                    it.freeNotes.contains(historyQuery, true)
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                OutlinedTextField(
                    value = historyQuery,
                    onValueChange = { historyQuery = it },
                    placeholder = { Text("Tìm kiếm nhật ký theo từ khóa hoặc ngày...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filtered, key = { it.id }) { item ->
                        val timeStr = Instant.ofEpochMilli(item.createdAt)
                            .atZone(ZoneId.systemDefault())
                            .toLocalTime()
                            .format(DateTimeFormatter.ofPattern("HH:mm"))
                        val photoCount = item.attachedImagePaths.split("|").count { it.isNotBlank() }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        loadEntry(item.dateKey, item)
                                        showHistory = false
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        overflowHistoryItem = item
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${item.dateKey} · $timeStr",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (photoCount > 0) {
                                        Text(
                                            text = "$photoCount ảnh",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DaySpaceTheme.colors.textSecondary
                                        )
                                    }
                                    if (item.rating > 0) {
                                        Text(
                                            text = "★ ${item.rating}/5",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DaySpaceTheme.colors.folderAmber
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.completedSummary.ifBlank { item.freeNotes.ifBlank { "Chưa có nội dung tóm tắt" } },
                                style = MaterialTheme.typography.bodyMedium,
                                color = DaySpaceTheme.colors.textPrimary,
                                maxLines = 2
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick date selector strip (last 7 days)
                val recentDates = remember {
                    (0..6).map { LocalDate.now().minusDays(it.toLong()).toString() }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentDates.forEach { d ->
                        val label = if (d == LocalDate.now().toString()) "Hôm nay" else d.substring(5)
                        FilterChip(
                            selected = d == selectedDateKey,
                            onClick = { loadEntry(d, null) },
                            label = { Text(label) }
                        )
                    }
                }

                // Multiple entries switcher for the selected date
                if (sameDayJournals.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "new_entry_chip") {
                            FilterChip(
                                selected = editingJournalId == 0L,
                                onClick = { loadEntry(selectedDateKey, null) },
                                label = { Text("+ Bài mới") }
                            )
                        }
                        items(sameDayJournals, key = { it.id }) { entry ->
                            val timeStr = Instant.ofEpochMilli(entry.createdAt)
                                .atZone(ZoneId.systemDefault())
                                .toLocalTime()
                                .format(DateTimeFormatter.ofPattern("HH:mm"))
                            val chipLabel = if (entry.rating > 0) "$timeStr · ★${entry.rating}" else timeStr
                            FilterChip(
                                selected = editingJournalId == entry.id,
                                onClick = { loadEntry(selectedDateKey, entry) },
                                label = { Text(chipLabel) }
                            )
                        }
                    }
                }

                // Rating row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (editingJournalId == 0L) "Đánh giá khoảnh khắc này:" else "Đánh giá bài viết:",
                        style = MaterialTheme.typography.titleSmall,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AnimatedStarRatingRow(
                        rating = rating,
                        onSelect = { rating = it },
                        starSize = 24.dp
                    )
                }

                val dailySummary = remember(
                    selectedDateKey,
                    state.tasks,
                    state.habits,
                    state.habitRecords,
                    state.calendarEvents,
                    state.expenses,
                    state.isEnglish
                ) {
                    buildDailyActivitySummary(
                        dateKey = selectedDateKey,
                        tasks = state.tasks,
                        habits = state.habits,
                        habitRecords = state.habitRecords,
                        events = state.calendarEvents,
                        expenses = state.expenses,
                        isEnglish = state.isEnglish
                    )
                }

                if (dailySummary.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DaySpaceTheme.colors.surfaceSubtle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tổng kết thực tế $selectedDateKey",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(
                                    onClick = {
                                        journalContent = if (journalContent.isBlank()) {
                                            dailySummary
                                        } else {
                                            "$journalContent\n\n$dailySummary"
                                        }
                                    }
                                ) {
                                    Text("Chèn vào bài")
                                }
                            }
                            Text(
                                text = dailySummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = DaySpaceTheme.colors.textSecondary
                            )
                        }
                    }
                }

                JournalField(
                    label = "Viết lại khoảnh khắc, cảm nghĩ hoặc sự việc của bạn...",
                    value = journalContent,
                    minLines = 6
                ) { journalContent = it }

                FilterChip(
                    selected = showExtraReflection,
                    onClick = { showExtraReflection = !showExtraReflection },
                    label = { Text(if (showExtraReflection) "Ẩn bài học & mục tiêu" else "+ Bài học & mục tiêu ngày mai") }
                )

                if (showExtraReflection) {
                    JournalField(
                        label = "Bài học / Ghi chú nổi bật",
                        value = lessonsLearned,
                        minLines = 2
                    ) { lessonsLearned = it }
                    JournalField(
                        label = "Mục tiêu cho ngày mai",
                        value = tomorrowGoal,
                        minLines = 1
                    ) { tomorrowGoal = it }
                }

                // Attachments
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hình ảnh đính kèm (${attachedPaths.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    TextButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Thêm ảnh")
                    }
                }

                if (attachedPaths.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(attachedPaths) { path ->
                            Box(modifier = Modifier.size(96.dp)) {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                        .clickable { attachedPaths = attachedPaths - path },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
            }
        }
    }

    overflowHistoryItem?.let { item ->
        val timeStr = Instant.ofEpochMilli(item.createdAt)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
            .format(DateTimeFormatter.ofPattern("HH:mm"))
        ModalBottomSheet(onDismissRequest = { overflowHistoryItem = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = "Nhật ký ${item.dateKey} · $timeStr",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                PlanSheetRow(Icons.Filled.Edit, "Mở & chỉnh sửa bài viết") {
                    loadEntry(item.dateKey, item)
                    showHistory = false
                    overflowHistoryItem = null
                }
                PlanSheetRow(Icons.Filled.Add, "Viết bài mới ngày ${item.dateKey}") {
                    loadEntry(item.dateKey, null)
                    showHistory = false
                    overflowHistoryItem = null
                }
                PlanSheetRow(Icons.Filled.DeleteOutline, "Xóa bài viết", isDestructive = true) {
                    deleteConfirmEntry = item
                    overflowHistoryItem = null
                }
            }
        }
    }

    deleteConfirmEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleteConfirmEntry = null },
            title = { Text("Xác nhận xóa bài nhật ký") },
            text = { Text("Bạn có chắc muốn xóa bài nhật ký ngày ${entry.dateKey}?") },
            confirmButton = {
                Button(onClick = {
                    onDeleteJournal(entry)
                    if (editingJournalId == entry.id) {
                        loadEntry(selectedDateKey, null)
                    }
                    deleteConfirmEntry = null
                }) { Text("Xóa") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmEntry = null }) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun JournalField(
    label: String,
    value: String,
    minLines: Int = 2,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        minLines = minLines,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
