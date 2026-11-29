package com.phonerental.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.phonerental.app.util.ThemeManager

private val SecondaryContainerLight = Color(0xFFDBEAFE)
private val ErrorContainerLight = Color(0xFFFEE2E2)

private val LightColors = lightColorScheme(
    primary = NavyBlue,
    onPrimary = OnPrimary,
    primaryContainer = SoftBluePill,
    onPrimaryContainer = SoftBlueText,
    secondary = BrandBlue,
    onSecondary = OnPrimary,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = BrandBlue,
    tertiary = SuccessGreen,
    onTertiary = OnPrimary,
    tertiaryContainer = SuccessBadgeBg,
    onTertiaryContainer = DarkGreenText,
    background = SurfaceBase,
    onBackground = OnSurface,
    surface = SurfaceElevated,
    onSurface = OnSurface,
    surfaceVariant = SurfaceSunken,
    onSurfaceVariant = OnSurfaceMuted,
    outline = Outline,
    outlineVariant = BorderLight,
    error = Danger,
    onError = OnPrimary,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Danger,
    surfaceTint = NavyBlue
)

private val DarkColors = darkColorScheme(
    primary = BrandBlue,
    onPrimary = OnPrimary,
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = BrandPurple,
    onSecondary = OnPrimary,
    secondaryContainer = Color(0xFF2E1065),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = BrandCyan,
    onTertiary = BrandDark,
    tertiaryContainer = Color(0xFF083344),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = DarkSurfaceBase,
    onBackground = DarkOnSurface,
    surface = DarkSurfaceElevated,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceSunken,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = BrandDark,
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFECACA),
    surfaceTint = BrandBlue
)

@Composable
fun PhoneRentalTheme(
    darkTheme: Boolean = when (ThemeManager.themeMode) {
        "dark" -> true
        "system" -> isSystemInDarkTheme()
        else -> false
    },
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
