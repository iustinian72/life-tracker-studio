package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/*
 * The focus tree, drawn on one grid: every focus is a tile with its name below, every way a line of blocks. It grows from the top down to where the flight is going.
 * Lit is full colour, the one you are on has a white frame and your ship beside it, open has an outline, later is dark, closed is crossed out.
 */

/** Room for one column and one row, the tile, its name, and the edge. In dp. */
private const val UX = 75f; private const val UY = 126f; private const val PW = 146f; private const val TILE = 50f; private const val NAME = 40f; private const val PAD = 30f
/** The red of a choice that closes something. */ private val STOP = BOARD_STOP

/** A sky for the tree: dark blue, clouds of violet, and stars. [w] by [h] dots. */
fun treeSky(w: Int, h: Int): ImageBitmap { val o = IntArray(w * h); val far = Hue.SKY[0]; val cloud = lerp(Hue.SKY[3], Hue.of(Cat.HEALTH), .16f); val c = listOf(far, Hue.SKY[1], Hue.SKY[2], lerp(Hue.SKY[3], cloud, .5f), cloud).map { it.toArgb() }; val order = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
    for (y in 0 until h) for (x in 0 until w) { val n = sin(x * .0125 + 1.1) + sin(y * .0165 - x * .0052 + 2.2) + sin((x + y) * .0118 + .6) * .7 + sin(x * .031 - y * .023) * .25; val v = (n + 2.9) / 5.8 * 4.4 - .3 + (order[(y and 3) * 4 + (x and 3)] / 16.0 - .47) * .8; o[y * w + x] = c[v.toInt().coerceIn(0, 4)] }
    var r = 4711L; fun next(): Float { r = r * 6364136223846793005L + 1442695040888963407L; return ((r ushr 33) and 0xFFFFFF).toFloat() / 0xFFFFFF }
    for (i in 0 until w * h / 230) { val x = (next() * w).toInt().coerceAtMost(w - 1); val y = (next() * h).toInt().coerceAtMost(h - 1); val q = next(); o[y * w + x] = (if (q > .75f) Hue.TEXT else Hue.STAR).toArgb(); if (q > .97f) for ((a, b) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) if (x + a in 0 until w && y + b in 0 until h) o[(y + b) * w + x + a] = Hue.STAR.toArgb() }
    return pixelPicture(o, w, h) }

/** The same sky behind anything else that stands in space. */
fun Modifier.nightGround(): Modifier = background(Hue.SKY[0]).drawWithCache { val q = (2 * density).roundToInt().coerceAtLeast(1); val w = ceil(size.width / q).toInt().coerceAtLeast(1); val h = ceil(size.height / q).toInt().coerceAtLeast(1); val sky = treeSky(w, h); onDrawBehind { clipRect { drawImage(sky, dstSize = IntSize(w * q, h * q), filterQuality = FilterQuality.None) } } }

/** A rectangle whose corners go down in three steps of [q]. Only for colours that cover. */
private fun DrawScope.stepped(x: Float, y: Float, w: Float, h: Float, q: Float, c: Color) { for (i in 0..3) drawRect(c, Offset(x + (3 - i) * q, y + i * q), Size(w - 2 * (3 - i) * q, h - 2 * i * q)) }
/** One tile of the tree: [edge] around [fill]. */
private fun DrawScope.plate(o: Offset, s: Float, q: Float, edge: Color, fill: Color, rim: Float = 2 * q) { stepped(o.x - s / 2, o.y - s / 2, s, s, q, edge); stepped(o.x - s / 2 + rim, o.y - s / 2 + rim, s - 2 * rim, s - 2 * rim, q, fill) }
/** A straight piece of a way. Lit ways are solid with white dots that wander along, the others are dashes. */
private fun DrawScope.piece(a: Offset, b: Offset, c: Color, lit: Boolean, u: Float, run: Float) { val long = abs(b.x - a.x) + abs(b.y - a.y); if (long < 1) return; val flat = abs(b.x - a.x) > abs(b.y - a.y); val way = if (flat) sign(b.x - a.x) else sign(b.y - a.y); val w = (if (lit) 8 else 4) * u
    fun at(from: Float, len: Float, wide: Float, col: Color) { val p = (if (flat) a.x else a.y) + way * from; val q = p + way * len; if (flat) drawRect(col, Offset(min(p, q), a.y - wide / 2), Size(abs(q - p), wide)) else drawRect(col, Offset(a.x - wide / 2, min(p, q)), Size(wide, abs(q - p))) }
    if (lit) { at(-w / 2, long + w, w, c); var k = (run * 14 * u) % (14 * u); while (k < long - 2 * u) { at(k, 4 * u, 4 * u, Hue.TEXT); k += 14 * u } } else { var k = 0f; while (k < long) { at(k, min(6 * u, long - k), w, c); k += 11 * u } } }

/** Where things are on the tree, in dp. */
private class TreeGround(cells: List<BoardCell>, goal: Goal?, /** From one row to the next. */ private val row: Float = UY) { val lo = cells.minOf { it.q.x }.toFloat(); val deep = cells.maxOf { it.q.y }.toFloat(); val wide = (cells.maxOf { it.q.x }.toFloat() - lo) * UX + PW + PAD * 2; /** Where it can still end. */ val end = cells.filter { it.q.ending }.let { l -> l.filter { it.stand != Stand.SHUT }.ifEmpty { l } }.let { l -> l.filter { it.stand == Stand.ACTIVE || it.stand == Stand.DONE }.ifEmpty { l } }; /** How far the place you fly to reaches below the last row. */ val below = if (goal == null) 0f else 46f; val tall = deep * row + TILE + NAME + PAD * 2 + below
    fun x(q: Focal) = PAD + (q.x.toFloat() - lo) * UX + PW / 2
/** The middle of a tile. */ fun y(q: Focal) = PAD + q.y.toFloat() * row + TILE / 2
/** The line above a tile, where ways come together. */ fun bus(q: Focal) = y(q) - TILE / 2 - 14
    val to get() = Offset(if (end.isEmpty()) wide / 2 else end.map { x(it.q) }.average().toFloat(), deep * row + PAD + TILE / 2 + 74) }

/** The tree. Dragging moves it, two fingers, Ctrl with the wheel or the buttons zoom, and a click picks a focus. [way] lights a route. */
@Composable fun FocusBoard(map: Tree, cells: List<BoardCell>, m: Modifier, clock: State<Float>, type: TextStyle, pick: String? = null, way: Set<String> = emptySet(), grade: Grade = Grade.ONE, still: Boolean = false, preview: Boolean = false, /** Can be moved and read, even when it is only a preview. */ live: Boolean = !preview, fx: BoardFx? = null, follow: String? = null, /** Where the flight goes: it waits below the last row. */ goal: Goal? = null, ship: ShipLook? = null, /** Kept free at the top, for words that stand over the tree. */ head: Dp = 0.dp, choose: (String) -> Unit = {}) {
    val by = remember(cells) { cells.associateBy { it.q.id } }; val need = remember(cells) { lines(cells.map { it.q }) }; val d = LocalDensity.current; var room by remember { mutableStateOf(IntSize.Zero) }; var zoom by remember { mutableStateOf(0f) }; var pan by remember { mutableStateOf(Offset.Zero) }; val over = with(d) { head.toPx() }
    // a flat tree on a tall page moves its rows apart, so that it reaches from the top down to where it is going
    val land = remember(cells, goal, room, over) { val plain = TreeGround(cells, goal); val z = room.width / (plain.wide * d.density); if (goal == null || room.width == 0 || z < .88f || plain.deep < 1) plain else TreeGround(cells, goal, (UY + ((room.height - over) / (min(1f, z) * d.density) - plain.tall) / plain.deep).coerceIn(UY, 176f)) }
    fun fit(z: Float, p: Offset): Offset { val w = land.wide * z * d.density; val h = land.tall * z * d.density; val high = room.height - over; return Offset(if (w <= room.width) (room.width - w) / 2 else p.x.coerceIn(room.width - w, 0f), if (h <= high) over + (high - h) * (if (goal != null) 1f else .5f) else p.y.coerceIn(room.height - h, over)) }
    fun scale(z: Float, at: Offset) { val n = z.coerceIn(.16f, 1.8f); pan = fit(n, at - (at - pan) * (n / zoom)); zoom = n }
    fun whole() = min(room.width / (land.wide * d.density), (room.height - over) / (land.tall * d.density))
    fun show(id: String?) { val q = by[id]?.q ?: return; pan = fit(zoom, Offset(room.width / 2f - land.x(q) * zoom * d.density, room.height * .5f - land.y(q) * zoom * d.density)) }
    // all of it when its words can still be read, else as large as they need, with the one you're on in the middle
    LaunchedEffect(room, preview, cells.size, over) { if (room.width > 0) { val all = whole(); zoom = if (!live) all.coerceAtMost(1f) else if (preview && follow == null) all.coerceIn(.16f, 1f) else if (all >= .88f) all.coerceAtMost(1f) else .92f; pan = fit(zoom, Offset.Zero); if (live) show(follow) } }
    LaunchedEffect(follow) { if (room.width > 0 && live && zoom > 0) show(follow) }
    val gestures = if (!live) Modifier else Modifier.pointerInput(cells.size) { roam({ v -> if (abs(v.x) > abs(v.y)) true else fit(zoom, pan + Offset(0f, sign(v.y) * 40)).y != pan.y }) { c, move, z -> if (z != 1f) scale(zoom * z, c); pan = fit(zoom, pan + move) } }.pointerInput(cells.size) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(PointerEventPass.Initial); if (e.type == PointerEventType.Scroll && e.keyboardModifiers.isCtrlPressed) { val c = e.changes.first(); scale(zoom * (if (c.scrollDelta.y < 0) 1.12f else .89f), c.position); c.consume() } } } }
    Box(m.clipToBounds().background(Hue.SKY[0]).onSizeChanged { room = it }.then(gestures)) { Canvas(Modifier.matchParentSize().drawWithCache { val q = (2 * density).roundToInt().coerceAtLeast(1); val w = ceil(size.width / q).toInt().coerceAtLeast(1); val h = ceil(size.height / q).toInt().coerceAtLeast(1); val sky = treeSky(w, h); onDrawBehind { drawImage(sky, dstSize = IntSize(w * q, h * q), filterQuality = FilterQuality.None) } }) { fx?.let { f -> val s = clock.value - f.flash; if (s in 0f..1.2f) drawRect(Hue.TEXT.copy(alpha = .30f * (1 - s / 1.2f).pow(2))) } }
        if (zoom > 0) CompositionLocalProvider(LocalDensity provides Density(d.density * zoom, d.fontScale.coerceAtMost(1.2f))) { val ink = rememberTextMeasurer(); val or = tr("or"); val on = cells.firstOrNull { it.stand == Stand.ACTIVE }
            Box(Modifier.wrapContentSize(Alignment.TopStart, true).offset { val s = fx?.let { clock.value - it.flash } ?: 9f; val shake = if (!still && s in 0f..0.45f) Offset(sin(s * 70) * 7 * (1 - s / .45f), cos(s * 83) * 5 * (1 - s / .45f)) else Offset.Zero; IntOffset((pan.x + shake.x * density).roundToInt(), (pan.y + shake.y * density).roundToInt()) }.requiredSize(land.wide.dp, land.tall.dp)) {
                if (goal != null) Canvas(Modifier.matchParentSize().alpha(.62f)) { val o = land.to * density; val r = 150 * density; when (goal) { Goal.ORBIT -> station(o - Offset(0f, 20 * density), r * .62f, 0f); Goal.MARS -> mars(o, r); else -> moon(o, r) } }
                Canvas(Modifier.matchParentSize()) { val u = density; val s = if (still) 0f else clock.value
                    for (c in cells.sortedBy { if (it.stand == Stand.SHUT) 0 else if (it.stand == Stand.DONE || it.stand == Stand.ACTIVE) 2 else 1 }) { val (all, some) = need.getValue(c.q.id); for ((k, one) in all.map { it to false } + some.map { it to true }) { val f = by[k] ?: continue; val hue = map.rail(f.q.line).color; val done = f.stand == Stand.DONE; val dead = c.stand == Stand.SHUT || f.stand == Stand.SHUT; val lit = done && (c.stand == Stand.DONE || c.stand == Stand.ACTIVE) && !dead; val near = c.q.id in way && (k in way || done); val run = fx?.done?.get(k)?.let { s - it }
                            val col = if (dead) lerp(Hue.SKY[1], STOP, .22f) else if (preview) lerp(Hue.SKY[1], hue, .75f) else if (lit) hue else if (done && c.stand == Stand.OPEN) lerp(Hue.SKY[1], hue, .8f) else if (near) lerp(Hue.SKY[1], hue, .5f) else lerp(Hue.SKY[1], Hue.FRAME, .75f)
                            val a = Offset(land.x(f.q), land.y(f.q) + TILE / 2) * u; val y = land.bus(c.q) * u; val b = Offset(land.x(c.q) * u, y); val flow = if (c.stand == Stand.ACTIVE) s * 1.6f else 0f; piece(a, Offset(a.x, y), col, lit, u, flow); piece(Offset(a.x, y), b, col, lit, u, flow); piece(b, Offset(b.x, land.y(c.q) * u), if (dead || preview || !lit) col else map.rail(c.q.line).color.let { if (all.size + some.size > 1) it else hue }, lit, u, flow)
                            // what was just finished runs down the line
                            if (run != null && run in 0f..1.1f && !dead) { val l1 = y - a.y; val l2 = abs(b.x - a.x); val whole = l1 + l2 + 14 * u; val at = whole * (run / .75f).coerceAtMost(1f); for (i in 0..7) { val p = at - i * 12 * u; if (p < 0) continue; val o = if (p < l1) Offset(a.x, a.y + p) else if (p < l1 + l2) Offset(a.x + sign(b.x - a.x) * (p - l1), y) else Offset(b.x, y + p - l1 - l2); val z = (12 - i) * u; drawRect(lerp(Hue.TEXT, hue, i / 7f), o - Offset(z / 2, z / 2), Size(z, z)) } } } }
                    fun say(t: String, at: Offset, c: Color, big: Boolean) { val l = ink.measure(t, type.copy(fontSize = if (big) 24.sp else 13.sp, fontWeight = FontWeight.Bold, color = c), maxLines = 1, softWrap = false); val w = l.size.width + 10 * u; val h = l.size.height + 2 * u; if (!big) drawRect(Hue.SKY[0], at - Offset(w / 2, h / 2), Size(w, h)); drawText(l, topLeft = at - Offset(l.size.width / 2f, l.size.height / 2f)) }
                    // where some of the ways are enough
                    for (c in cells) { val some = need.getValue(c.q.id).second; if (some.size < 2) continue; say("${c.q.many}/${c.q.any.size}", Offset(land.x(c.q), land.bus(c.q)) * u, if (c.stand == Stand.SHUT) Hue.FRAME else Hue.TEXT, false) }
                    // where only one can be taken
                    val put = HashSet<String>(); for (c in cells) if (c.q.not.isNotEmpty() && c.q.id !in put) { val g = (listOf(c.q.id) + c.q.not).mapNotNull { by[it] }.sortedBy { it.q.x }; put += g.map { it.q.id }; g.zipWithNext { a, b -> if (a.q.y == b.q.y) say(or, Offset((land.x(a.q) + land.x(b.q)) / 2, land.y(a.q)) * u, STOP, true) } } }
                for (c in cells) key(c.q.id) { Node(map, c, Modifier.offset((land.x(c.q) - PW / 2).dp, (land.y(c.q) - TILE / 2 - 4).dp).size(PW.dp, (TILE + NAME + 8).dp), clock, type, pick == c.q.id, c.q.id in way, still, preview, live, fx) { choose(c.q.id) } }
                if (ship != null && on != null) TurnShip(ship, Modifier.offset((land.x(on.q) + 36).dp, (land.y(on.q) - 66).dp).size(68.dp, 92.dp))
                fx?.let { f -> Canvas(Modifier.matchParentSize()) { val u = density; val s = clock.value; for (c in cells) { val o = Offset(land.x(c.q), land.y(c.q)) * u; val hue = map.rail(c.q.line).color; f.done[c.q.id]?.let { sparks(o, s - it, hue, 1.6f, c.q.id.hashCode(), 70, still) }; f.held[c.q.id]?.let { sparks(o, s - it, hue, .7f, c.q.id.hashCode() + it.toInt(), 26, still) }; f.born[c.q.id]?.let { sparks(o, s - it, hue, .8f, c.q.id.hashCode() + 5, 22, still) } } } } } }
        if (live && zoom > 0) Column(Modifier.align(Alignment.BottomEnd).padding(12.dp), Arrangement.spacedBy(6.dp)) { @Composable fun knob(i: ImageVector, s: String, f: () -> Unit) = Box(Modifier.size(38.dp).background(Hue.RAISED, PILL).press(s, shape = PILL, f = f), Alignment.Center) { Ico(i, Hue.TEXT, 20.dp) }
            knob(Icons.Rounded.Add, "Zoom in") { scale(zoom * 1.2f, Offset(room.width / 2f, room.height / 2f)) }; knob(Icons.Rounded.Remove, "Zoom out") { scale(zoom / 1.2f, Offset(room.width / 2f, room.height / 2f)) }; knob(Icons.Rounded.FitScreen, "The whole tree") { zoom = whole().coerceIn(.16f, 1.2f); pan = fit(zoom, Offset.Zero) } } } }

/** One focus: its tile, how far it is, and its name. */
@Composable private fun Node(map: Tree, c: BoardCell, at: Modifier, clock: State<Float>, type: TextStyle, picked: Boolean, way: Boolean, still: Boolean, preview: Boolean, live: Boolean, fx: BoardFx?, tap: () -> Unit) { val hue = map.rail(c.q.line).color; val s = c.stand; val done = s == Stand.DONE; val on = s == Stand.ACTIVE; val shut = s == Stand.SHUT; val open = s == Stand.OPEN; val later = s == Stand.LOCKED || s == Stand.GATED; val name = tr(c.q.title); val night = Hue.SKY[1]; val hover = remember { MutableInteractionSource() }; val hot by hover.collectIsHoveredAsState(); val eye by hover.collectIsFocusedAsState()
    val say = "$name, ${tr(if (done && !c.lit) "Gone dark" else s.label)}, " + if (on) tr("${c.n} of ${c.len} days") else tr("${c.len} days"); val born = fx?.born?.get(c.q.id)
    val edge = if (picked || on || eye) Hue.TEXT else if (shut) lerp(night, STOP, .25f) else if (done) (if (c.lit) hue else lerp(night, hue, .5f)) else if (open || preview) hue else if (way) lerp(Hue.LINE, hue, .38f) else if (s == Stand.GATED) lerp(night, hue, .5f) else Hue.LINE; val fill = if (done) lerp(night, hue, if (c.lit) 1f else .28f) else if (on) lerp(night, hue, .18f) else if (shut) lerp(night, STOP, .10f) else if (hot) Hue.RAISED else night
    val sign = if (done && c.lit) Hue.SKY[0] else if (on || open || preview || done) hue else if (way) lerp(Hue.FRAME, hue, .4f) else if (shut) lerp(night, STOP, .45f) else Hue.FRAME; val word = if (shut) lerp(night, Hue.TEXT, .42f) else if (later && !preview && !hot) Hue.QUIET else Hue.TEXT
    Box(at.graphicsLayer { val t = if (born == null) 9f else clock.value - born; if (t < 0) alpha = .5f; if (t in 0f..0.7f && !still) { val q = t / .7f; val z = 1 + .45f * sin(q * PI.toFloat()) * (1 - q); scaleX = z; scaleY = z } }.semantics(true) { contentDescription = say; role = Role.Button }.then(if (!live) Modifier else Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(hover, null, onClick = tap))) {
        Canvas(Modifier.matchParentSize()) { val u = density; val q = 2 * u; val o = Offset(size.width / 2, (4 + TILE / 2) * u); val big = (if (on) TILE + 8 else TILE) * u
            // around the one you're on: three rings that breathe
            if (on) { val b = if (still) 1f else .55f + .45f * sin(clock.value * 2.2f); for (i in 1..2) { val r = big / 2 + i * 6 * u; val n = 40; for (k in 0 until n) { val a = k * 2 * PI.toFloat() / n; drawRect(hue.copy(alpha = (.55f - i * .18f) * b), Offset(((o.x + cos(a) * r) / q).roundToInt() * q, ((o.y + sin(a) * r) / q).roundToInt() * q), Size(q, q)) } } }
            stepped(o.x - big / 2 - q, o.y - big / 2 - q, big + 2 * q, big + 2 * q, q, Hue.SKY[0]); plate(o, big, q, edge, fill); if (picked && done) plate(o, big - 4 * q, q, Hue.SKY[0], fill, q)
            // held days as blocks at the foot of the tile
            if (!done && c.n > 0 && c.len > 0) { val n = min(c.len, 9); val w = (big - 8 * q) / n; val full = blocks(c.n.toDouble() / c.len, n); for (i in 0 until n) drawRect(if (i < full) hue else Hue.LINE, Offset(o.x - big / 2 + 4 * q + i * w, o.y + big / 2 - 5 * q), Size(w - u, 2 * q)) }
            if (c.q.tier > 1) for (i in 0 until c.q.tier) drawRect(Color(Grade.of(c.q.tier).bright), Offset(o.x + big / 2 + 3 * u, o.y - big / 2 + i * 9 * u), Size(6 * u, 6 * u)) }
        Box(Modifier.align(Alignment.TopCenter).padding(top = 4.dp).size(TILE.dp).padding(bottom = if (!done && c.n > 0) 5.dp else 0.dp), Alignment.Center) { Ico(if (done && c.skipped) Icons.Rounded.KeyboardDoubleArrowDown else if (s == Stand.GATED) Icons.Rounded.Key else if (c.q.ending && !done) Icons.Rounded.EmojiEvents else focalIcon(c.q.icon), sign, 27.dp) }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(NAME.dp), Alignment.TopCenter) { Text(name, Modifier.background(Hue.SKY[0].copy(alpha = .72f)).padding(horizontal = 5.dp), color = word, style = type.copy(fontSize = 14.5.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, textDecoration = if (shut) TextDecoration.LineThrough else null), maxLines = 2, overflow = TextOverflow.Ellipsis) } } }

/** What the signs on a tree mean, and only the ones that are on it. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun BoardKey(l: List<Focal>, type: TextStyle, m: Modifier = Modifier) { val ties = remember(l) { lines(l) }; val some = l.filter { ties.getValue(it.id).second.size > 1 }.maxByOrNull { it.many }; FlowRow(m, Arrangement.spacedBy(18.dp), Arrangement.spacedBy(4.dp)) { @Composable fun one(sign: String, c: Color, what: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) { Text(sign, color = c, style = type.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold)); Txt(what, ty.small, Hue.QUIET) }
    if (l.any { it.not.isNotEmpty() }) one(tr("or"), STOP, "You can only take one. The others close"); if (some != null) one("${some.many}/${some.any.size}", Hue.TEXT, "The first number is enough") } }
/** Lit, open, later, closed: a small tile and the word for each. */
@Composable fun StandKey(m: Modifier = Modifier) { val hue = Hue.of(Cat.HEALTH); Row(m, Arrangement.spacedBy(20.dp), Alignment.CenterVertically) { listOf(Triple("Lit", hue, hue), Triple("Open now", hue, Hue.SKY[1]), Triple("Later", Hue.FRAME, Hue.SKY[1]), Triple("Closed", lerp(Hue.SKY[1], STOP, .45f), lerp(Hue.SKY[1], STOP, .14f))).forEach { (n, a, b) -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) { Canvas(Modifier.size(18.dp)) { plate(center, 18 * density, 2 * density, a, b) }; Txt(n, ty.small, if (n == "Closed") Hue.QUIET else Hue.TEXT, max = 1) } } } }
