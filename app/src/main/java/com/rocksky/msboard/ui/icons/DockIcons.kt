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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MenuIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        drawLine(tint, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.84f, h * 0.28f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.72f), Offset(w * 0.84f, h * 0.72f), sw, StrokeCap.Round)
    }
}

@Composable
fun SettingsIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        drawCircle(tint, radius = w * 0.14f, center = c, style = Stroke(width = w * 0.085f))
        drawCircle(tint, radius = w * 0.30f, center = c, style = Stroke(width = w * 0.085f))
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            val x1 = (c.x + w * 0.28f * kotlin.math.cos(a)).toFloat()
            val y1 = (c.y + w * 0.28f * kotlin.math.sin(a)).toFloat()
            val x2 = (c.x + w * 0.40f * kotlin.math.cos(a)).toFloat()
            val y2 = (c.y + w * 0.40f * kotlin.math.sin(a)).toFloat()
            drawLine(tint, Offset(x1, y1), Offset(x2, y2), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun UndoIcon(tint: Color, modifier: Modifier = Modifier.size(21.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        val path = Path().apply {
            moveTo(w * 0.26f, h * 0.42f)
            lineTo(w * 0.64f, h * 0.42f)
            cubicTo(w * 0.84f, h * 0.42f, w * 0.84f, h * 0.76f, w * 0.62f, h * 0.76f)
            lineTo(w * 0.36f, h * 0.76f)
        }
        drawPath(path, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.22f, h * 0.42f), Offset(w * 0.38f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.22f, h * 0.42f), Offset(w * 0.38f, h * 0.58f), sw, StrokeCap.Round)
    }
}

@Composable
fun RedoIcon(tint: Color, modifier: Modifier = Modifier.size(21.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        val path = Path().apply {
            moveTo(w * 0.74f, h * 0.42f)
            lineTo(w * 0.36f, h * 0.42f)
            cubicTo(w * 0.16f, h * 0.42f, w * 0.16f, h * 0.76f, w * 0.38f, h * 0.76f)
            lineTo(w * 0.64f, h * 0.76f)
        }
        drawPath(path, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.78f, h * 0.42f), Offset(w * 0.62f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.42f), Offset(w * 0.62f, h * 0.58f), sw, StrokeCap.Round)
    }
}

@Composable
fun SelectCursorIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.24f, h * 0.78f)
            lineTo(w * 0.44f, h * 0.60f)
            lineTo(w * 0.62f, h * 0.86f)
            lineTo(w * 0.72f, h * 0.80f)
            lineTo(w * 0.54f, h * 0.54f)
            lineTo(w * 0.78f, h * 0.50f)
            close()
        }
        drawPath(path, tint, style = Stroke(width = w * 0.085f, join = StrokeJoin.Round))
    }
}

@Composable
fun PenToolIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.72f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.28f)
            lineTo(w * 0.34f, h * 0.80f)
            lineTo(w * 0.16f, h * 0.84f)
            lineTo(w * 0.20f, h * 0.66f)
            close()
        }
        drawPath(path, tint, style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.60f, h * 0.26f), Offset(w * 0.74f, h * 0.40f), w * 0.07f)
    }
}

@Composable
fun EraserToolIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.46f, h * 0.18f)
            lineTo(w * 0.82f, h * 0.54f)
            lineTo(w * 0.52f, h * 0.84f)
            lineTo(w * 0.24f, h * 0.84f)
            lineTo(w * 0.14f, h * 0.72f)
            close()
        }
        drawPath(path, tint, style = Stroke(width = w * 0.085f, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.34f, h * 0.42f), Offset(w * 0.64f, h * 0.72f), w * 0.07f)
    }
}

@Composable
fun ShapesToolIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(tint, radius = w * 0.21f, center = Offset(w * 0.35f, h * 0.38f), style = Stroke(width = w * 0.08f))
        drawRect(tint, topLeft = Offset(w * 0.44f, h * 0.44f), size = Size(w * 0.38f, h * 0.38f), style = Stroke(width = w * 0.08f))
    }
}

@Composable
fun Cube3DIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.08f
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.82f, h * 0.32f)
            lineTo(w * 0.82f, h * 0.68f)
            lineTo(w * 0.50f, h * 0.86f)
            lineTo(w * 0.18f, h * 0.68f)
            lineTo(w * 0.18f, h * 0.32f)
            close()
        }
        drawPath(path, tint, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.18f, h * 0.32f), Offset(w * 0.50f, h * 0.50f), sw)
        drawLine(tint, Offset(w * 0.82f, h * 0.32f), Offset(w * 0.50f, h * 0.50f), sw)
        drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.86f), sw)
    }
}

@Composable
fun GeometryToolIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.085f
        drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.24f, h * 0.82f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.76f, h * 0.82f), sw, StrokeCap.Round)
        drawArc(
            color = tint,
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.34f),
            size = Size(w * 0.56f, h * 0.40f),
            style = Stroke(width = sw * 0.85f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun InsertPlusBoxIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.085f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.12f),
            style = Stroke(width = sw)
        )
        drawLine(tint, Offset(w * 0.50f, h * 0.32f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), sw, StrokeCap.Round)
    }
}

@Composable
fun MoreDotsIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = w * 0.08f
        drawCircle(tint, r, Offset(w * 0.24f, h * 0.50f))
        drawCircle(tint, r, Offset(w * 0.50f, h * 0.50f))
        drawCircle(tint, r, Offset(w * 0.76f, h * 0.50f))
    }
}

@Composable
fun AiChipIcon(tint: Color, modifier: Modifier = Modifier.size(28.dp)) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.075f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.22f, h * 0.22f),
            size = Size(w * 0.56f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.10f),
            style = Stroke(width = sw)
        )
        // Pins
        for (f in listOf(0.36f, 0.50f, 0.64f)) {
            drawLine(tint, Offset(w * f, h * 0.10f), Offset(w * f, h * 0.22f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * f, h * 0.78f), Offset(w * f, h * 0.90f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.10f, h * f), Offset(w * 0.22f, h * f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.78f, h * f), Offset(w * 0.90f, h * f), sw, StrokeCap.Round)
        }
        val textLayout = measurer.measure(
            text = "Ai",
            style = TextStyle(color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        )
        drawText(
            textLayoutResult = textLayout,
            topLeft = Offset((w - textLayout.size.width) / 2f, (h - textLayout.size.height) / 2f)
        )
    }
}
