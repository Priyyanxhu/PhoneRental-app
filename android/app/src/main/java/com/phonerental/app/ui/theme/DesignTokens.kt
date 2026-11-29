package com.phonerental.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Corner radius scale. Use these instead of ad-hoc `RoundedCornerShape(...)`.
 */
object AppRadius {
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 28.dp
    val pill = 999.dp
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(AppRadius.xs),
    small = RoundedCornerShape(AppRadius.sm),
    medium = RoundedCornerShape(AppRadius.md),
    large = RoundedCornerShape(AppRadius.lg),
    extraLarge = RoundedCornerShape(AppRadius.xl)
)

/**
 * Elevation scale in dp. Keep shadows subtle; rely on borders + tonal
 * surfaces rather than heavy drop shadows.
 */
object AppElevation {
    val level0 = 0.dp
    val level1 = 1.dp
    val level2 = 3.dp
    val level3 = 6.dp
    val level4 = 10.dp
}

/**
 * 4dp spacing grid. Prefer these over magic numbers.
 */
object AppSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/**
 * Motion tokens for consistent durations/easings.
 */
object AppMotion {
    const val Short = 150
    const val Medium = 250
    const val Long = 400
    const val Shimmer = 1200
}
