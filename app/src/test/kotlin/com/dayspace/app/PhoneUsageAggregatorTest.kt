package com.dayspace.app

import com.dayspace.app.domain.model.PhoneUsageAggregator
import com.dayspace.app.domain.model.RawUsageEvent
import com.dayspace.app.domain.model.RawUsageEventType
import com.dayspace.app.domain.model.UsageEvaluation
import com.dayspace.app.domain.model.formatUsageDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class PhoneUsageAggregatorTest {

    private val zoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    private val date = LocalDate.of(2026, 12, 11)
    // Logical day: 2026-12-11 06:00 -> 2026-12-12 05:59:59.999
    private val dayStart = date.atTime(6, 0).atZone(zoneId).toInstant().toEpochMilli()
    private val dayEnd = date.plusDays(1).atTime(6, 0).atZone(zoneId).toInstant().toEpochMilli() - 1L

    private fun atTime(hour: Int, minute: Int = 0, plusDays: Long = 0L): Long {
        return date.plusDays(plusDays).atTime(hour, minute).atZone(zoneId).toInstant().toEpochMilli()
    }

    @Test
    fun aggregatesPerAppHourlyFrom6amTo6amAndDetectsWakeSleep() {
        val prevNightOff = date.minusDays(1).atTime(23, 30).atZone(zoneId).toInstant().toEpochMilli()
        val events = listOf(
            RawUsageEvent("", prevNightOff, RawUsageEventType.SCREEN_OFF),
            RawUsageEvent("", atTime(6, 45), RawUsageEventType.SCREEN_ON),
            RawUsageEvent("com.example.youtube", atTime(6, 50), RawUsageEventType.FOREGROUND),
            RawUsageEvent("com.example.youtube", atTime(7, 20), RawUsageEventType.BACKGROUND),
            RawUsageEvent("com.example.chrome", atTime(21, 0), RawUsageEventType.FOREGROUND),
            RawUsageEvent("com.example.chrome", atTime(22, 0), RawUsageEventType.BACKGROUND),
            // Post-midnight usage (00:30 -> 01:15 next calendar day) belongs to this 6am-6am logical day!
            RawUsageEvent("com.example.chrome", atTime(0, 30, plusDays = 1), RawUsageEventType.FOREGROUND),
            RawUsageEvent("", atTime(1, 15, plusDays = 1), RawUsageEventType.SCREEN_OFF)
        )

        val summary = PhoneUsageAggregator.aggregateDailyUsage(
            events = events,
            dayStartMillis = dayStart,
            dayEndMillis = dayEnd,
            dayOffset = 1,
            dateLabel = "Yesterday",
            zoneId = zoneId,
            appNames = mapOf(
                "com.example.youtube" to "YouTube",
                "com.example.chrome" to "Chrome"
            )
        )

        // YouTube: 30m (10m in 6h [bucket 0], 20m in 7h [bucket 1])
        // Chrome: 60m in 21h [bucket 15] + 45m post-midnight (30m in 0h [bucket 18], 15m in 1h [bucket 19]) = 105m
        assertEquals(135 * 60_000L, summary.totalMillis)
        assertEquals(UsageEvaluation.MODERATE, summary.evaluation)
        assertEquals(21, summary.peakHour)
        assertEquals(60 * 60_000L, summary.peakHourMillis)
        assertEquals(10 * 60_000L, summary.hourlyMillis[0])   // 06:00
        assertEquals(20 * 60_000L, summary.hourlyMillis[1])   // 07:00
        assertEquals(60 * 60_000L, summary.hourlyMillis[15])  // 21:00
        assertEquals(30 * 60_000L, summary.hourlyMillis[18])  // 00:00
        assertEquals(15 * 60_000L, summary.hourlyMillis[19])  // 01:00

        assertEquals(2, summary.apps.size)
        assertEquals("Chrome", summary.apps[0].appName)
        assertEquals("YouTube", summary.apps[1].appName)

        assertEquals(atTime(6, 45), summary.wakeUpTimeMillis)
        assertEquals(atTime(1, 15, plusDays = 1), summary.sleepTimeMillis)
        assertNotNull(summary.estimatedNightRestMillis)
        // 23:30 -> 06:45 = 7h 15m
        assertEquals((7 * 60 + 15) * 60_000L, summary.estimatedNightRestMillis)
    }

    @Test
    fun evaluatesExcessiveUsageAboveSixHours() {
        val events = listOf(
            RawUsageEvent("com.example.game", atTime(9, 0), RawUsageEventType.FOREGROUND),
            RawUsageEvent("com.example.game", atTime(15, 30), RawUsageEventType.BACKGROUND)
        )

        val summary = PhoneUsageAggregator.aggregateDailyUsage(
            events = events,
            dayStartMillis = dayStart,
            dayEndMillis = dayEnd,
            dayOffset = 0,
            dateLabel = "Today",
            zoneId = zoneId
        )

        assertEquals(UsageEvaluation.EXCESSIVE, summary.evaluation)
        assertEquals("6g 30p", formatUsageDuration(summary.totalMillis, isEnglish = false))
        assertEquals("6h 30m", formatUsageDuration(summary.totalMillis, isEnglish = true))
    }
}
