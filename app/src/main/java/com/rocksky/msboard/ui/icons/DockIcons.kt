package com.rocksky.msboard.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MenuIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        drawLine(tint, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.84f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.72f), Offset(w * 0.84f, h * 0.72f), sw, StrokeCap.Round)
    }
}

@Composable
fun SettingsIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val c = Offset(w * 0.5f, h * 0.5f)
        drawCircle(tint, radius = w * 0.14f, center = c, style = Stroke(width = w * 0.085f))
        drawCircle(tint, radius = w * 0.30f, center = c, style = Stroke(width = w * 0.085f))
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            drawLine(
                tint,
                Offset((c.x + w * 0.28f * cos(a)).toFloat(), (c.y + w * 0.28f * sin(a)).toFloat()),
                Offset((c.x + w * 0.40f * cos(a)).toFloat(), (c.y + w * 0.40f * sin(a)).toFloat()),
                strokeWidth = w * 0.09f, cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun UndoIcon(tint: Color, sizeDp: Dp = 19.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        val path = Path().apply {
            moveTo(w * 0.26f, h * 0.42f); lineTo(w * 0.64f, h * 0.42f)
            cubicTo(w * 0.84f, h * 0.42f, w * 0.84f, h * 0.76f, w * 0.62f, h * 0.76f)
            lineTo(w * 0.36f, h * 0.76f)
        }
        drawPath(path, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.22f, h * 0.42f), Offset(w * 0.38f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.22f, h * 0.42f), Offset(w * 0.38f, h * 0.58f), sw, StrokeCap.Round)
    }
}

@Composable
fun RedoIcon(tint: Color, sizeDp: Dp = 19.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        val path = Path().apply {
            moveTo(w * 0.74f, h * 0.42f); lineTo(w * 0.36f, h * 0.42f)
            cubicTo(w * 0.16f, h * 0.42f, w * 0.16f, h * 0.76f, w * 0.38f, h * 0.76f)
            lineTo(w * 0.64f, h * 0.76f)
        }
        drawPath(path, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.78f, h * 0.42f), Offset(w * 0.62f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.42f), Offset(w * 0.62f, h * 0.58f), sw, StrokeCap.Round)
    }
}

@Composable
fun SelectCursorIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.14f); lineTo(w * 0.24f, h * 0.78f)
            lineTo(w * 0.44f, h * 0.60f); lineTo(w * 0.62f, h * 0.86f)
            lineTo(w * 0.72f, h * 0.80f); lineTo(w * 0.54f, h * 0.54f)
            lineTo(w * 0.78f, h * 0.50f); close()
        }
        drawPath(path, tint, style = Stroke(width = w * 0.085f, join = StrokeJoin.Round))
    }
}

@Composable
fun PenToolIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height
        val path = Path().apply {
            moveTo(w * 0.72f, h * 0.14f); lineTo(w * 0.86f, h * 0.28f)
            lineTo(w * 0.34f, h * 0.80f); lineTo(w * 0.16f, h * 0.84f)
            lineTo(w * 0.20f, h * 0.66f); close()
        }
        drawPath(path, tint, style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.60f, h * 0.26f), Offset(w * 0.74f, h * 0.40f), w * 0.07f)
    }
}

@Composable
fun EraserToolIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height
        val path = Path().apply {
            moveTo(w * 0.46f, h * 0.18f); lineTo(w * 0.82f, h * 0.54f)
            lineTo(w * 0.52f, h * 0.84f); lineTo(w * 0.24f, h * 0.84f)
            lineTo(w * 0.14f, h * 0.72f); close()
        }
        drawPath(path, tint, style = Stroke(width = w * 0.085f, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.34f, h * 0.42f), Offset(w * 0.64f, h * 0.72f), w * 0.07f)
    }
}

@Composable
fun ShapesToolIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height
        drawCircle(tint, radius = w * 0.21f, center = Offset(w * 0.35f, h * 0.38f), style = Stroke(width = w * 0.08f))
        drawRect(tint, topLeft = Offset(w * 0.44f, h * 0.44f), size = Size(w * 0.38f, h * 0.38f), style = Stroke(width = w * 0.08f))
    }
}

@Composable
fun Cube3DIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = w * 0.08f
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.14f); lineTo(w * 0.82f, h * 0.32f)
            lineTo(w * 0.82f, h * 0.68f); lineTo(w * 0.50f, h * 0.86f)
            lineTo(w * 0.18f, h * 0.68f); lineTo(w * 0.18f, h * 0.32f); close()
        }
        drawPath(path, tint, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.18f, h * 0.32f), Offset(w * 0.50f, h * 0.50f), sw)
        drawLine(tint, Offset(w * 0.82f, h * 0.32f), Offset(w * 0.50f, h * 0.50f), sw)
        drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.86f), sw)
    }
}

@Composable
fun GeometryToolIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = w * 0.085f
        drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.24f, h * 0.82f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.76f, h * 0.82f), sw, StrokeCap.Round)
        drawArc(
            color = tint, startAngle = 25f, sweepAngle = 130f, useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.34f), size = Size(w * 0.56f, h * 0.40f),
            style = Stroke(width = sw * 0.85f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun InsertPlusBoxIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = w * 0.085f
        drawRoundRect(
            color = tint, topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f), cornerRadius = CornerRadius(w * 0.12f),
            style = Stroke(width = sw)
        )
        drawLine(tint, Offset(w * 0.50f, h * 0.32f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), sw, StrokeCap.Round)
    }
}

@Composable
fun MoreDotsIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val r = w * 0.08f
        drawCircle(tint, r, Offset(w * 0.24f, h * 0.50f))
        drawCircle(tint, r, Offset(w * 0.50f, h * 0.50f))
        drawCircle(tint, r, Offset(w * 0.76f, h * 0.50f))
    }
}

@Composable
fun AiChipIcon(tint: Color, sizeDp: Dp = 24.dp) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = w * 0.075f
        drawRoundRect(
            color = tint, topLeft = Offset(w * 0.22f, h * 0.22f),
            size = Size(w * 0.56f, h * 0.56f), cornerRadius = CornerRadius(w * 0.10f),
            style = Stroke(width = sw)
        )
        for (f in listOf(0.36f, 0.50f, 0.64f)) {
            drawLine(tint, Offset(w * f, h * 0.10f), Offset(w * f, h * 0.22f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * f, h * 0.78f), Offset(w * f, h * 0.90f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.10f, h * f), Offset(w * 0.22f, h * f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.78f, h * f), Offset(w * 0.90f, h * f), sw, StrokeCap.Round)
        }
        val textLayout = measurer.measure(
            text = "Ai",
            style = TextStyle(color = tint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        )
        drawText(textLayout, topLeft = Offset((w - textLayout.size.width) / 2f, (h - textLayout.size.height) / 2f))
    }
}

// Popover Action & Shape Vector Icons
@Composable
fun ShapePreviewIcon(kindIndex: Int, tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = w * 0.1f
        when (kindIndex) {
            0 -> drawCircle(tint, w * 0.3f, Offset(w * 0.5f, h * 0.5f), style = Stroke(sw)) // Auto
            1 -> drawLine(tint, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.82f, h * 0.18f), sw, StrokeCap.Round) // Line
            2 -> { // Arrow
                drawLine(tint, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.80f, h * 0.20f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.80f, h * 0.20f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.80f, h * 0.20f), Offset(w * 0.80f, h * 0.50f), sw, StrokeCap.Round)
            }
            3, 4 -> drawRoundRect(tint, Offset(w * 0.16f, h * 0.22f), Size(w * 0.68f, h * 0.56f), CornerRadius(if (kindIndex == 4) w * 0.18f else 0f), style = Stroke(sw))
            5, 6 -> drawOval(tint, Offset(w * 0.16f, if (kindIndex == 6) h * 0.25f else h * 0.16f), Size(w * 0.68f, if (kindIndex == 6) h * 0.50f else h * 0.68f), style = Stroke(sw))
            7 -> {
                val p = Path().apply { moveTo(w * 0.5f, h * 0.16f); lineTo(w * 0.84f, h * 0.82f); lineTo(w * 0.16f, h * 0.82f); close() }
                drawPath(p, tint, style = Stroke(sw, join = StrokeJoin.Round))
            }
            8 -> {
                val p = Path()
                for (i in 0..9) {
                    val r = if (i % 2 == 0) w * 0.38f else w * 0.18f
                    val a = -PI / 2.0 + i * PI / 5.0
                    val x = w * 0.5f + r * cos(a).toFloat()
                    val y = h * 0.5f + r * sin(a).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, tint, style = Stroke(sw, join = StrokeJoin.Round))
            }
            9 -> { // Speech bubble
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.18f), Size(w * 0.68f, h * 0.46f), CornerRadius(w * 0.12f), style = Stroke(sw))
                drawLine(tint, Offset(w * 0.32f, h * 0.64f), Offset(w * 0.24f, h * 0.82f), sw, StrokeCap.Round)
            }
            10 -> { // X-Y Axes
                drawLine(tint, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.86f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.14f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), sw, StrokeCap.Round)
            }
            11 -> { // Number Line
                drawLine(tint, Offset(w * 0.14f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), sw, StrokeCap.Round)
                for (t in listOf(0.24f, 0.50f, 0.76f)) drawLine(tint, Offset(w * t, h * 0.36f), Offset(w * t, h * 0.64f), sw, StrokeCap.Round)
            }
            12 -> { // 3D Cube
                drawRect(tint, Offset(w * 0.18f, h * 0.34f), Size(w * 0.48f, h * 0.48f), style = Stroke(sw))
                drawRect(tint, Offset(w * 0.34f, h * 0.18f), Size(w * 0.48f, h * 0.48f), style = Stroke(sw))
            }
            13 -> { // Cylinder
                drawOval(tint, Offset(w * 0.24f, h * 0.16f), Size(w * 0.52f, h * 0.20f), style = Stroke(sw))
                drawLine(tint, Offset(w * 0.24f, h * 0.26f), Offset(w * 0.24f, h * 0.74f), sw)
                drawLine(tint, Offset(w * 0.76f, h * 0.26f), Offset(w * 0.76f, h * 0.74f), sw)
                drawArc(tint, 0f, 180f, false, Offset(w * 0.24f, h * 0.64f), Size(w * 0.52f, h * 0.20f), style = Stroke(sw))
            }
            else -> { // Cone
                val p = Path().apply { moveTo(w * 0.50f, h * 0.16f); lineTo(w * 0.22f, h * 0.76f); lineTo(w * 0.78f, h * 0.76f); close() }
                drawPath(p, tint, style = Stroke(sw, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
fun TrashVectorIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        drawLine(tint, Offset(w * 0.20f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), sw, StrokeCap.Round)
        drawRect(tint, Offset(w * 0.28f, h * 0.28f), Size(w * 0.44f, h * 0.54f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.40f, h * 0.18f), Offset(w * 0.60f, h * 0.18f), sw, StrokeCap.Round)
    }
}

@Composable
fun ExportDocIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        drawRoundRect(tint, Offset(w * 0.22f, h * 0.14f), Size(w * 0.56f, h * 0.72f), CornerRadius(w * 0.10f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.36f, h * 0.54f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.64f, h * 0.54f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
    }
}

@Composable
fun RulerVectorIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height
        drawRect(tint, Offset(w * 0.12f, h * 0.32f), Size(w * 0.76f, h * 0.36f), style = Stroke(w * 0.085f))
        for (i in 1..4) drawLine(tint, Offset(w * (0.12f + i * 0.15f), h * 0.32f), Offset(w * (0.12f + i * 0.15f), h * 0.48f), w * 0.06f)
    }
}

@Composable
fun SpotlightVectorIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height
        drawCircle(tint, w * 0.34f, Offset(w * 0.5f, h * 0.5f), style = Stroke(w * 0.085f))
        drawCircle(tint.copy(alpha = 0.4f), w * 0.16f, Offset(w * 0.5f, h * 0.5f))
    }
}

@Composable
fun SplitVectorIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height
        drawRoundRect(tint, Offset(w * 0.14f, h * 0.20f), Size(w * 0.72f, h * 0.60f), CornerRadius(w * 0.08f), style = Stroke(w * 0.085f))
        drawLine(tint, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.80f), w * 0.085f)
    }
}
