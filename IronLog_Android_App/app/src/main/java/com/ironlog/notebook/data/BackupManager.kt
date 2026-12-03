package com.ironlog.notebook.data

import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
    fun exportToJson(
        sessions: List<SessionWithExercises>,
        splits: List<SplitDayWithExercises>,
        cardio: List<CardioEntryEntity> = emptyList(),
        profile: UserProfileEntity? = null,
        dailySteps: List<DailyStepsEntity> = emptyList(),
        exerciseLinks: List<ExerciseLinkEntity> = emptyList(),
        foodEntries: List<FoodEntryEntity> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("app", "IronLog")
        root.put("version", 4)
        root.put("exportedAt", System.currentTimeMillis())

        val sessionsArr = JSONArray()
        sessions.forEach { s ->
            val sObj = JSONObject().apply {
                put("id", s.session.id)
                put("dateIso", s.session.dateIso)
                put("workoutLabel", s.session.workoutLabel)
                put("notes", s.session.notes)
                put("createdAt", s.session.createdAt)
            }
            val exArr = JSONArray()
            s.exercises.sortedBy { it.exercise.orderIndex }.forEach { ex ->
                val exObj = JSONObject().apply {
                    put("id", ex.exercise.id)
                    put("exerciseName", ex.exercise.exerciseName)
                    put("orderIndex", ex.exercise.orderIndex)
                }
                val setArr = JSONArray()
                ex.sets.sortedBy { it.setNumber }.forEach { st ->
                    setArr.put(JSONObject().apply {
                        put("id", st.id)
                        put("setNumber", st.setNumber)
                        put("weightKg", st.weightKg)
                        put("reps", st.reps)
                        put("completed", st.completed)
                    })
                }
                exObj.put("sets", setArr)
                exArr.put(exObj)
            }
            sObj.put("exercises", exArr)
            sessionsArr.put(sObj)
        }
        root.put("sessions", sessionsArr)

        val splitsArr = JSONArray()
        splits.forEach { sp ->
            val spObj = JSONObject().apply {
                put("id", sp.day.id)
                put("dayName", sp.day.dayName)
                put("workoutTitle", sp.day.workoutTitle)
                put("orderIndex", sp.day.orderIndex)
            }
            val spExArr = JSONArray()
            sp.exercises.sortedBy { it.orderIndex }.forEach { spe ->
                spExArr.put(JSONObject().apply {
                    put("id", spe.id)
                    put("exerciseName", spe.exerciseName)
                    put("targetSets", spe.targetSets)
                    put("targetReps", spe.targetReps)
                    put("orderIndex", spe.orderIndex)
                })
            }
            spObj.put("exercises", spExArr)
            splitsArr.put(spObj)
        }
        root.put("splits", splitsArr)

        val cardioArr = JSONArray()
        cardio.forEach { c ->
            cardioArr.put(JSONObject().apply {
                put("id", c.id)
                put("dateIso", c.dateIso)
                put("activityType", c.activityType)
                put("durationMinutes", c.durationMinutes)
                put("distanceKm", c.distanceKm)
                put("inclinePercent", c.inclinePercent)
                put("steps", c.steps)
                put("calories", c.calories)
                put("notes", c.notes)
                put("createdAt", c.createdAt)
            })
        }
        root.put("cardio", cardioArr)

        if (profile != null) {
            root.put("profile", JSONObject().apply {
                put("name", profile.name)
                put("age", profile.age)
                put("heightCm", profile.heightCm)
                put("weightKg", profile.weightKg)
                put("gender", profile.gender)
                put("dailyStepGoal", profile.dailyStepGoal)
                put("dailyCalorieGoal", profile.dailyCalorieGoal)
                put("dailyProteinGoalG", profile.dailyProteinGoalG)
                put("breakfastPlan", profile.breakfastPlan)
                put("lunchPlan", profile.lunchPlan)
                put("snackPlan", profile.snackPlan)
                put("dinnerPlan", profile.dinnerPlan)
                put("dietNotes", profile.dietNotes)
            })
        }

        val stepsArr = JSONArray()
        dailySteps.forEach { ds ->
            stepsArr.put(JSONObject().apply {
                put("dateIso", ds.dateIso)
                put("steps", ds.steps)
                put("goalSteps", ds.goalSteps)
            })
        }
        root.put("dailySteps", stepsArr)

        val linksArr = JSONArray()
        exerciseLinks.forEach { l ->
            linksArr.put(JSONObject().apply {
                put("exerciseKey", l.exerciseKey)
                put("customUrl", l.customUrl)
                put("label", l.label)
            })
        }
        root.put("exerciseLinks", linksArr)

        val foodArr = JSONArray()
        foodEntries.forEach { f ->
            foodArr.put(JSONObject().apply {
                put("id", f.id)
                put("dateIso", f.dateIso)
                put("mealCategory", f.mealCategory)
                put("foodType", f.foodType)
                put("foodName", f.foodName)
                put("quantity", f.quantity)
                put("unitLabel", f.unitLabel)
                put("caloriesPerUnit", f.caloriesPerUnit)
                put("totalCalories", f.totalCalories)
                put("proteinG", f.proteinG)
                put("carbsG", f.carbsG)
                put("fatG", f.fatG)
                put("notes", f.notes)
                put("createdAt", f.createdAt)
            })
        }
        root.put("foodEntries", foodArr)

        return root.toString(2)
    }

    suspend fun importFromJson(jsonStr: String, dao: WorkoutDao) {
        val root = JSONObject(jsonStr)
        val sessionsArr = root.optJSONArray("sessions") ?: JSONArray()
        for (i in 0 until sessionsArr.length()) {
            val sObj = sessionsArr.getJSONObject(i)
            val session = WorkoutSessionEntity(
                id = sObj.getString("id"),
                dateIso = sObj.getString("dateIso"),
                workoutLabel = sObj.getString("workoutLabel"),
                notes = sObj.optString("notes", ""),
                createdAt = sObj.optLong("createdAt", System.currentTimeMillis())
            )
            dao.insertSession(session)
            val exArr = sObj.optJSONArray("exercises") ?: JSONArray()
            for (j in 0 until exArr.length()) {
                val exObj = exArr.getJSONObject(j)
                val ex = ExerciseEntryEntity(
                    id = exObj.getString("id"),
                    sessionId = session.id,
                    exerciseName = exObj.getString("exerciseName"),
                    orderIndex = exObj.optInt("orderIndex", j)
                )
                dao.insertExercise(ex)
                val setArr = exObj.optJSONArray("sets") ?: JSONArray()
                for (k in 0 until setArr.length()) {
                    val stObj = setArr.getJSONObject(k)
                    dao.insertSet(
                        SetEntryEntity(
                            id = stObj.getString("id"),
                            exerciseEntryId = ex.id,
                            setNumber = stObj.optInt("setNumber", k + 1),
                            weightKg = stObj.optDouble("weightKg", 0.0),
                            reps = stObj.optInt("reps", 0),
                            completed = stObj.optBoolean("completed", true)
                        )
                    )
                }
            }
        }
        val splitsArr = root.optJSONArray("splits") ?: JSONArray()
        for (i in 0 until splitsArr.length()) {
            val spObj = splitsArr.getJSONObject(i)
            val day = SplitDayEntity(
                id = spObj.getString("id"),
                dayName = spObj.getString("dayName"),
                workoutTitle = spObj.getString("workoutTitle"),
                orderIndex = spObj.optInt("orderIndex", i)
            )
            dao.insertSplitDay(day)
            val spExArr = spObj.optJSONArray("exercises") ?: JSONArray()
            for (j in 0 until spExArr.length()) {
                val speObj = spExArr.getJSONObject(j)
                dao.insertSplitExercise(
                    SplitExerciseEntity(
                        id = speObj.getString("id"),
                        splitDayId = day.id,
                        exerciseName = speObj.getString("exerciseName"),
                        targetSets = speObj.optInt("targetSets", 3),
                        targetReps = speObj.optString("targetReps", "8-12"),
                        orderIndex = speObj.optInt("orderIndex", j)
                    )
                )
            }
        }
        val cardioArr = root.optJSONArray("cardio") ?: JSONArray()
        for (i in 0 until cardioArr.length()) {
            val cObj = cardioArr.getJSONObject(i)
            dao.insertCardio(
                CardioEntryEntity(
                    id = cObj.getString("id"),
                    dateIso = cObj.getString("dateIso"),
                    activityType = cObj.optString("activityType", "Walking"),
                    durationMinutes = cObj.optInt("durationMinutes", 25),
                    distanceKm = cObj.optDouble("distanceKm", 0.0),
                    inclinePercent = cObj.optDouble("inclinePercent", 0.0),
                    steps = cObj.optInt("steps", 0),
                    calories = cObj.optInt("calories", 0),
                    notes = cObj.optString("notes", ""),
                    createdAt = cObj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        root.optJSONObject("profile")?.let { pObj ->
            dao.upsertProfile(
                UserProfileEntity(
                    id = 1,
                    name = pObj.optString("name", ""),
                    age = pObj.optInt("age", 0),
                    heightCm = pObj.optDouble("heightCm", 0.0),
                    weightKg = pObj.optDouble("weightKg", 0.0),
                    gender = pObj.optString("gender", "Male"),
                    dailyStepGoal = pObj.optInt("dailyStepGoal", 8000),
                    dailyCalorieGoal = pObj.optInt("dailyCalorieGoal", 0),
                    dailyProteinGoalG = pObj.optInt("dailyProteinGoalG", 0),
                    breakfastPlan = pObj.optString("breakfastPlan", ""),
                    lunchPlan = pObj.optString("lunchPlan", ""),
                    snackPlan = pObj.optString("snackPlan", ""),
                    dinnerPlan = pObj.optString("dinnerPlan", ""),
                    dietNotes = pObj.optString("dietNotes", "")
                )
            )
        }
        val stepsArr = root.optJSONArray("dailySteps") ?: JSONArray()
        for (i in 0 until stepsArr.length()) {
            val dsObj = stepsArr.getJSONObject(i)
            dao.upsertDailySteps(
                DailyStepsEntity(
                    dateIso = dsObj.getString("dateIso"),
                    steps = dsObj.optInt("steps", 0),
                    goalSteps = dsObj.optInt("goalSteps", 8000)
                )
            )
        }
        val linksArr = root.optJSONArray("exerciseLinks") ?: JSONArray()
        for (i in 0 until linksArr.length()) {
            val lObj = linksArr.getJSONObject(i)
            dao.upsertExerciseLink(
                ExerciseLinkEntity(
                    exerciseKey = lObj.getString("exerciseKey"),
                    customUrl = lObj.getString("customUrl"),
                    label = lObj.optString("label", "Custom Video / Guide")
                )
            )
        }
        val foodArr = root.optJSONArray("foodEntries") ?: JSONArray()
        for (i in 0 until foodArr.length()) {
            val fObj = foodArr.getJSONObject(i)
            dao.insertFood(
                FoodEntryEntity(
                    id = fObj.getString("id"),
                    dateIso = fObj.getString("dateIso"),
                    mealCategory = fObj.optString("mealCategory", "Breakfast"),
                    foodType = fObj.optString("foodType", "Fruits"),
                    foodName = fObj.getString("foodName"),
                    quantity = fObj.optDouble("quantity", 1.0),
                    unitLabel = fObj.optString("unitLabel", "serving"),
                    caloriesPerUnit = fObj.optInt("caloriesPerUnit", 0),
                    totalCalories = fObj.optInt("totalCalories", 0),
                    proteinG = fObj.optDouble("proteinG", 0.0),
                    carbsG = fObj.optDouble("carbsG", 0.0),
                    fatG = fObj.optDouble("fatG", 0.0),
                    notes = fObj.optString("notes", ""),
                    createdAt = fObj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }
}
