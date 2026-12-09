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
import androidx.compose.ui.graphics.PathEffect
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
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.utils.ShapeUtils
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MenuIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.105f).coerceAtLeast(2f)
        drawRoundRect(tint.copy(alpha = 0.12f), Offset(w * 0.10f, h * 0.14f), Size(w * 0.80f, h * 0.72f), CornerRadius(w * 0.18f))
        drawLine(tint, Offset(w * 0.22f, h * 0.31f), Offset(w * 0.78f, h * 0.31f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.22f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.22f, h * 0.69f), Offset(w * 0.78f, h * 0.69f), sw, StrokeCap.Round)
    }
}

@Composable
fun SettingsIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val c = Offset(w * 0.5f, h * 0.5f); val sw = (w * 0.09f).coerceAtLeast(1.8f)
        drawCircle(tint.copy(alpha = 0.14f), radius = w * 0.30f, center = c)
        drawCircle(tint, radius = w * 0.29f, center = c, style = Stroke(width = sw))
        drawCircle(Color.White, radius = w * 0.12f, center = c)
        drawCircle(tint, radius = w * 0.13f, center = c, style = Stroke(width = sw * 0.9f))
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            drawLine(
                tint,
                Offset((c.x + w * 0.29f * cos(a)).toFloat(), (c.y + w * 0.29f * sin(a)).toFloat()),
                Offset((c.x + w * 0.42f * cos(a)).toFloat(), (c.y + w * 0.42f * sin(a)).toFloat()),
                strokeWidth = sw * 1.05f, cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun UndoIcon(tint: Color, sizeDp: Dp = 19.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.105f).coerceAtLeast(2f)
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.40f); lineTo(w * 0.62f, h * 0.40f)
            cubicTo(w * 0.85f, h * 0.40f, w * 0.85f, h * 0.76f, w * 0.60f, h * 0.76f)
            lineTo(w * 0.36f, h * 0.76f)
        }
        drawPath(path, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val head = Path().apply {
            moveTo(w * 0.18f, h * 0.40f); lineTo(w * 0.38f, h * 0.23f); lineTo(w * 0.38f, h * 0.57f); close()
        }
        drawPath(head, tint)
    }
}

@Composable
fun RedoIcon(tint: Color, sizeDp: Dp = 19.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.105f).coerceAtLeast(2f)
        val path = Path().apply {
            moveTo(w * 0.76f, h * 0.40f); lineTo(w * 0.38f, h * 0.40f)
            cubicTo(w * 0.15f, h * 0.40f, w * 0.15f, h * 0.76f, w * 0.40f, h * 0.76f)
            lineTo(w * 0.64f, h * 0.76f)
        }
        drawPath(path, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val head = Path().apply {
            moveTo(w * 0.82f, h * 0.40f); lineTo(w * 0.62f, h * 0.23f); lineTo(w * 0.62f, h * 0.57f); close()
        }
        drawPath(head, tint)
    }
}

@Composable
fun SelectCursorIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.09f).coerceAtLeast(1.8f)
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.14f); lineTo(w * 0.24f, h * 0.78f)
            lineTo(w * 0.44f, h * 0.60f); lineTo(w * 0.62f, h * 0.86f)
            lineTo(w * 0.72f, h * 0.80f); lineTo(w * 0.54f, h * 0.54f)
            lineTo(w * 0.78f, h * 0.50f); close()
        }
        drawPath(path, tint.copy(alpha = 0.18f))
        drawPath(path, tint, style = Stroke(width = sw, join = StrokeJoin.Round))
    }
}

@Composable
fun PenToolIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.088f).coerceAtLeast(1.8f)
        val body = Path().apply {
            moveTo(w * 0.70f, h * 0.14f); lineTo(w * 0.86f, h * 0.30f)
            lineTo(w * 0.36f, h * 0.80f); lineTo(w * 0.16f, h * 0.84f)
            lineTo(w * 0.20f, h * 0.64f); close()
        }
        drawPath(body, tint.copy(alpha = 0.18f))
        drawPath(body, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.58f, h * 0.26f), Offset(w * 0.74f, h * 0.42f), sw)
        drawCircle(tint, w * 0.055f, Offset(w * 0.17f, h * 0.83f))
    }
}

@Composable
fun EraserToolIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.088f).coerceAtLeast(1.8f)
        val body = Path().apply {
            moveTo(w * 0.48f, h * 0.16f); lineTo(w * 0.84f, h * 0.52f)
            lineTo(w * 0.54f, h * 0.82f); lineTo(w * 0.24f, h * 0.82f)
            lineTo(w * 0.14f, h * 0.70f); close()
        }
        drawPath(body, tint.copy(alpha = 0.18f))
        drawPath(body, tint, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.34f, h * 0.40f), Offset(w * 0.66f, h * 0.70f), sw)
        drawLine(tint, Offset(w * 0.22f, h * 0.84f), Offset(w * 0.84f, h * 0.84f), sw, StrokeCap.Round)
    }
}

@Composable
fun ShapesToolIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.085f).coerceAtLeast(1.8f)
        drawCircle(tint.copy(alpha = 0.16f), radius = w * 0.21f, center = Offset(w * 0.34f, h * 0.36f))
        drawCircle(tint, radius = w * 0.21f, center = Offset(w * 0.34f, h * 0.36f), style = Stroke(width = sw))
        drawRoundRect(tint.copy(alpha = 0.20f), Offset(w * 0.44f, h * 0.44f), Size(w * 0.40f, h * 0.40f), CornerRadius(w * 0.08f))
        drawRoundRect(tint, Offset(w * 0.44f, h * 0.44f), Size(w * 0.40f, h * 0.40f), CornerRadius(w * 0.08f), style = Stroke(width = sw))
    }
}

@Composable
fun Cube3DIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.085f).coerceAtLeast(1.8f)
        val hex = Path().apply {
            moveTo(w * 0.50f, h * 0.14f); lineTo(w * 0.84f, h * 0.32f)
            lineTo(w * 0.84f, h * 0.68f); lineTo(w * 0.50f, h * 0.86f)
            lineTo(w * 0.16f, h * 0.68f); lineTo(w * 0.16f, h * 0.32f); close()
        }
        val topFace = Path().apply {
            moveTo(w * 0.50f, h * 0.14f); lineTo(w * 0.84f, h * 0.32f)
            lineTo(w * 0.50f, h * 0.50f); lineTo(w * 0.16f, h * 0.32f); close()
        }
        drawPath(topFace, tint.copy(alpha = 0.22f))
        drawPath(hex, tint, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.16f, h * 0.32f), Offset(w * 0.50f, h * 0.50f), sw)
        drawLine(tint, Offset(w * 0.84f, h * 0.32f), Offset(w * 0.50f, h * 0.50f), sw)
        drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.86f), sw)
    }
}

@Composable
fun GeometryToolIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.09f).coerceAtLeast(1.8f)
        drawCircle(tint.copy(alpha = 0.20f), w * 0.11f, Offset(w * 0.50f, h * 0.20f))
        drawCircle(tint, w * 0.10f, Offset(w * 0.50f, h * 0.20f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.45f, h * 0.28f), Offset(w * 0.22f, h * 0.84f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.55f, h * 0.28f), Offset(w * 0.78f, h * 0.84f), sw, StrokeCap.Round)
        drawArc(
            color = tint, startAngle = 22f, sweepAngle = 136f, useCenter = false,
            topLeft = Offset(w * 0.20f, h * 0.36f), size = Size(w * 0.60f, h * 0.38f),
            style = Stroke(width = sw * 0.85f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun InsertPlusBoxIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.088f).coerceAtLeast(1.8f)
        drawRoundRect(tint.copy(alpha = 0.15f), Offset(w * 0.15f, h * 0.15f), Size(w * 0.70f, h * 0.70f), CornerRadius(w * 0.16f))
        drawRoundRect(tint, Offset(w * 0.15f, h * 0.15f), Size(w * 0.70f, h * 0.70f), CornerRadius(w * 0.16f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.50f, h * 0.32f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), sw, StrokeCap.Round)
    }
}

@Composable
fun MoreDotsIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val r = w * 0.095f
        drawRoundRect(tint.copy(alpha = 0.14f), Offset(w * 0.10f, h * 0.28f), Size(w * 0.80f, h * 0.44f), CornerRadius(w * 0.20f))
        drawCircle(tint, r, Offset(w * 0.25f, h * 0.50f))
        drawCircle(tint, r, Offset(w * 0.50f, h * 0.50f))
        drawCircle(tint, r, Offset(w * 0.75f, h * 0.50f))
    }
}

@Composable
fun AiChipIcon(tint: Color, sizeDp: Dp = 24.dp) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.08f).coerceAtLeast(1.6f)
        drawRoundRect(tint.copy(alpha = 0.20f), Offset(w * 0.22f, h * 0.22f), Size(w * 0.56f, h * 0.56f), CornerRadius(w * 0.12f))
        drawRoundRect(tint, Offset(w * 0.22f, h * 0.22f), Size(w * 0.56f, h * 0.56f), CornerRadius(w * 0.12f), style = Stroke(sw))
        for (f in listOf(0.36f, 0.50f, 0.64f)) {
            drawLine(tint, Offset(w * f, h * 0.09f), Offset(w * f, h * 0.22f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * f, h * 0.78f), Offset(w * f, h * 0.91f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.09f, h * f), Offset(w * 0.22f, h * f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.78f, h * f), Offset(w * 0.91f, h * f), sw, StrokeCap.Round)
        }
        val textLayout = measurer.measure("Ai", style = TextStyle(color = tint, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold))
        drawText(textLayout, topLeft = Offset((w - textLayout.size.width) / 2f, (h - textLayout.size.height) / 2f))
    }
}

@Composable
fun ShapePreviewIcon(kindIndex: Int, tint: Color, sizeDp: Dp = 20.dp) {
    val kind = ShapeKind.entries.getOrElse(kindIndex) { ShapeKind.RECTANGLE }
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.09f).coerceAtLeast(1.8f)
        if (kind == ShapeKind.AUTO) {
            drawCircle(tint.copy(alpha = 0.15f), w * 0.28f, Offset(w * 0.5f, h * 0.5f))
            drawCircle(tint, w * 0.28f, Offset(w * 0.5f, h * 0.5f), style = Stroke(sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))))
            drawCircle(tint, w * 0.09f, Offset(w * 0.78f, h * 0.22f))
            return@Canvas
        }
        val (startPt, endPt) = when (kind) {
            ShapeKind.LINE, ShapeKind.DASHED_LINE, ShapeKind.ARROW, ShapeKind.DOUBLE_ARROW ->
                Offset(w * 0.16f, h * 0.84f) to Offset(w * 0.84f, h * 0.16f)
            ShapeKind.RECTANGLE, ShapeKind.ROUNDED_RECT, ShapeKind.ELLIPSE, ShapeKind.PARALLELOGRAM,
            ShapeKind.TRAPEZOID, ShapeKind.SPEECH_BUBBLE, ShapeKind.CLOUD, ShapeKind.CUBOID_3D ->
                Offset(w * 0.12f, h * 0.24f) to Offset(w * 0.88f, h * 0.76f)
            else ->
                Offset(w * 0.16f, h * 0.16f) to Offset(w * 0.84f, h * 0.84f)
        }
        val pts = ShapeUtils.buildShapePoints(kind, startPt, endPt)
        if (pts.size >= 2) {
            val p = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
            }
            val dash = if (kind == ShapeKind.DASHED_LINE) PathEffect.dashPathEffect(floatArrayOf(6f, 5f)) else null
            drawPath(p, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
        }
    }
}

@Composable
fun TrashVectorIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.09f).coerceAtLeast(1.8f)
        drawRoundRect(tint.copy(alpha = 0.16f), Offset(w * 0.28f, h * 0.28f), Size(w * 0.44f, h * 0.56f), CornerRadius(w * 0.08f))
        drawLine(tint, Offset(w * 0.20f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), sw, StrokeCap.Round)
        drawRoundRect(tint, Offset(w * 0.28f, h * 0.28f), Size(w * 0.44f, h * 0.56f), CornerRadius(w * 0.08f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.40f, h * 0.17f), Offset(w * 0.60f, h * 0.17f), sw, StrokeCap.Round)
    }
}

@Composable
fun ExportDocIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.09f).coerceAtLeast(1.8f)
        drawRoundRect(tint.copy(alpha = 0.15f), Offset(w * 0.22f, h * 0.14f), Size(w * 0.56f, h * 0.72f), CornerRadius(w * 0.12f))
        drawRoundRect(tint, Offset(w * 0.22f, h * 0.14f), Size(w * 0.56f, h * 0.72f), CornerRadius(w * 0.12f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.36f, h * 0.54f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.64f, h * 0.54f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
    }
}

@Composable
fun RulerVectorIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.088f).coerceAtLeast(1.8f)
        drawRoundRect(tint.copy(alpha = 0.16f), Offset(w * 0.10f, h * 0.32f), Size(w * 0.80f, h * 0.36f), CornerRadius(w * 0.08f))
        drawRoundRect(tint, Offset(w * 0.10f, h * 0.32f), Size(w * 0.80f, h * 0.36f), CornerRadius(w * 0.08f), style = Stroke(sw))
        for (i in 1..4) drawLine(tint, Offset(w * (0.12f + i * 0.15f), h * 0.32f), Offset(w * (0.12f + i * 0.15f), h * 0.48f), sw * 0.75f, StrokeCap.Round)
    }
}

@Composable
fun SpotlightVectorIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.09f).coerceAtLeast(1.8f)
        drawCircle(tint.copy(alpha = 0.18f), w * 0.34f, Offset(w * 0.5f, h * 0.5f))
        drawCircle(tint, w * 0.34f, Offset(w * 0.5f, h * 0.5f), style = Stroke(sw))
        drawCircle(tint, w * 0.14f, Offset(w * 0.5f, h * 0.5f))
    }
}

@Composable
fun SplitVectorIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.088f).coerceAtLeast(1.8f)
        drawRoundRect(tint.copy(alpha = 0.16f), Offset(w * 0.12f, h * 0.18f), Size(w * 0.38f, h * 0.64f), CornerRadius(w * 0.08f))
        drawRoundRect(tint, Offset(w * 0.12f, h * 0.18f), Size(w * 0.76f, h * 0.64f), CornerRadius(w * 0.10f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.82f), sw)
    }
}

@Composable
fun ClearBoardIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.088f).coerceAtLeast(1.8f)
        drawRoundRect(tint.copy(alpha = 0.14f), Offset(w * 0.10f, h * 0.16f), Size(w * 0.72f, h * 0.56f), CornerRadius(w * 0.10f))
        drawRoundRect(tint, Offset(w * 0.10f, h * 0.16f), Size(w * 0.72f, h * 0.56f), CornerRadius(w * 0.10f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.24f, h * 0.72f), Offset(w * 0.18f, h * 0.86f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.46f, h * 0.72f), Offset(w * 0.46f, h * 0.84f), sw, StrokeCap.Round)
        val cx = w * 0.74f; val cy = h * 0.70f; val cr = w * 0.20f
        drawCircle(Color.White, radius = cr + sw * 0.45f, center = Offset(cx, cy))
        drawCircle(Color(0xFFEF4444).copy(alpha = 0.16f), radius = cr, center = Offset(cx, cy))
        drawCircle(Color(0xFFEF4444), radius = cr, center = Offset(cx, cy), style = Stroke(sw * 0.9f))
        val xr = cr * 0.50f
        drawLine(Color(0xFFEF4444), Offset(cx - xr, cy - xr), Offset(cx + xr, cy + xr), sw, StrokeCap.Round)
        drawLine(Color(0xFFEF4444), Offset(cx + xr, cy - xr), Offset(cx - xr, cy + xr), sw, StrokeCap.Round)
    }
}

@Composable
fun ChevronLeftIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.135f).coerceAtLeast(2.2f)
        val p = Path().apply { moveTo(w * 0.64f, h * 0.22f); lineTo(w * 0.34f, h * 0.50f); lineTo(w * 0.64f, h * 0.78f) }
        drawPath(p, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ChevronRightIcon(tint: Color, sizeDp: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.135f).coerceAtLeast(2.2f)
        val p = Path().apply { moveTo(w * 0.36f, h * 0.22f); lineTo(w * 0.66f, h * 0.50f); lineTo(w * 0.36f, h * 0.78f) }
        drawPath(p, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun PlusPageIcon(tint: Color, sizeDp: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width; val h = size.height; val sw = (w * 0.125f).coerceAtLeast(2.4f)
        drawLine(tint, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.78f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.22f, h * 0.50f), Offset(w * 0.78f, h * 0.50f), sw, StrokeCap.Round)
    }
}
