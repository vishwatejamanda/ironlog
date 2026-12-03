package com.ironlog.notebook.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ironlog.notebook.MainViewModel
import com.ironlog.notebook.R
import com.ironlog.notebook.data.*
import com.ironlog.notebook.reminders.ReminderConfig
import com.ironlog.notebook.ui.theme.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    vm: MainViewModel,
    onOpenProfile: () -> Unit = {},
    onOpenFoodTab: () -> Unit = {},
    onOpenSleepTab: () -> Unit = {}
) {
    val context = LocalContext.current
    val selectedDateIso by vm.selectedDate.collectAsState()
    val allSessions by vm.allSessions.collectAsState()
    val splitDays by vm.splitDays.collectAsState()
    val allCardio by vm.allCardio.collectAsState()
    val userProfile by vm.userProfile.collectAsState()
    val todaySteps by vm.todaySteps.collectAsState()
    val allDailySteps by vm.allDailySteps.collectAsState()
    val allFood by vm.allFood.collectAsState()
    val allSleepSessions by vm.allSleepSessions.collectAsState()
    val allSleepEvents by vm.allSleepEvents.collectAsState()
    val isStepTrackingActive by vm.isStepTrackingActive.collectAsState()
    val exerciseLinksMap by vm.exerciseLinksMap.collectAsState()
    val gymReminder by vm.gymReminder.collectAsState()
    val walkingReminder by vm.walkingReminder.collectAsState()

    val todayIso = remember { LocalDate.now().toString() }
    val sessionsForDate = remember(allSessions, selectedDateIso) {
        allSessions.filter { it.session.dateIso == selectedDateIso }.sortedBy { it.session.createdAt }
    }
    val cardioForDate = remember(allCardio, selectedDateIso) {
        allCardio.filter { it.dateIso == selectedDateIso }.sortedBy { it.createdAt }
    }
    val foodForDate = remember(allFood, selectedDateIso) {
        allFood.filter { it.dateIso == selectedDateIso }.sortedBy { it.createdAt }
    }
    val stepsForDate = remember(todaySteps, allDailySteps, selectedDateIso, todayIso) {
        if (selectedDateIso == todayIso) todaySteps?.steps ?: 0
        else allDailySteps.firstOrNull { it.dateIso == selectedDateIso }?.steps ?: 0
    }
    val bodyWeightKg = remember(userProfile) { CalorieCalculator.resolveBodyWeight(userProfile) }
    val dailySummary = remember(
        selectedDateIso, userProfile, sessionsForDate, cardioForDate, stepsForDate, foodForDate
    ) {
        CalorieCalculator.buildDailySummary(
            dateIso = selectedDateIso,
            profile = userProfile,
            sessionsForDate = sessionsForDate,
            cardioForDate = cardioForDate,
            dailySteps = stepsForDate,
            foodForDate = foodForDate
        )
    }

    var showNewSessionDialog by remember { mutableStateOf(false) }
    var showCardioDialog by remember { mutableStateOf(false) }
    var showFoodDialogCategory by remember { mutableStateOf<MealCategory?>(null) }
    var showEditStepsDialog by remember { mutableStateOf(false) }
    var guideExerciseName by remember { mutableStateOf<String?>(null) }

    var hasActivityPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val activityPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasActivityPermission = granted
        if (granted) {
            vm.startStepTracking()
            Toast.makeText(context, "Step counter enabled", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Permission denied — you can still log steps manually", Toast.LENGTH_SHORT).show()
        }
    }

    val greeting = remember {
        val hour = LocalTime.now().hour
        when (hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }
    val userName = userProfile?.name?.trim().orEmpty()
    val greetingTitle = if (userName.isNotEmpty()) "$greeting, $userName" else greeting

    val formattedDate = remember(selectedDateIso) {
        try {
            LocalDate.parse(selectedDateIso).format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy"))
        } catch (e: Exception) { selectedDateIso }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // Greeting + Date + Actions Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_ironlog_mark),
                    contentDescription = "IronLog Logo",
                    modifier = Modifier.size(32.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedDateIso == todayIso) greetingTitle else "EDITING LOG • $formattedDate",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (selectedDateIso == todayIso) TextPrimary else AccentOchre,
                        fontWeight = FontWeight.SemiBold
                    )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (selectedDateIso == todayIso) formattedDate else "Past Session",
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentPrimary
                    )
                        if (userName.isEmpty() && selectedDateIso == todayIso) {
                            Text(
                                text = "· Set Name",
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentSteel,
                                modifier = Modifier.clickable { onOpenProfile() }
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (selectedDateIso != todayIso) {
                    OutlinedButton(
                        onClick = { vm.selectDate(todayIso) },
                        border = BorderStroke(1.dp, BorderSubtle),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Today", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = { showCardioDialog = true },
                    border = BorderStroke(1.dp, AccentSteel.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.DirectionsRun, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Walk/Run", color = AccentSteel, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = { showNewSessionDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Workout", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                DailyCalorieSummaryBanner(
                    summary = dailySummary,
                    dailyCalorieGoal = userProfile?.dailyCalorieGoal ?: 0,
                    onAddFood = { showFoodDialogCategory = MealCategory.BREAKFAST },
                    onLogCardio = { showCardioDialog = true }
                )
            }

            item {
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenFoodTab() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Restaurant, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(18.dp))
                            val foodSummaryText = if (foodForDate.isEmpty()) {
                                "Food Log · No meals logged yet"
                            } else {
                                "Food Log · ${foodForDate.size} items · ${dailySummary.totalFoodIntake} kcal"
                            }
                            Text(foodSummaryText, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                        Text("Open Food →", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                    }
                }
            }

            item {
                val sleepForDate = remember(allSleepSessions, selectedDateIso) {
                    allSleepSessions.firstOrNull { it.dateIso == selectedDateIso }
                }
                val nowMs = System.currentTimeMillis()
                val bedH = userProfile?.targetBedtimeHour ?: 23
                val bedM = userProfile?.targetBedtimeMinute ?: 0
                val wakeH = userProfile?.targetWakeHour ?: 7
                val wakeM = userProfile?.targetWakeMinute ?: 0
                val activeNightIso = remember(nowMs, bedH, bedM) {
                    SleepEngine.currentNightWakeDateIso(nowMs, bedH, bedM)
                }
                val (schedBed, _) = remember(activeNightIso, bedH, bedM, wakeH, wakeM) {
                    SleepEngine.scheduledWindowMillis(activeNightIso, bedH, bedM, wakeH, wakeM)
                }
                val liveNightEval = remember(nowMs, schedBed, allSleepEvents, activeNightIso) {
                    val evs = allSleepEvents.filter { it.nightDateIso == activeNightIso }.map {
                        NightActivitySignal(
                            timestampMillis = it.timestampMillis,
                            stepDelta = it.stepDelta,
                            screenActive = it.eventType.contains("SCREEN"),
                            unlocked = it.eventType.contains("PICKUP") || it.eventType.contains("SCREEN")
                        )
                    }
                    SleepEngine.evaluateLiveBedtimeStatus(nowMs, schedBed, evs)
                }
                val isAwakeAlert = selectedDateIso == todayIso &&
                    (liveNightEval.state == OvernightState.NOT_ASLEEP_YET_STEPS || liveNightEval.state == OvernightState.NOT_ASLEEP_YET_SCREEN)

                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isAwakeAlert) AccentOchre else BorderSubtle),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenSleepTab() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Outlined.Bedtime,
                                contentDescription = null,
                                tint = if (isAwakeAlert) AccentOchre else androidx.compose.ui.graphics.Color(0xFFF472B6),
                                modifier = Modifier.size(18.dp)
                            )
                            val sleepText = when {
                                isAwakeAlert -> liveNightEval.headline
                                sleepForDate != null -> "Sleep · ${SleepEngine.formatDuration(sleepForDate.totalSleepMinutes)} · Score ${sleepForDate.sleepScore} (${sleepForDate.qualityPercent}%)"
                                else -> "Sleep · Not logged yet (Target ${String.format("%02d:%02d", bedH, bedM)})"
                            }
                            Text(sleepText, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                        Text("Open Sleep →", style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color(0xFFF472B6))
                    }
                }
            }

            if (selectedDateIso == todayIso) {
                item {
                    DailyStepsCard(
                        steps = todaySteps?.steps ?: 0,
                        goal = userProfile?.dailyStepGoal?.coerceAtLeast(500) ?: todaySteps?.goalSteps ?: 8000,
                        bodyWeightKg = bodyWeightKg,
                        hasPermission = hasActivityPermission,
                        isSensorAvailable = vm.isStepSensorAvailable,
                        isSensorActive = isStepTrackingActive,
                        onRequestPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                activityPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                            }
                        },
                        onQuickAdd500 = { vm.addStepDelta(todayIso, 500) },
                        onEditSteps = { showEditStepsDialog = true },
                        onLogWalk = {
                            val current = todaySteps?.steps ?: 0
                            if (current > 0) {
                                vm.logStepsAsWalkSession(todayIso, current)
                                Toast.makeText(context, "Logged $current steps as a walk", Toast.LENGTH_SHORT).show()
                            } else {
                                showCardioDialog = true
                            }
                        }
                    )
                }

                if (gymReminder.enabled || walkingReminder.enabled) {
                    item {
                        ActiveRemindersStrip(
                            gymReminder = gymReminder,
                            walkingReminder = walkingReminder,
                            onOpenProfile = onOpenProfile
                        )
                    }
                }
            }

            if (sessionsForDate.isEmpty() && cardioForDate.isEmpty()) {
                item {
                    EmptyDayCard(
                        splitDays = splitDays,
                        onQuickCreate = { label, split -> vm.createWorkoutSession(selectedDateIso, label, split) },
                        onOpenCustomDialog = { showNewSessionDialog = true },
                        onOpenCardioDialog = { showCardioDialog = true }
                    )
                }
            } else {
                items(cardioForDate, key = { it.id }) { cardio ->
                    CardioLogCard(
                        entry = cardio,
                        bodyWeightKg = bodyWeightKg,
                        onDelete = { vm.deleteCardio(cardio) },
                        onOpenGuide = { guideExerciseName = cardio.activityType }
                    )
                }
                items(sessionsForDate, key = { it.session.id }) { sessionBundle ->
                    SessionCard(
                        sessionBundle = sessionBundle,
                        dateIso = selectedDateIso,
                        bodyWeightKg = bodyWeightKg,
                        vm = vm,
                        exerciseLinksMap = exerciseLinksMap,
                        onOpenGuide = { exName -> guideExerciseName = exName }
                    )
                }
            }
        }
    }

    if (showNewSessionDialog) {
        NewWorkoutDialog(
            splitDays = splitDays,
            onDismiss = { showNewSessionDialog = false },
            onCreate = { label, split ->
                vm.createWorkoutSession(selectedDateIso, label, split)
                Toast.makeText(context, "Saved & started: $label", Toast.LENGTH_SHORT).show()
                showNewSessionDialog = false
            }
        )
    }

    if (showCardioDialog) {
        CardioLogDialog(
            bodyWeightKg = bodyWeightKg,
            onDismiss = { showCardioDialog = false },
            onSave = { activityType, durationMin, distanceKm, inclinePct, steps, calories, notes ->
                vm.addCardio(
                    dateIso = selectedDateIso,
                    activityType = activityType,
                    durationMinutes = durationMin,
                    distanceKm = distanceKm,
                    inclinePercent = inclinePct,
                    steps = steps,
                    calories = calories,
                    notes = notes
                )
                Toast.makeText(context, "Saved $activityType ($calories kcal burned)", Toast.LENGTH_SHORT).show()
                showCardioDialog = false
            }
        )
    }

    showFoodDialogCategory?.let { initCategory ->
        AddFoodDialog(
            initialCategory = initCategory,
            onDismiss = { showFoodDialogCategory = null },
            onSave = { mealCategory, foodType, foodName, quantity, unitLabel, caloriesPerUnit, totalCalories, proteinG, carbsG, fatG, notes ->
                vm.addFoodEntry(
                    dateIso = selectedDateIso,
                    mealCategory = mealCategory,
                    foodType = foodType,
                    foodName = foodName,
                    quantity = quantity,
                    unitLabel = unitLabel,
                    caloriesPerUnit = caloriesPerUnit,
                    totalCalories = totalCalories,
                    proteinG = proteinG,
                    carbsG = carbsG,
                    fatG = fatG,
                    notes = notes
                )
                Toast.makeText(
                    context,
                    "Saved $foodName to $mealCategory ($totalCalories kcal)",
                    Toast.LENGTH_SHORT
                ).show()
                showFoodDialogCategory = null
            }
        )
    }

    if (showEditStepsDialog) {
        var stepsDraft by remember(todaySteps) { mutableStateOf((todaySteps?.steps ?: 0).toString()) }
        AlertDialog(
            onDismissRequest = { showEditStepsDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Update Today's Steps", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Hardware step sensors update automatically while walking. You can also enter or adjust today's step count manually.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = stepsDraft,
                        onValueChange = { stepsDraft = it },
                        label = { Text("Steps Today") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val s = stepsDraft.toIntOrNull() ?: 0
                        vm.setDailySteps(todayIso, s)
                        Toast.makeText(context, "Steps saved ($s)", Toast.LENGTH_SHORT).show()
                        showEditStepsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
                ) { Text("Save Steps") }
            },
            dismissButton = {
                TextButton(onClick = { showEditStepsDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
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
}

@Composable
private fun DailyStepsCard(
    steps: Int,
    goal: Int,
    bodyWeightKg: Double,
    hasPermission: Boolean,
    isSensorAvailable: Boolean,
    isSensorActive: Boolean,
    onRequestPermission: () -> Unit,
    onQuickAdd500: () -> Unit,
    onEditSteps: () -> Unit,
    onLogWalk: () -> Unit
) {
    val progress = (steps.toFloat() / goal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val estKm = ((steps * 0.00075) * 100.0).roundToInt() / 100.0
    val estKcal = CalorieCalculator.calculateStepsCalories(steps, bodyWeightKg)

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.DirectionsWalk, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(20.dp))
                    Column {
                        Text("DAILY STEPS", style = MaterialTheme.typography.labelMedium, color = AccentSteel)
                        Text("$steps / $goal steps", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!hasPermission && isSensorAvailable) {
                        OutlinedButton(
                            onClick = onRequestPermission,
                            border = BorderStroke(1.dp, AccentPrimary),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Enable Sensor", style = MaterialTheme.typography.labelSmall, color = AccentPrimary)
                        }
                    } else {
                        IconButton(onClick = onEditSteps, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit Steps", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = AccentSteel,
                trackColor = SurfaceElevated
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statusText = when {
                    !isSensorAvailable -> "Manual mode · ~${formatNum(estKm)} km · $estKcal kcal"
                    !hasPermission -> "Tap Enable Sensor for auto-count"
                    isSensorActive -> "Live sensor · ~${formatNum(estKm)} km · $estKcal kcal"
                    else -> "Sensor ready · ~${formatNum(estKm)} km"
                }
                Text(statusText, style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = onQuickAdd500,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("+500", style = MaterialTheme.typography.labelMedium, color = AccentSteel)
                    }
                    TextButton(
                        onClick = onLogWalk,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Save Walk", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveRemindersStrip(
    gymReminder: ReminderConfig,
    walkingReminder: ReminderConfig,
    onOpenProfile: () -> Unit
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth().clickable { onOpenProfile() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Alarm, contentDescription = null, tint = AccentOchre, modifier = Modifier.size(17.dp))
                val parts = buildList {
                    if (gymReminder.enabled) add("Gym ${gymReminder.formattedTime()} (${gymReminder.mode.label})")
                    if (walkingReminder.enabled) add("Walk ${walkingReminder.formattedTime()} (${walkingReminder.mode.label})")
                }.joinToString("  ·  ")
                Text(parts, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            }
            Text("Edit", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
        }
    }
}

@Composable
private fun EmptyDayCard(
    splitDays: List<SplitDayWithExercises>,
    onQuickCreate: (String, SplitDayWithExercises?) -> Unit,
    onOpenCustomDialog: () -> Unit,
    onOpenCardioDialog: () -> Unit
) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("No session logged for this date.", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(
                "Load a day from your 5-Day Split, log custom walking/running, or start a blank session.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            OutlinedButton(
                onClick = onOpenCardioDialog,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, AccentSteel.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Outlined.DirectionsRun, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Log Custom Walking / Running", color = AccentSteel, fontWeight = FontWeight.SemiBold)
            }
            if (splitDays.isNotEmpty()) {
                HorizontalDivider(color = BorderSubtle)
                Text("FROM YOUR 5-DAY SPLIT", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                splitDays.forEach { sp ->
                    OutlinedButton(
                        onClick = { onQuickCreate("${sp.day.dayName} — ${sp.day.workoutTitle}", sp) },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderSubtle),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("${sp.day.dayName}: ${sp.day.workoutTitle} (${sp.exercises.size} items)", color = TextPrimary)
                    }
                }
            }
            val quickTags = listOf("Upper", "Lower", "Push", "Pull", "Legs + Abs", "Recovery")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickTags) { tag ->
                    AssistChip(
                        onClick = { onQuickCreate(tag, null) },
                        label = { Text(tag, color = TextPrimary) },
                        border = BorderStroke(1.dp, BorderSubtle)
                    )
                }
            }
            Button(
                onClick = onOpenCustomDialog,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated)
            ) {
                Text("+ Custom Workout Name", color = AccentPrimary)
            }
        }
    }
}

@Composable
private fun CardioLogCard(
    entry: CardioEntryEntity,
    bodyWeightKg: Double,
    onDelete: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val speedKmh = if (entry.durationMinutes > 0 && entry.distanceKm > 0.0) {
        entry.distanceKm / (entry.durationMinutes / 60.0)
    } else 0.0
    val paceMinPerKm = if (entry.distanceKm > 0.0) {
        entry.durationMinutes / entry.distanceKm
    } else 0.0
    val burnedKcal = CalorieCalculator.calculateCardioCalories(entry, bodyWeightKg)

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AccentSteel.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.DirectionsRun, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(20.dp))
                    Text("${entry.activityType} • ${entry.durationMinutes} min", style = MaterialTheme.typography.titleMedium, color = AccentSteel)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$burnedKcal kcal",
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentOchre,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    IconButton(onClick = onOpenGuide, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.PlayCircleOutline, contentDescription = "Form & Muscles", tint = AccentPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Cardio", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (entry.distanceKm > 0) {
                    Text("Distance: ${formatNum(entry.distanceKm)} km", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
                if (paceMinPerKm > 0) {
                    Text("Pace: ${formatNum(paceMinPerKm)} min/km", style = MaterialTheme.typography.bodyMedium, color = AccentPrimary)
                }
                if (speedKmh > 0) {
                    Text("${formatNum(speedKmh)} km/h", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
            }

            val extras = buildList {
                if (entry.inclinePercent > 0) add("Incline: ${formatNum(entry.inclinePercent)}%")
                if (entry.steps > 0) add("Steps: ${entry.steps}")
                add("$burnedKcal kcal burned")
            }.joinToString("  ·  ")
            if (extras.isNotEmpty()) {
                Text(extras, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            if (entry.notes.isNotBlank()) {
                Text("Note: ${entry.notes}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun SessionCard(
    sessionBundle: SessionWithExercises,
    dateIso: String,
    bodyWeightKg: Double,
    vm: MainViewModel,
    exerciseLinksMap: Map<String, ExerciseLinkEntity>,
    onOpenGuide: (String) -> Unit
) {
    val session = sessionBundle.session
    var isEditingTitle by remember { mutableStateOf(false) }
    var titleDraft by remember(session.workoutLabel) { mutableStateOf(session.workoutLabel) }
    var notesDraft by remember(session.notes) { mutableStateOf(session.notes) }
    var newExerciseName by remember { mutableStateOf("") }
    val sessionBurnKcal = remember(sessionBundle.exercises, bodyWeightKg) {
        sessionBundle.exercises.sumOf { ex ->
            CalorieCalculator.calculateExerciseCalories(ex.exercise.exerciseName, ex.sets, bodyWeightKg)
        }
    }

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isEditingTitle) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        trailingIcon = {
                            IconButton(onClick = {
                                vm.updateSessionLabel(session, titleDraft)
                                isEditingTitle = false
                            }) { Icon(Icons.Outlined.Check, contentDescription = "Save", tint = AccentPrimary) }
                        }
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).clickable { isEditingTitle = true }
                    ) {
                        Text(session.workoutLabel, style = MaterialTheme.typography.titleMedium, color = AccentPrimary)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Outlined.Edit, contentDescription = "Rename", tint = TextSecondary, modifier = Modifier.size(15.dp))
                    }
                }
                Text(
                    text = "$sessionBurnKcal kcal",
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentOchre,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(end = 4.dp)
                )
                IconButton(onClick = { vm.deleteSession(session) }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Workout", tint = TextSecondary)
                }
            }

            val sortedExercises = remember(sessionBundle.exercises) {
                sessionBundle.exercises.sortedBy { it.exercise.orderIndex }
            }
            sortedExercises.forEach { exWithSets ->
                ExerciseBlock(
                    exWithSets = exWithSets,
                    dateIso = dateIso,
                    bodyWeightKg = bodyWeightKg,
                    vm = vm,
                    customLink = exerciseLinksMap[exWithSets.exercise.exerciseName.trim().lowercase()],
                    onOpenGuide = { onOpenGuide(exWithSets.exercise.exerciseName) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newExerciseName,
                    onValueChange = { newExerciseName = it },
                    placeholder = { Text("Add exercise (e.g. Bench Press)", color = TextSecondary, style = MaterialTheme.typography.bodyMedium) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                )
                IconButton(
                    onClick = {
                        if (newExerciseName.isNotBlank()) {
                            vm.addExercise(session.id, newExerciseName, sortedExercises.size)
                            newExerciseName = ""
                        }
                    },
                    modifier = Modifier.background(AccentPrimary, RoundedCornerShape(10.dp))
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add Exercise", tint = BgBlack)
                }
            }

            OutlinedTextField(
                value = notesDraft,
                onValueChange = {
                    notesDraft = it
                    vm.updateSessionNotes(session, it)
                },
                label = { Text("Workout Notes", style = MaterialTheme.typography.labelMedium) },
                placeholder = { Text("Energy, form cues, soreness...", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                minLines = 2
            )

            val sessionContext = LocalContext.current
            Button(
                onClick = {
                    if (isEditingTitle) {
                        vm.updateSessionLabel(session, titleDraft)
                        isEditingTitle = false
                    }
                    if (newExerciseName.isNotBlank()) {
                        vm.addExercise(session.id, newExerciseName, sortedExercises.size)
                        newExerciseName = ""
                    }
                    vm.updateSessionNotes(session, notesDraft)
                    Toast.makeText(
                        sessionContext,
                        "Workout saved ($sessionBurnKcal kcal burned)",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Workout ($sessionBurnKcal kcal)", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ExerciseBlock(
    exWithSets: ExerciseWithSets,
    dateIso: String,
    bodyWeightKg: Double,
    vm: MainViewModel,
    customLink: ExerciseLinkEntity?,
    onOpenGuide: () -> Unit
) {
    val context = LocalContext.current
    val exercise = exWithSets.exercise
    val sets = remember(exWithSets.sets) { exWithSets.sets.sortedBy { it.setNumber } }
    val prev = remember(exercise.exerciseName, dateIso) {
        vm.getPreviousPerformance(exercise.exerciseName, dateIso)
    }

    var isRenaming by remember { mutableStateOf(false) }
    var nameDraft by remember(exercise.exerciseName) { mutableStateOf(exercise.exerciseName) }

    val todayVol = sets.sumOf { it.weightKg * it.reps }
    val todayMaxW = sets.maxOfOrNull { it.weightKg } ?: 0.0
    val todayReps = sets.sumOf { it.reps }
    val exerciseBurnKcal = remember(exercise.exerciseName, sets, bodyWeightKg) {
        CalorieCalculator.calculateExerciseCalories(exercise.exerciseName, sets, bodyWeightKg)
    }

    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRenaming) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        trailingIcon = {
                            IconButton(onClick = {
                                vm.renameExercise(exercise, nameDraft)
                                isRenaming = false
                            }) { Icon(Icons.Outlined.Check, contentDescription = "Save", tint = AccentPrimary) }
                        }
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).clickable { isRenaming = true }
                    ) {
                        Text(exercise.exerciseName, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Outlined.Edit, contentDescription = "Rename Exercise", tint = TextSecondary, modifier = Modifier.size(14.dp))
                    }
                }
                if (exerciseBurnKcal > 0) {
                    Text(
                        text = "$exerciseBurnKcal kcal",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentOchre,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
                IconButton(
                    onClick = {
                        val url = customLink?.customUrl
                            ?: ExerciseGuideCatalog.findGuide(exercise.exerciseName).links.firstOrNull()?.url
                        if (url != null) openExternalUrl(context, url)
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = "Exercise Link", tint = AccentSteel, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onOpenGuide, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.PlayCircleOutline, contentDescription = "Form & Muscles", tint = AccentPrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { vm.deleteExercise(exercise) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Remove Exercise", tint = TextSecondary, modifier = Modifier.size(16.dp))
                }
            }

            if (prev != null) {
                val prevSummary = prev.sets.joinToString(" · ") { "${formatNum(it.weightKg)}kg×${it.reps}" }
                val volDiff = todayVol - prev.totalVolume
                val weightDiff = todayMaxW - prev.maxWeight
                val repsDiff = todayReps - prev.totalReps

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BgBlack.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "LAST (${prev.dateIso}): $prevSummary",
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentSteel
                    )
                    if (todayVol > 0) {
                        val badge = buildString {
                            if (weightDiff > 0) append("+${formatNum(weightDiff)}kg max  ")
                            if (repsDiff > 0) append("+${repsDiff} reps  ")
                            if (volDiff > 0) append("Vol +${formatNum(volDiff)}kg ↑")
                            else if (volDiff < 0) append("Vol ${formatNum(volDiff)}kg ↓")
                            else append("Matched volume =")
                        }
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (volDiff >= 0) AccentPrimary else AccentOchre
                        )
                    }
                }
            } else {
                Text("First recorded session for this exercise", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }

            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Text("SET", style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.width(38.dp))
                Text("WEIGHT (KG)", style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.weight(1f))
                Text("REPS", style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(32.dp))
            }

            sets.forEach { setItem ->
                SetRowEditor(
                    setItem = setItem,
                    onUpdate = { w, r -> vm.updateSet(setItem, w, r) },
                    onDelete = { vm.deleteSet(setItem, sets) }
                )
            }

            TextButton(
                onClick = {
                    val last = sets.lastOrNull()
                    vm.addSet(exercise.id, sets.size + 1, last?.weightKg ?: 0.0, last?.reps ?: 0)
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = AccentPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Set", color = AccentPrimary, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun SetRowEditor(
    setItem: SetEntryEntity,
    onUpdate: (Double, Int) -> Unit,
    onDelete: () -> Unit
) {
    var weightText by remember(setItem.id, setItem.weightKg) {
        mutableStateOf(if (setItem.weightKg == 0.0) "" else formatNum(setItem.weightKg))
    }
    var repsText by remember(setItem.id, setItem.reps) {
        mutableStateOf(if (setItem.reps == 0) "" else setItem.reps.toString())
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "#${setItem.setNumber}",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            modifier = Modifier.width(30.dp)
        )
        OutlinedTextField(
            value = weightText,
            onValueChange = { input ->
                weightText = input
                val w = input.toDoubleOrNull() ?: 0.0
                val r = repsText.toIntOrNull() ?: 0
                onUpdate(w, r)
            },
            placeholder = { Text("0", color = TextSecondary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp)
        )
        OutlinedTextField(
            value = repsText,
            onValueChange = { input ->
                repsText = input
                val w = weightText.toDoubleOrNull() ?: 0.0
                val r = input.toIntOrNull() ?: 0
                onUpdate(w, r)
            },
            placeholder = { Text("0", color = TextSecondary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp)
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = "Remove Set", tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun NewWorkoutDialog(
    splitDays: List<SplitDayWithExercises>,
    onDismiss: () -> Unit,
    onCreate: (String, SplitDayWithExercises?) -> Unit
) {
    var customLabel by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Start Workout Session", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text("Workout Name (Push, Pull, Legs, etc.)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (splitDays.isNotEmpty()) {
                    Text("Or load from your custom split:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    splitDays.forEach { sp ->
                        OutlinedButton(
                            onClick = { onCreate("${sp.day.dayName} — ${sp.day.workoutTitle}", sp) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${sp.day.dayName}: ${sp.day.workoutTitle}")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(customLabel.ifBlank { "Workout" }, null) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
            ) { Text("Save & Start") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun CardioLogDialog(
    bodyWeightKg: Double,
    onDismiss: () -> Unit,
    onSave: (String, Int, Double, Double, Int, Int, String) -> Unit
) {
    var activityType by remember { mutableStateOf("Walking") }
    var durationText by remember { mutableStateOf("25") }
    var distanceText by remember { mutableStateOf("") }
    var inclineText by remember { mutableStateOf("") }
    var stepsText by remember { mutableStateOf("") }
    var caloriesText by remember { mutableStateOf("") }
    var manualCalorieOverride by remember { mutableStateOf(false) }
    var notesText by remember { mutableStateOf("") }

    val estCalories = remember(activityType, durationText, distanceText, inclineText, stepsText, bodyWeightKg) {
        CalorieCalculator.estimateCardioCalories(
            activityType = activityType,
            durationMinutes = durationText.toIntOrNull() ?: 0,
            distanceKm = distanceText.toDoubleOrNull() ?: 0.0,
            inclinePercent = inclineText.toDoubleOrNull() ?: 0.0,
            steps = stepsText.toIntOrNull() ?: 0,
            bodyWeightKg = bodyWeightKg
        )
    }

    LaunchedEffect(estCalories, manualCalorieOverride) {
        if (!manualCalorieOverride) {
            caloriesText = if (estCalories > 0) estCalories.toString() else ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Log Walking / Running", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val types = listOf("Walking", "Running", "Treadmill", "Outdoor", "Cycling", "Skipping")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(types) { t ->
                        FilterChip(
                            selected = activityType == t,
                            onClick = { activityType = t },
                            label = { Text(t) }
                        )
                    }
                }
                OutlinedTextField(
                    value = activityType,
                    onValueChange = { activityType = it },
                    label = { Text("Activity Name (customizable)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it },
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = distanceText,
                        onValueChange = { distanceText = it },
                        label = { Text("Dist (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inclineText,
                        onValueChange = { inclineText = it },
                        label = { Text("Incline %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stepsText,
                        onValueChange = { stepsText = it },
                        label = { Text("Steps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = {
                        caloriesText = it
                        manualCalorieOverride = it.isNotBlank()
                    },
                    label = { Text("Calories Burned (Auto: $estCalories kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Route / Speed / Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedKcal = caloriesText.toIntOrNull()?.takeIf { it > 0 } ?: estCalories
                    onSave(
                        activityType,
                        durationText.toIntOrNull() ?: 25,
                        distanceText.toDoubleOrNull() ?: 0.0,
                        inclineText.toDoubleOrNull() ?: 0.0,
                        stepsText.toIntOrNull() ?: 0,
                        resolvedKcal,
                        notesText
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentSteel)
            ) { Text("Save Log", color = BgBlack, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

fun formatNum(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else String.format("%.1f", v)
