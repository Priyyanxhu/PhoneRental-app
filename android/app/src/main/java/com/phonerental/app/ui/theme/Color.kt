package com.phonerental.app.ui.theme

import androidx.compose.ui.graphics.Color

val BrandBlue = Color(0xFF2563EB)
val BrandPurple = Color(0xFF7C3AED)
val BrandCyan = Color(0xFF22D3EE)
val BrandDark = Color(0xFF0F172A)
val BrandDarkSurface = Color(0xFF1E293B)
val BrandWhite = Color(0xFFFFFFFF)
val TextMuted = Color(0xFF64748B)
val Success = Color(0xFF16A34A)
val Danger = Color(0xFFDC2626)
val Warning = Color(0xFFF59E0B)

// Professional Light Mode UI Tokens (from Stitch designs)
val PrimaryNavy = Color(0xFF0A2540)
val NavyBlue = Color(0xFF0A2540)
val NavyDark = Color(0xFF07182D)
val LightBg = Color(0xFFF8FAFC)
val SurfaceWhite = Color(0xFFFFFFFF)
val BorderLight = Color(0xFFE2E8F0)
val BorderHover = Color(0xFFCBD5E1)
val SuccessGreen = Color(0xFF059669)
val SuccessLight = Color(0xFFD1FAE5)
val SuccessBadgeBg = Color(0xFFDCFCE7)
val SoftBluePill = Color(0xFFEEF2FF)
val SoftBlueText = Color(0xFF1E40AF)
val AlertLight = Color(0xFFFEF3C7)
val AlertDark = Color(0xFFB45309)
val TextDark = Color(0xFF0F172A)
val TextSubtle = Color(0xFF94A3B8)
val DarkGreenText = Color(0xFF065F46)
val DarkGreenPill = Color(0xFF064E3B)

// ---------------------------------------------------------------------------
// Semantic surface tokens (prefer these over raw hex in new code)
// ---------------------------------------------------------------------------
val SurfaceBase = LightBg
val SurfaceElevated = SurfaceWhite
val SurfaceSunken = Color(0xFFF1F5F9)
val SurfaceInverse = Color(0xFF0F172A)
val Outline = BorderLight
val OutlineStrong = BorderHover
val OnPrimary = SurfaceWhite
val OnSurface = TextDark
val OnSurfaceMuted = TextMuted
val OnSurfaceSubtle = TextSubtle

// Dark-theme surfaces
val DarkSurfaceBase = Color(0xFF0B1220)
val DarkSurfaceElevated = Color(0xFF151E2E)
val DarkSurfaceSunken = Color(0xFF0F172A)
val DarkOutline = Color(0xFF263244)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkOnSurfaceMuted = Color(0xFF94A3B8)

// ---------------------------------------------------------------------------
// Brand & hero gradients
// ---------------------------------------------------------------------------
val BrandGradientStart = Color(0xFF2563EB)
val BrandGradientEnd = Color(0xFF7C3AED)
val HeroGradientStart = Color(0xFF0A2540)
val HeroGradientEnd = Color(0xFF1E3A5F)
val SuccessGradientStart = Color(0xFF059669)
val SuccessGradientEnd = Color(0xFF10B981)
val WarmGradientStart = Color(0xFFF59E0B)
val WarmGradientEnd = Color(0xFFEA580C)
val DangerGradientStart = Color(0xFFDC2626)
val DangerGradientEnd = Color(0xFFB91C1C)

val BrandGradient = listOf(BrandGradientStart, BrandGradientEnd)
val HeroGradient = listOf(HeroGradientStart, HeroGradientEnd)
val SuccessGradient = listOf(SuccessGradientStart, SuccessGradientEnd)
val WarmGradient = listOf(WarmGradientStart, WarmGradientEnd)
