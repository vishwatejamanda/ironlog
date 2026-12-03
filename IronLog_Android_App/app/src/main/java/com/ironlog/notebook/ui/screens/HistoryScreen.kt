package com.ironlog.notebook.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ironlog.notebook.MainViewModel
import com.ironlog.notebook.data.CalorieCalculator
import com.ironlog.notebook.ui.theme.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    vm: MainViewModel,
    onOpenDateInEditor: (String) -> Unit
) {
    val allSessions by vm.allSessions.collectAsState()
    val allCardio by vm.allCardio.collectAsState()
    val allFood by vm.allFood.collectAsState()
    val allDailySteps by vm.allDailySteps.collectAsState()
    val allSleep by vm.allSleepSessions.collectAsState()
    val userProfile by vm.userProfile.collectAsState()
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var pickedDate by remember { mutableStateOf(LocalDate.now()) }

    val datesWithWorkouts = remember(allSessions, allCardio, allFood, allDailySteps, allSleep) {
        allSessions.map { it.session.dateIso }.toSet() +
            allCardio.map { it.dateIso }.toSet() +
            allFood.map { it.dateIso }.toSet() +
            allDailySteps.filter { it.steps > 0 }.map { it.dateIso }.toSet() +
            allSleep.map { it.dateIso }.toSet()
    }

    val pickedIso = pickedDate.toString()
    val pickedSessions = remember(allSessions, pickedIso) {
        allSessions.filter { it.session.dateIso == pickedIso }
    }

    val pickedCardio = remember(allCardio, pickedIso) {
        allCardio.filter { it.dateIso == pickedIso }
    }

    val pickedFood = remember(allFood, pickedIso) {
        allFood.filter { it.dateIso == pickedIso }
    }

    val pickedSteps = remember(allDailySteps, pickedIso) {
        allDailySteps.firstOrNull { it.dateIso == pickedIso }?.steps ?: 0
    }

    val pickedSleep = remember(allSleep, pickedIso) {
        allSleep.firstOrNull { it.dateIso == pickedIso }
    }

    val pickedSummary = remember(pickedIso, userProfile, pickedSessions, pickedCardio, pickedSteps, pickedFood) {
        CalorieCalculator.buildDailySummary(
            dateIso = pickedIso,
            profile = userProfile,
            sessionsForDate = pickedSessions,
            cardioForDate = pickedCardio,
            dailySteps = pickedSteps,
            foodForDate = pickedFood
        )
    }

    val pickedStory = remember(pickedSummary, pickedSessions, pickedCardio, pickedFood, pickedSteps, pickedSleep) {
        CalorieCalculator.buildDayStory(
            summary = pickedSummary,
            sessionsForDate = pickedSessions,
            cardioForDate = pickedCardio,
            foodForDate = pickedFood,
            dailySteps = pickedSteps,
            sleepForDate = pickedSleep
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            text = "WORKOUT CALENDAR & HISTORY",
            style = MaterialTheme.typography.labelMedium,
            color = AccentPrimary,
            modifier = Modifier.padding(top = 14.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = "Prev Month", tint = TextPrimary)
            }
            Text(
                text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "Next Month", tint = TextPrimary)
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                Text(
                    text = d,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        val firstOfMonth = currentMonth.atDay(1)
        val leadingEmpty = (firstOfMonth.dayOfWeek.value - 1)
        val daysInMonth = currentMonth.lengthOfMonth()
        val totalCells = leadingEmpty + daysInMonth
        val rows = (totalCells + 6) / 7

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - leadingEmpty + 1
                        if (dayNum in 1..daysInMonth) {
                            val cellDate = currentMonth.atDay(dayNum)
                            val iso = cellDate.toString()
                            val hasLog = datesWithWorkouts.contains(iso)
                            val isSelected = cellDate == pickedDate

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> AccentPrimary.copy(alpha = 0.22f)
                                            hasLog -> SurfaceElevated
                                            else -> SurfaceDark
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) AccentPrimary else if (hasLog) AccentPrimary.copy(alpha = 0.45f) else BorderSubtle,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { pickedDate = cellDate }
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (hasLog || isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) AccentPrimary else TextPrimary
                                    )
                                    if (hasLog) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(AccentPrimary)
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = pickedDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Button(
                onClick = { onOpenDateInEditor(pickedDate.toString()) },
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated),
                border = BorderStroke(1.dp, AccentPrimary)
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, tint = AccentPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (pickedSessions.isEmpty() && pickedCardio.isEmpty()) "Log on Date" else "Open & Edit", color = AccentPrimary)
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            item {
                // 4-Metric Summary Card: Steps, Burned, Intake, Deficit
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HistoryStatCell("STEPS", "$pickedSteps", AccentSteel, Modifier.weight(1f))
                            HistoryStatCell("BURNED", "${pickedSummary.totalActivityBurn} kcal", AccentOchre, Modifier.weight(1f))
                            HistoryStatCell("INTAKE", "${pickedSummary.totalFoodIntake} kcal", TextPrimary, Modifier.weight(1f))
                            val defTitle = if (pickedSummary.calorieDeficit >= 0) "DEFICIT" else "SURPLUS"
                            val defVal = "${kotlin.math.abs(pickedSummary.calorieDeficit)} kcal"
                            HistoryStatCell(
                                defTitle,
                                defVal,
                                if (pickedSummary.calorieDeficit >= 0) AccentPrimary else DangerRed,
                                Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                // Morning-to-Night Day Summary in Simple English
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AccentPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Article, contentDescription = null, tint = AccentPrimary, modifier = Modifier.size(16.dp))
                            Text("DAY SUMMARY (MORNING TO NIGHT)", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                        }
                        pickedStory.forEach { line ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = line.phase.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentSteel,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = line.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            if (pickedSessions.isEmpty() && pickedCardio.isEmpty() && pickedFood.isEmpty() && pickedSteps == 0 && pickedSleep == null) {
                item {
                    Text("No workouts, cardio, steps, sleep, or food recorded on this date.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                if (pickedSleep != null) {
                    item {
                        Surface(
                            color = SurfaceDark,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFF9333EA).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Sleep • ${com.ironlog.notebook.data.SleepEngine.formatDuration(pickedSleep.totalSleepMinutes)} • Score ${pickedSleep.sleepScore} (${pickedSleep.qualityPercent}%)",
                                    fontWeight = FontWeight.SemiBold,
                                    color = androidx.compose.ui.graphics.Color(0xFFF472B6)
                                )
                                Text(
                                    "Deep ${com.ironlog.notebook.data.SleepEngine.formatDuration(pickedSleep.deepMinutes)} · Core ${com.ironlog.notebook.data.SleepEngine.formatDuration(pickedSleep.coreMinutes)} · REM ${com.ironlog.notebook.data.SleepEngine.formatDuration(pickedSleep.remMinutes)} · ${pickedSleep.pickupCount} wakeups",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                if (pickedSleep.postBedtimeSteps > 0) {
                                    Text(
                                        "Post-bedtime steps detected: ${pickedSleep.postBedtimeSteps}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AccentOchre
                                    )
                                }
                            }
                        }
                    }
                }
                if (pickedFood.isNotEmpty()) {
                    item {
                        Surface(
                            color = SurfaceDark,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AccentOchre.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().clickable { onOpenDateInEditor(pickedDate.toString()) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Food Intake • ${pickedSummary.totalFoodIntake} kcal", fontWeight = FontWeight.SemiBold, color = AccentOchre)
                                pickedFood.forEach { f ->
                                    Text("• [${f.mealCategory}] ${f.foodName} (${f.totalCalories} kcal)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
                items(pickedCardio) { c ->
                    val kcal = CalorieCalculator.calculateCardioCalories(c, pickedSummary.bodyWeightKg)
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AccentSteel.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenDateInEditor(pickedDate.toString()) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${c.activityType} • ${c.durationMinutes} min • $kcal kcal", fontWeight = FontWeight.SemiBold, color = AccentSteel)
                            val details = buildList {
                                if (c.distanceKm > 0) add("${formatNum(c.distanceKm)} km")
                                if (c.inclinePercent > 0) add("${formatNum(c.inclinePercent)}% incline")
                                if (c.steps > 0) add("${c.steps} steps")
                            }.joinToString(" · ")
                            if (details.isNotEmpty()) {
                                Text(details, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                            if (c.notes.isNotBlank()) {
                                Text("Note: ${c.notes}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            }
                        }
                    }
                }
                items(pickedSessions) { sb ->
                    val sessKcal = sb.exercises.sumOf {
                        CalorieCalculator.calculateExerciseCalories(it.exercise.exerciseName, it.sets, pickedSummary.bodyWeightKg)
                    }
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenDateInEditor(pickedDate.toString()) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${sb.session.workoutLabel} • $sessKcal kcal", fontWeight = FontWeight.SemiBold, color = AccentPrimary)
                            sb.exercises.sortedBy { it.exercise.orderIndex }.forEach { ex ->
                                val setsLine = ex.sets.sortedBy { it.setNumber }
                                    .joinToString(", ") { "${formatNum(it.weightKg)}kg×${it.reps}" }
                                val exKcal = CalorieCalculator.calculateExerciseCalories(ex.exercise.exerciseName, ex.sets, pickedSummary.bodyWeightKg)
                                Text("• ${ex.exercise.exerciseName}: $setsLine ($exKcal kcal)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                            if (sb.session.notes.isNotBlank()) {
                                Text("Note: ${sb.session.notes}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryStatCell(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
    }
}
