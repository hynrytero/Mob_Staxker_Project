package dev.rosewood.rosestacker.console.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val RosePrimary = Color(0xFFE11D48)
val RosePrimaryContainer = Color(0xFFFFF1F2)
val RoseOnPrimaryContainer = Color(0xFF9F1239)

val SlateCanvas = Color(0xFFF8FAFC)
val SlateSurface = Color(0xFFFFFFFF)
val SlateSurfaceAlt = Color(0xFFF1F5F9)
val SlateBorder = Color(0xFFE2E8F0)
val SlateInk = Color(0xFF0F172A)
val SlateMuted = Color(0xFF64748B)
val SlateSubtle = Color(0xFF94A3B8)

val EmeraldText = Color(0xFF15803D)
val EmeraldSurface = Color(0xFFF0FDF4)
val AmberText = Color(0xFFB45309)
val CrimsonText = Color(0xFFBE123C)
val CrimsonSurface = Color(0xFFFFF1F2)
val TerminalBg = Color(0xFF0F172A)

private val RoseLightColorScheme = lightColorScheme(
    primary = RosePrimary,
    onPrimary = Color.White,
    primaryContainer = RosePrimaryContainer,
    onPrimaryContainer = RoseOnPrimaryContainer,
    secondary = Color(0xFF334155),
    onSecondary = Color.White,
    secondaryContainer = SlateSurfaceAlt,
    onSecondaryContainer = SlateInk,
    background = SlateCanvas,
    onBackground = SlateInk,
    surface = SlateSurface,
    onSurface = SlateInk,
    surfaceVariant = SlateSurfaceAlt,
    onSurfaceVariant = SlateMuted,
    outline = SlateBorder,
    outlineVariant = SlateBorder,
)

@Composable
fun RoseStackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RoseLightColorScheme,
        content = content,
    )
}
