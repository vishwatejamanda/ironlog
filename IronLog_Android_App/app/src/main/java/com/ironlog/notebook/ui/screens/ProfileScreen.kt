package com.ironlog.notebook.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.core.content.ContextCompat
import com.ironlog.notebook.MainViewModel
import com.ironlog.notebook.reminders.*
import com.ironlog.notebook.ui.theme.*
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val profile by vm.userProfile.collectAsState()
    val gymReminder by vm.gymReminder.collectAsState()
    val walkingReminder by vm.walkingReminder.collectAsState()
    val isSleepMonitorEnabled by vm.isSleepMonitorEnabled.collectAsState()

    // Profile drafts
    var name by remember(profile) { mutableStateOf(profile?.name ?: "") }
    var ageText by remember(profile) { mutableStateOf(if ((profile?.age ?: 0) > 0) profile!!.age.toString() else "") }
    var heightText by remember(profile) { mutableStateOf(if ((profile?.heightCm ?: 0.0) > 0) formatNum(profile!!.heightCm) else "") }
    var weightText by remember(profile) { mutableStateOf(if ((profile?.weightKg ?: 0.0) > 0) formatNum(profile!!.weightKg) else "") }
    var gender by remember(profile) { mutableStateOf(profile?.gender?.ifBlank { "Male" } ?: "Male") }
    var stepGoalText by remember(profile) { mutableStateOf((profile?.dailyStepGoal ?: 8000).toString()) }

    // Sleep schedule drafts
    var bedHourText by remember(profile) { mutableStateOf(String.format("%02d", profile?.targetBedtimeHour ?: 23)) }
    var bedMinText by remember(profile) { mutableStateOf(String.format("%02d", profile?.targetBedtimeMinute ?: 0)) }
    var wakeHourText by remember(profile) { mutableStateOf(String.format("%02d", profile?.targetWakeHour ?: 7)) }
    var wakeMinText by remember(profile) { mutableStateOf(String.format("%02d", profile?.targetWakeMinute ?: 0)) }
    var sleepGoalHoursText by remember(profile) { mutableStateOf(formatNum((profile?.sleepGoalMinutes ?: 480) / 60.0)) }

    // Diet drafts
    var caloriesText by remember(profile) { mutableStateOf(if ((profile?.dailyCalorieGoal ?: 0) > 0) profile!!.dailyCalorieGoal.toString() else "") }
    var proteinText by remember(profile) { mutableStateOf(if ((profile?.dailyProteinGoalG ?: 0) > 0) profile!!.dailyProteinGoalG.toString() else "") }
    var breakfast by remember(profile) { mutableStateOf(profile?.breakfastPlan ?: "") }
    var lunch by remember(profile) { mutableStateOf(profile?.lunchPlan ?: "") }
    var snacks by remember(profile) { mutableStateOf(profile?.snackPlan ?: "") }
    var dinner by remember(profile) { mutableStateOf(profile?.dinnerPlan ?: "") }
    var dietNotes by remember(profile) { mutableStateOf(profile?.dietNotes ?: "") }

    // Time picker state
    var editingTimeFor by remember { mutableStateOf<ReminderConfig?>(null) }
    var pendingEnableConfig by remember { mutableStateOf<ReminderConfig?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingEnableConfig
        pendingEnableConfig = null
        if (pending != null) {
            if (granted || pending.mode == AlertMode.ALARM) {
                vm.updateReminder(pending.copy(enabled = true))
                Toast.makeText(context, "${pending.type.name.lowercase().replaceFirstChar { it.uppercase() }} reminder set for ${pending.formattedTime()}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Notification permission required for alerts", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun toggleReminder(config: ReminderConfig, enabled: Boolean) {
        if (!enabled) {
            vm.updateReminder(config.copy(enabled = false))
            return
        }
        val needsNotifPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsNotifPerm) {
            pendingEnableConfig = config
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.updateReminder(config.copy(enabled = true))
            Toast.makeText(context, "Scheduled for ${config.formattedTime()}", Toast.LENGTH_SHORT).show()
        }
    }

    val heightVal = heightText.toDoubleOrNull() ?: 0.0
    val weightVal = weightText.toDoubleOrNull() ?: 0.0
    val bmi = if (heightVal > 50.0 && weightVal > 10.0) {
        weightVal / (heightVal / 100.0).pow(2)
    } else 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        item {
            Column {
                Text("PROFILE, DIET & REMINDERS", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                Text("Personal Notebook", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            }
        }

        // 1. Personal Details Card
        item {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Person, contentDescription = null, tint = AccentPrimary, modifier = Modifier.size(18.dp))
                            Text("MY PROFILE", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                        }
                        if (bmi > 0) {
                            val bmiTag = when {
                                bmi < 18.5 -> "Underweight"
                                bmi < 25.0 -> "Normal"
                                bmi < 30.0 -> "Overweight"
                                else -> "Obese"
                            }
                            Text(
                                text = "BMI ${String.format("%.1f", bmi)} · $bmiTag",
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentSteel
                            )
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Your Name (shown in greeting)") },
                        placeholder = { Text("e.g. Vishal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it },
                            label = { Text("Age") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it },
                            label = { Text("Height (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it },
                            label = { Text("Weight (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Male", "Female", "Other").forEach { g ->
                            FilterChip(
                                selected = gender == g,
                                onClick = { gender = g },
                                label = { Text(g, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = stepGoalText,
                        onValueChange = { stepGoalText = it },
                        label = { Text("Daily Step Goal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Button(
                        onClick = {
                            vm.saveProfileDetails(
                                name = name,
                                age = ageText.toIntOrNull() ?: 0,
                                heightCm = heightText.toDoubleOrNull() ?: 0.0,
                                weightKg = weightText.toDoubleOrNull() ?: 0.0,
                                gender = gender,
                                dailyStepGoal = stepGoalText.toIntOrNull() ?: 8000
                            )
                            Toast.makeText(context, "Profile saved locally", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Profile", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 2. Simple Diet Plan Card
        item {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Restaurant, contentDescription = null, tint = AccentOchre, modifier = Modifier.size(18.dp))
                        Text("SIMPLE DIET PLAN", style = MaterialTheme.typography.labelMedium, color = AccentOchre)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = caloriesText,
                            onValueChange = { caloriesText = it },
                            label = { Text("Daily kcal (opt.)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = proteinText,
                            onValueChange = { proteinText = it },
                            label = { Text("Protein g (opt.)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    OutlinedTextField(
                        value = breakfast,
                        onValueChange = { breakfast = it },
                        label = { Text("Breakfast") },
                        placeholder = { Text("e.g. Oats + 4 eggs + black coffee") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = lunch,
                        onValueChange = { lunch = it },
                        label = { Text("Lunch") },
                        placeholder = { Text("e.g. Rice, chicken/paneer, salad") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = snacks,
                        onValueChange = { snacks = it },
                        label = { Text("Pre / Post Workout Snack") },
                        placeholder = { Text("e.g. Banana, whey shake, nuts") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = dinner,
                        onValueChange = { dinner = it },
                        label = { Text("Dinner") },
                        placeholder = { Text("e.g. Chapati/quinoa, veggies, lean protein") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = dietNotes,
                        onValueChange = { dietNotes = it },
                        label = { Text("Water / Supplements / Notes") },
                        placeholder = { Text("e.g. 3.5L water, 5g creatine") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Button(
                        onClick = {
                            vm.saveDietPlan(
                                dailyCalorieGoal = caloriesText.toIntOrNull() ?: 0,
                                dailyProteinGoalG = proteinText.toIntOrNull() ?: 0,
                                breakfastPlan = breakfast,
                                lunchPlan = lunch,
                                snackPlan = snacks,
                                dinnerPlan = dinner,
                                dietNotes = dietNotes
                            )
                            Toast.makeText(context, "Diet plan saved locally", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated),
                        border = BorderStroke(1.dp, AccentOchre.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, tint = AccentOchre, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Diet Plan", color = AccentOchre, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 3. Gym & Walking Schedule (Notifications & Alarms)
        item {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Alarm, contentDescription = null, tint = AccentPrimary, modifier = Modifier.size(18.dp))
                            Text("GYM & WALKING ALARMS", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                        }
                        if (!ReminderScheduler.canScheduleExact(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Text(
                                text = "Allow Exact Alarm",
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentOchre,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .let { mod ->
                                        mod
                                    }
                            )
                        }
                    }

                    if (!ReminderScheduler.canScheduleExact(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            },
                            border = BorderStroke(1.dp, AccentOchre.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Enable Exact Alarm Permission in Settings", color = AccentOchre, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    ReminderScheduleBlock(
                        title = "Gym Time Reminder",
                        subtitle = "Alert: \"Let's start gym!\"",
                        config = gymReminder,
                        onToggle = { enabled -> toggleReminder(gymReminder, enabled) },
                        onPickTime = { editingTimeFor = gymReminder },
                        onChangeMode = { mode ->
                            val updated = gymReminder.copy(mode = mode)
                            vm.updateReminder(updated)
                        },
                        onTestNow = {
                            val needsNotifPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            if (needsNotifPerm) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                vm.testReminder(ReminderType.GYM)
                            }
                        }
                    )

                    HorizontalDivider(color = BorderSubtle)

                    ReminderScheduleBlock(
                        title = "Walking Time Reminder",
                        subtitle = "Alert: \"Walking time! Get your steps in.\"",
                        config = walkingReminder,
                        onToggle = { enabled -> toggleReminder(walkingReminder, enabled) },
                        onPickTime = { editingTimeFor = walkingReminder },
                        onChangeMode = { mode ->
                            val updated = walkingReminder.copy(mode = mode)
                            vm.updateReminder(updated)
                        },
                        onTestNow = {
                            val needsNotifPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            if (needsNotifPerm) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                vm.testReminder(ReminderType.WALKING)
                            }
                        }
                    )
                }
            }
        }

        // 4. Sleep Schedule & Overnight Step Monitor
        item {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Bedtime, contentDescription = null, tint = androidx.compose.ui.graphics.Color(0xFFF472B6), modifier = Modifier.size(18.dp))
                            Text("SLEEP SCHEDULE & MONITOR", style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color(0xFFF472B6))
                        }
                        Switch(
                            checked = isSleepMonitorEnabled,
                            onCheckedChange = { enabled ->
                                vm.setSleepMonitorEnabled(enabled)
                                Toast.makeText(
                                    context,
                                    if (enabled) "Overnight step & screen sleep monitor enabled" else "Overnight sleep monitor paused",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                    Text(
                        "Checks step & phone screen activity after bedtime so if you are still walking or awake, sleep onset waits until you settle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bedHourText,
                            onValueChange = { bedHourText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Bed Hr (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = bedMinText,
                            onValueChange = { bedMinText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Bed Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = wakeHourText,
                            onValueChange = { wakeHourText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Wake Hr") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = wakeMinText,
                            onValueChange = { wakeMinText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Wake Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                    OutlinedTextField(
                        value = sleepGoalHoursText,
                        onValueChange = { sleepGoalHoursText = it },
                        label = { Text("Sleep Goal (hours, e.g. 8)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Button(
                        onClick = {
                            val bH = (bedHourText.toIntOrNull() ?: 23).coerceIn(0, 23)
                            val bM = (bedMinText.toIntOrNull() ?: 0).coerceIn(0, 59)
                            val wH = (wakeHourText.toIntOrNull() ?: 7).coerceIn(0, 23)
                            val wM = (wakeMinText.toIntOrNull() ?: 0).coerceIn(0, 59)
                            val goalMin = ((sleepGoalHoursText.toDoubleOrNull() ?: 8.0) * 60.0).toInt().coerceIn(240, 720)
                            vm.saveSleepSchedule(bH, bM, wH, wM, goalMin)
                            Toast.makeText(context, "Sleep schedule saved", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated),
                        border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFF9333EA).copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, tint = androidx.compose.ui.graphics.Color(0xFFF472B6), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Sleep Schedule", color = androidx.compose.ui.graphics.Color(0xFFF472B6), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 5. Local Storage, Backup & Clear Data
        item {
            LocalBackupAndClearSection(
                vm = vm,
                onDataCleared = {
                    name = ""
                    ageText = ""
                    heightText = ""
                    weightText = ""
                    stepGoalText = "8000"
                    bedHourText = "23"
                    bedMinText = "00"
                    wakeHourText = "07"
                    wakeMinText = "00"
                    sleepGoalHoursText = "8"
                    caloriesText = ""
                    proteinText = ""
                    breakfast = ""
                    lunch = ""
                    snacks = ""
                    dinner = ""
                    dietNotes = ""
                }
            )
        }
    }

    editingTimeFor?.let { cfg ->
        val pickerState = rememberTimePickerState(
            initialHour = cfg.hour,
            initialMinute = cfg.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { editingTimeFor = null },
            containerColor = SurfaceDark,
            title = {
                Text(
                    if (cfg.type == ReminderType.GYM) "Set Gym Time" else "Set Walking Time",
                    color = TextPrimary
                )
            },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = pickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = cfg.copy(
                            hour = pickerState.hour,
                            minute = pickerState.minute,
                            enabled = true
                        )
                        toggleReminder(updated, true)
                        editingTimeFor = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
                ) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { editingTimeFor = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun ReminderScheduleBlock(
    title: String,
    subtitle: String,
    config: ReminderConfig,
    onToggle: (Boolean) -> Unit,
    onPickTime: () -> Unit,
    onChangeMode: (AlertMode) -> Unit,
    onTestNow: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Switch(
                checked = config.enabled,
                onCheckedChange = onToggle
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPickTime,
                border = BorderStroke(1.dp, AccentSteel.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Time: ${config.formattedTime()}", color = AccentSteel, style = MaterialTheme.typography.labelMedium)
            }

            TextButton(onClick = onTestNow) {
                Text("Test Alert", color = AccentPrimary, style = MaterialTheme.typography.labelMedium)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AlertMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.mode == mode,
                    onClick = { onChangeMode(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
