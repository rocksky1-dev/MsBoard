package com.rocksky.msboard.utils

import androidx.compose.ui.geometry.Offset
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink
import com.google.mlkit.vision.digitalink.RecognitionContext
import com.rocksky.msboard.model.BoardStroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Dual-language (English + Hindi) cursive & messy handwriting recognizer
 * powered by Google ML Kit Digital Ink Recognition with automatic shirorekha
 * script detection and offline single-glyph fallback.
 */
object HandwritingEngine {

    private var enModel: DigitalInkRecognitionModel? = null
    private var hiModel: DigitalInkRecognitionModel? = null
    private var enRecognizer: DigitalInkRecognizer? = null
    private var hiRecognizer: DigitalInkRecognizer? = null

    @Volatile
    private var enReady = false

    @Volatile
    private var hiReady = false

    @Volatile
    private var warmingUp = false

    fun warmUp() {
        if (warmingUp) return
        warmingUp = true
        val modelManager = RemoteModelManager.getInstance()
        val conditions = DownloadConditions.Builder().build()

        runCatching {
            val enId = DigitalInkRecognitionModelIdentifier.fromLanguageTag("en-US")
            if (enId != null) {
                val model = DigitalInkRecognitionModel.builder(enId).build()
                enModel = model
                enRecognizer = DigitalInkRecognition.getClient(
                    DigitalInkRecognizerOptions.builder(model).build()
                )
                modelManager.isModelDownloaded(model).addOnSuccessListener { downloaded ->
                    if (downloaded) {
                        enReady = true
                    } else {
                        modelManager.download(model, conditions)
                            .addOnSuccessListener { enReady = true }
                    }
                }
            }
        }

        runCatching {
            val hiId = DigitalInkRecognitionModelIdentifier.fromLanguageTag("hi")
            if (hiId != null) {
                val model = DigitalInkRecognitionModel.builder(hiId).build()
                hiModel = model
                hiRecognizer = DigitalInkRecognition.getClient(
                    DigitalInkRecognizerOptions.builder(model).build()
                )
                modelManager.isModelDownloaded(model).addOnSuccessListener { downloaded ->
                    if (downloaded) {
                        hiReady = true
                    } else {
                        modelManager.download(model, conditions)
                            .addOnSuccessListener { hiReady = true }
                    }
                }
            }
        }
    }

    suspend fun recognizeAuto(strokes: List<BoardStroke>): String? = withContext(Dispatchers.Default) {
        if (strokes.isEmpty()) return@withContext null
        if (!warmingUp) warmUp()

        val ink = buildInk(strokes) ?: return@withContext null
        val isLikelyHindi = hasHindiShirorekha(strokes)

        val enResult = if (enReady && enRecognizer != null) {
            runRecognizer(enRecognizer!!, ink)
        } else null

        val hiResult = if (hiReady && hiRecognizer != null) {
            runRecognizer(hiRecognizer!!, ink)
        } else null

        // Choose Hindi if shirorekha detected & Hindi model returned a valid Devanagari candidate
        if (isLikelyHindi && hiResult != null && hiResult.first.any { it in '\u0900'..'\u097F' }) {
            return@withContext hiResult.first.trim()
        }

        if (enResult != null && hiResult != null) {
            // Lower score = higher confidence in ML Kit Digital Ink
            val enScore = enResult.second
            val hiScore = hiResult.second
            val chosen = if (isLikelyHindi && hiScore <= enScore + 0.35f) hiResult.first else enResult.first
            return@withContext chosen.trim().ifEmpty { null }
        }

        val single = enResult?.first ?: hiResult?.first
        if (!single.isNullOrBlank()) return@withContext single.trim()

        // Offline fallback before ML Kit models finish downloading
        return@withContext fallbackRecognize(strokes)
    }

    private fun buildInk(strokes: List<BoardStroke>): Ink? {
        val builder = Ink.builder()
        var t = 0L
        var added = 0
        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            val sb = Ink.Stroke.builder()
            for (p in stroke.points) {
                sb.addPoint(Ink.Point.create(p.x, p.y, t))
                t += 12L
            }
            builder.addStroke(sb.build())
            t += 60L
            added++
        }
        return if (added > 0) builder.build() else null
    }

    private suspend fun runRecognizer(
        recognizer: DigitalInkRecognizer,
        ink: Ink
    ): Pair<String, Float>? = suspendCancellableCoroutine { cont ->
        val ctx = RecognitionContext.builder().setPreContext("").build()
        recognizer.recognize(ink, ctx)
            .addOnSuccessListener { result ->
                val top = result.candidates.firstOrNull()
                if (top != null && top.text.isNotBlank()) {
                    cont.resume(top.text to (top.score ?: 0f))
                } else {
                    cont.resume(null)
                }
            }
            .addOnFailureListener {
                cont.resume(null)
            }
    }

    /**
     * Detects Devanagari shirorekha (top horizontal bar) across the upper 30% of the word box.
     */
    private fun hasHindiShirorekha(strokes: List<BoardStroke>): Boolean {
        val allPts = strokes.flatMap { it.points }
        if (allPts.size < 6) return false
        val minX = allPts.minOf { it.x }
        val maxX = allPts.maxOf { it.x }
        val minY = allPts.minOf { it.y }
        val maxY = allPts.maxOf { it.y }
        val w = max(1f, maxX - minX)
        val h = max(1f, maxY - minY)

        for (s in strokes) {
            if (s.points.size < 3) continue
            val sMinX = s.points.minOf { it.x }
            val sMaxX = s.points.maxOf { it.x }
            val sMinY = s.points.minOf { it.y }
            val sMaxY = s.points.maxOf { it.y }
            val sw = sMaxX - sMinX
            val sh = sMaxY - sMinY
            val inTopBand = (sMinY + sMaxY) * 0.5f < minY + h * 0.34f
            if (inTopBand && sw > w * 0.42f && sh < max(18f, h * 0.22f)) {
                return true
            }
        }
        return false
    }

    /**
     * Lightweight offline fallback for single digits/letters/operators while ML Kit downloads.
     */
    private fun fallbackRecognize(strokes: List<BoardStroke>): String? {
        if (strokes.size != 1) return null
        val pts = strokes.first().points
        if (pts.size < 4) return null
        val minX = pts.minOf { it.x }
        val maxX = pts.maxOf { it.x }
        val minY = pts.minOf { it.y }
        val maxY = pts.maxOf { it.y }
        val w = max(1f, maxX - minX)
        val h = max(1f, maxY - minY)
        val endDist = hypot(pts.last().x - pts.first().x, pts.last().y - pts.first().y)
        val diag = hypot(w, h)
        if (w > h * 2.2f && endDist > w * 0.7f) return "-"
        if (h > w * 2.4f && endDist > h * 0.7f) return "1"
        if (endDist < diag * 0.25f && w > 18f && h > 18f) return "O"
        return null
    }
}
