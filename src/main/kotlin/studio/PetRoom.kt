package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.delay
import java.time.LocalTime
import kotlin.math.*

// ---------- his picture ----------
/** A frame as a tiny picture, one pixel for each letter, with a thin edge so he stands out: dark grey on dark themes, light grey on light ones. */
private object Coat { private val kept = HashMap<Triple<String, String, Boolean>, ImageBitmap>()
    fun of(pet: Pet, pose: String, dark: Boolean): ImageBitmap = kept.getOrPut(Triple(pet.key, pose, dark)) { val g = pet.pose(pose); val w = Pet.W + 2; val h = Pet.H + 1; val im = ImageBitmap(w, h); val c = androidx.compose.ui.graphics.Canvas(im); val p = Paint().apply { isAntiAlias = false }; fun at(x: Int, y: Int) = g.getOrNull(y)?.getOrNull(x) ?: '.'
        for (y in -1 until Pet.H) for (x in -1..Pet.W) { var k = at(x, y); if (k == '.') { val near = listOf(at(x - 1, y), at(x + 1, y), at(x, y - 1), at(x, y + 1)); k = if (dark && '#' in near) 'd' else if (!dark && ('o' in near || 'l' in near)) 'l' else '.' }; val v = pet.colors[k] ?: continue; p.color = Color(v); c.drawRect(Rect(x + 1f, y + 1f, x + 2f, y + 2f), p) }; im } }
/** Draws him with his feet on the lower edge. [face]: 1 looks to the right, -1 to the left. */
fun DrawScope.pet(pet: Pet, pose: String, dark: Boolean, face: Int = 1) { val im = Coat.of(pet, pose, dark); scale(face.toFloat(), 1f) { drawImage(im, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.None) } }
/** Him, standing still or breathing. [px] is the size of one of his pixels. */
/** The one you chose. */ val LocalPet = compositionLocalOf { TSAR }
@Composable fun PetArt(pose: String, px: Dp, m: Modifier = Modifier, face: Int = 1, tint: Boolean = th.dark, pet: Pet = LocalPet.current) = Canvas(m.size(px * (Pet.W + 2), px * (Pet.H + 1)).semantics { contentDescription = pet.name }) { pet(pet, pose, tint, face) }
/** Blinks and wags now and then, for places where he only sits. */
@Composable fun sitting(happy: Boolean = false): String { var k by remember { mutableStateOf(0) }; val still = th.motion <= 0; LaunchedEffect(still) { while (!still) { delay(2600L + (k * 37 % 5) * 500); k++; delay(150); k++ } }; return if (happy) (if (k % 2 == 1) "sit" else "sithappy") else if (k % 2 == 1) "sitblink" else "sit" }

// ---------- where he can stand ----------
/** The upper edges of the cards on screen. He likes to sit on them. */
object Ledges { val on = HashMap<Any, Rect>() }
@Composable fun Modifier.ledge(): Modifier { val key = remember { Any() }; DisposableEffect(key) { onDispose { Ledges.on.remove(key) } }; return onGloballyPositioned { c -> val seen = c.boundsInRoot(); val top = c.positionInRoot().y; if (seen.height > 60 && seen.top <= top + 1) Ledges.on[key] = Rect(seen.left, top, seen.right, seen.bottom) else Ledges.on.remove(key) } }

// ---------- his life ----------
enum class Roam(val label: String) { FREE("Walks around"), BED("Stays in his corner"), OFF("Not here") }
class Pup(private val say0: () -> List<Bark>, private val whose: () -> Pet, private val place: () -> String, /** What he can stand on, apart from the floor. */ private val edges: () -> Map<Any, Rect> = { Ledges.on }) { private enum class Do { SIT, WALK, TRICK, SLEEP, STAND, WAG, JUMP, FALL, HELD, CHASE, BRING }
    private var trick: Trick? = null; private val voice get() = whose().voice; private val seen = HashSet<String>()
    /** A word about the page you just opened, the first time in a while. */ fun arrive() { val k = place(); if (act == Do.SLEEP || words != null || !seen.add(k) || act in listOf(Do.HELD, Do.CHASE, Do.BRING, Do.FALL)) return; voice.pages[k]?.let { l -> val q = quiet; speak(Bark(l[r.nextInt(l.size)])); hush = 4.5f; quiet = q } }
    /** Shows one of its tricks. */ fun perform(name: String? = null) { val l = whose().tricks; val x = l.firstOrNull { it.name == name } ?: l[r.nextInt(l.size)]; trick = x; begin(Do.TRICK, x.poses.size * x.ms * x.times / 1000f); if (x.say.isNotEmpty() && words == null && (name != null || r.nextInt(2) == 0)) { words = Bark(x.say[r.nextInt(x.say.size)]); hush = 4.5f } }
    var x by mutableStateOf(-1f); var y by mutableStateOf(0f); var face by mutableStateOf(1); var pose by mutableStateOf("sit"); var words by mutableStateOf<Bark?>(null); var love by mutableStateOf(0L); var ball by mutableStateOf<Offset?>(null); var hover = false
    private var act = Do.SIT; private var left = 1.5f; private var to = 0f; private var ledge: Any? = null; private var vy = 0f; private var clock = 0f; private var from = Offset.Zero; private var goal = Offset.Zero; private var arc = 0f; private var bv = Offset.Zero; private var quiet = 40f; private var hush = 0f; private var next = 0; private val r = java.util.Random(); private var after: Do? = null
    /** Pixels of the screen for one of his. */ var u = 2f; val w get() = (Pet.W + 2) * u; val h get() = (Pet.H + 1) * u; val asleep get() = act == Do.SLEEP; val moving get() = act in listOf(Do.WALK, Do.JUMP, Do.FALL, Do.CHASE, Do.BRING) || ball != null
    private fun begin(a: Do, s: Float) { act = a; left = s; clock = 0f }
    private fun rnd(a: Float, b: Float) = a + r.nextFloat() * (b - a)
    fun speak(b: Bark?) { words = b; hush = if (b == null) 0f else 6f + (b.text.length + b.title.length + b.more.length) * .062f; quiet = rnd(70f, 150f); if (b != null && act in listOf(Do.WALK, Do.TRICK, Do.SLEEP)) begin(Do.SIT, hush + 1) }
    fun tell() { val l = say0(); if (l.isNotEmpty()) speak(l[next++ % l.size]) }
    fun click() { if (act == Do.SLEEP) { begin(Do.STAND, 2f); speak(Bark(voice.woken.random())) } else if (words != null) tell() else { begin(Do.SIT, 3f); tell() } }
    fun pet() { love = System.nanoTime(); if (act !in listOf(Do.HELD, Do.CHASE, Do.BRING, Do.FALL, Do.JUMP)) begin(if (pose.startsWith("sit") || act == Do.SIT) Do.SIT else Do.WAG, 3.5f); happy = 3.5f; if (words == null && r.nextInt(3) == 0) speak(Bark(voice.petted.random())) }
    private var happy = 0f
    fun joy() { happy = 2.5f; if (act !in listOf(Do.JUMP, Do.FALL, Do.HELD, Do.CHASE, Do.BRING)) { from = Offset(x, y); goal = from; arc = 34f * u / 2; begin(Do.JUMP, .45f); after = Do.WAG } }
    fun lift() { begin(Do.HELD, 1e9f); ledge = null; words = null; if (r.nextInt(2) == 0) speak(Bark(voice.lifted.random())) }
    fun drop() { vy = 0f; begin(Do.FALL, 9f) }
    fun nap() { words = null; begin(Do.SLEEP, 1e9f) }
    fun throwBall(at: Offset) { ball = at; bv = Offset((if (r.nextBoolean()) 1 else -1) * rnd(420f, 760f), -rnd(300f, 520f)) * (u / 2); words = null; begin(Do.CHASE, 14f); if (ledge != null) { ledge = null; vy = 0f } }
    private fun ledgeUnder(y0: Float, y1: Float) = edges().entries.filter { (_, b) -> x + w * .5f in b.left..b.right && b.top in y0..y1 }.minByOrNull { it.value.top }
    /** One moment of [dt] seconds in a room of [rw] by [rh]. [bed]: he keeps to his corner. */
    fun live(dt: Float, rw: Float, rh: Float, bed: Boolean, tired: Boolean, mouse: Offset?) { val floor = rh - 3; if (rw < w * 2) return; if (x < 0) { x = if (bed) 4f else rw * .5f; y = floor }; clock += dt; left -= dt; happy = max(0f, happy - dt); if (words != null && !hover) { hush -= dt; if (hush <= 0) words = null }; quiet -= dt
        if (ball != null && act !in listOf(Do.CHASE, Do.BRING)) ball = null
        ball?.let { b0 -> if (act != Do.BRING) { bv = Offset(bv.x * (1 - .5f * dt), bv.y + 1500f * u / 2 * dt); var b = b0 + bv * dt; if (b.y > floor) { b = Offset(b.x, floor); bv = Offset(bv.x * .8f, -bv.y * .58f) }; if (b.x < 10 || b.x > rw - 10) { bv = Offset(-bv.x * .8f, bv.y); b = Offset(b.x.coerceIn(10f, rw - 10), b.y) }; ball = b } }
        if (act == Do.HELD) { pose = if (clock * 4 % 2 < 1) "walk1" else "walk3"; return }
        if (act == Do.JUMP) { val k = (clock / (left + clock)).coerceIn(0f, 1f); x = from.x + (goal.x - from.x) * k; y = from.y + (goal.y - from.y) * k - arc * 4 * k * (1 - k); pose = if (k < .5f) "walk1" else "walk3"; if (left <= 0) { x = goal.x; y = goal.y; begin(after ?: Do.STAND, 1.4f); after = null }; return }
        // what he stands on may have moved or gone
        if (act == Do.FALL || ledge == null && y < floor - 2) { if (act != Do.FALL && act != Do.CHASE) begin(Do.FALL, 9f); val y0 = y; vy += 2400f * u / 2 * dt; y += vy * dt; pose = "walk1"; val l = if (act == Do.CHASE) null else ledgeUnder(y0, y + 1); if (l != null) { ledge = l.key; y = l.value.top; vy = 0f; begin(Do.STAND, 1f) } else if (y >= floor) { y = floor; vy = 0f; if (act != Do.CHASE) begin(Do.STAND, .8f) }; return }
        val b = ledge?.let { edges()[it] }; if (ledge != null && (b == null || b.top < h * .6f || x + w * .5f !in b.left..b.right)) { ledge = null; vy = 0f; if (act != Do.CHASE) begin(Do.FALL, 9f); return }; y = b?.top ?: floor
        val lo = max(2f, (b?.left ?: 0f) + 2); val hi = min(rw - w - 2, (b?.right ?: rw) - w - 2); fun walk(goalX: Float, fast: Float): Boolean { val d = goalX - x; val v = 58f * u * fast * whose().pace * dt / 2; if (abs(d) <= v) { x = goalX; return true }; face = if (d > 0) 1 else -1; x += v * face; pose = if (fast > 2) Pet.RUN[(clock * 8).toInt() % 2] else Pet.STEPS[(clock * 7 * fast).toInt() % 4]; return false }
        when (act) { Do.WALK -> if (walk(to.coerceIn(min(lo, hi), max(lo, hi)), 1f) || left <= 0) { if (r.nextInt(3) == 0) perform() else begin(Do.SIT, rnd(3f, 8f)) }
            Do.CHASE -> { val t = ball; if (t == null || left <= 0) { ball = null; begin(Do.SIT, 3f) } else if (walk(t.x - w * (if (t.x > x + w / 2) .94f else .06f), 3.2f) && t.y > floor - h * .8f) { if (whose() === JENICA) { ball = null; perform("pounce"); after = null; speak(Bark(voice.fetched.random())); return }; begin(Do.BRING, 9f); to = (mouse?.x ?: (rw / 2)) - w / 2 } }
            Do.BRING -> { ball = Offset(x + w * (if (face > 0) .95f else .05f), y - h * .72f); if (walk(to.coerceIn(2f, rw - w - 2), 1.5f) || left <= 0) { ball = null; begin(Do.SIT, 4f); happy = 4f; speak(Bark(voice.fetched.random())) } }
            Do.TRICK -> { val x = trick; if (x == null || left <= 0) { decide(rw, bed, tired, lo, hi, floor, mouse) } else pose = x.poses[(clock * 1000 / x.ms).toInt() % x.poses.size] }
            Do.SLEEP -> { pose = if (clock * .7f % 2 < 1) "sleep" else "sleep2"; if (left <= 0 && !tired) decide(rw, bed, false, lo, hi, floor, mouse) }
            Do.STAND, Do.WAG -> { pose = if (act == Do.WAG || happy > 0) (if (clock * 6 % 2 < 1) "wag" else "stand") else if (clock % 3 > 2.85f) "blink" else "stand"; if (left <= 0) decide(rw, bed, tired, lo, hi, floor, mouse) }
            else -> { if (mouse != null && happy <= 0 && abs(mouse.x - x - w / 2) in w..w * 6) face = if (mouse.x > x + w / 2) 1 else -1; pose = if (happy > 0) (if (clock * 6 % 2 < 1) "sithappy" else "sit") else whose().seat(place()).let { q -> if (q != "sit" && clock > 1f) q else if (clock % 3.4f > 3.25f) "sitblink" else "sit" }; if (left <= 0 && words == null) decide(rw, bed, tired, lo, hi, floor, mouse) } } }
    private fun decide(rw: Float, bed: Boolean, tired: Boolean, lo: Float, hi: Float, floor: Float, mouse: Offset?) { if (bed) { if (x > 8 || ledge != null) { if (ledge != null) { ledge = null; vy = 0f; begin(Do.FALL, 9f) } else { to = 4f; begin(Do.WALK, 30f) }; return }; face = 1; begin(if (tired || r.nextInt(3) > 0) Do.SLEEP else Do.SIT, rnd(20f, 60f)); return }
        if (tired) { begin(Do.SLEEP, rnd(40f, 90f)); return }; val k = r.nextInt(100)
        if (whose() === JENICA && mouse != null && k < 26) { to = mouse.x - w / 2; begin(Do.WALK, 20f); return }
        if (k < 14 && quiet <= 0) { begin(Do.SIT, 4f); tell() } else if (k < 50) { to = rnd(min(lo, hi), max(lo, hi)); begin(Do.WALK, 20f) } else if (k < 64) { val l = edges().entries.filter { (q, b) -> q != ledge && b.top > h * 1.4f && b.width > w * 1.6f && b.top < floor - h * .5f && b.top > y - 340 * u / 2 && b.left < x + 900 && b.right > x - 900 }; if (l.isEmpty()) perform() else { val (q, b) = l[r.nextInt(l.size)]; val gx = rnd(b.left + 4, b.right - w - 4); from = Offset(x, y); goal = Offset(gx, b.top); face = if (gx > x) 1 else -1; arc = max(26f * u / 2, (y - b.top) * .35f + 24f * u / 2); ledge = q; after = Do.STAND; begin(Do.JUMP, .55f + abs(gx - x) / 2200f) } }
        else if (k < 72 && ledge != null) { ledge = null; vy = 0f; begin(Do.FALL, 9f) } else if (k < 91) perform() else begin(Do.SIT, rnd(4f, 10f)) } }

/** Opens the page he talks about. */
fun visit(desk: Desk, place: String) { desk.sheet = null; when (place) { "log" -> desk.log(); "money" -> { desk.page = Page.MONEY; desk.money = MoneyTab.OVERVIEW }; "lab" -> desk.page = Page.LAB; "ask" -> { desk.chart = ChartTab.ASK; desk.page = Page.CHARTS }; "goals" -> desk.page = Page.GOALS; "journal" -> desk.page = Page.JOURNAL; "patterns" -> desk.page = Page.PATTERNS; "habits" -> desk.page = Page.HABITS; "guide" -> desk.sheet = Sheet.GUIDE } }

/** Pages that have something to click along their lower edge keep it free. */ private fun foot(desk: Desk) = when (desk.page) { Page.TIMELINE -> 54f; Page.SHEET -> 62f; else -> 0f }
/** The chosen one, over every page. Only he takes the mouse, and only where he really is. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun PetLayer(st: Store, desk: Desk) { if (desk.roam == Roam.OFF) return; val t = th; val d = LocalDensity.current.density; val sn = st.snap ?: return; val say = rememberUpdatedState(sn); val who = LocalPet.current; val whom = rememberUpdatedState(who); val p = desk.pup ?: remember { Pup({ barks(whom.value, say.value, true, LocalTime.now().hour) }, { whom.value }, { placeOf(desk.page.label) }) }.also { desk.pup = it };  val still = t.motion <= 0; val front = inFront; var menu by remember { mutableStateOf(false) }; var seen by remember { mutableStateOf(0L) }; val focus = desk.focus.on && desk.focus.phase == Phase.WORK && !desk.focus.paused
    var room by remember { mutableStateOf(IntSize.Zero) }; /* smaller where there is less to stand in front of */ p.u = 2 * d * (if (room.height in 1..(720 * d).toInt()) .75f else t.tall.coerceIn(1f, 1.4f)); val bed = desk.roam == Roam.BED || still
    LaunchedEffect(st.data.days, st.data.txs) { if (seen != 0L) p.joy(); seen = 1 }; LaunchedEffect(desk.party) { if (desk.party > 0) p.joy() }; LaunchedEffect(desk.page, who) { p.speak(null); delay(1500); if (p.x >= 0 && !still) p.arrive() }
    LaunchedEffect(front, bed, focus, still, room, desk.page) { if (room == IntSize.Zero) return@LaunchedEffect; var last = System.nanoTime(); while (true) { val now = System.nanoTime(); val dt = ((now - last) / 1e9f).coerceAtMost(.1f); last = now; val h = LocalTime.now().hour; p.live(dt, room.width.toFloat(), room.height - foot(desk) * d, bed, focus || h in 0..5, desk.mouse); if (still) { p.pose = "sit"; p.y = room.height - foot(desk) * d - 3f }; delay(if (!front || still) 700 else if (p.moving) 28 else 110) } }
    // the layer itself must not listen to the mouse: whatever lies on top would keep every click from the page
    Box(Modifier.fillMaxSize().onSizeChanged { room = it }) { if (p.x < 0) return@Box
        p.ball?.let { b -> Canvas(Modifier.fillMaxSize()) { val q = p.u; for ((a, s) in listOf(0f to t.accent, 1f to lerp(t.accent, Color.White, .45f))) if (a == 0f) { drawRect(s, b - Offset(2 * q, 4 * q), Size(4 * q, 4 * q)); drawRect(s, b - Offset(3 * q, 3 * q), Size(6 * q, 2 * q)) } else drawRect(s, b - Offset(1 * q, 3 * q), Size(q, q)) } }
        Box(Modifier.offset { IntOffset(p.x.roundToInt(), (p.y - p.h).roundToInt()) }.size((p.w / d).dp, (p.h / d).dp).semantics { contentDescription = who.name }.pointerHoverIcon(PointerIcon.Hand).pointerInput(Unit) { awaitPointerEventScope { var way = 0f; var since = 0L; var at: Offset? = null; var held = false
            while (true) { val e = awaitPointerEvent(); val c = e.changes.first(); when (e.type) { PointerEventType.Enter -> p.hover = true; PointerEventType.Exit -> { p.hover = false; way = 0f }
                PointerEventType.Press -> { c.consume(); if (e.buttons.isSecondaryPressed) menu = true else { at = c.position; held = false } }
                PointerEventType.Move -> { val a = at; if (a == null) { val n = System.nanoTime(); if (n - since > 1_400_000_000L) { way = 0f; since = n }; way += (c.position - c.previousPosition).getDistance(); if (way > 170 * d) { way = 0f; p.pet() } } else { if (!held && (c.position - a).getDistance() > 7 * d) { held = true; p.lift() }; if (held) { c.consume(); p.x += c.position.x - a.x; p.y += c.position.y - a.y } } }
                PointerEventType.Release -> { if (at != null) { c.consume(); if (held) p.drop() else p.click() }; at = null; held = false } } } } }) {
            Canvas(Modifier.fillMaxSize()) { pet(who, p.pose, t.dark, p.face) }
            if (p.love != 0L) key(p.love) { val k = remember { Animatable(0f) }; LaunchedEffect(Unit) { k.animateTo(1f, tween(1500, easing = LinearEasing)) }; if (k.value < 1f) Canvas(Modifier.fillMaxSize()) { val q = p.u; for (i in 0..2) { val a = ((k.value * 1.5f - i * .2f)).coerceIn(0f, 1f); if (a > 0) { val o = Offset(size.width * (if (p.face > 0) .62f + i * .1f else .38f - i * .1f), -a * 34 * q / 2 - 2 * q); val c = Color(0xFFE0407E).copy(alpha = 1 - a); listOf(1 to 0, 3 to 0, 0 to 1, 1 to 1, 2 to 1, 3 to 1, 4 to 1, 1 to 2, 2 to 2, 3 to 2, 2 to 3).forEach { (hx, hy) -> drawRect(c, o + Offset(hx * q, hy * q), Size(q, q)) } } } } }
            if (p.asleep && !still) { val z = drift(true); Canvas(Modifier.fillMaxSize()) { val q = p.u; val k = z.value * .4f % 1f; val o = Offset(size.width * (if (p.face > 0) .7f else .25f) + k * 8 * q, size.height * .3f - k * 14 * q); listOf(0 to 0, 1 to 0, 2 to 0, 1 to 1, 0 to 2, 1 to 2, 2 to 2).forEach { (a, b) -> drawRect(t.dim.copy(alpha = 1 - k), o + Offset(a * q, b * q), Size(q, q)) } } }
            if (menu) Pop({ menu = false }) { Column(Modifier.width(230.dp)) { fun go(f: () -> Unit) { menu = false; f() }; Pick("Tell me something", Icons.Rounded.ChatBubble) { go { p.tell() } }; Pick("Throw the ball", Icons.Rounded.SportsBaseball) { go { p.throwBall(Offset(p.x + p.w / 2, p.y - p.h)) } }; Pick("Show me a trick", Icons.Rounded.AutoAwesome) { go { p.perform() } }; if (who === JENICA) { Pick("Become bread", Icons.Rounded.BakeryDining) { go { p.perform("bread") } }; Pick("Become a cinnamon roll", Icons.Rounded.BakeryDining) { go { p.perform("cinnamon") } } }; Pick("Take a nap", Icons.Rounded.Bedtime) { go { p.nap() } }; PETS.filter { it !== who }.forEach { o -> Pick("Swap for ${o.name}", Icons.Rounded.SwapHoriz) { go { st.choosePet(o); p.speak(null); p.joy() } } }; Rule(); Roam.entries.forEach { x -> Pick(x.label, if (x == Roam.FREE) Icons.AutoMirrored.Rounded.DirectionsWalk else if (x == Roam.BED) Icons.Rounded.House else Icons.Rounded.VisibilityOff, desk.roam == x) { go { desk.roam = x; st.flag("tsar", x.name) } } } } } }
        p.words?.let { b -> val bw = (380 * t.tall).dp; val side = (p.x + p.w / 2 - bw.value * d / 2).coerceIn(8f, max(8f, room.width - bw.value * d - 8)); var tall by remember { mutableStateOf(0) }; val above = p.y - p.h - tall - 6 * d; val yy = if (above > 6) above else min(p.y + 6 * d, room.height - tall - 6f)
            Column(Modifier.offset { IntOffset(side.roundToInt(), yy.roundToInt()) }.widthIn(max = bw).onSizeChanged { tall = it.height }.alpha(if (tall == 0) 0f else 1f).shadow(18.dp, corner()).background(t.ink, corner()).pointerInput(Unit) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(); if (e.type == PointerEventType.Enter) p.hover = true; if (e.type == PointerEventType.Exit) p.hover = false; if (e.type == PointerEventType.Press) e.changes.forEach { it.consume() } } } }.padding(16.dp, 12.dp), Arrangement.spacedBy(6.dp)) {
                if (b.title.isNotEmpty()) Txt(b.title, ty.title, t.bg); Txt(b.text, ty.body, t.bg.copy(alpha = .88f)); if (b.more.isNotEmpty()) Txt(b.more, ty.label, t.bg); if (b.source.isNotEmpty()) Txt(b.source, ty.small, t.bg.copy(alpha = .6f), raw = true)
                if (b.title.isNotEmpty() || b.place.isNotEmpty() || p.hover) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { @Composable fun btn(s: String, i: androidx.compose.ui.graphics.vector.ImageVector, f: () -> Unit) = Row(Modifier.background(t.bg.copy(alpha = .13f), PILL).press(s, shape = PILL, f = f).padding(12.dp, 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Ico(i, t.bg, 15.dp); Txt(s, ty.small, t.bg, max = 1) }
                    if (b.place.isNotEmpty() && b.place != "phone") btn("Take me there", Icons.AutoMirrored.Rounded.ArrowForward) { p.speak(null); visit(desk, b.place) }; btn("Another one", Icons.Rounded.Refresh) { p.tell() }; btn(if (who === JENICA) "Pet the cat" else "Good boy", Icons.Rounded.Favorite) { p.speak(null); p.pet() } } } } } }
