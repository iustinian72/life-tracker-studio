package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.delay
import kotlin.math.*

/** Everything that is there for the eye alone. Each can be switched off, and "Movement: off" in a theme stops them all. */
enum class Fx(val label: String, val note: String, val icon: ImageVector, /** At the first start. */ val first: Boolean) {
    GLOW("Light under the pointer", "Cards glow softly where the mouse is", Icons.Rounded.Highlight, true), SPARK("Sparks on a click", "A few, in the colours of the theme", Icons.Rounded.AutoAwesome, true), SKY("Living background", "The lights behind everything drift. Only in themes that have lights", Icons.Rounded.Waves, true), FOCUS("A frame that fills while you focus", "Runs around the window and closes when the round is over", Icons.Rounded.CropFree, true),
    PARTY("Fireworks for achievements", "The rarer, the bigger", Icons.Rounded.Celebration, true), FLIGHT("Dust and stars around your pet", "When it flies, bounces and lands", Icons.Rounded.Pets, true), SEASON("Weather of the season", "Snow in winter, petals in spring, fireflies in summer, leaves in autumn", Icons.Rounded.AcUnit, false), TILT("Cards that lean", "They tip a little towards the mouse", Icons.Rounded.ViewInAr, false), TRAIL("Stardust behind the pointer", "For people who still miss the nineties", Icons.Rounded.Gesture, false),
    LIVING("Moving scene on your profile", "Ribbons of light in the colours of your level", Icons.Rounded.Landscape, true), ORBIT("Skills that circle your picture", "One small planet for each category, the bigger the higher its level", Icons.Rounded.Public, true), LOGGED("Sparks when you log", "A small burst for every new value of today", Icons.Rounded.Bolt, true), GLIDE("Pages glide in", "A page rises into place when you open it", Icons.Rounded.SwipeUp, true), SHEEN("Light across buttons", "A stripe that crosses the bright ones now and then", Icons.Rounded.Flare, true),
    RIPPLE("Rings on a click", "Like a drop on water", Icons.Rounded.WaterDrop, false), DAYLIGHT("Light of the hour", "Gold in the morning, red in the evening, blue at night", Icons.Rounded.WbTwilight, false), GRID("A grid that wakes up", "Small dots behind everything that light up near the mouse", Icons.Rounded.Grain, false), COMET("Stars and comets", "A night sky behind the cards. Only in dark themes", Icons.Rounded.NightsStay, false), TIDE("The tide of your score", "Waves at the bottom that stand as high as your Life Score", Icons.Rounded.Tsunami, false);
    companion object { val USUAL = entries.filter { it.first }.toSet(); fun read(s: String?): Set<Fx> = if (s == null) USUAL else s.split(",").mapNotNull { n -> entries.firstOrNull { it.name == n } }.toSet() } }
val LocalFx = compositionLocalOf { emptySet<Fx>() }
/** Play that a serious theme leaves out, until somebody chooses effects themselves. */
val PLAYFUL = setOf(Fx.SPARK, Fx.SHEEN, Fx.TRAIL, Fx.SEASON, Fx.FLIGHT, Fx.TILT, Fx.RIPPLE, Fx.LOGGED, Fx.TIDE, Fx.COMET, Fx.SKY)
val LocalFxOwn = compositionLocalOf { false }
@Composable fun fx(x: Fx) = th.motion > 0 && x in LocalFx.current && (!th.stern || LocalFxOwn.current || x !in PLAYFUL)

// ---------- small things that fly ----------
class Mote(var x: Float, var y: Float, var vx: Float, var vy: Float, val life: Float, val c: Color, val size: Float, val kind: Int, val pull: Float = 0f) { var t = 0f; var turn = x % 6.28f }
/** What flies over the window right now. It costs nothing while it is empty. */
class Motes { val l = ArrayList<Mote>(); var busy by mutableStateOf(false); var beat by mutableStateOf(0); private val r = java.util.Random(); private var last = Offset.Zero
    private fun rnd(a: Float, b: Float) = a + r.nextFloat() * (b - a)
    fun burst(o: Offset, cs: List<Color>, d: Float, n: Int = 9, speed: Float = 150f) { if (l.size > 600) return; repeat(n) { val a = rnd(0f, 6.283f); val v = rnd(.35f, 1f) * speed * d; l += Mote(o.x, o.y, cos(a) * v, sin(a) * v, rnd(.35f, .75f), cs[r.nextInt(cs.size)], rnd(1.4f, 3f) * d, 0, 260 * d) }; busy = true }
    fun trail(o: Offset, c: Color, d: Float) { if ((o - last).getDistance() < 13 * d || l.size > 300) return; last = o; l += Mote(o.x + rnd(-3f, 3f) * d, o.y + rnd(-3f, 3f) * d, rnd(-14f, 14f) * d, rnd(4f, 26f) * d, rnd(.5f, 1f), c, rnd(1f, 2.6f) * d, 1); busy = true }
    /** A ring that grows and fades. */ fun ring(o: Offset, c: Color, d: Float) { if (l.size > 600) return; l += Mote(o.x, o.y, 0f, 0f, .6f, c, 46 * d, 3); busy = true }
    /** A shell of fireworks. */ fun shell(o: Offset, c: Color, d: Float, n: Int, speed: Float) { repeat(n) { i -> val a = i * 6.283f / n; val v = (if (i % 2 == 0) 1f else .62f) * speed * d; l += Mote(o.x, o.y, cos(a) * v, sin(a) * v, rnd(1f, 1.5f), if (i % 3 == 0) Color.White else c, rnd(1.8f, 3.2f) * d, 2, 130 * d) }; busy = true }
    fun step(dt: Float) { val i = l.iterator(); while (i.hasNext()) { val m = i.next(); m.t += dt; if (m.t >= m.life) { i.remove(); continue }; m.vy += m.pull * dt; val k = 1 - (if (m.kind == 2) 1.7f else 1.2f) * dt; m.vx *= k; m.vy *= k; m.x += m.vx * dt; m.y += m.vy * dt }; if (l.isEmpty()) busy = false; beat++ } }
/** Over the pages, without taking the mouse. */
@Composable fun FxLayer(desk: Desk) { val m = desk.motes; LaunchedEffect(m.busy) { var last = 0L; while (m.busy) withFrameNanos { n -> val dt = if (last == 0L) .016f else ((n - last) / 1e9f).coerceIn(.001f, .05f); last = n; m.step(dt) } }
    if (m.busy) Canvas(Modifier.fillMaxSize()) { m.beat; for (x in m.l) { val a = (1 - x.t / x.life).let { it * it.coerceAtMost(1f) }; val o = Offset(x.x, x.y); if (x.kind == 2) drawLine(x.c.copy(alpha = a), o, Offset(x.x - x.vx * .045f, x.y - x.vy * .045f), x.size, StrokeCap.Round) else if (x.kind == 3) (x.t / x.life).let { k -> drawCircle(x.c.copy(alpha = .7f * (1 - k)), x.size * (1 - (1 - k) * (1 - k)), o, style = Stroke((3.4f * (1 - k) + .5f) * density)) } else if (x.kind == 1) star(o, x.size * (1.1f + a), x.c.copy(alpha = a * .9f)) else drawCircle(x.c.copy(alpha = a), x.size * (.5f + a * .5f), o) } }
    if (desk.focus.on && desk.focus.phase == Phase.WORK && fx(Fx.FOCUS)) FocusFrame(desk.focus) }
fun DrawScope.star(o: Offset, r: Float, c: Color) { val p = Path(); for (i in 0..7) { val a = i * .7854f - 1.5708f; val q = if (i % 2 == 0) r * 1.7f else r * .5f; val x = o.x + cos(a) * q; val y = o.y + sin(a) * q; if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; p.close(); drawPath(p, c) }
@Composable private fun FocusFrame(f: Focus) { val t = th; val k by animateFloatAsState(if (f.total == 0) 0f else 1 - f.left / (f.total * 60f), tween(900, easing = LinearEasing)); Canvas(Modifier.fillMaxSize().padding(2.dp)) { val whole = Path().apply { val r = 12 * density; moveTo(size.width / 2, 0f); lineTo(size.width - r, 0f); quadraticTo(size.width, 0f, size.width, r); lineTo(size.width, size.height - r); quadraticTo(size.width, size.height, size.width - r, size.height); lineTo(r, size.height); quadraticTo(0f, size.height, 0f, size.height - r); lineTo(0f, r); quadraticTo(0f, 0f, r, 0f); close() }
        val pm = PathMeasure().apply { setPath(whole, false) }; val part = Path(); pm.getSegment(0f, pm.length * k, part, true); val b = Brush.linearGradient(listOf(t.accent, t.accent2), Offset.Zero, Offset(size.width, size.height)); drawPath(part, b, .22f, Stroke(11 * density, cap = StrokeCap.Round)); drawPath(part, b, if (f.paused) .4f else 1f, Stroke(3.4f * density, cap = StrokeCap.Round)) } }
/** Shells over the page, more of them for rarer things. */
@Composable fun Fireworks(desk: Desk, n: Int, rare: Int) { val t = th; val on = fx(Fx.PARTY); val d = androidx.compose.ui.platform.LocalDensity.current.density; LaunchedEffect(n) { if (n > 0 && on) { val r = java.util.Random(n * 7L); val cs = listOf(t.accent, t.accent2) + t.cats; repeat(2 + rare * 2) { desk.motes.shell(Offset((.15f + .7f * r.nextFloat()) * desk.space * d, (90 + 260 * r.nextFloat()) * d), cs[r.nextInt(cs.size)], d, 26 + rare * 6, 300f + rare * 40); delay(230L + r.nextInt(260)) } } } }

// ---------- cards that notice the mouse ----------
/** Light and lean for a card. Without the effects this adds nothing. */
@Composable fun Modifier.lit(): Modifier { val glow = fx(Fx.GLOW); val tilt = fx(Fx.TILT); if (!glow && !tilt) return this; val t = th; var at by remember { mutableStateOf<Offset?>(null) }; var held by remember { mutableStateOf(Offset.Zero) }; val k = animateFloatAsState(if (at != null) 1f else 0f, tween(260)); val shape = corner()
    val lean = if (tilt) Modifier.graphicsLayer { val a = held; if (size.width > 1 && size.height > 1) { val big = max(size.width, size.height) / density; val q = k.value * (900f / big.coerceAtLeast(300f)).coerceAtMost(3f); rotationY = (a.x / size.width - .5f) * 2 * q; rotationX = -(a.y / size.height - .5f) * 2 * q; cameraDistance = 18 * density } } else Modifier
    return then(lean).pointerInput(Unit) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(PointerEventPass.Initial); when (e.type) { PointerEventType.Exit -> at = null; PointerEventType.Move, PointerEventType.Enter -> e.changes.firstOrNull()?.position?.let { at = it; held = it } } } } }
        .then(if (glow) Modifier.drawWithContent { drawContent(); val q = k.value; if (q > .01f) { val o = shape.createOutline(size, layoutDirection, this); val r = 210.dp.toPx(); drawOutline(o, Brush.radialGradient(listOf(lerp(t.accent, Color.White, .25f).copy(alpha = (if (t.dark) .13f else .10f) * q), Color.Transparent), held, r)); drawOutline(o, Brush.radialGradient(listOf(t.accent.copy(alpha = .85f * q), Color.Transparent), held, r * .8f), style = Stroke(1.5.dp.toPx())) } } else Modifier) }

// ---------- weather ----------
/** What falls: 0 snow, 1 petals, 2 fireflies, 3 leaves. */ fun weatherOf(day: Int) = (day.date().monthValue % 12) / 3
/** Behind the cards. It rests when another window is in front or nobody has moved for a minute. */
@Composable fun Weather(desk: Desk, day: Int) { if (!fx(Fx.SEASON)) return; val t = th; val kind = weatherOf(day); val front = inFront; var clock by remember { mutableStateOf(0f) }; val l = remember(kind) { val r = java.util.Random(11L + kind); List(if (kind == 2) 34 else 58) { floatArrayOf(r.nextFloat(), r.nextFloat(), .35f + .65f * r.nextFloat(), r.nextFloat() * 6.28f) } }
    LaunchedEffect(front) { var last = 0L; while (front) { if (System.nanoTime() - desk.used < 60_000_000_000) withFrameNanos { n -> if (last != 0L) clock += ((n - last) / 1e9f).coerceAtMost(.1f); last = n } else last = 0L; delay(38) } }
    val c = when (kind) { 0 -> if (t.dark) Color.White else lerp(t.accent, Color.White, .35f); 1 -> Color(0xFFFF9EC4); 2 -> Color(0xFFFFE27A).let { if (t.dark) it else Color(0xFFD99A00) }; else -> Color(0xFFE08A3C) }
    Canvas(Modifier.fillMaxSize()) { val s = clock; val u = density; l.forEach { (x0, y0, z, p) -> if (kind == 2) { val x = (x0 + .03f * sin(s * .5f * z + p)) * size.width; val y = (y0 + .05f * cos(s * .37f * z + p * 2)) * size.height; val a = (.5f + .5f * sin(s * 1.7f * z + p)).pow(3); drawCircle(Brush.radialGradient(listOf(c.copy(alpha = .5f * a), Color.Transparent), Offset(x, y), 11 * u * z), 11 * u * z, Offset(x, y)); drawCircle(c.copy(alpha = a), 1.7f * u * z, Offset(x, y)) } else {
                val fall = (if (kind == 0) .035f else .045f) * z; val y = ((y0 + s * fall) % 1.06f - .03f) * size.height; val x = ((x0 + .025f * sin(s * .8f * z + p) + (if (kind == 3) s * .008f else 0f)) % 1f) * size.width; if (kind == 0) drawCircle(c.copy(alpha = .22f + .4f * z * z), 2.7f * u * z, Offset(x, y)) else rotate((s * 50 * z + p * 57) % 360, Offset(x, y)) { drawOval(c.copy(alpha = .3f + .35f * z), Offset(x - 5 * u * z, y - 2.6f * u * z), Size(10 * u * z, 5.2f * u * z)); if (kind == 3) drawLine(c.copy(alpha = .7f), Offset(x - 6 * u * z, y), Offset(x + 7 * u * z, y), u * .8f) } } } } }

/** Under Settings: all of them, each with its switch. */
@Composable fun FxPage(st: Store, desk: Desk) { val t = th; val still = t.motion <= 0; val s = rememberScrollState(); Box(Modifier.fillMaxSize()) { Column(Modifier.fillMaxSize().verticalScroll(s).padding(start = 20.dp, end = 26.dp, bottom = 24.dp), Arrangement.spacedBy(14.dp)) {
        Card("Effects", Modifier.fillMaxWidth(), if (still) "This theme has movement switched off, so nothing here can be seen. Change it under Look, Background and shape." else if (t.stern && !st.fxOwn) "The theme Lock in leaves the playful ones out until you choose for yourself." else "Only for the eye. Nothing here changes what the app can do.", { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { TextBtn("All on") { st.fx(Fx.entries.toSet()) }; TextBtn("All off") { st.fx(emptySet()) }; TextBtn("As at the start") { st.fx(Fx.USUAL) } } }) { Txt(if (st.fx.size == 0) "All effects are off." else "${st.fx.size} of ${Fx.entries.size} are on.", ty.label) }
        val per = if (LocalRoom.current >= 1150) 3 else if (LocalRoom.current >= 760) 2 else 1; Fx.entries.chunked(per).forEach { r -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(14.dp)) { r.forEach { x -> val on = x in st.fx; Row(Modifier.weight(1f).fillMaxHeight().lit().pane().then(if (on) Modifier.border(1.5.dp, t.accent, corner()) else Modifier).press("${x.label}: ${if (on) "on" else "off"}") { st.fx(if (on) st.fx - x else st.fx + x); if (!on && x == Fx.PARTY) desk.party++ }.padding(18.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Box(Modifier.size(44.dp).background(if (on) t.shine else SolidColor(t.sunk), PILL), Alignment.Center) { Ico(x.icon, if (on) t.onShine else t.dim, 22.dp) }; Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { Txt(x.label, ty.title); Txt(x.note, ty.small, t.dim) }; Tickbox(on) } }; repeat(per - r.size) { Spacer(Modifier.weight(1f)) } } } }
        VerticalScrollbar(rememberScrollbarAdapter(s), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar()) } }
