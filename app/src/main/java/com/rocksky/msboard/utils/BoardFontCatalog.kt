package com.rocksky.msboard.utils

import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

data class BoardFontSpec(
    val id: String,
    val family: FontFamily,
    val weight: FontWeight,
    val style: FontStyle = FontStyle.Normal,
    val letterSpacing: TextUnit = 0.sp,
    val androidTypefaceStyle: Int = Typeface.NORMAL,
    val androidFamilyName: String = "sans-serif"
)

object BoardFontCatalog {
    val ALL_FONTS: List<BoardFontSpec> = listOf(
        BoardFontSpec("sans", FontFamily.SansSerif, FontWeight.Normal, FontStyle.Normal, 0.sp, Typeface.NORMAL, "sans-serif"),
        BoardFontSpec("modern_clean", FontFamily.SansSerif, FontWeight.Medium, FontStyle.Normal, 0.2.sp, Typeface.NORMAL, "sans-serif-medium"),
        BoardFontSpec("bold_poster", FontFamily.SansSerif, FontWeight.ExtraBold, FontStyle.Normal, 0.4.sp, Typeface.BOLD, "sans-serif-black"),
        BoardFontSpec("headline", FontFamily.SansSerif, FontWeight.Bold, FontStyle.Normal, (-0.3).sp, Typeface.BOLD, "sans-serif"),
        BoardFontSpec("minimal", FontFamily.SansSerif, FontWeight.Light, FontStyle.Normal, 0.5.sp, Typeface.NORMAL, "sans-serif-light"),
        BoardFontSpec("condensed", FontFamily.SansSerif, FontWeight.SemiBold, FontStyle.Normal, (-0.4).sp, Typeface.NORMAL, "sans-serif-condensed"),
        BoardFontSpec("condensed_bold", FontFamily.SansSerif, FontWeight.Bold, FontStyle.Normal, (-0.4).sp, Typeface.BOLD, "sans-serif-condensed"),
        BoardFontSpec("wide_spaced", FontFamily.SansSerif, FontWeight.Medium, FontStyle.Normal, 1.4.sp, Typeface.NORMAL, "sans-serif"),
        BoardFontSpec("geometric", FontFamily.SansSerif, FontWeight.SemiBold, FontStyle.Normal, 0.3.sp, Typeface.NORMAL, "sans-serif"),
        BoardFontSpec("whiteboard", FontFamily.SansSerif, FontWeight.Medium, FontStyle.Normal, 0.1.sp, Typeface.NORMAL, "sans-serif-medium"),
        BoardFontSpec("serif", FontFamily.Serif, FontWeight.Normal, FontStyle.Normal, 0.sp, Typeface.NORMAL, "serif"),
        BoardFontSpec("academic", FontFamily.Serif, FontWeight.Medium, FontStyle.Normal, 0.15.sp, Typeface.NORMAL, "serif"),
        BoardFontSpec("classic_book", FontFamily.Serif, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.NORMAL, "serif"),
        BoardFontSpec("elegant_serif", FontFamily.Serif, FontWeight.SemiBold, FontStyle.Italic, 0.3.sp, Typeface.BOLD_ITALIC, "serif"),
        BoardFontSpec("formal_exam", FontFamily.Serif, FontWeight.Bold, FontStyle.Normal, 0.1.sp, Typeface.BOLD, "serif"),
        BoardFontSpec("editorial", FontFamily.Serif, FontWeight.Bold, FontStyle.Normal, (-0.2).sp, Typeface.BOLD, "serif"),
        BoardFontSpec("math_serif", FontFamily.Serif, FontWeight.Medium, FontStyle.Italic, 0.2.sp, Typeface.ITALIC, "serif"),
        BoardFontSpec("quote_italic", FontFamily.Serif, FontWeight.Normal, FontStyle.Italic, 0.3.sp, Typeface.ITALIC, "serif"),
        BoardFontSpec("journal", FontFamily.Serif, FontWeight.Light, FontStyle.Normal, 0.2.sp, Typeface.NORMAL, "serif"),
        BoardFontSpec("dictionary", FontFamily.Serif, FontWeight.ExtraBold, FontStyle.Normal, 0.1.sp, Typeface.BOLD, "serif"),
        BoardFontSpec("mono", FontFamily.Monospace, FontWeight.Normal, FontStyle.Normal, 0.sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("code", FontFamily.Monospace, FontWeight.Medium, FontStyle.Normal, 0.sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("typewriter", FontFamily.Monospace, FontWeight.Normal, FontStyle.Normal, 0.4.sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("tech_mono", FontFamily.Monospace, FontWeight.Bold, FontStyle.Normal, 0.2.sp, Typeface.BOLD, "monospace"),
        BoardFontSpec("formula", FontFamily.Monospace, FontWeight.SemiBold, FontStyle.Italic, 0.3.sp, Typeface.ITALIC, "monospace"),
        BoardFontSpec("terminal", FontFamily.Monospace, FontWeight.Medium, FontStyle.Normal, 0.5.sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("data_table", FontFamily.Monospace, FontWeight.Normal, FontStyle.Normal, (-0.2).sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("compact_mono", FontFamily.Monospace, FontWeight.Light, FontStyle.Normal, (-0.3).sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("matrix", FontFamily.Monospace, FontWeight.Bold, FontStyle.Normal, 0.8.sp, Typeface.BOLD, "monospace"),
        BoardFontSpec("blueprint", FontFamily.Monospace, FontWeight.SemiBold, FontStyle.Normal, 1.0.sp, Typeface.BOLD, "monospace"),
        BoardFontSpec("cursive", FontFamily.Cursive, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.NORMAL, "cursive"),
        BoardFontSpec("handwriting", FontFamily.Cursive, FontWeight.Medium, FontStyle.Normal, 0.3.sp, Typeface.NORMAL, "cursive"),
        BoardFontSpec("calligraphy", FontFamily.Cursive, FontWeight.Bold, FontStyle.Italic, 0.5.sp, Typeface.BOLD_ITALIC, "cursive"),
        BoardFontSpec("school_cursive", FontFamily.Cursive, FontWeight.Normal, FontStyle.Normal, 0.4.sp, Typeface.NORMAL, "cursive"),
        BoardFontSpec("ink_script", FontFamily.Cursive, FontWeight.SemiBold, FontStyle.Normal, 0.2.sp, Typeface.BOLD, "cursive"),
        BoardFontSpec("notebook", FontFamily.Cursive, FontWeight.Medium, FontStyle.Italic, 0.2.sp, Typeface.ITALIC, "cursive"),
        BoardFontSpec("signature", FontFamily.Cursive, FontWeight.Bold, FontStyle.Italic, 0.7.sp, Typeface.BOLD_ITALIC, "cursive"),
        BoardFontSpec("brush", FontFamily.Cursive, FontWeight.ExtraBold, FontStyle.Normal, 0.3.sp, Typeface.BOLD, "cursive"),
        BoardFontSpec("sticky_note", FontFamily.Cursive, FontWeight.SemiBold, FontStyle.Normal, 0.1.sp, Typeface.NORMAL, "cursive"),
        BoardFontSpec("casual_pen", FontFamily.Cursive, FontWeight.Normal, FontStyle.Italic, 0.3.sp, Typeface.ITALIC, "cursive"),
        BoardFontSpec("chalk", FontFamily.SansSerif, FontWeight.Bold, FontStyle.Normal, 0.6.sp, Typeface.BOLD, "casual"),
        BoardFontSpec("chalkboard", FontFamily.SansSerif, FontWeight.Medium, FontStyle.Normal, 0.4.sp, Typeface.NORMAL, "casual"),
        BoardFontSpec("marker", FontFamily.SansSerif, FontWeight.ExtraBold, FontStyle.Normal, 0.2.sp, Typeface.BOLD, "casual"),
        BoardFontSpec("comic", FontFamily.SansSerif, FontWeight.Bold, FontStyle.Normal, 0.3.sp, Typeface.BOLD, "casual"),
        BoardFontSpec("sketch", FontFamily.SansSerif, FontWeight.Normal, FontStyle.Italic, 0.4.sp, Typeface.ITALIC, "casual"),
        BoardFontSpec("science_label", FontFamily.SansSerif, FontWeight.Bold, FontStyle.Normal, 0.5.sp, Typeface.BOLD, "sans-serif-condensed"),
        BoardFontSpec("diagram_tag", FontFamily.SansSerif, FontWeight.SemiBold, FontStyle.Normal, 0.3.sp, Typeface.BOLD, "sans-serif"),
        BoardFontSpec("badge_caps", FontFamily.SansSerif, FontWeight.Black, FontStyle.Normal, 1.1.sp, Typeface.BOLD, "sans-serif-black"),
        BoardFontSpec("caption", FontFamily.SansSerif, FontWeight.Normal, FontStyle.Italic, 0.2.sp, Typeface.ITALIC, "sans-serif"),
        BoardFontSpec("neon_display", FontFamily.SansSerif, FontWeight.ExtraBold, FontStyle.Normal, 0.9.sp, Typeface.BOLD, "sans-serif-black")
    )

    private val byId = ALL_FONTS.associateBy { it.id.lowercase() }

    val ALL_IDS_CSV: String = ALL_FONTS.joinToString(", ") { it.id }

    fun resolve(name: String?): BoardFontSpec {
        val key = name?.trim()?.lowercase()?.replace(' ', '_') ?: "sans"
        return byId[key] ?: byId.values.firstOrNull { it.id.contains(key) || key.contains(it.id) } ?: ALL_FONTS.first()
    }

    fun resolveTypeface(name: String?, isBold: Boolean): Typeface {
        val spec = resolve(name)
        val style = when {
            isBold && (spec.style == FontStyle.Italic) -> Typeface.BOLD_ITALIC
            isBold -> Typeface.BOLD
            else -> spec.androidTypefaceStyle
        }
        return runCatching { Typeface.create(spec.androidFamilyName, style) }
            .getOrElse { Typeface.create(Typeface.DEFAULT, style) }
    }
}
