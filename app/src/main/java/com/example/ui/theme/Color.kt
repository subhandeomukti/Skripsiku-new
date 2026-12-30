package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Reactive Soft Light & Soft Dark Neumorphism Palette (Matched 1:1 with KALAM Admin)
val NeuBase: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF1E242D) else Color(0xFFE6EAEF)

val NeuTop: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF232A35) else Color(0xFFEDF1F5)

val NeuBottom: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF181D25) else Color(0xFFDDE3EB)

val NeuSurface: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF242B36) else Color(0xFFE9EDF2)

val NeuRaised: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF2A323F) else Color(0xFFEEF1F5)

val NeuInset: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF191F27) else Color(0xFFDCE2EA)

val NeuShadowLight: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF333D4D) else Color(0xFFFFFFFF)

val NeuShadowDark: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF0E1117) else Color(0xFFBCC5D3)

val NeuBorderSoft: Color
    get() = if (ThemeController.isDarkMode) Color(0x28FFFFFF) else Color(0x88FFFFFF)

val NeuBorderHairline: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF313B4B) else Color(0xFFD0D8E3)

// Core semantic tokens mapped dynamically
val CanvasLightTop: Color get() = NeuTop
val CanvasLight: Color get() = NeuBase
val CanvasLightBottom: Color get() = NeuBottom

val SurfacePureWhite: Color get() = NeuSurface
val SurfaceSubtle: Color get() = NeuInset
val PillSurfaceNeutral: Color get() = NeuInset
val HairlineBorder: Color get() = NeuBorderHairline
val HairlineBorderStrong: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF425066) else Color(0xFFBAC5D4)

// Keep ObsidianBlack dark in both modes so white text on buttons always maintains high contrast
val ObsidianBlack: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF354153) else Color(0xFF24313E)

val CharcoalTile: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF2B3442) else Color(0xFF2E3C4B)

val InkPrimary: Color
    get() = if (ThemeController.isDarkMode) Color(0xFFEDF2F7) else Color(0xFF24313E)

val InkSecondary: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF9BA8B8) else Color(0xFF566575)

val InkTertiary: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF728091) else Color(0xFF7B8898)

// Crisp Neumorphic Periwinkle / Steel Blue active accent
val AccentCobalt: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF528BFF) else Color(0xFF3E7BF0)

val AccentCobaltDark: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF82ADFF) else Color(0xFF2459C2)

val AccentCobaltSoft: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF243657) else Color(0xFFDCE7FA)

val AccentCobaltBorder: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF3E5C96) else Color(0xFFA7C1F0)

val SuccessGreen: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF34D399) else Color(0xFF0E9162)

val SuccessGreenSoft: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF16362C) else Color(0xFFD6F0E6)

// Official KALAM Brand Identity Palette
val KalamEmeraldBlue: Color get() = AccentCobaltDark
val KalamIconBg: Color get() = NeuSurface
val KalamGold: Color
    get() = if (ThemeController.isDarkMode) Color(0xFFF5B041) else Color(0xFFB56E12)
val KalamGoldSoft: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF3D311E) else Color(0xFFF7E8CC)
val KalamBannerBg: Color get() = NeuSurface

// Backward-compatible semantic aliases
val TealDeepTop: Color get() = CanvasLightTop
val TealMid: Color get() = CanvasLight
val TealBottom: Color get() = CanvasLightBottom

val FrostedMintSurface: Color get() = NeuSurface
val FrostedMintElevated: Color get() = NeuRaised
val InkDarkTeal: Color get() = InkPrimary
val InkMutedTeal: Color get() = InkSecondary

val GlassDarkPanel: Color get() = NeuSurface
val GlassDarkPanelSubtle: Color get() = NeuInset
val GlassBorderLight: Color get() = NeuBorderHairline
val GlassBorderMint: Color get() = HairlineBorderStrong

val MintGlow: Color get() = AccentCobalt
val MintSoftBadge: Color get() = AccentCobaltSoft
val EmeraldAccent: Color get() = AccentCobalt
val AmberGold: Color
    get() = if (ThemeController.isDarkMode) Color(0xFFF5B041) else Color(0xFFB56E12)
val AmberSoft: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF3D311E) else Color(0xFFF7E8CC)
val CoralAlert: Color
    get() = if (ThemeController.isDarkMode) Color(0xFFF87171) else Color(0xFFC93636)
val CoralInk: Color
    get() = if (ThemeController.isDarkMode) Color(0xFFFCA5A5) else Color(0xFF991B1B)

val DockWhite: Color get() = NeuSurface
val DockActivePill: Color get() = AccentCobalt
val TextOnDark: Color get() = InkPrimary
val TextMutedOnDark: Color get() = InkSecondary

val LuminousBlue: Color get() = AccentCobalt
val LuminousBlueLight: Color
    get() = if (ThemeController.isDarkMode) Color(0xFF93BAFF) else Color(0xFF6B99F2)
val LuminousBlueGlow: Color get() = AccentCobalt
val LuminousBlueDeep: Color get() = AccentCobaltDark
val GlowingPillFill: Color get() = AccentCobalt
val GlowingPillBorder: Color get() = AccentCobaltBorder
val UnreadDotRed = Color(0xFFEF4444)

val LiquidGlassTop: Color get() = NeuRaised
val LiquidGlassMid: Color get() = NeuSurface
val LiquidGlassBottom: Color get() = NeuInset

val DarkGlassTop: Color get() = NeuSurface
val DarkGlassBottom: Color get() = NeuInset

val GlassIconFill: Color get() = NeuSurface
val GlassSearchTop: Color get() = NeuInset
val GlassSearchBottom: Color get() = NeuInset
