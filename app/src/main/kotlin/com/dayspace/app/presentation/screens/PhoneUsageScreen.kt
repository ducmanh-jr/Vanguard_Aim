package com.dayspace.app.presentation.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.dayspace.app.domain.model.WeeklyUsageSummary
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
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private enum class HourlyChartMode {
    BAR_24H,
    RADIAL_CLOCK
}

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
    var weeklySummary by remember { mutableStateOf<WeeklyUsageSummary?>(null) }
    var selectedHour by remember { mutableStateOf<Int?>(null) }
    var chartMode by remember { mutableStateOf(HourlyChartMode.BAR_24H) }

    fun refreshUsage(targetOffset: Int = dayOffset, reloadWeekly: Boolean = false) {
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
            if (reloadWeekly || weeklySummary == null) {
                weeklySummary = PhoneUsageRepository.loadWeeklyUsage(
                    context = context,
                    isEnglish = isEnglish
                )
            }
            isLoading = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = PhoneUsageRepository.hasUsageStatsPermission(context)
                hasPermission = granted
                if (granted) {
                    refreshUsage(dayOffset, reloadWeekly = true)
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
                onRefresh = { refreshUsage(dayOffset, reloadWeekly = true) }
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
                DailyUsageDonutSummaryCard(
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
                HourlyChartCard(
                    summary = data,
                    selectedHour = selectedHour,
                    chartMode = chartMode,
                    isEnglish = isEnglish,
                    onSelectHour = { hour -> selectedHour = hour },
                    onChangeChartMode = { mode -> chartMode = mode }
                )
            }

            weeklySummary?.let { weekly ->
                item {
                    WeeklyTrendsCard(
                        weekly = weekly,
                        selectedDayOffset = dayOffset,
                        isEnglish = isEnglish,
                        onSelectDayOffset = { offset -> dayOffset = offset }
                    )
                }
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
private fun DailyUsageDonutSummaryCard(
    summary: DailyUsageSummary,
    isEnglish: Boolean
) {
    val reduceMotion = LocalReduceMotion.current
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

    val donutAnim = remember(summary.dateLabel, summary.totalMillis) {
        Animatable(if (reduceMotion) 1f else 0f)
    }
    LaunchedEffect(summary.dateLabel, summary.totalMillis, reduceMotion) {
        if (reduceMotion) {
            donutAnim.snapTo(1f)
        } else {
            donutAnim.animateTo(1f, DaySpaceMotionSpecs.SoftSpring)
        }
    }

    // Build Top 4 + Other slices
    val slicePalette = listOf(
        MaterialTheme.colorScheme.primary,
        DaySpaceTheme.colors.success,
        DaySpaceTheme.colors.folderAmber,
        DaySpaceTheme.colors.warning,
        DaySpaceTheme.colors.textSecondary.copy(alpha = 0.45f)
    )
    val topApps = summary.apps.take(4)
    val otherMillis = summary.apps.drop(4).sumOf { it.totalMillis }
    val slices = buildList {
        topApps.forEachIndexed { idx, app ->
            add(Triple(app.appName, app.totalMillis, slicePalette[idx]))
        }
        if (otherMillis > 0L) {
            add(Triple(if (isEnglish) "Other" else "Khác", otherMillis, slicePalette[4]))
        }
    }
    val trackFallback = DaySpaceTheme.colors.divider.copy(alpha = 0.45f)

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

            Spacer(modifier = Modifier.height(14.dp))

            // Donut + Scaled-up Number + Top App Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(126.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 14.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        if (slices.isEmpty() || summary.totalMillis <= 0L) {
                            drawArc(
                                color = trackFallback,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        } else {
                            var startAngle = -90f
                            val totalFloat = summary.totalMillis.toFloat().coerceAtLeast(1f)
                            slices.forEach { (_, millis, color) ->
                                val sweep = (millis / totalFloat) * 360f * donutAnim.value
                                if (sweep > 0.5f) {
                                    drawArc(
                                        color = color,
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - 1.5f).coerceAtLeast(0.5f),
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                    )
                                }
                                startAngle += sweep
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatUsageDuration(summary.totalMillis, isEnglish),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.evaluation == UsageEvaluation.EXCESSIVE) {
                                accentColor
                            } else {
                                DaySpaceTheme.colors.textPrimary
                            }
                        )
                        Text(
                            text = summary.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (slices.isEmpty()) {
                        Text(
                            text = if (isEnglish) "No activity yet" else "Chưa có dữ liệu",
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    } else {
                        slices.forEach { (name, millis, color) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DaySpaceTheme.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = formatUsageDuration(millis, isEnglish),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DaySpaceTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bullet Graph: 0h -> 8h scale with 2h / 4h (target) / 6h qualitative bands
            BulletThresholdBar(
                totalMillis = summary.totalMillis,
                accentColor = accentColor,
                isEnglish = isEnglish
            )

            Spacer(modifier = Modifier.height(8.dp))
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
private fun BulletThresholdBar(
    totalMillis: Long,
    accentColor: Color,
    isEnglish: Boolean
) {
    val reduceMotion = LocalReduceMotion.current
    val maxScaleHours = 8f
    val currentHours = (totalMillis / 3_600_000f).coerceIn(0f, maxScaleHours)
    val animatedFraction by animateFloatAsState(
        targetValue = currentHours / maxScaleHours,
        animationSpec = if (reduceMotion) tween(0) else tween(500),
        label = "bulletProgress"
    )
    val goodColor = DaySpaceTheme.colors.success.copy(alpha = 0.16f)
    val modColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val warnColor = DaySpaceTheme.colors.warning.copy(alpha = 0.16f)
    val errColor = MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
    val tickColor = DaySpaceTheme.colors.textPrimary.copy(alpha = 0.7f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isEnglish) "Daily limit gauge (Target: 4h)" else "Thanh ngưỡng ngày (Mục tiêu: 4g)",
                style = MaterialTheme.typography.labelSmall,
                color = DaySpaceTheme.colors.textSecondary
            )
            Text(
                text = if (isEnglish) "0h · 2h · 4h · 6h · 8h+" else "0g · 2g · 4g · 6g · 8g+",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = DaySpaceTheme.colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
            val h = 10.dp.toPx()
            val top = (size.height - h) / 2f
            val q = size.width / 4f // each 2h band = 25%

            drawRoundRect(
                color = goodColor,
                topLeft = Offset(0f, top),
                size = Size(q, h),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRect(color = modColor, topLeft = Offset(q, top), size = Size(q, h))
            drawRect(color = warnColor, topLeft = Offset(q * 2f, top), size = Size(q, h))
            drawRoundRect(
                color = errColor,
                topLeft = Offset(q * 3f, top),
                size = Size(q, h),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // Actual usage inner bar
            val actualW = (animatedFraction * size.width).coerceAtLeast(if (totalMillis > 0L) 4.dp.toPx() else 0f)
            if (actualW > 0f) {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(0f, top + 2.dp.toPx()),
                    size = Size(actualW, h - 4.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }

            // Target vertical tick at 4h (50%)
            val targetX = size.width * 0.5f
            drawLine(
                color = tickColor,
                start = Offset(targetX, 0f),
                end = Offset(targetX, size.height),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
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

            val trackBg = DaySpaceTheme.colors.divider.copy(alpha = 0.6f)
            val activeColor = MaterialTheme.colorScheme.primary
            val wakeDotColor = DaySpaceTheme.colors.folderAmber
            val sleepDotColor = MaterialTheme.colorScheme.error

            val wakeFraction = summary.wakeUpTimeMillis?.let { millis ->
                val z = Instant.ofEpochMilli(millis).atZone(zoneId)
                val minsSince6am = ((z.hour - 6 + 24) % 24) * 60 + z.minute
                (minsSince6am / 1440f).coerceIn(0f, 1f)
            }
            val sleepFraction = summary.sleepTimeMillis?.let { millis ->
                val z = Instant.ofEpochMilli(millis).atZone(zoneId)
                val minsSince6am = ((z.hour - 6 + 24) % 24) * 60 + z.minute
                (minsSince6am / 1440f).coerceIn(0f, 1f)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                val barHeight = 8.dp.toPx()
                val centerY = size.height / 2f
                val topY = centerY - barHeight / 2f

                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(0f, topY),
                    size = Size(size.width, barHeight),
                    cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                )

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

                wakeFraction?.let { wf ->
                    val x = (wf * size.width).coerceIn(8.dp.toPx(), size.width - 8.dp.toPx())
                    drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(x, centerY))
                    drawCircle(color = wakeDotColor, radius = 5.dp.toPx(), center = Offset(x, centerY))
                }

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
                listOf("6h", "12h", "18h", "0h", "6h").forEach { label ->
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
private fun HourlyChartCard(
    summary: DailyUsageSummary,
    selectedHour: Int?,
    chartMode: HourlyChartMode,
    isEnglish: Boolean,
    onSelectHour: (Int) -> Unit,
    onChangeChartMode: (HourlyChartMode) -> Unit
) {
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
                    text = if (isEnglish) "24h Activity" else "Hoạt động 24 giờ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                val detailText = selectedHour?.let { h ->
                    val bucket = (h - 6 + 24) % 24
                    val mins = (summary.hourlyMillis.getOrNull(bucket) ?: 0L) / 60_000L
                    if (isEnglish) String.format("%02d:00 · %dm", h, mins) else String.format("%02d:00 · %dp", h, mins)
                } ?: if (isEnglish) "Tap to inspect" else "Chạm để xem"
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = chartMode == HourlyChartMode.BAR_24H,
                    onClick = { onChangeChartMode(HourlyChartMode.BAR_24H) },
                    label = { Text(if (isEnglish) "Bar 24h" else "Biểu đồ cột") }
                )
                FilterChip(
                    selected = chartMode == HourlyChartMode.RADIAL_CLOCK,
                    onClick = { onChangeChartMode(HourlyChartMode.RADIAL_CLOCK) },
                    label = { Text(if (isEnglish) "24h Clock" else "Đồng hồ 24h") }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = chartMode,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "hourlyChartMode"
            ) { mode ->
                when (mode) {
                    HourlyChartMode.BAR_24H -> HourlyBarCanvas(
                        summary = summary,
                        selectedHour = selectedHour,
                        onSelectHour = onSelectHour
                    )
                    HourlyChartMode.RADIAL_CLOCK -> RadialClockCanvas(
                        summary = summary,
                        selectedHour = selectedHour,
                        isEnglish = isEnglish,
                        onSelectHour = onSelectHour
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyBarCanvas(
    summary: DailyUsageSummary,
    selectedHour: Int?,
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

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "60p / 30p",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = DaySpaceTheme.colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .pointerInput(summary.hourlyMillis) {
                    detectTapGestures { offset ->
                        val bucket = ((offset.x / size.width) * 24f).toInt().coerceIn(0, 23)
                        val clockHour = (bucket + 6) % 24
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectHour(clockHour)
                    }
                }
        ) {
            val chartHeight = size.height
            val slotWidth = size.width / 24f
            val barWidth = (slotWidth * 0.58f).coerceAtLeast(4.dp.toPx())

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

            for (bucket in 0 until 24) {
                val clockHour = (bucket + 6) % 24
                val minutes = (summary.hourlyMillis.getOrNull(bucket) ?: 0L) / 60_000f
                val normalized = (minutes / maxHourlyMinutes).coerceIn(0f, 1f)
                val animFactor = barProgress[bucket].value
                val barHeight = normalized * chartHeight * animFactor
                val left = bucket * slotWidth + (slotWidth - barWidth) / 2f
                val isSelected = selectedHour == clockHour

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
            listOf("6h", "12h", "18h", "0h", "5h").forEach { label ->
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

@Composable
private fun RadialClockCanvas(
    summary: DailyUsageSummary,
    selectedHour: Int?,
    isEnglish: Boolean,
    onSelectHour: (Int) -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val zoneId = ZoneId.systemDefault()
    val radialAnim = remember(summary.dateLabel, summary.totalMillis) {
        Animatable(if (reduceMotion) 1f else 0f)
    }
    LaunchedEffect(summary.dateLabel, summary.totalMillis, reduceMotion) {
        if (reduceMotion) {
            radialAnim.snapTo(1f)
        } else {
            radialAnim.animateTo(1f, DaySpaceMotionSpecs.SoftSpring)
        }
    }

    val maxMinutes = max(30f, (summary.hourlyMillis.maxOrNull() ?: 0L) / 60_000f).coerceAtMost(60f)
    val normalColor = MaterialTheme.colorScheme.primary
    val heavyColor = DaySpaceTheme.colors.warning
    val excessiveColor = MaterialTheme.colorScheme.error
    val ringColor = DaySpaceTheme.colors.divider
    val wakeColor = DaySpaceTheme.colors.folderAmber
    val sleepColor = MaterialTheme.colorScheme.error

    val wakeHourFloat = summary.wakeUpTimeMillis?.let { ms ->
        val z = Instant.ofEpochMilli(ms).atZone(zoneId)
        z.hour + z.minute / 60f
    }
    val sleepHourFloat = summary.sleepTimeMillis?.let { ms ->
        val z = Instant.ofEpochMilli(ms).atZone(zoneId)
        z.hour + z.minute / 60f
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(216.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(summary.hourlyMillis) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val angleRad = atan2(offset.y - cy, offset.x - cx) + (PI / 2.0)
                            val normalized = ((angleRad % (2 * PI)) + (2 * PI)) % (2 * PI)
                            val hour = ((normalized / (2 * PI)) * 24.0).toInt().coerceIn(0, 23)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectHour(hour)
                        }
                    }
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val innerR = size.minDimension * 0.24f
                val maxBarR = size.minDimension * 0.22f

                // Reference rings
                drawCircle(
                    color = ringColor.copy(alpha = 0.6f),
                    radius = innerR,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.35f),
                    radius = innerR + maxBarR,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                for (h in 0 until 24) {
                    val bucket = (h - 6 + 24) % 24
                    val angleDeg = h * 15.0 - 90.0
                    val rad = Math.toRadians(angleDeg)
                    val minutes = (summary.hourlyMillis.getOrNull(bucket) ?: 0L) / 60_000f
                    val len = (minutes / maxMinutes).coerceIn(0f, 1f) * maxBarR * radialAnim.value
                    val isSelected = selectedHour == h

                    val baseColor = when {
                        minutes >= 50f -> excessiveColor
                        minutes >= 35f -> heavyColor
                        else -> normalColor
                    }
                    val strokeColor = if (minutes > 0f) {
                        if (isSelected) baseColor else baseColor.copy(alpha = 0.72f)
                    } else {
                        ringColor.copy(alpha = 0.4f)
                    }

                    val start = Offset(
                        center.x + (innerR * cos(rad)).toFloat(),
                        center.y + (innerR * sin(rad)).toFloat()
                    )
                    val endR = innerR + len.coerceAtLeast(3.dp.toPx())
                    val end = Offset(
                        center.x + (endR * cos(rad)).toFloat(),
                        center.y + (endR * sin(rad)).toFloat()
                    )
                    drawLine(
                        color = strokeColor,
                        start = start,
                        end = end,
                        strokeWidth = if (isSelected) 7.dp.toPx() else 5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Wake & Sleep markers on inner ring
                wakeHourFloat?.let { wh ->
                    val rad = Math.toRadians(wh * 15.0 - 90.0)
                    val pos = Offset(
                        center.x + ((innerR - 6.dp.toPx()) * cos(rad)).toFloat(),
                        center.y + ((innerR - 6.dp.toPx()) * sin(rad)).toFloat()
                    )
                    drawCircle(color = wakeColor, radius = 4.5.dp.toPx(), center = pos)
                }
                sleepHourFloat?.let { sh ->
                    val rad = Math.toRadians(sh * 15.0 - 90.0)
                    val pos = Offset(
                        center.x + ((innerR - 6.dp.toPx()) * cos(rad)).toFloat(),
                        center.y + ((innerR - 6.dp.toPx()) * sin(rad)).toFloat()
                    )
                    drawCircle(color = sleepColor, radius = 4.5.dp.toPx(), center = pos)
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatUsageDuration(summary.totalMillis, isEnglish),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                Text(
                    text = "0h · 12h",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = DaySpaceTheme.colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClockLegendDot(wakeColor, if (isEnglish) "Wake" else "Giờ dậy")
            ClockLegendDot(sleepColor, if (isEnglish) "Last off" else "Tắt máy")
            ClockLegendDot(normalColor, if (isEnglish) "Screen" else "Hoạt động")
        }
    }
}

@Composable
private fun ClockLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DaySpaceTheme.colors.textSecondary
        )
    }
}

@Composable
private fun WeeklyTrendsCard(
    weekly: WeeklyUsageSummary,
    selectedDayOffset: Int,
    isEnglish: Boolean,
    onSelectDayOffset: (Int) -> Unit
) {
    val goodColor = DaySpaceTheme.colors.success
    val overColor = MaterialTheme.colorScheme.error
    val spanColor = MaterialTheme.colorScheme.primary
    val gridColor = DaySpaceTheme.colors.divider
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val nightBgColor = if (isDark) {
        Color(0xFF818CF8).copy(alpha = 0.13f)
    } else {
        Color(0xFF4F46E5).copy(alpha = 0.07f)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(weekly.days.size) {
        if (weekly.days.isNotEmpty()) {
            listState.scrollToItem((weekly.days.size - 1).coerceAtLeast(0))
        }
    }

    val chartHeight = 168.dp
    val winBarHeight = 28.dp

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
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
                    text = if (isEnglish) "Usage Rhythm History" else "Lịch sử nhịp sử dụng",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                val recent7 = weekly.days.takeLast(7)
                val metDays = recent7.count { it.totalMillis in 1..weekly.targetMillis }
                Text(
                    text = if (isEnglish) "$metDays/${recent7.size} under 4h" else "$metDays/${recent7.size} ngày đạt (<4g)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = goodColor
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEnglish) {
                        "Screen-on blocks (6am–6am) · Swipe left for history"
                    } else {
                        "Khoảng bật – tắt máy (6h–6h) · Kéo sang trái xem lịch sử"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                // Fixed Y-axis time labels on the left (6h -> 6h next day)
                Column(
                    modifier = Modifier.width(30.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Spacer(modifier = Modifier.height(winBarHeight + 6.dp))
                    Box(modifier = Modifier.height(chartHeight)) {
                        val timeMarkers = listOf(
                            0f to "6h",
                            0.25f to "12h",
                            0.50f to "18h",
                            (16f / 24f) to "22h",
                            0.75f to "0h",
                            1.0f to "6h"
                        )
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End
                        ) {
                            // Render 6h, 12h, 18h, 22h, 0h, 6h aligned cleanly
                            Text("6h", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = DaySpaceTheme.colors.textSecondary)
                            Text("12h", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = DaySpaceTheme.colors.textSecondary)
                            Text("18h", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = DaySpaceTheme.colors.textSecondary)
                            Text("22h", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF6366F1))
                            Text("0h", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = DaySpaceTheme.colors.textSecondary)
                            Text("6h", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = DaySpaceTheme.colors.textSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Horizontally scrollable day columns (oldest on left -> Today on right)
                LazyRow(
                    state = listState,
                    modifier = Modifier.weight(1f)
                ) {
                    items(weekly.days, key = { it.dayOffset }) { day ->
                        val isSelected = day.dayOffset == selectedDayOffset
                        Column(
                            modifier = Modifier
                                .width(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectDayOffset(day.dayOffset) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Mini win/loss bar above timeline
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(winBarHeight)
                            ) {
                                val midY = size.height / 2f
                                drawLine(
                                    color = gridColor.copy(alpha = 0.65f),
                                    start = Offset(0f, midY),
                                    end = Offset(size.width, midY),
                                    strokeWidth = 0.75.dp.toPx()
                                )
                                if (day.totalMillis > 0L) {
                                    val isWin = day.totalMillis <= weekly.targetMillis
                                    val barW = 12.dp.toPx()
                                    val x = (size.width - barW) / 2f
                                    val h = 10.dp.toPx()
                                    drawRoundRect(
                                        color = if (isWin) goodColor else overColor,
                                        topLeft = Offset(x, if (isWin) midY - h else midY),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // 6h -> 6h vertical screen-on/off column with night-zone tint after 22:00
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(chartHeight)
                            ) {
                                val nightTopY = size.height * (16f / 24f) // 22:00 (10 PM)
                                // Subtle background tint after 22:00 (not changing column bar color)
                                drawRect(
                                    color = nightBgColor,
                                    topLeft = Offset(0f, nightTopY),
                                    size = Size(size.width, size.height - nightTopY)
                                )

                                // Grid lines at 6h, 12h, 18h, 0h, 6h
                                listOf(0f, 0.25f, 0.50f, 0.75f, 1f).forEach { frac ->
                                    val y = size.height * frac
                                    drawLine(
                                        color = gridColor.copy(alpha = 0.55f),
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 0.75.dp.toPx()
                                    )
                                }
                                // 22:00 marker line
                                drawLine(
                                    color = Color(0xFF6366F1).copy(alpha = 0.35f),
                                    start = Offset(0f, nightTopY),
                                    end = Offset(size.width, nightTopY),
                                    strokeWidth = 1.dp.toPx()
                                )

                                val barW = 12.dp.toPx()
                                val x = (size.width - barW) / 2f
                                val activeColor = if (isSelected) spanColor else spanColor.copy(alpha = 0.62f)

                                if (day.activeIntervals.isNotEmpty()) {
                                    day.activeIntervals.forEach { interval ->
                                        val topY = (interval.startHourOffset / 24f).coerceIn(0f, 1f) * size.height
                                        val bottomY = (interval.endHourOffset / 24f).coerceIn(0f, 1f) * size.height
                                        val segH = (bottomY - topY).coerceAtLeast(3.dp.toPx())
                                        drawRoundRect(
                                            color = activeColor,
                                            topLeft = Offset(x, topY),
                                            size = Size(barW, segH),
                                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                        )
                                    }
                                } else {
                                    val wake = day.wakeHourFloat
                                    val sleep = day.sleepHourFloat
                                    if (wake != null && sleep != null && sleep >= wake) {
                                        val topY = (wake / 24f).coerceIn(0f, 1f) * size.height
                                        val bottomY = (sleep / 24f).coerceIn(0f, 1f) * size.height
                                        val spanH = (bottomY - topY).coerceAtLeast(5.dp.toPx())
                                        drawRoundRect(
                                            color = activeColor,
                                            topLeft = Offset(x, topY),
                                            size = Size(barW, spanH),
                                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = day.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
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
