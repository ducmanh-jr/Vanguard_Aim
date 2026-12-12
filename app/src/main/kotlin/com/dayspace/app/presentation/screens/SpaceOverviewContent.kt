package com.dayspace.app.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.data.usage.PhoneUsageRepository
import com.dayspace.app.domain.model.DailyUsageSummary
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.domain.model.formatUsageDuration
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.components.OneDriveSectionHeader
import com.dayspace.app.ui.components.StaggeredItemReveal
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

@Composable
fun SpaceOverviewContent(
    state: DaySpaceUiState,
    onOpenFolder: (UtilityFolderType) -> Unit,
    onNavigatePlans: () -> Unit = {},
    onOpenJournalToday: () -> Unit,
    onOpenJournal: (DailyJournalEntity) -> Unit = {},
    onToggleTaskDone: (TaskEntity) -> Unit = {},
    onOpenSearch: () -> Unit = {}
) {
    val isEn = state.isEnglish
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val zoneId = remember { ZoneId.systemDefault() }
    val currentMonth = remember { YearMonth.now() }
    val nf = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")) }

    var hasUsagePerm by remember { mutableStateOf(PhoneUsageRepository.hasUsageStatsPermission(context)) }
    var todayUsage by remember { mutableStateOf<DailyUsageSummary?>(null) }

    fun loadUsageIfAllowed() {
        val granted = PhoneUsageRepository.hasUsageStatsPermission(context)
        hasUsagePerm = granted
        if (granted) {
            scope.launch {
                todayUsage = PhoneUsageRepository.loadDailyUsage(context, dayOffset = 0, isEnglish = isEn)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                loadUsageIfAllowed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val monthExpenses = remember(state.expenses, currentMonth, zoneId) {
        state.expenses.filter { exp ->
            if (exp.note.startsWith("[PLANNED]")) return@filter false
            val ym = YearMonth.from(Instant.ofEpochMilli(exp.dateMillis).atZone(zoneId).toLocalDate())
            ym == currentMonth
        }
    }
    val expenseSparkBars = remember(state.expenses, zoneId) {
        val todayDate = LocalDate.now()
        val dailySums = (6 downTo 0).map { offset ->
            val d = todayDate.minusDays(offset.toLong())
            state.expenses
                .filter { !it.isIncome && !it.note.startsWith("[PLANNED]") && Instant.ofEpochMilli(it.dateMillis).atZone(zoneId).toLocalDate() == d }
                .sumOf { it.amount }
                .toFloat()
        }
        val maxVal = (dailySums.maxOrNull() ?: 0f).coerceAtLeast(1f)
        dailySums.map { (it / maxVal).coerceIn(0.08f, 1f) }
    }
    val usageSparkBars = remember(todayUsage) {
        val raw = todayUsage?.hourlyMillis ?: List(24) { 0L }
        val chunked = raw.chunked(3).take(8).map { it.sum().toFloat() }
        val maxVal = (chunked.maxOrNull() ?: 0f).coerceAtLeast(1f)
        if (chunked.isEmpty()) List(7) { 0.1f } else chunked.map { (it / maxVal).coerceIn(0.08f, 1f) }
    }
    val monthSpent = remember(monthExpenses) { monthExpenses.filter { !it.isIncome }.sumOf { it.amount } }
    val monthIncome = remember(monthExpenses) { monthExpenses.filter { it.isIncome }.sumOf { it.amount } }
    val noteCount = remember(state.notes) { state.notes.count { it.noteType == "NOTE" } }
    val snippetCount = remember(state.notes) { state.notes.count { it.noteType == "SNIPPET" } }
    val todayKey = remember { LocalDate.now().toString() }
    val hasTodayJournal = remember(state.journals, todayKey) { state.journals.any { it.dateKey == todayKey } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
    ) {
        // Quick Search Pill
        item(key = "space_search_pill") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = DaySpaceTheme.colors.surfaceSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(0.5.dp, DaySpaceTheme.colors.divider.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenSearch)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = DaySpaceTheme.colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isEn) "Search notes, journals, expenses, code..." else "Tìm ghi chú, nhật ký, chi tiêu, code...",
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Quick Glance Summary Strip (Monthly Spend + Today's Screen Time)
        item(key = "space_glance") {
            StaggeredItemReveal(index = 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SpaceGlanceTile(
                        icon = Icons.Filled.AccountBalanceWallet,
                        title = if (isEn) "This month" else "Chi tháng này",
                        value = "${nf.format(monthSpent)}đ",
                        subtitle = if (monthIncome > 0L) {
                            (if (isEn) "In: " else "Thu: ") + "${nf.format(monthIncome)}đ"
                        } else {
                            if (isEn) "${monthExpenses.size} entries" else "${monthExpenses.size} giao dịch"
                        },
                        accentColor = MaterialTheme.colorScheme.primary,
                        sparkBars = expenseSparkBars,
                        onClick = { onOpenFolder(UtilityFolderType.EXPENSES) },
                        modifier = Modifier.weight(1f)
                    )
                    SpaceGlanceTile(
                        icon = Icons.Filled.PhoneAndroid,
                        title = if (isEn) "Screen time" else "Dùng máy hôm nay",
                        value = if (hasUsagePerm) {
                            formatUsageDuration(todayUsage?.totalMillis ?: 0L, isEn)
                        } else {
                            if (isEn) "Grant" else "Cấp quyền"
                        },
                        subtitle = if (hasUsagePerm) {
                            if (isEn) "Tap for details" else "Chạm để xem chi tiết"
                        } else {
                            if (isEn) "Usage access" else "Quyền thống kê"
                        },
                        accentColor = Color(0xFF0EA5E9),
                        sparkBars = if (hasUsagePerm) usageSparkBars else emptyList(),
                        onClick = {
                            if (hasUsagePerm) {
                                onOpenFolder(UtilityFolderType.SCREEN_TIME)
                            } else {
                                PhoneUsageRepository.openUsageAccessSettings(context)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Section 1: Personal Space (Journals, Notes, Expenses)
        item(key = "section_personal") {
            OneDriveSectionHeader(title = if (isEn) "Personal" else "Cá nhân")
        }
        item(key = "personal_group") {
            StaggeredItemReveal(index = 1) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(0.5.dp, DaySpaceTheme.colors.divider.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                ) {
                    Column {
                        SpaceMenuRow(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = if (isEn) "Daily Journals" else "Nhật ký mỗi ngày",
                            subtitle = if (hasTodayJournal) {
                                if (isEn) "${state.journals.size} entries · Written today" else "${state.journals.size} trang · Đã viết hôm nay"
                            } else {
                                if (isEn) "${state.journals.size} entries · Tap to write" else "${state.journals.size} trang · Chưa viết hôm nay"
                            },
                            trailingActionLabel = if (isEn) "Write" else "Viết ngay",
                            onTrailingActionClick = onOpenJournalToday,
                            onClick = { onOpenFolder(UtilityFolderType.JOURNALS) }
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = DaySpaceTheme.colors.divider.copy(alpha = 0.65f),
                            modifier = Modifier.padding(start = 58.dp)
                        )
                        SpaceMenuRow(
                            icon = Icons.Filled.Description,
                            iconTint = DaySpaceTheme.colors.folderAmber,
                            title = if (isEn) "Notes" else "Ghi chú",
                            subtitle = if (isEn) "$noteCount notes" else "$noteCount ghi chú cá nhân",
                            onClick = { onOpenFolder(UtilityFolderType.NOTES) }
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = DaySpaceTheme.colors.divider.copy(alpha = 0.65f),
                            modifier = Modifier.padding(start = 58.dp)
                        )
                        SpaceMenuRow(
                            icon = Icons.Filled.AccountBalanceWallet,
                            iconTint = DaySpaceTheme.colors.success,
                            title = if (isEn) "Personal Expenses" else "Chi tiêu cá nhân",
                            subtitle = if (isEn) {
                                "${state.expenses.size} records · ${nf.format(monthSpent)}đ spent this month"
                            } else {
                                "${state.expenses.size} giao dịch · Tháng này chi ${nf.format(monthSpent)}đ"
                            },
                            onClick = { onOpenFolder(UtilityFolderType.EXPENSES) }
                        )
                    }
                }
            }
        }

        // Section 2: Tools & Analytics (Screen Time, Code Snippets, Dev Tools)
        item(key = "section_tools") {
            OneDriveSectionHeader(title = if (isEn) "Tools & Insights" else "Công cụ & Thống kê")
        }
        item(key = "tools_group") {
            StaggeredItemReveal(index = 2) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(0.5.dp, DaySpaceTheme.colors.divider.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                ) {
                    Column {
                        SpaceMenuRow(
                            icon = Icons.Filled.PhoneAndroid,
                            iconTint = Color(0xFF0EA5E9),
                            title = if (isEn) "Screen Time" else "Thời gian sử dụng",
                            subtitle = if (hasUsagePerm) {
                                val dur = formatUsageDuration(todayUsage?.totalMillis ?: 0L, isEn)
                                if (isEn) "$dur today" else "Hôm nay: $dur"
                            } else {
                                if (isEn) "Grant usage access to view stats" else "Bật quyền để theo dõi thời gian dùng máy"
                            },
                            onClick = { onOpenFolder(UtilityFolderType.SCREEN_TIME) }
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = DaySpaceTheme.colors.divider.copy(alpha = 0.65f),
                            modifier = Modifier.padding(start = 58.dp)
                        )
                        SpaceMenuRow(
                            icon = Icons.Filled.Code,
                            iconTint = Color(0xFF6366F1),
                            title = "Code Snippets",
                            subtitle = if (isEn) "$snippetCount saved snippets" else "$snippetCount đoạn mã đã lưu",
                            onClick = { onOpenFolder(UtilityFolderType.CODE_SNIPPETS) }
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = DaySpaceTheme.colors.divider.copy(alpha = 0.65f),
                            modifier = Modifier.padding(start = 58.dp)
                        )
                        SpaceMenuRow(
                            icon = Icons.Filled.DeveloperBoard,
                            iconTint = DaySpaceTheme.colors.textSecondary,
                            title = "Dev Tools",
                            subtitle = if (isEn) "JSON, Base64, Regex & Timestamp" else "JSON, Base64, Regex & Timestamp",
                            onClick = { onOpenFolder(UtilityFolderType.DEV_TOOLS) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpaceGlanceTile(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    sparkBars: List<Float> = emptyList(),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(0.5.dp, DaySpaceTheme.colors.divider.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = DaySpaceTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (sparkBars.isNotEmpty()) {
                    Canvas(
                        modifier = Modifier
                            .width(42.dp)
                            .height(18.dp)
                    ) {
                        val gap = 2.dp.toPx()
                        val barW = ((size.width - gap * (sparkBars.size - 1)) / sparkBars.size).coerceAtLeast(2f)
                        sparkBars.forEachIndexed { i, frac ->
                            val barH = (size.height * frac).coerceAtLeast(2.dp.toPx())
                            drawRoundRect(
                                color = if (i == sparkBars.lastIndex) accentColor else accentColor.copy(alpha = 0.35f),
                                topLeft = Offset(i * (barW + gap), size.height - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                            )
                        }
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = DaySpaceTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SpaceMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailingActionLabel: String? = null,
    onTrailingActionClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingActionLabel != null && onTrailingActionClick != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onTrailingActionClick)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = trailingActionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
