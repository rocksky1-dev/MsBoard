package com.rocksky.msboard.model

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

enum class DockTool {
    SELECT,
    PEN,
    ERASER,
    SHAPES,
    MODEL_3D,
    GEOMETRY,
    INSERT,
    MORE
}

enum class PenInputMode(val label: String) {
    NORMAL("Pen"),
    SHAPE_PEN("Shape Pen"),
    STAR_PEN("Star Pen"),
    HIGHLIGHTER("Highlight")
}

enum class PenStyle(val label: String) {
    NORMAL("Normal Pen"),
    BRUSH("Brush Pen"),
    PENCIL("Pencil"),
    MARKER("Marker"),
    HIGHLIGHTER("Highlighter"),
    NEON("Neon Pen"),
    CALLIGRAPHY("Calligraphy"),
    STAR_STAMP("Star Pen"),
    LASER("Laser")
}

enum class EraserMode(val label: String, val radius: Float) {
    SMALL("Small", 18f),
    MEDIUM("Medium", 38f),
    LARGE("Large", 72f),
    OBJECT("Object", 28f)
}

enum class ShapeKind(val label: String) {
    AUTO("Auto Snap"),
    LINE("Line"),
    DASHED_LINE("Dashed"),
    ARROW("Arrow"),
    DOUBLE_ARROW("2-Arrow"),
    RECTANGLE("Rectangle"),
    SQUARE("Square"),
    ROUNDED_RECT("Rounded"),
    CIRCLE("Circle"),
    SEMICIRCLE("Semicircle"),
    ELLIPSE("Ellipse"),
    TRIANGLE("Triangle"),
    RIGHT_TRIANGLE("Right Tri"),
    ISOSCELES_TRIANGLE("Isosceles"),
    RHOMBUS("Rhombus"),
    DIAMOND("Diamond"),
    PARALLELOGRAM("Parallelogram"),
    TRAPEZOID("Trapezoid"),
    PENTAGON("Pentagon"),
    HEXAGON("Hexagon"),
    HEPTAGON("Heptagon"),
    OCTAGON("Octagon"),
    STAR("5-Star"),
    STAR_4("4-Star"),
    STAR_6("6-Star"),
    CROSS("Cross"),
    HEART("Heart"),
    CRESCENT("Crescent"),
    SPEECH_BUBBLE("Bubble"),
    CLOUD("Cloud"),
    LIGHTNING("Lightning"),
    RING("Ring"),
    SECTOR("Sector"),
    ARC("Arc"),
    COORDINATE_AXES("X-Y Axes"),
    NUMBER_LINE("Number Line"),
    CUBE_3D("Cube"),
    CUBOID_3D("Cuboid"),
    CYLINDER("Cylinder"),
    CONE("Cone"),
    PYRAMID_3D("Pyramid"),
    SPHERE_3D("Sphere"),
    PRISM_3D("Prism")
}

enum class Model3DCategory(val label: String) {
    ALL("All"),
    PHYSICS("Physics"),
    CHEMISTRY("Chemistry"),
    BIOLOGY("Biology"),
    ASTRONOMY("Astronomy"),
    MATHEMATICS("Mathematics"),
    GEOGRAPHY("Geography")
}

enum class Model3DKind(val label: String, val category: Model3DCategory, val summary: String) {
    CUBE("Cube", Model3DCategory.MATHEMATICS, "6-face regular hexahedron"),
    PYRAMID("Pyramid", Model3DCategory.MATHEMATICS, "Square-base 3D pyramid"),
    OCTAHEDRON("Octahedron", Model3DCategory.MATHEMATICS, "8-face regular polyhedron"),
    PRISM("Triangular Prism", Model3DCategory.MATHEMATICS, "3D triangular prism"),
    ATOM_MODEL("Atom Model", Model3DCategory.PHYSICS, "Nucleus with 3 orbital electron rings"),
    ELECTRIC_MOTOR("Electric Motor", Model3DCategory.PHYSICS, "Armature coil & magnetic field poles"),
    PENDULUM("Simple Pendulum", Model3DCategory.PHYSICS, "Pivot, rod, and oscillating bob"),
    WATER_MOLECULE("H2O Molecule", Model3DCategory.CHEMISTRY, "Bent 104.5 deg molecular geometry"),
    DNA_HELIX("DNA Structure", Model3DCategory.BIOLOGY, "Double-helix strand with base pairs"),
    HUMAN_HEART("Human Heart", Model3DCategory.BIOLOGY, "4-chamber anatomical 3D model"),
    PLANT_CELL("Plant Cell", Model3DCategory.BIOLOGY, "Cell wall, nucleus & organelles"),
    SOLAR_SYSTEM("Solar System", Model3DCategory.ASTRONOMY, "Sun with concentric planetary orbits"),
    EARTH_GLOBE("Earth Structure", Model3DCategory.GEOGRAPHY, "3D latitude/longitude globe"),
    VOLCANO("Volcano Structure", Model3DCategory.GEOGRAPHY, "Magma chamber, vent & cone")
}

enum class BoardBackground(val label: String) {
    WHITE("Pure White"),
    LIGHT_GRID("Grid Paper"),
    MATH_GRID("Math Grid"),
    GRAPH_PAPER("Graph Paper"),
    DOTTED("Dotted Paper"),
    RULED("Notebook"),
    MUSIC_SHEET("Music Sheet"),
    ISOMETRIC("Isometric"),
    DARK_SLATE("Dark Mode"),
    BLACKBOARD("Blackboard")
}

data class BoardStroke(
    val id: Long,
    val points: List<Offset>,
    val color: Color,
    val width: Float,
    val opacity: Float = 1f,
    val penStyle: PenStyle = PenStyle.NORMAL,
    val fillColor: Color? = null,
    val dashed: Boolean = false,
    val isLocked: Boolean = false,
    val groupId: Long? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val pointWidths: List<Float> = emptyList(),
    val isGeometric: Boolean = false,
    val blinkFade: Boolean = false,
    val isRainbow: Boolean = false
)

data class BoardTextItem(
    val id: Long,
    val text: String,
    val position: Offset,
    val color: Color = Color(0xFF0F172A),
    val fontSizeSp: Float = 18f,
    val isBold: Boolean = false,
    val bgColor: Color? = null,
    val isLocked: Boolean = false,
    val fontStyleName: String = "sans",
    val maxWidthPx: Float = 0f,
    val maxHeightPx: Float = 0f,
    val textAlign: String = "left",
    val slideNormX: Float? = null,
    val slideNormY: Float? = null,
    val slideNormW: Float? = null,
    val slideNormH: Float? = null,
    val slideBaseScale: Float = 1f,
    val placeholderId: String? = null
)

data class Board3DObject(
    val id: Long,
    val kind: Model3DKind,
    val center: Offset,
    val size: Float = 135f,
    val yawRad: Float = 0.55f,
    val pitchRad: Float = 0.35f,
    val color: Color = Color(0xFF2563EB),
    val isLocked: Boolean = false
)

data class BoardSketchfabModel(
    val id: Long,
    val uid: String,
    val title: String,
    val embedUrl: String,
    val position: Offset,
    val widthDp: Float = 420f,
    val heightDp: Float = 280f,
    val isLocked: Boolean = false,
    val slideNormX: Float? = null,
    val slideNormY: Float? = null,
    val slideNormW: Float? = null,
    val slideNormH: Float? = null
)

data class BoardImageItem(
    val id: Long,
    val bitmap: Bitmap,
    val position: Offset,
    val sizeDp: Float = 220f,
    val isLocked: Boolean = false,
    val slideNormX: Float? = null,
    val slideNormY: Float? = null,
    val slideNormW: Float? = null,
    val slideNormH: Float? = null
)

enum class BoardMediaType {
    GIF,
    VIDEO
}

data class BoardMediaItem(
    val id: Long,
    val type: BoardMediaType,
    val filePath: String,
    val title: String = "",
    val position: Offset,
    val widthDp: Float = 420f,
    val heightDp: Float = 260f,
    val isLocked: Boolean = false,
    val isSlideEmbedded: Boolean = false,
    val normX: Float = 0f,
    val normY: Float = 0f,
    val normW: Float = 0f,
    val normH: Float = 0f
)

data class BoardPageSnapshot(
    val background: BoardBackground,
    val customBackgroundColor: Int?,
    val backgroundBitmap: Bitmap?,
    val strokes: List<BoardStroke>,
    val textItems: List<BoardTextItem>,
    val models3D: List<Board3DObject>,
    val sketchfabModels: List<BoardSketchfabModel>,
    val images: List<BoardImageItem>,
    val mediaItems: List<BoardMediaItem> = emptyList()
)

data class QuizSlidePayload(
    val question: String,
    val optA: String,
    val optB: String,
    val optC: String,
    val optD: String,
    val correctOption: String? = null
)

data class TemplateSlidePayload(
    val templateId: String,
    val fields: Map<String, String> = emptyMap(),
    val diagramQuery: String? = null,
    val model3dName: String? = null,
    val fittedFontPt: Map<String, Int> = emptyMap()
)

data class BoardPage(
    val id: Int,
    val title: String = "Page $id",
    val background: BoardBackground = BoardBackground.DARK_SLATE,
    val customBackgroundColor: Int? = 0xFF000000.toInt(),
    val backgroundBitmap: Bitmap? = null,
    val quizSlidePayload: QuizSlidePayload? = null,
    val templateSlideData: TemplateSlidePayload? = null,
    val strokes: List<BoardStroke> = emptyList(),
    val textItems: List<BoardTextItem> = emptyList(),
    val models3D: List<Board3DObject> = emptyList(),
    val sketchfabModels: List<BoardSketchfabModel> = emptyList(),
    val images: List<BoardImageItem> = emptyList(),
    val mediaItems: List<BoardMediaItem> = emptyList(),
    val undoHistory: List<BoardPageSnapshot> = emptyList(),
    val redoHistory: List<BoardPageSnapshot> = emptyList(),
    val isSlideLocked: Boolean = false
) {
    fun toSnapshot(): BoardPageSnapshot = BoardPageSnapshot(
        background = background,
        customBackgroundColor = customBackgroundColor,
        backgroundBitmap = backgroundBitmap,
        strokes = strokes,
        textItems = textItems,
        models3D = models3D,
        sketchfabModels = sketchfabModels,
        images = images,
        mediaItems = mediaItems
    )

    fun restoreSnapshot(snap: BoardPageSnapshot): BoardPage = copy(
        background = snap.background,
        customBackgroundColor = snap.customBackgroundColor,
        backgroundBitmap = snap.backgroundBitmap,
        strokes = snap.strokes,
        textItems = snap.textItems,
        models3D = snap.models3D,
        sketchfabModels = snap.sketchfabModels,
        images = snap.images,
        mediaItems = snap.mediaItems
    )
}
