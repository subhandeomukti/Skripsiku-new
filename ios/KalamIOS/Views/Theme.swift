import SwiftUI

struct KalamPalette {
    let isDark: Bool

    var background: Color {
        isDark ? Color(red: 0.11, green: 0.13, blue: 0.17) : Color(red: 0.91, green: 0.93, blue: 0.95)
    }

    var surface: Color {
        isDark ? Color(red: 0.14, green: 0.17, blue: 0.21) : Color(red: 0.93, green: 0.95, blue: 0.97)
    }

    var inset: Color {
        isDark ? Color(red: 0.09, green: 0.11, blue: 0.14) : Color(red: 0.87, green: 0.89, blue: 0.93)
    }

    var inkPrimary: Color {
        isDark ? Color(red: 0.92, green: 0.94, blue: 0.97) : Color(red: 0.14, green: 0.19, blue: 0.24)
    }

    var inkSecondary: Color {
        isDark ? Color(red: 0.65, green: 0.70, blue: 0.78) : Color(red: 0.36, green: 0.42, blue: 0.50)
    }

    var accent: Color {
        isDark ? Color(red: 0.41, green: 0.63, blue: 0.98) : Color(red: 0.17, green: 0.40, blue: 0.88)
    }

    var shadowLight: Color {
        isDark ? Color.white.opacity(0.05) : Color.white.opacity(0.88)
    }

    var shadowDark: Color {
        isDark ? Color.black.opacity(0.55) : Color(red: 0.65, green: 0.70, blue: 0.78).opacity(0.45)
    }
}

struct NeuCardModifier: ViewModifier {
    let palette: KalamPalette
    var cornerRadius: CGFloat = 20

    func body(content: Content) -> some View {
        content
            .background(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .fill(palette.surface)
                    .shadow(color: palette.shadowLight, radius: 6, x: -4, y: -4)
                    .shadow(color: palette.shadowDark, radius: 8, x: 5, y: 5)
            )
    }
}

extension View {
    func neuCard(palette: KalamPalette, cornerRadius: CGFloat = 20) -> some View {
        modifier(NeuCardModifier(palette: palette, cornerRadius: cornerRadius))
    }
}
