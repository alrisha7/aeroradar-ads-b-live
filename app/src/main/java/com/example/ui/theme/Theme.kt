package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

@Immutable
data class RadarScopeColors(
    val scopeBackgroundCenter: Color = Color(0xFF0A1922),
    val scopeBackgroundEdge: Color = RadarVoid,
    val gridRing: Color = Color(0xFF173D35),
    val gridRingOuter: Color = Color(0xFF215E4F),
    val gridAxis: Color = Color(0xFF12302B),
    val sweepLeading: Color = PhosphorGreen,
    val sweepTrail: Color = Color(0x5522E58B),
    val altitudeHigh: Color = TelemetryCyan,
    val altitudeMid: Color = PhosphorGreen,
    val altitudeLow: Color = ApproachAmber,
    val altitudeGround: Color = GroundSlate,
    val emergency: Color = AlertCoral,
    val targetLock: Color = ApproachAmber,
    val labelBackground: Color = Color(0xCC060D14)
)

val LocalRadarScopeColors = staticCompositionLocalOf { RadarScopeColors() }

private val RadarDarkColorScheme = darkColorScheme(
    primary = PhosphorGreen,
    onPrimary = InkOnAccent,
    primaryContainer = PhosphorContainer,
    onPrimaryContainer = PhosphorGreen,
    secondary = TelemetryCyan,
    onSecondary = InkOnAccent,
    secondaryContainer = TelemetryCyanContainer,
    onSecondaryContainer = TelemetryCyan,
    tertiary = ApproachAmber,
    onTertiary = InkOnAccent,
    tertiaryContainer = ApproachAmberContainer,
    onTertiaryContainer = ApproachAmber,
    error = AlertCoral,
    onError = InkPrimary,
    errorContainer = AlertCoralContainer,
    onErrorContainer = AlertCoral,
    background = RadarVoid,
    onBackground = InkPrimary,
    surface = RadarDeep,
    onSurface = InkPrimary,
    surfaceVariant = RadarSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = RadarVoid,
    surfaceContainerLow = RadarDeep,
    surfaceContainer = RadarSurface,
    surfaceContainerHigh = RadarSurfaceHigh,
    surfaceContainerHighest = Color(0xFF1D2F42),
    outline = RadarOutline,
    outlineVariant = Color(0xFF162636)
)

private val RadarShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SkyScopeTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalRadarScopeColors provides RadarScopeColors()) {
        MaterialTheme(
            colorScheme = RadarDarkColorScheme,
            typography = AppTypography,
            shapes = RadarShapes,
            content = content
        )
    }
}
