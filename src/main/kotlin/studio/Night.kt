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

val SPACE = Color(0xFF0A0D13); val NIGHT_LINE = Color(0xFF262E3A); val NIGHT_DIM = Color(0xFF9AA4B5); val NIGHT_INK = Color(0xFFF2F4F7); val EMBER = Color(0xFFFF6A3D)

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
fun shipShot(v: ShipView, l: ShipLook, w: Int, h: Int, turn: Float, tip: Float = .16f, lean: Float = 0f, zoom: Float = 1f): ImageBitmap = synchronized(v) { pixelPicture(v.draw(w, h, l, turn, tip, lean, zoom), w, h) }
/** The same with one number for each big pixel. */ fun shipPixels(v: ShipView, l: ShipLook, w: Int, h: Int, turn: Float, tip: Float = .16f, lean: Float = 0f, zoom: Float = 1f): ImageBitmap = synchronized(v) { pixelPicture(v.pixels(w, h, l, turn, tip, lean, zoom), w, h) }
/** Turns something by hand. Let go while it moves, and it keeps turning and slows down softly: the harder the flick, the longer. A touch stops it. With less motion it stays where it is put. */
fun Modifier.spin(turn: Animatable<Float, AnimationVector1D>, scope: CoroutineScope, still: Boolean) = pointerInput(still) { awaitEachGesture { val first = awaitFirstDown(); scope.launch { turn.stop() }; val speed = VelocityTracker(); speed.addPosition(first.uptimeMillis, first.position); var far = 0f; var held = true
    while (held) { val c = awaitPointerEvent().changes.firstOrNull { it.id == first.id } ?: return@awaitEachGesture; val d = c.positionChange().x; far += abs(d); held = c.pressed; /* the moment of letting go counts too: whoever waits first lets go of a ship that stands still */ speed.addPosition(c.uptimeMillis, c.position); if (d != 0f) { c.consume(); scope.launch { turn.snapTo(turn.value + d / PER_TURN) } } }
    val v = (speed.calculateVelocity().x / PER_TURN).coerceIn(-18f, 18f); if (!still && far > 3 && abs(v) > .1f) scope.launch { turn.animateDecay(v, exponentialDecay(.35f, .05f)) } } }
/** Pixels for one radian. */ private const val PER_TURN = 170f
/** The ship in three dimensions, in big sharp pixels. Drag it to turn it. */
@Composable fun TurnShip(look: ShipLook, m: Modifier, lean: Float = 0f, zoom: Float = 1f, turn: Animatable<Float, AnimationVector1D> = (th.motion <= 0).let { calm -> remember { Animatable(if (calm) -1.05f else -1.7f) } }) { val still = th.motion <= 0; val scope = rememberCoroutineScope(); LaunchedEffect(Unit) { if (!still) turn.animateTo(-1.05f, tween(2400, easing = FastOutSlowInEasing)) }; val view = remember { ShipView() }; var img by remember { mutableStateOf<ImageBitmap?>(null) }; var box by remember { mutableStateOf(IntSize.Zero) }; val g = max(1, ShipView.grain(box.height))
    LaunchedEffect(look, box, lean, zoom) { if (box.width < 8 || box.height < 8) return@LaunchedEffect; snapshotFlow { turn.value }.conflate().collect { x -> img = withContext(Dispatchers.Default) { shipPixels(view, look, (box.width + g - 1) / g, (box.height + g - 1) / g, x, lean = lean, zoom = zoom) } } }
    val say = Speech.say("Your ship. Drag it to turn it"); Canvas(m.semantics { contentDescription = say }.onSizeChanged { box = it }.spin(turn, scope, still)) { img?.let { drawImage(it, dstSize = IntSize(it.width * g, it.height * g), filterQuality = FilterQuality.None) } } }

/** The way as one thin line: what is behind you, the days on which something was finished, and where you are. */
@Composable fun CourseLine(g: Campaign, m: Modifier = Modifier) { val k by animateFloatAsState(g.ground.toFloat(), tween((1300 * th.motion).toInt())); val marks = remember(g) { g.tree.filter { it.stand == Stand.DONE && it.end != null && !it.skipped }.map { x -> g.history.getOrElse(x.end!! - g.c.start) { 0.0 }.toFloat() } }; val say = Speech.say("${Fmt.pct(g.ground)} ${g.c.goal.way}")
    Canvas(m.fillMaxWidth().height(24.dp).semantics { contentDescription = say }) { val y = size.height / 2; val x = size.width * k; val u = density; drawLine(NIGHT_LINE, Offset(0f, y), Offset(size.width, y), 1.5f * u); for (i in 0..40) drawLine(NIGHT_LINE, Offset(size.width * i / 40f, y - (if (i % 10 == 0) 7f else if (i % 5 == 0) 5f else 2.6f) * u), Offset(size.width * i / 40f, y), u); drawLine(NIGHT_INK, Offset(0f, y), Offset(x, y), 2.4f * u, StrokeCap.Round); marks.forEach { if (it <= k + .001) drawCircle(NIGHT_INK, 3.4f * u, Offset(size.width * it, y)) }; drawPath(Path().apply { moveTo(x + 8 * u, y); lineTo(x - 6 * u, y - 6.5f * u); lineTo(x - 2.5f * u, y); lineTo(x - 6 * u, y + 6.5f * u); close() }, EMBER) } }

/** Pressed and held for a second: the day is held when it lets go. Enter and a screen reader need one press. */
@Composable fun BurnBtn(s: String, m: Modifier = Modifier, done: () -> Unit) { var down by remember { mutableStateOf(false) }; var up by remember { mutableStateOf(false) }; val k = remember { Animatable(0f) }; val go by rememberUpdatedState(done); val full = k.value >= .999f
    LaunchedEffect(down) { if (down) { up = false; val from = sqrt(k.value); val t0 = System.nanoTime(); while (k.value < 1f) { val q = ((System.nanoTime() - t0) / 9e8f + from).coerceAtMost(1f); k.snapTo(q * q); delay(12) } } else if (up && k.value >= .999f) { go(); k.snapTo(0f) } else k.animateTo(0f, tween(200)) }
    Box(m.height(58.dp).clip(PILL).background(Color(0xFF161D27)).drawBehind { drawRect(EMBER, size = Size(size.width * k.value, size.height)) }.border(1.5.dp, EMBER, PILL).pointerInput(Unit) { awaitEachGesture { awaitFirstDown(); down = true; up = waitForUpOrCancellation() != null; down = false } }.semantics(true) { role = Role.Button; onClick { go(); true } }.focusable().onKeyEvent { if ((it.key == Key.Enter || it.key == Key.NumPadEnter) && it.type == KeyEventType.KeyDown) { go(); true } else false }, Alignment.Center) { Txt(if (full) "Let go" else s, ty.title, if (k.value > .5f) SPACE else NIGHT_INK, Modifier.padding(horizontal = 28.dp), 1) } }

// ---------- Today ----------
/** Where the flight stands and what today asks for. It is the first thing on the page. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun FlightWindow(st: Store, desk: Desk, sn: Snap) { val g = remember(sn) { sn.campaign() }; val look = shipLook(sn); val hours = remember(sn) { Hours(sn) }; val luna = remember(st.today) { lunaAt(System.currentTimeMillis()) }; val wide = LocalRoom.current >= 980; val part = (g?.ground ?: 0.0).toFloat(); val far = g?.c?.goal ?: Goal.ORBIT; val said = remember(sn) { tsarSays(sn, java.time.LocalTime.now().hour, System.currentTimeMillis()) }; var note by remember(st.today) { mutableStateOf(0) }
    Box(Modifier.fillMaxWidth().ledge().clip(corner()).background(Color(0xFF07090D)).border(1.dp, NIGHT_LINE, corner())) { Canvas(Modifier.matchParentSize()) { nightStars(System.currentTimeMillis()); val w = size.width; val h = size.height; val u = density; when { g == null || far == Goal.ORBIT -> { val r = max(w * .5f, 420 * u); earth(Offset(w * (if (wide) .80f else .6f), h + r * .72f), r, 0f); if (g != null) station(Offset(w * .90f, h * .22f), (26 + 40 * part) * u, 0f) else moonTonight(Offset(w * .93f, h * .2f), 18 * u, luna) }; far == Goal.MARS -> mars(Offset(w * (if (wide) .88f else .82f), h * .30f), (20 + 110 * part) * u); else -> moonTonight(Offset(w * (if (wide) .87f else .80f), h * .34f), (34 + 120 * part) * u, luna) } }
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp), Arrangement.spacedBy(26.dp)) { if (wide) TurnShip(look, Modifier.width(210.dp).height(400.dp), lean = .30f)
            Column(Modifier.weight(1f), Arrangement.spacedBy(12.dp)) { Column { Txt(g?.c?.name ?: "Free orbit", ty.head, NIGHT_INK, max = 1, raw = g != null); Txt(if (g != null) "${g.c.plan.label}, day ${g.day} of ${g.c.days}" else if (hours.laps == 0) "Your first lap starts with your first day" else "${hours.laps} laps around the Earth", ty.small, NIGHT_DIM) }
                Row(horizontalArrangement = Arrangement.spacedBy(30.dp), verticalAlignment = Alignment.Bottom) { val big = ty.big.copy(fontSize = ty.big.fontSize * 1.9f, lineHeight = ty.big.lineHeight * 1.7f); @Composable fun fact(a: String, b: String, s: TextStyle = ty.big) = Column { Txt(a, s, NIGHT_INK, max = 1); Txt(b, ty.small, NIGHT_DIM, max = 1) }
                    if (g != null) { val left = g.c.goal.km * (1 - g.ground); if (g.arrived) Txt("You can land", big, NIGHT_INK) else fact(if (left >= 1e6) Fmt.n1(left / 1e6) else Fmt.n0(left), if (far == Goal.MOON) "km to the Moon" else if (far == Goal.MARS) "million km to Mars" else "km to the station", big); if (g.aloft > 0) fact("${g.aloft}", if (g.aloft == 1) "day in the air" else "days in the air"); if (g.store > 0) fact("${g.store}", if (g.store == 1) "day in reserve" else "days in reserve") } else fact(Fmt.n0(hours.total.toDouble()), "flight hours", big) }
                if (g != null && !g.due) CourseLine(g, Modifier.widthIn(max = 760.dp))
                said.getOrNull(note % max(1, min(12, said.size)))?.let { s -> if (desk.roam != Roam.OFF) Row(Modifier.press("The next note") { note++ }.padding(vertical = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { PetArt("suit:${s.pose}", 2.4.dp, tint = true, pet = TSAR); Txt(s.text, c = NIGHT_INK, m = Modifier.widthIn(max = 560.dp), raw = false) } }
                if (g != null) FlightToday(st, desk, g, Modifier.widthIn(max = 760.dp)) else FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) { MainBtn("Choose a mission", Icons.Rounded.RocketLaunch) { desk.page = Page.MOONSHOT } } } } } }
/** The focus of the day in short: what it is, when it counts, and the button. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun FlightToday(st: Store, desk: Desk, g: Campaign, m: Modifier) { val q = g.goal; Column(m.background(SPACE.copy(alpha = .86f), corner()).border(1.dp, NIGHT_LINE, corner()).padding(18.dp, 15.dp), Arrangement.spacedBy(10.dp)) {
    if (g.due || g.arrived) { Txt(if (g.arrived) "You reached the ending." else "The flight is over", ty.title, NIGHT_INK); MainBtn(if (g.arrived) "Land" else "End the flight", Icons.Rounded.FlightLand) { land(st, desk, g) }; return@Column }
    if (q == null || g.signal != null) { Txt(g.signal?.signal?.title ?: "What comes next is up to you", ty.title, NIGHT_INK); TextBtn("Open Moonshot", Icons.Rounded.RocketLaunch) { desk.page = Page.MOONSHOT }; return@Column }
    val i = g.by.getValue(q.id); val b = g.bar(q.id); val on = g.now?.held == true; val small = g.now?.what == "small"; Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (on) "Held today" else if (small) "Enough for today" else "Day ${i.n + 1} of ${i.len}", ty.small, if (on) Color(0xFF4CC38A) else EMBER, Modifier.weight(1f)); Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { repeat(min(i.len, 14)) { n -> Box(Modifier.size(16.dp, 4.dp).background(if (n < i.n) EMBER else Color.White.copy(alpha = .16f), PILL)) } } }
    Box(Modifier.press("Open Moonshot") { desk.page = Page.MOONSHOT }) { Column { Txt(q.title, ty.head, NIGHT_INK); Txt(g.aimText()?.takeIf { !g.c.strict } ?: q.text(g.c.grade), ty.title.copy(fontWeight = ty.body.fontWeight), NIGHT_INK.copy(alpha = .92f)) } }
    if (on) { g.nextText()?.let { Column { Txt("For tomorrow", ty.small, NIGHT_DIM); Txt(it, c = NIGHT_INK) } }; TextBtn("Take it back", Icons.Rounded.Undo) { hold(st, desk, g) } } else FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) { BurnBtn("Press and hold") { hold(st, desk, g) }
        if (b != null && !small && g.smallLeft > 0 && !g.c.strict) Column(Modifier.widthIn(max = 380.dp).border(1.dp, NIGHT_LINE, corner()).press("Enough today") { st.edit { it.small(g.c.id, q.id, st.today) } }.padding(16.dp, 8.dp)) { Txt("Hard day? This is enough", ty.small, NIGHT_DIM); Txt(b.enough, ty.label, NIGHT_INK) } }
    if (g.fronts.isNotEmpty()) Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(22.dp)) { val k = g.today - g.c.start; g.fronts.take(4).forEach { f -> val v = f.days.getOrElse(k) { NA }; val ok = if (f.stat == S.MOOD) v.ok else g.hit(f, k) == true; Column { Txt(f.label, ty.small, NIGHT_DIM, max = 1); Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) { Box(Modifier.size(7.dp).background(if (!v.ok) NIGHT_LINE else if (ok) Color(0xFF4CC38A) else EMBER, CircleShape)); Txt(if (!v.ok) "–" else if (f.share) (if (v >= .999) "Done" else "Not yet") else f.say(v), ty.title, NIGHT_INK, max = 1) }; Txt(if (f.stat == S.MOOD) "usual ${f.say(f.base)}" else if (f.share) "tick it" else "${if (f.up) "from" else "up to"} ${f.say(g.line(f, k))}", ty.small, NIGHT_DIM, max = 1) } } } } }

// ---------- the career ----------
/** Who you are, as a ship. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun ShipHero(sn: Snap, look: Look, buttons: @Composable () -> Unit) { val h = remember(sn) { Hours(sn) }; val ship = shipLook(sn); val wide = LocalRoom.current >= 760
    Box(Modifier.fillMaxWidth().ledge().clip(corner()).background(Color(0xFF07090D)).border(1.dp, NIGHT_LINE, corner())) { Canvas(Modifier.matchParentSize()) { nightStars(System.currentTimeMillis()) }
        Row(Modifier.fillMaxWidth().padding(28.dp, 18.dp), Arrangement.spacedBy(34.dp), Alignment.CenterVertically) { TurnShip(ship, Modifier.width(if (wide) 260.dp else 150.dp).height(470.dp), lean = .06f)
            Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) { Txt(h.rank.label, ty.title, EMBER); Txt(sn.data.name.ifBlank { "Your name" }, ty.big.copy(fontSize = ty.big.fontSize * 1.6f, lineHeight = ty.big.lineHeight * 1.5f), NIGHT_INK, max = 1, raw = sn.data.name.isNotBlank()); if (Rank.entries.none { it.label == look.says }) Txt(look.says, c = NIGHT_DIM, max = 1); if (sn.data.motto.isNotEmpty()) Txt(sn.data.motto, c = NIGHT_INK, max = 2, raw = true)
                Spacer(Modifier.height(10.dp)); Txt(Fmt.n0(h.total.toDouble()), ty.big.copy(fontSize = ty.big.fontSize * 2.4f, lineHeight = ty.big.lineHeight * 2.1f), NIGHT_INK, max = 1); Txt("flight hours", c = NIGHT_DIM); Spacer(Modifier.height(10.dp)); Txt("${h.hull.label} hull", ty.title, NIGHT_INK); h.next?.let { n -> val k by animateFloatAsState(h.part.toFloat(), tween((1200 * th.motion).toInt())); Canvas(Modifier.padding(vertical = 6.dp).widthIn(max = 460.dp).fillMaxWidth().height(5.dp)) { val r = CornerRadius(size.height / 2); drawRoundRect(NIGHT_LINE, cornerRadius = r); drawRoundRect(EMBER, size = Size(max(size.height, size.width * k), size.height), cornerRadius = r) }; Txt("${n.label} in ${Fmt.n0(h.left.toDouble())} hours" + (h.eta?.let { if (it == 1) ", maybe tomorrow" else ", about $it days" } ?: ""), ty.small, NIGHT_DIM) }
                FlowRow(Modifier.padding(top = 14.dp), Arrangement.spacedBy(30.dp), Arrangement.spacedBy(8.dp)) { look.stats.forEach { (k, v) -> fact(k)?.let { f -> Column { Txt(f.say(v), ty.big, NIGHT_INK, max = 1, raw = true); Txt(f.label, ty.small, NIGHT_DIM, max = 1) } } } }; buttons() } } } }
private val HULLS = java.util.concurrent.ConcurrentHashMap<Int, ImageBitmap>()
@Composable private fun HullPic(i: Int, m: Modifier, dim: Boolean) { val b by produceState(HULLS[i], i) { if (value == null) value = withContext(Dispatchers.Default) { HULLS.getOrPut(i) { shipPixels(ShipView(), ShipLook(i, min(10, 1 + i / 2)), 70, 78, -1.05f, .16f) } } }; Canvas(m) { b?.let { val k = min(size.width / it.width, size.height / it.height); drawImage(it, dstOffset = IntOffset(((size.width - it.width * k) / 2).toInt(), ((size.height - it.height * k) / 2).toInt()), dstSize = IntSize((it.width * k).toInt(), (it.height * k).toInt()), alpha = if (dim) .3f else 1f, filterQuality = FilterQuality.None) } } }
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
