package com.lumiposture.app.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Palette from Reference (.jpg):
// #011638 Deep Midnight Navy
// #0D21A1 Royal Cobalt Blue
// #EFF0F2 Soft Mist Canvas
// #EEC643 Sun Gold Accent
// #141414 Charcoal Black

val PaletteDeepNavy = Color(0xFF011638)
val PaletteRoyalBlue = Color(0xFF0D21A1)
val PaletteSoftMist = Color(0xFFEFF0F2)
val PaletteSunGold = Color(0xFFEEC643)
val PaletteCharcoal = Color(0xFF141414)

// Light Mode Palette
val LightCanvas = PaletteSoftMist
val LightCardSurface = Color(0xFFFFFFFF)
val LightGlassTint = Color(0xD9FFFFFF)
val LightGlassBorder = Color(0xB8FFFFFF)
val LightOutlineSubtle = Color(0x0F011638)
val LightTextPrimary = PaletteCharcoal
val LightTextHeading = PaletteDeepNavy
val LightTextSecondary = Color(0xFF525B6C)
val LightTextTertiary = Color(0xFF8C94A4)
val LightSurfaceVariant = Color(0xFFE4E7ED)

val LightPrimary = PaletteRoyalBlue
val LightOptimal = Color(0xFF16A34A)
val LightWarning = Color(0xFFD49A0A)
val LightCritical = Color(0xFFD63031)

// Dark Mode Palette
val DarkCanvas = Color(0xFF080D18)
val DarkCardSurface = PaletteCharcoal
val DarkGlassTint = Color(0xCC141414)
val DarkGlassBorder = Color(0x1FEFF0F2)
val DarkOutlineSubtle = Color(0x14EFF0F2)
val DarkTextPrimary = PaletteSoftMist
val DarkTextHeading = PaletteSoftMist
val DarkTextSecondary = Color(0xFF9BA4B5)
val DarkTextTertiary = Color(0xFF6B7485)
val DarkSurfaceVariant = Color(0xFF1E2433)

val DarkPrimary = Color(0xFF4F6DFF)
val DarkOptimal = Color(0xFF34D399)
val DarkWarning = PaletteSunGold
val DarkCritical = Color(0xFFF87171)

// Camera HUD overlay constants (over dark live camera feed)
val HudGlassTint = Color(0xB3011638)
val HudGlassBorder = Color(0x2EEFF0F2)
val HudTextPrimary = PaletteSoftMist
val HudTextSecondary = Color(0xFFC5CDDC)

@Immutable
data class LumiSemanticColors(
    val canvas: Color,
    val cardSurface: Color,
    val surfaceVariant: Color,
    val glassTint: Color,
    val glassBorder: Color,
    val subtleOutline: Color,
    val textPrimary: Color,
    val textHeading: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val primary: Color,
    val heroBlue: Color,
    val deepNavy: Color,
    val accentGold: Color,
    val optimal: Color,
    val warning: Color,
    val critical: Color,
    val isDark: Boolean,
)

val LightLumiColors = LumiSemanticColors(
    canvas = LightCanvas,
    cardSurface = LightCardSurface,
    surfaceVariant = LightSurfaceVariant,
    glassTint = LightGlassTint,
    glassBorder = LightGlassBorder,
    subtleOutline = LightOutlineSubtle,
    textPrimary = LightTextPrimary,
    textHeading = LightTextHeading,
    textSecondary = LightTextSecondary,
    textTertiary = LightTextTertiary,
    primary = LightPrimary,
    heroBlue = PaletteRoyalBlue,
    deepNavy = PaletteDeepNavy,
    accentGold = PaletteSunGold,
    optimal = LightOptimal,
    warning = LightWarning,
    critical = LightCritical,
    isDark = false,
)

val DarkLumiColors = LumiSemanticColors(
    canvas = DarkCanvas,
    cardSurface = DarkCardSurface,
    surfaceVariant = DarkSurfaceVariant,
    glassTint = DarkGlassTint,
    glassBorder = DarkGlassBorder,
    subtleOutline = DarkOutlineSubtle,
    textPrimary = DarkTextPrimary,
    textHeading = DarkTextHeading,
    textSecondary = DarkTextSecondary,
    textTertiary = DarkTextTertiary,
    primary = DarkPrimary,
    heroBlue = PaletteRoyalBlue,
    deepNavy = PaletteDeepNavy,
    accentGold = PaletteSunGold,
    optimal = DarkOptimal,
    warning = DarkWarning,
    critical = DarkCritical,
    isDark = true,
)

val LocalLumiColors = staticCompositionLocalOf { LightLumiColors }
