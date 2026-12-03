package com.ironlog.notebook.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironlog.notebook.MainViewModel
import com.ironlog.notebook.data.*
import com.ironlog.notebook.ui.theme.*
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SleepPeriodTab(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month")
}

private val SleepViolet = Color(0xFF9333EA)
private val SleepVioletTrack = Color(0xFF33204A)
private val SleepPink = Color(0xFFF472B6)
private val SleepPinkTrack = Color(0xFF472138)
private val SleepDeepColor = Color(0xFF6366F1)
private val SleepCoreColor = Color(0xFF3B82F6)
private val SleepRemColor = Color(0xFFA855F7)
private val SleepAwakeColor = Color(0xFFF59E0B)
private val SleepMutedBar = Color(0xFF3C3E47)
private val SleepGoodGreen = Color(0xFF22C55E)

@Composable
fun SleepScreen(
    vm: MainViewModel,
    onOpenProfile: () -> Unit = {}
) {
    val context = LocalContext.current
    val allSleep by vm.allSleepSessions.collectAsState()
    val allEvents by vm.allSleepEvents.collectAsState()
    val userProfile by vm.userProfile.collectAsState()
    val allSessions by vm.allSessions.collectAsState()
    val allCardio by vm.allCardio.collectAsState()
    val allFood by vm.allFood.collectAsState()
    val allSteps by vm.allDailySteps.collectAsState()
    val isMonitorEnabled by vm.isSleepMonitorEnabled.collectAsState()

    var period by remember { mutableStateOf(SleepPeriodTab.DAY) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var selectedWeekStart by remember {
        mutableStateOf(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))
    }
    var selectedMonth by remember { mutableStateOf(YearMonth.now()) }
    var showLogDialog by remember { mutableStateOf(false) }

    val sleepGoalMin = (userProfile?.sleepGoalMinutes ?: 480).coerceIn(240, 720)
    val bedHour = userProfile?.targetBedtimeHour ?: 23
    val bedMin = userProfile?.targetBedtimeMinute ?: 0
    val wakeHour = userProfile?.targetWakeHour ?: 7
    val wakeMin = userProfile?.targetWakeMinute ?: 0

    val sleepByDate = remember(allSleep) {
        allSleep.associateBy { it.dateIso }
    }

    val selectedIso = selectedDate.toString()
    val sessionForDay = sleepByDate[selectedIso]
    val eventsForDay = remember(allEvents, selectedIso) {
        allEvents.filter { it.nightDateIso == selectedIso }.sortedBy { it.timestampMillis }
    }

    // Live overnight evaluation for the active night (checks step & screen movement after bedtime)
    val nowMillis = System.currentTimeMillis()
    val activeNightIso = remember(nowMillis, bedHour, bedMin) {
        SleepEngine.currentNightWakeDateIso(nowMillis, bedHour, bedMin)
    }
    val activeNightEvents = remember(allEvents, activeNightIso) {
        allEvents.filter { it.nightDateIso == activeNightIso }
    }
    val (activeSchedBed, _) = remember(activeNightIso, bedHour, bedMin, wakeHour, wakeMin) {
        SleepEngine.scheduledWindowMillis(activeNightIso, bedHour, bedMin, wakeHour, wakeMin)
    }
    val liveStatus = remember(nowMillis, activeSchedBed, activeNightEvents) {
        SleepEngine.evaluateLiveBedtimeStatus(
            nowMillis = nowMillis,
            scheduledBedtimeMillis = activeSchedBed,
            signals = activeNightEvents.map {
                NightActivitySignal(
                    timestampMillis = it.timestampMillis,
                    stepDelta = it.stepDelta,
                    screenActive = it.eventType.contains("SCREEN"),
                    unlocked = it.eventType.contains("PICKUP") || it.eventType.contains("SCREEN"),
                    note = it.description
                )
            }
        )
    }

    val dayCalorieSummary = remember(selectedIso, userProfile, allSessions, allCardio, allSteps, allFood) {
        CalorieCalculator.buildDailySummary(
            dateIso = selectedIso,
            profile = userProfile,
            sessionsForDate = allSessions.filter { it.session.dateIso == selectedIso },
            cardioForDate = allCardio.filter { it.dateIso == selectedIso },
            dailySteps = allSteps.firstOrNull { it.dateIso == selectedIso }?.steps ?: 0,
            foodForDate = allFood.filter { it.dateIso == selectedIso }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 26.dp)
    ) {
        // Top Header + Segmented Pill (Day | Week | Month) + Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        vm.refreshOvernightSleepCheck { updated ->
                            val msg = if (updated != null) {
                                "Night sensors checked: ${SleepEngine.formatDuration(updated.totalSleepMinutes)} (${updated.detectionStatus})"
                            } else {
                                "Night sensors checked (${liveStatus.headline})"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Outlined.Sensors,
                        contentDescription = "Scan Night Sensors",
                        tint = if (isMonitorEnabled) SleepViolet else TextSecondary
                    )
                }

                // Segmented Pill: Day | Week | Month
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        SleepPeriodTab.entries.forEach { tab ->
                            val selected = period == tab
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) SurfaceElevated else Color.Transparent)
                                    .clickable { period = tab }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = { showLogDialog = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Outlined.EditCalendar, contentDescription = "Log Sleep", tint = TextPrimary)
                }
            }
        }

        // Date / Week / Month Stepper
        item {
            val today = LocalDate.now()
            val headerTitle = when (period) {
                SleepPeriodTab.DAY -> when (selectedDate) {
                    today -> "Today, ${selectedDate.format(DateTimeFormatter.ofPattern("MMM dd"))}"
                    today.minusDays(1) -> "Yesterday, ${selectedDate.format(DateTimeFormatter.ofPattern("MMM dd"))}"
                    else -> selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM dd yyyy"))
                }
                SleepPeriodTab.WEEK -> {
                    val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    if (selectedWeekStart == currentWeekStart) {
                        "This week"
                    } else {
                        val end = selectedWeekStart.plusDays(6)
                        "${selectedWeekStart.format(DateTimeFormatter.ofPattern("MMM d"))} – ${end.format(DateTimeFormatter.ofPattern("MMM d"))}"
                    }
                }
                SleepPeriodTab.MONTH -> selectedMonth.format(DateTimeFormatter.ofPattern("MMMM, yyyy"))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    when (period) {
                        SleepPeriodTab.DAY -> selectedDate = selectedDate.minusDays(1)
                        SleepPeriodTab.WEEK -> selectedWeekStart = selectedWeekStart.minusWeeks(1)
                        SleepPeriodTab.MONTH -> selectedMonth = selectedMonth.minusMonths(1)
                    }
                }) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous", tint = TextPrimary)
                }

                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                IconButton(onClick = {
                    when (period) {
                        SleepPeriodTab.DAY -> selectedDate = selectedDate.plusDays(1)
                        SleepPeriodTab.WEEK -> selectedWeekStart = selectedWeekStart.plusWeeks(1)
                        SleepPeriodTab.MONTH -> selectedMonth = selectedMonth.plusMonths(1)
                    }
                }) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Next", tint = TextPrimary)
                }
            }
        }

        when (period) {
            SleepPeriodTab.DAY -> {
                // Live Post-Bedtime Detection Banner (highlights if user is still walking / using phone after bedtime)
                item {
                    LiveNightDetectionCard(
                        liveStatus = liveStatus,
                        bedHour = bedHour,
                        bedMin = bedMin,
                        isMonitorEnabled = isMonitorEnabled,
                        onMarkStillAwake = {
                            vm.logPostBedtimeStillAwake(stepDelta = 0, reason = "User awake after bedtime")
                            Toast.makeText(context, "Logged awake check — sleep timer paused", Toast.LENGTH_SHORT).show()
                        },
                        onCheckSensors = {
                            vm.refreshOvernightSleepCheck {
                                Toast.makeText(context, "Checked step & screen sensors", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onOpenSchedule = onOpenProfile
                    )
                }

                if (sessionForDay == null) {
                    item {
                        EmptyDaySleepCard(
                            dateIso = selectedIso,
                            sleepGoalMin = sleepGoalMin,
                            onLogSleep = { showLogDialog = true },
                            onScanSensors = {
                                vm.refreshOvernightSleepCheck { s ->
                                    if (s != null) {
                                        Toast.makeText(context, "Analyzed last night's sleep", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Tap Log Sleep to enter bedtime & wake time", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                    }
                } else {
                    val insight = SleepEngine.getInsight(
                        session = sessionForDay,
                        goalMinutes = sleepGoalMin,
                        calorieDeficit = dayCalorieSummary.calorieDeficit
                    )

                    // Concentric Sleep Score Ring + Status Title
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SleepConcentricRing(
                                score = sessionForDay.sleepScore,
                                durationMinutes = sessionForDay.totalSleepMinutes,
                                goalMinutes = sleepGoalMin
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = insight.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = insight.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }

                    // Draft Confirmation Bar if auto-detected
                    if (sessionForDay.detectionStatus != "Confirmed" && sessionForDay.detectionStatus != "Manual") {
                        item {
                            Surface(
                                color = SleepVioletTrack.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SleepViolet.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            sessionForDay.detectionStatus.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SleepPink
                                        )
                                        if (sessionForDay.notes.isNotBlank()) {
                                            Text(
                                                sessionForDay.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TextButton(onClick = { showLogDialog = true }) {
                                            Text("Edit", color = TextSecondary)
                                        }
                                        Button(
                                            onClick = {
                                                vm.confirmSleepSession(sessionForDay)
                                                Toast.makeText(context, "Sleep confirmed & saved", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = SleepViolet),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Confirm", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2 Side-by-Side Metric Cards: Sleep time + Sleep quality
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SleepKpiTile(
                                icon = Icons.Outlined.Bedtime,
                                iconTint = SleepViolet,
                                label = "Sleep time",
                                value = SleepEngine.formatDuration(sessionForDay.totalSleepMinutes),
                                tag = insight.durationTag,
                                tagColor = if (insight.durationTag == "Low") SleepAwakeColor else SleepGoodGreen,
                                modifier = Modifier.weight(1f)
                            )
                            SleepKpiTile(
                                icon = Icons.Outlined.AutoAwesome,
                                iconTint = SleepPink,
                                label = "Sleep quality",
                                value = "${sessionForDay.qualityPercent}%",
                                tag = insight.qualityTag,
                                tagColor = if (insight.qualityTag == "Low") SleepAwakeColor else SleepOchreOrGreen(insight.qualityTag),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Sleep Stage Timeline Bar + Bedtime / Pickups / Wake Time
                    item {
                        SleepTimelineCard(session = sessionForDay)
                    }

                    // 2x2 Stage Cards (Deep, Core, REM, Awake)
                    item {
                        val totalSpan = (sessionForDay.deepMinutes + sessionForDay.coreMinutes + sessionForDay.remMinutes + sessionForDay.awakeMinutes)
                            .coerceAtLeast(1)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StageBreakdownTile(
                                    title = "Deep",
                                    dotColor = SleepDeepColor,
                                    minutes = sessionForDay.deepMinutes,
                                    percent = ((sessionForDay.deepMinutes * 100.0) / totalSpan).roundToInt(),
                                    statusText = if (sessionForDay.deepMinutes < 55) "Low" else "Good",
                                    isWarning = sessionForDay.deepMinutes < 55,
                                    modifier = Modifier.weight(1f)
                                )
                                StageBreakdownTile(
                                    title = "Core",
                                    dotColor = SleepCoreColor,
                                    minutes = sessionForDay.coreMinutes,
                                    percent = ((sessionForDay.coreMinutes * 100.0) / totalSpan).roundToInt(),
                                    statusText = "Good",
                                    isWarning = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StageBreakdownTile(
                                    title = "REM",
                                    dotColor = SleepRemColor,
                                    minutes = sessionForDay.remMinutes,
                                    percent = ((sessionForDay.remMinutes * 100.0) / totalSpan).roundToInt(),
                                    statusText = if (sessionForDay.remMinutes < 60) "Low" else "Good",
                                    isWarning = sessionForDay.remMinutes < 60,
                                    modifier = Modifier.weight(1f)
                                )
                                StageBreakdownTile(
                                    title = "Awake",
                                    dotColor = SleepAwakeColor,
                                    minutes = sessionForDay.awakeMinutes,
                                    percent = ((sessionForDay.awakeMinutes * 100.0) / totalSpan).roundToInt(),
                                    statusText = "${sessionForDay.pickupCount} pickups",
                                    isWarning = sessionForDay.pickupCount > 2 || sessionForDay.awakeMinutes > 45,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = "Phone-only estimation: 90-min cycles + real step/screen awakenings (no heart-rate watch sensor).",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    // Detected Night Movement Events (Post-bedtime steps / screen unlocks / mid-night walks)
                    if (eventsForDay.isNotEmpty() || sessionForDay.postBedtimeSteps > 0 || sessionForDay.midNightSteps > 0) {
                        item {
                            NightEventsCard(
                                events = eventsForDay,
                                postBedtimeSteps = sessionForDay.postBedtimeSteps,
                                midNightSteps = sessionForDay.midNightSteps,
                                onEdit = { showLogDialog = true },
                                onDelete = {
                                    vm.deleteSleepSession(sessionForDay)
                                    Toast.makeText(context, "Sleep entry deleted", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }

            SleepPeriodTab.WEEK -> {
                val weekDates = (0..6).map { selectedWeekStart.plusDays(it.toLong()) }
                val weekSessions = weekDates.mapNotNull { sleepByDate[it.toString()] }
                val prevWeekDates = (0..6).map { selectedWeekStart.minusWeeks(1).plusDays(it.toLong()) }
                val prevWeekSessions = prevWeekDates.mapNotNull { sleepByDate[it.toString()] }

                item {
                    PeriodSleepSummaryView(
                        sessions = weekSessions,
                        previousSessions = prevWeekSessions,
                        periodWord = "week",
                        goalMinutes = sleepGoalMin,
                        bars = weekDates.map { d ->
                            val s = sleepByDate[d.toString()]
                            SleepBarDatum(
                                labelTop = d.dayOfMonth.toString(),
                                labelBottom = d.format(DateTimeFormatter.ofPattern("EEE")),
                                minutes = s?.totalSleepMinutes ?: 0
                            )
                        }
                    )
                }
            }

            SleepPeriodTab.MONTH -> {
                val daysInMonth = selectedMonth.lengthOfMonth()
                val monthDates = (1..daysInMonth).map { selectedMonth.atDay(it) }
                val monthSessions = monthDates.mapNotNull { sleepByDate[it.toString()] }
                val prevMonth = selectedMonth.minusMonths(1)
                val prevMonthSessions = (1..prevMonth.lengthOfMonth()).mapNotNull { sleepByDate[prevMonth.atDay(it).toString()] }

                item {
                    PeriodSleepSummaryView(
                        sessions = monthSessions,
                        previousSessions = prevMonthSessions,
                        periodWord = "month",
                        goalMinutes = sleepGoalMin,
                        bars = monthDates.map { d ->
                            val s = sleepByDate[d.toString()]
                            val showLbl = d.dayOfMonth == 1 || d.dayOfMonth % 5 == 0 || d.dayOfMonth == daysInMonth
                            SleepBarDatum(
                                labelTop = if (showLbl) d.dayOfMonth.toString() else "",
                                labelBottom = "",
                                minutes = s?.totalSleepMinutes ?: 0
                            )
                        }
                    )
                }
            }
        }
    }

    if (showLogDialog) {
        LogOrEditSleepDialog(
            dateIso = selectedIso,
            existing = sessionForDay,
            defaultBedHour = bedHour,
            defaultBedMinute = bedMin,
            defaultWakeHour = wakeHour,
            defaultWakeMinute = wakeMin,
            onDismiss = { showLogDialog = false },
            onSave = { inBedMs, sleepStartMs, wakeMs, pickups, awakeExtraMin, postSteps, midSteps, status, notes ->
                vm.saveSleepSession(
                    dateIso = selectedIso,
                    inBedAtMillis = inBedMs,
                    sleepStartMillis = sleepStartMs,
                    wakeTimeMillis = wakeMs,
                    pickupCount = pickups,
                    awakeMinutesExtra = awakeExtraMin,
                    postBedtimeSteps = postSteps,
                    midNightSteps = midSteps,
                    status = status,
                    source = "Manual",
                    notes = notes,
                    existingId = sessionForDay?.id
                )
                Toast.makeText(context, "Sleep saved", Toast.LENGTH_SHORT).show()
                showLogDialog = false
            }
        )
    }
}

private fun SleepOchreOrGreen(tag: String): Color =
    if (tag == "Fair") SleepAwakeColor else SleepGoodGreen

@Composable
private fun SleepConcentricRing(
    score: Int,
    durationMinutes: Int,
    goalMinutes: Int
) {
    val goalProgress = (durationMinutes.toFloat() / goalMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val scoreProgress = (score.toFloat() / 100f).coerceIn(0f, 1f)

    Box(modifier = Modifier.size(196.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerStroke = 18.dp.toPx()
            val innerStroke = 18.dp.toPx()
            val outerPad = outerStroke / 2f + 4.dp.toPx()
            val innerPad = outerStroke + innerStroke / 2f + 12.dp.toPx()

            drawArc(
                color = SleepVioletTrack,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(outerPad, outerPad),
                size = Size(size.width - outerPad * 2, size.height - outerPad * 2),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = SleepViolet,
                startAngle = -90f,
                sweepAngle = 360f * goalProgress,
                useCenter = false,
                topLeft = Offset(outerPad, outerPad),
                size = Size(size.width - outerPad * 2, size.height - outerPad * 2),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )

            drawArc(
                color = SleepPinkTrack,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(innerPad, innerPad),
                size = Size(size.width - innerPad * 2, size.height - innerPad * 2),
                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = SleepPink,
                startAngle = -90f,
                sweepAngle = 360f * scoreProgress,
                useCenter = false,
                topLeft = Offset(innerPad, innerPad),
                size = Size(size.width - innerPad * 2, size.height - innerPad * 2),
                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = score.toString(),
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Sleep score",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SleepKpiTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    tag: String,
    tagColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(15.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(tagColor))
                Text(tag, style = MaterialTheme.typography.labelMedium, color = tagColor, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SleepTimelineCard(session: SleepSessionEntity) {
    val segments = remember(session.segmentsJson) { SleepEngine.decodeSegments(session.segmentsJson) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("hh:mm a") }
    val zone = ZoneId.systemDefault()
    val startText = remember(session.sleepStartMillis) {
        runCatching { Instant.ofEpochMilli(session.sleepStartMillis).atZone(zone).format(timeFmt) }.getOrDefault("--")
    }
    val wakeText = remember(session.wakeTimeMillis) {
        runCatching { Instant.ofEpochMilli(session.wakeTimeMillis).atZone(zone).format(timeFmt) }.getOrDefault("--")
    }

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (segments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceElevated)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    segments.forEach { seg ->
                        val color = when (seg.type) {
                            SleepStageType.DEEP -> SleepDeepColor
                            SleepStageType.CORE -> SleepCoreColor
                            SleepStageType.REM -> SleepRemColor
                            SleepStageType.AWAKE -> SleepAwakeColor
                        }
                        Box(
                            modifier = Modifier
                                .weight(seg.durationMin.toFloat().coerceAtLeast(1f))
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.Bed, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                    Text(startText, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }

                val midLabel = if (session.postBedtimeSteps > 0) {
                    "${session.postBedtimeSteps} post-bed steps"
                } else {
                    "${session.pickupCount} wakeups"
                }
                Text(midLabel, style = MaterialTheme.typography.labelMedium, color = SleepPink)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.WbSunny, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                    Text(wakeText, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun StageBreakdownTile(
    title: String,
    dotColor: Color,
    minutes: Int,
    percent: Int,
    statusText: String,
    isWarning: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor))
                    Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
                }
                Text("$percent%", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            Text(
                text = SleepEngine.formatDuration(minutes),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = if (isWarning) DangerRed else SleepGoodGreen,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun LiveNightDetectionCard(
    liveStatus: LiveBedtimeEvaluation,
    bedHour: Int,
    bedMin: Int,
    isMonitorEnabled: Boolean,
    onMarkStillAwake: () -> Unit,
    onCheckSensors: () -> Unit,
    onOpenSchedule: () -> Unit
) {
    val isAlert = liveStatus.state == OvernightState.NOT_ASLEEP_YET_STEPS ||
        liveStatus.state == OvernightState.NOT_ASLEEP_YET_SCREEN
    val borderColor = if (isAlert) SleepAwakeColor.copy(alpha = 0.75f) else BorderSubtle
    val badgeColor = if (isAlert) SleepAwakeColor else SleepViolet

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        if (isAlert) Icons.Outlined.DirectionsWalk else Icons.Outlined.NightlightRound,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isMonitorEnabled) "NIGHT SENSOR MONITOR" else "MONITOR PAUSED",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor
                    )
                }
                Text(
                    text = "Target ${String.format("%02d:%02d", bedHour, bedMin)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.clickable { onOpenSchedule() }
                )
            }
            Text(liveStatus.headline, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Text(liveStatus.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCheckSensors,
                    border = BorderStroke(1.dp, SleepViolet.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Check Steps Now", color = SleepPink, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onMarkStillAwake,
                    border = BorderStroke(1.dp, SleepAwakeColor.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Not Asleep Yet", color = SleepAwakeColor, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun EmptyDaySleepCard(
    dateIso: String,
    sleepGoalMin: Int,
    onLogSleep: () -> Unit,
    onScanSensors: () -> Unit
) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SleepConcentricRing(score = 0, durationMinutes = 0, goalMinutes = sleepGoalMin)
            Text("No Sleep Logged for $dateIso", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(
                "Tap Check Steps & Sensors to analyze phone movement overnight, or enter your Bedtime & Wake Time manually.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onScanSensors,
                    border = BorderStroke(1.dp, SleepViolet),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Check Sensors", color = SleepPink)
                }
                Button(
                    onClick = onLogSleep,
                    colors = ButtonDefaults.buttonColors(containerColor = SleepViolet),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Log Sleep", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun NightEventsCard(
    events: List<SleepMovementEventEntity>,
    postBedtimeSteps: Int,
    midNightSteps: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("OVERNIGHT STEP & SCREEN LOG", style = MaterialTheme.typography.labelMedium, color = SleepPink)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Edit", style = MaterialTheme.typography.labelMedium, color = AccentSteel, modifier = Modifier.clickable { onEdit() })
                    Text("Delete", style = MaterialTheme.typography.labelMedium, color = DangerRed, modifier = Modifier.clickable { onDelete() })
                }
            }
            if (postBedtimeSteps > 0 || midNightSteps > 0) {
                Text(
                    "Post-bedtime steps: $postBedtimeSteps  •  Mid-night steps: $midNightSteps",
                    style = MaterialTheme.typography.labelMedium,
                    color = SleepAwakeColor
                )
            }
            events.take(8).forEach { ev ->
                Text("• ${ev.description}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
        }
    }
}

private data class SleepBarDatum(
    val labelTop: String,
    val labelBottom: String,
    val minutes: Int
)

@Composable
private fun PeriodSleepSummaryView(
    sessions: List<SleepSessionEntity>,
    previousSessions: List<SleepSessionEntity>,
    periodWord: String,
    goalMinutes: Int,
    bars: List<SleepBarDatum>
) {
    val valid = sessions.filter { it.totalSleepMinutes > 0 }
    val avgMinutes = if (valid.isNotEmpty()) valid.map { it.totalSleepMinutes }.average().roundToInt() else 0
    val avgQuality = if (valid.isNotEmpty()) valid.map { it.qualityPercent }.average().roundToInt() else 0
    val avgDeep = if (valid.isNotEmpty()) valid.map { it.deepMinutes }.average().roundToInt() else 0
    val avgPickups = if (valid.isNotEmpty()) valid.map { it.pickupCount }.average() else 0.0
    val totalMinutes = valid.sumOf { it.totalSleepMinutes }

    val prevValid = previousSessions.filter { it.totalSleepMinutes > 0 }
    val prevAvgMinutes = if (prevValid.isNotEmpty()) prevValid.map { it.totalSleepMinutes }.average().roundToInt() else 0
    val diffMinutes = avgMinutes - prevAvgMinutes
    val diffPct = if (prevAvgMinutes > 0) (((avgMinutes - prevAvgMinutes).toDouble() / prevAvgMinutes) * 100.0).roundToInt() else 0

    val bestDeep = valid.maxByOrNull { it.deepMinutes }
    val bestQuality = valid.maxByOrNull { it.qualityPercent }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Big Avg Sleep Time Header + 3 Sub KPIs (matching Week & Month mockup)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = SleepEngine.formatDuration(avgMinutes),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text("Avg sleep time", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("$avgQuality%", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text("Avg sleep quality", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(SleepEngine.formatDuration(avgDeep), style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text("Avg deep sleep", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(String.format("%.1f", avgPickups), style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text("Avg wakeups", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        // Bar Chart with Dashed Goal Line
        Surface(
            color = SurfaceDark,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val maxMin = maxOf(goalMinutes + 60, bars.maxOfOrNull { it.minutes } ?: goalMinutes).coerceAtLeast(360)
                Text(
                    text = "Goal: ${SleepEngine.formatDuration(goalMinutes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                Canvas(modifier = Modifier.fillMaxWidth().height(155.dp)) {
                    val goalY = size.height * (1f - (goalMinutes.toFloat() / maxMin.toFloat()).coerceIn(0f, 1f))
                    drawLine(
                        color = TextSecondary.copy(alpha = 0.55f),
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )

                    val n = bars.size.coerceAtLeast(1)
                    val slotW = size.width / n
                    val barW = (slotW * 0.58f).coerceIn(4f, 44f)
                    bars.forEachIndexed { idx, b ->
                        val ratio = (b.minutes.toFloat() / maxMin.toFloat()).coerceIn(0f, 1f)
                        val barH = (size.height * ratio).coerceAtLeast(if (b.minutes > 0) 6f else 2f)
                        val left = idx * slotW + (slotW - barW) / 2f
                        val top = size.height - barH
                        val barColor = when {
                            b.minutes <= 0 -> SleepMutedBar.copy(alpha = 0.35f)
                            b.minutes >= goalMinutes -> SleepViolet
                            else -> SleepMutedBar
                        }
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }

                // X-axis Labels
                Row(modifier = Modifier.fillMaxWidth()) {
                    bars.forEach { b ->
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (b.labelTop.isNotEmpty()) {
                                Text(b.labelTop, style = MaterialTheme.typography.labelSmall, color = TextSecondary, fontSize = 9.sp)
                            }
                            if (b.labelBottom.isNotEmpty()) {
                                Text(b.labelBottom, style = MaterialTheme.typography.labelSmall, color = TextSecondary, fontSize = 9.sp)
                            }
                        }
                    }
                }

                // Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("┄ Goal line   ", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(SleepViolet))
                    Text(" Goal met   ", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(SleepMutedBar))
                    Text(" Goal not met", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        // 2x2 Summary Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PeriodStatBox(
                icon = Icons.Outlined.Bed,
                iconTint = SleepCoreColor,
                primary = SleepEngine.formatDuration(totalMinutes),
                secondary = "${valid.size} nights logged",
                label = "Total sleep time",
                modifier = Modifier.weight(1f)
            )
            val sign = if (diffMinutes >= 0) "+" else "-"
            val deltaText = if (prevValid.isEmpty()) "No prev $periodWord" else "$sign${SleepEngine.formatDuration(abs(diffMinutes))}"
            val pctTag = if (prevValid.isEmpty()) "" else "${if (diffPct >= 0) "+" else ""}$diffPct%"
            PeriodStatBox(
                icon = Icons.Outlined.TrendingUp,
                iconTint = if (diffMinutes >= 0) SleepGoodGreen else SleepAwakeColor,
                primary = deltaText,
                secondary = pctTag,
                label = "vs previous $periodWord avg",
                modifier = Modifier.weight(1f)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PeriodStatBox(
                icon = Icons.Outlined.Bedtime,
                iconTint = SleepDeepColor,
                primary = if (bestDeep != null) SleepEngine.formatDuration(bestDeep.deepMinutes) else "--",
                secondary = bestDeep?.dateIso ?: "",
                label = "Best deep sleep",
                modifier = Modifier.weight(1f)
            )
            PeriodStatBox(
                icon = Icons.Outlined.AutoAwesome,
                iconTint = SleepPink,
                primary = if (bestQuality != null) "${bestQuality.qualityPercent}%" else "--",
                secondary = bestQuality?.dateIso ?: "",
                label = "Best sleep quality",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PeriodStatBox(
    icon: ImageVector,
    iconTint: Color,
    primary: String,
    secondary: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                if (secondary.isNotEmpty()) {
                    Text(secondary, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(primary, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun LogOrEditSleepDialog(
    dateIso: String,
    existing: SleepSessionEntity?,
    defaultBedHour: Int,
    defaultBedMinute: Int,
    defaultWakeHour: Int,
    defaultWakeMinute: Int,
    onDismiss: () -> Unit,
    onSave: (
        inBedMs: Long,
        sleepStartMs: Long,
        wakeMs: Long,
        pickups: Int,
        awakeExtraMin: Int,
        postSteps: Int,
        midSteps: Int,
        status: String,
        notes: String
    ) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val initBedTime = existing?.let {
        Instant.ofEpochMilli(it.sleepStartMillis).atZone(zone).toLocalTime()
    } ?: LocalTime.of(defaultBedHour, defaultBedMinute)
    val initWakeTime = existing?.let {
        Instant.ofEpochMilli(it.wakeTimeMillis).atZone(zone).toLocalTime()
    } ?: LocalTime.of(defaultWakeHour, defaultWakeMinute)

    var bedHourText by remember { mutableStateOf(String.format("%02d", initBedTime.hour)) }
    var bedMinText by remember { mutableStateOf(String.format("%02d", initBedTime.minute)) }
    var wakeHourText by remember { mutableStateOf(String.format("%02d", initWakeTime.hour)) }
    var wakeMinText by remember { mutableStateOf(String.format("%02d", initWakeTime.minute)) }
    var latencyText by remember { mutableStateOf("15") }
    var pickupsText by remember { mutableStateOf((existing?.pickupCount ?: 0).toString()) }
    var postStepsText by remember { mutableStateOf((existing?.postBedtimeSteps ?: 0).toString()) }
    var midStepsText by remember { mutableStateOf((existing?.midNightSteps ?: 0).toString()) }
    var isAllNighter by remember { mutableStateOf(existing?.totalSleepMinutes == 0 && existing.detectionStatus.contains("All-Nighter")) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Log / Edit Sleep ($dateIso)", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(checked = isAllNighter, onCheckedChange = { isAllNighter = it })
                    Text("Did not sleep (All-nighter / 0h)", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                }

                if (!isAllNighter) {
                    Text("Fell Asleep Time (24h)", style = MaterialTheme.typography.labelMedium, color = SleepPink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bedHourText,
                            onValueChange = { bedHourText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Hour (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bedMinText,
                            onValueChange = { bedMinText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Minute") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Wake Up Time (24h)", style = MaterialTheme.typography.labelMedium, color = SleepPink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wakeHourText,
                            onValueChange = { wakeHourText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Hour (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = wakeMinText,
                            onValueChange = { wakeMinText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Minute") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = latencyText,
                            onValueChange = { latencyText = it.filter(Char::isDigit) },
                            label = { Text("Fall-asleep delay (m)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pickupsText,
                            onValueChange = { pickupsText = it.filter(Char::isDigit) },
                            label = { Text("Night wakeups") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = postStepsText,
                            onValueChange = { postStepsText = it.filter(Char::isDigit) },
                            label = { Text("Post-bedtime steps") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = midStepsText,
                            onValueChange = { midStepsText = it.filter(Char::isDigit) },
                            label = { Text("Mid-night steps") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    placeholder = { Text("e.g. Walked around at 11:30 PM before sleeping") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bH = (bedHourText.toIntOrNull() ?: defaultBedHour).coerceIn(0, 23)
                    val bM = (bedMinText.toIntOrNull() ?: defaultBedMinute).coerceIn(0, 59)
                    val wH = (wakeHourText.toIntOrNull() ?: defaultWakeHour).coerceIn(0, 23)
                    val wM = (wakeMinText.toIntOrNull() ?: defaultWakeMinute).coerceIn(0, 59)
                    val (startMs, wakeMs) = SleepEngine.scheduledWindowMillis(dateIso, bH, bM, wH, wM, zone)
                    if (isAllNighter) {
                        onSave(startMs, startMs, startMs, pickupsText.toIntOrNull() ?: 0, 0, postStepsText.toIntOrNull() ?: 0, 0, "All-Nighter (Manual)", notes)
                    } else {
                        val lat = (latencyText.toIntOrNull() ?: 15).coerceIn(0, 180)
                        val inBedMs = startMs - lat * 60_000L
                        val pickups = pickupsText.toIntOrNull() ?: 0
                        val midSteps = midStepsText.toIntOrNull() ?: 0
                        val awakeExtra = (pickups * 8) + if (midSteps > 40) 10 else 0
                        onSave(
                            inBedMs,
                            startMs,
                            wakeMs,
                            pickups,
                            awakeExtra,
                            postStepsText.toIntOrNull() ?: 0,
                            midSteps,
                            "Confirmed",
                            notes
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SleepViolet)
            ) {
                Text("Save Sleep Log", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
