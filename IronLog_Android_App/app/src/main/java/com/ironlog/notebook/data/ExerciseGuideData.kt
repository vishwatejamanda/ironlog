package com.ironlog.notebook.data

import java.net.URLEncoder

enum class MuscleArea(val label: String, val isFront: Boolean, val isBack: Boolean) {
    CHEST("Chest (Pecs)", true, false),
    UPPER_CHEST("Upper Chest", true, false),
    FRONT_DELTS("Front Shoulders", true, false),
    SIDE_DELTS("Side Shoulders", true, true),
    REAR_DELTS("Rear Shoulders", false, true),
    LATS("Lats (Back Width)", false, true),
    UPPER_BACK("Mid & Upper Back", false, true),
    LOWER_BACK("Lower Back", false, true),
    BICEPS("Biceps", true, false),
    FOREARMS("Forearms", true, true),
    TRICEPS("Triceps", false, true),
    ABS("Abs & Core", true, false),
    QUADS("Quads", true, false),
    HAMSTRINGS("Hamstrings", false, true),
    GLUTES("Glutes", false, true),
    CALVES("Calves", false, true),
    CARDIO("Cardio & Heart", true, false)
}

enum class MovementPattern {
    BENCH_PRESS,
    INCLINE_PRESS,
    CHEST_FLY,
    ROW,
    PULL_DOWN,
    PULL_UP,
    SHOULDER_PRESS,
    LATERAL_RAISE,
    REVERSE_FLY,
    BICEP_CURL,
    TRICEP_PUSHDOWN,
    TRICEP_OVERHEAD,
    SQUAT,
    DEADLIFT_HINGE,
    LEG_PRESS,
    LEG_CURL,
    LEG_EXTENSION,
    CALF_RAISE,
    HANGING_KNEE_RAISE,
    CABLE_CRUNCH,
    PLANK,
    WALK_RUN,
    STRETCH_MOBILITY
}

data class ExerciseLink(
    val label: String,
    val url: String
)

data class ExerciseGuide(
    val title: String,
    val movementPattern: MovementPattern,
    val primaryMuscles: List<MuscleArea>,
    val secondaryMuscles: List<MuscleArea>,
    val steps: List<String>,
    val formTips: String,
    val restRecommendation: String,
    val links: List<ExerciseLink> = emptyList()
)

object ExerciseGuideCatalog {
    fun buildDefaultLinks(exerciseName: String, primary: MuscleArea? = null): List<ExerciseLink> {
        val encoded = runCatching {
            URLEncoder.encode("$exerciseName proper form tutorial", "UTF-8")
        }.getOrDefault(exerciseName.replace(" ", "+"))
        val exrxEncoded = runCatching {
            URLEncoder.encode("site:exrx.net $exerciseName", "UTF-8")
        }.getOrDefault(exerciseName.replace(" ", "+"))

        val muscleSlug = when (primary) {
            MuscleArea.CHEST, MuscleArea.UPPER_CHEST -> "chest"
            MuscleArea.LATS, MuscleArea.UPPER_BACK, MuscleArea.LOWER_BACK -> "lats"
            MuscleArea.FRONT_DELTS, MuscleArea.SIDE_DELTS, MuscleArea.REAR_DELTS -> "shoulders"
            MuscleArea.BICEPS -> "biceps"
            MuscleArea.TRICEPS -> "triceps"
            MuscleArea.FOREARMS -> "forearms"
            MuscleArea.ABS -> "abdominals"
            MuscleArea.QUADS -> "quads"
            MuscleArea.HAMSTRINGS -> "hamstrings"
            MuscleArea.GLUTES -> "glutes"
            MuscleArea.CALVES -> "calves"
            MuscleArea.CARDIO, null -> ""
        }
        val muscleWikiUrl = if (muscleSlug.isNotEmpty()) {
            "https://musclewiki.com/exercises/male/$muscleSlug"
        } else {
            "https://musclewiki.com/"
        }

        return listOf(
            ExerciseLink("Watch Form Video (YouTube)", "https://www.youtube.com/results?search_query=$encoded"),
            ExerciseLink("MuscleWiki Exercise Library", muscleWikiUrl),
            ExerciseLink("ExRx Form & Mechanics", "https://www.google.com/search?q=$exrxEncoded")
        )
    }

    fun findGuide(exerciseName: String): ExerciseGuide {
        val key = exerciseName.trim().lowercase()

        // Exact & near-exact matches for the 5-Day Split
        val base = when {
            key.contains("bench press") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.BENCH_PRESS,
                primaryMuscles = listOf(MuscleArea.CHEST),
                secondaryMuscles = listOf(MuscleArea.FRONT_DELTS, MuscleArea.TRICEPS),
                steps = listOf(
                    "Lie flat on the bench with eyes under the bar, feet planted firmly on the floor.",
                    "Retract and depress your shoulder blades into the bench, creating a slight natural arch.",
                    "Grip the bar slightly wider than shoulder-width and unrack with straight arms.",
                    "Lower the bar with control (2–3 sec) to your mid-chest with elbows tucked ~45°.",
                    "Press the bar up powerfully until arms are locked out without losing shoulder position."
                ),
                formTips = "Inhale on the way down, brace your core, and exhale as you drive the bar up. Leave 1–2 reps in reserve.",
                restRecommendation = "2–3 min rest (Compound)"
            )

            key.contains("incline") && (key.contains("press") || key.contains("smith")) -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.INCLINE_PRESS,
                primaryMuscles = listOf(MuscleArea.UPPER_CHEST),
                secondaryMuscles = listOf(MuscleArea.FRONT_DELTS, MuscleArea.TRICEPS),
                steps = listOf(
                    "Set the bench to a 30°–45° incline and plant your feet flat on the floor.",
                    "Keep shoulder blades pinched together and upper back pressed into the pad.",
                    "Lower the dumbbells or bar slowly toward your upper chest / collarbone area.",
                    "Keep elbows angled slightly forward (~45° from torso) rather than flared straight out.",
                    "Press back up smoothly to full extension, squeezing the upper chest at the top."
                ),
                formTips = "Avoid bouncing at the bottom. Control the 2-second descent for maximum upper-chest tension.",
                restRecommendation = "2–3 min rest (Compound)"
            )

            key.contains("machine chest press") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.BENCH_PRESS,
                primaryMuscles = listOf(MuscleArea.CHEST),
                secondaryMuscles = listOf(MuscleArea.FRONT_DELTS, MuscleArea.TRICEPS),
                steps = listOf(
                    "Adjust the seat height so the handles align with your mid-chest.",
                    "Keep your back and shoulder blades pressed against the backrest.",
                    "Push the handles forward smoothly until arms are nearly extended (don't slam the stack).",
                    "Pause briefly with a chest squeeze, then return slowly with control."
                ),
                formTips = "Great for pushing close to failure safely. Keep shoulders down away from your ears.",
                restRecommendation = "2 min rest (Compound)"
            )

            key.contains("pec deck") || (key.contains("fly") && !key.contains("reverse")) -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.CHEST_FLY,
                primaryMuscles = listOf(MuscleArea.CHEST),
                secondaryMuscles = listOf(MuscleArea.FRONT_DELTS),
                steps = listOf(
                    "Adjust the seat so your arms are parallel to the floor when gripping the handles.",
                    "Keep a slight, fixed bend in your elbows and chest lifted tall.",
                    "Bring the handles together in a wide hugging arc until they nearly touch.",
                    "Hold the contraction for 1 second, then open slowly until you feel a deep chest stretch."
                ),
                formTips = "Think about bringing your elbows together rather than just your hands.",
                restRecommendation = "60–90 sec rest (Isolation)"
            )

            key.contains("chest-supported row") || key.contains("seated cable row") || key.contains("row") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.ROW,
                primaryMuscles = listOf(MuscleArea.UPPER_BACK, MuscleArea.LATS),
                secondaryMuscles = listOf(MuscleArea.REAR_DELTS, MuscleArea.BICEPS),
                steps = listOf(
                    "Set your chest against the pad (or sit tall with a neutral spine on cable row).",
                    "Start with arms extended and shoulder blades protracting slightly forward for a full stretch.",
                    "Pull the handles back by driving your elbows toward your hips, squeezing shoulder blades together.",
                    "Pause for 1 second at peak contraction, then extend arms slowly under control."
                ),
                formTips = "Do not jerk with your lower back. Lead with your elbows, not your wrists.",
                restRecommendation = "2–3 min rest (Compound)"
            )

            key.contains("pull-up") || key.contains("pullup") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.PULL_UP,
                primaryMuscles = listOf(MuscleArea.LATS),
                secondaryMuscles = listOf(MuscleArea.UPPER_BACK, MuscleArea.BICEPS, MuscleArea.FOREARMS),
                steps = listOf(
                    "Grip the bar slightly wider than shoulder-width with palms facing away.",
                    "Start from a controlled dead hang with shoulders engaged (depressed away from ears).",
                    "Pull your chest toward the bar by driving your elbows down toward your ribs.",
                    "Lower yourself slowly (2–3 sec) back to full arm extension."
                ),
                formTips = "Use the assisted machine or band if needed to stay in the 6–10 rep range with clean form.",
                restRecommendation = "2–3 min rest (Compound)"
            )

            key.contains("lat pulldown") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.PULL_DOWN,
                primaryMuscles = listOf(MuscleArea.LATS),
                secondaryMuscles = listOf(MuscleArea.UPPER_BACK, MuscleArea.BICEPS),
                steps = listOf(
                    "Secure your knees under the thigh pad and grip the bar (or single-arm handle).",
                    "Lean back very slightly (~10–15°) and keep your chest lifted.",
                    "Pull the bar/handle down toward your upper chest while driving elbows down and in.",
                    "Control the weight back up until your lats reach a full overhead stretch."
                ),
                formTips = "Avoid swinging your torso backward to yank the weight down.",
                restRecommendation = "90–120 sec rest"
            )

            key.contains("shoulder press") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.SHOULDER_PRESS,
                primaryMuscles = listOf(MuscleArea.FRONT_DELTS, MuscleArea.SIDE_DELTS),
                secondaryMuscles = listOf(MuscleArea.TRICEPS),
                steps = listOf(
                    "Sit upright with your back firmly supported against the bench pad.",
                    "Hold dumbbells or handles at ear/shoulder level with forearms vertical.",
                    "Press overhead until arms are nearly locked out without arching your lower back.",
                    "Lower slowly back to shoulder height with control."
                ),
                formTips = "Keep your core braced and elbows slightly in front of your torso.",
                restRecommendation = "2 min rest (Compound)"
            )

            key.contains("lateral raise") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.LATERAL_RAISE,
                primaryMuscles = listOf(MuscleArea.SIDE_DELTS),
                secondaryMuscles = listOf(MuscleArea.UPPER_BACK),
                steps = listOf(
                    "Stand tall holding dumbbells at your sides (or a low cable handle across your body).",
                    "Keep a slight bend in the elbows and raise your arms out to the sides.",
                    "Stop when arms are parallel to the floor, leading with your elbows/pinkies slightly up.",
                    "Lower slowly over 2 seconds, keeping tension on the side delts."
                ),
                formTips = "Avoid shrugging your traps or swinging your hips.",
                restRecommendation = "60–90 sec rest (Isolation)"
            )

            key.contains("reverse pec deck") || key.contains("rear delt") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.REVERSE_FLY,
                primaryMuscles = listOf(MuscleArea.REAR_DELTS),
                secondaryMuscles = listOf(MuscleArea.UPPER_BACK),
                steps = listOf(
                    "Sit facing the pec deck machine with your chest against the pad.",
                    "Grip the handles at shoulder height with palms facing down or inward.",
                    "Sweep your arms back in a wide arc using your rear shoulders.",
                    "Pause at the back without pinching traps too hard, then return slowly."
                ),
                formTips = "Use light-to-moderate weight and focus on sweeping outward, not pulling with your mid-back.",
                restRecommendation = "60–90 sec rest (Isolation)"
            )

            key.contains("curl") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.BICEP_CURL,
                primaryMuscles = listOf(MuscleArea.BICEPS),
                secondaryMuscles = listOf(MuscleArea.FOREARMS),
                steps = listOf(
                    "Stand or sit tall (on preacher or incline bench) with upper arms fixed at your sides.",
                    "Curl the bar or dumbbells upward by flexing at the elbow without swinging your shoulders.",
                    "Squeeze the biceps hard at the top for 1 second.",
                    "Lower slowly (2–3 sec) to a full stretch at the bottom."
                ),
                formTips = if (key.contains("hammer")) "Neutral (palms-in) grip also targets the brachialis & forearms." else "Keep elbows pinned in place throughout every rep.",
                restRecommendation = "60–90 sec rest (Isolation)"
            )

            key.contains("overhead") && key.contains("triceps") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.TRICEP_OVERHEAD,
                primaryMuscles = listOf(MuscleArea.TRICEPS),
                secondaryMuscles = emptyList(),
                steps = listOf(
                    "Face away from the cable stack, holding the rope overhead with elbows pointing forward.",
                    "Step forward into a staggered stance for stability and brace your core.",
                    "Extend your elbows to press the rope overhead until arms are straight.",
                    "Lower slowly behind your head until you feel a deep stretch in the triceps long head."
                ),
                formTips = "Keep your upper arms stationary; only your forearms should move.",
                restRecommendation = "60–90 sec rest (Isolation)"
            )

            key.contains("triceps") || key.contains("pushdown") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.TRICEP_PUSHDOWN,
                primaryMuscles = listOf(MuscleArea.TRICEPS),
                secondaryMuscles = emptyList(),
                steps = listOf(
                    "Stand facing the high pulley, grip the rope, and pin your elbows tightly to your ribs.",
                    "Push the rope downward until your arms are fully extended, spreading the rope slightly at the bottom.",
                    "Hold the squeeze for 1 second, then let your forearms rise slowly to ~90°."
                ),
                formTips = "Don't let your elbows drift forward or flare out.",
                restRecommendation = "60–90 sec rest (Isolation)"
            )

            key.contains("bulgarian") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.SQUAT,
                primaryMuscles = listOf(MuscleArea.QUADS, MuscleArea.GLUTES),
                secondaryMuscles = listOf(MuscleArea.HAMSTRINGS, MuscleArea.ABS),
                steps = listOf(
                    "Stand 2–3 feet in front of a bench and place the top of your rear foot on it.",
                    "Keep your torso slightly leaned forward (for glutes) or upright (for quads).",
                    "Lower your back knee toward the floor until your front thigh is parallel or below.",
                    "Drive through your front heel/midfoot to stand back up."
                ),
                formTips = "Complete 10 reps on one leg, rest briefly, then switch legs.",
                restRecommendation = "90–120 sec rest"
            )

            key.contains("hack squat") || key.contains("barbell squat") || key.contains("squat") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.SQUAT,
                primaryMuscles = listOf(MuscleArea.QUADS, MuscleArea.GLUTES),
                secondaryMuscles = listOf(MuscleArea.LOWER_BACK, MuscleArea.ABS),
                steps = listOf(
                    "Set feet shoulder-width apart with toes slightly turned out.",
                    "Take a deep breath into your belly, brace your core, and keep your chest proud.",
                    "Bend at the knees and hips together, descending until thighs are at least parallel.",
                    "Push evenly through the whole foot to drive back up to standing."
                ),
                formTips = "Keep knees tracking in line with your toes and control the descent.",
                restRecommendation = "2–3 min rest (Compound)"
            )

            key.contains("romanian deadlift") || key.contains("rdl") || key.contains("deadlift") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.DEADLIFT_HINGE,
                primaryMuscles = listOf(MuscleArea.HAMSTRINGS, MuscleArea.GLUTES),
                secondaryMuscles = listOf(MuscleArea.LOWER_BACK, MuscleArea.FOREARMS),
                steps = listOf(
                    "Hold the barbell at hip level with a slight, soft bend in your knees.",
                    "Keep your spine flat and push your hips straight backward (hip hinge).",
                    "Lower the bar close to your thighs/shins until you feel a strong hamstring stretch (mid-shin).",
                    "Drive your hips forward to stand tall and squeeze glutes at the top."
                ),
                formTips = "Never round your lower back; stop descending when your hips stop moving back.",
                restRecommendation = "2–3 min rest (Compound)"
            )

            key.contains("leg press") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.LEG_PRESS,
                primaryMuscles = listOf(MuscleArea.QUADS, MuscleArea.GLUTES),
                secondaryMuscles = listOf(MuscleArea.HAMSTRINGS),
                steps = listOf(
                    "Place feet shoulder-width apart in the middle of the sled and grip the side handles.",
                    "Release the safety catches and lower the sled slowly toward your chest.",
                    "Go as deep as possible without your lower back lifting off the seat pad.",
                    "Press back up to near-lockout without snapping your knees."
                ),
                formTips = "Keep your tailbone glued to the pad at the bottom.",
                restRecommendation = "2 min rest (Compound)"
            )

            key.contains("leg curl") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.LEG_CURL,
                primaryMuscles = listOf(MuscleArea.HAMSTRINGS),
                secondaryMuscles = listOf(MuscleArea.CALVES),
                steps = listOf(
                    "Align your knees with the machine's pivot point and lock the lap pad snugly.",
                    "Curl your heels down and back under the seat as far as possible.",
                    "Pause at peak contraction, then return slowly (2–3 sec) to full leg extension."
                ),
                formTips = "Point toes slightly toward you for extra calf/hamstring stability.",
                restRecommendation = "60–90 sec rest (Isolation)"
            )

            key.contains("leg extension") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.LEG_EXTENSION,
                primaryMuscles = listOf(MuscleArea.QUADS),
                secondaryMuscles = emptyList(),
                steps = listOf(
                    "Align your knees with the machine pivot and set the ankle pad just above your feet.",
                    "Extend your legs smoothly until knees are straight and quads are fully squeezed.",
                    "Hold for 1 second at the top, then lower slowly with control."
                ),
                formTips = "Pull yourself down into the seat using the side handles so your hips don't lift.",
                restRecommendation = "60–90 sec rest (Isolation)"
            )

            key.contains("calf raise") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.CALF_RAISE,
                primaryMuscles = listOf(MuscleArea.CALVES),
                secondaryMuscles = emptyList(),
                steps = listOf(
                    "Place the balls of your feet on the platform edge with heels hanging off.",
                    "Lower your heels all the way down and pause 1–2 seconds for a full stretch.",
                    "Drive up onto your toes as high as possible and squeeze the calves at the top."
                ),
                formTips = "Avoid bouncing at the bottom; the pause at the stretch makes calves grow.",
                restRecommendation = "60–90 sec rest (Isolation)"
            )

            key.contains("hanging knee raise") || key.contains("knee raise") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.HANGING_KNEE_RAISE,
                primaryMuscles = listOf(MuscleArea.ABS),
                secondaryMuscles = listOf(MuscleArea.FOREARMS),
                steps = listOf(
                    "Hang from a pull-up bar with straight arms and engaged shoulders.",
                    "Curl your knees up toward your chest by tilting your pelvis upward (not just swinging legs).",
                    "Lower slowly without swinging back and forth."
                ),
                formTips = "Exhale as you curl your knees up to maximize lower-ab contraction.",
                restRecommendation = "60–90 sec rest"
            )

            key.contains("cable crunch") || key.contains("crunch") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.CABLE_CRUNCH,
                primaryMuscles = listOf(MuscleArea.ABS),
                secondaryMuscles = emptyList(),
                steps = listOf(
                    "Kneel in front of a high cable with the rope held beside your temples/ears.",
                    "Keep your hips stationary and flex your spine downward, bringing ribs toward pelvis.",
                    "Squeeze your abs hard at the bottom, then return slowly with control."
                ),
                formTips = "Don't sit back onto your heels; keep hips locked and curl your spine.",
                restRecommendation = "60–90 sec rest"
            )

            key.contains("plank") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.PLANK,
                primaryMuscles = listOf(MuscleArea.ABS),
                secondaryMuscles = listOf(MuscleArea.FRONT_DELTS, MuscleArea.GLUTES, MuscleArea.LOWER_BACK),
                steps = listOf(
                    "Place forearms on the floor with elbows directly under your shoulders.",
                    "Extend legs back and form a straight line from head to heels.",
                    "Squeeze glutes and brace your abs hard (imagine pulling elbows toward toes).",
                    "Hold steady for 40–60 seconds while breathing steadily."
                ),
                formTips = "Do not let your hips sag or pike up too high.",
                restRecommendation = "60 sec rest"
            )

            key.contains("walk") || key.contains("run") || key.contains("jog") || key.contains("cardio") -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.WALK_RUN,
                primaryMuscles = listOf(MuscleArea.CARDIO, MuscleArea.QUADS, MuscleArea.CALVES),
                secondaryMuscles = listOf(MuscleArea.HAMSTRINGS, MuscleArea.GLUTES, MuscleArea.ABS),
                steps = listOf(
                    "Keep an upright posture with relaxed shoulders and eyes looking forward.",
                    "Swing arms naturally at ~90° and land softly on your midfoot.",
                    "Maintain a steady, conversational pace for recovery walks (20–30 min) or target pace for runs."
                ),
                formTips = "Use the '+ Walk / Run' logger on Today's Notebook to track distance, duration, incline, and pace.",
                restRecommendation = "Active Recovery / Cardio"
            )

            else -> ExerciseGuide(
                title = exerciseName,
                movementPattern = MovementPattern.STRETCH_MOBILITY,
                primaryMuscles = listOf(MuscleArea.UPPER_BACK, MuscleArea.HAMSTRINGS),
                secondaryMuscles = listOf(MuscleArea.CHEST, MuscleArea.GLUTES, MuscleArea.CALVES),
                steps = listOf(
                    "Move slowly through comfortable ranges of motion for hips, shoulders, and thoracic spine.",
                    "Hold gentle static stretches for 20–30 seconds per side while breathing deeply.",
                    "Focus on releasing tightness without forcing painful positions."
                ),
                formTips = "Ideal on Wednesday Recovery and Sunday Rest to support muscle recovery.",
                restRecommendation = "15–20 min flow"
            )
        }
        return base.copy(links = buildDefaultLinks(exerciseName, base.primaryMuscles.firstOrNull()))
    }
}
