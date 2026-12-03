package com.ironlog.notebook.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SleepStageType(val label: String) {
    DEEP("Deep"),
    CORE("Core"),
    REM("REM"),
    AWAKE("Awake")
}

data class SleepSegment(
    val type: SleepStageType,
    val startOffsetMin: Int,
    val durationMin: Int
)

data class NightActivitySignal(
    val timestampMillis: Long,
    val stepDelta: Int = 0,
    val screenActive: Boolean = false,
    val unlocked: Boolean = false,
    val note: String = ""
)

enum class OvernightState {
    BEFORE_BEDTIME,
    NOT_ASLEEP_YET_STEPS,
    NOT_ASLEEP_YET_SCREEN,
    ASLEEP_ESTIMATED,
    ALL_NIGHT_AWAKE
}

data class LiveBedtimeEvaluation(
    val state: OvernightState,
    val headline: String,
    val detail: String,
    val postBedtimeSteps: Int,
    val lastActivityMillis: Long?
)

data class SleepSummaryInsight(
    val title: String,
    val message: String,
    val durationTag: String,
    val qualityTag: String
)

object SleepEngine {

    private const val MIN_MS = 60_000L
    private const val SLEEP_LATENCY_MIN = 15
    private const val MIN_CONTIGUOUS_SLEEP_MIN = 60

    fun scheduledWindowMillis(
        wakeDateIso: String,
        bedHour: Int,
        bedMinute: Int,
        wakeHour: Int,
        wakeMinute: Int,
        zone: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        val wakeDate = runCatching { LocalDate.parse(wakeDateIso) }.getOrDefault(LocalDate.now())
        val wakeTime = LocalTime.of(wakeHour.coerceIn(0, 23), wakeMinute.coerceIn(0, 59))
        val bedTime = LocalTime.of(bedHour.coerceIn(0, 23), bedMinute.coerceIn(0, 59))

        val wakeDt = wakeDate.atTime(wakeTime)
        val bedDate = if (bedTime.isAfter(wakeTime) || bedTime == wakeTime) wakeDate.minusDays(1) else wakeDate
        val bedDt = bedDate.atTime(bedTime)

        return Pair(
            bedDt.atZone(zone).toInstant().toEpochMilli(),
            wakeDt.atZone(zone).toInstant().toEpochMilli()
        )
    }

    fun currentNightWakeDateIso(
        nowMillis: Long = System.currentTimeMillis(),
        bedHour: Int = 23,
        bedMinute: Int = 0,
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val dt = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val cutoffHour = (bedHour - 3).coerceAtLeast(16)
        return if (dt.hour >= cutoffHour) {
            dt.toLocalDate().plusDays(1).toString()
        } else {
            dt.toLocalDate().toString()
        }
    }

    fun evaluateLiveBedtimeStatus(
        nowMillis: Long,
        scheduledBedtimeMillis: Long,
        signals: List<NightActivitySignal>,
        zone: ZoneId = ZoneId.systemDefault()
    ): LiveBedtimeEvaluation {
        val timeFmt = DateTimeFormatter.ofPattern("hh:mm a")
        fun fmt(ms: Long): String = Instant.ofEpochMilli(ms).atZone(zone).format(timeFmt)

        if (nowMillis < scheduledBedtimeMillis) {
            return LiveBedtimeEvaluation(
                state = OvernightState.BEFORE_BEDTIME,
                headline = "Before Bedtime (${fmt(scheduledBedtimeMillis)})",
                detail = "Overnight step & screen check starts automatically at your target bedtime.",
                postBedtimeSteps = 0,
                lastActivityMillis = null
            )
        }

        val postSignals = signals
            .filter { it.timestampMillis in scheduledBedtimeMillis..nowMillis }
            .sortedBy { it.timestampMillis }

        val postSteps = postSignals.sumOf { it.stepDelta.coerceAtLeast(0) }
        val latestStepSignal = postSignals.lastOrNull { it.stepDelta >= 5 }
        val latestScreenSignal = postSignals.lastOrNull { it.screenActive || it.unlocked }
        val latestAny = postSignals.lastOrNull { it.stepDelta >= 5 || it.screenActive || it.unlocked }

        if (latestStepSignal != null && (nowMillis - latestStepSignal.timestampMillis) <= 25 * MIN_MS) {
            return LiveBedtimeEvaluation(
                state = OvernightState.NOT_ASLEEP_YET_STEPS,
                headline = "Not Asleep Yet — Steps Detected",
                detail = "$postSteps steps detected after bedtime (last at ${fmt(latestStepSignal.timestampMillis)}). Sleep onset timer is paused until you settle.",
                postBedtimeSteps = postSteps,
                lastActivityMillis = latestStepSignal.timestampMillis
            )
        }

        if (latestScreenSignal != null && (nowMillis - latestScreenSignal.timestampMillis) <= 18 * MIN_MS) {
            return LiveBedtimeEvaluation(
                state = OvernightState.NOT_ASLEEP_YET_SCREEN,
                headline = "Not Asleep Yet — Phone Active",
                detail = "Screen activity detected at ${fmt(latestScreenSignal.timestampMillis)} after bedtime. Put your phone down to begin sleep.",
                postBedtimeSteps = postSteps,
                lastActivityMillis = latestScreenSignal.timestampMillis
            )
        }

        val settledSince = latestAny?.let { it.timestampMillis + SLEEP_LATENCY_MIN * MIN_MS } ?: (scheduledBedtimeMillis + SLEEP_LATENCY_MIN * MIN_MS)
        val detail = if (latestAny != null) {
            "Delayed past bedtime ($postSteps post-bedtime steps). Quiet stillness started after ${fmt(latestAny.timestampMillis)}."
        } else {
            "No steps or screen unlocks detected since ${fmt(scheduledBedtimeMillis)}."
        }

        return LiveBedtimeEvaluation(
            state = OvernightState.ASLEEP_ESTIMATED,
            headline = "Settled Since ${fmt(minOf(settledSince, nowMillis))}",
            detail = detail,
            postBedtimeSteps = postSteps,
            lastActivityMillis = latestAny?.timestampMillis
        )
    }

    /**
     * Handles all post-bedtime & overnight non-sleep cases:
     * 1. Post-bedtime step movement (walking after bedtime delays sleep onset)
     * 2. Post-bedtime screen unlocks / active phone usage (0 steps scrolling in bed)
     * 3. Early bedtime (settled up to 90 min before scheduled bedtime)
     * 4. Brief mid-night walk / bathroom break (5..150 steps or < 25m -> Awake segment + pickup)
     * 5. Long mid-night wake / insomnia (>= 25m or > 150 steps -> large Awake gap reducing quality)
     * 6. Morning wakeup vs snooze (brief dismiss followed by >= 20m stillness extends sleep)
     * 7. Daytime stillness excluded (restricted to [bed - 90m, wake + 240m])
     * 8. All-nighter / never slept (< 60m stillness or constant activity)
     * 9. Quiet phone on charger (0 signals -> baseline schedule estimate ready for confirm)
     */
    fun analyzeOvernightSignals(
        wakeDateIso: String,
        scheduledBedtimeMillis: Long,
        scheduledWakeMillis: Long,
        sleepGoalMinutes: Int,
        signals: List<NightActivitySignal>,
        recentSessions: List<SleepSessionEntity> = emptyList(),
        zone: ZoneId = ZoneId.systemDefault()
    ): SleepSessionEntity {
        val windowStart = scheduledBedtimeMillis - 90 * MIN_MS
        val windowEnd = scheduledWakeMillis + 240 * MIN_MS
        val relevant = signals
            .filter { it.timestampMillis in windowStart..windowEnd }
            .sortedBy { it.timestampMillis }

        // Group activity signals into meaningful disturbances (steps >= 5 or screen active/unlocked)
        val activeEvents = relevant.filter { it.stepDelta >= 5 || it.screenActive || it.unlocked }

        if (activeEvents.isEmpty()) {
            // Case 9: Quiet phone on charger overnight
            val inBed = scheduledBedtimeMillis
            val sleepStart = scheduledBedtimeMillis + SLEEP_LATENCY_MIN * MIN_MS
            val wake = scheduledWakeMillis.coerceAtLeast(sleepStart + 60 * MIN_MS)
            return buildSessionFromTimes(
                dateIso = wakeDateIso,
                inBedAtMillis = inBed,
                sleepStartMillis = sleepStart,
                wakeTimeMillis = wake,
                awakeGaps = emptyList(),
                pickupCount = 0,
                postBedtimeSteps = 0,
                midNightSteps = 0,
                sleepGoalMinutes = sleepGoalMinutes,
                scheduledBedtimeMillis = scheduledBedtimeMillis,
                scheduledWakeMillis = scheduledWakeMillis,
                recentSessions = recentSessions,
                detectionStatus = "Auto-Estimated (Quiet Phone)",
                source = "PhoneSensors",
                notes = "Phone stayed completely still overnight. Confirm or adjust if needed.",
                zone = zone
            )
        }

        // Split activeEvents into:
        // - Pre-onset events (up to bedtime + 3.5h if stillness hasn't held >= 45m yet)
        // - Mid-night events
        // - Morning wake cutoff (first sustained morning event after wake - 90m or after >= 3.5h sleep & hour >= 4)
        val preSleepWindowLimit = scheduledBedtimeMillis + 240 * MIN_MS
        val earlySignals = activeEvents.filter { it.timestampMillis < scheduledBedtimeMillis }
        val inBedAt = earlySignals.lastOrNull()?.timestampMillis?.plus(2 * MIN_MS)
            ?: scheduledBedtimeMillis

        // Find longest continuous stillness gap in [scheduledBedtimeMillis - 60m, windowEnd]
        // First, determine onset: walk forward from (scheduledBedtimeMillis - 60m) looking for first gap >= 45 min
        val candidateEvents = activeEvents.filter { it.timestampMillis >= scheduledBedtimeMillis - 60 * MIN_MS }
        var sleepStart: Long? = null
        var postBedtimeSteps = 0
        var delayedBySteps = false
        var delayedByScreen = false

        if (candidateEvents.isEmpty()) {
            sleepStart = scheduledBedtimeMillis + SLEEP_LATENCY_MIN * MIN_MS
        } else {
            // Check gap before first candidate event if it happened long after bedtime
            val firstAfter = candidateEvents.first()
            if (firstAfter.timestampMillis - scheduledBedtimeMillis >= 60 * MIN_MS) {
                // User was already asleep from bedtime + latency, so firstAfter is a mid-night wakeup
                sleepStart = scheduledBedtimeMillis + SLEEP_LATENCY_MIN * MIN_MS
            } else {
                // Look for first stillness gap >= 45 minutes starting before preSleepWindowLimit
                var cursor = scheduledBedtimeMillis
                var foundOnset: Long? = null
                for (ev in candidateEvents) {
                    if (ev.timestampMillis > preSleepWindowLimit) break
                    if (ev.timestampMillis - cursor >= 45 * MIN_MS && cursor > scheduledBedtimeMillis) {
                        foundOnset = cursor + SLEEP_LATENCY_MIN * MIN_MS
                        break
                    }
                    if (ev.timestampMillis >= scheduledBedtimeMillis) {
                        if (ev.stepDelta >= 5) {
                            postBedtimeSteps += ev.stepDelta
                            delayedBySteps = true
                        }
                        if (ev.screenActive || ev.unlocked) {
                            delayedByScreen = true
                        }
                    }
                    cursor = ev.timestampMillis
                }
                if (foundOnset == null) {
                    // Use last event before preSleepWindowLimit if a >= 60m quiet span follows
                    val preEvents = candidateEvents.filter { it.timestampMillis <= preSleepWindowLimit }
                    val lastPre = preEvents.lastOrNull()
                    val nextAfterPre = candidateEvents.firstOrNull { it.timestampMillis > preSleepWindowLimit }
                    val quietAfterLastPre = (nextAfterPre?.timestampMillis ?: scheduledWakeMillis) - (lastPre?.timestampMillis ?: scheduledBedtimeMillis)
                    if (lastPre != null && quietAfterLastPre >= 60 * MIN_MS) {
                        foundOnset = lastPre.timestampMillis + SLEEP_LATENCY_MIN * MIN_MS
                    }
                }
                sleepStart = foundOnset
            }
        }

        // Case 8: All-nighter / never slept (no quiet gap >= 60 min all night)
        if (sleepStart == null || sleepStart >= scheduledWakeMillis - 30 * MIN_MS) {
            val allNightSteps = activeEvents.filter { it.timestampMillis >= scheduledBedtimeMillis }.sumOf { it.stepDelta }
            return SleepSessionEntity(
                dateIso = wakeDateIso,
                inBedAtMillis = inBedAt,
                sleepStartMillis = scheduledBedtimeMillis,
                wakeTimeMillis = scheduledBedtimeMillis,
                totalSleepMinutes = 0,
                awakeMinutes = ((scheduledWakeMillis - scheduledBedtimeMillis) / MIN_MS).toInt().coerceAtLeast(0),
                deepMinutes = 0,
                coreMinutes = 0,
                remMinutes = 0,
                sleepScore = 0,
                qualityPercent = 0,
                pickupCount = activeEvents.count { it.screenActive || it.unlocked },
                postBedtimeSteps = allNightSteps,
                midNightSteps = 0,
                detectionStatus = "All-Nighter (Active Overnight)",
                source = "PhoneSensors",
                segmentsJson = "[]",
                notes = "Continuous step or screen activity detected overnight ($allNightSteps steps). Tap Edit if you slept without your phone."
            )
        }

        // Determine wake time & mid-night awakenings after sleepStart
        val postOnsetEvents = candidateEvents.filter { it.timestampMillis > sleepStart }
        val morningThreshold = minOf(
            scheduledWakeMillis - 90 * MIN_MS,
            sleepStart + 210 * MIN_MS // at least 3.5h after onset for early wakeup
        ).coerceAtLeast(sleepStart + 120 * MIN_MS)

        var wakeTime = scheduledWakeMillis
        val midNightEvents = mutableListOf<NightActivitySignal>()

        for (idx in postOnsetEvents.indices) {
            val ev = postOnsetEvents[idx]
            if (ev.timestampMillis >= morningThreshold) {
                // Check Case 6: Brief snooze (< 10 steps, < 4 min) followed by >= 20 min stillness before next event/scheduled wake
                val nextEv = postOnsetEvents.getOrNull(idx + 1)
                val quietUntilNext = (nextEv?.timestampMillis ?: (ev.timestampMillis + 30 * MIN_MS)) - ev.timestampMillis
                val looksLikeSnooze = ev.stepDelta < 10 && nextEv != null && quietUntilNext >= 20 * MIN_MS && ev.timestampMillis < scheduledWakeMillis - 5 * MIN_MS
                if (looksLikeSnooze) {
                    midNightEvents.add(ev)
                    continue
                }
                if (ev.stepDelta >= 10 || ev.unlocked || ev.screenActive) {
                    wakeTime = ev.timestampMillis
                    break
                }
            } else {
                midNightEvents.add(ev)
            }
        }

        if (wakeTime <= sleepStart + MIN_CONTIGUOUS_SLEEP_MIN * MIN_MS) {
            // Re-check if sleep lasted long enough after last activity
            wakeTime = scheduledWakeMillis.coerceAtLeast(sleepStart + MIN_CONTIGUOUS_SLEEP_MIN * MIN_MS)
        }

        // Cluster mid-night events within 15 minutes into distinct Awake gaps (Cases 4 & 5)
        val awakeGaps = mutableListOf<Pair<Int, Int>>() // (offsetMinFromSleepStart, durationMin)
        var midNightSteps = 0
        var pickupCount = 0

        if (midNightEvents.isNotEmpty()) {
            var clusterStart = midNightEvents.first().timestampMillis
            var clusterEnd = clusterStart
            var clusterSteps = midNightEvents.first().stepDelta
            var clusterPickups = if (midNightEvents.first().screenActive || midNightEvents.first().unlocked) 1 else 0

            for (ev in midNightEvents.drop(1)) {
                if (ev.timestampMillis - clusterEnd <= 15 * MIN_MS) {
                    clusterEnd = ev.timestampMillis
                    clusterSteps += ev.stepDelta
                    if (ev.screenActive || ev.unlocked) clusterPickups++
                } else {
                    val gapDur = (((clusterEnd - clusterStart) / MIN_MS).toInt() + if (clusterSteps >= 20) 6 else 4).coerceIn(3, 180)
                    val offsetMin = ((clusterStart - sleepStart) / MIN_MS).toInt().coerceAtLeast(1)
                    awakeGaps.add(offsetMin to gapDur)
                    midNightSteps += clusterSteps
                    pickupCount += maxOf(1, clusterPickups)

                    clusterStart = ev.timestampMillis
                    clusterEnd = ev.timestampMillis
                    clusterSteps = ev.stepDelta
                    clusterPickups = if (ev.screenActive || ev.unlocked) 1 else 0
                }
            }
            val lastDur = (((clusterEnd - clusterStart) / MIN_MS).toInt() + if (clusterSteps >= 20) 6 else 4).coerceIn(3, 180)
            val lastOffset = ((clusterStart - sleepStart) / MIN_MS).toInt().coerceAtLeast(1)
            awakeGaps.add(lastOffset to lastDur)
            midNightSteps += clusterSteps
            pickupCount += maxOf(1, clusterPickups)
        }

        val statusLabel = when {
            delayedBySteps && postBedtimeSteps >= 5 -> "Delayed by Steps"
            delayedByScreen -> "Delayed by Screen"
            midNightSteps > 0 || pickupCount > 0 -> "Auto-Detected (With Pickups)"
            else -> "Auto-Detected"
        }

        val noteParts = buildList {
            if (postBedtimeSteps > 0) add("$postBedtimeSteps steps after bedtime pushed onset")
            else if (delayedByScreen) add("Phone screen activity after bedtime delayed sleep")
            if (midNightSteps > 0) add("$midNightSteps mid-night steps ($pickupCount wakeups)")
            else if (pickupCount > 0) add("$pickupCount night phone pickups")
        }

        return buildSessionFromTimes(
            dateIso = wakeDateIso,
            inBedAtMillis = inBedAt,
            sleepStartMillis = sleepStart,
            wakeTimeMillis = wakeTime,
            awakeGaps = awakeGaps,
            pickupCount = pickupCount,
            postBedtimeSteps = postBedtimeSteps,
            midNightSteps = midNightSteps,
            sleepGoalMinutes = sleepGoalMinutes,
            scheduledBedtimeMillis = scheduledBedtimeMillis,
            scheduledWakeMillis = scheduledWakeMillis,
            recentSessions = recentSessions,
            detectionStatus = statusLabel,
            source = "PhoneSensors",
            notes = noteParts.joinToString(" • "),
            zone = zone
        )
    }

    fun buildSessionFromTimes(
        dateIso: String,
        inBedAtMillis: Long,
        sleepStartMillis: Long,
        wakeTimeMillis: Long,
        awakeGaps: List<Pair<Int, Int>> = emptyList(),
        pickupCount: Int = 0,
        postBedtimeSteps: Int = 0,
        midNightSteps: Int = 0,
        sleepGoalMinutes: Int = 480,
        scheduledBedtimeMillis: Long? = null,
        scheduledWakeMillis: Long? = null,
        recentSessions: List<SleepSessionEntity> = emptyList(),
        detectionStatus: String = "Manual",
        source: String = "Manual",
        notes: String = "",
        existingId: String? = null,
        zone: ZoneId = ZoneId.systemDefault()
    ): SleepSessionEntity {
        val safeInBed = minOf(inBedAtMillis, sleepStartMillis)
        val spanMinutes = ((wakeTimeMillis - sleepStartMillis) / MIN_MS).toInt().coerceAtLeast(0)
        val latencyMinutes = ((sleepStartMillis - safeInBed) / MIN_MS).toInt().coerceAtLeast(0)

        val cleanedGaps = awakeGaps
            .filter { it.first in 1 until spanMinutes && it.second > 0 }
            .sortedBy { it.first }
        val midNightAwakeMin = cleanedGaps.sumOf { it.second }.coerceAtMost(spanMinutes)
        val totalSleepMin = (spanMinutes - midNightAwakeMin).coerceAtLeast(0)
        val totalAwakeMin = latencyMinutes + midNightAwakeMin

        val segments = buildTimelineSegments(
            spanMinutes = spanMinutes,
            awakeGaps = cleanedGaps
        )
        val deepMin = segments.filter { it.type == SleepStageType.DEEP }.sumOf { it.durationMin }
        val coreMin = segments.filter { it.type == SleepStageType.CORE }.sumOf { it.durationMin }
        val remMin = segments.filter { it.type == SleepStageType.REM }.sumOf { it.durationMin }

        val inBedTotalMin = ((wakeTimeMillis - safeInBed) / MIN_MS).toInt().coerceAtLeast(1)
        val efficiency = ((totalSleepMin.toDouble() / inBedTotalMin.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        val pickupPenalty = (pickupCount * 3.5).coerceAtMost(20.0)
        val midStepsPenalty = (midNightSteps / 25.0).coerceAtMost(10.0)
        val qualityPct = (efficiency - pickupPenalty - midStepsPenalty).roundToInt().coerceIn(0, 100)

        // Sleep Score (0..100): Duration (45) + Consistency (25) + Quality/Restfulness (30)
        val goal = sleepGoalMinutes.coerceIn(300, 660)
        val durationRatio = if (totalSleepMin <= goal) {
            (totalSleepMin.toDouble() / goal.toDouble()).coerceIn(0.0, 1.0)
        } else {
            val excess = (totalSleepMin - goal).toDouble()
            (1.0 - (excess / 360.0)).coerceIn(0.75, 1.0)
        }
        val durationPts = durationRatio * 45.0

        val consistencyPts = computeConsistencyPoints(
            sleepStartMillis = sleepStartMillis,
            wakeTimeMillis = wakeTimeMillis,
            scheduledBedtimeMillis = scheduledBedtimeMillis,
            scheduledWakeMillis = scheduledWakeMillis,
            recentSessions = recentSessions,
            zone = zone
        )
        val restfulnessPts = (qualityPct / 100.0) * 30.0
        val sleepScore = if (totalSleepMin < 30) 0 else (durationPts + consistencyPts + restfulnessPts).roundToInt().coerceIn(0, 100)

        return SleepSessionEntity(
            id = existingId ?: java.util.UUID.randomUUID().toString(),
            dateIso = dateIso,
            inBedAtMillis = safeInBed,
            sleepStartMillis = sleepStartMillis,
            wakeTimeMillis = wakeTimeMillis,
            totalSleepMinutes = totalSleepMin,
            awakeMinutes = totalAwakeMin,
            deepMinutes = deepMin,
            coreMinutes = coreMin,
            remMinutes = remMin,
            sleepScore = sleepScore,
            qualityPercent = qualityPct,
            pickupCount = pickupCount,
            postBedtimeSteps = postBedtimeSteps,
            midNightSteps = midNightSteps,
            detectionStatus = detectionStatus,
            source = source,
            segmentsJson = encodeSegments(segments),
            notes = notes
        )
    }

    private fun computeConsistencyPoints(
        sleepStartMillis: Long,
        wakeTimeMillis: Long,
        scheduledBedtimeMillis: Long?,
        scheduledWakeMillis: Long?,
        recentSessions: List<SleepSessionEntity>,
        zone: ZoneId
    ): Double {
        if (scheduledBedtimeMillis != null && scheduledWakeMillis != null) {
            val bedDiffMin = abs(sleepStartMillis - scheduledBedtimeMillis) / MIN_MS
            val wakeDiffMin = abs(wakeTimeMillis - scheduledWakeMillis) / MIN_MS
            val avgDiff = (bedDiffMin + wakeDiffMin) / 2.0
            val penalty = ((avgDiff - 15.0).coerceAtLeast(0.0) / 120.0).coerceIn(0.0, 1.0)
            return 25.0 * (1.0 - penalty)
        }
        val valid = recentSessions.filter { it.totalSleepMinutes >= 120 }.take(7)
        if (valid.isEmpty()) return 20.0
        val avgBedMin = valid.map { minuteOfNight(it.sleepStartMillis, zone) }.average()
        val curBedMin = minuteOfNight(sleepStartMillis, zone).toDouble()
        val diff = abs(curBedMin - avgBedMin)
        val penalty = ((diff - 20.0).coerceAtLeast(0.0) / 120.0).coerceIn(0.0, 1.0)
        return 25.0 * (1.0 - penalty)
    }

    private fun minuteOfNight(millis: Long, zone: ZoneId): Int {
        val dt = Instant.ofEpochMilli(millis).atZone(zone)
        val m = dt.hour * 60 + dt.minute
        return if (dt.hour < 12) m + 24 * 60 else m
    }

    /**
     * Generates realistic 90-min sleep cycle blocks (early Deep-rich, late REM-rich)
     * interleaved with actual detected AWAKE gaps.
     */
    fun buildTimelineSegments(
        spanMinutes: Int,
        awakeGaps: List<Pair<Int, Int>>
    ): List<SleepSegment> {
        if (spanMinutes <= 0) return emptyList()
        val sortedGaps = awakeGaps.sortedBy { it.first }
        val result = mutableListOf<SleepSegment>()
        var cursor = 0

        fun addSleepRun(startMin: Int, runLen: Int) {
            if (runLen <= 0) return
            var pos = startMin
            var remaining = runLen
            while (remaining > 0) {
                val progress = pos.toDouble() / spanMinutes.coerceAtLeast(1).toDouble()
                val cycleLen = minOf(remaining, 90)
                if (cycleLen < 18) {
                    result.add(SleepSegment(SleepStageType.CORE, pos, cycleLen))
                    pos += cycleLen
                    remaining -= cycleLen
                    continue
                }
                val deepShare = when {
                    progress < 0.35 -> 0.30
                    progress < 0.65 -> 0.16
                    else -> 0.08
                }
                val remShare = when {
                    progress < 0.30 -> 0.14
                    progress < 0.65 -> 0.24
                    else -> 0.32
                }
                val deepMin = (cycleLen * deepShare).roundToInt().coerceAtLeast(4)
                val remMin = (cycleLen * remShare).roundToInt().coerceAtLeast(4)
                val coreLead = ((cycleLen - deepMin - remMin) * 0.6).roundToInt().coerceAtLeast(4)
                val coreTail = (cycleLen - deepMin - remMin - coreLead).coerceAtLeast(0)

                result.add(SleepSegment(SleepStageType.CORE, pos, coreLead))
                pos += coreLead
                result.add(SleepSegment(SleepStageType.DEEP, pos, deepMin))
                pos += deepMin
                if (coreTail > 0) {
                    result.add(SleepSegment(SleepStageType.CORE, pos, coreTail))
                    pos += coreTail
                }
                result.add(SleepSegment(SleepStageType.REM, pos, remMin))
                pos += remMin
                remaining -= cycleLen
            }
        }

        for ((gapStart, gapDur) in sortedGaps) {
            val safeStart = gapStart.coerceIn(cursor, spanMinutes)
            if (safeStart > cursor) {
                addSleepRun(cursor, safeStart - cursor)
            }
            val safeDur = gapDur.coerceAtMost(spanMinutes - safeStart)
            if (safeDur > 0) {
                result.add(SleepSegment(SleepStageType.AWAKE, safeStart, safeDur))
            }
            cursor = safeStart + safeDur
        }

        if (cursor < spanMinutes) {
            addSleepRun(cursor, spanMinutes - cursor)
        }
        return result
    }

    fun encodeSegments(segments: List<SleepSegment>): String {
        return segments.joinToString(prefix = "[", postfix = "]", separator = ",") { seg ->
            """{"type":"${seg.type.name}","startOffsetMin":${seg.startOffsetMin},"durationMin":${seg.durationMin}}"""
        }
    }

    private val segmentRegex = Regex("""\{"type":"(\w+)","startOffsetMin":(-?\d+),"durationMin":(-?\d+)\}""")

    fun decodeSegments(json: String): List<SleepSegment> {
        if (json.isBlank()) return emptyList()
        return segmentRegex.findAll(json).mapNotNull { match ->
            val type = runCatching { SleepStageType.valueOf(match.groupValues[1]) }.getOrNull() ?: return@mapNotNull null
            val start = match.groupValues[2].toIntOrNull() ?: 0
            val dur = match.groupValues[3].toIntOrNull() ?: 0
            if (dur > 0) SleepSegment(type = type, startOffsetMin = start, durationMin = dur) else null
        }.toList()
    }

    fun getInsight(session: SleepSessionEntity, goalMinutes: Int, calorieDeficit: Int = 0): SleepSummaryInsight {
        val durTag = when {
            session.totalSleepMinutes >= goalMinutes -> "Optimal"
            session.totalSleepMinutes >= (goalMinutes - 60) -> "Normal"
            else -> "Low"
        }
        val qualTag = when {
            session.qualityPercent >= 85 -> "Excellent"
            session.qualityPercent >= 70 -> "Good"
            session.qualityPercent >= 50 -> "Fair"
            else -> "Low"
        }
        val (title, msg) = when {
            session.totalSleepMinutes == 0 -> {
                "No Sleep Recorded" to "Continuous movement or no sleep window was logged. Rest well tonight to recover."
            }
            session.sleepScore >= 85 -> {
                "You Are Refreshed and Rested" to "Congrats on your excellent sleep! Great recovery for strength training and daily steps."
            }
            session.sleepScore >= 70 -> {
                "Solid Night of Sleep" to if (session.postBedtimeSteps > 0) {
                    "You slept decently, though ${session.postBedtimeSteps} steps after bedtime delayed your sleep onset."
                } else {
                    "Good recovery balance. Keeping a steady bedtime will push your score above 85."
                }
            }
            session.sleepScore >= 50 -> {
                "Light or Short Recovery" to if (calorieDeficit > 400) {
                    "Short sleep paired with a $calorieDeficit kcal deficit increases fatigue. Try winding down 30 min earlier tonight."
                } else {
                    "A little short on deep/total sleep. Avoid phone unlocks after bedtime tonight."
                }
            }
            else -> {
                "Restless Night" to "Short or interrupted sleep detected (${session.pickupCount} wakeups). Prioritize an earlier wind-down tonight."
            }
        }
        return SleepSummaryInsight(title = title, message = msg, durationTag = durTag, qualityTag = qualTag)
    }

    fun formatDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h 0m"
            else -> "${m}m"
        }
    }
}
