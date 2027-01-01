package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.engine.Kind
import com.lifetracker.app.engine.Look
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontStyle
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import kotlin.math.*

val SPACE = Hue.BARS; val NIGHT_LINE = Hue.LINE; val NIGHT_DIM = Hue.QUIET; val NIGHT_INK = Hue.TEXT; val EMBER = Hue.BUTTON

// ---------- the sky ----------
private fun tint(h: Float) = if (h < .5f) lerp(Color(0xFFAFC4FF), Color.White, h * 2) else lerp(Color.White, Color(0xFFFFD0A0), (h - .5f) * 2)
/** Tonight's stars, as they stand over the house. */
fun DrawScope.nightStars(ms: Long, strength: Float = 1f) { val zone = java.util.TimeZone.getDefault().getOffset(ms) / 3_600_000.0; val u = density; skyAt(ms, zone, (size.height / size.width.coerceAtLeast(1f)).toDouble().coerceIn(.2, 3.2)).forEach { s -> val o = Offset(s.x * size.width, s.y * size.height); val c = tint(s.hue); if (s.r > 1.15f) drawCircle(c.copy(alpha = s.a * .16f * strength), s.r * 2.6f * u, o); drawCircle(c.copy(alpha = s.a * strength), s.r * .8f * u, o) } }
/** The Moon as it stands tonight. */
fun DrawScope.moonTonight(o: Offset, r: Float, l: Luna) = globe(World.MOON, o, r, l.lit.toFloat(), l.growing)

// ---------- the ship ----------
fun shipOf(sn: Snap, hull: Int? = null): ShipLook { val h = Hours(sn); val g = sn.campaign(); val landed = sn.conquests.count { sn.flight(it).fate == Fate.LANDED }; return ShipLook(hull ?: h.at, max(g?.parts ?: 0, min(10, 1 + landed * 2 + h.at / 4)), landed).also { if (hull == null) Flying.look = it } }
@Composable fun shipLook(sn: Snap): ShipLook = remember(sn) { shipOf(sn) }
/** A picture from one number for each pixel. */ fun pixelPicture(a: IntArray, w: Int, h: Int): ImageBitmap { val b = ByteArray(w * h * 4); for (i in 0 until w * h) { val c = a[i]; b[i * 4] = c.toByte(); b[i * 4 + 1] = (c shr 8).toByte(); b[i * 4 + 2] = (c shr 16).toByte(); b[i * 4 + 3] = (c ushr 24).toByte() }; return Image.makeRaster(ImageInfo(w, h, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL), b, w * 4).toComposeImageBitmap() }
/** Draws the ship on [w] by [h] pixels, in big squares. One at a time per view: a drawing that is no longer wanted still runs to its end, and must not share its memory with the next one. */
fun shipShot(v: ShipView, l: ShipLook, w: Int, h: Int, turn: Float, tip: Float = .16f, lean: Float = 0f, zoom: Float = 1f): ImageBitmap = synchronized(v) { val g = ShipView.grain(h); val a = (w + g - 1) / g; val b = (h + g - 1) / g; val p = shipGrid(v, l, a, b, turn, tip, lean, zoom); pixelPicture(IntArray(w * h) { p[it / w / g * a + it % w / g] }, w, h) }
/** The same with one number for each big pixel. */ fun shipPixels(v: ShipView, l: ShipLook, w: Int, h: Int, turn: Float, tip: Float = .16f, lean: Float = 0f, zoom: Float = 1f, coat: Livery = Livery.now): ImageBitmap = synchronized(v) { pixelPicture(shipGrid(v, l, w, h, turn, tip, lean, zoom, coat = coat), w, h) }
/** Turns something by hand. Let go while it moves, and it keeps turning and slows down softly: the harder the flick, the longer. A touch stops it. With less motion it stays where it is put. */
fun Modifier.spin(turn: Animatable<Float, AnimationVector1D>, scope: CoroutineScope, still: Boolean) = pointerInput(still) { awaitEachGesture { val first = awaitFirstDown(); scope.launch { turn.stop() }; val speed = VelocityTracker(); speed.addPosition(first.uptimeMillis, first.position); var far = 0f; var held = true
    while (held) { val c = awaitPointerEvent().changes.firstOrNull { it.id == first.id } ?: return@awaitEachGesture; val d = c.positionChange().x; far += abs(d); held = c.pressed; /* the moment of letting go counts too: whoever waits first lets go of a ship that stands still */ speed.addPosition(c.uptimeMillis, c.position); if (d != 0f) { c.consume(); scope.launch { turn.snapTo(turn.value + d / PER_TURN) } } }
    val v = (speed.calculateVelocity().x / PER_TURN).coerceIn(-18f, 18f); if (!still && far > 3 && abs(v) > .1f) scope.launch { turn.animateDecay(v, exponentialDecay(.35f, .05f)) } } }
/** Pixels for one radian. */ private const val PER_TURN = 170f
/** The ship in three dimensions, in big sharp pixels. Drag it to turn it. */
@Composable fun TurnShip(look: ShipLook, m: Modifier, lean: Float = 0f, zoom: Float = 1f, turn: Animatable<Float, AnimationVector1D> = (th.motion <= 0).let { calm -> remember { Animatable(if (calm) -1.05f else -1.7f) } }) { val still = th.motion <= 0; val scope = rememberCoroutineScope(); LaunchedEffect(Unit) { if (!still) turn.animateTo(-1.05f, tween(2400, easing = FastOutSlowInEasing)) }; val view = remember { ShipView() }; var img by remember { mutableStateOf<ImageBitmap?>(null) }; var box by remember { mutableStateOf(IntSize.Zero) }; val g = max(1, ShipView.grain(box.height))
    val coat = Livery.now; LaunchedEffect(look, box, lean, zoom, coat) { if (box.width < 8 || box.height < 8) return@LaunchedEffect; snapshotFlow { turn.value }.conflate().collect { x -> img = withContext(Dispatchers.Default) { shipPixels(view, look, (box.width + g - 1) / g, (box.height + g - 1) / g, x, lean = lean, zoom = zoom, coat = coat) } } }
    val say = Speech.say("Your ship. Drag it to turn it"); Canvas(m.semantics { contentDescription = say }.onSizeChanged { box = it }.spin(turn, scope, still)) { img?.let { drawImage(it, dstSize = IntSize(it.width * g, it.height * g), filterQuality = FilterQuality.None) } } }

/** The way as one thin line: what is behind you, the days on which something was finished, and where you are. */
@Composable fun CourseLine(g: Campaign, m: Modifier = Modifier) { val k by animateFloatAsState(g.ground.toFloat(), tween((1300 * th.motion).toInt())); val marks = remember(g) { g.tree.filter { it.stand == Stand.DONE && it.end != null && !it.skipped }.map { x -> g.history.getOrElse(x.end!! - g.c.start) { 0.0 }.toFloat() } }; val say = Speech.say("${Fmt.pct(g.ground)} ${g.c.goal.way}")
    Canvas(m.fillMaxWidth().height(24.dp).semantics { contentDescription = say }) { val y = size.height / 2; val x = size.width * k; val u = density; drawLine(NIGHT_LINE, Offset(0f, y), Offset(size.width, y), 1.5f * u); for (i in 0..40) drawLine(NIGHT_LINE, Offset(size.width * i / 40f, y - (if (i % 10 == 0) 7f else if (i % 5 == 0) 5f else 2.6f) * u), Offset(size.width * i / 40f, y), u); drawLine(NIGHT_INK, Offset(0f, y), Offset(x, y), 2.4f * u, StrokeCap.Round); marks.forEach { if (it <= k + .001) drawCircle(NIGHT_INK, 3.4f * u, Offset(size.width * it, y)) }; drawPath(Path().apply { moveTo(x + 8 * u, y); lineTo(x - 6 * u, y - 6.5f * u); lineTo(x - 2.5f * u, y); lineTo(x - 6 * u, y + 6.5f * u); close() }, EMBER) } }

// ---------- the career ----------
/** Who you are, as a ship. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun ShipHero(sn: Snap, look: Look, buttons: @Composable () -> Unit) { val h = remember(sn) { Hours(sn) }; val ship = shipLook(sn); val wide = LocalRoom.current >= 760
    Box(Modifier.fillMaxWidth().ledge().clip(corner()).background(Color(0xFF07090D)).border(1.dp, NIGHT_LINE, corner())) { Canvas(Modifier.matchParentSize()) { nightStars(System.currentTimeMillis()) }
        Row(Modifier.fillMaxWidth().padding(28.dp, 18.dp), Arrangement.spacedBy(34.dp), Alignment.CenterVertically) { TurnShip(ship, Modifier.width(if (wide) 260.dp else 150.dp).height(470.dp), lean = .06f)
            Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) { Txt(h.rank.label, ty.title, EMBER); Txt(sn.data.name.ifBlank { "Your name" }, ty.big.copy(fontSize = ty.big.fontSize * 1.6f, lineHeight = ty.big.lineHeight * 1.5f), NIGHT_INK, max = 1, raw = sn.data.name.isNotBlank()); if (Rank.entries.none { it.label == look.says }) Txt(look.says, c = NIGHT_DIM, max = 1); if (sn.data.motto.isNotEmpty()) Txt(sn.data.motto, c = NIGHT_INK, max = 2, raw = true)
                Spacer(Modifier.height(10.dp)); Txt(Fmt.n0(h.total.toDouble()), ty.big.copy(fontSize = ty.big.fontSize * 2.4f, lineHeight = ty.big.lineHeight * 2.1f), NIGHT_INK, max = 1); Txt("flight hours", c = NIGHT_DIM); Spacer(Modifier.height(10.dp)); Txt("${h.hull.label} hull", ty.title, NIGHT_INK); h.next?.let { n -> val k by animateFloatAsState(h.part.toFloat(), tween((1200 * th.motion).toInt())); Canvas(Modifier.padding(vertical = 6.dp).widthIn(max = 460.dp).fillMaxWidth().height(5.dp)) { val r = CornerRadius(size.height / 2); drawRoundRect(NIGHT_LINE, cornerRadius = r); drawRoundRect(EMBER, size = Size(max(size.height, size.width * k), size.height), cornerRadius = r) }; Txt("${n.label} in ${Fmt.n0(h.left.toDouble())} hours" + (h.eta?.let { if (it == 1) ", maybe tomorrow" else ", about $it days" } ?: ""), ty.small, NIGHT_DIM) }
                FlowRow(Modifier.padding(top = 14.dp), Arrangement.spacedBy(30.dp), Arrangement.spacedBy(8.dp)) { look.stats.forEach { (k, v) -> fact(k)?.let { f -> Column { Txt(f.say(v), ty.big, NIGHT_INK, max = 1, raw = true); Txt(f.label, ty.small, NIGHT_DIM, max = 1) } } } }; buttons() } } } }
private val HULLS = java.util.concurrent.ConcurrentHashMap<Pair<Int, Livery>, ImageBitmap>()
/** One of the hulls, as a picture. */ @Composable fun HullPic(i: Int, m: Modifier, dim: Boolean, /** In your colours, or as it was built. */ coat: Livery = Livery()) { val key = i to coat.copy(name = ""); val b by produceState(HULLS[key], key) { if (value == null) value = withContext(Dispatchers.Default) { HULLS.getOrPut(key) { shipPixels(ShipView(), ShipLook(i, min(10, 1 + i / 2)), 70, 78, -1.05f, .16f, coat = coat) } } }; Canvas(m) { b?.let { val k = min(size.width / it.width, size.height / it.height); drawImage(it, dstOffset = IntOffset(((size.width - it.width * k) / 2).toInt(), ((size.height - it.height * k) / 2).toInt()), dstSize = IntSize((it.width * k).toInt(), (it.height * k).toInt()), alpha = if (dim) .3f else 1f, filterQuality = FilterQuality.None) } } }
/** All 24 hulls on one line: where you are and what comes. */
@Composable fun CareerCard(sn: Snap, m: Modifier, all: () -> Unit) { val h = remember(sn) { Hours(sn) }; val s = rememberScrollState(); val d = LocalDensity.current; LaunchedEffect(h.at) { s.scrollTo(with(d) { (max(0, h.at - 2) * 104).dp.roundToPx() }) }
    Card("Your career", m, h.rank.text, { TextBtn("See all ships", Icons.Rounded.PlayArrow) { all() } }) { Row(Modifier.fillMaxWidth().clip(corner()).background(SPACE).horizontalScroll(s).padding(12.dp, 10.dp)) { Tier.entries.forEachIndexed { i, t -> val on = i <= h.at; Column(Modifier.width(104.dp).drawBehind { val y = 196 * density; drawLine(if (i < h.at) NIGHT_INK.copy(alpha = .7f) else NIGHT_LINE, Offset(0f, y), Offset(size.width, y), 1.5f * density); drawCircle(if (i == h.at) EMBER else if (on) NIGHT_INK else Color(0xFF39424F), (if (i == h.at) 6 else 4) * density, Offset(size.width / 2, y)) }, horizontalAlignment = Alignment.CenterHorizontally) { HullPic(i, Modifier.size(76.dp, 176.dp), !on); Spacer(Modifier.height(32.dp)); Txt(t.label, ty.label, if (on) NIGHT_INK else NIGHT_DIM, max = 1); Txt(if (on) h.reached(i)?.let { Fmt.dm(it) } ?: "yours" else "${Fmt.n0(HULL_HOURS[i].toDouble())} h", ty.small, NIGHT_DIM, max = 1); if (i % 4 == 0 && i > 0) Rank.entries.getOrNull(i / 4)?.let { Txt(it.label, ty.small, EMBER, max = 1) } } } }
        val x = remember(sn) { h.of(sn.today) }; Row(horizontalArrangement = Arrangement.spacedBy(34.dp)) { listOf("Focus" to x.focus, (if (sn.campaign() != null) "Its numbers" else "One thing") to x.own, "The rest of the day" to x.log, "Beyond" to x.more.toDouble()).forEach { (n, v) -> Column { Txt(Fmt.n0(v), ty.head, if (v > 0) th.ink else th.dim, max = 1); Txt(n, ty.small, th.dim, max = 1) } } }; Txt("Hours of today. They count what you wrote down, never how good it was.", ty.small, th.dim) } }
/** A landing drawn from its own days. */
fun DrawScope.flightPatch(g: Campaign, o: Offset, r: Float) { val x = g.c.plan; val base = lerp(x.deep, Color(0xFF07090D), .35f); drawCircle(base, r, o); drawCircle(x.glow, r * .985f, o, style = Stroke(r * .045f)); val n = g.moves.size.coerceAtLeast(1); g.moves.forEachIndexed { i, l -> val a = 2 * PI.toFloat() * i / n - PI.toFloat() / 2; val long = when (g.kind(l)) { Kind.BEYOND -> .15f; Kind.HELD -> .10f; Kind.ENOUGH, Kind.COVERED -> .05f; else -> 0f }; if (long > 0) drawLine(if (long > .12f) Color.White else x.glow, Offset(o.x + cos(a) * r * .90f, o.y + sin(a) * r * .90f), Offset(o.x + cos(a) * r * (.90f - long), o.y + sin(a) * r * (.90f - long)), r * .022f) }
    val p = Path(); g.history.forEachIndexed { i, v -> val q = Offset(o.x - r * .5f + r * i / n, o.y + r * .34f - r * .62f * v.toFloat()); if (i == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) }; drawPath(p, Color.White, style = Stroke(r * .035f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
@OptIn(ExperimentalLayoutApi::class) @Composable fun PatchCard(sn: Snap, m: Modifier) { val l = remember(sn) { sn.conquests.map { sn.flight(it) }.filter { it.fate == Fate.LANDED } }; Card("Landings", m) { if (l.isEmpty()) Txt("Your first landing goes here. Its patch is drawn from your own days, so nobody else will have it.", c = th.dim) else FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { l.reversed().forEach { g -> Column(horizontalAlignment = Alignment.CenterHorizontally) { PixelCanvas(Modifier.size(132.dp), 40, true) { flightPatch(g, center, size.minDimension / 2) }; Txt(g.c.plan.label, ty.label, m = Modifier.padding(top = 6.dp)); Txt("${g.wins} held days, ${Fmt.dm(g.c.over ?: sn.today)}", ty.small, th.dim) } } } } }
/** The ship for a card, drawn once per size. */
class CardShip(private val look: ShipLook) { private val had = HashMap<String, ImageBitmap>(); fun of(w: Int, h: Int, turn: Float, lean: Float): ImageBitmap = had.getOrPut("$w.$h.$turn.$lean") { shipShot(ShipView(), look, w, h, turn, .14f, lean, .98f) } }

/** What the ship has passed, with the day, and how far the next thing is. What it is stays a surprise. */
@Composable fun RouteCard(g: Campaign, m: Modifier) { val l = remember(g) { route(g) }; val seen = l.filter { it.day != null }; val next = l.firstOrNull { it.day == null }; if (seen.isEmpty() && next == null) return; var all by remember { mutableStateOf(false) }; val t = th
    Card("What you've passed", m, "${seen.size} of ${l.size}") { @Composable fun stop(dot: Color, full: Boolean, top: String, text: String) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(14.dp)) { Box(Modifier.padding(top = 5.dp).size(10.dp).then(if (full) Modifier.background(dot, CircleShape) else Modifier.border(1.5.dp, dot, CircleShape))); Column { Txt(top, ty.small, t.dim); Txt(text, c = if (full) t.ink else t.dim) } }
        if (next != null) stop(EMBER, false, "in ${way(next.km - g.ground * g.c.goal.km)}", "Something worth looking at"); seen.reversed().let { if (all) it else it.take(5) }.forEach { s -> stop(t.ink, true, "${Fmt.dm(s.day!!)}, ${way(s.km)} from home", s.text) }
        if (seen.size > 5) TextBtn(if (all) "Show less" else "Show all") { all = !all } } }
