package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Soft Light Neumorphism Palette (Matched 1:1 with KALAM Admin)
val NeuBase = Color(0xFFE6EAEF)
val NeuTop = Color(0xFFEDF1F5)
val NeuBottom = Color(0xFFDDE3EB)
val NeuSurface = Color(0xFFE9EDF2)
val NeuRaised = Color(0xFFEEF1F5)
val NeuInset = Color(0xFFDCE2EA)
val NeuShadowLight = Color(0xFFFFFFFF)
val NeuShadowDark = Color(0xFFBCC5D3)
val NeuBorderSoft = Color(0x88FFFFFF)
val NeuBorderHairline = Color(0xFFD0D8E3)

// Core semantic tokens mapped to Soft Light Neumorphism
val CanvasLightTop = NeuTop
val CanvasLight = NeuBase
val CanvasLightBottom = NeuBottom

val SurfacePureWhite = NeuSurface
val SurfaceSubtle = NeuInset
val PillSurfaceNeutral = NeuInset
val HairlineBorder = NeuBorderHairline
val HairlineBorderStrong = Color(0xFFBAC5D4)

val ObsidianBlack = Color(0xFF24313E)   // Bold Slate Charcoal matching KALAM Admin
val CharcoalTile = Color(0xFF2E3C4B)
val InkPrimary = Color(0xFF24313E)
val InkSecondary = Color(0xFF566575)
val InkTertiary = Color(0xFF7B8898)

// Crisp Neumorphic Periwinkle / Steel Blue active accent
val AccentCobalt = Color(0xFF3E7BF0)
val AccentCobaltDark = Color(0xFF2459C2)
val AccentCobaltSoft = Color(0xFFDCE7FA)
val AccentCobaltBorder = Color(0xFFA7C1F0)
val SuccessGreen = Color(0xFF0E9162)
val SuccessGreenSoft = Color(0xFFD6F0E6)

// Official KALAM Brand Identity Palette
val KalamEmeraldBlue = Color(0xFF2459C2)
val KalamIconBg = Color(0xFFE9EDF2)
val KalamGold = Color(0xFFB56E12)
val KalamGoldSoft = Color(0xFFF7E8CC)
val KalamBannerBg = NeuSurface

// Backward-compatible semantic aliases unified to Soft Light Neumorphism
val TealDeepTop = CanvasLightTop
val TealMid = CanvasLight
val TealBottom = CanvasLightBottom

val FrostedMintSurface = NeuSurface
val FrostedMintElevated = NeuRaised
val InkDarkTeal = InkPrimary
val InkMutedTeal = InkSecondary

val GlassDarkPanel = NeuSurface
val GlassDarkPanelSubtle = NeuInset
val GlassBorderLight = NeuBorderHairline
val GlassBorderMint = HairlineBorderStrong

val MintGlow = AccentCobalt
val MintSoftBadge = AccentCobaltSoft
val EmeraldAccent = AccentCobalt
val AmberGold = Color(0xFFB56E12)
val AmberSoft = Color(0xFFF7E8CC)
val CoralAlert = Color(0xFFC93636)
val CoralInk = Color(0xFF991B1B)

val DockWhite = NeuSurface
val DockActivePill = AccentCobalt
val TextOnDark = InkPrimary
val TextMutedOnDark = InkSecondary

val LuminousBlue = AccentCobalt
val LuminousBlueLight = Color(0xFF6B99F2)
val LuminousBlueGlow = AccentCobalt
val LuminousBlueDeep = AccentCobaltDark
val GlowingPillFill = AccentCobalt
val GlowingPillBorder = AccentCobaltBorder
val UnreadDotRed = Color(0xFFEF4444)

val LiquidGlassTop = NeuRaised
val LiquidGlassMid = NeuSurface
val LiquidGlassBottom = NeuInset

val DarkGlassTop = NeuSurface
val DarkGlassBottom = NeuInset

val GlassIconFill = NeuSurface
val GlassSearchTop = NeuInset
val GlassSearchBottom = NeuInset
