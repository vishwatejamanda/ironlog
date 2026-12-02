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
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var pickedDate by remember { mutableStateOf(LocalDate.now()) }

    val datesWithWorkouts = remember(allSessions, allCardio) {
        allSessions.map { it.session.dateIso }.toSet() + allCardio.map { it.dateIso }.toSet()
    }

    val pickedSessions = remember(allSessions, pickedDate) {
        allSessions.filter { it.session.dateIso == pickedDate.toString() }
    }

    val pickedCardio = remember(allCardio, pickedDate) {
        allCardio.filter { it.dateIso == pickedDate.toString() }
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
            if (pickedSessions.isEmpty() && pickedCardio.isEmpty()) {
                item {
                    Text("No workouts or cardio recorded on this date.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                items(pickedCardio) { c ->
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AccentSteel.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenDateInEditor(pickedDate.toString()) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${c.activityType} • ${c.durationMinutes} min", fontWeight = FontWeight.SemiBold, color = AccentSteel)
                            val details = buildList {
                                if (c.distanceKm > 0) add("${formatNum(c.distanceKm)} km")
                                if (c.inclinePercent > 0) add("${formatNum(c.inclinePercent)}% incline")
                                if (c.steps > 0) add("${c.steps} steps")
                                if (c.calories > 0) add("${c.calories} kcal")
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
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenDateInEditor(pickedDate.toString()) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(sb.session.workoutLabel, fontWeight = FontWeight.SemiBold, color = AccentPrimary)
                            sb.exercises.sortedBy { it.exercise.orderIndex }.forEach { ex ->
                                val setsLine = ex.sets.sortedBy { it.setNumber }
                                    .joinToString(", ") { "${formatNum(it.weightKg)}kg×${it.reps}" }
                                Text("• ${ex.exercise.exerciseName}: $setsLine", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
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
