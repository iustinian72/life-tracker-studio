package com.lifetracker.studio

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.*
import kotlin.math.*

/*
 * What a theme shows out of the window. Each view is a ready picture of 900 by 300 dots, and some themes fly to something else than the Moon: a peach, a rose, a disco ball.
 * The pictures lie in resources/views. list.txt says what belongs together. They are never scaled: one dot is always a whole number of pixels.
 */

/** What stands in for the Moon, in one size. [x] and [y]: where its picture begins, counted from the middle of the Moon. */
class StandIn(val r: Int, val x: Int, val y: Int, val pic: ImageBitmap)
class ThemeView(val w: Int, val h: Int, val dots: IntArray, val light: Boolean, val earth: Boolean, val stands: List<StandIn>)

/** "Always show the Moon", for people who want the real one in every theme. */
object OurMoon { var on by mutableStateOf(false) }

object ThemeViews {
    private class Line(val file: String, val light: Boolean, val earth: Boolean, val glow: Int?, val sizes: List<List<Int>>)
    private fun open(n: String) = ThemeViews::class.java.getResourceAsStream("/views/$n")
    private val lines: Map<String, Line> by lazy { open("list.txt")!!.bufferedReader().readLines().filter { it.isNotBlank() }.associate { l -> val p = l.split('\t'); p[0] to Line(p[1], p[2] == "light", p[3].isNotEmpty(), p[5].takeIf { it.isNotEmpty() }?.let { it.drop(1).toInt(16) or (255 shl 24) }, p[6].split(' ').filter { it.isNotEmpty() }.map { s -> s.split(',').map { it.toInt() } }) } }
    val names: Set<String> get() = lines.keys
    private val had = HashMap<String, ThemeView>()
    private fun dots(n: String): Triple<IntArray, Int, Int> { val b = open(n)!!.use { javax.imageio.ImageIO.read(it) }; return Triple(b.getRGB(0, 0, b.width, b.height, null, 0, b.width), b.width, b.height) }
    /** The view of a theme, or null where it has none and keeps the night sky. */
    fun of(name: String): ThemeView? { val l = lines[name] ?: return null; return synchronized(had) { had.getOrPut(name) { if (had.size > 3) had.clear(); val (v, w, h) = dots("${l.file}.png"); val s = if (l.sizes.isEmpty()) emptyList() else { val (a, aw, _) = dots("instead-${l.file}.png"); l.sizes.map { stand(a, aw, it, l.glow) } }; ThemeView(w, h, v, l.light, l.earth, s) } } }
    /** One size, cut out of the sheet, with its light around it in the same dots. */
    private fun stand(a: IntArray, aw: Int, q: List<Int>, glow: Int?): StandIn { val (r, x, y, w) = q; val h = q[4]; val far = if (glow == null) 0 else (r * 1.36f).roundToInt() + 1; val left = min(q[5], -far); val top = min(q[6], -far); val n = max(q[5] + w, far) - left; val m = max(q[6] + h, far) - top; val px = q[5] - left; val py = q[6] - top; val o = IntArray(n * m)
        if (glow != null) for (j in 0 until m) for (i in 0 until n) { val d = hypot((i + left).toFloat(), (j + top).toFloat()) / r; val v = (1 - (d - .9f) / .42f) * .5f + (WEFT[(j and 3) * 4 + (i and 3)] / 16f - .47f) * .22f; if (d < 1.34f && v > .12f) o[j * n + i] = (min(1f, v * .7f) * 255).toInt() shl 24 or (glow and 0xFFFFFF) }
        for (j in 0 until h) for (i in 0 until w) a[(y + j) * aw + x + i].let { if (it ushr 24 > 127) o[(j + py) * n + i + px] = it or (255 shl 24) }; return StandIn(r, left, top, pixelPicture(soft(o), n, m)) }
    /** Skia wants half-clear dots with their colour already weakened. */ private fun soft(o: IntArray): IntArray { for (i in o.indices) { val c = o[i]; val a = c ushr 24; if (a in 1..254) o[i] = (a shl 24) or ((c shr 16 and 255) * a / 255 shl 16) or ((c shr 8 and 255) * a / 255 shl 8) or ((c and 255) * a / 255) }; return o }
    private val WEFT = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
}
/** One dot of the view for a window of [h] dots, when column [moon] of it is where the Moon hangs. Beyond the edges the picture comes back mirrored. */
fun ThemeView.at(x: Int, y: Int, h: Int, moon: Int): Int { var c = x - moon + 570; val two = 2 * w; c = ((c % two) + two) % two; if (c >= w) c = two - 1 - c; return dots[(y - h + this.h).coerceIn(0, this.h - 1) * w + c] or (255 shl 24) }
/** The colours of single stars in the pictures. */ private val STARS = setOf(Color.White.toArgb(), Hue.STAR.toArgb(), Hue.GLINT.toArgb())
/** The same dot without a star on it, for places where words stand. Snow and clouds stay, because they're wider than a star. */
fun ThemeView.calm(x: Int, y: Int, h: Int, moon: Int): Int { val c = at(x, y, h, moon); if (c !in STARS) return c; for (d in intArrayOf(3, -3, 5)) { val n = at(x + d, y, h, moon); if (n !in STARS) return n }; return c }
/** What this theme flies to, or null for the real Moon. */ fun ThemeView?.goal(): List<StandIn>? = if (this == null || OurMoon.on) null else stands.takeIf { it.isNotEmpty() }
/** Draws the size that comes closest to [r], with its middle at [o], never scaled. */
fun DrawScope.standIn(l: List<StandIn>, o: Offset, r: Float) { val q = dot.toInt(); val s = l.minBy { abs(it.r - r / q) }; drawImage(s.pic, dstOffset = IntOffset(o.x.roundToInt() + s.x * q, o.y.roundToInt() + s.y * q), dstSize = IntSize(s.pic.width * q, s.pic.height * q), filterQuality = FilterQuality.None) }

/** Words and lines on the window: bright at night, dark where a theme looks into the day. */
class Glass(val text: Color, val quiet: Color, val button: Color, val line: Color, val frame: Color, val beam: Color, val tile: Color, val pane: ThemeView?)
val glass: Glass @Composable get() { val t = th; return remember(t) { val v = ThemeViews.of(t.name); if (v == null) Glass(Hue.TEXT, Hue.QUIET, Hue.BUTTON, Hue.LINE, Hue.FRAME, Hue.MULLION, Hue.BARS, null) else if (v.light) Glass(t.ink, t.dim, t.accent, t.line, t.dim, t.line, t.panel, v) else Glass(t.ink, t.dim, if (contrast(t.accent, t.bg) >= 4.5f) t.accent else t.ink, t.line, t.dim, t.line, t.sunk, v) } }
