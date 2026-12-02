package com.ironlog.notebook.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ironlog.notebook.MainViewModel
import com.ironlog.notebook.data.DefaultPlanSeeder
import com.ironlog.notebook.data.ExerciseGuideCatalog
import com.ironlog.notebook.data.SplitDayWithExercises
import com.ironlog.notebook.ui.theme.*

@Composable
fun SplitScreen(vm: MainViewModel) {
    val splitDays by vm.splitDays.collectAsState()
    val exerciseLinksMap by vm.exerciseLinksMap.collectAsState()
    var showAddDayDialog by remember { mutableStateOf(false) }
    var guideExerciseName by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("5-DAY WORKOUT SPLIT", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                Text("Weekly Blueprint", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { vm.loadDefault5DaySplit() },
                    border = BorderStroke(1.dp, BorderSubtle),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Reset 5-Day", color = AccentSteel, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = { showAddDayDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Day")
                }
            }
        }

        if (splitDays.isEmpty()) {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No split days configured.", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Tap 'Reset 5-Day' to load your Upper/Lower/Push/Pull/Legs plan or '+ Day' to build from scratch.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Surface(
                        color = AccentSteel.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AccentSteel.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("TRAINING NOTES", style = MaterialTheme.typography.labelMedium, color = AccentSteel)
                            Text(DefaultPlanSeeder.TRAINING_NOTES, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("Tap ▶ for form & muscle map, or the link icon to open exercise tutorials.", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                        }
                    }
                }
                items(splitDays, key = { it.day.id }) { item ->
                    SplitDayCard(
                        item = item,
                        vm = vm,
                        exerciseLinksMap = exerciseLinksMap,
                        onOpenGuide = { exName -> guideExerciseName = exName }
                    )
                }
            }
        }
    }

    guideExerciseName?.let { exName ->
        val savedLink = exerciseLinksMap[exName.trim().lowercase()]
        ExerciseGuideSheet(
            exerciseName = exName,
            customLink = savedLink,
            onSaveCustomLink = { url, label -> vm.saveExerciseCustomLink(exName, url, label) },
            onDeleteCustomLink = { vm.deleteExerciseCustomLink(exName) },
            onDismiss = { guideExerciseName = null }
        )
    }

    if (showAddDayDialog) {
        var dayName by remember { mutableStateOf("") }
        var workoutTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDayDialog = false },
            containerColor = SurfaceDark,
            title = { Text("New Split Day", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = dayName,
                        onValueChange = { dayName = it },
                        label = { Text("Day Label (e.g. Monday or Day 1)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = workoutTitle,
                        onValueChange = { workoutTitle = it },
                        label = { Text("Workout Focus (e.g. Push, Back & Bi)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.addSplitDay(dayName, workoutTitle, splitDays.size)
                        showAddDayDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDayDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun SplitDayCard(
    item: SplitDayWithExercises,
    vm: MainViewModel,
    exerciseLinksMap: Map<String, com.ironlog.notebook.data.ExerciseLinkEntity>,
    onOpenGuide: (String) -> Unit
) {
    val context = LocalContext.current
    var exName by remember { mutableStateOf("") }
    var targetSets by remember { mutableStateOf("3") }
    var targetReps by remember { mutableStateOf("8-12") }
    var editingDay by remember { mutableStateOf(false) }
    var dayDraft by remember(item.day.dayName) { mutableStateOf(item.day.dayName) }
    var titleDraft by remember(item.day.workoutTitle) { mutableStateOf(item.day.workoutTitle) }

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingDay) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = dayDraft, onValueChange = { dayDraft = it }, singleLine = true, label = { Text("Day") })
                        OutlinedTextField(value = titleDraft, onValueChange = { titleDraft = it }, singleLine = true, label = { Text("Focus") })
                    }
                    IconButton(onClick = {
                        vm.updateSplitDay(item.day, dayDraft, titleDraft)
                        editingDay = false
                    }) { Icon(Icons.Outlined.Check, contentDescription = "Save", tint = AccentPrimary) }
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.day.dayName.uppercase(), style = MaterialTheme.typography.labelMedium, color = AccentSteel)
                        Text(item.day.workoutTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Row {
                        IconButton(onClick = { editingDay = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit Day", tint = TextSecondary)
                        }
                        IconButton(onClick = { vm.deleteSplitDay(item.day) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Day", tint = TextSecondary)
                        }
                    }
                }
            }

            item.exercises.sortedBy { it.orderIndex }.forEach { spEx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenGuide(spEx.exerciseName) },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spEx.exerciseName, color = TextPrimary, fontWeight = FontWeight.Medium)
                        Text("${spEx.targetSets} × ${spEx.targetReps}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                    IconButton(onClick = {
                        val custom = exerciseLinksMap[spEx.exerciseName.trim().lowercase()]
                        val url = custom?.customUrl
                            ?: ExerciseGuideCatalog.findGuide(spEx.exerciseName).links.firstOrNull()?.url
                        if (url != null) openExternalUrl(context, url)
                    }) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = "Open Exercise Link", tint = AccentSteel, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onOpenGuide(spEx.exerciseName) }) {
                        Icon(Icons.Outlined.PlayCircleOutline, contentDescription = "How To & Muscles", tint = AccentPrimary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { vm.deleteSplitExercise(spEx) }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Remove", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = exName,
                    onValueChange = { exName = it },
                    placeholder = { Text("Exercise") },
                    singleLine = true,
                    modifier = Modifier.weight(2f)
                )
                OutlinedTextField(
                    value = targetSets,
                    onValueChange = { targetSets = it },
                    placeholder = { Text("Sets") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = targetReps,
                    onValueChange = { targetReps = it },
                    placeholder = { Text("Reps") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (exName.isNotBlank()) {
                        vm.addSplitExercise(item.day.id, exName, targetSets.toIntOrNull() ?: 3, targetReps, item.exercises.size)
                        exName = ""
                    }
                }) {
                    Icon(Icons.Outlined.AddCircle, contentDescription = "Add", tint = AccentPrimary)
                }
            }
        }
    }
}
