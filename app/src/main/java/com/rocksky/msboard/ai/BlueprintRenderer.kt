package com.rocksky.msboard.ai

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.max
import kotlin.math.min

/**
 * Renders any BlueprintEntry into a full-color, 3D-shaded, gradient-lit 2D illustration
 * (converting vector blueprint parts into shaded 3D-style solid forms with specular highlights,
 * ambient shadows, smooth Bezier curves, and crisp outlines).
 */
object BlueprintRenderer {

    fun renderBlueprintBitmap(
        entry: BlueprintEntry,
        sizePx: Int = 512,
        darkBoard: Boolean = false,
        showLabels: Boolean = true
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val scale = sizePx / 100f

        // 1. Soft 3D ground drop shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkBoard) Color.argb(90, 0, 0, 0) else Color.argb(55, 15, 23, 42)
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawOval(
            RectF(sizePx * 0.20f, sizePx * 0.84f, sizePx * 0.80f, sizePx * 0.94f),
            shadowPaint
        )

        // 2. Sort shapes so larger base shapes draw first, smaller details/eyes/accents on top
        val indexedShapes = entry.shapes.mapIndexed { idx, s -> idx to s }
            .sortedByDescending { (_, s) -> estimateShapeArea(s) }

        for ((_, s) in indexedShapes) {
            val baseCol = resolveColorInt(s.colorKey, darkBoard)
            val hiCol = blendColor(baseCol, Color.WHITE, 0.48f)
            val shCol = blendColor(baseCol, Color.BLACK, 0.44f)
            val rimCol = blendColor(baseCol, Color.BLACK, 0.62f)

            when (s.type) {
                "c" -> {
                    val cx = s.cx * scale
                    val cy = s.cy * scale
                    val r = (s.r * scale).coerceAtLeast(2f)
                    drawShadedOval(canvas, cx, cy, r, r, baseCol, hiCol, shCol, rimCol)
                }
                "o" -> {
                    val cx = s.cx * scale
                    val cy = s.cy * scale
                    val rx = (s.rx * scale).coerceAtLeast(2f)
                    val ry = (s.ry * scale).coerceAtLeast(2f)
                    drawShadedOval(canvas, cx, cy, rx, ry, baseCol, hiCol, shCol, rimCol)
                }
                else -> {
                    if (s.pts.size >= 2) {
                        val path = buildSmoothPath(s.pts, scale, s.closed)
                        if (s.closed && s.pts.size >= 3) {
                            val bounds = RectF()
                            path.computeBounds(bounds, true)
                            val bw = bounds.width().coerceAtLeast(4f)
                            val bh = bounds.height().coerceAtLeast(4f)
                            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.FILL
                                shader = LinearGradient(
                                    bounds.left,
                                    bounds.top,
                                    bounds.right,
                                    bounds.bottom,
                                    intArrayOf(hiCol, baseCol, shCol),
                                    floatArrayOf(0f, 0.52f, 1f),
                                    Shader.TileMode.CLAMP
                                )
                            }
                            canvas.drawPath(path, fillPaint)

                            // Soft inner top-left 3D specular highlight
                            if (bw > 24f && bh > 24f) {
                                val specPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    style = Paint.Style.FILL
                                    color = Color.argb(48, 255, 255, 255)
                                }
                                canvas.save()
                                canvas.clipPath(path)
                                canvas.drawOval(
                                    RectF(
                                        bounds.left + bw * 0.12f,
                                        bounds.top + bh * 0.08f,
                                        bounds.left + bw * 0.66f,
                                        bounds.top + bh * 0.44f
                                    ),
                                    specPaint
                                )
                                canvas.restore()
                            }

                            val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                color = rimCol
                                strokeWidth = max(2.2f, s.width * 0.72f * (sizePx / 400f))
                                strokeCap = Paint.Cap.ROUND
                                strokeJoin = Paint.Join.ROUND
                            }
                            canvas.drawPath(path, outlinePaint)
                        } else {
                            // 3D cylindrical tube stroke (shadow outer + bright inner + specular core)
                            val baseW = max(3.6f, s.width * 1.35f * (sizePx / 400f))
                            val shadowStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                color = shCol
                                strokeWidth = baseW + 2.4f
                                strokeCap = Paint.Cap.ROUND
                                strokeJoin = Paint.Join.ROUND
                            }
                            val mainStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                color = baseCol
                                strokeWidth = baseW
                                strokeCap = Paint.Cap.ROUND
                                strokeJoin = Paint.Join.ROUND
                            }
                            val hiStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                color = hiCol
                                strokeWidth = max(1.4f, baseW * 0.34f)
                                strokeCap = Paint.Cap.ROUND
                                strokeJoin = Paint.Join.ROUND
                            }
                            canvas.drawPath(path, shadowStroke)
                            canvas.drawPath(path, mainStroke)
                            canvas.drawPath(path, hiStroke)
                        }
                    }
                }
            }
        }

        // 3. Crisp labeled pills
        if (showLabels && entry.labels.isNotEmpty()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = sizePx * 0.036f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(215, 15, 23, 42)
                style = Paint.Style.FILL
            }
            val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(190, 56, 189, 248)
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
            }
            for (lbl in entry.labels.take(5)) {
                val lx = (lbl.x * scale).coerceIn(sizePx * 0.08f, sizePx * 0.78f)
                val ly = (lbl.y * scale).coerceIn(sizePx * 0.08f, sizePx * 0.90f)
                val tw = textPaint.measureText(lbl.text)
                val padX = 10f
                val padY = 6f
                val rect = RectF(lx - padX, ly - textPaint.textSize - padY * 0.4f, lx + tw + padX, ly + padY)
                canvas.drawRoundRect(rect, 10f, 10f, pillPaint)
                canvas.drawRoundRect(rect, 10f, 10f, pillBorder)
                canvas.drawText(lbl.text, lx, ly, textPaint)
            }
        }

        return bmp
    }

    private fun drawShadedOval(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        baseCol: Int,
        hiCol: Int,
        shCol: Int,
        rimCol: Int
    ) {
        val maxR = max(rx, ry).coerceAtLeast(2f)
        val lightX = cx - rx * 0.34f
        val lightY = cy - ry * 0.34f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = RadialGradient(
                lightX,
                lightY,
                maxR * 1.45f,
                intArrayOf(hiCol, baseCol, shCol),
                floatArrayOf(0.05f, 0.56f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        val ovalRect = RectF(cx - rx, cy - ry, cx + rx, cy + ry)
        canvas.drawOval(ovalRect, fillPaint)

        // Glossy 3D catchlight on larger ovals
        if (rx > 12f && ry > 12f) {
            val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.argb(68, 255, 255, 255)
            }
            canvas.drawOval(
                RectF(cx - rx * 0.52f, cy - ry * 0.62f, cx + rx * 0.14f, cy - ry * 0.14f),
                glossPaint
            )
        }

        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = rimCol
            strokeWidth = max(1.8f, maxR * 0.045f).coerceAtMost(4.2f)
        }
        canvas.drawOval(ovalRect, outlinePaint)
    }

    private fun buildSmoothPath(pts: List<Pair<Float, Float>>, scale: Float, closed: Boolean): Path {
        val path = Path()
        if (pts.isEmpty()) return path
        val scaled = pts.map { (x, y) -> x * scale to y * scale }
        path.moveTo(scaled[0].first, scaled[0].second)
        if (scaled.size == 2) {
            path.lineTo(scaled[1].first, scaled[1].second)
        } else {
            for (i in 1 until scaled.size - 1) {
                val midX = (scaled[i].first + scaled[i + 1].first) / 2f
                val midY = (scaled[i].second + scaled[i + 1].second) / 2f
                path.quadTo(scaled[i].first, scaled[i].second, midX, midY)
            }
            val last = scaled.last()
            path.lineTo(last.first, last.second)
        }
        if (closed) path.close()
        return path
    }

    private fun estimateShapeArea(s: BlueprintShape): Float {
        return when (s.type) {
            "c" -> (Math.PI * s.r * s.r).toFloat()
            "o" -> (Math.PI * s.rx * s.ry).toFloat()
            else -> {
                if (!s.closed || s.pts.size < 3) return 1f
                var minX = Float.MAX_VALUE
                var maxX = -Float.MAX_VALUE
                var minY = Float.MAX_VALUE
                var maxY = -Float.MAX_VALUE
                for ((x, y) in s.pts) {
                    minX = min(minX, x)
                    maxX = max(maxX, x)
                    minY = min(minY, y)
                    maxY = max(maxY, y)
                }
                (maxX - minX) * (maxY - minY)
            }
        }
    }

    private fun blendColor(c1: Int, c2: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val a = (Color.alpha(c1) * (1f - t) + Color.alpha(c2) * t).toInt().coerceIn(0, 255)
        val r = (Color.red(c1) * (1f - t) + Color.red(c2) * t).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) * (1f - t) + Color.green(c2) * t).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) * (1f - t) + Color.blue(c2) * t).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    private fun resolveColorInt(key: String, darkBoard: Boolean): Int {
        val k = key.trim().lowercase()
        return when {
            k.contains("gold") -> Color.rgb(250, 204, 21)
            k.contains("amber") -> Color.rgb(245, 158, 11)
            k.contains("yellow") -> Color.rgb(253, 224, 71)
            k.contains("orange") -> Color.rgb(249, 115, 22)
            k.contains("crimson") -> Color.rgb(220, 38, 38)
            k.contains("red") -> Color.rgb(239, 68, 68)
            k.contains("rose") -> Color.rgb(244, 63, 94)
            k.contains("pink") -> Color.rgb(236, 72, 153)
            k.contains("magenta") -> Color.rgb(217, 70, 239)
            k.contains("purple") || k.contains("violet") -> Color.rgb(168, 85, 247)
            k.contains("indigo") -> Color.rgb(99, 102, 241)
            k.contains("navy") -> Color.rgb(30, 58, 138)
            k.contains("royal") || k == "blue" -> Color.rgb(59, 130, 246)
            k.contains("sky") -> Color.rgb(56, 189, 248)
            k.contains("cyan") || k.contains("aqua") -> Color.rgb(6, 182, 212)
            k.contains("teal") -> Color.rgb(20, 184, 166)
            k.contains("emerald") -> Color.rgb(16, 185, 129)
            k.contains("lime") -> Color.rgb(132, 204, 22)
            k.contains("green") -> Color.rgb(34, 197, 94)
            k.contains("olive") -> Color.rgb(101, 163, 13)
            k.contains("brown") -> Color.rgb(161, 98, 7)
            k.contains("tan") || k.contains("beige") -> Color.rgb(217, 179, 130)
            k.contains("peach") || k.contains("skin") -> Color.rgb(253, 186, 116)
            k.contains("silver") -> Color.rgb(203, 213, 225)
            k.contains("gray") || k.contains("grey") || k.contains("slate") -> Color.rgb(148, 163, 184)
            k.contains("white") -> Color.rgb(248, 250, 252)
            k == "ink" || k.contains("black") -> if (darkBoard) Color.rgb(71, 85, 105) else Color.rgb(30, 41, 59)
            else -> Color.rgb(56, 189, 248)
        }
    }
}
