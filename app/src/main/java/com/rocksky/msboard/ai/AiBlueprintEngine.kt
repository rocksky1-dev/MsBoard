package com.rocksky.msboard.ai

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.model.BoardStroke
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class BlueprintShape(
    val type: String, // "p" polyline, "c" circle, "o" oval
    val colorKey: String,
    val width: Float,
    val closed: Boolean,
    val pts: List<Pair<Float, Float>>,
    val cx: Float = 0f,
    val cy: Float = 0f,
    val r: Float = 0f,
    val rx: Float = 0f,
    val ry: Float = 0f
)

data class BlueprintLabel(
    val text: String,
    val x: Float,
    val y: Float,
    val colorKey: String
)

data class BlueprintEntry(
    val id: String,
    val name: String,
    val category: String,
    val aliases: List<String>,
    val shapes: List<BlueprintShape>,
    val labels: List<BlueprintLabel>
)

object AiBlueprintEngine {
    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var cachedBlueprints: List<BlueprintEntry>? = null

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    private fun ensureLoaded(): List<BlueprintEntry> {
        cachedBlueprints?.let { return it }
        synchronized(this) {
            cachedBlueprints?.let { return it }
            val ctx = appContext ?: return emptyList()
            val list = runCatching {
                val jsonText = ctx.assets.open("blueprints_1000.json").bufferedReader().use { it.readText() }
                val root = JSONObject(jsonText)
                val items = root.getJSONArray("items")
                val out = ArrayList<BlueprintEntry>(items.length())
                for (i in 0 until items.length()) {
                    val obj = items.getJSONObject(i)
                    val id = obj.getString("id")
                    val name = obj.getString("name")
                    val cat = obj.optString("cat", "general")
                    val aliases = mutableListOf<String>()
                    obj.optJSONArray("a")?.let { arr ->
                        for (j in 0 until arr.length()) aliases.add(arr.optString(j))
                    }
                    val shapes = mutableListOf<BlueprintShape>()
                    val sArr = obj.getJSONArray("s")
                    for (j in 0 until sArr.length()) {
                        val so = sArr.getJSONObject(j)
                        val t = so.getString("t")
                        val c = so.optString("c", "cyan")
                        val w = so.optDouble("w", 3.2).toFloat()
                        when (t) {
                            "p" -> {
                                val cl = so.optInt("cl", 0) == 1
                                val pArr = so.getJSONArray("pts")
                                val pts = ArrayList<Pair<Float, Float>>(pArr.length())
                                for (k in 0 until pArr.length()) {
                                    val pair = pArr.getJSONArray(k)
                                    pts.add(pair.getDouble(0).toFloat() to pair.getDouble(1).toFloat())
                                }
                                shapes.add(BlueprintShape("p", c, w, cl, pts))
                            }
                            "c" -> {
                                shapes.add(
                                    BlueprintShape(
                                        type = "c",
                                        colorKey = c,
                                        width = w,
                                        closed = true,
                                        pts = emptyList(),
                                        cx = so.getDouble("cx").toFloat(),
                                        cy = so.getDouble("cy").toFloat(),
                                        r = so.getDouble("r").toFloat()
                                    )
                                )
                            }
                            "o" -> {
                                shapes.add(
                                    BlueprintShape(
                                        type = "o",
                                        colorKey = c,
                                        width = w,
                                        closed = true,
                                        pts = emptyList(),
                                        cx = so.getDouble("cx").toFloat(),
                                        cy = so.getDouble("cy").toFloat(),
                                        rx = so.getDouble("rx").toFloat(),
                                        ry = so.getDouble("ry").toFloat()
                                    )
                                )
                            }
                        }
                    }
                    val labels = mutableListOf<BlueprintLabel>()
                    obj.optJSONArray("l")?.let { lArr ->
                        for (j in 0 until lArr.length()) {
                            val lo = lArr.getJSONObject(j)
                            labels.add(
                                BlueprintLabel(
                                    text = lo.getString("t"),
                                    x = lo.getDouble("x").toFloat(),
                                    y = lo.getDouble("y").toFloat(),
                                    colorKey = lo.optString("c", "yellow")
                                )
                            )
                        }
                    }
                    out.add(BlueprintEntry(id, name, cat, aliases, shapes, labels))
                }
                out
            }.getOrDefault(emptyList())
            cachedBlueprints = list
            return list
        }
    }

    fun count(): Int = ensureLoaded().size

    fun search(query: String, category: String = "", limit: Int = 12): List<BlueprintEntry> {
        val all = ensureLoaded()
        val q = query.trim().lowercase()
        val cat = category.trim().lowercase()
        val filtered = if (cat.isNotBlank()) {
            all.filter { it.category.lowercase().contains(cat) }
        } else all
        if (q.isBlank()) return filtered.take(limit)

        val exact = filtered.filter {
            it.name.equals(q, ignoreCase = true) ||
                it.id.equals(q.replace(" ", "_"), ignoreCase = true) ||
                it.aliases.any { a -> a.equals(q, ignoreCase = true) }
        }
        if (exact.isNotEmpty()) return exact.take(limit)

        val starts = filtered.filter {
            it.name.lowercase().startsWith(q) || it.aliases.any { a -> a.lowercase().startsWith(q) }
        }
        val contains = filtered.filter {
            it.name.lowercase().contains(q) || it.aliases.any { a -> a.lowercase().contains(q) }
        }
        val tokens = q.split(Regex("\\s+")).filter { it.length >= 2 }
        val tokenMatches = if (tokens.isNotEmpty()) {
            filtered.filter { entry ->
                val hay = "${entry.name} ${entry.category} ${entry.aliases.joinToString(" ")}".lowercase()
                tokens.all { hay.contains(it) }
            }
        } else emptyList()

        return (starts + contains + tokenMatches).distinctBy { it.id }.take(limit)
    }

    private fun resolveColor(key: String): Color = when (key.trim().lowercase()) {
        "red" -> Color(0xFFEF4444)
        "orange" -> Color(0xFFF97316)
        "yellow", "gold" -> Color(0xFFFACC15)
        "green" -> Color(0xFF22C55E)
        "lime" -> Color(0xFF84CC16)
        "cyan", "teal" -> Color(0xFF22D3EE)
        "blue" -> Color(0xFF38BDF8)
        "purple", "violet" -> Color(0xFFA855F7)
        "pink", "magenta" -> Color(0xFFF472B6)
        "white" -> Color.White
        "ink" -> Color(0xFF0F172A)
        else -> Color(0xFF38BDF8)
    }

    fun drawBlueprint(
        actions: AgentActions,
        name: String,
        cx: Float = 640f,
        cy: Float = 360f,
        sizePx: Float = 420f,
        showLabels: Boolean = true
    ): BlueprintEntry? {
        val match = search(name, limit = 1).firstOrNull() ?: return null
        val scale = sizePx.coerceIn(180f, 640f) / 100f
        val ox = cx - 50f * scale
        val oy = cy - 50f * scale
        var seq = System.nanoTime()

        for (sh in match.shapes) {
            val col = resolveColor(sh.colorKey)
            val strokeW = (sh.width * (scale / 4.0f)).coerceIn(2.2f, 8.0f)
            when (sh.type) {
                "p" -> {
                    if (sh.pts.size >= 2) {
                        val mapped = sh.pts.map { (px, py) -> Offset(ox + px * scale, oy + py * scale) }.toMutableList()
                        if (sh.closed && mapped.first() != mapped.last()) {
                            mapped.add(mapped.first())
                        }
                        actions.drawStroke(BoardStroke(seq++, mapped, col, strokeW, isGeometric = true))
                    }
                }
                "c" -> {
                    val steps = 40
                    val pts = (0..steps).map { i ->
                        val a = (2.0 * PI * i / steps).toFloat()
                        Offset(ox + (sh.cx + sh.r * cos(a)) * scale, oy + (sh.cy + sh.r * sin(a)) * scale)
                    }
                    actions.drawStroke(BoardStroke(seq++, pts, col, strokeW, isGeometric = true))
                }
                "o" -> {
                    val steps = 40
                    val pts = (0..steps).map { i ->
                        val a = (2.0 * PI * i / steps).toFloat()
                        Offset(ox + (sh.cx + sh.rx * cos(a)) * scale, oy + (sh.cy + sh.ry * sin(a)) * scale)
                    }
                    actions.drawStroke(BoardStroke(seq++, pts, col, strokeW, isGeometric = true))
                }
            }
        }

        if (showLabels) {
            for (lb in match.labels) {
                actions.drawText(
                    text = lb.text,
                    position = Offset(ox + lb.x * scale - lb.text.length * 4.5f, oy + lb.y * scale - 10f),
                    color = resolveColor(lb.colorKey),
                    fontSizeSp = (14f * (scale / 4.2f)).coerceIn(12f, 22f),
                    bold = true
                )
            }
        }
        return match
    }

    fun buildBlueprintStrokes(
        name: String,
        cx: Float,
        cy: Float,
        sizePx: Float,
        strokeWidth: Float = 4.2f,
        isRainbow: Boolean = false,
        colorOverride: Color? = null
    ): Pair<BlueprintEntry, List<BoardStroke>>? {
        val match = search(name, limit = 1).firstOrNull() ?: return null
        val scale = sizePx.coerceIn(40f, 640f) / 100f
        val ox = cx - 50f * scale
        val oy = cy - 50f * scale
        var seq = System.nanoTime()
        val out = mutableListOf<BoardStroke>()
        for (sh in match.shapes) {
            val col = colorOverride ?: resolveColor(sh.colorKey)
            val w = (strokeWidth * (sh.width / 3.4f)).coerceIn(2.0f, 18.0f)
            when (sh.type) {
                "p" -> if (sh.pts.size >= 2) {
                    val mapped = sh.pts.map { (px, py) -> Offset(ox + px * scale, oy + py * scale) }.toMutableList()
                    if (sh.closed && mapped.first() != mapped.last()) mapped.add(mapped.first())
                    out.add(BoardStroke(seq++, mapped, col, w, isGeometric = true, isRainbow = isRainbow))
                }
                "c" -> {
                    val steps = 40
                    val pts = (0..steps).map { i ->
                        val a = (2.0 * PI * i / steps).toFloat()
                        Offset(ox + (sh.cx + sh.r * cos(a)) * scale, oy + (sh.cy + sh.r * sin(a)) * scale)
                    }
                    out.add(BoardStroke(seq++, pts, col, w, isGeometric = true, isRainbow = isRainbow))
                }
                "o" -> {
                    val steps = 40
                    val pts = (0..steps).map { i ->
                        val a = (2.0 * PI * i / steps).toFloat()
                        Offset(ox + (sh.cx + sh.rx * cos(a)) * scale, oy + (sh.cy + sh.ry * sin(a)) * scale)
                    }
                    out.add(BoardStroke(seq++, pts, col, w, isGeometric = true, isRainbow = isRainbow))
                }
            }
        }
        return if (out.isNotEmpty()) match to out else null
    }
}
