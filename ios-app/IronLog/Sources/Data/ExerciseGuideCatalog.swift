import Foundation

enum MuscleArea: String, CaseIterable, Sendable {
    case chest = "Chest (Pecs)"
    case upperChest = "Upper Chest"
    case frontDelts = "Front Shoulders"
    case sideDelts = "Side Shoulders"
    case rearDelts = "Rear Shoulders"
    case lats = "Lats (Back Width)"
    case upperBack = "Mid & Upper Back"
    case lowerBack = "Lower Back"
    case biceps = "Biceps"
    case forearms = "Forearms"
    case triceps = "Triceps"
    case abs = "Abs & Core"
    case quads = "Quads"
    case hamstrings = "Hamstrings"
    case glutes = "Glutes"
    case calves = "Calves"
    case cardio = "Cardio & Heart"
}

enum MovementPattern: String, Sendable {
    case benchPress, inclinePress, chestFly
    case row, pullDown, pullUp
    case shoulderPress, lateralRaise, reverseFly
    case bicepCurl, tricepPushdown, tricepOverhead
    case squat, deadliftHinge, legPress, legCurl, legExtension, calfRaise
    case hangingKneeRaise, cableCrunch, plank
    case walkRun, stretchMobility
}

struct ExerciseGuide: Sendable {
    let title: String
    let movementPattern: MovementPattern
    let primaryMuscles: [MuscleArea]
    let secondaryMuscles: [MuscleArea]
    let steps: [String]
    let formTips: String
    let restRecommendation: String
}

enum ExerciseGuideCatalog {
    static func findGuide(for exerciseName: String) -> ExerciseGuide {
        let key = exerciseName.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()

        if key.contains("bench press") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .benchPress,
                primaryMuscles: [.chest],
                secondaryMuscles: [.frontDelts, .triceps],
                steps: [
                    "Lie flat on the bench with eyes under the bar, feet planted firmly on the floor.",
                    "Retract and depress your shoulder blades into the bench, creating a slight natural arch.",
                    "Grip the bar slightly wider than shoulder-width and unrack with straight arms.",
                    "Lower the bar with control (2–3 sec) to your mid-chest with elbows tucked ~45°.",
                    "Press the bar up powerfully until arms are locked out without losing shoulder position."
                ],
                formTips: "Inhale on the way down, brace your core, and exhale as you drive the bar up. Leave 1–2 reps in reserve.",
                restRecommendation: "2–3 min rest (Compound)"
            )
        }
        if key.contains("incline") && (key.contains("press") || key.contains("smith")) {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .inclinePress,
                primaryMuscles: [.upperChest],
                secondaryMuscles: [.frontDelts, .triceps],
                steps: [
                    "Set the bench to a 30°–45° incline and plant your feet flat on the floor.",
                    "Keep shoulder blades pinched together and upper back pressed into the pad.",
                    "Lower the dumbbells or bar slowly toward your upper chest / collarbone area.",
                    "Keep elbows angled slightly forward (~45° from torso) rather than flared straight out.",
                    "Press back up smoothly to full extension, squeezing the upper chest at the top."
                ],
                formTips: "Avoid bouncing at the bottom. Control the 2-second descent for maximum upper-chest tension.",
                restRecommendation: "2–3 min rest (Compound)"
            )
        }
        if key.contains("machine chest press") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .benchPress,
                primaryMuscles: [.chest],
                secondaryMuscles: [.frontDelts, .triceps],
                steps: [
                    "Adjust the seat height so the handles align with your mid-chest.",
                    "Keep your back and shoulder blades pressed against the backrest.",
                    "Push the handles forward smoothly until arms are nearly extended.",
                    "Pause briefly with a chest squeeze, then return slowly with control."
                ],
                formTips: "Great for pushing close to failure safely. Keep shoulders down away from your ears.",
                restRecommendation: "2 min rest (Compound)"
            )
        }
        if key.contains("pec deck") || (key.contains("fly") && !key.contains("reverse")) {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .chestFly,
                primaryMuscles: [.chest],
                secondaryMuscles: [.frontDelts],
                steps: [
                    "Adjust the seat so your arms are parallel to the floor when gripping the handles.",
                    "Keep a slight, fixed bend in your elbows and chest lifted tall.",
                    "Bring the handles together in a wide hugging arc until they nearly touch.",
                    "Hold the contraction for 1 second, then open slowly until you feel a deep chest stretch."
                ],
                formTips: "Think about bringing your elbows together rather than just your hands.",
                restRecommendation: "60–90 sec rest (Isolation)"
            )
        }
        if key.contains("row") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .row,
                primaryMuscles: [.upperBack, .lats],
                secondaryMuscles: [.rearDelts, .biceps],
                steps: [
                    "Set your chest against the pad (or sit tall with a neutral spine on cable row).",
                    "Start with arms extended and shoulder blades protracting slightly forward for a full stretch.",
                    "Pull the handles back by driving your elbows toward your hips, squeezing shoulder blades together.",
                    "Pause for 1 second at peak contraction, then extend arms slowly under control."
                ],
                formTips: "Do not jerk with your lower back. Lead with your elbows, not your wrists.",
                restRecommendation: "2–3 min rest (Compound)"
            )
        }
        if key.contains("pull-up") || key.contains("pullup") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .pullUp,
                primaryMuscles: [.lats],
                secondaryMuscles: [.upperBack, .biceps, .forearms],
                steps: [
                    "Grip the bar slightly wider than shoulder-width with palms facing away.",
                    "Start from a controlled dead hang with shoulders engaged (depressed away from ears).",
                    "Pull your chest toward the bar by driving your elbows down toward your ribs.",
                    "Lower yourself slowly (2–3 sec) back to full arm extension."
                ],
                formTips: "Use the assisted machine or band if needed to stay in the 6–10 rep range with clean form.",
                restRecommendation: "2–3 min rest (Compound)"
            )
        }
        if key.contains("lat pulldown") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .pullDown,
                primaryMuscles: [.lats],
                secondaryMuscles: [.upperBack, .biceps],
                steps: [
                    "Secure your knees under the thigh pad and grip the bar (or single-arm handle).",
                    "Lean back very slightly (~10–15°) and keep your chest lifted.",
                    "Pull the bar/handle down toward your upper chest while driving elbows down and in.",
                    "Control the weight back up until your lats reach a full overhead stretch."
                ],
                formTips: "Avoid swinging your torso backward to yank the weight down.",
                restRecommendation: "90–120 sec rest"
            )
        }
        if key.contains("shoulder press") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .shoulderPress,
                primaryMuscles: [.frontDelts, .sideDelts],
                secondaryMuscles: [.triceps],
                steps: [
                    "Sit upright with your back firmly supported against the bench pad.",
                    "Hold dumbbells or handles at ear/shoulder level with forearms vertical.",
                    "Press overhead until arms are nearly locked out without arching your lower back.",
                    "Lower slowly back to shoulder height with control."
                ],
                formTips: "Keep your core braced and elbows slightly in front of your torso.",
                restRecommendation: "2 min rest (Compound)"
            )
        }
        if key.contains("lateral raise") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .lateralRaise,
                primaryMuscles: [.sideDelts],
                secondaryMuscles: [.upperBack],
                steps: [
                    "Stand tall holding dumbbells at your sides (or a low cable handle across your body).",
                    "Keep a slight bend in the elbows and raise your arms out to the sides.",
                    "Stop when arms are parallel to the floor, leading with your elbows/pinkies slightly up.",
                    "Lower slowly over 2 seconds, keeping tension on the side delts."
                ],
                formTips: "Avoid shrugging your traps or swinging your hips.",
                restRecommendation: "60–90 sec rest (Isolation)"
            )
        }
        if key.contains("reverse pec deck") || key.contains("rear delt") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .reverseFly,
                primaryMuscles: [.rearDelts],
                secondaryMuscles: [.upperBack],
                steps: [
                    "Sit facing the pec deck machine with your chest against the pad.",
                    "Grip the handles at shoulder height with palms facing down or inward.",
                    "Sweep your arms back in a wide arc using your rear shoulders.",
                    "Pause at the back without pinching traps too hard, then return slowly."
                ],
                formTips: "Use light-to-moderate weight and focus on sweeping outward, not pulling with your mid-back.",
                restRecommendation: "60–90 sec rest (Isolation)"
            )
        }
        if key.contains("curl") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .bicepCurl,
                primaryMuscles: [.biceps],
                secondaryMuscles: [.forearms],
                steps: [
                    "Stand or sit tall (on preacher or incline bench) with upper arms fixed at your sides.",
                    "Curl the bar or dumbbells upward by flexing at the elbow without swinging your shoulders.",
                    "Squeeze the biceps hard at the top for 1 second.",
                    "Lower slowly (2–3 sec) to a full stretch at the bottom."
                ],
                formTips: key.contains("hammer")
                    ? "Neutral (palms-in) grip also targets the brachialis & forearms."
                    : "Keep elbows pinned in place throughout every rep.",
                restRecommendation: "60–90 sec rest (Isolation)"
            )
        }
        if key.contains("overhead") && key.contains("triceps") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .tricepOverhead,
                primaryMuscles: [.triceps],
                secondaryMuscles: [],
                steps: [
                    "Face away from the cable stack, holding the rope overhead with elbows pointing forward.",
                    "Step forward into a staggered stance for stability and brace your core.",
                    "Extend your elbows to press the rope overhead until arms are straight.",
                    "Lower slowly behind your head until you feel a deep stretch in the triceps long head."
                ],
                formTips: "Keep your upper arms stationary; only your forearms should move.",
                restRecommendation: "60–90 sec rest (Isolation)"
            )
        }
        if key.contains("triceps") || key.contains("pushdown") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .tricepPushdown,
                primaryMuscles: [.triceps],
                secondaryMuscles: [],
                steps: [
                    "Stand facing the high pulley, grip the rope, and pin your elbows tightly to your ribs.",
                    "Push the rope downward until your arms are fully extended, spreading the rope slightly at the bottom.",
                    "Hold the squeeze for 1 second, then let your forearms rise slowly to ~90°."
                ],
                formTips: "Don't let your elbows drift forward or flare out.",
                restRecommendation: "60–90 sec rest (Isolation)"
            )
        }
        if key.contains("bulgarian") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .squat,
                primaryMuscles: [.quads, .glutes],
                secondaryMuscles: [.hamstrings, .abs],
                steps: [
                    "Stand 2–3 feet in front of a bench and place the top of your rear foot on it.",
                    "Keep your torso slightly leaned forward (for glutes) or upright (for quads).",
                    "Lower your back knee toward the floor until your front thigh is parallel or below.",
                    "Drive through your front heel/midfoot to stand back up."
                ],
                formTips: "Complete 10 reps on one leg, rest briefly, then switch legs.",
                restRecommendation: "90–120 sec rest"
            )
        }
        if key.contains("squat") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .squat,
                primaryMuscles: [.quads, .glutes],
                secondaryMuscles: [.lowerBack, .abs],
                steps: [
                    "Set feet shoulder-width apart with toes slightly turned out.",
                    "Take a deep breath into your belly, brace your core, and keep your chest proud.",
                    "Bend at the knees and hips together, descending until thighs are at least parallel.",
                    "Push evenly through the whole foot to drive back up to standing."
                ],
                formTips: "Keep knees tracking in line with your toes and control the descent.",
                restRecommendation: "2–3 min rest (Compound)"
            )
        }
        if key.contains("deadlift") || key.contains("rdl") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .deadliftHinge,
                primaryMuscles: [.hamstrings, .glutes],
                secondaryMuscles: [.lowerBack, .forearms],
                steps: [
                    "Hold the barbell at hip level with a slight, soft bend in your knees.",
                    "Keep your spine flat and push your hips straight backward (hip hinge).",
                    "Lower the bar close to your thighs/shins until you feel a strong hamstring stretch (mid-shin).",
                    "Drive your hips forward to stand tall and squeeze glutes at the top."
                ],
                formTips: "Never round your lower back; stop descending when your hips stop moving back.",
                restRecommendation: "2–3 min rest (Compound)"
            )
        }
        if key.contains("leg press") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .legPress,
                primaryMuscles: [.quads, .glutes],
                secondaryMuscles: [.hamstrings],
                steps: [
                    "Place feet shoulder-width apart in the middle of the sled and grip the side handles.",
                    "Release the safety catches and lower the sled slowly toward your chest.",
                    "Go as deep as possible without your lower back lifting off the seat pad.",
                    "Press back up to near-lockout without snapping your knees."
                ],
                formTips: "Keep your tailbone glued to the pad at the bottom.",
                restRecommendation: "2 min rest (Compound)"
            )
        }
        if key.contains("leg curl") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .legCurl,
                primaryMuscles: [.hamstrings],
                secondaryMuscles: [.calves],
                steps: [
                    "Align your knees with the machine's pivot point and lock the lap pad snugly.",
                    "Curl your heels down and back under the seat as far as possible.",
                    "Pause at peak contraction, then return slowly (2–3 sec) to full leg extension."
                ],
                formTips: "Point toes slightly toward you for extra calf/hamstring stability.",
                restRecommendation: "60–90 sec rest (Isolation)"
            )
        }
        if key.contains("leg extension") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .legExtension,
                primaryMuscles: [.quads],
                secondaryMuscles: [],
                steps: [
                    "Align your knees with the machine pivot and set the ankle pad just above your feet.",
                    "Extend your legs smoothly until knees are straight and quads are fully squeezed.",
                    "Hold for 1 second at the top, then lower slowly with control."
                ],
                formTips: "Pull yourself down into the seat using the side handles so your hips don't lift.",
                restRecommendation: "60–90 sec rest (Isolation)"
            )
        }
        if key.contains("calf") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .calfRaise,
                primaryMuscles: [.calves],
                secondaryMuscles: [],
                steps: [
                    "Place the balls of your feet on the platform edge with heels hanging off.",
                    "Lower your heels all the way down and pause 1–2 seconds for a full stretch.",
                    "Drive up onto your toes as high as possible and squeeze the calves at the top."
                ],
                formTips: "Avoid bouncing at the bottom; the pause at the stretch makes calves grow.",
                restRecommendation: "60–90 sec rest (Isolation)"
            )
        }
        if key.contains("knee raise") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .hangingKneeRaise,
                primaryMuscles: [.abs],
                secondaryMuscles: [.forearms],
                steps: [
                    "Hang from a pull-up bar with straight arms and engaged shoulders.",
                    "Curl your knees up toward your chest by tilting your pelvis upward (not just swinging legs).",
                    "Lower slowly without swinging back and forth."
                ],
                formTips: "Exhale as you curl your knees up to maximize lower-ab contraction.",
                restRecommendation: "60–90 sec rest"
            )
        }
        if key.contains("crunch") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .cableCrunch,
                primaryMuscles: [.abs],
                secondaryMuscles: [],
                steps: [
                    "Kneel in front of a high cable with the rope held beside your temples/ears.",
                    "Keep your hips stationary and flex your spine downward, bringing ribs toward pelvis.",
                    "Squeeze your abs hard at the bottom, then return slowly with control."
                ],
                formTips: "Don't sit back onto your heels; keep hips locked and curl your spine.",
                restRecommendation: "60–90 sec rest"
            )
        }
        if key.contains("plank") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .plank,
                primaryMuscles: [.abs],
                secondaryMuscles: [.frontDelts, .glutes, .lowerBack],
                steps: [
                    "Place forearms on the floor with elbows directly under your shoulders.",
                    "Extend legs back and form a straight line from head to heels.",
                    "Squeeze glutes and brace your abs hard (imagine pulling elbows toward toes).",
                    "Hold steady for 40–60 seconds while breathing steadily."
                ],
                formTips: "Do not let your hips sag or pike up too high.",
                restRecommendation: "60 sec rest"
            )
        }
        if key.contains("walk") || key.contains("run") || key.contains("jog") || key.contains("treadmill") || key.contains("outdoor") || key.contains("cardio") {
            return ExerciseGuide(
                title: exerciseName,
                movementPattern: .walkRun,
                primaryMuscles: [.cardio, .quads, .calves],
                secondaryMuscles: [.hamstrings, .glutes, .abs],
                steps: [
                    "Keep an upright posture with relaxed shoulders and eyes looking forward.",
                    "Swing arms naturally at ~90° and land softly on your midfoot.",
                    "Maintain a steady, conversational pace for recovery walks (20–30 min) or target pace for runs."
                ],
                formTips: "Use the Walk/Run logger on Today's Notebook to track distance, duration, incline, and pace.",
                restRecommendation: "Active Recovery / Cardio"
            )
        }

        return ExerciseGuide(
            title: exerciseName,
            movementPattern: .stretchMobility,
            primaryMuscles: [.upperBack, .hamstrings],
            secondaryMuscles: [.chest, .glutes, .calves],
            steps: [
                "Move slowly through comfortable ranges of motion for hips, shoulders, and thoracic spine.",
                "Hold gentle static stretches for 20–30 seconds per side while breathing deeply.",
                "Focus on releasing tightness without forcing painful positions."
            ],
            formTips: "Ideal on Wednesday Recovery and Sunday Rest to support muscle recovery.",
            restRecommendation: "15–20 min flow"
        )
    }
}
