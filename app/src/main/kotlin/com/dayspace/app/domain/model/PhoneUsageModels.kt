package com.dayspace.app.domain.model

import java.time.Instant
import java.time.ZoneId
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

data class DailySpanEntry(
    val dayOffset: Int,
    val shortLabel: String,
    val totalMillis: Long,
    val wakeHourFloat: Float?,
    val sleepHourFloat: Float?,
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
    val estimatedNightRestMillis: Long? = null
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

        fun recordSession(pkg: String, rawStart: Long, rawEnd: Long) {
            if (pkg in excludedPackages) return
            val clampedStart = max(rawStart, dayStartMillis)
            val clampedEnd = min(rawEnd, dayEndMillis)
            if (clampedEnd <= clampedStart) return

            val duration = clampedEnd - clampedStart
            totalByPkg[pkg] = (totalByPkg[pkg] ?: 0L) + duration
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

        var peakHour: Int? = null
        var peakHourMillis = 0L
        for (h in 0 until 24) {
            if (hourlyMillis[h] > peakHourMillis) {
                peakHourMillis = hourlyMillis[h]
                peakHour = h
            }
        }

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
            estimatedNightRestMillis = wakeSleep.estimatedNightRestMillis
        )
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
        val dayDate = Instant.ofEpochMilli(dayStartMillis).atZone(zoneId).toLocalDate()
        val morningThresholdMillis = dayDate.atTime(4, 0).atZone(zoneId).toInstant().toEpochMilli()
        val prevEveningStartMillis = dayDate.minusDays(1).atTime(18, 0).atZone(zoneId).toInstant().toEpochMilli()

        // Prefer SCREEN_ON / SCREEN_OFF; fall back to FOREGROUND if device lacks SCREEN_ON events
        val wakeCandidates = sortedEvents.filter {
            it.timestampMillis in dayStartMillis..dayEndMillis &&
                (it.eventType == RawUsageEventType.SCREEN_ON || it.eventType == RawUsageEventType.FOREGROUND)
        }
        val screenOnCandidates = wakeCandidates.filter { it.eventType == RawUsageEventType.SCREEN_ON }
        val effectiveWakeEvents = screenOnCandidates.ifEmpty { wakeCandidates }

        // Find longest overnight idle gap between [prevEveningStart .. morning+8h] if available
        val overnightEvents = sortedEvents.filter {
            it.timestampMillis in prevEveningStartMillis..min(dayEndMillis, dayDate.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli())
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

        val wakeUpTimeMillis = if (bestGap >= MIN_NIGHT_REST_MS && bestWakeEnd != null) {
            bestWakeEnd
        } else {
            effectiveWakeEvents.firstOrNull { it.timestampMillis >= morningThresholdMillis }?.timestampMillis
                ?: effectiveWakeEvents.firstOrNull()?.timestampMillis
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
        val dayDate = Instant.ofEpochMilli(dayStartMillis).atZone(zoneId).toLocalDate()
        var cursor = startMillis
        while (cursor < endMillis) {
            val zoned = Instant.ofEpochMilli(cursor).atZone(zoneId)
            val hour = zoned.hour.coerceIn(0, 23)
            val nextHourStart = dayDate.atTime(hour, 0).plusHours(1).atZone(zoneId).toInstant().toEpochMilli()
            val sliceEnd = min(endMillis, nextHourStart)
            if (sliceEnd > cursor) {
                hourlyMillis[hour] += (sliceEnd - cursor)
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
