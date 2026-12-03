package com.ironlog.notebook.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.ironlog.notebook.MainViewModel
import com.ironlog.notebook.data.CalorieCalculator
import com.ironlog.notebook.ui.theme.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class ExercisePoint(
    val dateIso: String,
    val maxWeight: Double,
    val totalReps: Int,
    val totalVolume: Double
)

@Composable
fun ProgressScreen(vm: MainViewModel) {
    val allSessions by vm.allSessions.collectAsState()
    val allCardio by vm.allCardio.collectAsState()
    val todaySteps by vm.todaySteps.collectAsState()
    val allDailySteps by vm.allDailySteps.collectAsState()
    val allFood by vm.allFood.collectAsState()
    val allSleep by vm.allSleepSessions.collectAsState()
    val userProfile by vm.userProfile.collectAsState()

    val today = remember { LocalDate.now() }
    val todayIso = today.toString()
    val todaySummary = remember(todayIso, userProfile, allSessions, allCardio, todaySteps, allFood) {
        CalorieCalculator.buildDailySummary(
            dateIso = todayIso,
            profile = userProfile,
            sessionsForDate = allSessions.filter { it.session.dateIso == todayIso },
            cardioForDate = allCardio.filter { it.dateIso == todayIso },
            dailySteps = todaySteps?.steps ?: 0,
            foodForDate = allFood.filter { it.dateIso == todayIso }
        )
    }
    val totalWorkouts = allSessions.size
    val totalSets = remember(allSessions) {
        allSessions.sumOf { s -> s.exercises.sumOf { it.sets.size } }
    }
    val weeklyCount = remember(allSessions) {
        allSessions.count {
            val d = runCatching { LocalDate.parse(it.session.dateIso) }.getOrNull()
            d != null && ChronoUnit.DAYS.between(d, today) in 0..6
        }
    }
    val monthlyCount = remember(allSessions) {
        allSessions.count {
            val d = runCatching { LocalDate.parse(it.session.dateIso) }.getOrNull()
            d != null && ChronoUnit.DAYS.between(d, today) in 0..29
        }
    }
    val totalCardioDist = remember(allCardio) { allCardio.sumOf { it.distanceKm } }
    val totalTrackedSteps = remember(allDailySteps) { allDailySteps.sumOf { it.steps } }

    val exerciseNames = remember(allSessions) {
        allSessions.flatMap { it.exercises }
            .map { it.exercise.exerciseName.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sorted()
    }

    var selectedExercise by remember(exerciseNames) {
        mutableStateOf(exerciseNames.firstOrNull() ?: "")
    }

    val historyPoints = remember(allSessions, selectedExercise) {
        if (selectedExercise.isBlank()) emptyList()
        else {
            allSessions
                .sortedBy { it.session.dateIso }
                .mapNotNull { s ->
                    val matchingSets = s.exercises
                        .filter { it.exercise.exerciseName.trim().equals(selectedExercise.trim(), ignoreCase = true) }
                        .flatMap { it.sets }
                    if (matchingSets.isEmpty()) null
                    else ExercisePoint(
                        dateIso = s.session.dateIso,
                        maxWeight = matchingSets.maxOf { it.weightKg },
                        totalReps = matchingSets.sumOf { it.reps },
                        totalVolume = matchingSets.sumOf { it.weightKg * it.reps }
                    )
                }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        item {
            Text("PROGRESS & ANALYTICS", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("TOTAL WORKOUTS", totalWorkouts.toString(), Modifier.weight(1f))
                StatCard("TOTAL SETS", totalSets.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("LAST 7 DAYS", "$weeklyCount sessions", Modifier.weight(1f))
                StatCard("LAST 30 DAYS", "$monthlyCount sessions", Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("TODAY'S STEPS", "${todaySteps?.steps ?: 0}", Modifier.weight(1f))
                StatCard("WALK / RUN DIST", "${formatNum(totalCardioDist)} km", Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("TODAY BURNED", "${todaySummary.totalActivityBurn} kcal", Modifier.weight(1f))
                StatCard("TODAY INTAKE", "${todaySummary.totalFoodIntake} kcal", Modifier.weight(1f))
            }
        }
        item {
            val defTitle = if (todaySummary.calorieDeficit >= 0) "TODAY DEFICIT" else "TODAY SURPLUS"
            val defAmt = kotlin.math.abs(todaySummary.calorieDeficit)
            StatCard(defTitle, "$defAmt kcal (Out ${todaySummary.totalEnergyOut} − In ${todaySummary.totalFoodIntake})", Modifier.fillMaxWidth())
        }
        if (totalTrackedSteps > 0) {
            item {
                StatCard("TOTAL LOGGED STEPS", "$totalTrackedSteps steps (${allDailySteps.size} days)", Modifier.fillMaxWidth())
            }
        }
        item {
            val latestSleep = allSleep.firstOrNull()
            val last7Sleep = allSleep.filter {
                val d = runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
                d != null && ChronoUnit.DAYS.between(d, today) in 0..6 && it.totalSleepMinutes > 0
            }
            val avg7Min = if (last7Sleep.isNotEmpty()) last7Sleep.map { it.totalSleepMinutes }.average().toInt() else 0
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    "LAST NIGHT SLEEP",
                    if (latestSleep != null) "${com.ironlog.notebook.data.SleepEngine.formatDuration(latestSleep.totalSleepMinutes)} (Score ${latestSleep.sleepScore})" else "--",
                    Modifier.weight(1f)
                )
                StatCard(
                    "7-DAY AVG SLEEP",
                    if (avg7Min > 0) com.ironlog.notebook.data.SleepEngine.formatDuration(avg7Min) else "--",
                    Modifier.weight(1f)
                )
            }
        }

        item {
            Text("SELECT EXERCISE CHART", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            if (exerciseNames.isEmpty()) {
                Text("Log exercises in Today's Workout to unlock charts.", color = TextSecondary)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(exerciseNames) { name ->
                        FilterChip(
                            selected = name.equals(selectedExercise, ignoreCase = true),
                            onClick = { selectedExercise = name },
                            label = { Text(name) }
                        )
                    }
                }
            }
        }

        if (historyPoints.isNotEmpty()) {
            val first = historyPoints.first()
            val latest = historyPoints.last()
            val weightGain = latest.maxWeight - first.maxWeight
            val repGain = latest.totalReps - first.totalReps

            item {
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("$selectedExercise — Top Weight (kg)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "Start: ${formatNum(first.maxWeight)}kg  →  Latest: ${formatNum(latest.maxWeight)}kg (${if (weightGain >= 0) "+" else ""}${formatNum(weightGain)}kg)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (weightGain >= 0) AccentPrimary else AccentOchre
                        )
                        MinimalLineChart(
                            values = historyPoints.map { it.maxWeight.toFloat() },
                            lineColor = AccentPrimary
                        )
                    }
                }
            }

            item {
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("$selectedExercise — Total Reps per Session", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "Start: ${first.totalReps} reps  →  Latest: ${latest.totalReps} reps (${if (repGain >= 0) "+" else ""}$repGain)",
                            style = MaterialTheme.typography.labelMedium,
                            color = AccentSteel
                        )
                        MinimalLineChart(
                            values = historyPoints.map { it.totalReps.toFloat() },
                            lineColor = AccentSteel
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        }
    }
}

@Composable
private fun MinimalLineChart(values: List<Float>, lineColor: Color) {
    Canvas(modifier = Modifier.fillMaxWidth().height(140.dp).padding(vertical = 8.dp)) {
        if (values.isEmpty()) return@Canvas
        val minVal = (values.minOrNull() ?: 0f) * 0.9f
        val maxVal = ((values.maxOrNull() ?: 1f) * 1.1f).coerceAtLeast(minVal + 1f)
        val span = maxVal - minVal

        val stepX = if (values.size == 1) size.width / 2f else size.width / (values.size - 1)
        val points = values.mapIndexed { idx, v ->
            val x = if (values.size == 1) size.width / 2f else idx * stepX
            val normalizedY = (v - minVal) / span
            val y = size.height - (normalizedY * size.height)
            Offset(x, y)
        }

        if (points.size > 1) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path = path, color = lineColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
        }
        points.forEach { pt ->
            drawCircle(color = lineColor, radius = 10f, center = pt)
        }
    }
}
