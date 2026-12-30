package com.lifetracker.studio

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.lifetracker.app.engine.*
import kotlin.math.*

/* What a profile wears: signs, stones, frames and backgrounds. The phone and the computer draw the very same ones. */

/** The picture for a sign of [SIGNS]. */
fun signOf(s: String): ImageVector = with(Icons.Rounded) { when (s) { "rocket" -> RocketLaunch; "moon" -> Nightlight; "planet" -> Public; "star" -> Star; "sparkle" -> AutoAwesome; "satellite" -> SatelliteAlt; "bolt" -> Bolt; "fire" -> LocalFireDepartment; "sun" -> WbSunny; "night" -> NightsStay; "orbit" -> TrackChanges; "telescope" -> TravelExplore
    "run" -> Icons.AutoMirrored.Rounded.DirectionsRun; "lift" -> FitnessCenter; "ball" -> SportsSoccer; "basket" -> SportsBasketball; "bike" -> Icons.AutoMirrored.Rounded.DirectionsBike; "swim" -> Pool; "ski" -> DownhillSkiing; "fight" -> SportsMartialArts; "yoga" -> SelfImprovement; "tennis" -> SportsTennis; "hike" -> Hiking; "medal" -> MilitaryTech
    "brain" -> Psychology; "book" -> Icons.AutoMirrored.Rounded.MenuBook; "school" -> School; "pen" -> Edit; "science" -> Science; "code" -> Code; "puzzle" -> Extension; "idea" -> Lightbulb; "eye" -> Visibility; "target" -> GpsFixed; "compass" -> Explore; "hourglass" -> HourglassBottom
    "leaf" -> Eco; "tree" -> Park; "flower" -> LocalFlorist; "paw" -> Pets; "bird" -> FlutterDash; "water" -> WaterDrop; "snow" -> AcUnit; "mountain" -> Terrain; "wave" -> Waves; "cloud" -> Cloud; "rainbow" -> Looks; "bug" -> BugReport
    "game" -> SportsEsports; "music" -> MusicNote; "guitar" -> Audiotrack; "piano" -> Piano; "camera" -> PhotoCamera; "palette" -> Palette; "movie" -> Movie; "dice" -> Casino; "chess" -> GridView; "mic" -> Mic; "headset" -> Headphones; "party" -> Celebration
    "heart" -> Favorite; "home" -> Cottage; "coffee" -> Coffee; "food" -> Restaurant; "cake" -> Cake; "plane" -> Flight; "car" -> DirectionsCar; "money" -> Savings; "gift" -> CardGiftcard; "crown" -> EmojiEvents; "shield" -> Shield; "anchor" -> Anchor
    "smile" -> SentimentVerySatisfied; "cool" -> Mood; "calm" -> Spa; "ghost" -> VisibilityOff; "robot" -> SmartToy; "skull" -> Whatshot; "mask" -> TheaterComedy; "king" -> WorkspacePremium; "gem" -> Diamond; "infinity" -> AllInclusive; "key" -> VpnKey; "flag" -> Flag
    else -> Person } }

val Tier.deep get() = Color(a); val Tier.bright get() = Color(b)
private fun Offset.away(a: Float, r: Float) = Offset(x + cos(a) * r, y + sin(a) * r)
/** How many corners each stone has. */ private val SIDES = intArrayOf(4, 5, 5, 6, 6, 6, 8, 7, 8, 7, 8, 6, 10, 9, 8, 6, 12, 7, 12, 16, 10, 14, 18, 24)
/** The stone of a tier, cut into facets that catch the light as it turns. */
fun DrawScope.gem(x: Tier, o: Offset, r: Float, turn: Float = 0f, on: Boolean = true, off: Color = Color.Gray) { val n = SIDES.getOrElse(x.ordinal) { 12 }; val step = 6.2832f / n; val rough = x == Tier.METEORITE || x == Tier.CLAY; fun far(i: Int) = if (rough) r * (.82f + .18f * ((i * 7 % 5) / 4f)) else if (x == Tier.SUPERNOVA || x == Tier.PULSAR) r * (if (i % 2 == 0) 1f else .74f) else r
        val out = List(n) { o.away(turn - 1.5708f + it * step, far(it)) }; val mid = List(n) { o.away(turn - 1.5708f + (it + .5f) * step, r * .58f) }
    if (on && x.ordinal >= Tier.AURORA.ordinal) drawCircle(Brush.radialGradient(listOf(x.bright.copy(alpha = .45f), Color.Transparent), o, r * 1.45f), r * 1.45f, o)
    fun tri(a: Offset, b: Offset, c: Offset, at: Float, high: Float) { val k = (.5f + .5f * cos(at + 2.2f)).let { it * it }; val col = if (!on) off.copy(alpha = .10f + .13f * k) else if (x.shifts) lerp(Color.hsv((at / 6.2832f * 360 + turn * 90).mod(360f), if (x == Tier.OPAL) .30f else .62f, .95f), if (x == Tier.OPAL || x == Tier.AURORA) Color.White else x.deep, if (x == Tier.OPAL) .35f + k * .4f else k * .35f * high) else lerp(x.deep, x.bright, (.12f + .88f * k * high).coerceIn(0f, 1f)); val p = Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close() }; drawPath(p, col); drawPath(p, col, style = Stroke(.8f * density)) }
    for (i in 0 until n) { val a = turn + i * step; val j = (i + 1) % n; tri(out[i], out[j], mid[i], a, 1f); tri(out[i], mid[i], mid[(i + n - 1) % n], a - step / 2, .82f); tri(o, mid[i], mid[(i + n - 1) % n], a + 3.14f, .7f) }
    if (on && x == Tier.SINGULARITY) { drawCircle(Color.Black, r * .5f, o); drawCircle(Color.White.copy(alpha = .9f), r * .52f, o, style = Stroke(1.4f * density)) }
    if (on) drawPath(Path().apply { out.forEachIndexed { i, q -> if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() }, Color.White.copy(alpha = .35f), style = Stroke(1.1f * density, join = StrokeJoin.Round)) }

/** What goes around a round picture of radius [r]. [k] is the way to the next level, or null when it isn't known. */
fun DrawScope.frame(id: String, o: Offset, r: Float, k: Float?, tier: Tier, s: Float = 0f) { val c = tier.bright; val part = k ?: 1f; val w = r * .085f; val box = Offset(o.x - r, o.y - r); val sz = Size(2 * r, 2 * r); val white = Color.White
    fun arc(a: Float, b: Float, col: Color, width: Float, at: Float = r) = drawArc(col, a, b, false, Offset(o.x - at, o.y - at), Size(2 * at, 2 * at), style = Stroke(width, cap = StrokeCap.Round))
    when (id) { "none" -> {}
        "line" -> { arc(0f, 360f, white.copy(alpha = .35f), r * .03f); if (k != null) arc(-90f, 360 * part, white, r * .03f) }
        "double" -> { arc(0f, 360f, white.copy(alpha = .22f), w * .7f); arc(-90f, 360 * part, white, w * .7f); arc(0f, 360f, c.copy(alpha = .8f), r * .025f, r * 1.12f) }
        "dots" -> for (i in 0 until 30) { val on = i / 30f < part; drawCircle(if (on) c else white.copy(alpha = .25f), r * (if (on) .055f else .035f), o.away(i * .20944f - 1.5708f, r)) }
        "gem" -> { gem(tier, o, r * 1.10f, s * .15f); drawCircle(Color.Black.copy(alpha = .22f), r * .92f, o) }
        "ticks" -> for (i in 0 until 60) { val on = i / 60f < part; val a = i * .10472f - 1.5708f; val big = i % 5 == 0; drawLine(if (on) white else white.copy(alpha = .25f), o.away(a, r * (if (big) .90f else .95f)), o.away(a, r * 1.05f), r * (if (big) .035f else .02f), StrokeCap.Round) }
        "orbit" -> for (i in 0..2) rotate(i * 60f + s * 6, o) { drawOval(c.copy(alpha = .55f), Offset(o.x - r * 1.14f, o.y - r * .42f), Size(r * 2.28f, r * .84f), style = Stroke(r * .022f)); val a = s * (.7f + i * .2f) + i * 2; drawCircle(white, r * .05f, Offset(o.x + cos(a) * r * 1.14f, o.y + sin(a) * r * .42f)) }
        "rays" -> { for (i in 0 until 24) { val a = i * .2618f + s * .08f; val l = if (i % 2 == 0) 1.20f else 1.08f; drawLine(c.copy(alpha = .75f), o.away(a, r * .96f), o.away(a, r * l), r * .04f, StrokeCap.Round) }; arc(-90f, 360 * part, white, w * .6f, r * .92f) }
        "laurel" -> { for (side in listOf(-1, 1)) for (i in 0 until 9) { val a = 1.5708f + side * (.35f + i * .27f); val p = o.away(a, r * 1.03f); rotate(a * 57.2958f + side * 62f, p) { drawOval(lerp(c, tier.deep, i / 14f), Offset(p.x - r * .13f, p.y - r * .048f), Size(r * .26f, r * .096f)) } }; arc(-90f, 360 * part, white.copy(alpha = .9f), r * .035f, r * .93f) }
        "flame" -> { for (i in 0 until 36) { val a = i * .17453f; val l = 1.06f + .14f * abs(sin(i * 1.7f + s * 2.2f)); drawLine(lerp(c, white, .2f).copy(alpha = .65f), o.away(a, r * .95f), o.away(a + .05f, r * l), r * .06f, StrokeCap.Round) }; arc(-90f, 360 * part, white, w * .5f, r * .92f) }
        "prism" -> { rotate(s * 12, o) { drawCircle(Brush.sweepGradient(listOf(0f, 60f, 120f, 180f, 240f, 300f, 360f).map { Color.hsv(it % 360, .55f, 1f) }, o), r * 1.02f, o, style = Stroke(w)) }; arc(-90f, 360 * part, white, r * .025f, r * .92f) }
        else -> { arc(0f, 360f, white.copy(alpha = .25f), w); if (k != null) drawArc(Brush.sweepGradient(listOf(white, c, white), o), -90f, 360 * part, false, box, sz, style = Stroke(w, cap = StrokeCap.Round)) } } }
/** How much room a frame needs around the picture, as a share of its radius. */
fun frameRoom(id: String) = when (id) { "none" -> 1f; "line" -> 1.10f; "gem", "double" -> 1.34f; "orbit", "rays", "laurel", "flame" -> 1.38f; else -> 1.24f }

private fun rnd(i: Int, k: Double) = (sin(i * k) * 43758.5453).let { it - floor(it) }.toFloat()
/** A background in the colours of its owner, dark enough for white words. [s] is the time, for what moves. */
fun DrawScope.banner(id: String, tone: Color, tier: Tier, s: Float = 0f) { val W = size.width; val H = size.height; val a = lerp(tone, Color.White, .04f); val b = lerp(tone, Color.Black, .58f); val g = tier.bright; if (id.startsWith("px")) { pixels(id, tone, g, s); return }
    drawRect(if (id == "plain") SolidColor(lerp(tone, Color.Black, .18f)) else Brush.linearGradient(listOf(a, b), Offset.Zero, Offset(W, H)))
    fun hill(y: Float, high: Float, f: Float, c: Color, sharp: Boolean) { val p = Path().apply { moveTo(0f, H); for (i in 0..48) { val x = i / 48f; val v = if (sharp) abs(((x * f + y * 3) % 1f) - .5f) * 2 else .5f + .5f * sin(x * f * 6.28f + y * 9 + s * .25f); lineTo(x * W, H * (y - high * v)) }; lineTo(W, H); close() }; drawPath(p, c) }
    when (id) {
        "stars" -> for (i in 0 until 90) { val k = abs(sin(s * (.4f + i % 5 * .17f) + i)); drawCircle(Color.White.copy(alpha = .15f + .55f * k * rnd(i, 7.7)), (.5f + 1.3f * rnd(i, 31.1).pow(3)) * density, Offset(rnd(i, 127.1) * W, rnd(i, 311.7) * H)) }
        "aurora" -> for (w in 0..4) { val p = Path(); val y0 = H * (.05f + .15f * w); fun top(x: Float) = y0 + H * .13f * sin(x * (2.1f + w * .5f) + s * (.22f + .05f * w) + w * 1.7f)
        for (i in 0..40) { val x = i / 40f; if (i == 0) p.moveTo(0f, top(x)) else p.lineTo(x * W, top(x)) }; for (i in 40 downTo 0) { val x = i / 40f; p.lineTo(x * W, top(x) + H * .34f) }; p.close(); drawPath(p, Brush.verticalGradient(listOf(lerp(g, a, w / 5f).copy(alpha = .38f), Color.Transparent), y0 - H * .1f, y0 + H * .45f)) }
        "orbit" -> { val o = Offset(W * .86f, H * .2f); for (i in 1..7) drawCircle(Color.White.copy(alpha = .13f), H * .17f * i, o, style = Stroke(density)); for (i in 1..7) { val t = s * (.5f / i) + i * 1.9f; drawCircle(if (i % 3 == 0) g else Color.White.copy(alpha = .75f), (1.6f + i % 3) * density, o.away(t, H * .17f * i)) }; drawCircle(Brush.radialGradient(listOf(g.copy(alpha = .6f), Color.Transparent), o, H * .2f), H * .2f, o) }
        "waves" -> for (i in 0..4) hill(.62f + .11f * i, .12f, 1.1f + i * .35f, Color.White.copy(alpha = .06f), false)
        "peaks" -> { drawCircle(Color.White.copy(alpha = .22f), H * .10f, Offset(W * .8f, H * .26f)); hill(.95f, .55f, 1.6f, Color.Black.copy(alpha = .16f), true); hill(1.05f, .48f, 2.4f, Color.Black.copy(alpha = .22f), true); hill(1.12f, .38f, 3.3f, Color.Black.copy(alpha = .28f), true) }
        "grid" -> { val y0 = H * .52f; for (i in -14..14) drawLine(g.copy(alpha = .24f), Offset(W / 2 + i * W * .035f, y0), Offset(W / 2 + i * W * .17f, H), density); for (i in 0..8) { val q = ((i + s * .25f % 1f) / 9f).pow(2.2f); drawLine(g.copy(alpha = .10f + .25f * q), Offset(0f, y0 + (H - y0) * q), Offset(W, y0 + (H - y0) * q), density) }; drawRect(Brush.verticalGradient(listOf(Color.Transparent, g.copy(alpha = .22f)), 0f, y0), size = Size(W, y0)) }
        "rain" -> for (i in 0 until 46) { val z = rnd(i, 9.3); val l = H * (.10f + .22f * z); val x = rnd(i, 71.3) * W; val y = ((rnd(i, 13.9) + s * (.06f + .1f * z)) % 1.3f - .2f) * H; drawLine(Brush.verticalGradient(listOf(Color.Transparent, lerp(g, Color.White, .4f).copy(alpha = .16f + .4f * z)), y, y + l), Offset(x, y), Offset(x, y + l), (.7f + 1.2f * z) * density) }
        "tide" -> for (i in 0..15) { val p = Path(); for (j in 0..40) { val x = j / 40f; val y = H * (i / 13f - .05f) + H * .07f * sin(x * 5 + i * .55f + s * .2f) + H * .05f * sin(x * 11 - i * .4f); if (j == 0) p.moveTo(0f, y) else p.lineTo(x * W, y) }; drawPath(p, Color.White.copy(alpha = if (i % 4 == 0) .24f else .10f), style = Stroke(density)) }
        "sun" -> { val o = Offset(W * .78f, H * .92f); for (i in 6 downTo 1) drawCircle(lerp(g, Color.White, .2f).copy(alpha = .07f + .02f * (6 - i)), H * .16f * i, o); drawCircle(lerp(g, Color.White, .5f).copy(alpha = .8f), H * .15f, o) }
        "facets" -> for (i in 0 until 9) for (j in 0..3) { val w = W / 8; val h = H / 3; val x = (i - (j % 2) * .5f) * w; val y = j * h; val k = rnd(i * 5 + j, 17.7) * (.75f + .25f * sin(s * .4f + i + j)); drawPath(Path().apply { moveTo(x, y); lineTo(x + w, y); lineTo(x + w / 2, y + h); close() }, Color.White.copy(alpha = .02f + .11f * k)); drawPath(Path().apply { moveTo(x + w, y); lineTo(x + w * 1.5f, y + h); lineTo(x + w / 2, y + h); close() }, Color.Black.copy(alpha = .02f + .12f * k)) }
        "plain" -> {}
        else -> { drawCircle(Brush.radialGradient(listOf(g.copy(alpha = .28f), Color.Transparent), Offset(W * .85f, 0f), H * 1.2f), H * 1.2f, Offset(W * .85f, 0f)); for (i in 0 until 18) { val x = ((i * .618f + s * .003f * (1 + i % 3)) % 1f) * W; drawCircle(Color.White.copy(alpha = .06f + .1f * abs(sin(s * .7f + i))), (1.5f + i % 4) * density, Offset(x, H * ((i * .377f) % 1f))) } } } }

/** One of the cast on a round ground, with its middle at [o]. Neighbours of one colour are drawn together. */
fun DrawScope.portrait(id: String, o: Offset, r: Float) { val x = portrait(id) ?: return; val q = r * 2 / 36f; val a = Offset(o.x - q * Portrait.SIDE / 2, o.y - q * Portrait.SIDE / 2 + q * (if (x.group == "Animals") 1f else 3.5f))
    clipPath(Path().apply { addOval(Rect(o, r)) }) { x.rows.forEachIndexed { j, row -> var i = 0; while (i < row.length) { val ch = row[i]; var k = i + 1; while (k < row.length && row[k] == ch) k++; x.colors[ch]?.let { drawRect(Color(it), Offset(a.x + i * q, a.y + j * q), Size(q * (k - i) + q * .04f, q * 1.04f)) }; i = k } } } }

/** Backgrounds made of large pixels, for company of the same kind. They keep the owner's colour and move in steps. */
private fun DrawScope.pixels(id: String, tone: Color, g: Color, s: Float) { val q = (size.height / 34f).coerceIn(3f * density, 4.6f * density); val tall = size.height > 190 * density; val nx = ceil(size.width / q).toInt(); val ny = ceil(size.height / q).toInt(); val tick = floor(s * 1.4f).toInt(); fun dot(x: Int, y: Int, c: Color, w: Int = 1, h: Int = 1) = drawRect(c, Offset(x * q, y * q), Size(w * q + .6f, h * q + .6f))
    fun shade(k: Float) = if (k < 0) lerp(tone, Color.Black, -k) else lerp(tone, Color.White, k)
    for (y in 0 until ny) dot(0, y, shade(-.62f + .34f * (y / 4 * 4) / ny), nx)
    fun stars(n: Int, low: Float) { for (i in 0 until n) { val x = (rnd(i, 127.1) * nx).toInt(); val y = (rnd(i, 311.7) * ny * low).toInt(); dot(x, y, Color.White.copy(alpha = if ((tick + i) % 7 == 0) .25f else .5f + .4f * rnd(i, 7.7))) } }
    fun disc(cx: Int, cy: Int, r: Int, c: Color) { for (y in -r..r) { val w = floor(sqrt((r + .4f) * (r + .4f) - y * y)).toInt(); dot(cx - w, cy + y, c, 2 * w + 1) } }
    when (id) {
        "pxcity" -> { stars(26, .5f); disc(nx - 7, if (tall) 6 else (ny * .26f).toInt(), 3, Color(0xFFF7E08C)); for (layer in 0..1) { var x = -(layer * 3); var i = layer * 40; while (x < nx) { val w = 4 + (rnd(i, 17.3) * 5).toInt(); val h = (ny * ((if (layer == 0) .34f else .16f) + .30f * rnd(i, 9.1))).toInt(); dot(x, ny - h, shade(if (layer == 0) -.66f else -.80f), w, h); if (layer == 1) for (yy in ny - h + 2 until ny step 3) for (xx in x + 1 until x + w - 1 step 2) if (rnd(xx * 31 + yy, 3.7) > .45f) dot(xx, yy, if ((tick / 3 + xx + yy) % 23 == 0) shade(-.6f) else Color(0xFFFFD97A)); x += w + (if (layer == 0) 0 else 1); i++ } } }
        "pxsea" -> { val hz = (ny * .55f).toInt(); disc((nx * .74f).toInt(), hz, 7, lerp(g, Color(0xFFFFC46B), .7f)); dot(0, hz, shade(-.35f), nx, ny - hz); for (y in hz until ny step 2) for (x in 0 until nx) if (rnd(x / 3 + y * 7 + (tick + y) % 40, 5.3) > .72f) dot(x, y, shade(.12f + .02f * (y - hz)).copy(alpha = .55f)); for (y in hz until ny step 3) { val w = 3 + (y - hz) / 2; dot((nx * .74f).toInt() - w / 2 + (tick + y) % 3 - 1, y, Color(0xFFFFE3A8).copy(alpha = .6f), w) }; val bx = ((s * .8f).toInt() % (nx + 14)) - 7; dot(bx, hz - 1, shade(-.8f), 7); dot(bx + 1, hz, shade(-.8f), 5); dot(bx + 3, hz - 6, Color.White.copy(alpha = .9f), 1, 5); dot(bx + 4, hz - 5, Color.White.copy(alpha = .9f), 1, 3) }
        "pxforest" -> { stars(30, .55f); for (layer in 0..2) { val base = (ny * (.72f + .14f * layer)).toInt(); val c = shade(-.45f - .16f * layer); dot(0, base, c, nx, ny - base); var x = -2 + layer * 2; var i = layer * 50; while (x < nx + 4) { val h = (ny * (.16f + .10f * rnd(i, 4.7) + .05f * layer)).toInt(); for (k in 0 until h) { val w = (k % 4) + k / 4; dot(x - w, base - h + k, c, 2 * w + 1) }; x += 5 + (rnd(i, 8.3) * 5).toInt(); i++ } }; for (i in 0 until 7) if ((tick + i * 3) % 9 < 5) dot(((rnd(i, 3.1) + s * .01f) % 1f * nx).toInt(), (ny * (.62f + .3f * rnd(i, 6.7))).toInt(), Color(0xFFE9FF8A)) }
        else -> { stars(60, 1f); val cx = (nx * .78f).toInt(); val cy = (ny * .42f).toInt(); disc(cx, cy, 7, lerp(g, tone, .25f)); for ((dy, w) in listOf(-3 to 9, 1 to 11, 4 to 7)) dot(cx - w / 2, cy + dy, lerp(g, Color.Black, .25f), w); for (k in -12..12) { val y = cy + k / 4; if (abs(k) > 7 || k / 4 > 0) dot(cx + k, y, Color(0xFFF5E3B8)) }; val rx = ((s * 3).toInt() % (nx + 30)) - 10; val ry = (ny * .72f).toInt() - rx / 6; dot(rx, ry, Color.White, 4, 2); dot(rx + 4, ry, Color(0xFFE5533D), 1, 2); dot(rx - 1, ry - 1, Color(0xFFE5533D), 1, 4); if (tick % 2 == 0) dot(rx - 4, ry, Color(0xFFFFC857), 3, 2) else dot(rx - 3, ry, Color(0xFFFF8A3D), 2, 2) } }
    // behind a whole profile there are words everywhere, so the picture steps back
    if (tall) drawRect(lerp(tone, Color.Black, .62f).copy(alpha = .52f)) }
