package com.phonerental.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = NavyBlue,
    secondary = BrandBlue,
    tertiary = SuccessGreen,
    background = LightBg,
    surface = SurfaceWhite,
    onPrimary = SurfaceWhite,
    onSecondary = SurfaceWhite,
    onBackground = TextDark,
    onSurface = TextDark
)

private val DarkColors = darkColorScheme(
    primary = BrandBlue,
    secondary = BrandPurple,
    tertiary = BrandCyan,
    background = BrandDark,
    surface = BrandDarkSurface,
    onPrimary = BrandWhite,
    onSecondary = BrandWhite,
    onBackground = BrandWhite,
    onSurface = BrandWhite
)

@Composable
fun PhoneRentalTheme(
    darkTheme: Boolean = false, // Default to professional light mode per specification
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        content = content
    )
}
