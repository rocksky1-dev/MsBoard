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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun CloseXIcon(tint: Color, size: Dp = 14.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val s = (w * 0.145f).coerceAtLeast(1.8f)
        drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), s, StrokeCap.Round)
    }
}

@Composable
fun SizePlusIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.11f).coerceAtLeast(1.6f)
        drawCircle(tint.copy(alpha = 0.16f), w * 0.34f, Offset(w * 0.44f, w * 0.44f))
        drawCircle(tint, w * 0.34f, Offset(w * 0.44f, w * 0.44f), style = Stroke(s))
        drawLine(tint, Offset(w * 0.68f, w * 0.68f), Offset(w * 0.88f, w * 0.88f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.30f, w * 0.44f), Offset(w * 0.58f, w * 0.44f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.44f, w * 0.30f), Offset(w * 0.44f, w * 0.58f), s, StrokeCap.Round)
    }
}

@Composable
fun SizeMinusIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.11f).coerceAtLeast(1.6f)
        drawCircle(tint.copy(alpha = 0.16f), w * 0.34f, Offset(w * 0.44f, w * 0.44f))
        drawCircle(tint, w * 0.34f, Offset(w * 0.44f, w * 0.44f), style = Stroke(s))
        drawLine(tint, Offset(w * 0.68f, w * 0.68f), Offset(w * 0.88f, w * 0.88f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.30f, w * 0.44f), Offset(w * 0.58f, w * 0.44f), s, StrokeCap.Round)
    }
}

@Composable
fun DuplicateIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawRoundRect(tint.copy(alpha = 0.16f), Offset(w * 0.16f, w * 0.30f), Size(w * 0.52f, w * 0.52f), CornerRadius(w * 0.12f))
        drawRoundRect(tint, Offset(w * 0.16f, w * 0.30f), Size(w * 0.52f, w * 0.52f), CornerRadius(w * 0.12f), style = Stroke(s))
        drawRoundRect(tint, Offset(w * 0.34f, w * 0.16f), Size(w * 0.50f, w * 0.50f), CornerRadius(w * 0.12f), style = Stroke(s))
    }
}

@Composable
fun LockStateIcon(locked: Boolean, tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.11f).coerceAtLeast(1.6f)
        drawRoundRect(tint.copy(alpha = 0.18f), Offset(w * 0.22f, w * 0.44f), Size(w * 0.56f, w * 0.42f), CornerRadius(w * 0.12f))
        drawRoundRect(tint, Offset(w * 0.22f, w * 0.44f), Size(w * 0.56f, w * 0.42f), CornerRadius(w * 0.12f), style = Stroke(s))
        if (locked) {
            drawArc(tint, 180f, 180f, false, Offset(w * 0.32f, w * 0.14f), Size(w * 0.36f, w * 0.48f), style = Stroke(s, cap = StrokeCap.Round))
        } else {
            drawArc(tint, 180f, 140f, false, Offset(w * 0.32f, w * 0.12f), Size(w * 0.36f, w * 0.48f), style = Stroke(s, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun RecolorPaletteIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawCircle(tint.copy(alpha = 0.16f), w * 0.36f, Offset(w * 0.5f, w * 0.5f))
        drawCircle(tint, w * 0.36f, Offset(w * 0.5f, w * 0.5f), style = Stroke(s))
        drawCircle(tint, w * 0.13f, Offset(w * 0.5f, w * 0.5f))
    }
}

@Composable
fun CopyIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawRoundRect(tint.copy(alpha = 0.16f), Offset(w * 0.26f, w * 0.22f), Size(w * 0.50f, w * 0.60f), CornerRadius(w * 0.10f))
        drawRoundRect(tint, Offset(w * 0.26f, w * 0.22f), Size(w * 0.50f, w * 0.60f), CornerRadius(w * 0.10f), style = Stroke(s))
        drawLine(tint, Offset(w * 0.40f, w * 0.42f), Offset(w * 0.64f, w * 0.42f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.40f, w * 0.58f), Offset(w * 0.64f, w * 0.58f), s, StrokeCap.Round)
    }
}

@Composable
fun PasteIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawRoundRect(tint.copy(alpha = 0.16f), Offset(w * 0.22f, w * 0.24f), Size(w * 0.56f, w * 0.62f), CornerRadius(w * 0.10f))
        drawRoundRect(tint, Offset(w * 0.22f, w * 0.24f), Size(w * 0.56f, w * 0.62f), CornerRadius(w * 0.10f), style = Stroke(s))
        drawRoundRect(tint, Offset(w * 0.36f, w * 0.12f), Size(w * 0.28f, w * 0.18f), CornerRadius(w * 0.06f), style = Stroke(s))
    }
}

@Composable
fun ProtractorIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawArc(tint.copy(alpha = 0.18f), 180f, 180f, true, Offset(w * 0.12f, w * 0.30f), Size(w * 0.76f, w * 0.76f))
        drawArc(tint, 180f, 180f, true, Offset(w * 0.12f, w * 0.30f), Size(w * 0.76f, w * 0.76f), style = Stroke(s))
        drawLine(tint, Offset(w * 0.50f, w * 0.68f), Offset(w * 0.70f, w * 0.42f), s, StrokeCap.Round)
    }
}

@Composable
fun CompassToolIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawCircle(tint.copy(alpha = 0.20f), w * 0.12f, Offset(w * 0.5f, w * 0.22f))
        drawCircle(tint, w * 0.12f, Offset(w * 0.5f, w * 0.22f), style = Stroke(s))
        drawLine(tint, Offset(w * 0.44f, w * 0.32f), Offset(w * 0.22f, w * 0.86f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.56f, w * 0.32f), Offset(w * 0.78f, w * 0.86f), s, StrokeCap.Round)
        drawArc(tint, 20f, 140f, false, Offset(w * 0.26f, w * 0.52f), Size(w * 0.48f, w * 0.24f), style = Stroke(s * 0.8f, cap = StrokeCap.Round))
    }
}

@Composable
fun SetSquareIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        val p = Path().apply { moveTo(w * 0.18f, w * 0.18f); lineTo(w * 0.18f, w * 0.82f); lineTo(w * 0.82f, w * 0.82f); close() }
        drawPath(p, tint.copy(alpha = 0.16f))
        drawPath(p, tint, style = Stroke(s, join = StrokeJoin.Round))
    }
}

@Composable
fun FunctionGraphIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawLine(tint, Offset(w * 0.16f, w * 0.16f), Offset(w * 0.16f, w * 0.84f), s * 0.85f, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, w * 0.84f), Offset(w * 0.84f, w * 0.84f), s * 0.85f, StrokeCap.Round)
        val p = Path().apply {
            moveTo(w * 0.22f, w * 0.70f)
            cubicTo(w * 0.42f, w * 0.20f, w * 0.58f, w * 0.76f, w * 0.82f, w * 0.26f)
        }
        drawPath(p, tint, style = Stroke(s, cap = StrokeCap.Round))
    }
}

@Composable
fun GridPaperIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.085f).coerceAtLeast(1.5f)
        drawRoundRect(tint.copy(alpha = 0.14f), Offset(w * 0.16f, w * 0.16f), Size(w * 0.68f, w * 0.68f), CornerRadius(w * 0.10f))
        drawRoundRect(tint, Offset(w * 0.16f, w * 0.16f), Size(w * 0.68f, w * 0.68f), CornerRadius(w * 0.10f), style = Stroke(s))
        drawLine(tint, Offset(w * 0.40f, w * 0.16f), Offset(w * 0.40f, w * 0.84f), s)
        drawLine(tint, Offset(w * 0.62f, w * 0.16f), Offset(w * 0.62f, w * 0.84f), s)
        drawLine(tint, Offset(w * 0.16f, w * 0.40f), Offset(w * 0.84f, w * 0.40f), s)
        drawLine(tint, Offset(w * 0.16f, w * 0.62f), Offset(w * 0.84f, w * 0.62f), s)
    }
}

@Composable
fun ImageFrameIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawRoundRect(tint.copy(alpha = 0.15f), Offset(w * 0.14f, w * 0.18f), Size(w * 0.72f, w * 0.64f), CornerRadius(w * 0.12f))
        drawRoundRect(tint, Offset(w * 0.14f, w * 0.18f), Size(w * 0.72f, w * 0.64f), CornerRadius(w * 0.12f), style = Stroke(s))
        drawCircle(tint, w * 0.085f, Offset(w * 0.34f, w * 0.38f))
        val p = Path().apply {
            moveTo(w * 0.22f, w * 0.72f); lineTo(w * 0.48f, w * 0.48f); lineTo(w * 0.64f, w * 0.62f); lineTo(w * 0.76f, w * 0.50f); lineTo(w * 0.82f, w * 0.72f)
        }
        drawPath(p, tint, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun PdfDocIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        val p = Path().apply {
            moveTo(w * 0.24f, w * 0.14f); lineTo(w * 0.60f, w * 0.14f); lineTo(w * 0.78f, w * 0.32f)
            lineTo(w * 0.78f, w * 0.86f); lineTo(w * 0.24f, w * 0.86f); close()
        }
        drawPath(p, tint.copy(alpha = 0.16f))
        drawPath(p, tint, style = Stroke(s, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.36f, w * 0.50f), Offset(w * 0.66f, w * 0.50f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.36f, w * 0.66f), Offset(w * 0.58f, w * 0.66f), s, StrokeCap.Round)
    }
}

@Composable
fun MindMapIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        val c = Offset(w * 0.5f, w * 0.5f)
        val n1 = Offset(w * 0.22f, w * 0.24f)
        val n2 = Offset(w * 0.78f, w * 0.24f)
        val n3 = Offset(w * 0.50f, w * 0.82f)
        drawLine(tint, c, n1, s, StrokeCap.Round); drawLine(tint, c, n2, s, StrokeCap.Round); drawLine(tint, c, n3, s, StrokeCap.Round)
        drawCircle(tint, w * 0.13f, c)
        drawCircle(tint, w * 0.10f, n1); drawCircle(tint, w * 0.10f, n2); drawCircle(tint, w * 0.10f, n3)
    }
}

@Composable
fun FormulaIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.11f).coerceAtLeast(1.6f)
        val p = Path().apply {
            moveTo(w * 0.74f, w * 0.20f); lineTo(w * 0.28f, w * 0.20f); lineTo(w * 0.54f, w * 0.50f)
            lineTo(w * 0.28f, w * 0.80f); lineTo(w * 0.74f, w * 0.80f)
        }
        drawPath(p, tint, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun TimerClockIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawCircle(tint.copy(alpha = 0.16f), w * 0.34f, Offset(w * 0.5f, w * 0.54f))
        drawCircle(tint, w * 0.34f, Offset(w * 0.5f, w * 0.54f), style = Stroke(s))
        drawLine(tint, Offset(w * 0.40f, w * 0.14f), Offset(w * 0.60f, w * 0.14f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, w * 0.54f), Offset(w * 0.50f, w * 0.36f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, w * 0.54f), Offset(w * 0.66f, w * 0.58f), s, StrokeCap.Round)
    }
}

@Composable
fun CalcIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawRoundRect(tint.copy(alpha = 0.15f), Offset(w * 0.20f, w * 0.14f), Size(w * 0.60f, w * 0.72f), CornerRadius(w * 0.12f))
        drawRoundRect(tint, Offset(w * 0.20f, w * 0.14f), Size(w * 0.60f, w * 0.72f), CornerRadius(w * 0.12f), style = Stroke(s))
        drawLine(tint, Offset(w * 0.32f, w * 0.32f), Offset(w * 0.68f, w * 0.32f), s, StrokeCap.Round)
        drawCircle(tint, w * 0.065f, Offset(w * 0.36f, w * 0.52f))
        drawCircle(tint, w * 0.065f, Offset(w * 0.64f, w * 0.52f))
        drawCircle(tint, w * 0.065f, Offset(w * 0.36f, w * 0.70f))
        drawCircle(tint, w * 0.065f, Offset(w * 0.64f, w * 0.70f))
    }
}

@Composable
fun PickerWheelIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawCircle(tint.copy(alpha = 0.16f), w * 0.36f, Offset(w * 0.5f, w * 0.5f))
        drawCircle(tint, w * 0.36f, Offset(w * 0.5f, w * 0.5f), style = Stroke(s))
        drawLine(tint, Offset(w * 0.5f, w * 0.14f), Offset(w * 0.5f, w * 0.86f), s * 0.8f)
        drawLine(tint, Offset(w * 0.14f, w * 0.5f), Offset(w * 0.86f, w * 0.5f), s * 0.8f)
        drawCircle(tint, w * 0.10f, Offset(w * 0.5f, w * 0.5f))
    }
}

@Composable
fun ScoreboardIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawRoundRect(tint.copy(alpha = 0.16f), Offset(w * 0.14f, w * 0.24f), Size(w * 0.72f, w * 0.52f), CornerRadius(w * 0.12f))
        drawRoundRect(tint, Offset(w * 0.14f, w * 0.24f), Size(w * 0.72f, w * 0.52f), CornerRadius(w * 0.12f), style = Stroke(s))
        drawLine(tint, Offset(w * 0.50f, w * 0.24f), Offset(w * 0.50f, w * 0.76f), s)
    }
}

@Composable
fun PresentPlayIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawRoundRect(tint.copy(alpha = 0.16f), Offset(w * 0.14f, w * 0.18f), Size(w * 0.72f, w * 0.50f), CornerRadius(w * 0.10f))
        drawRoundRect(tint, Offset(w * 0.14f, w * 0.18f), Size(w * 0.72f, w * 0.50f), CornerRadius(w * 0.10f), style = Stroke(s))
        val p = Path().apply { moveTo(w * 0.44f, w * 0.32f); lineTo(w * 0.62f, w * 0.43f); lineTo(w * 0.44f, w * 0.54f); close() }
        drawPath(p, tint)
        drawLine(tint, Offset(w * 0.50f, w * 0.68f), Offset(w * 0.50f, w * 0.86f), s, StrokeCap.Round)
    }
}

@Composable
fun CurtainIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.10f).coerceAtLeast(1.6f)
        drawRoundRect(tint, Offset(w * 0.16f, w * 0.18f), Size(w * 0.68f, w * 0.64f), CornerRadius(w * 0.10f), style = Stroke(s))
        drawRect(tint.copy(alpha = 0.40f), Offset(w * 0.18f, w * 0.20f), Size(w * 0.64f, w * 0.32f))
        drawLine(tint, Offset(w * 0.16f, w * 0.52f), Offset(w * 0.84f, w * 0.52f), s)
    }
}

@Composable
fun LaserPointerIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width; val s = (w * 0.11f).coerceAtLeast(1.6f)
        drawLine(tint, Offset(w * 0.20f, w * 0.80f), Offset(w * 0.62f, w * 0.38f), s, StrokeCap.Round)
        drawCircle(tint.copy(alpha = 0.28f), w * 0.20f, Offset(w * 0.72f, w * 0.28f))
        drawCircle(tint, w * 0.12f, Offset(w * 0.72f, w * 0.28f))
    }
}

@Composable
fun AttachClipIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val sw = w * 0.11f
        val path = Path().apply {
            moveTo(w * 0.68f, h * 0.28f)
            lineTo(w * 0.34f, h * 0.62f)
            cubicTo(w * 0.22f, h * 0.74f, w * 0.38f, h * 0.90f, w * 0.50f, h * 0.78f)
            lineTo(w * 0.80f, h * 0.48f)
            cubicTo(w * 0.92f, h * 0.36f, w * 0.74f, h * 0.14f, w * 0.60f, h * 0.26f)
            lineTo(w * 0.26f, h * 0.60f)
        }
        drawPath(path, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun SendPlaneIcon(tint: Color, sizeDp: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val plane = Path().apply {
            moveTo(w * 0.14f, h * 0.18f)
            lineTo(w * 0.88f, h * 0.50f)
            lineTo(w * 0.14f, h * 0.82f)
            lineTo(w * 0.30f, h * 0.50f)
            close()
        }
        drawPath(plane, tint)
        drawLine(
            color = tint.copy(alpha = 0.55f),
            start = Offset(w * 0.30f, h * 0.50f),
            end = Offset(w * 0.68f, h * 0.50f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
    }
}
