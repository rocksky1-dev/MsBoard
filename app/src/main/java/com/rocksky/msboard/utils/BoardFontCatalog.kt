package com.rocksky.msboard.utils

import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.R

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
    private val CURSIVE_DANCING = FontFamily(
        Font(R.font.font_cursive_dancing, FontWeight.Normal),
        Font(R.font.font_cursive_dancing, FontWeight.Bold)
    )
    private val HAND_CAVEAT = FontFamily(
        Font(R.font.font_handwriting_caveat, FontWeight.Normal),
        Font(R.font.font_handwriting_caveat, FontWeight.Bold)
    )
    private val HINDI_SANS = FontFamily(
        Font(R.font.font_hindi_sans, FontWeight.Normal),
        Font(R.font.font_hindi_sans, FontWeight.Bold)
    )
    private val HINDI_SERIF = FontFamily(
        Font(R.font.font_hindi_serif, FontWeight.Normal),
        Font(R.font.font_hindi_serif, FontWeight.Bold)
    )
    private val HINDI_BALOO = FontFamily(
        Font(R.font.font_hindi_baloo, FontWeight.Normal),
        Font(R.font.font_hindi_baloo, FontWeight.Bold)
    )
    private val ANIME_BANGERS = FontFamily(
        Font(R.font.font_anime_bangers, FontWeight.Normal),
        Font(R.font.font_anime_bangers, FontWeight.Bold)
    )
    private val ANIME_COMIC = FontFamily(
        Font(R.font.font_anime_comic, FontWeight.Normal),
        Font(R.font.font_anime_comic, FontWeight.Bold)
    )
    private val POSTER_ANTON = FontFamily(
        Font(R.font.font_poster_anton, FontWeight.Normal),
        Font(R.font.font_poster_anton, FontWeight.Bold)
    )
    private val SERIF_CINZEL = FontFamily(
        Font(R.font.font_serif_cinzel, FontWeight.Normal),
        Font(R.font.font_serif_cinzel, FontWeight.Bold)
    )
    private val MONO_COURIER = FontFamily(
        Font(R.font.font_mono_courier, FontWeight.Normal),
        Font(R.font.font_mono_courier, FontWeight.Bold)
    )
    private val DANBURY_CAPS = FontFamily(
        Font(R.font.font_danbury_caps, FontWeight.Normal),
        Font(R.font.font_danbury_caps, FontWeight.Bold)
    )
    private val DANBURY_SMALL = FontFamily(
        Font(R.font.font_danbury_small, FontWeight.Normal),
        Font(R.font.font_danbury_small, FontWeight.Bold)
    )

    val ALL_FONTS: List<BoardFontSpec> = listOf(
        BoardFontSpec("sans", FontFamily.SansSerif, FontWeight.Normal, FontStyle.Normal, 0.sp, Typeface.NORMAL, "sans-serif"),
        BoardFontSpec("modern_clean", HINDI_SANS, FontWeight.Normal, FontStyle.Normal, 0.15.sp, Typeface.NORMAL, "sans-serif-medium"),
        BoardFontSpec("bold_poster", POSTER_ANTON, FontWeight.Normal, FontStyle.Normal, 0.5.sp, Typeface.BOLD, "sans-serif-black"),
        BoardFontSpec("headline", POSTER_ANTON, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.BOLD, "sans-serif"),
        BoardFontSpec("minimal", FontFamily.SansSerif, FontWeight.Light, FontStyle.Normal, 0.5.sp, Typeface.NORMAL, "sans-serif-light"),
        BoardFontSpec("condensed", FontFamily.SansSerif, FontWeight.SemiBold, FontStyle.Normal, (-0.4).sp, Typeface.NORMAL, "sans-serif-condensed"),
        BoardFontSpec("condensed_bold", POSTER_ANTON, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.BOLD, "sans-serif-condensed"),
        BoardFontSpec("wide_spaced", SERIF_CINZEL, FontWeight.Normal, FontStyle.Normal, 1.4.sp, Typeface.NORMAL, "serif"),
        BoardFontSpec("geometric", HINDI_BALOO, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.BOLD, "sans-serif"),
        BoardFontSpec("whiteboard", HAND_CAVEAT, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.NORMAL, "casual"),

        // Hindi / Devanagari Fonts
        BoardFontSpec("hindi", HINDI_SANS, FontWeight.Normal, FontStyle.Normal, 0.1.sp, Typeface.BOLD, "sans-serif"),
        BoardFontSpec("hindi_sans", HINDI_SANS, FontWeight.Normal, FontStyle.Normal, 0.1.sp, Typeface.BOLD, "sans-serif"),
        BoardFontSpec("devanagari", HINDI_SANS, FontWeight.Normal, FontStyle.Normal, 0.1.sp, Typeface.BOLD, "sans-serif"),
        BoardFontSpec("hindi_serif", HINDI_SERIF, FontWeight.Normal, FontStyle.Normal, 0.15.sp, Typeface.BOLD, "serif"),
        BoardFontSpec("hindi_bold", HINDI_BALOO, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.BOLD, "sans-serif-black"),
        BoardFontSpec("baloo", HINDI_BALOO, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.BOLD, "sans-serif-black"),

        // Anime / Manga / Comic Fonts
        BoardFontSpec("anime", ANIME_BANGERS, FontWeight.Normal, FontStyle.Normal, 0.8.sp, Typeface.BOLD, "casual"),
        BoardFontSpec("manga", ANIME_COMIC, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.BOLD, "casual"),
        BoardFontSpec("comic", ANIME_COMIC, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.BOLD, "casual"),
        BoardFontSpec("sketch", HAND_CAVEAT, FontWeight.Normal, FontStyle.Normal, 0.4.sp, Typeface.ITALIC, "casual"),

        // Serif & Academic Fonts
        BoardFontSpec("serif", SERIF_CINZEL, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.NORMAL, "serif"),
        BoardFontSpec("academic", SERIF_CINZEL, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.NORMAL, "serif"),
        BoardFontSpec("classic_book", SERIF_CINZEL, FontWeight.Normal, FontStyle.Normal, 0.25.sp, Typeface.NORMAL, "serif"),
        BoardFontSpec("elegant_serif", SERIF_CINZEL, FontWeight.Normal, FontStyle.Normal, 0.4.sp, Typeface.BOLD_ITALIC, "serif"),
        BoardFontSpec("formal_exam", SERIF_CINZEL, FontWeight.Normal, FontStyle.Normal, 0.15.sp, Typeface.BOLD, "serif"),
        BoardFontSpec("editorial", POSTER_ANTON, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.BOLD, "serif"),
        BoardFontSpec("math_serif", FontFamily.Serif, FontWeight.Medium, FontStyle.Italic, 0.2.sp, Typeface.ITALIC, "serif"),
        BoardFontSpec("quote_italic", CURSIVE_DANCING, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.ITALIC, "cursive"),
        BoardFontSpec("journal", HAND_CAVEAT, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.NORMAL, "serif"),
        BoardFontSpec("dictionary", SERIF_CINZEL, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.BOLD, "serif"),

        // Mono / Code / Formula Fonts
        BoardFontSpec("mono", MONO_COURIER, FontWeight.Normal, FontStyle.Normal, 0.sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("code", MONO_COURIER, FontWeight.Normal, FontStyle.Normal, 0.sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("typewriter", MONO_COURIER, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("tech_mono", MONO_COURIER, FontWeight.Bold, FontStyle.Normal, 0.2.sp, Typeface.BOLD, "monospace"),
        BoardFontSpec("formula", MONO_COURIER, FontWeight.Bold, FontStyle.Italic, 0.2.sp, Typeface.ITALIC, "monospace"),
        BoardFontSpec("terminal", MONO_COURIER, FontWeight.Normal, FontStyle.Normal, 0.4.sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("data_table", MONO_COURIER, FontWeight.Normal, FontStyle.Normal, (-0.1).sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("compact_mono", MONO_COURIER, FontWeight.Normal, FontStyle.Normal, (-0.2).sp, Typeface.NORMAL, "monospace"),
        BoardFontSpec("matrix", MONO_COURIER, FontWeight.Bold, FontStyle.Normal, 0.7.sp, Typeface.BOLD, "monospace"),
        BoardFontSpec("blueprint", MONO_COURIER, FontWeight.Bold, FontStyle.Normal, 0.9.sp, Typeface.BOLD, "monospace"),

        // Cursive / Handwriting / Calligraphy Fonts
        BoardFontSpec("cursive", CURSIVE_DANCING, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.NORMAL, "cursive"),
        BoardFontSpec("handwriting", HAND_CAVEAT, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.NORMAL, "cursive"),
        BoardFontSpec("calligraphy", CURSIVE_DANCING, FontWeight.Bold, FontStyle.Normal, 0.5.sp, Typeface.BOLD_ITALIC, "cursive"),
        BoardFontSpec("school_cursive", HAND_CAVEAT, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.NORMAL, "cursive"),
        BoardFontSpec("ink_script", CURSIVE_DANCING, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.BOLD, "cursive"),
        BoardFontSpec("notebook", HAND_CAVEAT, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.ITALIC, "cursive"),
        BoardFontSpec("signature", CURSIVE_DANCING, FontWeight.Bold, FontStyle.Normal, 0.6.sp, Typeface.BOLD_ITALIC, "cursive"),
        BoardFontSpec("brush", ANIME_BANGERS, FontWeight.Normal, FontStyle.Normal, 0.5.sp, Typeface.BOLD, "cursive"),
        BoardFontSpec("sticky_note", HAND_CAVEAT, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.NORMAL, "cursive"),
        BoardFontSpec("casual_pen", HAND_CAVEAT, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.ITALIC, "cursive"),

        // Display / Chalk / Science Tags
        BoardFontSpec("chalk", ANIME_COMIC, FontWeight.Normal, FontStyle.Normal, 0.5.sp, Typeface.BOLD, "casual"),
        BoardFontSpec("chalkboard", HAND_CAVEAT, FontWeight.Normal, FontStyle.Normal, 0.4.sp, Typeface.NORMAL, "casual"),
        BoardFontSpec("marker", ANIME_BANGERS, FontWeight.Normal, FontStyle.Normal, 0.4.sp, Typeface.BOLD, "casual"),
        BoardFontSpec("science_label", HINDI_BALOO, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.BOLD, "sans-serif-condensed"),
        BoardFontSpec("diagram_tag", FontFamily.SansSerif, FontWeight.SemiBold, FontStyle.Normal, 0.3.sp, Typeface.BOLD, "sans-serif"),
        BoardFontSpec("badge_caps", POSTER_ANTON, FontWeight.Normal, FontStyle.Normal, 0.9.sp, Typeface.BOLD, "sans-serif-black"),
        BoardFontSpec("caption", HAND_CAVEAT, FontWeight.Normal, FontStyle.Normal, 0.2.sp, Typeface.ITALIC, "sans-serif"),
        BoardFontSpec("neon_display", ANIME_BANGERS, FontWeight.Normal, FontStyle.Normal, 0.9.sp, Typeface.BOLD, "sans-serif-black"),
        BoardFontSpec("danbury_caps", DANBURY_CAPS, FontWeight.Normal, FontStyle.Normal, 0.4.sp, Typeface.BOLD, "sans-serif"),
        BoardFontSpec("danbury", DANBURY_CAPS, FontWeight.Normal, FontStyle.Normal, 0.4.sp, Typeface.BOLD, "sans-serif"),
        BoardFontSpec("danbury_small", DANBURY_SMALL, FontWeight.Normal, FontStyle.Normal, 0.3.sp, Typeface.NORMAL, "sans-serif")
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
