package com.rocksky.msboard.ai

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.BoardTextItem
import com.rocksky.msboard.model.Model3DKind
import com.rocksky.msboard.model.PenStyle
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.utils.MathEvaluator
import com.rocksky.msboard.utils.ShapeUtils
import kotlin.math.cos
import kotlin.math.sin

data class AgentMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val toolExecuted: String? = null,
    val pendingConfirmationPrompt: String? = null,
    val pendingAction: (() -> String)? = null
)

interface AgentActions {
    fun drawText(text: String, position: Offset, color: Color, fontSizeSp: Float, bold: Boolean)
    fun drawStroke(stroke: BoardStroke)
    fun changePenColor(color: Color)
    fun changeBrushSize(size: Float)
    fun changeBackground(bg: BoardBackground)
    fun createPage(title: String): Int
    fun deleteCurrentPage(): Boolean
    fun clearCurrentPage()
    fun insert3DModel(kind: Model3DKind)
    fun exportPresentation(): String
}

object MsBoardAgent {

    fun processCommand(input: String, actions: AgentActions): AgentMessage {
        val q = input.trim()
        val lower = q.lowercase()

        // 1. Destructive actions -> Always ask confirmation first
        if (lower.contains("clear") && (lower.contains("board") || lower.contains("page") || lower.contains("canvas") || lower.contains("saaf"))) {
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Confirm: Do you want to clear the entire current whiteboard page?",
                pendingConfirmationPrompt = "Clear Entire Page",
                pendingAction = {
                    actions.clearCurrentPage()
                    "Executed clear_canvas(): Current page cleared."
                }
            )
        }

        if (lower.contains("delete") && lower.contains("page")) {
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Confirm: Delete the current whiteboard page?",
                pendingConfirmationPrompt = "Delete Current Page",
                pendingAction = {
                    val ok = actions.deleteCurrentPage()
                    if (ok) "Executed delete_page(): Page deleted." else "Cannot delete the only remaining page."
                }
            )
        }

        // 2. Pen color change
        val colorMap = mapOf(
            "blue" to Color(0xFF2563EB),
            "neela" to Color(0xFF2563EB),
            "red" to Color(0xFFEF4444),
            "laal" to Color(0xFFEF4444),
            "green" to Color(0xFF16A34A),
            "hara" to Color(0xFF16A34A),
            "black" to Color(0xFF0F172A),
            "yellow" to Color(0xFFEAB308),
            "orange" to Color(0xFFF97316),
            "purple" to Color(0xFF9333EA),
            "white" to Color.White
        )
        if ((lower.contains("color") || lower.contains("colour") || lower.contains("rang")) && colorMap.keys.any { lower.contains(it) }) {
            val matched = colorMap.entries.first { lower.contains(it.key) }
            actions.changePenColor(matched.value)
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Active pen color updated to ${matched.key}.",
                toolExecuted = "change_pen_color(${matched.key})"
            )
        }

        // 3. Brush size
        if (lower.contains("brush") || lower.contains("size") || lower.contains("thickness")) {
            val num = Regex("\\d+").find(lower)?.value?.toFloatOrNull()
            if (num != null) {
                val clamped = num.coerceIn(2f, 28f)
                actions.changeBrushSize(clamped)
                return AgentMessage(
                    id = System.nanoTime(),
                    isUser = false,
                    text = "Brush size changed to ${clamped.toInt()} px.",
                    toolExecuted = "change_brush_size(${clamped.toInt()})"
                )
            }
        }

        // 4. Background change
        if (lower.contains("background") || lower.contains("blackboard") || lower.contains("grid") || lower.contains("dark")) {
            val bg = when {
                lower.contains("blackboard") -> BoardBackground.BLACKBOARD
                lower.contains("dark") -> BoardBackground.DARK_SLATE
                lower.contains("grid") -> BoardBackground.LIGHT_GRID
                lower.contains("graph") -> BoardBackground.GRAPH_PAPER
                lower.contains("notebook") || lower.contains("ruled") -> BoardBackground.RULED
                else -> BoardBackground.WHITE
            }
            actions.changeBackground(bg)
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Canvas background switched to ${bg.label}.",
                toolExecuted = "change_canvas_background(${bg.name})"
            )
        }

        // 5. Create new page
        if ((lower.contains("new page") || lower.contains("naya page") || lower.contains("add page") || lower.contains("create page"))) {
            val pageNum = actions.createPage("Page")
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Created and switched to Page $pageNum.",
                toolExecuted = "create_page($pageNum)"
            )
        }

        // 6. Newton's Laws / Physics explanation on board
        if (lower.contains("newton")) {
            actions.drawText("Newton's Second Law of Motion", Offset(140f, 110f), Color(0xFF2563EB), 24f, true)
            actions.drawText("Formula: F = m × a", Offset(140f, 165f), Color(0xFF7C3AED), 22f, true)
            actions.drawText("Force equals mass multiplied by acceleration.", Offset(140f, 220f), Color(0xFF0F172A), 17f, false)
            actions.drawText("Example: Pushing a 10 kg box at 2 m/s² requires 20 N force.", Offset(140f, 265f), Color(0xFF16A34A), 17f, false)
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Added heading, F = m × a formula, explanation, and a real-world example onto the board.",
                toolExecuted = "draw_text() x4"
            )
        }

        // 7. 3D Models
        val modelMatch = Model3DKind.entries.firstOrNull {
            lower.contains(it.label.lowercase()) || lower.contains(it.name.lowercase().replace("_", " "))
        } ?: when {
            lower.contains("heart") -> Model3DKind.HUMAN_HEART
            lower.contains("dna") -> Model3DKind.DNA_HELIX
            lower.contains("solar") -> Model3DKind.SOLAR_SYSTEM
            lower.contains("atom") -> Model3DKind.ATOM_MODEL
            lower.contains("earth") || lower.contains("globe") -> Model3DKind.EARTH_GLOBE
            else -> null
        }
        if (modelMatch != null && (lower.contains("3d") || lower.contains("model") || lower.contains("insert") || lower.contains("show"))) {
            actions.insert3DModel(modelMatch)
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Placed interactive 3D ${modelMatch.label} on the board. Drag it to rotate.",
                toolExecuted = "insert_3d_model(${modelMatch.name})"
            )
        }

        // 8. Draw Shapes
        if (lower.contains("circle") || lower.contains("rectangle") || lower.contains("triangle") || lower.contains("star") || lower.contains("arrow")) {
            val kind = when {
                lower.contains("circle") -> ShapeKind.CIRCLE
                lower.contains("triangle") -> ShapeKind.TRIANGLE
                lower.contains("star") -> ShapeKind.STAR
                lower.contains("arrow") -> ShapeKind.ARROW
                else -> ShapeKind.RECTANGLE
            }
            val pts = ShapeUtils.buildShapePoints(kind, Offset(420f, 180f), Offset(740f, 440f))
            actions.drawStroke(
                BoardStroke(
                    id = System.nanoTime(),
                    points = pts,
                    color = Color(0xFF2563EB),
                    width = 5f,
                    penStyle = PenStyle.NORMAL
                )
            )
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Drew ${kind.label} on the whiteboard.",
                toolExecuted = "draw_shape(${kind.name})"
            )
        }

        // 9. Table creation
        if (lower.contains("table")) {
            val startX = 240f
            val startY = 160f
            val cellW = 180f
            val cellH = 70f
            for (r in 0..3) {
                actions.drawStroke(
                    BoardStroke(
                        id = System.nanoTime() + r,
                        points = listOf(Offset(startX, startY + r * cellH), Offset(startX + 3 * cellW, startY + r * cellH)),
                        color = Color(0xFF0F172A),
                        width = 3.5f
                    )
                )
            }
            for (c in 0..3) {
                actions.drawStroke(
                    BoardStroke(
                        id = System.nanoTime() + 10 + c,
                        points = listOf(Offset(startX + c * cellW, startY), Offset(startX + c * cellW, startY + 3 * cellH)),
                        color = Color(0xFF0F172A),
                        width = 3.5f
                    )
                )
            }
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Created a 3x3 table grid on the whiteboard.",
                toolExecuted = "create_table(3, 3)"
            )
        }

        // 10. Graph plotting (sin(x), x^2)
        if (lower.contains("graph") || lower.contains("plot") || lower.contains("sin") || lower.contains("parabola")) {
            val cx = 640f
            val cy = 340f
            actions.drawStroke(BoardStroke(System.nanoTime(), listOf(Offset(cx - 260f, cy), Offset(cx + 260f, cy)), Color(0xFF64748B), 3f))
            actions.drawStroke(BoardStroke(System.nanoTime() + 1, listOf(Offset(cx, cy - 180f), Offset(cx, cy + 180f)), Color(0xFF64748B), 3f))
            val curvePts = (-100..100).map { i ->
                val xNorm = i / 25f
                val yNorm = if (lower.contains("sin")) sin(xNorm * 1.4f) * 90f else -(xNorm * xNorm) * 10f
                Offset(cx + xNorm * 55f, cy - yNorm)
            }
            actions.drawStroke(BoardStroke(System.nanoTime() + 2, curvePts, Color(0xFF7C3AED), 5f))
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Plotted coordinate axes and mathematical curve on the board.",
                toolExecuted = "generate_graph()"
            )
        }

        // 11. Export / Create Presentation
        if (lower.contains("ppt") || lower.contains("presentation") || lower.contains("slides")) {
            val filePath = actions.exportPresentation()
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Generated PPTX presentation ($filePath) and opened share sheet.",
                toolExecuted = "export_presentation()"
            )
        }

        // 12. Math evaluation fallback or write note on board
        val mathRes = MathEvaluator.evaluate(q)
        if (mathRes.startsWith("=")) {
            actions.drawText("$q $mathRes", Offset(180f, 180f), Color(0xFF7C3AED), 22f, true)
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "Solved and pinned on board: $q $mathRes",
                toolExecuted = "draw_text(math_result)"
            )
        }

        // Default: Write teacher's note cleanly onto board
        actions.drawText(q, Offset(160f, 160f), Color(0xFF0F172A), 20f, false)
        return AgentMessage(
            id = System.nanoTime(),
            isUser = false,
            text = "Added text directly to the whiteboard. Try commands like: 'Write Newton's second law', 'Pen color blue', 'Create new page', 'Insert 3D Atom Model', or 'Plot sin graph'.",
            toolExecuted = "draw_text()"
        )
    }
}
