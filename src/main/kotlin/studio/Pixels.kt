package com.lifetracker.studio

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlin.math.*

/*
 * One grain for everything that is painted. A picture is drawn small, its edges are made hard, and then it is enlarged without smoothing.
 * So a medal, a patch, a scene and an icon look as if the same hand had drawn them as the ships and Tsar.
 */

/** Paints [w] by [h] pixels as if they were [k] times as large. [hard]: no half-transparent edges, and fewer shades with a fine pattern between them. */
fun pixels(w: Int, h: Int, k: Float, d: Density, dir: LayoutDirection, hard: Boolean = true, paint: DrawScope.() -> Unit): ImageBitmap { val b = ImageBitmap(max(1, w), max(1, h)); CanvasDrawScope().draw(Density(d.density / k, d.fontScale), dir, Canvas(b), Size(b.width.toFloat(), b.height.toFloat()), paint); return if (hard) hardEdges(b) else b }
fun hardEdges(b: ImageBitmap): ImageBitmap { val a = IntArray(b.width * b.height); b.readPixels(a); for (i in a.indices) a[i] = hardened(a[i], i % b.width, i / b.width); return pixelPicture(a, b.width, b.height) }
private val GRID = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
/** One pixel: there or not there, and each of its colours in steps of 24. */
private fun hardened(c: Int, x: Int, y: Int): Int { val a = c ushr 24; if (a < 96) return 0; val t = (GRID[y % 4 * 4 + x % 4] + .5f) / 16f;
    fun one(v: Int) = (floor(v / 24f + t) * 24).toInt().coerceIn(0, 255)
    return (255 shl 24) or (one(c shr 16 and 255) shl 16) or (one(c shr 8 and 255) shl 8) or one(c and 255) }

/** Paints something once in the grain of the ships and keeps it. [grain]: how large one of its pixels is. */
fun Modifier.pixelated(vararg key: Any?, grain: Dp = 2.6.dp, hard: Boolean = true, paint: DrawScope.() -> Unit) = drawWithCache { key.size; val k = max(1, (grain.toPx()).roundToInt()); val w = ceil(size.width / k).toInt(); val h = ceil(size.height / k).toInt(); val im = pixels(w, h, k.toFloat(), this, layoutDirection, hard, paint); onDrawBehind { drawImage(im, dstSize = IntSize(w * k, h * k), filterQuality = FilterQuality.None) } }

// ---------- icons ----------
private val MASKS = object : LinkedHashMap<String, ImageBitmap>(64, .75f, true) { override fun removeEldestEntry(e: Map.Entry<String, ImageBitmap>) = size > 400 }
/** Drawn by hand, because they are no longer clear when they are only made coarse: the five moods and the flame. */
private val FLAME = listOf(".......#.......", "......##.......", "......###......", ".....####......", "....######.#...", "...#######.##..", "..###########..", "..############.", ".#####.#######.", ".####..#######.", ".####...######.", ".###.....#####.", ".###.....#####.", "..###...#####..", "..#####.#####..", "...#########...", ".....#####.....")
private fun face(f: (Int, Int) -> Boolean) = List(17) { y -> String(CharArray(17) { x -> val d = (x - 8) * (x - 8) + (y - 8) * (y - 8); val eye = (x in 4..5 || x in 11..12) && y in 5..7; if (d <= 70 && !eye && !f(x, y)) '#' else '.' }) }
private val DRAWN: Map<String, List<String>> by lazy { mapOf("LocalFireDepartment" to FLAME,
    "SentimentVeryDissatisfied" to face { x, y -> y == 10 && x in 6..10 || y == 11 && x in 5..11 || y == 12 && (x in 4..6 || x in 10..12) || y == 13 && (x == 4 || x == 12) },
    "SentimentDissatisfied" to face { x, y -> y == 11 && x in 6..10 || y == 12 && (x == 5 || x == 11) },
    "SentimentNeutral" to face { x, y -> y == 11 && x in 5..11 },
    "SentimentSatisfied" to face { x, y -> y == 12 && x in 6..10 || y == 11 && (x == 5 || x == 11) },
    "SentimentVerySatisfied" to face { x, y -> y == 10 && x in 4..12 || y == 11 && x in 4..12 || y == 12 && x in 5..11 || y == 13 && x in 6..10 }) }
private fun handmade(name: String): ImageBitmap? { val l = DRAWN[name.substringAfterLast('.')] ?: return null; return synchronized(MASKS) { MASKS["own#$name"] } ?: pixelPicture(IntArray(l[0].length * l.size) { if (l[it / l[0].length][it % l[0].length] == '#') -1 else 0 }, l[0].length, l.size).also { synchronized(MASKS) { MASKS["own#$name"] = it } } }
/** An icon in the same grain: about twenty pixels wide, whatever its size. Very small ones on a coarse screen stay as they are, because they would no longer be readable. */
@Composable fun Icon(imageVector: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = androidx.compose.material3.LocalContentColor.current) { val p = rememberVectorPainter(imageVector); val say = if (contentDescription == null) Modifier else Modifier.semantics { this.contentDescription = contentDescription; role = Role.Image }
    Spacer(modifier.then(say).size(24.dp).drawBehind { val s = size.minDimension; handmade(imageVector.name)?.let { b -> val q = max(1, (s / 17).toInt()); drawImage(b, dstOffset = IntOffset(((size.width - b.width * q) / 2).roundToInt(), ((size.height - b.height * q) / 2).roundToInt()), dstSize = IntSize(b.width * q, b.height * q), colorFilter = ColorFilter.tint(tint), filterQuality = FilterQuality.None); return@drawBehind }; val k = (s / 19).toInt(); if (k < 1 || s < 15) { with(p) { draw(size, colorFilter = ColorFilter.tint(tint)) }; return@drawBehind }
        val n = (s / k).roundToInt(); val key = "${imageVector.name}#${imageVector.hashCode()}#$n"; val b = synchronized(MASKS) { MASKS[key] } ?: run { val b = ImageBitmap(n, n); CanvasDrawScope().draw(this, layoutDirection, Canvas(b), Size(n.toFloat(), n.toFloat())) { with(p) { draw(size, colorFilter = ColorFilter.tint(Color.White)) } }; val a = IntArray(n * n); b.readPixels(a); for (q in a.indices) a[q] = if (a[q] ushr 24 >= 118) -1 else 0; pixelPicture(a, n, n).also { synchronized(MASKS) { MASKS[key] = it } } }
        val z = n * k; drawImage(b, dstOffset = IntOffset(((size.width - z) / 2).roundToInt(), ((size.height - z) / 2).roundToInt()), dstSize = IntSize(z, z), colorFilter = ColorFilter.tint(tint), filterQuality = FilterQuality.None) }) }

/** A round ground for an icon, with stepped edges. The colour may be see-through. */
fun Modifier.pixelDisc(c: Color) = drawBehind { val s = size.minDimension; val n = 21; val k = max(1, (s / n).toInt()); val m = (s / k).roundToInt().coerceAtLeast(3); val b = synchronized(MASKS) { MASKS["disc#$m"] } ?: pixelPicture(IntArray(m * m) { q -> val x = q % m - (m - 1) / 2f; val y = q / m - (m - 1) / 2f; if (x * x + y * y <= m * m / 4f) -1 else 0 }, m, m).also { synchronized(MASKS) { MASKS["disc#$m"] = it } }
    val z = m * k; drawImage(b, dstOffset = IntOffset(((size.width - z) / 2).roundToInt(), ((size.height - z) / 2).roundToInt()), dstSize = IntSize(z, z), alpha = c.alpha, colorFilter = ColorFilter.tint(c.copy(alpha = 1f)), filterQuality = FilterQuality.None) }

/** A canvas for pictures that move. [across]: about how many pixels wide the smaller side is. */
@Composable fun PixelCanvas(m: Modifier, across: Int = 110, hard: Boolean = false, f: DrawScope.() -> Unit) { val sheet = remember(across, hard) { PixelSheet(across, hard) }; androidx.compose.foundation.Canvas(m) { sheet.paint(this, f) } }
/** The same behind something else. */
@Composable fun Modifier.grained(across: Int = 110, f: DrawScope.() -> Unit): Modifier { val sheet = remember(across) { PixelSheet(across, false) }; return drawBehind { sheet.paint(this, f) } }

// ---------- medals ----------
private fun medalShape(r: com.lifetracker.app.engine.Rarity, s: Size, q0: Float): Path { val ox = s.width / 2; val oy = s.height / 2; val q = s.minDimension / 2 * q0; val p = Path(); val (n, inner) = when (r.ordinal) { 0 -> { p.addOval(androidx.compose.ui.geometry.Rect(ox - q * .95f, oy - q * .95f, ox + q * .95f, oy + q * .95f)); return p }; 1 -> 6 to 1f; 2 -> 8 to .88f; 3 -> 10 to .80f; else -> 12 to .78f }
    val m = if (inner == 1f) n else n * 2; for (i in 0 until m) { val a = -PI / 2 + i * 2 * PI / m; val k = q * if (inner == 1f || i % 2 == 0) 1f else inner; val x = ox + (cos(a) * k).toFloat(); val y = oy + (sin(a) * k).toFloat(); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; p.close(); return p }
/** An achievement as it hangs on the wall: a dark edge, a lit rim and a sunken middle. The rarer, the more points it has. */
fun DrawScope.medal(r: com.lifetracker.app.engine.Rarity, c: Color) { val w = size.width; val o = center; val R = size.minDimension / 2; val top = lerp(c, Color.White, .45f); val low = lerp(c, Color.Black, .35f); drawPath(medalShape(r, size, 1f), lerp(c, Color.Black, .68f)); val b = medalShape(r, size, .88f); drawPath(b, if (r.ordinal == 4) Brush.linearGradient(listOf(Color(0xFFFFF0B8), Color(0xFFE8A83A), Color(0xFF9A5B14)), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Offset(w, size.height)) else Brush.linearGradient(listOf(top, c, low), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Offset(w, size.height)))
    drawCircle(lerp(c, Color.Black, .55f), R * .60f, o); drawCircle(Brush.linearGradient(listOf(lerp(c, Color.Black, .30f), lerp(c, Color.Black, .06f)), androidx.compose.ui.geometry.Offset(0f, o.y - R * .55f), androidx.compose.ui.geometry.Offset(w, o.y + R * .55f)), R * .52f, o) }

/** Corners that go down in [n] equal steps, for cards, fields and buttons. Small things get smaller steps. */
class Steps(private val n: Int, private val step: Dp = 4.dp) : Shape { override fun equals(other: Any?) = other is Steps && other.n == n && other.step == step; override fun hashCode() = n * 31 + step.hashCode()
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = if (n == 0) Outline.Rectangle(Rect(0f, 0f, size.width, size.height)) else Outline.Generic(path(size, with(density) { step.toPx() }))
    /** The outline, [edge] pixels further in. */ fun path(size: Size, px: Float, edge: Float = 0f): Path { val s = min(px, size.minDimension / (n * 4f + 1)).toInt().coerceAtLeast(1).toFloat(); val l = edge; val u = edge; val r = size.width - edge; val b = size.height - edge; val p = Path(); p.moveTo(l + n * s, u); p.lineTo(r - n * s, u)
        for (i in 1..n) { p.lineTo(r - (n - i + 1) * s, u + i * s); p.lineTo(r - (n - i) * s, u + i * s) }; p.lineTo(r, b - n * s)
        for (i in n downTo 1) { p.lineTo(r - (n - i) * s, b - i * s); p.lineTo(r - (n - i + 1) * s, b - i * s) }; p.lineTo(r - n * s, b); p.lineTo(l + n * s, b)
        for (i in 1..n) { p.lineTo(l + (n - i + 1) * s, b - i * s); p.lineTo(l + (n - i) * s, b - i * s) }; p.lineTo(l, u + n * s)
        for (i in n downTo 1) { p.lineTo(l + (n - i) * s, u + i * s); p.lineTo(l + (n - i + 1) * s, u + i * s) }; p.close(); return p } }
/** A card or a button: one flat colour and, with [line], a frame around it that follows the steps. */
@Composable fun Modifier.tile(fill: Color, line: Color? = null, steps: Int = th.steps, edge: Dp = 2.dp) = drawWithCache { val shape = Steps(steps); val s = 4.dp.toPx(); val e = edge.toPx().roundToInt().coerceAtLeast(1).toFloat(); val out = if (steps == 0) null else shape.path(size, s); val inner = if (steps == 0 || line == null) null else shape.path(size, s, e)
    onDrawBehind { if (out == null) { if (line != null) { drawRect(line); drawRect(fill, Offset(e, e), Size(size.width - 2 * e, size.height - 2 * e)) } else drawRect(fill) } else if (inner == null) drawPath(out, fill) else { drawPath(out, line!!); drawPath(inner, fill) } } }

/** A box whose corners go down in steps, like everything else that is drawn here. */
class Stepped(private val step: Dp = 3.dp) : Shape { private val inset = intArrayOf(4, 2, 1, 1)
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline { val s = min(with(density) { step.toPx() }.roundToInt().coerceAtLeast(1).toFloat(), size.minDimension / 9); val w = size.width; val h = size.height; val n = inset.size; val p = Path(); p.moveTo(inset[0] * s, 0f); p.lineTo(w - inset[0] * s, 0f)
        for (i in 0 until n) { p.lineTo(w - inset[i] * s, (i + 1) * s); p.lineTo(w - (if (i + 1 < n) inset[i + 1] else 0) * s, (i + 1) * s) }; p.lineTo(w, h - n * s)
        for (i in n - 1 downTo 0) { p.lineTo(w - inset[i] * s, h - (i + 1) * s); p.lineTo(w - inset[i] * s, h - i * s) }; p.lineTo(inset[0] * s, h)
        for (i in 0 until n) { p.lineTo(inset[i] * s, h - (i + 1) * s); p.lineTo((if (i + 1 < n) inset[i + 1] else 0) * s, h - (i + 1) * s) }; p.lineTo(0f, n * s)
        for (i in n - 1 downTo 0) { p.lineTo(inset[i] * s, (i + 1) * s); p.lineTo(inset[i] * s, i * s) }; p.close(); return Outline.Generic(p) } }
val STEPPED = Stepped()
