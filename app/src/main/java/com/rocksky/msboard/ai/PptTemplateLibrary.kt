package com.rocksky.msboard.ai

import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.model.BoardBackground

data class PptTemplateSpec(
    val id: String,
    val category: String, // Science | Math | SST | General
    val name: String,
    val background: BoardBackground,
    val customBgColor: Color? = null,
    val titleColor: Color,
    val subtitleColor: Color,
    val bodyColor: Color,
    val accentColor: Color,
    val cardBgColor: Color,
    val titleFont: String,
    val subtitleFont: String,
    val bodyFont: String,
    val badgeFont: String,
    val titleSizeSp: Float = 24f,
    val subtitleSizeSp: Float = 15.5f,
    val bodySizeSp: Float = 15f,
    val headerStyle: String = "accent_bar", // accent_bar | top_banner | double_rule | pill_badge
    val diagramOnLeft: Boolean = false
)

object PptTemplateLibrary {

    val TEMPLATES: List<PptTemplateSpec> = listOf(
        // ==================== SCIENCE (18) ====================
        PptTemplateSpec(
            id = "sci_bio_neon", category = "Science", name = "Biology Neon Lab",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF071512),
            titleColor = Color(0xFF34D399), subtitleColor = Color(0xFF6EE7B7), bodyColor = Color(0xFFECFDF5),
            accentColor = Color(0xFF10B981), cardBgColor = Color(0xFF064E3B),
            titleFont = "bold_poster", subtitleFont = "science_label", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "sci_bio_botanical", category = "Science", name = "Botanical Clean Ivory",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFF7FEE7),
            titleColor = Color(0xFF14532D), subtitleColor = Color(0xFF15803D), bodyColor = Color(0xFF1E293B),
            accentColor = Color(0xFF22C55E), cardBgColor = Color(0xFFDCFCE7),
            titleFont = "elegant_serif", subtitleFont = "academic", bodyFont = "sans", badgeFont = "diagram_tag",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "sci_anatomy_crimson", category = "Science", name = "Human Anatomy Dark",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF1A0B12),
            titleColor = Color(0xFFFB7185), subtitleColor = Color(0xFFFDA4AF), bodyColor = Color(0xFFFFF1F2),
            accentColor = Color(0xFFE11D48), cardBgColor = Color(0xFF4C0519),
            titleFont = "headline", subtitleFont = "science_label", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "sci_genetics_dna", category = "Science", name = "Genetics DNA Cyan",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF081226),
            titleColor = Color(0xFF38BDF8), subtitleColor = Color(0xFF7DD3FC), bodyColor = Color(0xFFF0F9FF),
            accentColor = Color(0xFF0284C7), cardBgColor = Color(0xFF0C4A6E),
            titleFont = "neon_display", subtitleFont = "mono", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "sci_physics_quantum", category = "Science", name = "Physics Quantum Slate",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0B1120),
            titleColor = Color(0xFFFACC15), subtitleColor = Color(0xFF38BDF8), bodyColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFFF59E0B), cardBgColor = Color(0xFF1E293B),
            titleFont = "bold_poster", subtitleFont = "formula", bodyFont = "sans", badgeFont = "mono",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "sci_physics_optics", category = "Science", name = "Optics & Light Prism",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF110E24),
            titleColor = Color(0xFFC084FC), subtitleColor = Color(0xFF67E8F9), bodyColor = Color(0xFFF5F3FF),
            accentColor = Color(0xFFA855F7), cardBgColor = Color(0xFF2E1065),
            titleFont = "neon_display", subtitleFont = "science_label", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "sci_physics_chalk", category = "Science", name = "Mechanics Chalkboard",
            background = BoardBackground.BLACKBOARD, customBgColor = Color(0xFF0F2419),
            titleColor = Color(0xFFFEF08A), subtitleColor = Color(0xFFBAE6FD), bodyColor = Color(0xFFFFFFFF),
            accentColor = Color(0xFFFDE047), cardBgColor = Color(0xFF1B3B2B),
            titleFont = "chalk", subtitleFont = "handwriting", bodyFont = "chalkboard", badgeFont = "chalk",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "sci_chem_periodic", category = "Science", name = "Chemistry Periodic Dark",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF091521),
            titleColor = Color(0xFF2DD4BF), subtitleColor = Color(0xFF99F6E4), bodyColor = Color(0xFFF0FDFA),
            accentColor = Color(0xFF14B8A6), cardBgColor = Color(0xFF134E4A),
            titleFont = "headline", subtitleFont = "formula", bodyFont = "modern_clean", badgeFont = "mono",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "sci_chem_organic", category = "Science", name = "Organic Chem Emerald",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF061B1A),
            titleColor = Color(0xFF4ADE80), subtitleColor = Color(0xFFA7F3D0), bodyColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFF10B981), cardBgColor = Color(0xFF065F46),
            titleFont = "science_label", subtitleFont = "mono", bodyFont = "academic", badgeFont = "badge_caps",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "sci_chem_lab_ivory", category = "Science", name = "Chemistry Lab Clean",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFF8FAFC),
            titleColor = Color(0xFF0369A1), subtitleColor = Color(0xFF0F766E), bodyColor = Color(0xFF0F172A),
            accentColor = Color(0xFF0EA5E9), cardBgColor = Color(0xFFE0F2FE),
            titleFont = "academic", subtitleFont = "science_label", bodyFont = "sans", badgeFont = "diagram_tag",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "sci_astro_cosmos", category = "Science", name = "Space & Cosmos Indigo",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF05081A),
            titleColor = Color(0xFFFDE047), subtitleColor = Color(0xFF93C5FD), bodyColor = Color(0xFFE2E8F0),
            accentColor = Color(0xFF6366F1), cardBgColor = Color(0xFF1E1B4B),
            titleFont = "neon_display", subtitleFont = "modern_clean", bodyFont = "sans", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "sci_ecology_forest", category = "Science", name = "Ecology & Environment",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0C1D13),
            titleColor = Color(0xFFA3E635), subtitleColor = Color(0xFFBEF264), bodyColor = Color(0xFFF7FEE7),
            accentColor = Color(0xFF84CC16), cardBgColor = Color(0xFF1A2E05),
            titleFont = "bold_poster", subtitleFont = "academic", bodyFont = "modern_clean", badgeFont = "diagram_tag",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "sci_micro_cyan", category = "Science", name = "Microbiology Crystal",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFECFEFF),
            titleColor = Color(0xFF155E75), subtitleColor = Color(0xFF0E7490), bodyColor = Color(0xFF0F172A),
            accentColor = Color(0xFF06B6D4), cardBgColor = Color(0xFFCFFAFE),
            titleFont = "headline", subtitleFont = "science_label", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "sci_neuro_violet", category = "Science", name = "Neuroscience Violet",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF160B2E),
            titleColor = Color(0xFFE879F9), subtitleColor = Color(0xFFC4B5FD), bodyColor = Color(0xFFFAF5FF),
            accentColor = Color(0xFFD946EF), cardBgColor = Color(0xFF3B0764),
            titleFont = "bold_poster", subtitleFont = "science_label", bodyFont = "sans", badgeFont = "badge_caps",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "sci_thermo_amber", category = "Science", name = "Thermodynamics Amber",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF1C1008),
            titleColor = Color(0xFFFB923C), subtitleColor = Color(0xFFFDE68A), bodyColor = Color(0xFFFFFBEB),
            accentColor = Color(0xFFF97316), cardBgColor = Color(0xFF431407),
            titleFont = "headline", subtitleFont = "formula", bodyFont = "modern_clean", badgeFont = "mono",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "sci_electro_circuit", category = "Science", name = "Electricity & Circuits",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF091428),
            titleColor = Color(0xFFFACC15), subtitleColor = Color(0xFF60A5FA), bodyColor = Color(0xFFF1F5F9),
            accentColor = Color(0xFFEAB308), cardBgColor = Color(0xFF172554),
            titleFont = "mono", subtitleFont = "code", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "sci_env_clean", category = "Science", name = "Green Earth Clean",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFF0FDF4),
            titleColor = Color(0xFF166534), subtitleColor = Color(0xFF047857), bodyColor = Color(0xFF1E293B),
            accentColor = Color(0xFF16A34A), cardBgColor = Color(0xFFDCFCE7),
            titleFont = "modern_clean", subtitleFont = "academic", bodyFont = "sans", badgeFont = "diagram_tag",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "sci_fair_poster", category = "Science", name = "Science Exhibition Pro",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0F172A),
            titleColor = Color(0xFF38BDF8), subtitleColor = Color(0xFFF472B6), bodyColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFF0EA5E9), cardBgColor = Color(0xFF1E293B),
            titleFont = "bold_poster", subtitleFont = "headline", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "top_banner"
        ),

        // ==================== MATH (16) ====================
        PptTemplateSpec(
            id = "math_geom_blueprint", category = "Math", name = "Geometry Blueprint Pro",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0A1931),
            titleColor = Color(0xFF7DD3FC), subtitleColor = Color(0xFFFDE047), bodyColor = Color(0xFFF0F9FF),
            accentColor = Color(0xFF38BDF8), cardBgColor = Color(0xFF172554),
            titleFont = "math_serif", subtitleFont = "formula", bodyFont = "modern_clean", badgeFont = "mono",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "math_algebra_chalk", category = "Math", name = "Algebra Chalkboard",
            background = BoardBackground.BLACKBOARD, customBgColor = Color(0xFF0D2117),
            titleColor = Color(0xFFFDE047), subtitleColor = Color(0xFF86EFAC), bodyColor = Color(0xFFFFFFFF),
            accentColor = Color(0xFFFACC15), cardBgColor = Color(0xFF143625),
            titleFont = "chalk", subtitleFont = "formula", bodyFont = "chalkboard", badgeFont = "chalk",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "math_trig_navy", category = "Math", name = "Trigonometry Navy Gold",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0F172A),
            titleColor = Color(0xFFFBBF24), subtitleColor = Color(0xFF38BDF8), bodyColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFFF59E0B), cardBgColor = Color(0xFF1E293B),
            titleFont = "formal_exam", subtitleFont = "math_serif", bodyFont = "academic", badgeFont = "badge_caps",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "math_calc_serif", category = "Math", name = "Calculus Academic Serif",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFFAF8F5),
            titleColor = Color(0xFF1E3A8A), subtitleColor = Color(0xFF7C3AED), bodyColor = Color(0xFF0F172A),
            accentColor = Color(0xFF2563EB), cardBgColor = Color(0xFFDBEAFE),
            titleFont = "classic_book", subtitleFont = "math_serif", bodyFont = "academic", badgeFont = "formal_exam",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "math_mensuration_3d", category = "Math", name = "Mensuration 3D Dark",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF131129),
            titleColor = Color(0xFFA78BFA), subtitleColor = Color(0xFF67E8F9), bodyColor = Color(0xFFF5F3FF),
            accentColor = Color(0xFF8B5CF6), cardBgColor = Color(0xFF2E1065),
            titleFont = "bold_poster", subtitleFont = "formula", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "math_stats_slate", category = "Math", name = "Statistics Data Slate",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0F1B2B),
            titleColor = Color(0xFF2DD4BF), subtitleColor = Color(0xFFFCA5A5), bodyColor = Color(0xFFF1F5F9),
            accentColor = Color(0xFF14B8A6), cardBgColor = Color(0xFF1E293B),
            titleFont = "headline", subtitleFont = "mono", bodyFont = "sans", badgeFont = "code",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "math_coord_clean", category = "Math", name = "Coordinate Grid Clean",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFF8FAFC),
            titleColor = Color(0xFF0F172A), subtitleColor = Color(0xFF2563EB), bodyColor = Color(0xFF1E293B),
            accentColor = Color(0xFF3B82F6), cardBgColor = Color(0xFFEFF6FF),
            titleFont = "modern_clean", subtitleFont = "formula", bodyFont = "sans", badgeFont = "mono",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "math_number_classic", category = "Math", name = "Number Theory Classic",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFFFFBEB),
            titleColor = Color(0xFF92400E), subtitleColor = Color(0xFFB45309), bodyColor = Color(0xFF1C1917),
            accentColor = Color(0xFFD97706), cardBgColor = Color(0xFFFEF3C7),
            titleFont = "elegant_serif", subtitleFont = "academic", bodyFont = "classic_book", badgeFont = "formal_exam",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "math_prob_teal", category = "Math", name = "Probability & Sets Teal",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF071A1E),
            titleColor = Color(0xFF5EEAD4), subtitleColor = Color(0xFFFDE047), bodyColor = Color(0xFFF0FDFA),
            accentColor = Color(0xFF0D9488), cardBgColor = Color(0xFF115E59),
            titleFont = "headline", subtitleFont = "math_serif", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "math_matrices_mono", category = "Math", name = "Matrices & Vectors Mono",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF090D16),
            titleColor = Color(0xFF60A5FA), subtitleColor = Color(0xFFC084FC), bodyColor = Color(0xFFE2E8F0),
            accentColor = Color(0xFF3B82F6), cardBgColor = Color(0xFF1E293B),
            titleFont = "code", subtitleFont = "mono", bodyFont = "modern_clean", badgeFont = "code",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "math_olympiad_ivory", category = "Math", name = "Olympiad Exam Ivory",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFFFFFFF),
            titleColor = Color(0xFF1D4ED8), subtitleColor = Color(0xFF0F172A), bodyColor = Color(0xFF1E293B),
            accentColor = Color(0xFF2563EB), cardBgColor = Color(0xFFDBEAFE),
            titleFont = "formal_exam", subtitleFont = "academic", bodyFont = "math_serif", badgeFont = "badge_caps",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "math_vedic_saffron", category = "Math", name = "Vedic Math Saffron",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF1F1209),
            titleColor = Color(0xFFFB923C), subtitleColor = Color(0xFFFDE047), bodyColor = Color(0xFFFFF7ED),
            accentColor = Color(0xFFEA580C), cardBgColor = Color(0xFF431407),
            titleFont = "bold_poster", subtitleFont = "academic", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "math_linear_indigo", category = "Math", name = "Linear Equations Indigo",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0E132B),
            titleColor = Color(0xFF818CF8), subtitleColor = Color(0xFF34D399), bodyColor = Color(0xFFEEF2FF),
            accentColor = Color(0xFF6366F1), cardBgColor = Color(0xFF1E1B4B),
            titleFont = "headline", subtitleFont = "formula", bodyFont = "sans", badgeFont = "mono",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "math_olympiad_gold", category = "Math", name = "Theorem Proof Gold",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0B1220),
            titleColor = Color(0xFFFCD34D), subtitleColor = Color(0xFF93C5FD), bodyColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFFD97706), cardBgColor = Color(0xFF1E293B),
            titleFont = "math_serif", subtitleFont = "formal_exam", bodyFont = "academic", badgeFont = "badge_caps",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "math_graphs_cyan", category = "Math", name = "Functions & Graphs",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF071626),
            titleColor = Color(0xFF22D3EE), subtitleColor = Color(0xFFF472B6), bodyColor = Color(0xFFECFEFF),
            accentColor = Color(0xFF06B6D4), cardBgColor = Color(0xFF164E63),
            titleFont = "neon_display", subtitleFont = "formula", bodyFont = "modern_clean", badgeFont = "mono",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "math_formula_mint", category = "Math", name = "Formula Capsule Mint",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFF0FDF4),
            titleColor = Color(0xFF065F46), subtitleColor = Color(0xFF047857), bodyColor = Color(0xFF0F172A),
            accentColor = Color(0xFF10B981), cardBgColor = Color(0xFFD1FAE5),
            titleFont = "bold_poster", subtitleFont = "formula", bodyFont = "academic", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),

        // ==================== SST (14) ====================
        PptTemplateSpec(
            id = "sst_history_parchment", category = "SST", name = "History Royal Parchment",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFFEF9EF),
            titleColor = Color(0xFF78350F), subtitleColor = Color(0xFF9A3412), bodyColor = Color(0xFF292524),
            accentColor = Color(0xFFB45309), cardBgColor = Color(0xFFFEF3C7),
            titleFont = "classic_book", subtitleFont = "elegant_serif", bodyFont = "academic", badgeFont = "formal_exam",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "sst_ancient_gold", category = "SST", name = "Ancient Civilizations Gold",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF1C140D),
            titleColor = Color(0xFFFBBF24), subtitleColor = Color(0xFFFDE68A), bodyColor = Color(0xFFFFFBEB),
            accentColor = Color(0xFFD97706), cardBgColor = Color(0xFF451A03),
            titleFont = "elegant_serif", subtitleFont = "classic_book", bodyFont = "academic", badgeFont = "badge_caps",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "sst_modern_chronicle", category = "SST", name = "Modern History Chronicle",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFF5F5F4),
            titleColor = Color(0xFF1C1917), subtitleColor = Color(0xFF991B1B), bodyColor = Color(0xFF292524),
            accentColor = Color(0xFFDC2626), cardBgColor = Color(0xFFFEE2E2),
            titleFont = "formal_exam", subtitleFont = "headline", bodyFont = "classic_book", badgeFont = "typewriter",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "sst_freedom_tricolor", category = "SST", name = "Indian Heritage & Freedom",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0D1B2A),
            titleColor = Color(0xFFFB923C), subtitleColor = Color(0xFF4ADE80), bodyColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFFF97316), cardBgColor = Color(0xFF1E293B),
            titleFont = "bold_poster", subtitleFont = "academic", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "sst_geo_atlas", category = "SST", name = "Geography Earth Atlas",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF082032),
            titleColor = Color(0xFF38BDF8), subtitleColor = Color(0xFF4ADE80), bodyColor = Color(0xFFF0F9FF),
            accentColor = Color(0xFF0EA5E9), cardBgColor = Color(0xFF0C4A6E),
            titleFont = "headline", subtitleFont = "diagram_tag", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "sst_geo_monsoon", category = "SST", name = "Climate & Monsoon Teal",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFF0FDFA),
            titleColor = Color(0xFF115E59), subtitleColor = Color(0xFF0369A1), bodyColor = Color(0xFF0F172A),
            accentColor = Color(0xFF14B8A6), cardBgColor = Color(0xFFCCFBF1),
            titleFont = "modern_clean", subtitleFont = "academic", bodyFont = "sans", badgeFont = "diagram_tag",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "sst_geo_physical", category = "SST", name = "Physical Geography Slate",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF111827),
            titleColor = Color(0xFF34D399), subtitleColor = Color(0xFFFCD34D), bodyColor = Color(0xFFF3F4F6),
            accentColor = Color(0xFF10B981), cardBgColor = Color(0xFF1F2937),
            titleFont = "bold_poster", subtitleFont = "science_label", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "sst_polity_navy", category = "SST", name = "Indian Polity & Civics",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0F172A),
            titleColor = Color(0xFF60A5FA), subtitleColor = Color(0xFFFBBF24), bodyColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFF3B82F6), cardBgColor = Color(0xFF1E293B),
            titleFont = "formal_exam", subtitleFont = "academic", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "sst_constitution_cream", category = "SST", name = "Constitution & Rights",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFFFFBF2),
            titleColor = Color(0xFF1E3A8A), subtitleColor = Color(0xFF92400E), bodyColor = Color(0xFF1E293B),
            accentColor = Color(0xFF1D4ED8), cardBgColor = Color(0xFFDBEAFE),
            titleFont = "classic_book", subtitleFont = "formal_exam", bodyFont = "academic", badgeFont = "elegant_serif",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "sst_civics_blue", category = "SST", name = "Democracy & Governance",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFEFF6FF),
            titleColor = Color(0xFF1E40AF), subtitleColor = Color(0xFF0369A1), bodyColor = Color(0xFF0F172A),
            accentColor = Color(0xFF2563EB), cardBgColor = Color(0xFFDBEAFE),
            titleFont = "headline", subtitleFont = "modern_clean", bodyFont = "sans", badgeFont = "badge_caps",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "sst_econ_slate", category = "SST", name = "Economics & GDP Slate",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0B1320),
            titleColor = Color(0xFF4ADE80), subtitleColor = Color(0xFF38BDF8), bodyColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFF22C55E), cardBgColor = Color(0xFF1E293B),
            titleFont = "bold_poster", subtitleFont = "mono", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "sst_trade_emerald", category = "SST", name = "Global Trade & Finance",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF051C16),
            titleColor = Color(0xFFFCD34D), subtitleColor = Color(0xFF6EE7B7), bodyColor = Color(0xFFECFDF5),
            accentColor = Color(0xFF10B981), cardBgColor = Color(0xFF064E3B),
            titleFont = "headline", subtitleFont = "academic", bodyFont = "modern_clean", badgeFont = "mono",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "sst_socio_ivory", category = "SST", name = "Society & Culture Ivory",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFFFF7ED),
            titleColor = Color(0xFF9A3412), subtitleColor = Color(0xFFC2410C), bodyColor = Color(0xFF1C1917),
            accentColor = Color(0xFFEA580C), cardBgColor = Color(0xFFFFEDD5),
            titleFont = "elegant_serif", subtitleFont = "academic", bodyFont = "sans", badgeFont = "classic_book",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "sst_heritage_terracotta", category = "SST", name = "World Heritage Terracotta",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF23110D),
            titleColor = Color(0xFFFDBA74), subtitleColor = Color(0xFFFDE68A), bodyColor = Color(0xFFFFF7ED),
            accentColor = Color(0xFFEA580C), cardBgColor = Color(0xFF431407),
            titleFont = "classic_book", subtitleFont = "headline", bodyFont = "academic", badgeFont = "badge_caps",
            headerStyle = "double_rule"
        ),

        // ==================== GENERAL & REVISION (6) ====================
        PptTemplateSpec(
            id = "dark_pro", category = "General", name = "Executive Dark Pro",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0F172A),
            titleColor = Color(0xFF38BDF8), subtitleColor = Color(0xFFFBBF24), bodyColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFF38BDF8), cardBgColor = Color(0xFF1E293B),
            titleFont = "bold_poster", subtitleFont = "headline", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "top_banner"
        ),
        PptTemplateSpec(
            id = "light_clean", category = "General", name = "Minimal Ivory Clean",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFFFFFFF),
            titleColor = Color(0xFF1E3A8A), subtitleColor = Color(0xFF2563EB), bodyColor = Color(0xFF0F172A),
            accentColor = Color(0xFF2563EB), cardBgColor = Color(0xFFDBEAFE),
            titleFont = "elegant_serif", subtitleFont = "academic", bodyFont = "sans", badgeFont = "modern_clean",
            headerStyle = "accent_bar"
        ),
        PptTemplateSpec(
            id = "chalkboard", category = "General", name = "Classroom Chalkboard",
            background = BoardBackground.BLACKBOARD, customBgColor = Color(0xFF0F2419),
            titleColor = Color(0xFFFEF08A), subtitleColor = Color(0xFF67E8F9), bodyColor = Color(0xFFFFFFFF),
            accentColor = Color(0xFFFDE047), cardBgColor = Color(0xFF1B3B2B),
            titleFont = "chalk", subtitleFont = "handwriting", bodyFont = "chalkboard", badgeFont = "chalk",
            headerStyle = "double_rule"
        ),
        PptTemplateSpec(
            id = "modern_purple", category = "General", name = "Modern Purple Neon",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF160E2E),
            titleColor = Color(0xFFD8B4FE), subtitleColor = Color(0xFF67E8F9), bodyColor = Color(0xFFFAF5FF),
            accentColor = Color(0xFFA855F7), cardBgColor = Color(0xFF2E1065),
            titleFont = "neon_display", subtitleFont = "headline", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "gen_revision_cards", category = "General", name = "Quick Revision Capsule",
            background = BoardBackground.DARK_SLATE, customBgColor = Color(0xFF0D1526),
            titleColor = Color(0xFF4ADE80), subtitleColor = Color(0xFFFACC15), bodyColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFF22C55E), cardBgColor = Color(0xFF1E293B),
            titleFont = "headline", subtitleFont = "bold_poster", bodyFont = "modern_clean", badgeFont = "badge_caps",
            headerStyle = "pill_badge"
        ),
        PptTemplateSpec(
            id = "gen_exam_high_contrast", category = "General", name = "Board Exam High Contrast",
            background = BoardBackground.WHITE, customBgColor = Color(0xFFF8FAFC),
            titleColor = Color(0xFF0F172A), subtitleColor = Color(0xFFDC2626), bodyColor = Color(0xFF0F172A),
            accentColor = Color(0xFFEF4444), cardBgColor = Color(0xFFFEE2E2),
            titleFont = "formal_exam", subtitleFont = "bold_poster", bodyFont = "academic", badgeFont = "badge_caps",
            headerStyle = "top_banner"
        )
    )

    fun resolve(templateId: String?, theme: String?, topic: String): PptTemplateSpec {
        val tid = templateId?.trim()?.lowercase().orEmpty()
        if (tid.isNotBlank()) {
            TEMPLATES.firstOrNull { it.id.equals(tid, ignoreCase = true) }?.let { return it }
            TEMPLATES.firstOrNull { it.name.lowercase().contains(tid) || tid.contains(it.id.lowercase()) }?.let { return it }
        }
        val t = topic.lowercase()
        return when {
            listOf("plant cell", "animal cell", "mitosis", "photosynthesis", "leaf", "botany", "flower").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sci_bio_neon" }
            listOf("heart", "brain", "kidney", "lungs", "blood", "digest", "nervous", "eye", "anatomy").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sci_anatomy_crimson" }
            listOf("dna", "gene", "genetics", "chromosome", "rna", "heredity").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sci_genetics_dna" }
            listOf("optics", "lens", "mirror", "prism", "light", "reflection", "refraction").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sci_physics_optics" }
            listOf("electric", "circuit", "ohm", "current", "magnet", "voltage").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sci_electro_circuit" }
            listOf("physics", "force", "motion", "newton", "gravity", "energy", "wave", "pendulum").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sci_physics_quantum" }
            listOf("chem", "atom", "periodic", "bond", "acid", "base", "reaction", "carbon", "organic").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sci_chem_periodic" }
            listOf("space", "solar", "planet", "moon", "star", "universe", "galaxy").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sci_astro_cosmos" }
            listOf("geometry", "triangle", "circle", "angle", "pythagoras", "quadrilateral").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "math_geom_blueprint" }
            listOf("trig", "sin", "cos", "tan").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "math_trig_navy" }
            listOf("algebra", "quadratic", "equation", "polynomial").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "math_linear_indigo" }
            listOf("mensuration", "volume", "surface area", "cube", "cylinder", "cone", "sphere").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "math_mensuration_3d" }
            listOf("calculus", "integral", "derivative", "limit").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "math_calc_serif" }
            listOf("stat", "mean", "median", "mode", "probability", "data").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "math_stats_slate" }
            listOf("history", "mughal", "empire", "war", "revolution", "ancient", "indus", "maurya", "gupta").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sst_ancient_gold" }
            listOf("freedom", "gandhi", "1857", "1947", "independence", "nationalism").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sst_freedom_tricolor" }
            listOf("geography", "river", "mountain", "soil", "climate", "monsoon", "resource", "agriculture").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sst_geo_atlas" }
            listOf("civics", "constitution", "parliament", "democracy", "rights", "polity", "government").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sst_polity_navy" }
            listOf("econom", "gdp", "money", "bank", "market", "trade", "sector", "globalisation").any { t.contains(it) } ->
                TEMPLATES.first { it.id == "sst_econ_slate" }
            else -> {
                val th = theme?.trim()?.lowercase().orEmpty()
                TEMPLATES.firstOrNull { it.id == th } ?: TEMPLATES.first { it.id == "dark_pro" }
            }
        }
    }

    fun catalogSummaryForAi(): String {
        return TEMPLATES.joinToString(", ") { "${it.id}(${it.category}:${it.name})" }
    }
}
