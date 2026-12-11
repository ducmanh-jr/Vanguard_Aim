package com.dayspace.app.presentation.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dayspace.app.data.usage.PhoneUsageRepository
import com.dayspace.app.domain.model.AppUsageItem
import com.dayspace.app.domain.model.DailyUsageSummary
import com.dayspace.app.domain.model.UsageEvaluation
import com.dayspace.app.domain.model.formatUsageDuration
import com.dayspace.app.ui.components.DaySpaceMotionSpecs
import com.dayspace.app.ui.components.LocalReduceMotion
import com.dayspace.app.ui.components.StaggeredItemReveal
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max

@Composable
fun PhoneUsageContent(
    isEnglish: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember { mutableStateOf(PhoneUsageRepository.hasUsageStatsPermission(context)) }
    var dayOffset by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf<DailyUsageSummary?>(null) }
    var selectedHour by remember { mutableStateOf<Int?>(null) }

    fun refreshUsage(targetOffset: Int = dayOffset) {
        if (!PhoneUsageRepository.hasUsageStatsPermission(context)) {
            hasPermission = false
            return
        }
        hasPermission = true
        isLoading = true
        scope.launch {
            summary = PhoneUsageRepository.loadDailyUsage(
                context = context,
                dayOffset = targetOffset,
                isEnglish = isEnglish
            )
            selectedHour = summary?.peakHour
            isLoading = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = PhoneUsageRepository.hasUsageStatsPermission(context)
                hasPermission = granted
                if (granted) {
                    refreshUsage(dayOffset)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasPermission, dayOffset) {
        if (hasPermission) {
            refreshUsage(dayOffset)
        }
    }

    if (!hasPermission) {
        UsagePermissionPrompt(
            isEnglish = isEnglish,
            onGrantClick = { PhoneUsageRepository.openUsageAccessSettings(context) }
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DaySelectorRow(
                dayOffset = dayOffset,
                dateLabel = summary?.dateLabel ?: if (isEnglish) "Today" else "Hôm nay",
                isEnglish = isEnglish,
                isLoading = isLoading,
                onSelectOffset = { newOffset ->
                    dayOffset = newOffset.coerceIn(0, 6)
                },
                onRefresh = { refreshUsage(dayOffset) }
            )
        }

        if (isLoading && summary == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 3.dp)
                }
            }
        }

        summary?.let { data ->
            item {
                DailyUsageSummaryCard(
                    summary = data,
                    isEnglish = isEnglish
                )
            }

            item {
                WakeSleepTimelineCard(
                    summary = data,
                    isEnglish = isEnglish
                )
            }

            item {
                HourlyBarChartCard(
                    summary = data,
                    selectedHour = selectedHour,
                    isEnglish = isEnglish,
                    onSelectHour = { hour -> selectedHour = hour }
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEnglish) "App usage breakdown" else "Chi tiết từng ứng dụng",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Text(
                        text = if (isEnglish) "${data.apps.size} apps" else "${data.apps.size} ứng dụng",
                        style = MaterialTheme.typography.labelMedium,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
            }

            if (data.apps.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = DaySpaceTheme.colors.surfaceSubtle
                    ) {
                        Text(
                            text = if (isEnglish) {
                                "No app usage recorded for this day yet."
                            } else {
                                "Chưa ghi nhận dữ liệu sử dụng ứng dụng trong ngày này."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = DaySpaceTheme.colors.textSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                val maxAppMillis = data.apps.firstOrNull()?.totalMillis?.coerceAtLeast(1L) ?: 1L
                itemsIndexed(data.apps, key = { _, app -> app.packageName }) { index, app ->
                    StaggeredItemReveal(index = index.coerceAtMost(12)) {
                        AppUsageRowCard(
                            app = app,
                            maxAppMillis = maxAppMillis,
                            isEnglish = isEnglish
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UsagePermissionPrompt(
    isEnglish: Boolean,
    onGrantClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (isEnglish) "Usage Access Required" else "Cần quyền Truy cập sử dụng",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = DaySpaceTheme.colors.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isEnglish) {
                "Allow Vanguard Aim to read daily app usage, hourly screen time, and screen on/off events to build your daily chart."
            } else {
                "Cấp quyền để ứng dụng đọc thời gian sử dụng từng app, biểu đồ theo giờ và ước tính giờ bật/tắt máy trong ngày."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = DaySpaceTheme.colors.textSecondary
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = onGrantClick) {
            Text(if (isEnglish) "Open Usage Access Settings" else "Mở cài đặt cấp quyền")
        }
    }
}

@Composable
private fun DaySelectorRow(
    dayOffset: Int,
    dateLabel: String,
    isEnglish: Boolean,
    isLoading: Boolean,
    onSelectOffset: (Int) -> Unit,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = dayOffset == 0,
                onClick = { onSelectOffset(0) },
                label = { Text(if (isEnglish) "Today" else "Hôm nay") }
            )
            FilterChip(
                selected = dayOffset == 1,
                onClick = { onSelectOffset(1) },
                label = { Text(if (isEnglish) "Yesterday" else "Hôm qua") }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onSelectOffset(dayOffset + 1) },
                enabled = dayOffset < 6
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = if (isEnglish) "Previous day" else "Ngày trước"
                )
            }
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = DaySpaceTheme.colors.textPrimary
            )
            IconButton(
                onClick = { onSelectOffset(dayOffset - 1) },
                enabled = dayOffset > 0
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = if (isEnglish) "Next day" else "Ngày sau"
                )
            }
            IconButton(onClick = onRefresh, enabled = !isLoading) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = if (isEnglish) "Refresh" else "Làm mới"
                )
            }
        }
    }
}

@Composable
private fun DailyUsageSummaryCard(
    summary: DailyUsageSummary,
    isEnglish: Boolean
) {
    val accentColor = when (summary.evaluation) {
        UsageEvaluation.LOW -> DaySpaceTheme.colors.success
        UsageEvaluation.MODERATE -> MaterialTheme.colorScheme.primary
        UsageEvaluation.HIGH -> DaySpaceTheme.colors.warning
        UsageEvaluation.EXCESSIVE -> MaterialTheme.colorScheme.error
    }
    val containerColor = if (summary.evaluation == UsageEvaluation.EXCESSIVE) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
    } else {
        DaySpaceTheme.colors.surfaceSubtle
    }
    val borderColor = if (summary.evaluation == UsageEvaluation.EXCESSIVE || summary.evaluation == UsageEvaluation.HIGH) {
        accentColor.copy(alpha = 0.35f)
    } else {
        DaySpaceTheme.colors.divider
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = containerColor
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEnglish) "Daily Screen Time" else "Tổng thời gian sử dụng",
                    style = MaterialTheme.typography.labelLarge,
                    color = DaySpaceTheme.colors.textSecondary
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (isEnglish) summary.evaluation.labelEn else summary.evaluation.labelVi,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatUsageDuration(summary.totalMillis, isEnglish),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = if (summary.evaluation == UsageEvaluation.EXCESSIVE) accentColor else DaySpaceTheme.colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isEnglish) summary.evaluation.adviceEn else summary.evaluation.adviceVi,
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryMetricItem(
                    icon = Icons.Filled.Apps,
                    label = if (isEnglish) "App opens" else "Lượt mở app",
                    value = "${summary.totalLaunches}"
                )
                val peakText = summary.peakHour?.let { h ->
                    val endH = (h + 1) % 24
                    String.format("%02d:00–%02d:00", h, endH)
                } ?: "--:--"
                SummaryMetricItem(
                    icon = Icons.Filled.Schedule,
                    label = if (isEnglish) "Peak hour" else "Giờ cao điểm",
                    value = peakText
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = DaySpaceTheme.colors.textSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = DaySpaceTheme.colors.textPrimary
            )
        }
    }
}

@Composable
private fun WakeSleepTimelineCard(
    summary: DailyUsageSummary,
    isEnglish: Boolean
) {
    val zoneId = ZoneId.systemDefault()
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    fun formatClock(millis: Long?): String {
        if (millis == null) return "--:--"
        return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalTime().format(timeFormatter)
    }

    val wakeClock = formatClock(summary.wakeUpTimeMillis)
    val sleepClock = formatClock(summary.sleepTimeMillis)
    val sleepLabel = when {
        summary.dayOffset == 0 && isEnglish -> "Last screen off"
        summary.dayOffset == 0 -> "Tắt máy gần nhất"
        isEnglish -> "Last screen off (Sleep)"
        else -> "Tắt máy cuối (Ngủ)"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = DaySpaceTheme.colors.surfaceSubtle
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEnglish) "Wake & Sleep Rhythm" else "Sơ đồ Giờ dậy & Giờ ngủ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                summary.estimatedNightRestMillis?.let { restMs ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = if (isEnglish) {
                                "Night rest: ${formatUsageDuration(restMs, true)}"
                            } else {
                                "Nghỉ đêm: ${formatUsageDuration(restMs, false)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.WbSunny,
                        contentDescription = null,
                        tint = DaySpaceTheme.colors.folderAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isEnglish) "First screen on (Wake)" else "Mở máy đầu tiên (Dậy)",
                            style = MaterialTheme.typography.labelSmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                        Text(
                            text = wakeClock,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Bedtime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = sleepLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                        Text(
                            text = sleepClock,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 24h Day-Night Timeline Diagram
            val trackBg = DaySpaceTheme.colors.divider.copy(alpha = 0.6f)
            val activeColor = MaterialTheme.colorScheme.primary
            val wakeDotColor = DaySpaceTheme.colors.folderAmber
            val sleepDotColor = MaterialTheme.colorScheme.error

            val wakeFraction = summary.wakeUpTimeMillis?.let { millis ->
                val z = Instant.ofEpochMilli(millis).atZone(zoneId)
                ((z.hour * 60 + z.minute) / 1440f).coerceIn(0f, 1f)
            }
            val sleepFraction = summary.sleepTimeMillis?.let { millis ->
                val z = Instant.ofEpochMilli(millis).atZone(zoneId)
                ((z.hour * 60 + z.minute) / 1440f).coerceIn(0f, 1f)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                val barHeight = 8.dp.toPx()
                val centerY = size.height / 2f
                val topY = centerY - barHeight / 2f

                // Base 24h track
                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(0f, topY),
                    size = Size(size.width, barHeight),
                    cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                )

                // Active span between wake and last screen-off
                if (wakeFraction != null && sleepFraction != null && sleepFraction >= wakeFraction) {
                    val startX = wakeFraction * size.width
                    val endX = sleepFraction * size.width
                    drawRoundRect(
                        color = activeColor.copy(alpha = 0.45f),
                        topLeft = Offset(startX, topY),
                        size = Size((endX - startX).coerceAtLeast(barHeight), barHeight),
                        cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                    )
                }

                // Wake marker
                wakeFraction?.let { wf ->
                    val x = (wf * size.width).coerceIn(8.dp.toPx(), size.width - 8.dp.toPx())
                    drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(x, centerY))
                    drawCircle(color = wakeDotColor, radius = 5.dp.toPx(), center = Offset(x, centerY))
                }

                // Sleep / Last screen-off marker
                sleepFraction?.let { sf ->
                    val x = (sf * size.width).coerceIn(8.dp.toPx(), size.width - 8.dp.toPx())
                    drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(x, centerY))
                    drawCircle(color = sleepDotColor, radius = 5.dp.toPx(), center = Offset(x, centerY))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("0h", "6h", "12h", "18h", "24h").forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyBarChartCard(
    summary: DailyUsageSummary,
    selectedHour: Int?,
    isEnglish: Boolean,
    onSelectHour: (Int) -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val barProgress = remember(summary.dateLabel, summary.totalMillis) {
        List(24) { Animatable(if (reduceMotion) 1f else 0f) }
    }

    LaunchedEffect(summary.dateLabel, summary.totalMillis, reduceMotion) {
        if (reduceMotion) {
            barProgress.forEach { it.snapTo(1f) }
        } else {
            barProgress.forEachIndexed { index, anim ->
                launch {
                    delay(index * 12L)
                    anim.animateTo(1f, DaySpaceMotionSpecs.SoftSpring)
                }
            }
        }
    }

    val maxHourlyMinutes = max(
        30f,
        (summary.hourlyMillis.maxOrNull() ?: 0L) / 60_000f
    ).coerceAtMost(60f)

    val normalBarColor = MaterialTheme.colorScheme.primary
    val heavyBarColor = DaySpaceTheme.colors.warning
    val excessiveBarColor = MaterialTheme.colorScheme.error
    val gridColor = DaySpaceTheme.colors.divider

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = DaySpaceTheme.colors.surfaceSubtle
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEnglish) "Hourly usage (24h)" else "Biểu đồ theo giờ (24h)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                val detailText = selectedHour?.let { h ->
                    val mins = (summary.hourlyMillis.getOrNull(h) ?: 0L) / 60_000L
                    if (isEnglish) String.format("%02d:00 · %dm", h, mins) else String.format("%02d:00 · %dp", h, mins)
                } ?: if (isEnglish) "Tap a bar" else "Chạm vào cột"
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .pointerInput(summary.hourlyMillis) {
                        detectTapGestures { offset ->
                            val hour = ((offset.x / size.width) * 24f).toInt().coerceIn(0, 23)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectHour(hour)
                        }
                    }
            ) {
                val chartHeight = size.height
                val slotWidth = size.width / 24f
                val barWidth = (slotWidth * 0.58f).coerceAtLeast(4.dp.toPx())

                // Horizontal reference lines (50% and 100%)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, chartHeight * 0.5f),
                    end = Offset(size.width, chartHeight * 0.5f),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, chartHeight),
                    end = Offset(size.width, chartHeight),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )

                for (h in 0 until 24) {
                    val minutes = (summary.hourlyMillis.getOrNull(h) ?: 0L) / 60_000f
                    val normalized = (minutes / maxHourlyMinutes).coerceIn(0f, 1f)
                    val animFactor = barProgress[h].value
                    val barHeight = (normalized * chartHeight * animFactor)
                    val left = h * slotWidth + (slotWidth - barWidth) / 2f
                    val isSelected = selectedHour == h

                    val baseColor = when {
                        minutes >= 50f -> excessiveBarColor
                        minutes >= 35f -> heavyBarColor
                        else -> normalBarColor
                    }
                    val finalColor = if (isSelected) baseColor else baseColor.copy(alpha = 0.72f)

                    if (barHeight > 0f) {
                        drawRoundRect(
                            color = finalColor,
                            topLeft = Offset(left, chartHeight - barHeight),
                            size = Size(barWidth, barHeight.coerceAtLeast(3.dp.toPx())),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    } else if (isSelected) {
                        drawRoundRect(
                            color = gridColor,
                            topLeft = Offset(left, chartHeight - 3.dp.toPx()),
                            size = Size(barWidth, 3.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("0h", "6h", "12h", "18h", "23h").forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun AppUsageRowCard(
    app: AppUsageItem,
    maxAppMillis: Long,
    isEnglish: Boolean
) {
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val iconBitmap: ImageBitmap? = remember(app.packageName) {
        PhoneUsageRepository.loadAppIconBitmap(context, app.packageName)
    }

    val targetProgress = (app.totalMillis.toFloat() / maxAppMillis.toFloat()).coerceIn(0.03f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = if (reduceMotion) tween(0) else tween(450),
        label = "appUsageBar"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DaySpaceTheme.colors.surfaceSubtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.appName,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = DaySpaceTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatUsageDuration(app.totalMillis, isEnglish),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = DaySpaceTheme.colors.divider.copy(alpha = 0.5f)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (isEnglish) {
                        "${app.sharePercent}% · ${app.launchCount} opens"
                    } else {
                        "${app.sharePercent}% · ${app.launchCount} lần mở"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
            }
        }
    }
}
