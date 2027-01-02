package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/*
 * The ship everybody starts with, and the colours somebody gives to their own. Both are Studio's for now: the engine still draws the other 23,
 * and its first one was a bare cone. The colours are free from the first minute and stay when the next ship comes.
 */

// ---------- your colours ----------
/** What somebody chose: the body, the fins with the nose, and a name. null: as it was built. */
data class Livery(val body: Int? = null, val trim: Int? = null, val name: String = "") { val own get() = body != null || trim != null
    companion object { /** The coat of the ship on screen. Set with the data. */ var now by mutableStateOf(Livery())
        const val BODY = "ship.body"; const val TRIM = "ship.trim"; const val NAME = "ship.name"; val NAMES = listOf("Paper white", "Orange", "Red", "Pink", "Violet", "Blue", "Mint", "Green", "Yellow", "Night blue")
        fun of(p: Map<String, String>) = Livery(p[BODY]?.toIntOrNull()?.takeIf { it in Hue.COATS.indices }, p[TRIM]?.toIntOrNull()?.takeIf { it in Hue.COATS.indices }, p[NAME].orEmpty().take(20)) } }
fun AppData.paint(key: String, v: String?) = copy(prefs = if (v.isNullOrBlank()) prefs - key else prefs + (key to v))
/** Five shades of one colour, from the shadow to the light. */
private val SHADES: List<IntArray> by lazy { Hue.COATS.map { c -> intArrayOf(lerp(c, Hue.DEEP, .66f).toArgb(), lerp(c, Hue.DEEP, .36f).toArgb(), c.toArgb(), lerp(c, Color.White, .38f).toArgb(), lerp(c, Color.White, .76f).toArgb()) } }
private fun ramp(s: String) = s.split(' ').map { it.toInt(16) or (0xFF shl 24) }.toIntArray()
/** The shades the engine gives to body and fins of each ship, from its Ship.kt. They are looked up pixel by pixel to paint over them. FirstShipTest notices when the engine changes them. */
private val BUILT: List<Pair<IntArray, IntArray>> by lazy { """8a86a0 b8b2bc dcd6d2 f4efe4 ffffff|7a2a3a b8404a e85d55 ff8a70 ffc0a0
5a2420 8a3c2a bc5a38 e08050 ffb080|a88a6a cfae86 ecd2a8 fbeac8 fffaea
5a2418 93401e cf6a30 f69a5a ffdcb0|1c5a54 2a8a7a 46b89a 86e0c0 d0fbe8
43290e 73491a a87430 d6a452 ffe2a0|234a40 34705c 4e9678 80c09a c0ecc8
1e2230 363c50 565e78 7e88a4 b8c2d8|6a2a12 a04420 d06a30 f0944a ffc88a
3a4668 6a7aa4 a0b0d4 d4e0f6 ffffff|8a1c34 c4304a f04e5c ff8a84 ffd0c4
7a4408 bc7410 f0a820 ffd652 fffbd0|6a1440 a02058 d83a74 ff6e98 ffc0d0
6a2406 aa460a e87814 ffaa38 ffe49a|3a1a10 5a2a14 7a3e1c a05a2a cc8444
06402c 0a6a44 14a062 48d88a c0ffd4|04281e 074a34 0c7048 1c9a62 5ad294
2c6a54 469678 6cc09a a0e2be e4fcec|6a2030 a03044 d44c58 f47e7c ffc4b8
0c1c6a 1638a8 2a62e4 64a0ff d0ecff|081044 0e2278 1a40b4 3a72ea 90c0ff
36106a 5c20a8 8c42e0 bc80ff f0d8ff|240a4c 42167c 682cb0 9654e4 d0a8ff
5a0420 96082e d8183c ff5a60 ffc8bc|3c0218 6a0624 a00e32 d83048 ff8a84
8a84b8 b4b0dc dcdaf4 f4f4ff ffffff|c84a90 f07aa8 ffb088 ffe48a a8f4c8
5a86b8 8ab8e0 bce0f8 e6f8ff ffffff|3a68a0 6a9ed0 a0d0f4 d4f0ff ffffff
5a6076 868ea6 b4bccc dce2ea ffffff|16182a 24283e 383e58 565e7c 8490b0
1a1238 33225e 563a94 8a62cc d0b0ff|2a0a3c 4c1468 7a249a b044d0 e898ff
241c22 40343a 625258 8c7a7c beaca8|6a2a08 b04a0c f07818 ffb040 ffe8a0
062a40 0a5a64 12a07e 4ce8a0 d8ffd8|2a1a6a 5230a8 8a50e0 c484ff f4d0ff
2c0c50 5c1a80 a032a4 ec62b8 ffc4dc|142060 22409c 3a72d8 74b4ff d4ecff
3a4066 626a9a 949ecc c8d2f4 ffffff|0a5a7a 0e92b4 22ccec 7cf0ff e4ffff
5a1008 a82a0c f0601a ffae3a fff6b8|7a1a08 cc4410 ff8a28 ffcc58 ffffd8
0a0c2c 161a52 2a2e84 5054c0 a4a4f8|40205e 7a3a98 b860cc f094ec ffdcfa
02020a 06060f 0c0c1a 161628 30304c|a83408 f07010 ffb030 ffe48a ffffff""".lines().map { l -> l.split('|').let { ramp(it[0]) to ramp(it[1]) } } }
private val OVER = java.util.concurrent.ConcurrentHashMap<Triple<Int, Int?, Int?>, Map<Int, Int>>()
/** From the shade a ship was built with to the one it is painted with. */
fun repaint(hull: Int, c: Livery): Map<Int, Int> = OVER.getOrPut(Triple(hull, c.body, c.trim)) { val (a, b) = BUILT[hull.coerceIn(0, 23)]; HashMap<Int, Int>().apply { c.trim?.let { t -> b.forEachIndexed { i, v -> put(v, SHADES[t][i]) } }; c.body?.let { t -> a.forEachIndexed { i, v -> put(v, SHADES[t][i]) } } } }

/** Every picture of a ship comes from here: the first one drawn by Studio, the others by the engine, and all of them in [coat]. One number for each big pixel. */
fun shipGrid(v: ShipView, l: ShipLook, w: Int, h: Int, turn: Float, tip: Float = .16f, lean: Float = 0f, zoom: Float = 1f, fire: Float = 0f, time: Float = 0f, coat: Livery = Livery.now): IntArray { if (l.hull <= 0) return FirstShip.pixels(w, h, l, turn, tip, lean, zoom, fire, time, coat)
    val p = v.pixels(w, h, l, turn, tip, lean, zoom, fire, time); if (coat.own) { val to = repaint(l.hull, coat); for (i in 0 until w * h) if (p[i] != 0) to[p[i]]?.let { p[i] = it } }; return p }

// ---------- the first ship ----------
private const val PI1 = PI.toFloat(); private const val TURN = 2 * PI1
/** A small rocket folded from paper: a round body, a nose, three fins and a window to look out of. It gains the same ten parts as the others. */
object FirstShip { private const val BODY = 0; private const val FINS = 1; private const val RIM = 2; private const val GLASS = 3; private const val STEEL = 4; private const val LIGHT = 5; private const val SUN = 6; private const val FRONT = .52f
    private val fixed = mapOf(RIM to ramp("3a4668 5a6a94 8c9cc4 c0d0ee ffffff"), GLASS to ramp("12305a 1f5f9a 3aa0e0 8ad8ff f0fcff"), STEEL to ramp("17182a 2c2e48 4a4e70 7a80a4 b8bed8"), LIGHT to ramp("4ce8a0 7cf4bc b0ffd8 e0fff0 ffffff"), SUN to ramp("0e1c4a 17307a 2450b0 4a86e8 a8d0ff"))
    private val FIRE = ramp("c93a1e ff6a3d ffb02e ffe27a fffbe6"); private val GRAIN = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
    /** Corners: place, direction, height. Three in a row make a triangle. */
    private class Shape { val v = ArrayList<FloatArray>(); val m = ArrayList<Int>(); fun tri(a: FloatArray, b: FloatArray, c: FloatArray, k: Int) { v += a; v += b; v += c; m += k }; fun quad(a: FloatArray, b: FloatArray, c: FloatArray, d: FloatArray, k: Int) { tri(a, b, c, k); tri(a, c, d, k) }
        /** Turns a curve of radius and height around an upright line. [k] says what it is made of at a height. */
        fun lathe(q: List<Pair<Float, Float>>, x: Float = 0f, z: Float = 0f, seg: Int = 30, k: (Float) -> Int) { fun at(i: Int, s: Int): FloatArray { val (r, y) = q[i]; val (ra, ya) = q[max(0, i - 1)]; val (rb, yb) = q[min(q.lastIndex, i + 1)]; val l = hypot(rb - ra, yb - ya).coerceAtLeast(1e-6f); val a = TURN * s / seg; val n = (yb - ya) / l; return floatArrayOf(x + r * cos(a), y, z + r * sin(a), n * cos(a), -(rb - ra) / l, n * sin(a)) }
            for (i in 0 until q.lastIndex) for (s in 0 until seg) quad(at(i, s), at(i, s + 1), at(i + 1, s + 1), at(i + 1, s), k((q[i].second + q[i + 1].second) / 2)) }
        /** A plate that stands out at the angle [an]. */
        fun fin(q: List<Pair<Float, Float>>, an: Float, thick: Float, k: Int) { val cx = cos(an); val sz = sin(an); fun at(i: Int, s: Float, nx: Float, ny: Float, nz: Float) = floatArrayOf(q[i].first * cx - sz * s, q[i].second, q[i].first * sz + cx * s, nx, ny, nz)
            for (s in listOf(1f, -1f)) for (i in 1 until q.lastIndex) tri(at(0, s * thick / 2, -sz * s, 0f, cx * s), at(i, s * thick / 2, -sz * s, 0f, cx * s), at(i + 1, s * thick / 2, -sz * s, 0f, cx * s), k)
            for (i in q.indices) { val j = (i + 1) % q.size; val dr = q[j].first - q[i].first; val dy = q[j].second - q[i].second; val l = hypot(dr, dy).coerceAtLeast(1e-6f); val a = dy / l; val b = -dr / l; quad(at(i, thick / 2, a * cx, b, a * sz), at(j, thick / 2, a * cx, b, a * sz), at(j, -thick / 2, a * cx, b, a * sz), at(i, -thick / 2, a * cx, b, a * sz), k) } }
        fun ball(x: Float, y: Float, z: Float, r: Float, k: Int) = lathe((0..7).map { val a = -PI1 / 2 + PI1 * it / 7; r * cos(a) to y + r * sin(a) }, x, z, 12) { k } }
    /** The outline of the body: radius and height. */ private val LINE = curve(listOf(.085f to .13f, .135f to .20f, .172f to .33f, .180f to .46f, .165f to .60f, .128f to .74f, .072f to .87f, .022f to .955f, 0f to .975f))
    private fun curve(p: List<Pair<Float, Float>>): List<Pair<Float, Float>> = (0 until p.lastIndex).flatMap { i -> (0 until 5).map { j -> val t = j / 5f; fun f(g: (Pair<Float, Float>) -> Float): Float { val a = g(p[max(0, i - 1)]); val b = g(p[i]); val c = g(p[i + 1]); val d = g(p[min(p.lastIndex, i + 2)]); return .5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t) }; f { it.first }.coerceAtLeast(0f) to f { it.second } } } + p.last()
    private fun wide(y: Float): Float { val i = LINE.indexOfLast { it.second <= y }.coerceIn(0, LINE.size - 2); val (a, u) = LINE[i]; val (b, v) = LINE[i + 1]; return a + (b - a) * ((y - u) / (v - u).coerceAtLeast(1e-6f)).coerceIn(0f, 1f) }
    /** A round window in its frame, lying on the hull. */
    private fun Shape.port(y: Float, an: Float, r: Float) { val ox = cos(an); val oz = sin(an); val slope = (wide(y + .03f) - wide(y - .03f)) / .06f; val l = sqrt(1 + slope * slope); val nr = 1 / l; val ny = -slope / l; val seg = 18; fun at(q: Float, a: Float, h: Float, bend: Float): FloatArray { val s = q * cos(a); val u = q * sin(a); val yy = y + u * nr + h * ny; val d = sqrt((wide(yy).pow(2) - s * s).coerceAtLeast(.0001f)) + h * nr; return floatArrayOf(ox * d + oz * s, yy, oz * d - ox * s, ox * nr + oz * cos(a) * bend, ny + sin(a) * bend, oz * nr - ox * cos(a) * bend) }
        for (i in 0 until seg) { val a = TURN * i / seg; val b = TURN * (i + 1) / seg; quad(at(r * 1.42f, a, .004f, .5f), at(r * 1.42f, b, .004f, .5f), at(r, b, .022f, .5f), at(r, a, .022f, .5f), RIM); tri(at(r, a, .016f, 0f), at(r, b, .016f, 0f), at(0f, 0f, .016f, 0f), GLASS) } }
    private val made = java.util.concurrent.ConcurrentHashMap<Int, Shape>()
    private fun build(parts: Int) = Shape().apply { val side = FRONT + PI1 / 2; val both = listOf(side, side + PI1); lathe(LINE) { y -> if (y > .735f) FINS else if (y > .705f || parts >= 2 && y > .235f && y < .265f) RIM else BODY }
        val big = if (parts >= 8) 1.12f else 1f; for (k in 0 until 3) fin(listOf(.11f to .45f, .12f to .17f, .235f * big to .035f, .305f * big to .0f, .315f * big to .07f, .285f * big to .20f, .215f * big to .33f), FRONT + PI1 + k * TURN / 3, .034f, FINS)
        if (parts >= 9) for (k in 0 until 3) { val a = k * TURN / 3; lathe(listOf(.050f to .035f, .038f to .10f, .030f to .16f), cos(a) * .050f, sin(a) * .050f, 14) { STEEL } } else lathe(listOf(.082f to .035f, .060f to .095f, .050f to .15f), seg = 18) { STEEL }
        for (a in listOf(FRONT, FRONT + PI1)) { port(.535f, a, .062f); if (parts >= 3) port(.345f, a, .032f) }
        if (parts >= 4) for (a in both) { val d = wide(.24f) + .062f; lathe(curve(listOf(.030f to .05f, .044f to .10f, .044f to .28f, .028f to .36f, 0f to .40f)), cos(a) * d, sin(a) * d, 14) { y -> if (y > .29f) FINS else BODY }; lathe(listOf(.034f to .0f, .024f to .055f), cos(a) * d, sin(a) * d, 12) { STEEL } }
        if (parts >= 5) for (a in both) { val r0 = wide(.52f); fin(listOf(r0 * .8f to .526f, r0 * .8f to .514f, r0 + .05f to .514f, r0 + .05f to .526f), a, .012f, RIM); for (j in 0..1) { val x = r0 + .045f + j * .088f; fin(listOf(x to .565f, x to .475f, x + .08f to .475f, x + .08f to .565f), a, .010f, SUN) } }
        if (parts >= 6) { fin(listOf(-.005f to 1.04f, -.005f to .95f, .006f to .95f, .006f to 1.04f), side, .011f, RIM); ball(0f, 1.045f, 0f, .016f, if (parts >= 10) LIGHT else RIM) }
        if (parts >= 7) for (f in listOf(FRONT, FRONT + PI1)) for (k in -1..1) { val a = f + k * .55f; ball(cos(a) * wide(.205f), .205f, sin(a) * wide(.205f), .013f, LIGHT) } }
    /** Draws it in the grain of the others: five shades for each colour and a darker line where one part stands before another. */
    fun pixels(w: Int, h: Int, look: ShipLook, turn: Float, tip: Float, lean: Float, zoom: Float, fire: Float, time: Float, coat: Livery): IntArray { val out = IntArray(w * h); val deep = FloatArray(w * h) { -9f }; val light = FloatArray(w * h); val what = IntArray(w * h) { -1 }; val g = made.getOrPut(look.parts.coerceIn(0, 10)) { build(look.parts.coerceIn(0, 10)) }
        val body = SHADES[coat.body ?: 0]; val fins = SHADES[coat.trim ?: 1]; val ca = cos(turn); val sa = sin(turn); val cb = cos(tip); val sb = sin(tip); val cc = cos(lean); val sc = sin(lean); val size = min(h * .88f, w * 1.24f) * zoom; val ox = w / 2f; val oy = h * .515f
        val n = g.v.size; val s = FloatArray(n * 7); fun bend(x: Float, y: Float, z: Float, o: Int) { val x1 = x * ca + z * sa; val z1 = -x * sa + z * ca; val y2 = y * cb - z1 * sb; s[o + 2] = y * sb + z1 * cb; s[o] = x1 * cc - y2 * sc; s[o + 1] = x1 * sc + y2 * cc }
        for (i in 0 until n) { val q = g.v[i]; val o = i * 7; bend(q[0], q[1] - .5f, q[2], o); val f = 3.4f / (3.4f - s[o + 2]); s[o] = ox + s[o] * size * f; s[o + 1] = oy - s[o + 1] * size * f; bend(q[3], q[4], q[5], o + 3); s[o + 6] = q[1] }
        for (t in 0 until n / 3) { val a = t * 21; val b = a + 7; val c = b + 7; val area = (s[b] - s[a]) * (s[c + 1] - s[a + 1]) - (s[c] - s[a]) * (s[b + 1] - s[a + 1]); if (abs(area) < 1e-6f) continue
            for (y in max(0, floor(min(s[a + 1], min(s[b + 1], s[c + 1]))).toInt())..min(h - 1, ceil(max(s[a + 1], max(s[b + 1], s[c + 1]))).toInt())) for (x in max(0, floor(min(s[a], min(s[b], s[c]))).toInt())..min(w - 1, ceil(max(s[a], max(s[b], s[c]))).toInt())) { val fx = x + .5f; val fy = y + .5f; val e0 = ((s[b] - fx) * (s[c + 1] - fy) - (s[c] - fx) * (s[b + 1] - fy)) / area; val e1 = ((s[c] - fx) * (s[a + 1] - fy) - (s[a] - fx) * (s[c + 1] - fy)) / area; val e2 = 1 - e0 - e1; if (e0 < 0 || e1 < 0 || e2 < 0) continue
                fun mix(k: Int) = e0 * s[a + k] + e1 * s[b + k] + e2 * s[c + k]
                val i = y * w + x; val d = mix(2); if (d <= deep[i]) continue; deep[i] = d; var nx = mix(3); var ny = mix(4); var nz = mix(5); val l = (if (nz < 0) -1 else 1) / sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f); nx *= l; ny *= l; nz *= l
                val kd = max(0f, nx * -.56f + ny * .50f + nz * .66f); val sp = max(0f, 2 * nz * nx * -.56f + 2 * nz * ny * .50f + (2 * nz * nz - 1) * .66f).pow(14); val rim = (1 - nz).coerceIn(0f, 1f).pow(2.4f) * max(0f, nx * .8f - ny * .3f + .2f); val m = g.m[t]; val high = mix(6); what[i] = m
                light[i] = when (m) { LIGHT -> .8f; GLASS -> .30f + .34f * kd + .9f * sp + .25f * max(0f, -nx * .6f + ny * .5f); STEEL, RIM -> .12f + .48f * kd + .55f * sp + .3f * rim; /* a fold in the paper, where two sheets meet */ else -> .17f + .70f * kd + .25f * sp + .40f * rim - (if (m == BODY && abs(high - .43f) < .006f) .2f else 0f) } } }
        for (y in 0 until h) for (x in 0 until w) { val i = y * w + x; val m = what[i]; if (m < 0) continue; var l = light[i]; val near = deep[i] + .045f; if (m != LIGHT && (x > 0 && deep[i - 1] > near || x < w - 1 && deep[i + 1] > near || y > 0 && deep[i - w] > near || y < h - 1 && deep[i + w] > near)) l -= .24f; val k = (l * 4.6f + ((GRAIN[(y and 3) * 4 + (x and 3)] + .5f) / 16 - .5f) * .34f).coerceIn(0f, 4f).roundToInt(); out[i] = when (m) { BODY -> body; FINS -> fins; else -> fixed.getValue(m) }[k] }
        if (fire > .01f) { val dx = -sc * cb; val dy = cc * cb; val long = size * (.10f + .22f * fire) * (1 + .10f * sin(time * 31)); var q = 0f; while (q < long) { val u = q / long; val r = size * .052f * (1 - u).pow(.7f) * (1 + .12f * sin(q * .7f + time * 40)); val cx = ox - dx * (size * .46f + q); val cy = oy + dy * (size * .46f + q); for (yy in floor(cy - r).toInt()..ceil(cy + r).toInt()) for (xx in floor(cx - r).toInt()..ceil(cx + r).toInt()) if (xx in 0 until w && yy in 0 until h && what[yy * w + xx] < 0) { val e = hypot(xx - cx, yy - cy) / r.coerceAtLeast(.5f); if (e <= 1) out[yy * w + xx] = FIRE[((1 - .55f * e - .6f * u) * 5).toInt().coerceIn(0, 4)] }; q += .7f } }
        return out } }

// ---------- choosing ----------
/** One colour to click on, [side] wide, with a tick when it is the one in use. */
@Composable private fun Dab(title: String, i: Int, on: Boolean, side: Dp, ink: Color, f: () -> Unit) { val x = Hue.COATS[i]; Tip(Livery.NAMES[i]) { Box(Modifier.size(side).tile(x, if (on) ink else lerp(x, Hue.DEEP, .45f), 1, if (on) 3.dp else 2.dp).press("$title: ${Livery.NAMES[i]}", shape = PILL, f = f), Alignment.Center) { if (on) SignArt(Sign.GOOD, if (contrast(x, Hue.DEEP) > contrast(x, Color.White)) Hue.DEEP else Color.White, side * .5f) } } }
/** All ten colours in the width there is: in one line when each keeps at least [least], else in two lines of five. None is ever squeezed. */
@Composable private fun Dabs(title: String, on: Int, ink: Color, least: Dp, most: Dp, m: Modifier = Modifier, f: (Int) -> Unit) = BoxWithConstraints(m) { val gap = 7.dp; val n = Hue.COATS.size; val room = maxWidth; val side = { k: Int -> (room - gap * (k - 1)) / k }; val k = if (side(n) >= least) n else (n + 1) / 2; val px = LocalDensity.current; /* whole pixels, or the last one comes out narrower */ val a = with(px) { floor(side(k).coerceAtMost(most).toPx()).toDp() }
    Column(verticalArrangement = Arrangement.spacedBy(gap)) { Hue.COATS.indices.chunked(k).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(gap)) { r.forEach { i -> Dab(title, i, i == on, a, ink) { f(i) } } } } } }
/** Two rows of colours and a name. Everything shows on the ship at once. [large]: the names of the rows stand above them, and the colours are as big as the room allows. */
@Composable fun PaintRows(st: Store, ink: Color = th.ink, quiet: Color = th.dim, name: Boolean = true, large: Boolean = false) { val c = Livery.of(st.data.prefs); val wide = (118 * th.tall).dp
    @Composable fun row(title: String, key: String, on: Int) { val set = { i: Int -> st.edit { it.paint(key, "$i") }; Sound.of(Snd.TICK) }
        if (large) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Txt(title, ty.label, ink, Modifier.weight(1f), 1); Livery.NAMES.getOrNull(on)?.let { Txt(it, ty.small, quiet, max = 1) } }; Dabs(title, on, ink, 32.dp, 44.dp, Modifier.fillMaxWidth(), set) }
        else Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) { Txt(title, ty.small, quiet, Modifier.width(wide), 1); Dabs(title, on, ink, 22.dp, 28.dp, Modifier.weight(1f), set) } }
    Column(verticalArrangement = Arrangement.spacedBy(if (large) 16.dp else 8.dp)) { row("Body", Livery.BODY, c.body ?: if (st.ship == 0) 0 else -1); row("Fins and nose", Livery.TRIM, c.trim ?: if (st.ship == 0) 1 else -1)
        val field: @Composable (Modifier) -> Unit = { m -> Entry(c.name, "Give it one", m, { if (it.trim().length > 20) "Twenty letters at most" else null }, name = "Name of your ship") { s -> st.edit { it.paint(Livery.NAME, s.trim()) } } }
        if (name && large) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Txt("Its name", ty.label, ink, max = 1); field(Modifier.fillMaxWidth()) }
        else if (name) Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Its name", ty.small, quiet, Modifier.width(wide), 1); field(Modifier.weight(1f, false).width((220 * th.tall).dp)) } } }
/** The ship you fly now, as a number from 0. */
val Store.ship: Int get() = snap?.let { Hours(it).at } ?: 0
/** Your ship on a stand, with its colours next to it. In a small window the ship stands on top, and what doesn't fit can be scrolled to. */
@Composable fun PaintSheet(st: Store, sn: Snap, close: () -> Unit) = Over(close, Modifier.padding(16.dp).width((800 * th.tall).dp)) { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Txt("Paint your ship", ty.head, m = Modifier.weight(1f)); TextBtn("Done") { close() } }
    val stand: @Composable (Modifier) -> Unit = { m -> Box(m.tile(Hue.SKY[1], th.line)) { TurnShip(shipLook(sn), Modifier.fillMaxSize().padding(8.dp)) } }
    val paint: @Composable ColumnScope.() -> Unit = { PaintRows(st, large = true); Txt("Your colours stay when the next ship comes.", ty.small, th.dim); if (Livery.of(st.data.prefs).own) TextBtn("Back to how it was built") { st.edit { it.paint(Livery.BODY, null).paint(Livery.TRIM, null) } } }
    BoxWithConstraints(Modifier.padding(top = 14.dp).fillMaxWidth()) { val high = maxHeight; val room = maxWidth; val s = rememberScrollState(); if (room >= 560.dp) Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) { stand(Modifier.width(minOf(280.dp, room * .4f)).height(minOf(400.dp, high))); Column(Modifier.weight(1f).heightIn(max = high).verticalScroll(s), Arrangement.spacedBy(16.dp), content = paint) }
        else Column(Modifier.heightIn(max = high).verticalScroll(s), Arrangement.spacedBy(16.dp)) { stand(Modifier.fillMaxWidth().height((high * .42f).coerceIn(150.dp, 300.dp))); paint() } } }
