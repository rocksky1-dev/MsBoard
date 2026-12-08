package com.rocksky.msboard.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object MsColors {
    val CanvasWhite = Color(0xFFFFFFFF)
    val DockSurface = Color(0xFFFDFEFF)
    val DockBorder = Color(0xFFE2E8F0)
    val SelectBlueBg = Color(0xFFE8F1FF)
    val SelectBlue = Color(0xFF2563EB)
    val InkDark = Color(0xFF0F172A)
    val TextMuted = Color(0xFF64748B)
    val AiPurpleStart = Color(0xFF7C3AED)
    val AiPurpleEnd = Color(0xFF9333EA)
    val NeonGreen = Color(0xFF4ADE80)
    val DeepSpace = Color(0xFF070B14)
    val DangerRed = Color(0xFFEF4444)
    val LightBlue = Color(0xFF38BDF8)
}

private val MsLightScheme = lightColorScheme(
    primary = MsColors.SelectBlue,
    secondary = MsColors.AiPurpleStart,
    background = MsColors.CanvasWhite,
    surface = MsColors.DockSurface,
    onPrimary = Color.White,
    onBackground = MsColors.InkDark,
    onSurface = MsColors.InkDark
)

@Composable
fun MsBoardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MsLightScheme,
        content = content
    )
}
