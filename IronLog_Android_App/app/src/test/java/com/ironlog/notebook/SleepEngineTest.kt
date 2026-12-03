package com.ironlog.notebook

import com.ironlog.notebook.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId

class SleepEngineTest {

    private val zone: ZoneId = ZoneId.of("UTC")
    private val wakeDate = "2026-12-04"
    private val minMs = 60_000L

    @Test
    fun postBedtimeSteps_delaysSleepOnsetAndCountsSteps() {
        val (schedBed, schedWake) = SleepEngine.scheduledWindowMillis(wakeDate, 23, 0, 7, 0, zone)
        val signals = listOf(
            NightActivitySignal(schedBed + 25 * minMs, stepDelta = 45),
            NightActivitySignal(schedBed + 50 * minMs, stepDelta = 75)
        )

        val liveDuringWalk = SleepEngine.evaluateLiveBedtimeStatus(
            nowMillis = schedBed + 55 * minMs,
            scheduledBedtimeMillis = schedBed,
            signals = signals,
            zone = zone
        )
        assertEquals(OvernightState.NOT_ASLEEP_YET_STEPS, liveDuringWalk.state)
        assertEquals(120, liveDuringWalk.postBedtimeSteps)

        val session = SleepEngine.analyzeOvernightSignals(
            wakeDateIso = wakeDate,
            scheduledBedtimeMillis = schedBed,
            scheduledWakeMillis = schedWake,
            sleepGoalMinutes = 480,
            signals = signals,
            zone = zone
        )
        assertEquals("Delayed by Steps", session.detectionStatus)
        assertEquals(120, session.postBedtimeSteps)
        assertTrue(session.sleepStartMillis >= schedBed + 65 * minMs)
        assertTrue(session.totalSleepMinutes in 400..430)
    }

    @Test
    fun postBedtimeScreenUsageWithZeroSteps_delaysSleepOnset() {
        val (schedBed, schedWake) = SleepEngine.scheduledWindowMillis(wakeDate, 23, 0, 7, 0, zone)
        val signals = listOf(
            NightActivitySignal(schedBed + 20 * minMs, stepDelta = 0, screenActive = true, unlocked = true),
            NightActivitySignal(schedBed + 45 * minMs, stepDelta = 0, screenActive = true, unlocked = true)
        )

        val liveScreen = SleepEngine.evaluateLiveBedtimeStatus(
            nowMillis = schedBed + 50 * minMs,
            scheduledBedtimeMillis = schedBed,
            signals = signals,
            zone = zone
        )
        assertEquals(OvernightState.NOT_ASLEEP_YET_SCREEN, liveScreen.state)

        val session = SleepEngine.analyzeOvernightSignals(
            wakeDateIso = wakeDate,
            scheduledBedtimeMillis = schedBed,
            scheduledWakeMillis = schedWake,
            sleepGoalMinutes = 480,
            signals = signals,
            zone = zone
        )
        assertEquals("Delayed by Screen", session.detectionStatus)
        assertTrue(session.sleepStartMillis >= schedBed + 60 * minMs)
    }

    @Test
    fun midnightBathroomWalk_createsAwakeSegmentWithoutResettingSleep() {
        val (schedBed, schedWake) = SleepEngine.scheduledWindowMillis(wakeDate, 23, 0, 7, 0, zone)
        val signals = listOf(
            NightActivitySignal(schedBed + 195 * minMs, stepDelta = 24, screenActive = true, unlocked = true)
        )

        val session = SleepEngine.analyzeOvernightSignals(
            wakeDateIso = wakeDate,
            scheduledBedtimeMillis = schedBed,
            scheduledWakeMillis = schedWake,
            sleepGoalMinutes = 480,
            signals = signals,
            zone = zone
        )
        assertEquals(1, session.pickupCount)
        assertEquals(24, session.midNightSteps)
        assertTrue(session.totalSleepMinutes >= 440)
        val segments = SleepEngine.decodeSegments(session.segmentsJson)
        assertTrue(segments.any { it.type == SleepStageType.AWAKE })
        assertTrue(segments.any { it.type == SleepStageType.DEEP })
        assertTrue(segments.any { it.type == SleepStageType.REM })
    }

    @Test
    fun snoozeThenRest_extendsSleepUntilFinalWake() {
        val (schedBed, schedWake) = SleepEngine.scheduledWindowMillis(wakeDate, 23, 0, 7, 0, zone)
        val signals = listOf(
            // Brief alarm dismiss 45m before wake with only 3 steps, followed by 40m stillness
            NightActivitySignal(schedWake - 45 * minMs, stepDelta = 3, screenActive = true, unlocked = true),
            NightActivitySignal(schedWake, stepDelta = 40, screenActive = true, unlocked = true)
        )

        val session = SleepEngine.analyzeOvernightSignals(
            wakeDateIso = wakeDate,
            scheduledBedtimeMillis = schedBed,
            scheduledWakeMillis = schedWake,
            sleepGoalMinutes = 480,
            signals = signals,
            zone = zone
        )
        assertEquals(schedWake, session.wakeTimeMillis)
        assertTrue(session.totalSleepMinutes >= 430)
    }

    @Test
    fun continuousOvernightMovement_detectedAsAllNighter() {
        val (schedBed, schedWake) = SleepEngine.scheduledWindowMillis(wakeDate, 23, 0, 7, 0, zone)
        val signals = (0..15).map { idx ->
            NightActivitySignal(schedBed + idx * 30 * minMs, stepDelta = 50, screenActive = true, unlocked = true)
        }

        val session = SleepEngine.analyzeOvernightSignals(
            wakeDateIso = wakeDate,
            scheduledBedtimeMillis = schedBed,
            scheduledWakeMillis = schedWake,
            sleepGoalMinutes = 480,
            signals = signals,
            zone = zone
        )
        assertEquals(0, session.totalSleepMinutes)
        assertEquals(0, session.sleepScore)
        assertTrue(session.detectionStatus.contains("All-Nighter"))
    }

    @Test
    fun quietPhoneOnCharger_estimatesScheduleAndAllowsStoryIntegration() {
        val (schedBed, schedWake) = SleepEngine.scheduledWindowMillis(wakeDate, 23, 0, 7, 0, zone)
        val session = SleepEngine.analyzeOvernightSignals(
            wakeDateIso = wakeDate,
            scheduledBedtimeMillis = schedBed,
            scheduledWakeMillis = schedWake,
            sleepGoalMinutes = 480,
            signals = emptyList(),
            zone = zone
        )
        assertTrue(session.totalSleepMinutes >= 460)
        assertTrue(session.sleepScore in 80..100)
        assertTrue(session.qualityPercent in 94..100)

        val summary = CalorieCalculator.buildDailySummary(
            dateIso = wakeDate,
            profile = null,
            sessionsForDate = emptyList(),
            cardioForDate = emptyList(),
            dailySteps = 5000,
            foodForDate = emptyList()
        )
        val story = CalorieCalculator.buildDayStory(
            summary = summary,
            sessionsForDate = emptyList(),
            cardioForDate = emptyList(),
            foodForDate = emptyList(),
            dailySteps = 5000,
            sleepForDate = session
        )
        assertTrue(story.any { it.phase == "Sleep" && it.text.contains("Slept") })
    }
}
