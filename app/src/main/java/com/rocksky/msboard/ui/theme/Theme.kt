package com.rocksky.msboard.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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

    // iOS 27 3D Liquid Glass tokens
    val LiquidGlassFill = Brush.verticalGradient(
        colors = listOf(
            Color(0xFAFFFFFF),
            Color(0xECEDF4FF),
            Color(0xF6FFFFFF)
        )
    )
    val LiquidGlassActiveFill = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFE8F1FF),
            Color(0xFFD5E5FF),
            Color(0xFFEAF2FF)
        )
    )
    val LiquidGlassBorder = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFFFFFF),
            Color(0x88CBD5E1),
            Color(0xDDFFFFFF)
        )
    )
    val LiquidGlassActiveBorder = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF93C5FD),
            Color(0xFF3B82F6),
            Color(0xFFBFDBFE)
        )
    )
}

fun Modifier.liquidGlass3D(
    cornerRadius: Dp = 18.dp,
    elevation: Dp = 16.dp,
    active: Boolean = false
): Modifier {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val fill = if (active) MsColors.LiquidGlassActiveFill else MsColors.LiquidGlassFill
    val border = if (active) MsColors.LiquidGlassActiveBorder else MsColors.LiquidGlassBorder
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color(0x300F172A),
            spotColor = if (active) Color(0x382563EB) else Color(0x280F172A)
        )
        .clip(shape)
        .background(fill)
        .drawBehind {
            // Top 3D specular rim highlight
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xCCFFFFFF), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.42f
                ),
                cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
            )
            // Subtle bottom inner rim for 3D glass thickness
            drawLine(
                color = Color(0x66CBD5E1),
                start = Offset(cornerRadius.toPx() * 0.5f, size.height - 1.5f),
                end = Offset(size.width - cornerRadius.toPx() * 0.5f, size.height - 1.5f),
                strokeWidth = 1.5f
            )
        }
        .border(1.25.dp, border, shape)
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
