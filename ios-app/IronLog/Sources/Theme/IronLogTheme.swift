import SwiftUI

enum IronLogTheme {
    static let bgBlack = Color(hex: 0x141518)
    static let surfaceDark = Color(hex: 0x1C1E22)
    static let surfaceElevated = Color(hex: 0x25282E)
    static let borderSubtle = Color(hex: 0x333740)

    static let accentPrimary = Color(hex: 0xD97742) // Burnt Copper
    static let accentSteel = Color(hex: 0x6B9AC4)   // Muted Steel
    static let accentOchre = Color(hex: 0xD4A14A)   // Ochre
    static let dangerRed = Color(hex: 0xD65A5A)

    static let textPrimary = Color(hex: 0xECE9E2)
    static let textSecondary = Color(hex: 0x9BA1AC)
}

extension Color {
    init(hex: UInt32, alpha: Double = 1.0) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: alpha)
    }
}

struct IronLogCardModifier: ViewModifier {
    var background: Color = IronLogTheme.surfaceDark
    var borderColor: Color = IronLogTheme.borderSubtle
    var cornerRadius: CGFloat = 14

    func body(content: Content) -> some View {
        content
            .padding(14)
            .background(background)
            .clipShape(RoundedRectangle(cornerRadius: cornerRadius))
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius)
                    .stroke(borderColor, lineWidth: 1)
            )
    }
}

extension View {
    func ironCard(
        background: Color = IronLogTheme.surfaceDark,
        borderColor: Color = IronLogTheme.borderSubtle,
        cornerRadius: CGFloat = 14
    ) -> some View {
        modifier(IronLogCardModifier(background: background, borderColor: borderColor, cornerRadius: cornerRadius))
    }
}
