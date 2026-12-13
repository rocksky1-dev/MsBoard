package com.rocksky.msboard.ppt

import androidx.annotation.DrawableRes
import com.rocksky.msboard.R

enum class PlaceholderType {
    TITLE,
    SECTION_HEADING,
    PARAGRAPH,
    KEY_POINT,
    IMAGE,
    DIAGRAM,
    DIAGRAM_NAME,
    MODEL_3D,
    MODEL_LABEL,
    MODEL_NAME,
    FORMULA,
    EQUATION,
    QUICK_FACT,
    TIMELINE_DATE,
    TIMELINE_TITLE,
    COMPARISON_ITEM
}

enum class PlaceholderAlign {
    LEFT,
    CENTER
}

data class TemplatePlaceholder(
    val id: String,
    val type: PlaceholderType,
    val sectionName: String,
    val xNorm: Float,
    val yNorm: Float,
    val wNorm: Float,
    val hNorm: Float,
    val fontFamily: String = "Segoe UI",
    val fontSizePt: Int = 15,
    val isBold: Boolean = false,
    val align: PlaceholderAlign = PlaceholderAlign.LEFT,
    val colorHex: String = "#0F172A",
    val maxChars: Int = 180,
    val maxLines: Int = 4,
    val minFontSizePt: Int = 10,
    val paddingXNorm: Float = 0.008f,
    val paddingYNorm: Float = 0.006f,
    val supportedContentTypes: Set<PlaceholderType> = setOf(type)
)

data class PptTemplateSpec(
    val id: String,
    val number: Int,
    val name: String,
    val shortDescription: String,
    @DrawableRes val drawableResId: Int,
    val pptxAssetPath: String,
    val placeholders: List<TemplatePlaceholder>
)

object PptTemplateRegistry {

    val templates: List<PptTemplateSpec> = listOf(
        PptTemplateSpec(
            id = "tpl_01_topic_intro",
            number = 1,
            name = "Topic Introduction",
            shortDescription = "Topic overview with About This Topic, 4 Key Points, Quick Fact, and visual showcase.",
            drawableResId = R.drawable.ms_ppt_tpl_01,
            pptxAssetPath = "ppt_templates/template_01_topic_introduction.pptx",
            placeholders = listOf(
                TemplatePlaceholder("topic_title", PlaceholderType.TITLE, "Main Topic", 0.378f, 0.295f, 0.555f, 0.052f, "Poppins", 17, true, PlaceholderAlign.LEFT, "#1D4ED8", 65, 1, minFontSizePt = 11),
                TemplatePlaceholder("about_topic", PlaceholderType.PARAGRAPH, "About This Topic", 0.378f, 0.352f, 0.555f, 0.115f, "Segoe UI", 13, false, PlaceholderAlign.LEFT, "#0F172A", 210, 4, minFontSizePt = 10),
                TemplatePlaceholder("kp_1", PlaceholderType.KEY_POINT, "Key Points", 0.435f, 0.572f, 0.510f, 0.048f, "Segoe UI", 13, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 10),
                TemplatePlaceholder("kp_2", PlaceholderType.KEY_POINT, "Key Points", 0.435f, 0.628f, 0.510f, 0.048f, "Segoe UI", 13, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 10),
                TemplatePlaceholder("kp_3", PlaceholderType.KEY_POINT, "Key Points", 0.435f, 0.684f, 0.510f, 0.048f, "Segoe UI", 13, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 10),
                TemplatePlaceholder("kp_4", PlaceholderType.KEY_POINT, "Key Points", 0.435f, 0.740f, 0.510f, 0.048f, "Segoe UI", 13, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 10),
                TemplatePlaceholder("quick_fact", PlaceholderType.QUICK_FACT, "Quick Fact", 0.070f, 0.858f, 0.630f, 0.068f, "Poppins", 13, true, PlaceholderAlign.LEFT, "#0F172A", 130, 2, minFontSizePt = 10)
            )
        ),
        PptTemplateSpec(
            id = "tpl_02_key_points",
            number = 2,
            name = "Interesting Key Points",
            shortDescription = "Four glassmorphic key-point cards with dedicated icons and educational visual.",
            drawableResId = R.drawable.ms_ppt_tpl_02,
            pptxAssetPath = "ppt_templates/template_02_key_points.pptx",
            placeholders = listOf(
                TemplatePlaceholder("kp_1", PlaceholderType.KEY_POINT, "Point 1", 0.422f, 0.236f, 0.515f, 0.114f, "Segoe UI", 15, false, PlaceholderAlign.LEFT, "#0F172A", 160, 3, minFontSizePt = 11),
                TemplatePlaceholder("kp_2", PlaceholderType.KEY_POINT, "Point 2", 0.422f, 0.396f, 0.515f, 0.114f, "Segoe UI", 15, false, PlaceholderAlign.LEFT, "#0F172A", 160, 3, minFontSizePt = 11),
                TemplatePlaceholder("kp_3", PlaceholderType.KEY_POINT, "Point 3", 0.422f, 0.556f, 0.515f, 0.114f, "Segoe UI", 15, false, PlaceholderAlign.LEFT, "#0F172A", 160, 3, minFontSizePt = 11),
                TemplatePlaceholder("kp_4", PlaceholderType.KEY_POINT, "Point 4", 0.422f, 0.716f, 0.515f, 0.114f, "Segoe UI", 15, false, PlaceholderAlign.LEFT, "#0F172A", 160, 3, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_03_3d_showcase",
            number = 3,
            name = "3D Model Showcase",
            shortDescription = "Interactive holographic 3D model viewport with model name, explanation, and 4 key features.",
            drawableResId = R.drawable.ms_ppt_tpl_03,
            pptxAssetPath = "ppt_templates/template_03_3d_model_showcase.pptx",
            placeholders = listOf(
                TemplatePlaceholder("model_label", PlaceholderType.MODEL_LABEL, "Top Label", 0.195f, 0.186f, 0.160f, 0.056f, "Poppins", 18, true, PlaceholderAlign.CENTER, "#1D4ED8", 12, 1, minFontSizePt = 13),
                TemplatePlaceholder("model_viewport", PlaceholderType.MODEL_3D, "3D Viewport", 0.055f, 0.258f, 0.375f, 0.485f, "Poppins", 14, true, PlaceholderAlign.CENTER, "#FFFFFF", 60, 1, minFontSizePt = 12),
                TemplatePlaceholder("model_name", PlaceholderType.MODEL_NAME, "Model Name", 0.145f, 0.775f, 0.265f, 0.058f, "Poppins", 16, true, PlaceholderAlign.CENTER, "#0F172A", 36, 1, minFontSizePt = 12),
                TemplatePlaceholder("about_model", PlaceholderType.PARAGRAPH, "About This 3D Model", 0.488f, 0.278f, 0.470f, 0.185f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 220, 5, minFontSizePt = 11),
                TemplatePlaceholder("feat_1", PlaceholderType.KEY_POINT, "Key Features", 0.538f, 0.588f, 0.418f, 0.045f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 11),
                TemplatePlaceholder("feat_2", PlaceholderType.KEY_POINT, "Key Features", 0.538f, 0.646f, 0.418f, 0.045f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 11),
                TemplatePlaceholder("feat_3", PlaceholderType.KEY_POINT, "Key Features", 0.538f, 0.704f, 0.418f, 0.045f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 11),
                TemplatePlaceholder("feat_4", PlaceholderType.KEY_POINT, "Key Features", 0.538f, 0.762f, 0.418f, 0.045f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_04_diagram_kp",
            number = 4,
            name = "Diagram + Key Points",
            shortDescription = "Dedicated diagram frame with Diagram Name, About This Diagram, and 4 Key Points.",
            drawableResId = R.drawable.ms_ppt_tpl_04,
            pptxAssetPath = "ppt_templates/template_04_diagram_key_points.pptx",
            placeholders = listOf(
                TemplatePlaceholder("diagram_name", PlaceholderType.DIAGRAM_NAME, "Diagram Name", 0.068f, 0.292f, 0.360f, 0.046f, "Poppins", 16, true, PlaceholderAlign.CENTER, "#1D4ED8", 48, 1, minFontSizePt = 12),
                TemplatePlaceholder("diagram_area", PlaceholderType.DIAGRAM, "Diagram Area", 0.065f, 0.348f, 0.365f, 0.415f, "Segoe UI", 14, false, PlaceholderAlign.CENTER, "#0F172A", 40, 1, minFontSizePt = 11),
                TemplatePlaceholder("about_diagram", PlaceholderType.PARAGRAPH, "About This Diagram", 0.512f, 0.292f, 0.440f, 0.190f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 210, 4, minFontSizePt = 11),
                TemplatePlaceholder("kp_1", PlaceholderType.KEY_POINT, "Key Points", 0.542f, 0.618f, 0.410f, 0.046f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 11),
                TemplatePlaceholder("kp_2", PlaceholderType.KEY_POINT, "Key Points", 0.542f, 0.678f, 0.410f, 0.046f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 11),
                TemplatePlaceholder("kp_3", PlaceholderType.KEY_POINT, "Key Points", 0.542f, 0.738f, 0.410f, 0.046f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 11),
                TemplatePlaceholder("kp_4", PlaceholderType.KEY_POINT, "Key Points", 0.542f, 0.798f, 0.410f, 0.046f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 75, 1, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_05_3d_learning",
            number = 5,
            name = "3D Learning Sections",
            shortDescription = "Dual 3D model viewports with names, short explanations, topic notes, and Explore in 3D bar.",
            drawableResId = R.drawable.ms_ppt_tpl_05,
            pptxAssetPath = "ppt_templates/template_05_3d_learning_sections.pptx",
            placeholders = listOf(
                TemplatePlaceholder("model_1_name", PlaceholderType.MODEL_NAME, "Model 1 Name", 0.145f, 0.212f, 0.125f, 0.045f, "Poppins", 14, true, PlaceholderAlign.CENTER, "#1D4ED8", 24, 1, minFontSizePt = 11),
                TemplatePlaceholder("model_1_viewport", PlaceholderType.MODEL_3D, "3D Viewport 1", 0.048f, 0.270f, 0.265f, 0.355f, "Poppins", 13, true, PlaceholderAlign.CENTER, "#FFFFFF", 40, 1, minFontSizePt = 11),
                TemplatePlaceholder("model_1_desc", PlaceholderType.PARAGRAPH, "Model 1 Explanation", 0.055f, 0.652f, 0.250f, 0.105f, "Segoe UI", 12, false, PlaceholderAlign.LEFT, "#0F172A", 110, 3, minFontSizePt = 10),
                TemplatePlaceholder("model_2_name", PlaceholderType.MODEL_NAME, "Model 2 Name", 0.462f, 0.212f, 0.125f, 0.045f, "Poppins", 14, true, PlaceholderAlign.CENTER, "#1D4ED8", 24, 1, minFontSizePt = 11),
                TemplatePlaceholder("model_2_viewport", PlaceholderType.MODEL_3D, "3D Viewport 2", 0.368f, 0.270f, 0.265f, 0.355f, "Poppins", 13, true, PlaceholderAlign.CENTER, "#FFFFFF", 40, 1, minFontSizePt = 11),
                TemplatePlaceholder("model_2_desc", PlaceholderType.PARAGRAPH, "Model 2 Explanation", 0.375f, 0.652f, 0.250f, 0.105f, "Segoe UI", 12, false, PlaceholderAlign.LEFT, "#0F172A", 110, 3, minFontSizePt = 10),
                TemplatePlaceholder("topic_notes", PlaceholderType.PARAGRAPH, "Topic Sections", 0.665f, 0.225f, 0.295f, 0.520f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 280, 9, minFontSizePt = 11),
                TemplatePlaceholder("explore_3d", PlaceholderType.QUICK_FACT, "Explore in 3D", 0.068f, 0.855f, 0.640f, 0.078f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 140, 2, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_06_math_workspace",
            number = 6,
            name = "Mathematics Workspace",
            shortDescription = "Left Question & Given panel, right Diagram panel, and open clean workspace below for solutions.",
            drawableResId = R.drawable.ms_ppt_tpl_06,
            pptxAssetPath = "ppt_templates/template_06_mathematics_workspace.pptx",
            placeholders = listOf(
                TemplatePlaceholder("question_text", PlaceholderType.PARAGRAPH, "Question & Given", 0.060f, 0.305f, 0.405f, 0.255f, "Poppins", 15, false, PlaceholderAlign.LEFT, "#0F172A", 260, 6, minFontSizePt = 11, supportedContentTypes = setOf(PlaceholderType.PARAGRAPH, PlaceholderType.FORMULA, PlaceholderType.EQUATION)),
                TemplatePlaceholder("math_diagram", PlaceholderType.DIAGRAM, "Diagram", 0.540f, 0.305f, 0.400f, 0.260f, "Poppins", 14, false, PlaceholderAlign.CENTER, "#0F172A", 40, 1, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_07_process_flowchart",
            number = 7,
            name = "Process & Flowchart",
            shortDescription = "Five connected sequential process cards with directional arrows and Process Summary.",
            drawableResId = R.drawable.ms_ppt_tpl_07,
            pptxAssetPath = "ppt_templates/template_07_process_flowchart.pptx",
            placeholders = listOf(
                TemplatePlaceholder("step_1", PlaceholderType.KEY_POINT, "Step 1", 0.050f, 0.410f, 0.138f, 0.245f, "Poppins", 13, false, PlaceholderAlign.CENTER, "#0F172A", 95, 5, minFontSizePt = 10),
                TemplatePlaceholder("step_2", PlaceholderType.KEY_POINT, "Step 2", 0.240f, 0.410f, 0.138f, 0.245f, "Poppins", 13, false, PlaceholderAlign.CENTER, "#0F172A", 95, 5, minFontSizePt = 10),
                TemplatePlaceholder("step_3", PlaceholderType.KEY_POINT, "Step 3", 0.430f, 0.410f, 0.138f, 0.245f, "Poppins", 13, false, PlaceholderAlign.CENTER, "#0F172A", 95, 5, minFontSizePt = 10),
                TemplatePlaceholder("step_4", PlaceholderType.KEY_POINT, "Step 4", 0.620f, 0.410f, 0.138f, 0.245f, "Poppins", 13, false, PlaceholderAlign.CENTER, "#0F172A", 95, 5, minFontSizePt = 10),
                TemplatePlaceholder("step_5", PlaceholderType.KEY_POINT, "Step 5", 0.810f, 0.410f, 0.138f, 0.245f, "Poppins", 13, false, PlaceholderAlign.CENTER, "#0F172A", 95, 5, minFontSizePt = 10),
                TemplatePlaceholder("process_summary", PlaceholderType.PARAGRAPH, "Process Summary", 0.065f, 0.842f, 0.870f, 0.088f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 180, 2, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_08_comparison",
            number = 8,
            name = "Comparison",
            shortDescription = "Side-by-side VS comparison panels with topic titles, key features, and Main Differences.",
            drawableResId = R.drawable.ms_ppt_tpl_08,
            pptxAssetPath = "ppt_templates/template_08_comparison.pptx",
            placeholders = listOf(
                TemplatePlaceholder("left_title", PlaceholderType.TITLE, "Left Topic", 0.185f, 0.210f, 0.185f, 0.055f, "Poppins", 16, true, PlaceholderAlign.CENTER, "#FFFFFF", 28, 1, minFontSizePt = 12),
                TemplatePlaceholder("left_points", PlaceholderType.COMPARISON_ITEM, "Left Features", 0.055f, 0.305f, 0.390f, 0.415f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 240, 8, minFontSizePt = 11),
                TemplatePlaceholder("right_title", PlaceholderType.TITLE, "Right Topic", 0.680f, 0.210f, 0.185f, 0.055f, "Poppins", 16, true, PlaceholderAlign.CENTER, "#FFFFFF", 28, 1, minFontSizePt = 12),
                TemplatePlaceholder("right_points", PlaceholderType.COMPARISON_ITEM, "Right Features", 0.555f, 0.305f, 0.390f, 0.415f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 240, 8, minFontSizePt = 11),
                TemplatePlaceholder("main_diff", PlaceholderType.PARAGRAPH, "Main Differences", 0.068f, 0.865f, 0.865f, 0.068f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 180, 2, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_09_timeline",
            number = 9,
            name = "Timeline & Important Events",
            shortDescription = "Horizontal 5-node chronological timeline with date pills, event cards, and Timeline Summary.",
            drawableResId = R.drawable.ms_ppt_tpl_09,
            pptxAssetPath = "ppt_templates/template_09_timeline_events.pptx",
            placeholders = listOf(
                TemplatePlaceholder("date_1", PlaceholderType.TIMELINE_DATE, "Date 1", 0.062f, 0.290f, 0.118f, 0.048f, "Poppins", 13, true, PlaceholderAlign.CENTER, "#1D4ED8", 16, 1, minFontSizePt = 10),
                TemplatePlaceholder("event_1", PlaceholderType.TIMELINE_TITLE, "Event 1", 0.050f, 0.505f, 0.145f, 0.195f, "Segoe UI", 12, false, PlaceholderAlign.CENTER, "#0F172A", 95, 5, minFontSizePt = 10),
                TemplatePlaceholder("date_2", PlaceholderType.TIMELINE_DATE, "Date 2", 0.250f, 0.290f, 0.118f, 0.048f, "Poppins", 13, true, PlaceholderAlign.CENTER, "#1D4ED8", 16, 1, minFontSizePt = 10),
                TemplatePlaceholder("event_2", PlaceholderType.TIMELINE_TITLE, "Event 2", 0.238f, 0.505f, 0.145f, 0.195f, "Segoe UI", 12, false, PlaceholderAlign.CENTER, "#0F172A", 95, 5, minFontSizePt = 10),
                TemplatePlaceholder("date_3", PlaceholderType.TIMELINE_DATE, "Date 3", 0.440f, 0.290f, 0.118f, 0.048f, "Poppins", 13, true, PlaceholderAlign.CENTER, "#1D4ED8", 16, 1, minFontSizePt = 10),
                TemplatePlaceholder("event_3", PlaceholderType.TIMELINE_TITLE, "Event 3", 0.428f, 0.505f, 0.145f, 0.195f, "Segoe UI", 12, false, PlaceholderAlign.CENTER, "#0F172A", 95, 5, minFontSizePt = 10),
                TemplatePlaceholder("date_4", PlaceholderType.TIMELINE_DATE, "Date 4", 0.628f, 0.290f, 0.118f, 0.048f, "Poppins", 13, true, PlaceholderAlign.CENTER, "#1D4ED8", 16, 1, minFontSizePt = 10),
                TemplatePlaceholder("event_4", PlaceholderType.TIMELINE_TITLE, "Event 4", 0.616f, 0.505f, 0.145f, 0.195f, "Segoe UI", 12, false, PlaceholderAlign.CENTER, "#0F172A", 95, 5, minFontSizePt = 10),
                TemplatePlaceholder("date_5", PlaceholderType.TIMELINE_DATE, "Date 5", 0.816f, 0.290f, 0.118f, 0.048f, "Poppins", 13, true, PlaceholderAlign.CENTER, "#1D4ED8", 16, 1, minFontSizePt = 10),
                TemplatePlaceholder("event_5", PlaceholderType.TIMELINE_TITLE, "Event 5", 0.804f, 0.505f, 0.145f, 0.195f, "Segoe UI", 12, false, PlaceholderAlign.CENTER, "#0F172A", 95, 5, minFontSizePt = 10),
                TemplatePlaceholder("timeline_summary", PlaceholderType.PARAGRAPH, "Timeline Summary", 0.068f, 0.858f, 0.865f, 0.075f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 180, 2, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_10_chapter_summary",
            number = 10,
            name = "Chapter Summary",
            shortDescription = "2x2 revision grid with Important Concepts, Formulas & Definitions, Key Takeaways, and Remember This.",
            drawableResId = R.drawable.ms_ppt_tpl_10,
            pptxAssetPath = "ppt_templates/template_10_chapter_summary.pptx",
            placeholders = listOf(
                TemplatePlaceholder("important_concepts", PlaceholderType.PARAGRAPH, "Important Concepts", 0.068f, 0.375f, 0.400f, 0.195f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 180, 5, minFontSizePt = 11),
                TemplatePlaceholder("formulas_defs", PlaceholderType.FORMULA, "Formulas & Definitions", 0.532f, 0.375f, 0.400f, 0.195f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 180, 5, minFontSizePt = 11),
                TemplatePlaceholder("key_takeaways", PlaceholderType.KEY_POINT, "Key Takeaways", 0.068f, 0.720f, 0.400f, 0.195f, "Segoe UI", 14, false, PlaceholderAlign.LEFT, "#0F172A", 180, 5, minFontSizePt = 11),
                TemplatePlaceholder("remember_this", PlaceholderType.QUICK_FACT, "Remember This", 0.532f, 0.720f, 0.400f, 0.195f, "Poppins", 14, true, PlaceholderAlign.LEFT, "#1D4ED8", 160, 4, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_11_blue_glass_wave",
            number = 11,
            name = "Blue Glass Wave",
            shortDescription = "Clean white canvas with glossy 3D blue glass waves on corners. Zero pre-printed text.",
            drawableResId = R.drawable.ms_ppt_tpl_11,
            pptxAssetPath = "ppt_templates/template_11_blue_glass_wave.pptx",
            placeholders = listOf(
                TemplatePlaceholder("slide_title", PlaceholderType.TITLE, "Slide Title", 0.060f, 0.070f, 0.880f, 0.080f, "Poppins", 22, true, PlaceholderAlign.LEFT, "#1D4ED8", 80, 1, minFontSizePt = 15),
                TemplatePlaceholder("main_content", PlaceholderType.PARAGRAPH, "Main Content", 0.060f, 0.185f, 0.880f, 0.680f, "Segoe UI", 15, false, PlaceholderAlign.LEFT, "#0F172A", 520, 12, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_12_soft_sky_gradient",
            number = 12,
            name = "Soft Sky Gradient",
            shortDescription = "Ultra-clean white & icy sky-blue gradient with frosted glass corners. Blank canvas.",
            drawableResId = R.drawable.ms_ppt_tpl_12,
            pptxAssetPath = "ppt_templates/template_12_soft_sky_gradient.pptx",
            placeholders = listOf(
                TemplatePlaceholder("slide_title", PlaceholderType.TITLE, "Slide Title", 0.060f, 0.070f, 0.880f, 0.080f, "Poppins", 22, true, PlaceholderAlign.LEFT, "#1D4ED8", 80, 1, minFontSizePt = 15),
                TemplatePlaceholder("main_content", PlaceholderType.PARAGRAPH, "Main Content", 0.060f, 0.185f, 0.880f, 0.680f, "Segoe UI", 15, false, PlaceholderAlign.LEFT, "#0F172A", 520, 12, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_13_dark_chalkboard",
            number = 13,
            name = "Dark Chalkboard Pro",
            shortDescription = "Sleek dark slate-navy classroom board with glowing blue glass border. Zero text.",
            drawableResId = R.drawable.ms_ppt_tpl_13,
            pptxAssetPath = "ppt_templates/template_13_dark_chalkboard.pptx",
            placeholders = listOf(
                TemplatePlaceholder("slide_title", PlaceholderType.TITLE, "Slide Title", 0.060f, 0.075f, 0.880f, 0.080f, "Poppins", 22, true, PlaceholderAlign.LEFT, "#60A5FA", 80, 1, minFontSizePt = 15),
                TemplatePlaceholder("main_content", PlaceholderType.PARAGRAPH, "Main Content", 0.060f, 0.190f, 0.880f, 0.680f, "Segoe UI", 15, false, PlaceholderAlign.LEFT, "#F8FAFC", 520, 12, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_14_grid_geometry",
            number = 14,
            name = "Grid & Geometry Frame",
            shortDescription = "Crisp white dot-grid background with glossy 3D blue glass corner brackets. Blank canvas.",
            drawableResId = R.drawable.ms_ppt_tpl_14,
            pptxAssetPath = "ppt_templates/template_14_grid_geometry_frame.pptx",
            placeholders = listOf(
                TemplatePlaceholder("slide_title", PlaceholderType.TITLE, "Slide Title", 0.060f, 0.070f, 0.880f, 0.080f, "Poppins", 22, true, PlaceholderAlign.LEFT, "#1D4ED8", 80, 1, minFontSizePt = 15),
                TemplatePlaceholder("main_content", PlaceholderType.PARAGRAPH, "Main Content", 0.060f, 0.185f, 0.880f, 0.680f, "Segoe UI", 15, false, PlaceholderAlign.LEFT, "#0F172A", 520, 12, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_15_minimal_academic",
            number = 15,
            name = "Minimal Academic Glass",
            shortDescription = "Pearl-white floating frosted glass frame with soft blue edge glow. Zero pre-printed text.",
            drawableResId = R.drawable.ms_ppt_tpl_15,
            pptxAssetPath = "ppt_templates/template_15_minimal_academic_glass.pptx",
            placeholders = listOf(
                TemplatePlaceholder("slide_title", PlaceholderType.TITLE, "Slide Title", 0.080f, 0.085f, 0.840f, 0.080f, "Poppins", 22, true, PlaceholderAlign.LEFT, "#1D4ED8", 80, 1, minFontSizePt = 15),
                TemplatePlaceholder("main_content", PlaceholderType.PARAGRAPH, "Main Content", 0.080f, 0.200f, 0.840f, 0.660f, "Segoe UI", 15, false, PlaceholderAlign.LEFT, "#0F172A", 520, 12, minFontSizePt = 11)
            )
        ),
        PptTemplateSpec(
            id = "tpl_16_translation_questions",
            number = 16,
            name = "Translation & Grammar Questions",
            shortDescription = "Light blue Translation 5-row Q.1..Q.5 template for translation and grammar exercises.",
            drawableResId = R.drawable.ms_ppt_tpl_16,
            pptxAssetPath = "",
            placeholders = buildFiveRowQuestionPlaceholders()
        ),
        PptTemplateSpec(
            id = "tpl_17_translation_answers",
            number = 17,
            name = "Translation & Grammar Answers",
            shortDescription = "Light blue Answer 5-row Ans.1..Ans.5 template paired with Translation & Grammar.",
            drawableResId = R.drawable.ms_ppt_tpl_17,
            pptxAssetPath = "",
            placeholders = buildFiveRowAnswerPlaceholders()
        ),
        PptTemplateSpec(
            id = "tpl_18_qa_questions",
            number = 18,
            name = "Questions (Dark Blue)",
            shortDescription = "Dark blue Questions 5-row Q.1..Q.5 template for chapter/subject question sets.",
            drawableResId = R.drawable.ms_ppt_tpl_18,
            pptxAssetPath = "",
            placeholders = buildFiveRowQuestionPlaceholders()
        ),
        PptTemplateSpec(
            id = "tpl_19_qa_answers",
            number = 19,
            name = "Answers (Dark Blue)",
            shortDescription = "Dark blue Answer 5-row Ans.1..Ans.5 template paired with Dark Blue Questions.",
            drawableResId = R.drawable.ms_ppt_tpl_19,
            pptxAssetPath = "",
            placeholders = buildFiveRowAnswerPlaceholders()
        )
    )

    private fun buildFiveRowQuestionPlaceholders(): List<TemplatePlaceholder> {
        val rowYs = listOf(0.244f, 0.370f, 0.490f, 0.608f, 0.726f)
        val list = mutableListOf<TemplatePlaceholder>()
        rowYs.forEachIndexed { idx, ry ->
            val n = idx + 1
            list.add(
                TemplatePlaceholder(
                    id = "q_num_$n",
                    type = PlaceholderType.MODEL_LABEL,
                    sectionName = "Q Number $n",
                    xNorm = 0.103f,
                    yNorm = ry + 0.018f,
                    wNorm = 0.075f,
                    hNorm = 0.060f,
                    fontFamily = "Danbury Caps",
                    fontSizePt = 16,
                    isBold = true,
                    align = PlaceholderAlign.LEFT,
                    colorHex = "#FFFFFF",
                    maxChars = 4,
                    maxLines = 1,
                    minFontSizePt = 12,
                    paddingXNorm = 0.0f,
                    paddingYNorm = 0.0f
                )
            )
            list.add(
                TemplatePlaceholder(
                    id = "q_$n",
                    type = PlaceholderType.KEY_POINT,
                    sectionName = "Question $n",
                    xNorm = 0.154f,
                    yNorm = ry + 0.012f,
                    wNorm = 0.788f,
                    hNorm = 0.072f,
                    fontFamily = "Segoe UI",
                    fontSizePt = 17,
                    isBold = true,
                    align = PlaceholderAlign.LEFT,
                    colorHex = "#0F172A",
                    maxChars = 135,
                    maxLines = 2,
                    minFontSizePt = 11
                )
            )
        }
        return list
    }

    private fun buildFiveRowAnswerPlaceholders(): List<TemplatePlaceholder> {
        val rowYs = listOf(0.250f, 0.379f, 0.507f, 0.634f, 0.760f)
        val list = mutableListOf<TemplatePlaceholder>()
        rowYs.forEachIndexed { idx, ry ->
            val n = idx + 1
            list.add(
                TemplatePlaceholder(
                    id = "ans_num_$n",
                    type = PlaceholderType.MODEL_LABEL,
                    sectionName = "Answer Number $n",
                    xNorm = 0.131f,
                    yNorm = ry + 0.022f,
                    wNorm = 0.075f,
                    hNorm = 0.056f,
                    fontFamily = "Danbury Caps",
                    fontSizePt = 15,
                    isBold = true,
                    align = PlaceholderAlign.LEFT,
                    colorHex = "#FFFFFF",
                    maxChars = 4,
                    maxLines = 1,
                    minFontSizePt = 11,
                    paddingXNorm = 0.0f,
                    paddingYNorm = 0.0f
                )
            )
            list.add(
                TemplatePlaceholder(
                    id = "ans_$n",
                    type = PlaceholderType.KEY_POINT,
                    sectionName = "Answer $n",
                    xNorm = 0.172f,
                    yNorm = ry + 0.014f,
                    wNorm = 0.770f,
                    hNorm = 0.074f,
                    fontFamily = "Segoe UI",
                    fontSizePt = 17,
                    isBold = true,
                    align = PlaceholderAlign.LEFT,
                    colorHex = "#0F172A",
                    maxChars = 135,
                    maxLines = 2,
                    minFontSizePt = 11
                )
            )
        }
        return list
    }

    val quizTemplate: PptTemplateSpec = PptTemplateSpec(
        id = "tpl_quiz_mcq",
        number = 16,
        name = "Quiz Time MCQ",
        shortDescription = "Official Quiz Time blue-and-white template with Question panel and A/B/C/D answer bars.",
        drawableResId = R.drawable.ms_quiz_template_bg,
        pptxAssetPath = "",
        placeholders = listOf(
            TemplatePlaceholder("question", PlaceholderType.PARAGRAPH, "Question", 0.088f, 0.245f, 0.815f, 0.235f, "Poppins", 20, true, PlaceholderAlign.CENTER, "#0F172A", 220, 4, minFontSizePt = 13),
            TemplatePlaceholder("opt_a", PlaceholderType.KEY_POINT, "Option A", 0.152f, 0.578f, 0.315f, 0.075f, "Segoe UI", 16, false, PlaceholderAlign.LEFT, "#0F172A", 70, 2, minFontSizePt = 11),
            TemplatePlaceholder("opt_b", PlaceholderType.KEY_POINT, "Option B", 0.608f, 0.578f, 0.315f, 0.075f, "Segoe UI", 16, false, PlaceholderAlign.LEFT, "#0F172A", 70, 2, minFontSizePt = 11),
            TemplatePlaceholder("opt_c", PlaceholderType.KEY_POINT, "Option C", 0.152f, 0.720f, 0.315f, 0.075f, "Segoe UI", 16, false, PlaceholderAlign.LEFT, "#0F172A", 70, 2, minFontSizePt = 11),
            TemplatePlaceholder("opt_d", PlaceholderType.KEY_POINT, "Option D", 0.608f, 0.720f, 0.315f, 0.075f, "Segoe UI", 16, false, PlaceholderAlign.LEFT, "#0F172A", 70, 2, minFontSizePt = 11)
        )
    )

    fun findById(id: String): PptTemplateSpec? {
        if (id.equals(quizTemplate.id, ignoreCase = true)) return quizTemplate
        return templates.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}
