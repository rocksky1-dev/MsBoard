package com.rocksky.msboard.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.R
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.utils.ShapeUtils

@Composable
private fun DockAssetIcon(resId: Int, contentDescription: String, sizeDp: Dp, alpha: Float = 1f) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        alpha = alpha,
        modifier = Modifier.size(sizeDp * 1.16f)
    )
}

@Composable
fun MenuIcon(tint: Color, sizeDp: Dp = 20.dp) =
    DockAssetIcon(R.drawable.ic_dock_menu, "Menu", sizeDp, tint.alpha)

@Composable
fun SettingsIcon(tint: Color, sizeDp: Dp = 20.dp) =
    DockAssetIcon(R.drawable.ic_dock_settings, "Settings", sizeDp, tint.alpha)

@Composable
fun UndoIcon(tint: Color, sizeDp: Dp = 19.dp) =
    DockAssetIcon(R.drawable.ic_dock_undo, "Undo", sizeDp, tint.alpha)

@Composable
fun RedoIcon(tint: Color, sizeDp: Dp = 19.dp) =
    DockAssetIcon(R.drawable.ic_dock_redo, "Redo", sizeDp, tint.alpha)

@Composable
fun SelectCursorIcon(tint: Color, sizeDp: Dp = 20.dp) =
    DockAssetIcon(R.drawable.ic_dock_select, "Select", sizeDp, tint.alpha)

@Composable
fun PenToolIcon(tint: Color, sizeDp: Dp = 20.dp) =
    DockAssetIcon(R.drawable.ic_dock_pen, "Pen", sizeDp, tint.alpha)

@Composable
fun EraserToolIcon(tint: Color, sizeDp: Dp = 20.dp) =
    DockAssetIcon(R.drawable.ic_dock_eraser, "Eraser", sizeDp, tint.alpha)

@Composable
fun ClearBoardIcon(tint: Color, sizeDp: Dp = 18.dp) =
    DockAssetIcon(R.drawable.ic_dock_clear, "Clear All", sizeDp, tint.alpha)

@Composable
fun ShapesToolIcon(tint: Color, sizeDp: Dp = 20.dp) =
    DockAssetIcon(R.drawable.ic_dock_shapes, "Shapes", sizeDp, tint.alpha)

@Composable
fun Cube3DIcon(tint: Color, sizeDp: Dp = 20.dp) =
    DockAssetIcon(R.drawable.ic_dock_cube3d, "3D Model", sizeDp, tint.alpha)

@Composable
fun GeometryToolIcon(tint: Color, sizeDp: Dp = 20.dp) =
    DockAssetIcon(R.drawable.ic_dock_geometry, "Geometry", sizeDp, tint.alpha)

@Composable
fun InsertPlusBoxIcon(tint: Color, sizeDp: Dp = 20.dp) =
    DockAssetIcon(R.drawable.ic_dock_insert, "Insert", sizeDp, tint.alpha)

@Composable
fun MoreDotsIcon(tint: Color, sizeDp: Dp = 20.dp) =
    DockAssetIcon(R.drawable.ic_dock_more, "More", sizeDp, tint.alpha)

@Composable
fun PlusPageIcon(tint: Color, sizeDp: Dp = 22.dp) =
    DockAssetIcon(R.drawable.ic_dock_add_page, "New Page", sizeDp, tint.alpha)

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
