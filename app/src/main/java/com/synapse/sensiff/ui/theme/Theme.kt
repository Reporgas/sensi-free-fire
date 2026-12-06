package com.synapse.sensiff.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgObsidian = Color(0xFF0B0D12)
val SurfaceCard = Color(0xFF141821)
val SurfaceElevated = Color(0xFF1C2230)
val AccentFlame = Color(0xFFFF6B00)
val AccentCyan = Color(0xFF00E5FF)
val ReverseEmerald = Color(0xFF00E676)
val DangerRed = Color(0xFFFF4D4F)
val TextPrimary = Color(0xFFF5F7FA)
val TextSecondary = Color(0xFF9AA4B5)

private val DarkColors = darkColorScheme(
    primary = AccentFlame,
    onPrimary = Color.White,
    secondary = AccentCyan,
    onSecondary = BgObsidian,
    tertiary = ReverseEmerald,
    background = BgObsidian,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = DangerRed
)

@Composable
fun SynapseSensiFFTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
