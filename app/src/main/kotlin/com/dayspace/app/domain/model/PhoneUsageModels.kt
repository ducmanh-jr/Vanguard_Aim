package com.dayspace.app.domain.model

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class UsageEvaluation(
    val labelVi: String,
    val labelEn: String,
    val adviceVi: String,
    val adviceEn: String
) {
    LOW(
        labelVi = "Tốt (Cân bằng)",
        labelEn = "Good (Balanced)",
        adviceVi = "Thời gian dùng điện thoại hôm nay rất cân bằng.",
        adviceEn = "Your phone usage today is well balanced."
    ),
    MODERATE(
        labelVi = "Bình thường",
        labelEn = "Moderate",
        adviceVi = "Mức sử dụng hợp lý, chú ý nghỉ mắt định kỳ.",
        adviceEn = "Reasonable usage; remember to take regular eye breaks."
    ),
    HIGH(
        labelVi = "Hơi nhiều",
        labelEn = "High",
        adviceVi = "Thời gian dùng màn hình khá cao (4–6 giờ), nên giảm bớt app giải trí.",
        adviceEn = "Screen time is getting high (4–6h); consider limiting distracting apps."
    ),
    EXCESSIVE(
        labelVi = "Quá nhiều",
        labelEn = "Excessive",
        adviceVi = "Vượt 6 giờ sử dụng trong ngày — hãy đặt máy xuống và nghỉ ngơi.",
        adviceEn = "Exceeded 6 hours today — take a break away from the screen."
    )
}

enum class RawUsageEventType {
    FOREGROUND,
    BACKGROUND,
    SCREEN_ON,
    SCREEN_OFF
}

data class RawUsageEvent(
    val packageName: String,
    val timestampMillis: Long,
    val eventType: RawUsageEventType
)

data class AppUsageItem(
    val packageName: String,
    val appName: String,
    val totalMillis: Long,
    val launchCount: Int,
    val sharePercent: Int
)

data class ActiveHourInterval(
    val startHourOffset: Float,
    val endHourOffset: Float
)

data class DailySpanEntry(
    val dayOffset: Int,
    val shortLabel: String,
    val totalMillis: Long,
    val wakeHourFloat: Float?,
    val sleepHourFloat: Float?,
    val activeIntervals: List<ActiveHourInterval> = emptyList(),
    val evaluation: UsageEvaluation
)

data class WeeklyUsageSummary(
    val days: List<DailySpanEntry>,
    val targetMillis: Long = 4 * 60 * 60 * 1000L
)

data class DailyUsageSummary(
    val dateLabel: String,
    val dayOffset: Int,
    val totalMillis: Long,
    val totalLaunches: Int,
    val peakHour: Int?,
    val peakHourMillis: Long,
    val hourlyMillis: List<Long>,
    val apps: List<AppUsageItem>,
    val evaluation: UsageEvaluation,
    val wakeUpTimeMillis: Long? = null,
    val sleepTimeMillis: Long? = null,
    val prevNightSleepMillis: Long? = null,
    val estimatedNightRestMillis: Long? = null,
    val activeIntervals: List<ActiveHourInterval> = emptyList()
)

object PhoneUsageAggregator {
    private const val TWO_HOURS_MS = 2 * 60 * 60 * 1000L
    private const val FOUR_HOURS_MS = 4 * 60 * 60 * 1000L
    private const val SIX_HOURS_MS = 6 * 60 * 60 * 1000L
    private const val MIN_MEANINGFUL_APP_MS = 1_000L
    private const val MIN_NIGHT_REST_MS = 2 * 60 * 60 * 1000L

    fun aggregateDailyUsage(
        events: List<RawUsageEvent>,
        dayStartMillis: Long,
        dayEndMillis: Long,
        dayOffset: Int,
        dateLabel: String,
        zoneId: ZoneId,
        excludedPackages: Set<String> = emptySet(),
        appNames: Map<String, String> = emptyMap()
    ): DailyUsageSummary {
        if (dayEndMillis <= dayStartMillis) {
            return emptySummary(dateLabel, dayOffset)
        }

        val sortedEvents = events.sortedBy { it.timestampMillis }
        val activeStartByPkg = mutableMapOf<String, Long>()
        val totalByPkg = mutableMapOf<String, Long>()
        val launchesByPkg = mutableMapOf<String, Int>()
        val hourlyMillis = LongArray(24)
        val rawActiveSpans = mutableListOf<Pair<Long, Long>>()

        fun recordSession(pkg: String, rawStart: Long, rawEnd: Long) {
            if (pkg in excludedPackages) return
            val clampedStart = max(rawStart, dayStartMillis)
            val clampedEnd = min(rawEnd, dayEndMillis)
            if (clampedEnd <= clampedStart) return

            val duration = clampedEnd - clampedStart
            totalByPkg[pkg] = (totalByPkg[pkg] ?: 0L) + duration
            if (duration >= MIN_MEANINGFUL_APP_MS) {
                rawActiveSpans += clampedStart to clampedEnd
            }
            distributeAcrossHours(
                startMillis = clampedStart,
                endMillis = clampedEnd,
                dayStartMillis = dayStartMillis,
                zoneId = zoneId,
                hourlyMillis = hourlyMillis
            )
        }

        for (event in sortedEvents) {
            if (event.timestampMillis > dayEndMillis) break
            when (event.eventType) {
                RawUsageEventType.FOREGROUND -> {
                    if (event.packageName !in excludedPackages) {
                        if (!activeStartByPkg.containsKey(event.packageName)) {
                            activeStartByPkg[event.packageName] = event.timestampMillis
                        }
                        if (event.timestampMillis >= dayStartMillis) {
                            launchesByPkg[event.packageName] = (launchesByPkg[event.packageName] ?: 0) + 1
                        }
                    }
                }
                RawUsageEventType.BACKGROUND -> {
                    val start = activeStartByPkg.remove(event.packageName)
                    if (start != null) {
                        recordSession(event.packageName, start, event.timestampMillis)
                    }
                }
                RawUsageEventType.SCREEN_OFF -> {
                    val openEntries = activeStartByPkg.entries.toList()
                    activeStartByPkg.clear()
                    for ((pkg, start) in openEntries) {
                        recordSession(pkg, start, event.timestampMillis)
                    }
                }
                RawUsageEventType.SCREEN_ON -> Unit
            }
        }

        // Close any still-open foreground session at dayEndMillis
        for ((pkg, start) in activeStartByPkg) {
            recordSession(pkg, start, dayEndMillis)
        }

        val filteredApps = totalByPkg.entries
            .filter { it.value >= MIN_MEANINGFUL_APP_MS }
            .sortedByDescending { it.value }

        val totalMillis = filteredApps.sumOf { it.value }
        val totalLaunches = filteredApps.sumOf { launchesByPkg[it.key] ?: 0 }

        val appItems = filteredApps.map { (pkg, millis) ->
            val share = if (totalMillis > 0L) {
                ((millis.toDouble() / totalMillis.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            AppUsageItem(
                packageName = pkg,
                appName = appNames[pkg] ?: pkg.substringAfterLast('.'),
                totalMillis = millis,
                launchCount = launchesByPkg[pkg] ?: 0,
                sharePercent = share
            )
        }

        var peakBucket: Int? = null
        var peakHourMillis = 0L
        for (bucket in 0 until 24) {
            if (hourlyMillis[bucket] > peakHourMillis) {
                peakHourMillis = hourlyMillis[bucket]
                peakBucket = bucket
            }
        }
        val peakHour = peakBucket?.let { (it + 6) % 24 }

        val evaluation = when {
            totalMillis < TWO_HOURS_MS -> UsageEvaluation.LOW
            totalMillis < FOUR_HOURS_MS -> UsageEvaluation.MODERATE
            totalMillis < SIX_HOURS_MS -> UsageEvaluation.HIGH
            else -> UsageEvaluation.EXCESSIVE
        }

        val wakeSleep = estimateWakeAndSleep(
            sortedEvents = sortedEvents,
            dayStartMillis = dayStartMillis,
            dayEndMillis = dayEndMillis,
            zoneId = zoneId
        )

        val mergedIntervals = mergeActiveIntervals(
            spans = rawActiveSpans,
            dayStartMillis = dayStartMillis
        )

        return DailyUsageSummary(
            dateLabel = dateLabel,
            dayOffset = dayOffset,
            totalMillis = totalMillis,
            totalLaunches = totalLaunches,
            peakHour = peakHour,
            peakHourMillis = peakHourMillis,
            hourlyMillis = hourlyMillis.toList(),
            apps = appItems,
            evaluation = evaluation,
            wakeUpTimeMillis = wakeSleep.wakeUpTimeMillis,
            sleepTimeMillis = wakeSleep.sleepTimeMillis,
            prevNightSleepMillis = wakeSleep.prevNightSleepMillis,
            estimatedNightRestMillis = wakeSleep.estimatedNightRestMillis,
            activeIntervals = mergedIntervals
        )
    }

    private fun mergeActiveIntervals(
        spans: List<Pair<Long, Long>>,
        dayStartMillis: Long
    ): List<ActiveHourInterval> {
        if (spans.isEmpty()) return emptyList()
        val sorted = spans.sortedBy { it.first }
        val mergeGapMs = 6 * 60_000L // merge brief <6m screen-off pauses into one clean block
        val merged = mutableListOf<Pair<Long, Long>>()
        var curStart = sorted[0].first
        var curEnd = sorted[0].second
        for (i in 1 until sorted.size) {
            val (s, e) = sorted[i]
            if (s <= curEnd + mergeGapMs) {
                if (e > curEnd) curEnd = e
            } else {
                merged += curStart to curEnd
                curStart = s
                curEnd = e
            }
        }
        merged += curStart to curEnd
        return merged.map { (s, e) ->
            val startH = ((s - dayStartMillis) / 3_600_000.0).toFloat().coerceIn(0f, 24f)
            val endH = ((e - dayStartMillis) / 3_600_000.0).toFloat().coerceIn(startH, 24f)
            ActiveHourInterval(startHourOffset = startH, endHourOffset = endH)
        }
    }

    private data class WakeSleepResult(
        val wakeUpTimeMillis: Long?,
        val sleepTimeMillis: Long?,
        val prevNightSleepMillis: Long?,
        val estimatedNightRestMillis: Long?
    )

    private fun estimateWakeAndSleep(
        sortedEvents: List<RawUsageEvent>,
        dayStartMillis: Long,
        dayEndMillis: Long,
        zoneId: ZoneId
    ): WakeSleepResult {
        // dayStartMillis is 06:00 local time; check overnight gap starting from 18:00 the previous evening
        val prevEveningStartMillis = dayStartMillis - 12 * 60 * 60 * 1000L
        val noonMillis = dayStartMillis + 6 * 60 * 60 * 1000L
        val morningThresholdMillis = dayStartMillis - 2 * 60 * 60 * 1000L // 04:00 AM

        val wakeCandidates = sortedEvents.filter {
            it.timestampMillis in dayStartMillis..dayEndMillis &&
                (it.eventType == RawUsageEventType.SCREEN_ON || it.eventType == RawUsageEventType.FOREGROUND)
        }
        val screenOnCandidates = wakeCandidates.filter { it.eventType == RawUsageEventType.SCREEN_ON }
        val effectiveWakeEvents = screenOnCandidates.ifEmpty { wakeCandidates }

        val overnightEvents = sortedEvents.filter {
            it.timestampMillis in prevEveningStartMillis..min(dayEndMillis, noonMillis)
        }
        var bestSleepStart: Long? = null
        var bestWakeEnd: Long? = null
        var bestGap = 0L
        var lastOffMillis: Long? = null

        for (ev in overnightEvents) {
            when (ev.eventType) {
                RawUsageEventType.SCREEN_OFF, RawUsageEventType.BACKGROUND -> {
                    lastOffMillis = ev.timestampMillis
                }
                RawUsageEventType.SCREEN_ON, RawUsageEventType.FOREGROUND -> {
                    val off = lastOffMillis
                    if (off != null && ev.timestampMillis >= morningThresholdMillis) {
                        val gap = ev.timestampMillis - off
                        if (gap > bestGap) {
                            bestGap = gap
                            bestSleepStart = off
                            bestWakeEnd = ev.timestampMillis
                        }
                    }
                    lastOffMillis = null
                }
            }
        }

        val wakeUpTimeMillis = if (bestGap >= MIN_NIGHT_REST_MS && bestWakeEnd != null && bestWakeEnd >= dayStartMillis) {
            bestWakeEnd
        } else {
            effectiveWakeEvents.firstOrNull()?.timestampMillis
        }

        val prevNightSleepMillis = if (bestGap >= MIN_NIGHT_REST_MS) bestSleepStart else null
        val estimatedNightRestMillis = if (bestGap >= MIN_NIGHT_REST_MS) bestGap else null

        val sleepTimeMillis = sortedEvents
            .lastOrNull {
                it.timestampMillis in dayStartMillis..dayEndMillis &&
                    it.eventType == RawUsageEventType.SCREEN_OFF
            }?.timestampMillis
            ?: sortedEvents.lastOrNull {
                it.timestampMillis in dayStartMillis..dayEndMillis &&
                    it.eventType == RawUsageEventType.BACKGROUND
            }?.timestampMillis

        return WakeSleepResult(
            wakeUpTimeMillis = wakeUpTimeMillis,
            sleepTimeMillis = sleepTimeMillis,
            prevNightSleepMillis = prevNightSleepMillis,
            estimatedNightRestMillis = estimatedNightRestMillis
        )
    }

    private fun distributeAcrossHours(
        startMillis: Long,
        endMillis: Long,
        dayStartMillis: Long,
        zoneId: ZoneId,
        hourlyMillis: LongArray
    ) {
        var cursor = startMillis
        while (cursor < endMillis) {
            val zoned = Instant.ofEpochMilli(cursor).atZone(zoneId)
            // Bucket 0 = 06:00..07:00, ..., Bucket 18 = 00:00..01:00, ..., Bucket 23 = 05:00..06:00
            val bucket = ((zoned.hour - 6 + 24) % 24).coerceIn(0, 23)
            val nextHourStart = zoned.truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant().toEpochMilli()
            val sliceEnd = min(endMillis, nextHourStart)
            if (sliceEnd > cursor) {
                hourlyMillis[bucket] += (sliceEnd - cursor)
                cursor = sliceEnd
            } else {
                break
            }
        }
    }

    private fun emptySummary(dateLabel: String, dayOffset: Int) = DailyUsageSummary(
        dateLabel = dateLabel,
        dayOffset = dayOffset,
        totalMillis = 0L,
        totalLaunches = 0,
        peakHour = null,
        peakHourMillis = 0L,
        hourlyMillis = List(24) { 0L },
        apps = emptyList(),
        evaluation = UsageEvaluation.LOW
    )
}

fun formatUsageDuration(millis: Long, isEnglish: Boolean): String {
    if (millis <= 0L) return if (isEnglish) "0m" else "0p"
    val totalMinutes = millis / 60_000L
    if (totalMinutes < 1L) return if (isEnglish) "< 1m" else "< 1p"
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> if (isEnglish) "${hours}h ${minutes}m" else "${hours}g ${minutes}p"
        hours > 0L -> if (isEnglish) "${hours}h" else "${hours}g"
        else -> if (isEnglish) "${minutes}m" else "${minutes}p"
    }
}
