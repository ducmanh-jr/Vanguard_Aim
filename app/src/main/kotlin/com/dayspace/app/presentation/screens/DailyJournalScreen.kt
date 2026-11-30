package com.dayspace.app.presentation.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyJournalScreen(
    initialDateKey: String,
    allJournals: List<DailyJournalEntity>,
    onSaveJournal: (DailyJournalEntity, Boolean) -> Unit,
    onImportImage: suspend (android.net.Uri) -> String?,
    onBack: () -> Unit
) {
    var selectedDateKey by remember(initialDateKey) { mutableStateOf(initialDateKey) }
    var showHistory by remember { mutableStateOf(false) }
    var historyQuery by remember { mutableStateOf("") }

    val existing = remember(selectedDateKey, allJournals) {
        allJournals.find { it.dateKey == selectedDateKey } ?: DailyJournalEntity(dateKey = selectedDateKey)
    }

    var completedSummary by remember(selectedDateKey, existing.id) { mutableStateOf(existing.completedSummary) }
    var achievements by remember(selectedDateKey, existing.id) { mutableStateOf(existing.achievements) }
    var unfinishedSummary by remember(selectedDateKey, existing.id) { mutableStateOf(existing.unfinishedSummary) }
    var difficulties by remember(selectedDateKey, existing.id) { mutableStateOf(existing.difficulties) }
    var lessonsLearned by remember(selectedDateKey, existing.id) { mutableStateOf(existing.lessonsLearned) }
    var goal1 by remember(selectedDateKey, existing.id) { mutableStateOf(existing.tomorrowGoal1) }
    var goal2 by remember(selectedDateKey, existing.id) { mutableStateOf(existing.tomorrowGoal2) }
    var goal3 by remember(selectedDateKey, existing.id) { mutableStateOf(existing.tomorrowGoal3) }
    var freeNotes by remember(selectedDateKey, existing.id) { mutableStateOf(existing.freeNotes) }
    var attachedPaths by remember(selectedDateKey, existing.id) {
        mutableStateOf(existing.attachedImagePaths.split("|").filter { it.isNotBlank() })
    }
    var rating by remember(selectedDateKey, existing.id) { mutableIntStateOf(existing.rating) }

    val scope = rememberCoroutineScope()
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

    // Auto-save debounce
    LaunchedEffect(
        selectedDateKey, completedSummary, achievements, unfinishedSummary,
        difficulties, lessonsLearned, goal1, goal2, goal3, freeNotes, attachedPaths, rating
    ) {
        val hasContent = completedSummary.isNotBlank() || achievements.isNotBlank() ||
            unfinishedSummary.isNotBlank() || difficulties.isNotBlank() ||
            lessonsLearned.isNotBlank() || goal1.isNotBlank() || goal2.isNotBlank() ||
            goal3.isNotBlank() || freeNotes.isNotBlank() || attachedPaths.isNotEmpty() || rating > 0
        if (hasContent) {
            delay(500)
            onSaveJournal(
                existing.copy(
                    dateKey = selectedDateKey,
                    completedSummary = completedSummary,
                    achievements = achievements,
                    unfinishedSummary = unfinishedSummary,
                    difficulties = difficulties,
                    lessonsLearned = lessonsLearned,
                    tomorrowGoal1 = goal1,
                    tomorrowGoal2 = goal2,
                    tomorrowGoal3 = goal3,
                    freeNotes = freeNotes,
                    attachedImagePaths = attachedPaths.joinToString("|"),
                    rating = rating
                ),
                false
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                                text = "$selectedDateKey · ${allJournals.size} ngày đã ghi",
                                style = MaterialTheme.typography.bodySmall,
                                color = DaySpaceTheme.colors.textSecondary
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
                                onSaveJournal(
                                    existing.copy(
                                        dateKey = selectedDateKey,
                                        completedSummary = completedSummary,
                                        achievements = achievements,
                                        unfinishedSummary = unfinishedSummary,
                                        difficulties = difficulties,
                                        lessonsLearned = lessonsLearned,
                                        tomorrowGoal1 = goal1,
                                        tomorrowGoal2 = goal2,
                                        tomorrowGoal3 = goal3,
                                        freeNotes = freeNotes,
                                        attachedImagePaths = attachedPaths.joinToString("|"),
                                        rating = rating
                                    ),
                                    true
                                )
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
        if (showHistory) {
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
                    items(filtered, key = { it.dateKey }) { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedDateKey = item.dateKey
                                    showHistory = false
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = item.dateKey,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (item.rating > 0) {
                                    Text(
                                        text = "★ ${item.rating}/5",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DaySpaceTheme.colors.folderAmber
                                    )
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
                            onClick = { selectedDateKey = d },
                            label = { Text(label) }
                        )
                    }
                }

                // Rating row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Đánh giá ngày hôm nay:",
                        style = MaterialTheme.typography.titleSmall,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { rating = star },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$star stars",
                                tint = if (star <= rating) DaySpaceTheme.colors.folderAmber else DaySpaceTheme.colors.textSecondary
                            )
                        }
                    }
                }

                JournalField("Hôm nay tôi đã hoàn thành những gì?", completedSummary) { completedSummary = it }
                JournalField("Tôi đã đạt được thành tựu gì?", achievements) { achievements = it }
                JournalField("Điều gì chưa hoàn thành và tại sao?", unfinishedSummary) { unfinishedSummary = it }
                JournalField("Những khó khăn gặp phải", difficulties) { difficulties = it }
                JournalField("Điều tôi học được hôm nay", lessonsLearned) { lessonsLearned = it }

                Text(
                    text = "3 mục tiêu muốn hoàn thành ngày mai",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                JournalField("Mục tiêu ngày mai #1", goal1, minLines = 1) { goal1 = it }
                JournalField("Mục tiêu ngày mai #2", goal2, minLines = 1) { goal2 = it }
                JournalField("Mục tiêu ngày mai #3", goal3, minLines = 1) { goal3 = it }

                JournalField("Ghi chú tự do", freeNotes, minLines = 3) { freeNotes = it }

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
