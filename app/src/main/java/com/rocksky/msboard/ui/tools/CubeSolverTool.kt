package com.rocksky.msboard.ui.tools

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.audio.SoundEffects
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% Offline, 100% Accurate 3x3 Rubik's Cube Engine & Layer-by-Layer Solver.
 * Face indices: 0=U (White), 1=R (Red), 2=F (Green), 3=D (Yellow), 4=L (Orange), 5=B (Blue).
 */
object RubiksCubeEngine {
    const val U = 0
    const val R = 1
    const val F = 2
    const val D = 3
    const val L = 4
    const val B = 5

    val FACE_NAMES = arrayOf("U", "R", "F", "D", "L", "B")
    val ALL_MOVES = listOf(
        "U", "U'", "U2", "R", "R'", "R2", "F", "F'", "F2",
        "D", "D'", "D2", "L", "L'", "L2", "B", "B'", "B2"
    )

    private val EDGES = arrayOf(
        intArrayOf(U * 9 + 7, F * 9 + 1),
        intArrayOf(U * 9 + 5, R * 9 + 1),
        intArrayOf(U * 9 + 1, B * 9 + 1),
        intArrayOf(U * 9 + 3, L * 9 + 1),
        intArrayOf(D * 9 + 1, F * 9 + 7),
        intArrayOf(D * 9 + 5, R * 9 + 7),
        intArrayOf(D * 9 + 7, B * 9 + 7),
        intArrayOf(D * 9 + 3, L * 9 + 7),
        intArrayOf(F * 9 + 5, R * 9 + 3),
        intArrayOf(R * 9 + 5, B * 9 + 3),
        intArrayOf(B * 9 + 5, L * 9 + 3),
        intArrayOf(L * 9 + 5, F * 9 + 3)
    )

    private val CORNERS = arrayOf(
        intArrayOf(U * 9 + 8, F * 9 + 2, R * 9 + 0),
        intArrayOf(U * 9 + 2, R * 9 + 2, B * 9 + 0),
        intArrayOf(U * 9 + 0, B * 9 + 2, L * 9 + 0),
        intArrayOf(U * 9 + 6, L * 9 + 2, F * 9 + 0),
        intArrayOf(D * 9 + 2, R * 9 + 6, F * 9 + 8),
        intArrayOf(D * 9 + 8, B * 9 + 6, R * 9 + 8),
        intArrayOf(D * 9 + 6, L * 9 + 6, B * 9 + 8),
        intArrayOf(D * 9 + 0, F * 9 + 6, L * 9 + 8)
    )

    fun solvedState(): IntArray = IntArray(54) { it / 9 }

    fun isSolved(s: IntArray): Boolean {
        for (f in 0..5) {
            val c = s[f * 9 + 4]
            for (i in 0..8) {
                if (s[f * 9 + i] != c) return false
            }
        }
        return true
    }

    private fun rotateFaceCw(s: IntArray, f: Int) {
        val b = f * 9
        val o0 = s[b]; val o1 = s[b + 1]; val o2 = s[b + 2]
        val o3 = s[b + 3]; val o4 = s[b + 4]; val o5 = s[b + 5]
        val o6 = s[b + 6]; val o7 = s[b + 7]; val o8 = s[b + 8]
        s[b] = o6; s[b + 1] = o3; s[b + 2] = o0
        s[b + 3] = o7; s[b + 4] = o4; s[b + 5] = o1
        s[b + 6] = o8; s[b + 7] = o5; s[b + 8] = o2
    }

    private fun cycle4(
        s: IntArray,
        a0: Int, a1: Int, a2: Int,
        b0: Int, b1: Int, b2: Int,
        c0: Int, c1: Int, c2: Int,
        d0: Int, d1: Int, d2: Int
    ) {
        val t0 = s[d0]; val t1 = s[d1]; val t2 = s[d2]
        s[d0] = s[c0]; s[d1] = s[c1]; s[d2] = s[c2]
        s[c0] = s[b0]; s[c1] = s[b1]; s[c2] = s[b2]
        s[b0] = s[a0]; s[b1] = s[a1]; s[b2] = s[a2]
        s[a0] = t0; s[a1] = t1; s[a2] = t2
    }

    fun applyCw(s: IntArray, face: Int) {
        rotateFaceCw(s, face)
        when (face) {
            U -> cycle4(s, F * 9 + 0, F * 9 + 1, F * 9 + 2, L * 9 + 0, L * 9 + 1, L * 9 + 2, B * 9 + 0, B * 9 + 1, B * 9 + 2, R * 9 + 0, R * 9 + 1, R * 9 + 2)
            D -> cycle4(s, F * 9 + 6, F * 9 + 7, F * 9 + 8, R * 9 + 6, R * 9 + 7, R * 9 + 8, B * 9 + 6, B * 9 + 7, B * 9 + 8, L * 9 + 6, L * 9 + 7, L * 9 + 8)
            F -> cycle4(s, U * 9 + 6, U * 9 + 7, U * 9 + 8, R * 9 + 0, R * 9 + 3, R * 9 + 6, D * 9 + 2, D * 9 + 1, D * 9 + 0, L * 9 + 8, L * 9 + 5, L * 9 + 2)
            B -> cycle4(s, U * 9 + 2, U * 9 + 1, U * 9 + 0, L * 9 + 0, L * 9 + 3, L * 9 + 6, D * 9 + 6, D * 9 + 7, D * 9 + 8, R * 9 + 8, R * 9 + 5, R * 9 + 2)
            R -> cycle4(s, U * 9 + 2, U * 9 + 5, U * 9 + 8, B * 9 + 6, B * 9 + 3, B * 9 + 0, D * 9 + 2, D * 9 + 5, D * 9 + 8, F * 9 + 2, F * 9 + 5, F * 9 + 8)
            L -> cycle4(s, U * 9 + 0, U * 9 + 3, U * 9 + 6, F * 9 + 0, F * 9 + 3, F * 9 + 6, D * 9 + 0, D * 9 + 3, D * 9 + 6, B * 9 + 8, B * 9 + 5, B * 9 + 2)
        }
    }

    fun faceOfMove(move: String): Int = when (move.firstOrNull()) {
        'U' -> U; 'R' -> R; 'F' -> F; 'D' -> D; 'L' -> L; 'B' -> B
        else -> U
    }

    fun amountOfMove(move: String): Int = when {
        move.endsWith("'") -> 3
        move.endsWith("2") -> 2
        else -> 1
    }

    fun invertMove(move: String): String {
        val f = move.first()
        return when {
            move.endsWith("'") -> f.toString()
            move.endsWith("2") -> "${f}2"
            else -> "${f}'"
        }
    }

    fun applyMove(s: IntArray, move: String) {
        val f = faceOfMove(move)
        val times = amountOfMove(move)
        repeat(times) { applyCw(s, f) }
    }

    fun generateScramble(length: Int = 20): List<String> {
        val res = mutableListOf<String>()
        var lastFace = -1
        while (res.size < length) {
            val f = Random.nextInt(6)
            if (f == lastFace) continue
            lastFace = f
            val suf = when (Random.nextInt(3)) {
                0 -> ""; 1 -> "'"; else -> "2"
            }
            res.add("${FACE_NAMES[f]}$suf")
        }
        return res
    }

    fun optimizeMoves(moves: List<String>): List<String> {
        var cur = moves.toList()
        var changed = true
        while (changed) {
            changed = false
            val next = mutableListOf<String>()
            var i = 0
            while (i < cur.size) {
                if (i + 1 < cur.size && cur[i][0] == cur[i + 1][0]) {
                    val tot = (amountOfMove(cur[i]) + amountOfMove(cur[i + 1])) % 4
                    when (tot) {
                        1 -> next.add(cur[i][0].toString())
                        2 -> next.add("${cur[i][0]}2")
                        3 -> next.add("${cur[i][0]}'")
                    }
                    i += 2
                    changed = true
                } else {
                    next.add(cur[i])
                    i++
                }
            }
            cur = next
        }
        return cur
    }

    sealed class SolveResult {
        data class Success(val moves: List<String>) : SolveResult()
        data class Error(val message: String) : SolveResult()
    }

    fun solve(initialState: IntArray, colorNames: Array<String>): SolveResult {
        // 1. Validate center uniqueness
        val centers = intArrayOf(
            initialState[U * 9 + 4], initialState[R * 9 + 4], initialState[F * 9 + 4],
            initialState[D * 9 + 4], initialState[L * 9 + 4], initialState[B * 9 + 4]
        )
        if (centers.toSet().size != 6) {
            return SolveResult.Error("All 6 center stickers must be different colors.")
        }

        // 2. Validate color counts (each color must appear exactly 9 times)
        val counts = IntArray(6)
        for (c in initialState) {
            if (c !in 0..5) return SolveResult.Error("Invalid sticker color detected.")
            counts[c]++
        }
        for (c in 0..5) {
            if (counts[c] != 9) {
                return SolveResult.Error("${colorNames[c]} has ${counts[c]} stickers (need 9).")
            }
        }

        if (isSolved(initialState)) return SolveResult.Success(emptyList())

        // 3. Run deterministic LBL solver on a copy and verify isSolved() == true
        return try {
            val s = initialState.copyOf()
            val uC = s[U * 9 + 4]; val rC = s[R * 9 + 4]; val fC = s[F * 9 + 4]
            val dC = s[D * 9 + 4]; val lC = s[L * 9 + 4]; val bC = s[B * 9 + 4]
            val moves = mutableListOf<String>()

            fun doMoves(seq: List<String>) {
                for (m in seq) {
                    applyMove(s, m)
                    moves.add(m)
                }
            }

            fun doStr(str: String) {
                if (str.isBlank()) return
                doMoves(str.trim().split(" "))
            }

            val yRing = arrayOf('F', 'R', 'B', 'L')
            fun rotSeq(seqStr: String, slot: Int): List<String> {
                val map = mapOf(
                    'F' to yRing[slot % 4],
                    'R' to yRing[(slot + 1) % 4],
                    'B' to yRing[(slot + 2) % 4],
                    'L' to yRing[(slot + 3) % 4],
                    'U' to 'U',
                    'D' to 'D'
                )
                return seqStr.trim().split(" ").map { m -> "${map[m[0]]}${m.substring(1)}" }
            }

            // Step 1: D-Cross (IDDFS per edge up to depth 8)
            val crossTargets = listOf(
                intArrayOf(D * 9 + 1, F * 9 + 7, dC, fC),
                intArrayOf(D * 9 + 5, R * 9 + 7, dC, rC),
                intArrayOf(D * 9 + 7, B * 9 + 7, dC, bC),
                intArrayOf(D * 9 + 3, L * 9 + 7, dC, lC)
            )
            for (idx in 0..3) {
                fun checkCross(st: IntArray): Boolean {
                    for (j in 0..idx) {
                        val t = crossTargets[j]
                        if (st[t[0]] != t[2] || st[t[1]] != t[3]) return false
                    }
                    return true
                }
                if (!checkCross(s)) {
                    var found: List<String>? = null
                    fun dfs(st: IntArray, depth: Int, lastF: Char?, path: MutableList<String>) {
                        if (found != null) return
                        if (checkCross(st)) {
                            found = path.toList()
                            return
                        }
                        if (depth == 0) return
                        for (m in ALL_MOVES) {
                            if (m[0] == lastF) continue
                            val nxt = st.copyOf()
                            applyMove(nxt, m)
                            path.add(m)
                            dfs(nxt, depth - 1, m[0], path)
                            path.removeAt(path.lastIndex)
                            if (found != null) return
                        }
                    }
                    for (d in 1..8) {
                        dfs(s, d, null, mutableListOf())
                        if (found != null) break
                    }
                    val f = found ?: return SolveResult.Error("Impossible cube state (Cross check failed).")
                    doMoves(f)
                }
            }

            // Step 2: D-Corners
            val dCorners = listOf(
                intArrayOf(D * 9 + 2, F * 9 + 8, R * 9 + 6, dC, fC, rC, 0),
                intArrayOf(D * 9 + 8, R * 9 + 8, B * 9 + 6, dC, rC, bC, 1),
                intArrayOf(D * 9 + 6, B * 9 + 8, L * 9 + 6, dC, bC, lC, 2),
                intArrayOf(D * 9 + 0, L * 9 + 8, F * 9 + 6, dC, lC, fC, 3)
            )
            val uTargets = listOf(
                intArrayOf(U * 9 + 8, F * 9 + 2, R * 9 + 0),
                intArrayOf(U * 9 + 2, R * 9 + 2, B * 9 + 0),
                intArrayOf(U * 9 + 0, B * 9 + 2, L * 9 + 0),
                intArrayOf(U * 9 + 6, L * 9 + 2, F * 9 + 0)
            )
            for (dc in dCorners) {
                val dp = dc[0]; val fp = dc[1]; val rp = dc[2]
                val dCol = dc[3]; val fCol = dc[4]; val rCol = dc[5]; val slot = dc[6]
                if (s[dp] == dCol && s[fp] == fCol && s[rp] == rCol) continue
                val targetSet = setOf(dCol, fCol, rCol)
                var cIdx = -1
                for (i in CORNERS.indices) {
                    val c = CORNERS[i]
                    if (setOf(s[c[0]], s[c[1]], s[c[2]]) == targetSet) {
                        cIdx = i
                        break
                    }
                }
                if (cIdx == -1) return SolveResult.Error("Impossible corner pieces — check corner colors.")
                if (cIdx >= 4) {
                    doMoves(rotSeq("R U R'", cIdx - 4))
                }
                val ut = uTargets[slot]
                for (t in 0..3) {
                    if (setOf(s[ut[0]], s[ut[1]], s[ut[2]]) == targetSet) break
                    doStr("U")
                }
                for (t in 0..5) {
                    if (s[dp] == dCol && s[fp] == fCol && s[rp] == rCol) break
                    doMoves(rotSeq("R U R' U'", slot))
                }
                if (s[dp] != dCol || s[fp] != fCol || s[rp] != rCol) {
                    return SolveResult.Error("Impossible corner orientation — check stickers.")
                }
            }

            // Step 3: Middle Layer Edges
            val midEdges = listOf(
                intArrayOf(F * 9 + 5, R * 9 + 3, fC, rC, 0),
                intArrayOf(R * 9 + 5, B * 9 + 3, rC, bC, 1),
                intArrayOf(B * 9 + 5, L * 9 + 3, bC, lC, 2),
                intArrayOf(L * 9 + 5, F * 9 + 3, lC, fC, 3)
            )
            for (me in midEdges) {
                val fp = me[0]; val rp = me[1]; val fc = me[2]; val rc = me[3]; val slot = me[4]
                if (s[fp] == fc && s[rp] == rc) continue
                val targetSet = setOf(fc, rc)
                for (mIdx in 8..11) {
                    val e = EDGES[mIdx]
                    if (setOf(s[e[0]], s[e[1]]) == targetSet) {
                        doMoves(rotSeq("U R U' R' U' F' U F", mIdx - 8))
                        break
                    }
                }
                val ue = EDGES[slot]
                for (t in 0..3) {
                    if (setOf(s[ue[0]], s[ue[1]]) == targetSet) break
                    doStr("U")
                }
                if (s[ue[1]] == fc) {
                    doMoves(rotSeq("U R U' R' U' F' U F", slot))
                } else {
                    doStr("U'")
                    doMoves(rotSeq("U' L' U L U F U' F'", (slot + 1) % 4))
                }
                if (s[fp] != fc || s[rp] != rc) {
                    return SolveResult.Error("Impossible middle edge — check edge colors.")
                }
            }

            // Step 4: U-Cross
            for (iter in 0..3) {
                val g0 = s[U * 9 + 7] == uC
                val g1 = s[U * 9 + 5] == uC
                val g2 = s[U * 9 + 1] == uC
                val g3 = s[U * 9 + 3] == uC
                if (g0 && g1 && g2 && g3) break
                if (!g0 && !g1 && !g2 && !g3) {
                    doStr("F R U R' U' F'")
                } else if (g1 && g3) {
                    doStr("F R U R' U' F'")
                } else if (g0 && g2) {
                    doStr("U F R U R' U' F'")
                } else {
                    for (t in 0..3) {
                        if (s[U * 9 + 1] == uC && s[U * 9 + 3] == uC) break
                        doStr("U")
                    }
                    doStr("F R U R' U' F'")
                }
            }

            // Step 5: Align U-Cross
            val sidePos = intArrayOf(F * 9 + 1, R * 9 + 1, B * 9 + 1, L * 9 + 1)
            val sideCol = intArrayOf(fC, rC, bC, lC)
            for (iter in 0..5) {
                var bestU = 0
                var bestMatches = -1
                for (uRot in 0..3) {
                    val tmp = s.copyOf()
                    repeat(uRot) { applyMove(tmp, "U") }
                    val m = (0..3).count { tmp[sidePos[it]] == sideCol[it] }
                    if (m > bestMatches) {
                        bestMatches = m
                        bestU = uRot
                    }
                }
                repeat(bestU) { doStr("U") }
                if (bestMatches == 4) break
                val matches = BooleanArray(4) { s[sidePos[it]] == sideCol[it] }
                if ((matches[0] && matches[2]) || (matches[1] && matches[3])) {
                    doStr("R U R' U R U2 R'")
                } else {
                    var alignedSlot = -1
                    for (sl in 0..3) {
                        if (matches[(sl + 1) % 4] && matches[(sl + 2) % 4]) {
                            alignedSlot = sl
                            break
                        }
                    }
                    if (alignedSlot >= 0) {
                        doMoves(rotSeq("R U R' U R U2 R'", alignedSlot))
                    } else {
                        doStr("R U R' U R U2 R'")
                    }
                }
            }

            // Step 6: Permute U-Corners (Niklas)
            val uCPos = listOf(
                Triple(U * 9 + 8, F * 9 + 2, R * 9 + 0) to setOf(uC, fC, rC),
                Triple(U * 9 + 2, R * 9 + 2, B * 9 + 0) to setOf(uC, rC, bC),
                Triple(U * 9 + 0, B * 9 + 2, L * 9 + 0) to setOf(uC, bC, lC),
                Triple(U * 9 + 6, L * 9 + 2, F * 9 + 0) to setOf(uC, lC, fC)
            )
            for (iter in 0..3) {
                val ok = uCPos.map { (pos, t) -> setOf(s[pos.first], s[pos.second], s[pos.third]) == t }
                if (ok.all { it }) break
                val idx = ok.indexOf(true)
                if (idx >= 0) {
                    doMoves(rotSeq("U R U' L' U R' U' L", idx))
                } else {
                    doStr("U R U' L' U R' U' L")
                }
            }

            // Step 7: Orient U-Corners (smart R' D' R D or D' R' D R)
            for (c in 0..3) {
                if (s[U * 9 + 8] != uC) {
                    if (s[R * 9 + 0] == uC) {
                        // Needs 1 clockwise twist -> D' R' D R x 2
                        repeat(2) { doStr("D' R' D R") }
                    } else {
                        // Needs 2 twists -> R' D' R D x 2
                        repeat(2) { doStr("R' D' R D") }
                    }
                }
                doStr("U")
            }
            for (t in 0..3) {
                if (s[F * 9 + 1] == fC) break
                doStr("U")
            }

            if (!isSolved(s)) {
                return SolveResult.Error("Unsolvable cube! Check edge flip, corner twist, or swapped pieces.")
            }

            SolveResult.Success(optimizeMoves(moves))
        } catch (e: Exception) {
            SolveResult.Error("Invalid or unsolvable cube state.")
        }
    }
}

private data class Vec3(val x: Float, val y: Float, val z: Float)
private class StickerHitCache {
    var stickers: List<RenderedSticker> = emptyList()
}

private data class RenderedSticker(
    val faceIdx: Int,
    val stickerIdx: Int,
    val colorIdx: Int,
    val pts: List<Offset>,
    val depth: Float,
    val shade: Float
)

private val CUBE_COLORS = arrayOf(
    Color(0xFFFFFFFF), // 0: U White
    Color(0xFFEF4444), // 1: R Red
    Color(0xFF22C55E), // 2: F Green
    Color(0xFFFACC15), // 3: D Yellow
    Color(0xFFF97316), // 4: L Orange
    Color(0xFF3B82F6)  // 5: B Blue
)

private val CUBE_COLOR_NAMES = arrayOf("White", "Red", "Green", "Yellow", "Orange", "Blue")

private fun rotateVec3(v: Vec3, rxDeg: Float, ryDeg: Float): Vec3 {
    val ry = ryDeg * (PI / 180.0).toFloat()
    val rx = rxDeg * (PI / 180.0).toFloat()
    // Y rotation
    val x1 = v.x * cos(ry) + v.z * sin(ry)
    val y1 = v.y
    val z1 = -v.x * sin(ry) + v.z * cos(ry)
    // X rotation
    val x2 = x1
    val y2 = y1 * cos(rx) - z1 * sin(rx)
    val z2 = y1 * sin(rx) + z1 * cos(rx)
    return Vec3(x2, y2, z2)
}

private fun rotateAroundAxis(v: Vec3, axis: Char, angleDeg: Float): Vec3 {
    val rad = angleDeg * (PI / 180.0).toFloat()
    val c = cos(rad)
    val s = sin(rad)
    return when (axis) {
        'X' -> Vec3(v.x, v.y * c - v.z * s, v.y * s + v.z * c)
        'Y' -> Vec3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c)
        'Z' -> Vec3(v.x * c - v.y * s, v.x * s + v.y * c, v.z)
        else -> v
    }
}

private fun pointInQuad(p: Offset, quad: List<Offset>): Boolean {
    if (quad.size != 4) return false
    var pos = 0
    var neg = 0
    for (i in 0..3) {
        val a = quad[i]
        val b = quad[(i + 1) % 4]
        val cross = (b.x - a.x) * (p.y - a.y) - (b.y - a.y) * (p.x - a.x)
        if (cross > 0f) pos++ else if (cross < 0f) neg++
    }
    return pos == 0 || neg == 0
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CubeSolverToolWindow(onClose: () -> Unit) {
    val scope = rememberCoroutineScope()

    var cubeState by remember { mutableStateOf(RubiksCubeEngine.solvedState()) }
    var selectedColor by remember { mutableIntStateOf(RubiksCubeEngine.F) } // Green default
    var rotX by remember { mutableFloatStateOf(-26f) }
    var rotY by remember { mutableFloatStateOf(-36f) }
    var snapJob by remember { mutableStateOf<Job?>(null) }

    var solutionMoves by remember { mutableStateOf<List<String>>(emptyList()) }
    var currentStep by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var speedMultiplier by remember { mutableIntStateOf(1) }
    var statusMessage by remember { mutableStateOf("Rotate cube & tap stickers to paint, or Scramble & Solve.") }
    var isErrorStatus by remember { mutableStateOf(false) }

    // Active 3D layer turn animation
    var activeAnimMove by remember { mutableStateOf<String?>(null) }
    val animProgress = remember { Animatable(0f) }
    val hitCache = remember { StickerHitCache() }

    suspend fun animateAndApply(move: String) {
        activeAnimMove = move
        animProgress.snapTo(0f)
        val dur = if (speedMultiplier >= 2) 180 else 340
        try {
            animProgress.animateTo(1f, tween(dur, easing = FastOutSlowInEasing))
            withContext(NonCancellable) {
                val next = cubeState.copyOf()
                RubiksCubeEngine.applyMove(next, move)
                cubeState = next
            }
        } finally {
            withContext(NonCancellable) {
                if (activeAnimMove == move) {
                    activeAnimMove = null
                    animProgress.snapTo(0f)
                }
            }
        }
    }

    // Smooth Stop-safe playback loop (does not cancel mid-turn unless Stop is pressed, and cleans up cleanly)
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isPlaying && currentStep < solutionMoves.size) {
                val move = solutionMoves[currentStep]
                animateAndApply(move)
                currentStep += 1
                if (currentStep >= solutionMoves.size) {
                    isPlaying = false
                    statusMessage = if (RubiksCubeEngine.isSolved(cubeState)) "Solved! (${solutionMoves.size} moves)" else "Playback complete."
                    isErrorStatus = false
                    break
                }
                delay(if (speedMultiplier >= 2) 45L else 100L)
            }
        }
    }

    fun stepNext() {
        if (isPlaying || activeAnimMove != null) return
        if (currentStep >= solutionMoves.size) return
        SoundEffects.playClick()
        scope.launch {
            val move = solutionMoves[currentStep]
            animateAndApply(move)
            currentStep += 1
            if (currentStep >= solutionMoves.size && RubiksCubeEngine.isSolved(cubeState)) {
                statusMessage = "Solved! (${solutionMoves.size} moves)"
                isErrorStatus = false
            }
        }
    }

    fun stepPrev() {
        if (isPlaying || activeAnimMove != null) return
        if (currentStep <= 0) return
        SoundEffects.playClick()
        scope.launch {
            val prevMove = solutionMoves[currentStep - 1]
            val inv = RubiksCubeEngine.invertMove(prevMove)
            animateAndApply(inv)
            currentStep -= 1
        }
    }

    fun snapToFace(targetRx: Float, targetRy: Float) {
        SoundEffects.playClick()
        snapJob?.cancel()
        val startRx = rotX
        val startRy = rotY
        // Shortest angular path for Y
        var diffY = (targetRy - startRy) % 360f
        if (diffY > 180f) diffY -= 360f
        if (diffY < -180f) diffY += 360f
        snapJob = scope.launch {
            val anim = Animatable(0f)
            anim.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) {
                rotX = startRx + (targetRx - startRx) * value
                rotY = (startRy + diffY * value) % 360f
            }
        }
    }

    DraggableToolWindow(
        title = "Cube Solver • 3D Offline",
        width = 760.dp,
        height = 490.dp,
        initialX = 110f,
        initialY = 34f,
        headerIcon = { CubeSolverBlueIcon(20.dp) },
        headerExtra = {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x1816A34A))
                    .border(1.dp, Color(0x4416A34A), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "100% Offline",
                    color = Color(0xFF15803D),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        onClose = {
            isPlaying = false
            onClose()
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT SIDE: 3D Cube Viewport + Face Snap Pills + Bottom 3 Playback Buttons (< Play/Stop >)
            Column(
                modifier = Modifier
                    .weight(1.32f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quick face snap pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val views = listOf(
                        Triple("Front", -22f, -32f),
                        Triple("Right", -22f, -122f),
                        Triple("Back", -22f, 148f),
                        Triple("Left", -22f, 58f),
                        Triple("Top", -76f, -32f),
                        Triple("Bottom", 76f, -32f)
                    )
                    views.forEach { (label, vx, vy) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color.White.copy(alpha = 0.85f))
                                .border(1.dp, Color(0x332563EB), RoundedCornerShape(9.dp))
                                .clickable { snapToFace(vx, vy) }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                color = Color(0xFF1E3A8A),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // 3D Interactive Cube Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                            )
                        )
                        .border(1.2.dp, Color(0x4438BDF8), RoundedCornerShape(18.dp))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                snapJob?.cancel()
                                rotY = (rotY + dragAmount.x * 0.45f) % 360f
                                rotX = (rotX - dragAmount.y * 0.45f).coerceIn(-89f, 89f)
                            }
                        }
                        .pointerInput(isPlaying, activeAnimMove, selectedColor) {
                            detectTapGestures { tapOffset ->
                                if (isPlaying || activeAnimMove != null) return@detectTapGestures
                                // Hit-test front-most rendered sticker
                                val hit = hitCache.stickers
                                    .asReversed()
                                    .firstOrNull { pointInQuad(tapOffset, it.pts) }
                                if (hit != null) {
                                    if (hit.stickerIdx == 4) {
                                        SoundEffects.playClick()
                                        statusMessage = "Center stickers are fixed to define each face."
                                        isErrorStatus = false
                                    } else {
                                        SoundEffects.playClick()
                                        val next = cubeState.copyOf()
                                        next[hit.faceIdx * 9 + hit.stickerIdx] = selectedColor
                                        cubeState = next
                                        solutionMoves = emptyList()
                                        currentStep = 0
                                        statusMessage = "Painted ${CUBE_COLOR_NAMES[selectedColor]}. Tap Solve when ready."
                                        isErrorStatus = false
                                    }
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        hitCache.stickers = drawRubiksCube3D(
                            cubeState = cubeState,
                            rotX = rotX,
                            rotY = rotY,
                            activeMove = activeAnimMove,
                            animFraction = animProgress.value
                        )
                    }

                    // Active Move Badge (top-right inside 3D viewport)
                    val shownMove = activeAnimMove
                        ?: if (solutionMoves.isNotEmpty() && currentStep < solutionMoves.size) solutionMoves[currentStep] else null
                    if (shownMove != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xCC2563EB))
                                .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = shownMove,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Step counter badge (top-left inside 3D viewport)
                    if (solutionMoves.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xAA0F172A))
                                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(10.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Step $currentStep / ${solutionMoves.size}",
                                color = Color(0xFFE2E8F0),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Bottom 3 Playback Buttons: < Previous | Play / Stop | > Next
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.88f))
                        .border(1.dp, Color(0x332563EB), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val canPrev = !isPlaying && activeAnimMove == null && currentStep > 0
                    val canNext = !isPlaying && activeAnimMove == null && currentStep < solutionMoves.size
                    val canPlay = solutionMoves.isNotEmpty()

                    // 1. Previous (<)
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (canPrev) Color(0xFFEFF6FF) else Color(0xFFF1F5F9))
                            .border(1.dp, if (canPrev) Color(0x662563EB) else Color(0x220F172A), RoundedCornerShape(12.dp))
                            .clickable(enabled = canPrev) { stepPrev() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ChevronIcon(isNext = false, tint = if (canPrev) Color(0xFF1D4ED8) else Color(0xFF94A3B8))
                            Text(
                                text = "Prev",
                                color = if (canPrev) Color(0xFF1D4ED8) else Color(0xFF94A3B8),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    // 2. Center Play / Stop Toggle Button
                    Box(
                        modifier = Modifier
                            .size(width = 104.dp, height = 40.dp)
                            .shadow(if (canPlay) 6.dp else 0.dp, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isPlaying -> Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFDC2626)))
                                    canPlay -> Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)))
                                    else -> Brush.linearGradient(listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8)))
                                }
                            )
                            .clickable(enabled = canPlay) {
                                SoundEffects.playClick()
                                if (isPlaying) {
                                    isPlaying = false
                                } else {
                                    if (currentStep >= solutionMoves.size) {
                                        // Already at end
                                    } else {
                                        isPlaying = true
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PlayStopVectorIcon(isPlaying = isPlaying, tint = Color.White, size = 14.dp)
                            Text(
                                text = if (isPlaying) "Stop" else "Play",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    // 3. Next (>)
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (canNext) Color(0xFFEFF6FF) else Color(0xFFF1F5F9))
                            .border(1.dp, if (canNext) Color(0x662563EB) else Color(0x220F172A), RoundedCornerShape(12.dp))
                            .clickable(enabled = canNext) { stepNext() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Next",
                                color = if (canNext) Color(0xFF1D4ED8) else Color(0xFF94A3B8),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            ChevronIcon(isNext = true, tint = if (canNext) Color(0xFF1D4ED8) else Color(0xFF94A3B8))
                        }
                    }
                }
            }

            // RIGHT SIDE: Color Picker + Actions + Move Sequence
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.78f))
                    .border(1.dp, Color.White, RoundedCornerShape(18.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "1. Paint Cube Colors",
                    color = Color(0xFF0F172A),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                // 6-color palette with sticker counts
                val counts = remember(cubeState) {
                    IntArray(6).also { arr -> cubeState.forEach { if (it in 0..5) arr[it]++ } }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (c in 0..5) {
                        val isSel = selectedColor == c
                        val cnt = counts[c]
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) Color(0x222563EB) else Color.Transparent)
                                .clickable {
                                    SoundEffects.playClick()
                                    selectedColor = c
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .shadow(if (isSel) 5.dp else 1.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(CUBE_COLORS[c])
                                    .border(
                                        width = if (isSel) 2.6.dp else 1.2.dp,
                                        color = if (isSel) Color(0xFF1D4ED8) else Color(0x550F172A),
                                        shape = CircleShape
                                    )
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$cnt/9",
                                color = if (cnt == 9) Color(0xFF15803D) else Color(0xFFDC2626),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Action Row: Scramble | Reset | Speed
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFEFF6FF))
                            .border(1.dp, Color(0x442563EB), RoundedCornerShape(10.dp))
                            .clickable(enabled = !isPlaying && activeAnimMove == null) {
                                SoundEffects.playClick()
                                val st = cubeState.copyOf()
                                val scr = RubiksCubeEngine.generateScramble(18)
                                scr.forEach { RubiksCubeEngine.applyMove(st, it) }
                                cubeState = st
                                solutionMoves = emptyList()
                                currentStep = 0
                                statusMessage = "Scrambled! Tap Solve Cube to compute steps."
                                isErrorStatus = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Scramble", color = Color(0xFF1D4ED8), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color(0x220F172A), RoundedCornerShape(10.dp))
                            .clickable {
                                SoundEffects.playClick()
                                isPlaying = false
                                activeAnimMove = null
                                cubeState = RubiksCubeEngine.solvedState()
                                solutionMoves = emptyList()
                                currentStep = 0
                                statusMessage = "Reset to solved cube."
                                isErrorStatus = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Reset", color = Color(0xFF334155), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF1F5F9))
                            .border(1.dp, Color(0x220F172A), RoundedCornerShape(10.dp))
                            .clickable {
                                SoundEffects.playClick()
                                speedMultiplier = if (speedMultiplier == 1) 2 else 1
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${speedMultiplier}x", color = Color(0xFF0F172A), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Solve Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .shadow(5.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))))
                        .clickable(enabled = !isPlaying && activeAnimMove == null) {
                            SoundEffects.playClick()
                            when (val res = RubiksCubeEngine.solve(cubeState, CUBE_COLOR_NAMES)) {
                                is RubiksCubeEngine.SolveResult.Success -> {
                                    solutionMoves = res.moves
                                    currentStep = 0
                                    if (res.moves.isEmpty()) {
                                        statusMessage = "Cube is already solved!"
                                    } else {
                                        statusMessage = "Ready! ${res.moves.size} moves. Press Play below."
                                    }
                                    isErrorStatus = false
                                }
                                is RubiksCubeEngine.SolveResult.Error -> {
                                    solutionMoves = emptyList()
                                    currentStep = 0
                                    statusMessage = res.message
                                    isErrorStatus = true
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Solve Cube (Offline)",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Status / Validation Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isErrorStatus) Color(0x18EF4444) else Color(0x142563EB))
                        .border(
                            1.dp,
                            if (isErrorStatus) Color(0x44EF4444) else Color(0x332563EB),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = statusMessage,
                        color = if (isErrorStatus) Color(0xFFB91C1C) else Color(0xFF1E3A8A),
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Move Sequence Strip
                Text(
                    text = if (solutionMoves.isEmpty()) "Solution Moves" else "Solution (${solutionMoves.size} moves)",
                    color = Color(0xFF475569),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0x1F0F172A), RoundedCornerShape(12.dp))
                        .padding(8.dp)
                ) {
                    if (solutionMoves.isEmpty()) {
                        Text(
                            text = "No moves yet. Paint colors or Scramble, then tap Solve Cube.",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            solutionMoves.forEachIndexed { idx, mv ->
                                val isDone = idx < currentStep
                                val isCur = idx == currentStep
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            when {
                                                isCur -> Color(0xFF2563EB)
                                                isDone -> Color(0xFFDCFCE7)
                                                else -> Color.White
                                            }
                                        )
                                        .border(
                                            1.dp,
                                            when {
                                                isCur -> Color(0xFF1D4ED8)
                                                isDone -> Color(0xFF86EFAC)
                                                else -> Color(0x220F172A)
                                            },
                                            RoundedCornerShape(7.dp)
                                        )
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = mv,
                                        color = when {
                                            isCur -> Color.White
                                            isDone -> Color(0xFF166534)
                                            else -> Color(0xFF0F172A)
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawRubiksCube3D(
    cubeState: IntArray,
    rotX: Float,
    rotY: Float,
    activeMove: String?,
    animFraction: Float
): List<RenderedSticker> {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val scale = size.minDimension * 0.255f
    val camDist = 6.2f

    // Determine active layer rotation if a move is animating
    val animAxis: Char?
    val animAngleDeg: Float
    val activeFace = activeMove?.let { RubiksCubeEngine.faceOfMove(it) }
    if (activeMove != null && activeFace != null) {
        val dir = when (activeFace) {
            RubiksCubeEngine.U -> -1f
            RubiksCubeEngine.D -> 1f
            RubiksCubeEngine.R -> -1f
            RubiksCubeEngine.L -> 1f
            RubiksCubeEngine.F -> -1f
            RubiksCubeEngine.B -> 1f
            else -> 1f
        }
        val amt = when {
            activeMove.endsWith("'") -> -1f
            activeMove.endsWith("2") -> 2f
            else -> 1f
        }
        animAxis = when (activeFace) {
            RubiksCubeEngine.U, RubiksCubeEngine.D -> 'Y'
            RubiksCubeEngine.R, RubiksCubeEngine.L -> 'X'
            else -> 'Z'
        }
        animAngleDeg = dir * amt * 90f * animFraction
    } else {
        animAxis = null
        animAngleDeg = 0f
    }

    fun isCubieInActiveLayer(ix: Int, iy: Int, iz: Int): Boolean {
        return when (activeFace) {
            RubiksCubeEngine.U -> iy == 1
            RubiksCubeEngine.D -> iy == -1
            RubiksCubeEngine.R -> ix == 1
            RubiksCubeEngine.L -> ix == -1
            RubiksCubeEngine.F -> iz == 1
            RubiksCubeEngine.B -> iz == -1
            else -> false
        }
    }

    data class FaceQuad(
        val corners: List<Offset>,
        val depth: Float,
        val bodyColor: Color,
        val stickerPts: List<Offset>?,
        val stickerColorIdx: Int,
        val faceIdx: Int,
        val stickerIdx: Int,
        val shade: Float
    )

    val quads = mutableListOf<FaceQuad>()
    val light = Vec3(0.35f, 0.75f, 0.85f)
    val half = 0.485f
    val stickHalf = 0.40f

    fun project(v: Vec3): Pair<Offset, Float> {
        val pScale = camDist / (camDist - v.z).coerceAtLeast(1.2f)
        return Offset(cx + v.x * scale * pScale, cy - v.y * scale * pScale) to v.z
    }

    fun transformPoint(v: Vec3, inLayer: Boolean): Vec3 {
        val vLayer = if (inLayer && animAxis != null && animAngleDeg != 0f) {
            rotateAroundAxis(v, animAxis, animAngleDeg)
        } else v
        return rotateVec3(vLayer, rotX, rotY)
    }

    for (ix in -1..1) {
        for (iy in -1..1) {
            for (iz in -1..1) {
                val inLayer = isCubieInActiveLayer(ix, iy, iz)

                // Emit each of the 6 faces of this cubie (interior faces stay dark)
                val cubieFaces = listOf(
                    Triple(RubiksCubeEngine.U, Vec3(0f, 1f, 0f), iy == 1),
                    Triple(RubiksCubeEngine.D, Vec3(0f, -1f, 0f), iy == -1),
                    Triple(RubiksCubeEngine.F, Vec3(0f, 0f, 1f), iz == 1),
                    Triple(RubiksCubeEngine.B, Vec3(0f, 0f, -1f), iz == -1),
                    Triple(RubiksCubeEngine.R, Vec3(1f, 0f, 0f), ix == 1),
                    Triple(RubiksCubeEngine.L, Vec3(-1f, 0f, 0f), ix == -1)
                )

                for ((fIdx, normal, isOuter) in cubieFaces) {
                    val rotNormal = transformPoint(normal, inLayer)
                    if (rotNormal.z <= 0.02f) continue // Back-face culling

                    fun makeQuad(r: Float): List<Vec3> = when (fIdx) {
                        RubiksCubeEngine.U -> listOf(
                            Vec3(ix - r, iy + half, iz - r),
                            Vec3(ix + r, iy + half, iz - r),
                            Vec3(ix + r, iy + half, iz + r),
                            Vec3(ix - r, iy + half, iz + r)
                        )
                        RubiksCubeEngine.D -> listOf(
                            Vec3(ix - r, iy - half, iz + r),
                            Vec3(ix + r, iy - half, iz + r),
                            Vec3(ix + r, iy - half, iz - r),
                            Vec3(ix - r, iy - half, iz - r)
                        )
                        RubiksCubeEngine.F -> listOf(
                            Vec3(ix - r, iy + r, iz + half),
                            Vec3(ix + r, iy + r, iz + half),
                            Vec3(ix + r, iy - r, iz + half),
                            Vec3(ix - r, iy - r, iz + half)
                        )
                        RubiksCubeEngine.B -> listOf(
                            Vec3(ix + r, iy + r, iz - half),
                            Vec3(ix - r, iy + r, iz - half),
                            Vec3(ix - r, iy - r, iz - half),
                            Vec3(ix + r, iy - r, iz - half)
                        )
                        RubiksCubeEngine.R -> listOf(
                            Vec3(ix + half, iy + r, iz + r),
                            Vec3(ix + half, iy + r, iz - r),
                            Vec3(ix + half, iy - r, iz - r),
                            Vec3(ix + half, iy - r, iz + r)
                        )
                        else -> listOf(
                            Vec3(ix - half, iy + r, iz - r),
                            Vec3(ix - half, iy + r, iz + r),
                            Vec3(ix - half, iy - r, iz + r),
                            Vec3(ix - half, iy - r, iz - r)
                        )
                    }

                    val bodyProj = makeQuad(half).map { project(transformPoint(it, inLayer)) }
                    val avgZ = bodyProj.sumOf { it.second.toDouble() }.toFloat() / 4f
                    val shade = (0.76f + 0.24f * (rotNormal.x * light.x + rotNormal.y * light.y + rotNormal.z * light.z).coerceIn(0f, 1f))

                    var stickerPts: List<Offset>? = null
                    var stickerColorIdx = -1
                    var stickerIdx = -1
                    if (isOuter) {
                        stickerIdx = when (fIdx) {
                            RubiksCubeEngine.U -> (iz + 1) * 3 + (ix + 1)
                            RubiksCubeEngine.D -> (1 - iz) * 3 + (ix + 1)
                            RubiksCubeEngine.F -> (1 - iy) * 3 + (ix + 1)
                            RubiksCubeEngine.B -> (1 - iy) * 3 + (1 - ix)
                            RubiksCubeEngine.R -> (1 - iy) * 3 + (1 - iz)
                            else -> (1 - iy) * 3 + (iz + 1)
                        }
                        stickerColorIdx = cubeState[fIdx * 9 + stickerIdx]
                        stickerPts = makeQuad(stickHalf).map { project(transformPoint(it, inLayer)).first }
                    }

                    quads.add(
                        FaceQuad(
                            corners = bodyProj.map { it.first },
                            depth = avgZ,
                            bodyColor = Color(0xFF111827),
                            stickerPts = stickerPts,
                            stickerColorIdx = stickerColorIdx,
                            faceIdx = fIdx,
                            stickerIdx = stickerIdx,
                            shade = shade
                        )
                    )
                }
            }
        }
    }

    // Painter's algorithm: draw back-to-front
    quads.sortBy { it.depth }

    val renderedStickers = mutableListOf<RenderedSticker>()
    for (q in quads) {
        val bodyPath = Path().apply {
            moveTo(q.corners[0].x, q.corners[0].y)
            lineTo(q.corners[1].x, q.corners[1].y)
            lineTo(q.corners[2].x, q.corners[2].y)
            lineTo(q.corners[3].x, q.corners[3].y)
            close()
        }
        drawPath(bodyPath, q.bodyColor)
        drawPath(bodyPath, Color(0xFF090D16), style = Stroke(width = 1.2f, join = StrokeJoin.Round))

        if (q.stickerPts != null && q.stickerColorIdx in 0..5) {
            val baseCol = CUBE_COLORS[q.stickerColorIdx]
            val shadedCol = Color(
                red = (baseCol.red * q.shade).coerceIn(0f, 1f),
                green = (baseCol.green * q.shade).coerceIn(0f, 1f),
                blue = (baseCol.blue * q.shade).coerceIn(0f, 1f),
                alpha = 1f
            )
            val sPath = Path().apply {
                moveTo(q.stickerPts[0].x, q.stickerPts[0].y)
                lineTo(q.stickerPts[1].x, q.stickerPts[1].y)
                lineTo(q.stickerPts[2].x, q.stickerPts[2].y)
                lineTo(q.stickerPts[3].x, q.stickerPts[3].y)
                close()
            }
            drawPath(sPath, shadedCol)
            // Subtle glossy rim
            drawPath(sPath, Color.White.copy(alpha = 0.22f), style = Stroke(width = 1.1f, join = StrokeJoin.Round))
            renderedStickers.add(
                RenderedSticker(
                    faceIdx = q.faceIdx,
                    stickerIdx = q.stickerIdx,
                    colorIdx = q.stickerColorIdx,
                    pts = q.stickerPts,
                    depth = q.depth,
                    shade = q.shade
                )
            )
        }
    }
    return renderedStickers
}

@Composable
private fun ChevronIcon(isNext: Boolean, tint: Color, size: Dp = 12.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            if (isNext) {
                moveTo(w * 0.3f, h * 0.16f)
                lineTo(w * 0.72f, h * 0.5f)
                lineTo(w * 0.3f, h * 0.84f)
            } else {
                moveTo(w * 0.7f, h * 0.16f)
                lineTo(w * 0.28f, h * 0.5f)
                lineTo(w * 0.7f, h * 0.84f)
            }
        }
        drawPath(path, tint, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun PlayStopVectorIcon(isPlaying: Boolean, tint: Color, size: Dp = 14.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        if (isPlaying) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.16f, h * 0.16f),
                size = androidx.compose.ui.geometry.Size(w * 0.68f, h * 0.68f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.14f)
            )
        } else {
            val path = Path().apply {
                moveTo(w * 0.22f, h * 0.14f)
                lineTo(w * 0.86f, h * 0.5f)
                lineTo(w * 0.22f, h * 0.86f)
                close()
            }
            drawPath(path, tint)
        }
    }
}

@Composable
fun CubeSolverBlueIcon(size: Dp = 26.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val top = Path().apply {
            moveTo(w * 0.5f, h * 0.1f)
            lineTo(w * 0.88f, h * 0.29f)
            lineTo(w * 0.5f, h * 0.48f)
            lineTo(w * 0.12f, h * 0.29f)
            close()
        }
        val left = Path().apply {
            moveTo(w * 0.12f, h * 0.29f)
            lineTo(w * 0.5f, h * 0.48f)
            lineTo(w * 0.5f, h * 0.9f)
            lineTo(w * 0.12f, h * 0.71f)
            close()
        }
        val right = Path().apply {
            moveTo(w * 0.88f, h * 0.29f)
            lineTo(w * 0.5f, h * 0.48f)
            lineTo(w * 0.5f, h * 0.9f)
            lineTo(w * 0.88f, h * 0.71f)
            close()
        }
        drawPath(top, Color(0xFF60A5FA))
        drawPath(left, Color(0xFF22C55E))
        drawPath(right, Color(0xFFEF4444))
        val stroke = Stroke(width = w * 0.055f, join = StrokeJoin.Round)
        drawPath(top, Color(0xFF0F172A), style = stroke)
        drawPath(left, Color(0xFF0F172A), style = stroke)
        drawPath(right, Color(0xFF0F172A), style = stroke)
        // Mini grid lines
        drawLine(Color(0xFF0F172A), Offset(w * 0.31f, h * 0.385f), Offset(w * 0.31f, h * 0.805f), strokeWidth = w * 0.04f)
        drawLine(Color(0xFF0F172A), Offset(w * 0.69f, h * 0.385f), Offset(w * 0.69f, h * 0.805f), strokeWidth = w * 0.04f)
        drawLine(Color(0xFF0F172A), Offset(w * 0.12f, h * 0.5f), Offset(w * 0.5f, h * 0.69f), strokeWidth = w * 0.04f)
        drawLine(Color(0xFF0F172A), Offset(w * 0.5f, h * 0.69f), Offset(w * 0.88f, h * 0.5f), strokeWidth = w * 0.04f)
    }
}
