package com.lifetracker.studio

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.platform.SystemFont
import androidx.compose.ui.unit.sp
import com.lifetracker.app.engine.*
import org.json.*
import kotlin.math.*

/**
 * The colours of the look, the same as on the phone. They are agreed in LOOK.md, which both apps follow: whoever changes one changes it there first.
 * Pages never type a colour. They ask the theme, or this for what is night in every theme: the window with the sky. ColourTest counts.
 */
object Hue {
    val PAGE = Color(0xFF0D1424); /** The bars at the edge of the window. */ val BARS = Color(0xFF090E1A); val CARD = Color(0xFF0D121C); /** Fields, second buttons, empty blocks. */ val RAISED = Color(0xFF182237); val LINE = Color(0xFF2A3550); val TEXT = Color(0xFFF3F5FA); val QUIET = Color(0xFF8E98AC)
    /** The one button, the tab you're on, the plus. */ val BUTTON = Color(0xFFFF6A3D); val ON_BUTTON = Color(0xFF1B0A03)
    /** Never alone: [GOOD] has a tick or a plus next to it, [MISSING] the word "Add". */ val GOOD = Color(0xFF35D07F); val MISSING = Color(0xFFFFB02E)
    /** The seven areas. The engine still has the old ones, so this is the only place that says which is which. */
    fun of(c: Cat) = when (c) { Cat.FIN -> Color(0xFFFFD22D); Cat.HEALTH -> Color(0xFF8D53FB); Cat.NUTR -> Color(0xFF6BC273); Cat.PROD -> Color(0xFF35A7FE); Cat.MOOD -> Color(0xFFF43F4E); Cat.SCREEN -> Color(0xFFD0D7E8); Cat.HABITS -> Color(0xFFF859C2) }
    val AREAS = Cat.entries.map(::of)
    /** Not scored, then from far off to beyond the goal. */ val LEVELS = listOf(QUIET, Color(0xFFC93A1E), BUTTON, MISSING, Color(0xFFFFE27A), GOOD, Color(0xFF4FA3FF))
    /** The sky in the window, from dark to light, and its stars. */ val SKY = listOf(Color(0xFF04060E), Color(0xFF060A1C), Color(0xFF0A102C), Color(0xFF10143C)); val STAR = Color(0xFF8A96C8); /** The arms of a bright star in the ready-made views. */ val GLINT = Color(0xFFA8B4E0)
    /** What a ship can be painted with, and the shadow all of them fall into. */ val COATS = listOf(Color(0xFFEFEAE0), Color(0xFFFF7A3D), Color(0xFFE8404A), Color(0xFFFF7AB8), Color(0xFF9A5CF5), Color(0xFF3D8BFF), Color(0xFF3CCFC0), Color(0xFF55B868), Color(0xFFFFCB3D), Color(0xFF3A4A8A)); val DEEP = Color(0xFF14122E)
    val FRAME = Color(0xFF4A5C8C); val MULLION = Color(0xFF1E2946); /** The dots from your ship to where it is going. */ val TRAIL = Color(0xFFFFB070)
}
enum class Backdrop { PLAIN, GRADIENT, AURORA, GRID, DOTS, PICTURE, STARS }
enum class Trace { LINE, AREA, BARS, DOTS, HEAT }

/** Everything a theme can change. Drawing reads colours and shapes only from here, so a new theme is only data. */
data class Theme(
    val name: String, val dark: Boolean, val bg: Color, val bg2: Color, val panel: Color, val sunk: Color, val ink: Color, val dim: Color, val line: Color, val accent: Color,
    /** Health, nutrition, productivity, mood, screen, habits, finances. */ val cats: List<Color>,
    /** Not scored, then far from goal to beyond goal. */ val levels: List<Color> = SCALE,
    val backdrop: Backdrop = Backdrop.PLAIN, val picture: String = "", val font: String = FONT_READ, val signs: String = FONT_SIGN, val text: Float = 1f, val dense: Float = 1f, val corner: Float = 6f,
    val trace: Trace = Trace.LINE, val stroke: Float = 1.6f, val glow: Float = 0f, val fog: Float = .5f, val motion: Float = 1f, /** Where the accent runs to on buttons and other bright things. */ val accent2: Color = accent, /** Serious: no play, no pets and no sparks unless somebody asked for them. */ val stern: Boolean = false,
) {
    /** Round themes float their panels, colour their buttons and draw curves. The square ones stay flat and calm. */ val soft get() = corner >= 14f
    /** Nothing but black, white and grey. Then pictures and pets lose their colour too. */ val grey get() = (cats + levels + accent + accent2 + bg + panel + ink).all { c -> maxOf(c.red, c.green, c.blue) - minOf(c.red, c.green, c.blue) < .06f }
    /** How many steps a corner goes down. Themes with sharp corners keep them. */ val steps get() = if (corner < 1) 0 else if (corner < 5) 1 else if (corner < 14) 2 else 3
    /** Letters on the accent: dark or white, whichever can be read. */ val onAccent: Color get() = if (accent == Hue.BUTTON) Hue.ON_BUTTON else { val deep = lerp(accent, Color.Black, .88f); if (contrast(accent, deep) >= contrast(accent, Color.White)) deep else Color.White }
    /** The bars at the edge of the window. */ val bars: Color get() = if (bg2 == Hue.BARS) bg2 else panel
    /** The tile under the tab you're on. */ val here: Color get() = lerp(bars, accent, if (dark) .15f else .2f)
    /** The accent where it stands on the dark sky, lighter until it can be read there. */ val onSky: Color get() { for (i in 0..20) lerp(accent, Hue.TEXT, i / 20f).let { if (contrast(it, Hue.BARS) >= 4.5f) return it }; return Hue.TEXT }
    /** A line inside a card, quieter than its frame. */ val hair: Color get() = lerp(panel, line, .6f)
    /** Always with a tick or a plus. */ val good: Color get() = words(levels[5]); /** Always with the word "Add". */ val missing: Color get() = words(levels[3])
    val shine: Brush get() = Brush.linearGradient(listOf(accent, accent2))
    /** Letters on [shine]. */ val onShine: Color get() { val c = lerp(accent, accent2, .5f); return if (contrast(c, Color.White) >= 4.2f) Color.White else if (dark) lerp(bg, Color.Black, .3f) else ink }
    fun cat(c: Cat?) = if (c == null) ink else cats[c.ordinal]
    fun json() = JSONObject().put("name", name).put("dark", dark).put("backdrop", backdrop.name).put("picture", picture).put("font", font).put("signs", signs).put("trace", trace.name).put("stern", stern).apply {
        colours().forEach { (k, v) -> put(k, v.hex()) }; put("cats", JSONArray(cats.map { it.hex() })); put("levels", JSONArray(levels.map { it.hex() })); sizes().forEach { (k, v) -> put(k, v.toDouble()) } }
    fun colours() = mapOf("bg" to bg, "bg2" to bg2, "panel" to panel, "sunk" to sunk, "ink" to ink, "dim" to dim, "line" to line, "accent" to accent, "accent2" to accent2)
    fun sizes() = mapOf("text" to text, "dense" to dense, "corner" to corner, "stroke" to stroke, "glow" to glow, "fog" to fog, "motion" to motion)
    companion object {
        fun of(o: JSONObject): Theme {
            fun c(k: String) = o.getString(k).colour()
            fun f(k: String, lo: Float, hi: Float) = o.getDouble(k).toFloat().coerceIn(lo, hi)
            fun l(k: String, n: Int) = o.getJSONArray(k).let { a -> List(n) { a.getString(it).colour() } }
            return Theme(o.getString("name").take(60), o.getBoolean("dark"), c("bg"), c("bg2"), c("panel"), c("sunk"), c("ink"), c("dim"), c("line"), c("accent"), l("cats", Cat.entries.size), l("levels", 7), Backdrop.valueOf(o.getString("backdrop")), o.optString("picture"),
                o.getString("font"), o.getString("signs"), f("text", .8f, 1.6f), f("dense", .7f, 1.5f), f("corner", 0f, 24f), Trace.valueOf(o.getString("trace")), f("stroke", .5f, 5f), f("glow", 0f, 1f), f("fog", 0f, 1f), f("motion", 0f, 1f), if (o.has("accent2")) c("accent2") else c("accent"), o.optBoolean("stern")) }
    }
}
fun Color.hex() = "#%08X".format(toArgb())
fun String.colour() = Color(removePrefix("#").also { require(it.length == 8) }.toLong(16).toInt())
fun contrast(a: Color, b: Color): Float { val x = a.luminance() + .05f; val y = b.luminance() + .05f; return max(x, y) / min(x, y) }

private fun cols(vararg c: Long) = c.map { Color(it) }
/** The document's scale: grey, red, orange, yellow, light green, green, blue. */
/** Brown over orange to blue: stays apart for all common kinds of colour blindness. */ val APART = cols(0xFF9AA8A6, 0xFF6E1F0A, 0xFFC8541B, 0xFFF0A83C, 0xFFB9D3E6, 0xFF5B9BD0, 0xFF1F4FA8)
/** On when the six levels use [APART]. */ object Eyes { var on by androidx.compose.runtime.mutableStateOf(false) }
val SCALE = cols(0xFF9AA8A6, 0xFFE5484D, 0xFFF2762E, 0xFFF2B90C, 0xFF8CCB3F, 0xFF2FA84F, 0xFF2F7DEB)
/** The phone's hues in steps that stay apart on dark for colour-blind eyes too. Checked: lightness band, chroma, contrast, neighbours at least 8.8 apart. */
val BRIGHT = cols(0xFF9479D1, 0xFF0CAD6A, 0xFF6092D3, 0xFFFE5589, 0xFFB77004, 0xFFF548A2, 0xFF0298AF)
/** The same for light themes, at least 12.4 apart. The phone's own colours are the default there. */
val SAFE = cols(0xFF8F77BC, 0xFF368648, 0xFF3870DF, 0xFF8A2E3B, 0xFFBB7D45, 0xFFA9316F, 0xFF009FAA)
private val DEEP = Cat.entries.map { Color(it.color) }
private fun t(name: String, dark: Boolean, bg: Long, bg2: Long, panel: Long, sunk: Long, ink: Long, dim: Long, line: Long, accent: Long, cats: List<Color>) = Theme(name, dark, Color(bg), Color(bg2), Color(panel), Color(sunk), Color(ink), Color(dim), Color(line), Color(accent), cats)

/** Round shapes, soft lights and glow. The accent runs to [to]. */
/** A colour for small words on a panel: closer to the ink until it reads well, 4.5 to 1 as the accessibility rules ask. */
fun Theme.words(c: Color): Color { if (contrast(c, panel) >= 4.5f) return c; for (i in 1..20) lerp(c, ink, i / 20f).let { if (contrast(it, panel) >= 4.5f) return it }; return ink }
/** The font itself where this Windows has it. "Segoe UI Variable" came with Windows 11; before that it was plain "Segoe UI". */
fun haveFont(n: String, there: (String) -> Boolean = { f -> org.jetbrains.skia.FontMgr.default.matchFamily(f).use { it.count() > 0 } }): String = if (packed(n) || runCatching { there(n) }.getOrDefault(false)) n else if (Host.linux) (if ("Mono" in n || n == "Consolas") listOf("DejaVu Sans Mono", "Liberation Mono", "Noto Sans Mono") else if (n in SERIF) listOf("Gelasio", "Noto Serif", "Liberation Serif", "DejaVu Serif") else emptyList()).firstOrNull { runCatching { there(it) }.getOrDefault(false) } ?: if (n == "Bahnschrift" || "Mono" in n || n == "Consolas") FONT_HEAD else FONT_TEXT else if (!Host.mac) "Segoe UI" else when { "Mono" in n || n == "Consolas" -> "Menlo"; n == "Bahnschrift" || "Display" in n -> "Avenir Next"; else -> "Helvetica Neue" }
private val SERIF = setOf("Georgia", "Cambria", "Constantia", "Palatino Linotype", "Sitka Text")
/** Two free fonts travel with the app on Linux, where nobody can know what is installed. One is as wide as Segoe UI, letter by letter. */
const val FONT_TEXT = "Selawik"; const val FONT_HEAD = "Barlow Semi Condensed"
/** The two fonts of the look. They travel with the app on every system: one for reading, one for titles and numbers. */
const val FONT_READ = "DM Sans"; const val FONT_SIGN = "Bricolage Grotesque"
/** Whether a font comes out of the app itself. */ private fun packed(n: String) = n == FONT_READ || n == FONT_SIGN || Host.linux && (n == FONT_TEXT || n == FONT_HEAD)
/** A font by its name, from the computer or from the app itself. */
fun typeface(n: String, weights: List<FontWeight> = listOf(FontWeight.Normal, FontWeight.SemiBold, FontWeight.Bold)): FontFamily = if (packed(n)) FontFamily(weights.map { androidx.compose.ui.text.platform.Font("fonts/${n.replace(" ", "")}-${if (it == FontWeight.Bold) "Bold" else if (it == FontWeight.SemiBold) "SemiBold" else "Regular"}.ttf", it) }) else FontFamily(weights.map { SystemFont(n, it) })
fun Theme.lively(to: Color) = copy(accent2 = to, backdrop = Backdrop.AURORA, corner = 22f, glow = .6f, stroke = 2.2f, trace = Trace.AREA)
/** Quiet, cold steps of the seven hues, for a page where the numbers should speak. */
val COLD = cols(0xFF8D93C8, 0xFF5FA98A, 0xFF5E8FD6, 0xFFC77F93, 0xFFB08A5B, 0xFFA986B8, 0xFF5AA0AE)
val PRESETS = listOf(
    // black-blue and one orange: what everybody gets who never chose one
    Theme("Night", true, Hue.PAGE, Hue.BARS, Hue.CARD, Hue.RAISED, Hue.TEXT, Hue.QUIET, Hue.LINE, Hue.BUTTON, Hue.AREAS, Hue.LEVELS, corner = 10f, stroke = 1.8f, stern = true),
    t("Lock in", true, 0xFF060708, 0xFF060708, 0xFF0D0F12, 0xFF15181C, 0xFFF4F6F8, 0xFF9098A1, 0xFF22262C, 0xFF3D6BFF, COLD).copy(corner = 8f, stroke = 1.8f, stern = true),
    t("Afterglow", true, 0xFF0E0B1F, 0xFF1B1238, 0xFF1D1940, 0xFF120F2A, 0xFFF6F3FF, 0xFFB3ABD6, 0xFF352E62, 0xFFFF6B7A, BRIGHT).lively(Color(0xFFFFA94D)),
    t("Lagoon", true, 0xFF061A22, 0xFF0A2A33, 0xFF0E2C38, 0xFF08202A, 0xFFEAFBFF, 0xFF9CC3CC, 0xFF1E4A58, 0xFF35E0C2, BRIGHT).lively(Color(0xFF4DA3FF)),
    t("Ember", true, 0xFF1A0C11, 0xFF2C1118, 0xFF2B161C, 0xFF180A0F, 0xFFFFF2EC, 0xFFD3ACA6, 0xFF56303A, 0xFFFF9A3D, BRIGHT).lively(Color(0xFFFF4D6D)),
    t("Sorbet", false, 0xFFF7F2FF, 0xFFFFEAF0, 0xFFFFFFFF, 0xFFF0E9FA, 0xFF241B3A, 0xFF655C80, 0xFFDDD2EF, 0xFF7B3FF2, DEEP).lively(Color(0xFFE0357B)),
    t("Neon", true, 0xFF0A0714, 0xFF180A2B, 0xFF161026, 0xFF0C0818, 0xFFF7F0FF, 0xFFB5A6D3, 0xFF3A2A5C, 0xFFFF3EA5, BRIGHT).lively(Color(0xFF7C5CFF)),
    t("Aurora", true, 0xFF06141B, 0xFF0B2230, 0xFF0E2430, 0xFF081820, 0xFFECFBF7, 0xFF9CC1BC, 0xFF1F4650, 0xFF5BE49B, BRIGHT).lively(Color(0xFF7AA8FF)),
    t("Rosewood", true, 0xFF180B12, 0xFF2A1020, 0xFF26141E, 0xFF150810, 0xFFFFF0F5, 0xFFD0A8B8, 0xFF50293C, 0xFFFF7FA8, BRIGHT).lively(Color(0xFFFFC078)),
    t("Deep sea", true, 0xFF050D1F, 0xFF0A1B3D, 0xFF0D1C3A, 0xFF071226, 0xFFEDF4FF, 0xFF9DB2D6, 0xFF20386B, 0xFF4FA3FF, BRIGHT).lively(Color(0xFF9B7BFF)),
    t("Matcha", false, 0xFFF1F6E9, 0xFFE3F0E2, 0xFFFFFFFF, 0xFFE6EEDC, 0xFF1C2A18, 0xFF55664C, 0xFFCBDAC0, 0xFF3F7D2E, DEEP).lively(Color(0xFF0F7A6B)),
    t("Peach", false, 0xFFFFF4EC, 0xFFFFE6E6, 0xFFFFFFFF, 0xFFFBE9DE, 0xFF33201A, 0xFF755A50, 0xFFEFD3C5, 0xFFC4461F, DEEP).lively(Color(0xFFB8327A)),
    t("Sky", false, 0xFFEFF6FF, 0xFFE4ECFF, 0xFFFFFFFF, 0xFFE4EDF9, 0xFF14233A, 0xFF4F6280, 0xFFC6D6EC, 0xFF1F63D6, DEEP).lively(Color(0xFF7A45D6)),
    t("Graphite", true, 0xFF15171A, 0xFF1A1D21, 0xFF1F2227, 0xFF101214, 0xFFE9EBEE, 0xFF9BA2AC, 0xFF30353C, 0xFFE8B04A, BRIGHT),
    t("Paper", false, 0xFFF3F2EE, 0xFFECEAE4, 0xFFFFFFFF, 0xFFE9E7E1, 0xFF1D1F22, 0xFF5D626A, 0xFFD3D1CA, 0xFFB4441F, DEEP),
    t("Blueprint", true, 0xFF0E2A47, 0xFF0B2239, 0xFF143454, 0xFF0A1F35, 0xFFE6F0FA, 0xFF9DB8D2, 0xFF2B5078, 0xFFFFD166, BRIGHT).copy(backdrop = Backdrop.GRID, corner = 0f),
    t("Oscilloscope", true, 0xFF07110D, 0xFF050C09, 0xFF0C1A14, 0xFF040906, 0xFFD6F5E3, 0xFF7FA692, 0xFF1C3A2C, 0xFF5CF2A0, BRIGHT).copy(backdrop = Backdrop.GRID, glow = .8f, corner = 2f),
    t("Terminal", true, 0xFF0C0C0C, 0xFF0C0C0C, 0xFF141414, 0xFF000000, 0xFFF2E3C2, 0xFFAD9A72, 0xFF333026, 0xFFFFB000, BRIGHT).copy(font = "Cascadia Mono", signs = "Cascadia Mono", corner = 0f, trace = Trace.BARS),
    t("Ledger", false, 0xFFEAF1E6, 0xFFE2EBDD, 0xFFF7FAF4, 0xFFDDE7D7, 0xFF1C2B20, 0xFF516356, 0xFFC3D3BF, 0xFF9B2D30, DEEP).copy(font = "Georgia", signs = "Georgia", corner = 2f),
    t("Observatory", true, 0xFF120F24, 0xFF1D1440, 0xFF1C1836, 0xFF0C0A19, 0xFFEDEAFB, 0xFFA7A0CC, 0xFF352E5E, 0xFFFFC46B, BRIGHT).copy(backdrop = Backdrop.GRADIENT, glow = .5f, corner = 10f, trace = Trace.AREA),
    t("Nordic", true, 0xFF1F232C, 0xFF1B1F27, 0xFF292E39, 0xFF171A21, 0xFFECEFF4, 0xFFB4BDCB, 0xFF434B5C, 0xFF8FC7D6, BRIGHT).copy(corner = 8f),
    t("Espresso", true, 0xFF1A1410, 0xFF15100C, 0xFF251D17, 0xFF120D0A, 0xFFF4E9DD, 0xFFBBA58F, 0xFF43352A, 0xFFE0A15E, BRIGHT).copy(font = "Georgia", signs = "Georgia", corner = 4f),
    t("Newsprint", false, 0xFFF7F5F0, 0xFFEFECE4, 0xFFFFFEFA, 0xFFECE9E0, 0xFF141414, 0xFF5A5852, 0xFFCFCBC0, 0xFF141414, DEEP).copy(font = "Georgia", signs = "Georgia", corner = 0f),
    t("Vaporwave", true, 0xFF1B1035, 0xFF2D1B54, 0xFF2A1A4F, 0xFF140B29, 0xFFFFF1FB, 0xFFC4A9DE, 0xFF503A84, 0xFF5CF0E8, BRIGHT).copy(backdrop = Backdrop.GRID, glow = .9f, corner = 4f, accent2 = Color(0xFFFF77E1)),
    t("High contrast", true, 0xFF000000, 0xFF000000, 0xFF000000, 0xFF161616, 0xFFFFFFFF, 0xFFDADADA, 0xFF8A8A8A, 0xFFFFE600, BRIGHT).copy(stroke = 2.6f, text = 1.1f, corner = 0f),
    // since 6.2, drawn together with their views
    t("Eclipse", true, 0xFF080605, 0xFF0C0907, 0xFF15100C, 0xFF1E1711, 0xFFFFF6E6, 0xFFBDAE96, 0xFF3A2E22, 0xFFFFB347, BRIGHT).copy(corner = 6f),
    t("Thunder", true, 0xFF0F141E, 0xFF0B1018, 0xFF1A2230, 0xFF232D3E, 0xFFF0F4FC, 0xFFA4B0C6, 0xFF38455C, 0xFFFFE14A, BRIGHT).copy(corner = 6f),
    t("First snow", true, 0xFF0C1626, 0xFF091120, 0xFF142338, 0xFF1D3049, 0xFFF2F8FF, 0xFFA3B8D0, 0xFF2F4764, 0xFF7CD4FF, BRIGHT).copy(corner = 8f),
    t("Cherry night", true, 0xFF120B1E, 0xFF0D0816, 0xFF1F1430, 0xFF2A1C40, 0xFFFFF2FA, 0xFFC0A6CC, 0xFF443060, 0xFFFF9AC4, BRIGHT).copy(corner = 8f),
    t("Neon city", true, 0xFF090814, 0xFF06050E, 0xFF141228, 0xFF1F1C3A, 0xFFF4F0FF, 0xFFACA4CC, 0xFF38335C, 0xFFFF3EA5, BRIGHT).copy(corner = 4f, accent2 = Color(0xFF5CF0E8)),
    t("Handheld", false, 0xFFC4D84A, 0xFFB6CA40, 0xFFF2F9C2, 0xFFDDEA8C, 0xFF0F2A12, 0xFF2F5230, 0xFF8BAC2F, 0xFF1F4A24, DEEP).copy(corner = 0f),
)

class Type(t: Theme) {
    private fun family(n0: String): FontFamily = typeface(haveFont(n0))
    private val read = family(t.font); private val sign = family(t.signs); private val k = t.text
    private fun st(f: FontFamily, s: Float, w: FontWeight, h: Float) = TextStyle(fontFamily = f, fontSize = (s * k).sp, lineHeight = (s * h * k).sp, fontWeight = w, fontFeatureSettings = "tnum")
    val big = st(sign, 34f, FontWeight.Bold, 1.1f); val head = st(sign, 20f, FontWeight.Bold, 1.25f); /** Names of cards. */ val title = st(sign, 17f, FontWeight.Bold, 1.25f); val label = st(read, 14.5f, FontWeight.SemiBold, 1.3f); val num = st(sign, 15f, FontWeight.Bold, 1.3f)
    val body = st(read, 15f, FontWeight.Normal, 1.45f); val small = st(read, 13.5f, FontWeight.Normal, 1.35f); /** The smallest there is: nothing is ever written smaller than this. */ val tiny = st(read, 13f, FontWeight.Normal, 1.3f)
}
val LocalTheme = staticCompositionLocalOf { PRESETS[0] }
val LocalType = staticCompositionLocalOf { Type(PRESETS[0]) }
val th: Theme @Composable get() = LocalTheme.current
val ty: Type @Composable get() = LocalType.current
/** Windows lets one program at a time hold the clipboard and refuses the others. Left alone, that error would close the window, so this tries for a moment and then gives up quietly. */
class SafeClip(private val real: androidx.compose.ui.platform.Clipboard) : androidx.compose.ui.platform.Clipboard { override val nativeClipboard get() = real.nativeClipboard
    private suspend fun <T> tries(f: suspend () -> T): T? { repeat(12) { try { return f() } catch (_: IllegalStateException) { kotlinx.coroutines.delay(40) } catch (_: java.io.IOException) { return null } }; return null }
    override suspend fun getClipEntry() = tries { real.getClipEntry() }
    override suspend fun setClipEntry(clipEntry: androidx.compose.ui.platform.ClipEntry?) { tries { real.setClipEntry(clipEntry) } } }
@Composable fun Themed(t: Theme, f: @Composable () -> Unit) = CompositionLocalProvider(androidx.compose.ui.platform.LocalClipboard provides androidx.compose.ui.platform.LocalClipboard.current.let { b -> remember(b) { SafeClip(Outside.board ?: b) } }, LocalTheme provides (if (Eyes.on) remember(t) { t.copy(levels = APART) } else t), LocalType provides remember(t.font, t.signs, t.text) { Type(t) }) { key(Speech.ro) { f() } }
