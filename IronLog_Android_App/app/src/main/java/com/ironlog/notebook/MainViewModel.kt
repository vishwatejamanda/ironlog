package com.ironlog.notebook

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ironlog.notebook.data.*
import com.ironlog.notebook.reminders.ReminderConfig
import com.ironlog.notebook.reminders.ReminderPrefs
import com.ironlog.notebook.reminders.ReminderScheduler
import com.ironlog.notebook.reminders.ReminderType
import com.ironlog.notebook.sensors.StepTracker
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val dao = AppDatabase.getInstance(application).workoutDao()

    private val _selectedDate = MutableStateFlow(LocalDate.now().toString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    val allSessions: StateFlow<List<SessionWithExercises>> = dao.observeAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val splitDays: StateFlow<List<SplitDayWithExercises>> = dao.observeSplitDays()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCardio: StateFlow<List<CardioEntryEntity>> = dao.observeAllCardio()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userProfile: StateFlow<UserProfileEntity?> = dao.observeProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allDailySteps: StateFlow<List<DailyStepsEntity>> = dao.observeAllDailySteps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySteps: StateFlow<DailyStepsEntity?> = dao.observeDailySteps(LocalDate.now().toString())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val exerciseLinksMap: StateFlow<Map<String, ExerciseLinkEntity>> = dao.observeAllExerciseLinks()
        .map { list -> list.associateBy { it.exerciseKey } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allFood: StateFlow<List<FoodEntryEntity>> = dao.observeAllFood()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _gymReminder = MutableStateFlow(ReminderPrefs.load(appContext, ReminderType.GYM))
    val gymReminder: StateFlow<ReminderConfig> = _gymReminder.asStateFlow()

    private val _walkingReminder = MutableStateFlow(ReminderPrefs.load(appContext, ReminderType.WALKING))
    val walkingReminder: StateFlow<ReminderConfig> = _walkingReminder.asStateFlow()

    private val stepTracker = StepTracker(appContext) { dateIso, delta ->
        addStepDelta(dateIso, delta)
    }

    val isStepSensorAvailable: Boolean
        get() = stepTracker.isSensorAvailable

    val stepSensorLabel: String
        get() = stepTracker.sensorModeLabel

    private val _isStepTrackingActive = MutableStateFlow(false)
    val isStepTrackingActive: StateFlow<Boolean> = _isStepTrackingActive.asStateFlow()

    init {
        viewModelScope.launch {
            DefaultPlanSeeder.seedIfEmpty(dao)
        }
    }

    fun startStepTracking() {
        _isStepTrackingActive.value = stepTracker.start()
    }

    fun stopStepTracking() {
        stepTracker.stop()
        _isStepTrackingActive.value = false
    }

    override fun onCleared() {
        super.onCleared()
        stepTracker.stop()
    }

    fun addStepDelta(dateIso: String, delta: Int) {
        if (delta <= 0) return
        viewModelScope.launch {
            val goal = dao.getProfileOnce()?.dailyStepGoal?.coerceAtLeast(500) ?: 8000
            val existing = dao.getDailyStepsOnce(dateIso)
            val updated = (existing?.steps ?: 0) + delta
            dao.upsertDailySteps(
                DailyStepsEntity(
                    dateIso = dateIso,
                    steps = updated,
                    goalSteps = existing?.goalSteps ?: goal,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun setDailySteps(dateIso: String, steps: Int) {
        viewModelScope.launch {
            val goal = dao.getProfileOnce()?.dailyStepGoal?.coerceAtLeast(500) ?: 8000
            dao.upsertDailySteps(
                DailyStepsEntity(
                    dateIso = dateIso,
                    steps = steps.coerceAtLeast(0),
                    goalSteps = goal,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun logStepsAsWalkSession(dateIso: String, steps: Int) {
        if (steps <= 0) return
        val weight = CalorieCalculator.resolveBodyWeight(userProfile.value)
        val distKm = ((steps * 0.00075) * 100.0).roundToInt() / 100.0
        val durationMin = (steps / 100.0).roundToInt().coerceAtLeast(5)
        val calories = CalorieCalculator.calculateStepsCalories(steps, weight)
        addCardio(
            dateIso = dateIso,
            activityType = "Walking",
            durationMinutes = durationMin,
            distanceKm = distKm,
            inclinePercent = 0.0,
            steps = steps,
            calories = calories,
            notes = "Synced from Daily Step Counter"
        )
    }

    fun loadDefault5DaySplit() {
        viewModelScope.launch {
            DefaultPlanSeeder.replaceWithDefaultPlan(dao)
        }
    }

    fun selectDate(dateIso: String) {
        _selectedDate.value = dateIso
    }

    fun getPreviousPerformance(exerciseName: String, beforeDateIso: String): PreviousPerformance? {
        val cleanName = exerciseName.trim().lowercase()
        if (cleanName.isEmpty()) return null

        val pastMatch = allSessions.value
            .filter { it.session.dateIso < beforeDateIso }
            .sortedByDescending { it.session.dateIso }
            .firstNotNullOfOrNull { s ->
                val ex = s.exercises.firstOrNull { it.exercise.exerciseName.trim().lowercase() == cleanName }
                if (ex != null && ex.sets.isNotEmpty()) Pair(s.session.dateIso, ex.sets.sortedBy { it.setNumber }) else null
            } ?: return null

        val sets = pastMatch.second
        val vol = sets.sumOf { it.weightKg * it.reps }
        val maxW = sets.maxOfOrNull { it.weightKg } ?: 0.0
        val reps = sets.sumOf { it.reps }
        return PreviousPerformance(pastMatch.first, sets, vol, maxW, reps)
    }

    fun createWorkoutSession(dateIso: String, label: String, fromSplit: SplitDayWithExercises? = null) {
        viewModelScope.launch {
            val session = WorkoutSessionEntity(dateIso = dateIso, workoutLabel = label.trim().ifEmpty { "Workout" })
            dao.insertSession(session)
            fromSplit?.exercises?.sortedBy { it.orderIndex }?.forEachIndexed { idx, spEx ->
                val exEntry = ExerciseEntryEntity(
                    sessionId = session.id,
                    exerciseName = spEx.exerciseName,
                    orderIndex = idx
                )
                dao.insertExercise(exEntry)
                repeat(spEx.targetSets.coerceAtLeast(1)) { sIdx ->
                    dao.insertSet(
                        SetEntryEntity(
                            exerciseEntryId = exEntry.id,
                            setNumber = sIdx + 1,
                            weightKg = 0.0,
                            reps = 0
                        )
                    )
                }
            }
        }
    }

    fun updateSessionLabel(session: WorkoutSessionEntity, newLabel: String) {
        viewModelScope.launch { dao.updateSession(session.copy(workoutLabel = newLabel)) }
    }

    fun updateSessionNotes(session: WorkoutSessionEntity, newNotes: String) {
        viewModelScope.launch { dao.updateSession(session.copy(notes = newNotes)) }
    }

    fun deleteSession(session: WorkoutSessionEntity) {
        viewModelScope.launch { dao.deleteSession(session) }
    }

    fun addExercise(sessionId: String, name: String, currentCount: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val ex = ExerciseEntryEntity(sessionId = sessionId, exerciseName = name.trim(), orderIndex = currentCount)
            dao.insertExercise(ex)
            dao.insertSet(SetEntryEntity(exerciseEntryId = ex.id, setNumber = 1, weightKg = 0.0, reps = 0))
        }
    }

    fun renameExercise(exercise: ExerciseEntryEntity, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { dao.updateExercise(exercise.copy(exerciseName = newName.trim())) }
    }

    fun deleteExercise(exercise: ExerciseEntryEntity) {
        viewModelScope.launch { dao.deleteExercise(exercise) }
    }

    fun addSet(exerciseEntryId: String, nextSetNumber: Int, lastWeight: Double = 0.0, lastReps: Int = 0) {
        viewModelScope.launch {
            dao.insertSet(
                SetEntryEntity(
                    exerciseEntryId = exerciseEntryId,
                    setNumber = nextSetNumber,
                    weightKg = lastWeight,
                    reps = lastReps
                )
            )
        }
    }

    fun updateSet(set: SetEntryEntity, weightKg: Double, reps: Int) {
        viewModelScope.launch {
            dao.updateSet(set.copy(weightKg = weightKg, reps = reps))
        }
    }

    fun deleteSet(set: SetEntryEntity, remainingSets: List<SetEntryEntity>) {
        viewModelScope.launch {
            dao.deleteSet(set)
            remainingSets.filter { it.id != set.id }
                .sortedBy { it.setNumber }
                .forEachIndexed { index, item ->
                    if (item.setNumber != index + 1) {
                        dao.updateSet(item.copy(setNumber = index + 1))
                    }
                }
        }
    }

    // Custom Split Operations
    fun addSplitDay(dayName: String, workoutTitle: String, orderIndex: Int) {
        if (dayName.isBlank() && workoutTitle.isBlank()) return
        viewModelScope.launch {
            dao.insertSplitDay(
                SplitDayEntity(
                    dayName = dayName.trim().ifEmpty { "Day ${orderIndex + 1}" },
                    workoutTitle = workoutTitle.trim().ifEmpty { "Session" },
                    orderIndex = orderIndex
                )
            )
        }
    }

    fun updateSplitDay(day: SplitDayEntity, dayName: String, workoutTitle: String) {
        viewModelScope.launch {
            dao.updateSplitDay(day.copy(dayName = dayName.trim(), workoutTitle = workoutTitle.trim()))
        }
    }

    fun deleteSplitDay(day: SplitDayEntity) {
        viewModelScope.launch { dao.deleteSplitDay(day) }
    }

    fun addSplitExercise(splitDayId: String, name: String, targetSets: Int, targetReps: String, orderIndex: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            dao.insertSplitExercise(
                SplitExerciseEntity(
                    splitDayId = splitDayId,
                    exerciseName = name.trim(),
                    targetSets = targetSets.coerceIn(1, 20),
                    targetReps = targetReps.trim().ifEmpty { "8-12" },
                    orderIndex = orderIndex
                )
            )
        }
    }

    fun updateSplitExercise(ex: SplitExerciseEntity, name: String, sets: Int, reps: String) {
        viewModelScope.launch {
            dao.updateSplitExercise(
                ex.copy(
                    exerciseName = name.trim(),
                    targetSets = sets.coerceIn(1, 20),
                    targetReps = reps.trim()
                )
            )
        }
    }

    fun deleteSplitExercise(ex: SplitExerciseEntity) {
        viewModelScope.launch { dao.deleteSplitExercise(ex) }
    }

    // Custom Walking / Running / Cardio Operations
    fun addCardio(
        dateIso: String,
        activityType: String,
        durationMinutes: Int,
        distanceKm: Double,
        inclinePercent: Double,
        steps: Int,
        calories: Int,
        notes: String
    ) {
        viewModelScope.launch {
            dao.insertCardio(
                CardioEntryEntity(
                    dateIso = dateIso,
                    activityType = activityType.trim().ifEmpty { "Walking" },
                    durationMinutes = durationMinutes.coerceAtLeast(1),
                    distanceKm = distanceKm.coerceAtLeast(0.0),
                    inclinePercent = inclinePercent.coerceAtLeast(0.0),
                    steps = steps.coerceAtLeast(0),
                    calories = calories.coerceAtLeast(0),
                    notes = notes.trim()
                )
            )
        }
    }

    fun updateCardio(entry: CardioEntryEntity) {
        viewModelScope.launch { dao.updateCardio(entry) }
    }

    fun deleteCardio(entry: CardioEntryEntity) {
        viewModelScope.launch { dao.deleteCardio(entry) }
    }

    // User Profile & Simple Diet Plan
    fun saveProfileDetails(
        name: String,
        age: Int,
        heightCm: Double,
        weightKg: Double,
        gender: String,
        dailyStepGoal: Int
    ) {
        viewModelScope.launch {
            val current = dao.getProfileOnce() ?: UserProfileEntity()
            val cleanGoal = dailyStepGoal.coerceAtLeast(500)
            dao.upsertProfile(
                current.copy(
                    id = 1,
                    name = name.trim(),
                    age = age.coerceIn(0, 130),
                    heightCm = heightCm.coerceAtLeast(0.0),
                    weightKg = weightKg.coerceAtLeast(0.0),
                    gender = gender,
                    dailyStepGoal = cleanGoal,
                    updatedAt = System.currentTimeMillis()
                )
            )
            val todayIso = LocalDate.now().toString()
            val todayRow = dao.getDailyStepsOnce(todayIso)
            if (todayRow != null) {
                dao.upsertDailySteps(todayRow.copy(goalSteps = cleanGoal))
            }
        }
    }

    // Food & Calorie Intake Logs
    fun addFoodEntry(
        dateIso: String,
        mealCategory: String,
        foodType: String,
        foodName: String,
        quantity: Double,
        unitLabel: String,
        caloriesPerUnit: Int,
        totalCalories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        notes: String = ""
    ) {
        if (foodName.isBlank()) return
        viewModelScope.launch {
            dao.insertFood(
                FoodEntryEntity(
                    dateIso = dateIso,
                    mealCategory = mealCategory,
                    foodType = foodType,
                    foodName = foodName.trim(),
                    quantity = quantity.coerceAtLeast(0.1),
                    unitLabel = unitLabel.trim().ifEmpty { "serving" },
                    caloriesPerUnit = caloriesPerUnit.coerceAtLeast(0),
                    totalCalories = totalCalories.coerceAtLeast(0),
                    proteinG = proteinG.coerceAtLeast(0.0),
                    carbsG = carbsG.coerceAtLeast(0.0),
                    fatG = fatG.coerceAtLeast(0.0),
                    notes = notes.trim()
                )
            )
        }
    }

    fun deleteFoodEntry(entry: FoodEntryEntity) {
        viewModelScope.launch { dao.deleteFood(entry) }
    }

    fun saveDietPlan(
        dailyCalorieGoal: Int,
        dailyProteinGoalG: Int,
        breakfastPlan: String,
        lunchPlan: String,
        snackPlan: String,
        dinnerPlan: String,
        dietNotes: String
    ) {
        viewModelScope.launch {
            val current = dao.getProfileOnce() ?: UserProfileEntity()
            dao.upsertProfile(
                current.copy(
                    id = 1,
                    dailyCalorieGoal = dailyCalorieGoal.coerceAtLeast(0),
                    dailyProteinGoalG = dailyProteinGoalG.coerceAtLeast(0),
                    breakfastPlan = breakfastPlan.trim(),
                    lunchPlan = lunchPlan.trim(),
                    snackPlan = snackPlan.trim(),
                    dinnerPlan = dinnerPlan.trim(),
                    dietNotes = dietNotes.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    // Custom Exercise Links
    fun saveExerciseCustomLink(exerciseName: String, rawUrl: String, label: String) {
        val key = exerciseName.trim().lowercase()
        if (key.isEmpty() || rawUrl.isBlank()) return
        val normalizedUrl = if (rawUrl.trim().startsWith("http://") || rawUrl.trim().startsWith("https://")) {
            rawUrl.trim()
        } else {
            "https://${rawUrl.trim()}"
        }
        viewModelScope.launch {
            dao.upsertExerciseLink(
                ExerciseLinkEntity(
                    exerciseKey = key,
                    customUrl = normalizedUrl,
                    label = label.trim().ifEmpty { "My Saved Link" }
                )
            )
        }
    }

    fun deleteExerciseCustomLink(exerciseName: String) {
        val key = exerciseName.trim().lowercase()
        viewModelScope.launch { dao.deleteExerciseLink(key) }
    }

    // Reminders & Alarms
    fun updateReminder(config: ReminderConfig) {
        ReminderScheduler.schedule(appContext, config)
        when (config.type) {
            ReminderType.GYM -> _gymReminder.value = config
            ReminderType.WALKING -> _walkingReminder.value = config
        }
    }

    fun testReminder(type: ReminderType) {
        ReminderScheduler.triggerTestNow(appContext, type)
    }

    // Clear All Local Data
    fun clearAllLocalData(keepDefaultSplit: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            dao.clearAllUserData()
            if (keepDefaultSplit) {
                DefaultPlanSeeder.seedIfEmpty(dao)
            }
            ReminderScheduler.cancelAll(appContext)
            StepTracker.resetPrefs(appContext)
            _gymReminder.value = ReminderPrefs.load(appContext, ReminderType.GYM)
            _walkingReminder.value = ReminderPrefs.load(appContext, ReminderType.WALKING)
            _selectedDate.value = LocalDate.now().toString()
            onDone()
        }
    }

    suspend fun exportBackupJson(): String {
        return BackupManager.exportToJson(
            sessions = dao.getAllSessionsOnce(),
            splits = dao.getSplitDaysOnce(),
            cardio = dao.getAllCardioOnce(),
            profile = dao.getProfileOnce(),
            dailySteps = dao.getAllDailyStepsOnce(),
            exerciseLinks = dao.getAllExerciseLinksOnce(),
            foodEntries = dao.getAllFoodOnce()
        )
    }

    fun importBackupJson(json: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                BackupManager.importFromJson(json, dao)
                onDone(true)
            } catch (e: Exception) {
                onDone(false)
            }
        }
    }
}
