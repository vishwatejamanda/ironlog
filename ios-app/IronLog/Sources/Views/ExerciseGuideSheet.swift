import SwiftData
import SwiftUI

struct ExerciseGuideSheet: View {
    let exerciseName: String
    @Bindable var vm: IronLogViewModel
    @Environment(\.dismiss) private var dismiss
    @Environment(\.modelContext) private var modelContext
    @Environment(\.openURL) private var openURL
    @Query private var links: [ExerciseLink]

    @State private var urlDraft = ""
    @State private var labelDraft = "My Form Video"
    @State private var showLinkEditor = false

    private var guide: ExerciseGuide {
        ExerciseGuideCatalog.findGuide(for: exerciseName)
    }

    private var savedLink: ExerciseLink? {
        let key = exerciseName.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        return links.first { $0.exerciseKey == key }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    HStack(spacing: 6) {
                        Image(systemName: "timer")
                        Text(guide.restRecommendation)
                            .font(.caption.monospaced())
                    }
                    .foregroundStyle(IronLogTheme.accentSteel)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 6)
                    .background(IronLogTheme.accentSteel.opacity(0.14))
                    .clipShape(RoundedRectangle(cornerRadius: 8))

                    // 1. Live Movement Animation
                    VStack(alignment: .leading, spacing: 8) {
                        HStack {
                            Text("MOVEMENT ANIMATION")
                                .font(.caption.monospaced())
                                .foregroundStyle(IronLogTheme.textSecondary)
                            Spacer()
                            Text("LIVE DEMO")
                                .font(.caption.monospaced())
                                .foregroundStyle(IronLogTheme.accentPrimary)
                        }
                        ExerciseAnimationCanvas(pattern: guide.movementPattern)
                            .frame(height: 190)
                    }
                    .ironCard(background: IronLogTheme.bgBlack)

                    // 2. Muscle Areas Affected
                    VStack(alignment: .leading, spacing: 10) {
                        HStack {
                            Text("MUSCLE AREAS AFFECTED")
                                .font(.caption.monospaced())
                                .foregroundStyle(IronLogTheme.accentPrimary)
                            Spacer()
                            HStack(spacing: 10) {
                                legendDot(color: IronLogTheme.accentPrimary, label: "Primary")
                                legendDot(color: IronLogTheme.accentOchre, label: "Secondary")
                            }
                        }

                        MuscleMapCanvas(primary: guide.primaryMuscles, secondary: guide.secondaryMuscles)
                            .frame(height: 185)

                        FlowLayout(spacing: 6) {
                            ForEach(guide.primaryMuscles, id: \.self) { m in
                                Text("Primary: \(m.rawValue)")
                                    .font(.caption.monospaced())
                                    .foregroundStyle(IronLogTheme.accentPrimary)
                                    .padding(.horizontal, 9)
                                    .padding(.vertical, 5)
                                    .background(IronLogTheme.accentPrimary.opacity(0.16))
                                    .clipShape(RoundedRectangle(cornerRadius: 8))
                            }
                            ForEach(guide.secondaryMuscles, id: \.self) { m in
                                Text("Secondary: \(m.rawValue)")
                                    .font(.caption.monospaced())
                                    .foregroundStyle(IronLogTheme.accentOchre)
                                    .padding(.horizontal, 9)
                                    .padding(.vertical, 5)
                                    .background(IronLogTheme.accentOchre.opacity(0.16))
                                    .clipShape(RoundedRectangle(cornerRadius: 8))
                            }
                        }
                    }
                    .ironCard(background: IronLogTheme.surfaceElevated)

                    // 3. How To Do It
                    VStack(alignment: .leading, spacing: 10) {
                        Label("HOW TO DO THIS WORKOUT", systemImage: "dumbbell")
                            .font(.caption.monospaced())
                            .foregroundStyle(IronLogTheme.accentPrimary)

                        ForEach(Array(guide.steps.enumerated()), id: \.offset) { idx, step in
                            HStack(alignment: .top, spacing: 10) {
                                Text("\(idx + 1)")
                                    .font(.caption.bold().monospaced())
                                    .foregroundStyle(IronLogTheme.accentPrimary)
                                    .frame(width: 22, height: 22)
                                    .background(IronLogTheme.accentPrimary.opacity(0.18))
                                    .clipShape(Circle())
                                Text(step)
                                    .font(.subheadline)
                                    .foregroundStyle(IronLogTheme.textPrimary)
                            }
                        }
                    }
                    .ironCard(background: IronLogTheme.surfaceElevated)

                    // 4. Pro Form Tip
                    VStack(alignment: .leading, spacing: 4) {
                        Text("PRO FORM TIP")
                            .font(.caption.monospaced())
                            .foregroundStyle(IronLogTheme.accentOchre)
                        Text(guide.formTips)
                            .font(.subheadline)
                            .foregroundStyle(IronLogTheme.textPrimary)
                    }
                    .ironCard(
                        background: IronLogTheme.accentOchre.opacity(0.10),
                        borderColor: IronLogTheme.accentOchre.opacity(0.35)
                    )

                    // 5. Custom Video / Guide Link
                    VStack(alignment: .leading, spacing: 8) {
                        HStack {
                            Text("CUSTOM VIDEO / REFERENCE LINK")
                                .font(.caption.monospaced())
                                .foregroundStyle(IronLogTheme.accentSteel)
                            Spacer()
                            Button(savedLink == nil ? "Add Link" : "Edit") {
                                urlDraft = savedLink?.customUrl ?? ""
                                labelDraft = savedLink?.label ?? "My Form Video"
                                showLinkEditor.toggle()
                            }
                            .font(.caption.bold())
                            .foregroundStyle(IronLogTheme.accentPrimary)
                        }

                        if let savedLink {
                            HStack {
                                Button {
                                    if let url = URL(string: savedLink.customUrl) { openURL(url) }
                                } label: {
                                    Label(savedLink.label, systemImage: "arrow.up.right.square")
                                        .font(.subheadline.bold())
                                        .foregroundStyle(IronLogTheme.accentSteel)
                                }
                                Spacer()
                                Button {
                                    vm.deleteCustomLink(exerciseName: exerciseName, context: modelContext)
                                } label: {
                                    Image(systemName: "trash")
                                        .foregroundStyle(IronLogTheme.dangerRed)
                                }
                            }
                        }

                        if showLinkEditor {
                            TextField("https://youtube.com/...", text: $urlDraft)
                                .textInputAutocapitalization(.never)
                                .keyboardType(.URL)
                                .padding(10)
                                .background(IronLogTheme.bgBlack)
                                .clipShape(RoundedRectangle(cornerRadius: 8))
                            TextField("Label (e.g. Jeff Nippard Bench)", text: $labelDraft)
                                .padding(10)
                                .background(IronLogTheme.bgBlack)
                                .clipShape(RoundedRectangle(cornerRadius: 8))
                            Button("Save Link") {
                                vm.saveCustomLink(exerciseName: exerciseName, rawUrl: urlDraft, label: labelDraft, context: modelContext)
                                showLinkEditor = false
                            }
                            .buttonStyle(.borderedProminent)
                            .tint(IronLogTheme.accentPrimary)
                        }
                    }
                    .ironCard(background: IronLogTheme.surfaceElevated)
                }
                .padding(16)
            }
            .background(IronLogTheme.bgBlack)
            .navigationTitle(exerciseName)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Done") { dismiss() }
                        .foregroundStyle(IronLogTheme.accentPrimary)
                }
            }
        }
    }

    private func legendDot(color: Color, label: String) -> some View {
        HStack(spacing: 4) {
            Circle().fill(color).frame(width: 8, height: 8)
            Text(label).font(.caption2).foregroundStyle(IronLogTheme.textSecondary)
        }
    }
}

struct ExerciseAnimationCanvas: View {
    let pattern: MovementPattern

    var body: some View {
        TimelineView(.animation) { timeline in
            let time = timeline.date.timeIntervalSinceReferenceDate
            let period = pattern == .walkRun ? 0.9 : 2.2
            let t = time / period
            let phase = pattern == .walkRun
                ? t.truncatingRemainder(dividingBy: 1.0)
                : (0.5 - 0.5 * cos(t * .pi * 2.0))

            Canvas { ctx, size in
                let w = size.width
                let h = size.height
                let floorY = h * 0.85
                let cx = w * 0.5

                func line(_ p1: CGPoint, _ p2: CGPoint, _ color: Color, _ width: CGFloat) {
                    var path = Path()
                    path.move(to: p1)
                    path.addLine(to: p2)
                    ctx.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
                }

                func circle(_ center: CGPoint, _ r: CGFloat, _ color: Color, strokeOnly: Bool = false) {
                    let rect = CGRect(x: center.x - r, y: center.y - r, width: r * 2, height: r * 2)
                    let path = Path(ellipseIn: rect)
                    if strokeOnly {
                        ctx.stroke(path, with: .color(color), lineWidth: 3)
                    } else {
                        ctx.fill(path, with: .color(color))
                    }
                }

                line(CGPoint(x: w * 0.08, y: floorY), CGPoint(x: w * 0.92, y: floorY), IronLogTheme.borderSubtle, 2)

                let bodyCol = IronLogTheme.textPrimary
                let actCol = IronLogTheme.accentPrimary
                let eqCol = IronLogTheme.accentSteel

                switch pattern {
                case .benchPress, .inclinePress:
                    let inc = pattern == .inclinePress
                    let by = h * 0.66
                    if inc {
                        line(CGPoint(x: cx - 75, y: by), CGPoint(x: cx + 30, y: by - 40), eqCol.opacity(0.6), 7)
                        line(CGPoint(x: cx - 75, y: by), CGPoint(x: cx - 75, y: floorY), eqCol.opacity(0.6), 4)
                    } else {
                        line(CGPoint(x: cx - 80, y: by), CGPoint(x: cx + 80, y: by), eqCol.opacity(0.6), 7)
                        line(CGPoint(x: cx - 55, y: by), CGPoint(x: cx - 55, y: floorY), eqCol.opacity(0.6), 4)
                        line(CGPoint(x: cx + 55, y: by), CGPoint(x: cx + 55, y: floorY), eqCol.opacity(0.6), 4)
                    }
                    let shoulder = inc ? CGPoint(x: cx + 18, y: by - 42) : CGPoint(x: cx + 38, y: by - 10)
                    let hip = CGPoint(x: cx - 48, y: by - 10)
                    let head = inc ? CGPoint(x: cx + 36, y: by - 60) : CGPoint(x: cx + 60, y: by - 14)
                    line(hip, shoulder, bodyCol, 9)
                    circle(head, 12, bodyCol)
                    line(hip, CGPoint(x: cx - 76, y: by + 10), bodyCol, 7)
                    line(CGPoint(x: cx - 76, y: by + 10), CGPoint(x: cx - 76, y: floorY), bodyCol, 7)
                    let barY = shoulder.y - 20 - phase * 58
                    let hand = CGPoint(x: shoulder.x - 4, y: barY)
                    let elbow = CGPoint(x: shoulder.x - 20 + phase * 14, y: (shoulder.y + barY) * 0.5 + 8)
                    line(shoulder, elbow, actCol, 7)
                    line(elbow, hand, actCol, 7)
                    circle(hand, 13, eqCol, strokeOnly: true)

                case .chestFly, .reverseFly:
                    let cy = h * 0.45
                    let sp = pattern == .chestFly ? (1.0 - phase) : phase
                    circle(CGPoint(x: cx, y: cy - 34), 12, bodyCol)
                    line(CGPoint(x: cx, y: cy - 18), CGPoint(x: cx, y: cy + 38), bodyCol, 10)
                    let ax = 18 + sp * 74
                    let ay = cy - 8 + sp * 10
                    line(CGPoint(x: cx - 10, y: cy - 12), CGPoint(x: cx - ax, y: ay), actCol, 7)
                    line(CGPoint(x: cx + 10, y: cy - 12), CGPoint(x: cx + ax, y: ay), actCol, 7)
                    circle(CGPoint(x: cx - ax, y: ay), 7, eqCol)
                    circle(CGPoint(x: cx + ax, y: ay), 7, eqCol)

                case .row:
                    let hip = CGPoint(x: cx - 30, y: h * 0.62)
                    let shoulder = CGPoint(x: cx + 18, y: h * 0.40)
                    line(hip, CGPoint(x: cx + 30, y: h * 0.66), bodyCol, 7)
                    line(CGPoint(x: cx + 30, y: h * 0.66), CGPoint(x: cx + 48, y: floorY), bodyCol, 7)
                    line(hip, shoulder, bodyCol, 9)
                    circle(CGPoint(x: shoulder.x + 10, y: shoulder.y - 20), 12, bodyCol)
                    let pulley = CGPoint(x: w * 0.85, y: h * 0.46)
                    circle(pulley, 7, eqCol)
                    let hand = CGPoint(x: shoulder.x + 65 - phase * 52, y: shoulder.y + 16)
                    let elbow = CGPoint(x: shoulder.x - phase * 26, y: shoulder.y + 18)
                    line(pulley, hand, eqCol.opacity(0.5), 2)
                    line(shoulder, elbow, actCol, 7)
                    line(elbow, hand, actCol, 7)
                    circle(hand, 7, eqCol)

                case .pullDown, .pullUp:
                    let barY = h * 0.14
                    line(CGPoint(x: cx - 78, y: barY), CGPoint(x: cx + 78, y: barY), eqCol, 6)
                    let pull = pattern == .pullUp ? phase * 36 : 0
                    let headY = h * 0.42 - pull
                    let shY = headY + 20
                    let hipY = shY + 50
                    circle(CGPoint(x: cx, y: headY), 11, bodyCol)
                    line(CGPoint(x: cx, y: shY), CGPoint(x: cx, y: hipY), bodyCol, 9)
                    if pattern == .pullUp {
                        line(CGPoint(x: cx, y: hipY), CGPoint(x: cx - 10, y: hipY + 36), bodyCol, 7)
                        line(CGPoint(x: cx, y: hipY), CGPoint(x: cx + 10, y: hipY + 36), bodyCol, 7)
                    } else {
                        line(CGPoint(x: cx, y: hipY), CGPoint(x: cx + 30, y: hipY + 5), bodyCol, 7)
                        line(CGPoint(x: cx + 30, y: hipY + 5), CGPoint(x: cx + 30, y: floorY), bodyCol, 7)
                    }
                    let handY = pattern == .pullUp ? barY : (barY + 12 + phase * 44)
                    let elbX = 32 + phase * 14
                    let elbY = (shY + handY) * 0.5 + phase * 12
                    line(CGPoint(x: cx - 8, y: shY), CGPoint(x: cx - elbX, y: elbY), actCol, 7)
                    line(CGPoint(x: cx - elbX, y: elbY), CGPoint(x: cx - 36, y: handY), actCol, 7)
                    line(CGPoint(x: cx + 8, y: shY), CGPoint(x: cx + elbX, y: elbY), actCol, 7)
                    line(CGPoint(x: cx + elbX, y: elbY), CGPoint(x: cx + 36, y: handY), actCol, 7)

                case .shoulderPress:
                    let sy = h * 0.44
                    circle(CGPoint(x: cx, y: sy - 20), 12, bodyCol)
                    line(CGPoint(x: cx, y: sy), CGPoint(x: cx, y: h * 0.72), bodyCol, 10)
                    line(CGPoint(x: cx, y: h * 0.72), CGPoint(x: cx - 24, y: floorY), bodyCol, 7)
                    line(CGPoint(x: cx, y: h * 0.72), CGPoint(x: cx + 24, y: floorY), bodyCol, 7)
                    let handY = sy - 6 - phase * 52
                    let elbY = sy + 12 - phase * 26
                    line(CGPoint(x: cx - 12, y: sy), CGPoint(x: cx - 36, y: elbY), actCol, 7)
                    line(CGPoint(x: cx - 36, y: elbY), CGPoint(x: cx - 28, y: handY), actCol, 7)
                    line(CGPoint(x: cx + 12, y: sy), CGPoint(x: cx + 36, y: elbY), actCol, 7)
                    line(CGPoint(x: cx + 36, y: elbY), CGPoint(x: cx + 28, y: handY), actCol, 7)
                    circle(CGPoint(x: cx - 28, y: handY), 7, eqCol)
                    circle(CGPoint(x: cx + 28, y: handY), 7, eqCol)

                case .lateralRaise:
                    let sy = h * 0.36
                    circle(CGPoint(x: cx, y: sy - 20), 12, bodyCol)
                    line(CGPoint(x: cx, y: sy), CGPoint(x: cx, y: h * 0.62), bodyCol, 10)
                    line(CGPoint(x: cx, y: h * 0.62), CGPoint(x: cx - 14, y: floorY), bodyCol, 7)
                    line(CGPoint(x: cx, y: h * 0.62), CGPoint(x: cx + 14, y: floorY), bodyCol, 7)
                    let ang = (15.0 + phase * 75.0) * .pi / 180.0
                    let dx = sin(ang) * 56
                    let dy = cos(ang) * 56
                    line(CGPoint(x: cx - 10, y: sy), CGPoint(x: cx - 10 - dx, y: sy + dy), actCol, 7)
                    line(CGPoint(x: cx + 10, y: sy), CGPoint(x: cx + 10 + dx, y: sy + dy), actCol, 7)
                    circle(CGPoint(x: cx - 10 - dx, y: sy + dy), 7, eqCol)
                    circle(CGPoint(x: cx + 10 + dx, y: sy + dy), 7, eqCol)

                case .bicepCurl:
                    let sh = CGPoint(x: cx, y: h * 0.36)
                    let hip = CGPoint(x: cx, y: h * 0.60)
                    let elb = CGPoint(x: cx + 5, y: h * 0.50)
                    circle(CGPoint(x: cx, y: sh.y - 20), 12, bodyCol)
                    line(sh, hip, bodyCol, 10)
                    line(hip, CGPoint(x: cx - 8, y: floorY), bodyCol, 7)
                    line(hip, CGPoint(x: cx + 8, y: floorY), bodyCol, 7)
                    line(sh, elb, bodyCol, 7)
                    let ang = (-70.0 + phase * 135.0) * .pi / 180.0
                    let hand = CGPoint(x: elb.x + cos(ang) * 40, y: elb.y - sin(ang) * 40)
                    line(elb, hand, actCol, 8)
                    circle(hand, 8, eqCol)

                case .tricepPushdown, .tricepOverhead:
                    let sh = CGPoint(x: cx, y: h * 0.36)
                    let hip = CGPoint(x: cx, y: h * 0.60)
                    circle(CGPoint(x: cx, y: sh.y - 20), 12, bodyCol)
                    line(sh, hip, bodyCol, 10)
                    line(hip, CGPoint(x: cx - 8, y: floorY), bodyCol, 7)
                    line(hip, CGPoint(x: cx + 8, y: floorY), bodyCol, 7)
                    if pattern == .tricepPushdown {
                        let elb = CGPoint(x: cx + 8, y: h * 0.49)
                        line(sh, elb, bodyCol, 7)
                        let ang = (20.0 - phase * 100.0) * .pi / 180.0
                        let hand = CGPoint(x: elb.x + cos(ang) * 38, y: elb.y - sin(ang) * 38)
                        line(elb, hand, actCol, 7)
                        line(CGPoint(x: cx + 44, y: h * 0.12), hand, eqCol.opacity(0.5), 2)
                        circle(hand, 7, eqCol)
                    } else {
                        let elb = CGPoint(x: cx + 8, y: h * 0.22)
                        line(sh, elb, bodyCol, 7)
                        let ang = (-125.0 + phase * 110.0) * .pi / 180.0
                        let hand = CGPoint(x: elb.x + cos(ang) * 36, y: elb.y - sin(ang) * 36)
                        line(elb, hand, actCol, 7)
                        circle(hand, 7, eqCol)
                    }

                case .squat:
                    let drop = phase * 40
                    let hip = CGPoint(x: cx - phase * 14, y: h * 0.52 + drop)
                    let knee = CGPoint(x: cx + 22, y: h * 0.69 + drop * 0.25)
                    let sh = CGPoint(x: cx + 5 - phase * 5, y: h * 0.30 + drop)
                    line(CGPoint(x: cx + 4, y: floorY), knee, actCol, 9)
                    line(knee, hip, actCol, 9)
                    line(hip, sh, bodyCol, 10)
                    circle(CGPoint(x: sh.x + 5, y: sh.y - 18), 11, bodyCol)
                    circle(CGPoint(x: sh.x - 4, y: sh.y - 2), 10, eqCol, strokeOnly: true)

                case .deadliftHinge:
                    let hip = CGPoint(x: cx - phase * 22, y: h * 0.54 + phase * 7)
                    let knee = CGPoint(x: cx + 6, y: h * 0.70)
                    let ang = (-82.0 + phase * 65.0) * .pi / 180.0
                    let sh = CGPoint(x: hip.x + cos(ang) * 58, y: hip.y + sin(ang) * 58)
                    line(CGPoint(x: cx + 4, y: floorY), knee, actCol, 8)
                    line(knee, hip, actCol, 8)
                    line(hip, sh, actCol, 10)
                    circle(CGPoint(x: sh.x + 10, y: sh.y - 15), 11, bodyCol)
                    let bar = CGPoint(x: sh.x + 6, y: sh.y + 44 - phase * 6)
                    line(sh, bar, bodyCol, 6)
                    circle(bar, 12, eqCol, strokeOnly: true)

                case .legPress:
                    let hip = CGPoint(x: cx - 50, y: h * 0.68)
                    let sh = CGPoint(x: hip.x - 36, y: h * 0.44)
                    line(hip, sh, bodyCol, 10)
                    circle(CGPoint(x: sh.x - 8, y: sh.y - 18), 11, bodyCol)
                    let sled = CGPoint(x: w * 0.72 - phase * 36, y: h * 0.36 + phase * 18)
                    let knee = CGPoint(x: hip.x + 40 - phase * 14, y: h * 0.52 + phase * 12)
                    line(hip, knee, actCol, 9)
                    line(knee, sled, actCol, 9)
                    line(CGPoint(x: sled.x, y: sled.y - 24), CGPoint(x: sled.x + 12, y: sled.y + 22), eqCol, 7)

                case .legCurl, .legExtension:
                    let ext = pattern == .legExtension
                    let hip = CGPoint(x: cx - 22, y: h * 0.60)
                    let knee = CGPoint(x: hip.x + 40, y: h * 0.60)
                    line(CGPoint(x: hip.x - 10, y: h * 0.34), hip, bodyCol, 10)
                    circle(CGPoint(x: hip.x - 10, y: h * 0.16), 11, bodyCol)
                    line(hip, knee, bodyCol, 8)
                    let ang = (ext ? (85.0 - phase * 80.0) : (5.0 + phase * 85.0)) * .pi / 180.0
                    let ankle = CGPoint(x: knee.x + cos(ang) * 44, y: knee.y + sin(ang) * 44)
                    line(knee, ankle, actCol, 8)
                    circle(ankle, 7, eqCol)

                case .calfRaise:
                    let lift = phase * 14
                    let block = CGRect(x: cx - 28, y: floorY - 12, width: 56, height: 12)
                    ctx.fill(Path(block), with: .color(eqCol.opacity(0.4)))
                    line(CGPoint(x: cx, y: floorY - 14 - lift), CGPoint(x: cx, y: h * 0.68 - lift), actCol, 9)
                    line(CGPoint(x: cx, y: h * 0.68 - lift), CGPoint(x: cx, y: h * 0.28 - lift), bodyCol, 10)
                    circle(CGPoint(x: cx, y: h * 0.28 - lift - 18), 11, bodyCol)

                case .hangingKneeRaise:
                    let barY = h * 0.14
                    line(CGPoint(x: cx - 64, y: barY), CGPoint(x: cx + 64, y: barY), eqCol, 6)
                    let sy = h * 0.34
                    let hy = h * 0.56
                    line(CGPoint(x: cx - 14, y: barY), CGPoint(x: cx - 6, y: sy), bodyCol, 6)
                    line(CGPoint(x: cx + 14, y: barY), CGPoint(x: cx + 6, y: sy), bodyCol, 6)
                    circle(CGPoint(x: cx, y: sy - 12), 11, bodyCol)
                    line(CGPoint(x: cx, y: sy), CGPoint(x: cx, y: hy), bodyCol, 9)
                    let ang = (85.0 - phase * 95.0) * .pi / 180.0
                    let knee = CGPoint(x: cx + cos(ang) * 34, y: hy + sin(ang) * 34)
                    line(CGPoint(x: cx, y: hy), knee, actCol, 8)
                    line(knee, CGPoint(x: knee.x - 4, y: knee.y + 28), actCol, 7)

                case .cableCrunch:
                    let knee = CGPoint(x: cx - 8, y: floorY - 5)
                    let hip = CGPoint(x: cx - 15, y: h * 0.64)
                    line(knee, CGPoint(x: cx - 40, y: floorY - 5), bodyCol, 7)
                    line(knee, hip, bodyCol, 7)
                    let sh = CGPoint(x: hip.x + 10 + phase * 32, y: hip.y - 48 + phase * 30)
                    line(hip, sh, actCol, 10)
                    circle(CGPoint(x: sh.x + 6, y: sh.y - 14), 11, bodyCol)
                    line(CGPoint(x: cx + 58, y: h * 0.14), CGPoint(x: sh.x + 12, y: sh.y - 5), eqCol.opacity(0.5), 2)

                case .plank:
                    let p = sin(phase * .pi) * 2.5
                    line(CGPoint(x: cx - 72, y: floorY - 5), CGPoint(x: cx - 8, y: h * 0.62 + p), actCol, 8)
                    line(CGPoint(x: cx - 8, y: h * 0.62 + p), CGPoint(x: cx + 56, y: h * 0.62), actCol, 9)
                    line(CGPoint(x: cx + 56, y: h * 0.62), CGPoint(x: cx + 56, y: floorY - 5), bodyCol, 7)
                    line(CGPoint(x: cx + 56, y: floorY - 5), CGPoint(x: cx + 78, y: floorY - 5), bodyCol, 6)
                    circle(CGPoint(x: cx + 72, y: h * 0.62 - 10), 11, bodyCol)

                case .walkRun:
                    let str = sin(phase * .pi * 2.0)
                    let b = abs(str) * 5
                    let hip = CGPoint(x: cx, y: h * 0.54 - b)
                    let sh = CGPoint(x: cx + 5, y: h * 0.30 - b)
                    circle(CGPoint(x: sh.x + 2, y: sh.y - 18), 11, bodyCol)
                    line(hip, sh, bodyCol, 10)
                    line(hip, CGPoint(x: cx + str * 30, y: floorY - 4), actCol, 8)
                    line(hip, CGPoint(x: cx - str * 30, y: floorY - 4), actCol.opacity(0.55), 8)
                    line(sh, CGPoint(x: cx - str * 24, y: h * 0.46), eqCol, 6)
                    line(sh, CGPoint(x: cx + str * 24, y: h * 0.46), eqCol.opacity(0.55), 6)

                case .stretchMobility:
                    let sway = phase * 18
                    let hip = CGPoint(x: cx, y: h * 0.58)
                    let sh = CGPoint(x: cx + sway, y: h * 0.34)
                    circle(CGPoint(x: sh.x, y: sh.y - 18), 11, bodyCol)
                    line(hip, sh, bodyCol, 10)
                    line(hip, CGPoint(x: cx - 18, y: floorY), bodyCol, 7)
                    line(hip, CGPoint(x: cx + 18, y: floorY), bodyCol, 7)
                    line(sh, CGPoint(x: sh.x + 28, y: sh.y - 22), actCol, 7)
                    line(sh, CGPoint(x: sh.x - 28, y: sh.y - 22), actCol, 7)
                }
            }
        }
    }
}

struct MuscleMapCanvas: View {
    let primary: [MuscleArea]
    let secondary: [MuscleArea]

    private func color(for area: MuscleArea) -> Color? {
        if primary.contains(area) { return IronLogTheme.accentPrimary.opacity(0.85) }
        if secondary.contains(area) { return IronLogTheme.accentOchre.opacity(0.75) }
        return nil
    }

    var body: some View {
        Canvas { ctx, size in
            let frontCx = size.width * 0.28
            let backCx = size.width * 0.72
            let topY = size.height * 0.08
            let s = size.height / 185.0

            func drawSilhouette(cx: CGFloat) {
                let fill = IronLogTheme.surfaceDark
                let stroke = IronLogTheme.borderSubtle
                let head = Path(ellipseIn: CGRect(x: cx - 12 * s, y: topY, width: 24 * s, height: 24 * s))
                ctx.fill(head, with: .color(fill))
                ctx.stroke(head, with: .color(stroke), lineWidth: 1.5)

                let parts = [
                    CGRect(x: cx - 24 * s, y: topY + 28 * s, width: 48 * s, height: 62 * s),
                    CGRect(x: cx - 37 * s, y: topY + 32 * s, width: 11 * s, height: 60 * s),
                    CGRect(x: cx + 26 * s, y: topY + 32 * s, width: 11 * s, height: 60 * s),
                    CGRect(x: cx - 21 * s, y: topY + 92 * s, width: 18 * s, height: 72 * s),
                    CGRect(x: cx + 3 * s, y: topY + 92 * s, width: 18 * s, height: 72 * s)
                ]
                for rect in parts {
                    let p = Path(roundedRect: rect, cornerRadius: 7 * s)
                    ctx.fill(p, with: .color(fill))
                    ctx.stroke(p, with: .color(stroke), lineWidth: 1.5)
                }
            }

            func fillRect(_ area: MuscleArea, _ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat) {
                guard let c = color(for: area) else { return }
                ctx.fill(Path(roundedRect: CGRect(x: x, y: y, width: w, height: h), cornerRadius: 5), with: .color(c))
            }

            func fillCirc(_ area: MuscleArea, _ cx: CGFloat, _ cy: CGFloat, _ r: CGFloat) {
                guard let c = color(for: area) else { return }
                ctx.fill(Path(ellipseIn: CGRect(x: cx - r, y: cy - r, width: r * 2, height: r * 2)), with: .color(c))
            }

            drawSilhouette(cx: frontCx)
            drawSilhouette(cx: backCx)

            // Front
            fillRect(.chest, frontCx - 22 * s, topY + 34 * s, 20 * s, 16 * s)
            fillRect(.chest, frontCx + 2 * s, topY + 34 * s, 20 * s, 16 * s)
            fillRect(.upperChest, frontCx - 20 * s, topY + 30 * s, 40 * s, 10 * s)
            fillCirc(.frontDelts, frontCx - 26 * s, topY + 36 * s, 9 * s)
            fillCirc(.frontDelts, frontCx + 26 * s, topY + 36 * s, 9 * s)
            fillCirc(.sideDelts, frontCx - 29 * s, topY + 38 * s, 9 * s)
            fillCirc(.sideDelts, frontCx + 29 * s, topY + 38 * s, 9 * s)
            fillRect(.biceps, frontCx - 35 * s, topY + 46 * s, 9 * s, 22 * s)
            fillRect(.biceps, frontCx + 26 * s, topY + 46 * s, 9 * s, 22 * s)
            fillRect(.forearms, frontCx - 37 * s, topY + 70 * s, 8 * s, 22 * s)
            fillRect(.forearms, frontCx + 29 * s, topY + 70 * s, 8 * s, 22 * s)
            fillRect(.abs, frontCx - 12 * s, topY + 52 * s, 24 * s, 36 * s)
            fillCirc(.cardio, frontCx + 4 * s, topY + 40 * s, 11 * s)
            fillRect(.quads, frontCx - 20 * s, topY + 94 * s, 16 * s, 36 * s)
            fillRect(.quads, frontCx + 4 * s, topY + 94 * s, 16 * s, 36 * s)

            // Back
            fillCirc(.rearDelts, backCx - 26 * s, topY + 36 * s, 9 * s)
            fillCirc(.rearDelts, backCx + 26 * s, topY + 36 * s, 9 * s)
            fillRect(.upperBack, backCx - 18 * s, topY + 30 * s, 36 * s, 20 * s)
            fillRect(.lats, backCx - 24 * s, topY + 46 * s, 16 * s, 26 * s)
            fillRect(.lats, backCx + 8 * s, topY + 46 * s, 16 * s, 26 * s)
            fillRect(.lowerBack, backCx - 12 * s, topY + 68 * s, 24 * s, 18 * s)
            fillRect(.triceps, backCx - 35 * s, topY + 46 * s, 9 * s, 22 * s)
            fillRect(.triceps, backCx + 26 * s, topY + 46 * s, 9 * s, 22 * s)
            fillRect(.glutes, backCx - 20 * s, topY + 86 * s, 18 * s, 18 * s)
            fillRect(.glutes, backCx + 2 * s, topY + 86 * s, 18 * s, 18 * s)
            fillRect(.hamstrings, backCx - 19 * s, topY + 104 * s, 15 * s, 30 * s)
            fillRect(.hamstrings, backCx + 4 * s, topY + 104 * s, 15 * s, 30 * s)
            fillRect(.calves, backCx - 17 * s, topY + 136 * s, 12 * s, 26 * s)
            fillRect(.calves, backCx + 5 * s, topY + 136 * s, 12 * s, 26 * s)
        }
    }
}

struct FlowLayout: Layout {
    var spacing: CGFloat = 6

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxWidth = proposal.width ?? 300
        var x: CGFloat = 0
        var y: CGFloat = 0
        var rowHeight: CGFloat = 0
        for view in subviews {
            let size = view.sizeThatFits(.unspecified)
            if x + size.width > maxWidth, x > 0 {
                x = 0
                y += rowHeight + spacing
                rowHeight = 0
            }
            x += size.width + spacing
            rowHeight = max(rowHeight, size.height)
        }
        return CGSize(width: maxWidth, height: y + rowHeight)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var x = bounds.minX
        var y = bounds.minY
        var rowHeight: CGFloat = 0
        for view in subviews {
            let size = view.sizeThatFits(.unspecified)
            if x + size.width > bounds.maxX, x > bounds.minX {
                x = bounds.minX
                y += rowHeight + spacing
                rowHeight = 0
            }
            view.place(at: CGPoint(x: x, y: y), proposal: ProposedViewSize(size))
            x += size.width + spacing
            rowHeight = max(rowHeight, size.height)
        }
    }
}
