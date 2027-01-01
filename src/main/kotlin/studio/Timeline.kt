package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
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
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import java.awt.Cursor
import java.time.LocalTime
import kotlin.math.*

private val RULER = 52.dp
val TRACE_ICON = mapOf(Trace.LINE to Icons.AutoMirrored.Rounded.ShowChart, Trace.AREA to Icons.Rounded.AreaChart, Trace.BARS to Icons.Rounded.BarChart, Trace.DOTS to Icons.Rounded.ScatterPlot, Trace.HEAT to Icons.Rounded.CalendarViewWeek)
val TRACE_NAME = mapOf(Trace.LINE to "Line", Trace.AREA to "Area", Trace.BARS to "Bars", Trace.DOTS to "Dots", Trace.HEAT to "Heat strip")
/** The shape a lane is drawn in: its own choice, else the theme's for plain lines, else what suits the stat. */
fun Lane.shape(s: Series, t: Theme) = trace ?: if (s.trace == Trace.LINE) t.trace else s.trace

@Composable fun TimelinePage(st: Store, desk: Desk) { val shelf = st.shelf ?: return; LaunchedEffect(shelf) { withContext(Dispatchers.Default) { shelf.finds.all() }; desk.found = shelf }
    var chooser by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxSize()) { Column(Modifier.weight(1f).fillMaxHeight()) {
        Row(Modifier.fillMaxWidth().height(RULER * th.tall)) {
            Row(Modifier.width(desk.names.dp).fillMaxHeight().padding(start = 8.dp), Arrangement.spacedBy(if (th.soft) 4.dp else 0.dp), Alignment.CenterVertically) {
                val tight = desk.names < 165 * th.tall; val signs = desk.names >= 240 * th.tall; Box { if (tight) IconBtn(Icons.Rounded.Tune, "Tracks") { chooser = true } else TextBtn("Tracks", Icons.Rounded.Tune.takeIf { signs }) { chooser = true }; if (chooser) TrackChooser(st, desk, shelf) { chooser = false } }; var plan by remember { mutableStateOf(false) }; Box { if (tight) IconBtn(Icons.Rounded.Route, "Plan") { plan = true } else TextBtn("Plan", Icons.Rounded.Route.takeIf { signs }) { plan = true }; if (plan) PlanMenu(desk) { plan = false } }; var more by remember { mutableStateOf(false) }; Box { IconBtn(Icons.Rounded.Bookmarks, "Layouts", size = 28.dp) { more = true }; if (more) LayoutMenu(st, desk) { more = false } } }
            Ruler(st, desk, Modifier.weight(1f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth()) { Box(Modifier.width(desk.names.dp).padding(start = 12.dp, top = 5.dp)) { Txt("Events", ty.small, th.dim) }; EventStrip(st, desk, Modifier.weight(1f)) }
        val lanes = desk.lanes.filter { shelf[it.key] != null }; val pinned = lanes.filter { it.pin }; val rest = lanes.filter { !it.pin }
        if (pinned.isNotEmpty()) { Lanes(st, desk, shelf, pinned, Modifier); Box(Modifier.fillMaxWidth().height(1.dp).background(th.line)) }
        val scroll = rememberScrollState()
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { val need = rest.sumOf { it.h.toDouble() }.toFloat() * th.dense * th.tall; val room = if (need > 0) (maxHeight.value / need).coerceIn(1f, 1.9f) else 1f
            if (lanes.isEmpty()) Box(Modifier.fillMaxSize(), Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt("No tracks", ty.head); Txt("Choose what to see on the timeline.", c = th.dim); TextBtn("Choose tracks", Icons.Rounded.Tune) { chooser = true } } }
            Box(Modifier.fillMaxSize().verticalScroll(scroll)) { Lanes(st, desk, shelf, rest, Modifier, scroll, room) }
            if (scroll.maxValue > 4) VerticalScrollbar(rememberScrollbarAdapter(scroll), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar())
        }
        Overview(st, desk, shelf)
    }
        if (desk.sideOpen) { Box(Modifier.width(5.dp).fillMaxHeight().background(th.panel).pointerHoverIcon(PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR))).pointerInput(Unit) { detectDragGestures(onDragEnd = { desk.keep() }) { c, o -> c.consume(); desk.side = (desk.side - o.x / density).coerceIn(260f, 560f) } }) { Box(Modifier.width(1.dp).fillMaxHeight().background(th.line)) }; Inspector(st, desk, shelf) }
    }
}

@Composable fun Ruler(st: Store, desk: Desk, m: Modifier) { val t = th; val ty = ty; val tm = rememberTextMeasurer(256); val today = st.today
    Canvas(m.clipToBounds().time(desk, st, select = false)) { val w = desk.win; val ppd = perDay(w); val (small, big) = ticks(w, ppd, density * t.text)
        val foot = 7 * density; val mid = (size.height - foot) * .5f
        big.forEachIndexed { i, k -> val x0 = x(w, k.day.toDouble()); val x1 = big.getOrNull(i + 1)?.let { x(w, it.day.toDouble()) } ?: Float.MAX_VALUE
            if (x1 > 0 && x0 < size.width) { if (x0 >= 0) drawLine(t.line, Offset(x0, 4f), Offset(x0, size.height)); word(tm, k.text, ty.label, t.ink, max(x0, 0f) + 8, mid / 2, max = min(x1, size.width) - max(x0, 0f) - 12, middle = true) } }
        val cell = perDay(w)
        small.forEach { k -> val xx = x(w, k.day.toDouble()); val days = cell >= 21 * density * t.text; val now = days && k.day == today
            if (now) drawRoundRect(t.accent, Offset(xx + 1, mid), Size(cell - 2, size.height - mid - foot - 1), CornerRadius(t.corner.dp.toPx()))
            if (days) word(tm, k.text, ty.small, if (now) t.bg else if (k.strong) t.ink else t.dim, xx + cell / 2, mid + (size.height - foot - mid) / 2, .5f, cell, true)
            else { drawLine(t.line, Offset(xx, mid + 4), Offset(xx, size.height)); word(tm, k.text, ty.small, if (k.strong) t.ink else t.dim, xx + 4, mid + (size.height - foot - mid) / 2, middle = true) } }
        if (ppd > 4f) st.data.feats.entries.groupBy({ it.value }, { it.key }).forEach { (d, l) -> val xx = x(w, d + .5); if (xx in 0f..size.width) { val top = l.mapNotNull { k -> FEAT_OF[k]?.rarity }.maxOrNull() ?: return@forEach; val r = 3f * density; val y = size.height - 4f * density; drawPath(Path().apply { moveTo(xx, y - r); lineTo(xx + r, y); lineTo(xx, y + r); lineTo(xx - r, y); close() }, top.tint(t)) } }
        val h = desk.hover ?: desk.pick?.takeIf { it.first == it.last }?.first
        if (h != null) { val txt = Fmt.wdm(h) + " ${h.date().year}"; val l = tm.measure(Speech.say(txt), ty.small.copy(color = t.bg)); val bw = l.size.width + 16f; val cx = x(w, h + .5).coerceIn(bw / 2, max(bw / 2, size.width - bw / 2))
            drawRoundRect(t.ink, Offset(cx - bw / 2, size.height - l.size.height - 6), Size(bw, l.size.height + 6f), CornerRadius(t.corner.dp.toPx())); drawText(l, topLeft = Offset(cx - l.size.width / 2f, size.height - l.size.height - 3)) }
        drawLine(t.line, Offset(0f, size.height - .5f), Offset(size.width, size.height - .5f))
    } }

/** Zoom, pan and select, the same on every strip of time. */
@Composable fun Modifier.time(desk: Desk, st: Store, select: Boolean = true, scroll: ScrollState? = null, open: ((Int, Float) -> Unit)? = null): Modifier { val lane = rememberUpdatedState(open); val space = LocalSpace.current
    return pointerHoverIcon(if (select) PointerIcon(Cursor(Cursor.CROSSHAIR_CURSOR)) else PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR))).pointerInput(select, scroll) { awaitPointerEventScope { var from: Double? = null; var pan: Offset? = null; var lastTap = 0L; var tapDay = -1
        while (true) { val ev = awaitPointerEvent(); val c = ev.changes.first(); val w = desk.win; val d = dayAt(w, c.position.x, size.width.toFloat()); val day = floor(d).toInt(); if (c.isConsumed && ev.type != PointerEventType.Exit) { from = null; pan = null; continue }
            when (ev.type) {
                PointerEventType.Scroll -> { val s = c.scrollDelta; val k = ev.keyboardModifiers; val y = s.y
                    if (k.isShiftPressed || abs(s.x) > abs(y)) desk.look(w.pan((if (abs(s.x) > abs(y)) s.x else y) * w.days * .06))
                    else if (desk.wheel == Wheel.SIDE && !k.cmd) desk.look(w.pan(y * w.days * .06)) else if ((desk.wheel == Wheel.TRACKS) == k.cmd) desk.zoomBy(1.18.pow(y.toDouble()), d, smooth = abs(y) >= 1)
                    else scroll?.dispatchRawDelta(y * 48.dp.toPx()); c.consume() }
                PointerEventType.Press -> if (ev.buttons.isPrimaryPressed && select && !space.value) { from = d
                        if (ev.keyboardModifiers.isShiftPressed && desk.pick != null) { val p = desk.pick!!; desk.pick = min(p.first, day)..max(p.last, day) }
                        else { val now = c.uptimeMillis; if (day == tapDay && now - lastTap < 350) lane.value?.invoke(day, c.position.y); tapDay = day; lastTap = now; desk.pick = if (desk.pick == day..day && lane.value == null) null else day..day }; desk.event = null; c.consume() }
                    else pan = c.position
                PointerEventType.Move -> { desk.hover = day; val f = from; val p = pan
                    if (f != null && c.pressed) { val a = floor(f).toInt(); if (day != a || desk.pick?.let { it.first != it.last } == true) desk.pick = min(a, day)..max(a, day); c.consume() }
                    else if (p != null && c.pressed) { desk.look(w.pan((p.x - c.position.x) * w.days / size.width)); scroll?.dispatchRawDelta(p.y - c.position.y); pan = c.position; c.consume() } }
                PointerEventType.Release -> { from = null; pan = null }
                PointerEventType.Exit -> desk.hover = null
            } } } } }
/** True while the space bar is held, which turns dragging into moving. */
val LocalSpace = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(false) }

@Composable private fun Lanes(st: Store, desk: Desk, shelf: Shelf, lanes: List<Lane>, m: Modifier, scroll: ScrollState? = null, room: Float = 1f) { val t = th; val ty = ty; val tm = rememberTextMeasurer(512); val k = t.dense * t.tall * room
    var drag by remember { mutableStateOf<String?>(null) }; var off by remember { mutableStateOf(0f) }
    Row(m.fillMaxWidth()) {
        Column(Modifier.width(desk.names.dp)) { lanes.forEachIndexed { i, l -> key(l.key) { val s = shelf[l.key]!!
            Header(st, desk, l, s, k, Modifier.fillMaxWidth().height((l.h * k).dp).zIndex(if (drag == l.key) 1f else 0f).graphicsLayer { translationY = if (drag == l.key) off else 0f; alpha = if (drag == l.key) .85f else 1f },
                grab = { dy, end -> val now = desk.lanes.filter { it.pin == l.pin }; val at = now.indexOfFirst { it.key == l.key }; if (end) { drag = null; off = 0f; desk.keep() } else { drag = l.key; off += dy
                    val next = now.getOrNull(at + if (off > 0) 1 else -1); if (next != null && abs(off) > next.h * k * st.density * .6f) { val all = desk.lanes.toMutableList(); val a = all.indexOfFirst { it.key == l.key }; val b = all.indexOfFirst { it.key == next.key }; all[a] = next; all[b] = desk.lanes[a]; off -= sign(off) * next.h * k * st.density; desk.arrange(all) } } }) } } }
        val rows = rememberUpdatedState(lanes); val room2 = rememberUpdatedState(k); val sh2 = rememberUpdatedState(shelf)
        Canvas(Modifier.weight(1f).height((lanes.sumOf { it.h.toDouble() } * k).dp).clipToBounds().paint(desk, st, rows, room2, sh2).time(desk, st, scroll = scroll) { d, y -> var h = 0f; lanes.firstOrNull { h += it.h * k * st.density; y < h }?.let { l -> S.entries.firstOrNull { "S:${it.name}" == l.key }?.let { desk.edit(d, it) } } }) { val w = desk.win; val ppd = perDay(w); val today = st.today
            back(st, w, t, size.height); var y = 0f; val hot = desk.hover ?: desk.pick?.takeIf { it.first == it.last }?.first
            lanes.forEach { l -> val s = shelf[l.key]!!; val h = l.h * k * density; clipRect(top = y, bottom = y + h) { val o = l.over.takeIf { it.isNotEmpty() }?.let { shelf[it] }; if (o != null) series(o, w, y, h, if (o.trace == Trace.HEAT) Trace.DOTS else Trace.LINE, t.copy(glow = 0f), null, null, null, .6f, false, over(o, l, s, t))
                series(s, w, y, h, l.shape(s, t), t, tm, ty, hot, tint = l.color(s, t)); if (desk.marks && h > 40 * density && desk.found === shelf) found(s, shelf, w, y, h, t); val f = desk.ahead(shelf, s); fog(s, f, w, y, h, l.shape(s, t), t, today, tm, ty, l.color(s, t)); desk.plans.list.filter { it.shown }.forEach { b -> planned(s, b, desk.plans.led(b, s.key), w, y, h, t, b.id == desk.plans.active) } }; y += h; drawLine(t.line.copy(alpha = .6f), Offset(0f, y - .5f), Offset(size.width, y - .5f)) }
            front(desk, w, t, today, size.height)
        }
    } }

/** What lies behind every strip: weekends, months, events, days still to come. */
fun DrawScope.back(st: Store, w: Win, t: Theme, h: Float) { val ppd = perDay(w); val a = floor(w.from).toInt(); val b = ceil(w.to).toInt()
    drawRect(t.panel.copy(alpha = .5f))
    if (ppd > 5) for (d in a..b) if (Fmt.wd(d) >= 6) drawRect(t.ink.copy(alpha = .028f), Offset(x(w, d.toDouble()), 0f), Size(ppd, h))
    val f = x(w, st.today + 1.0); if (f < size.width) drawRect(t.bg.copy(alpha = .55f), Offset(max(0f, f), 0f), Size(size.width - max(0f, f), h))
    ticks(w, ppd, density * t.text).second.forEach { val xx = x(w, it.day.toDouble()); drawLine(t.line.copy(alpha = .7f), Offset(xx, 0f), Offset(xx, h)) }
    st.data.events.forEach { e -> val x0 = x(w, e.start.toDouble()); val x1 = x(w, (e.end ?: st.today) + 1.0); if (x1 > 0 && x0 < size.width) { drawRect(t.accent.copy(alpha = .07f), Offset(x0, 0f), Size(x1 - x0, h)); drawLine(t.accent.copy(alpha = .35f), Offset(x0, 0f), Offset(x0, h)) } } }
fun DrawScope.front(desk: Desk, w: Win, t: Theme, today: Int, h: Float) { val ppd = perDay(w)
    desk.held?.let { p -> listOf(x(w, p.first.toDouble()), x(w, p.last + 1.0)).let { (a, b) -> drawRect(t.ink.copy(alpha = .06f), Offset(a, 0f), Size(b - a, h)); listOf(a, b).forEach { drawLine(t.ink.copy(alpha = .6f), Offset(it, 0f), Offset(it, h), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))) } } }
    desk.pick?.let { p -> val x0 = x(w, p.first.toDouble()); val x1 = max(x0 + 1.5f, x(w, p.last + 1.0)); drawRect(t.accent.copy(alpha = if (p.first == p.last) .10f else .13f), Offset(x0, 0f), Size(x1 - x0, h)); if (p.first != p.last) listOf(x0, x1).forEach { drawLine(t.accent, Offset(it, 0f), Offset(it, h), 1.5f) } }
    val n = x(w, today + LocalTime.now().toSecondOfDay() / 86400.0); if (n in 0f..size.width) drawLine(t.accent, Offset(n, 0f), Offset(n, h), 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 4f)))
    desk.hover?.let { d -> val xx = x(w, d + .5); drawLine(t.ink.copy(alpha = .35f), Offset(xx, 0f), Offset(xx, h)) } }

@Composable private fun Header(st: Store, desk: Desk, l: Lane, s: Series, k: Float, m: Modifier, grab: (Float, Boolean) -> Unit) { val t = th; val i = remember { MutableInteractionSource() }; val hot by i.collectIsHoveredAsState(); var menu by remember { mutableStateOf(false) }; val g = rememberUpdatedState(grab)
    Box(m.background(if (hot || menu) t.panel else t.panel.copy(alpha = .75f)).hoverable(i).pointerInput(Unit) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(); if (e.type == PointerEventType.Press && e.buttons.isSecondaryPressed) menu = true } } }) {
        val d = desk.hover ?: desk.pick?.takeIf { it.first == it.last }?.first; val c = l.color(s, t); val last = s.v.indexOfLast { it.ok }; val soon = d != null && d > st.today; val v = if (soon) desk.plans.now?.let { desk.plans.led(it, s.key)?.invoke(d!!) }?.takeIf { it.ok } ?: st.shelf?.let { desk.ahead(it, s).mean(d!!) } ?: Double.NaN else if (d != null) s.at(d) else if (last >= 0) s.v[last] else Double.NaN
        Box(Modifier.width(3.dp).fillMaxHeight().background(c))
        val value = (if (soon && v.ok) "~ " else "") + s.show(v) + if (d != null) when (s.met(d)) { true -> "  \u2713"; else -> "" } else ""
        if (l.h * k < 42 * t.tall) Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) { Txt(s.label, ty.label, max = 1, m = Modifier.weight(1f)); if (!hot) Txt(value, ty.label, t.words(c), max = 1) }
        else Column(Modifier.fillMaxSize().padding(start = 12.dp, end = 8.dp), Arrangement.Center) { Txt(s.label, ty.label, t.dim, max = 1); Txt(value, if (l.h * k >= 88 * t.tall) ty.big else ty.head, c, max = 1) }
        if (hot || menu) Row(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp).background(t.panel), verticalAlignment = Alignment.CenterVertically) {
            Box { IconBtn(TRACE_ICON.getValue(l.shape(s, t)), "Track options for ${s.label}", size = 26.dp) { menu = true }; if (menu) LaneMenu(st, desk, l, s) { menu = false } }
            Box(Modifier.size(22.dp, 26.dp).pointerHoverIcon(PointerIcon(Cursor(Cursor.MOVE_CURSOR))).pointerInput(Unit) { detectDragGestures(onDragEnd = { g.value(0f, true) }, onDragCancel = { g.value(0f, true) }) { ch, o -> ch.consume(); g.value(o.y, false) } }, Alignment.Center) { Ico(Icons.Rounded.DragIndicator) } }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(5.dp).pointerHoverIcon(PointerIcon(Cursor(Cursor.S_RESIZE_CURSOR))).pointerInput(l.key) { detectDragGestures(onDragEnd = { desk.keep() }) { ch, o -> ch.consume(); desk.lane(l.key) { it.copy(h = (it.h + o.y / density / k).coerceIn(24f, 400f)) } } })
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(t.line.copy(alpha = .6f)))
        Box(Modifier.align(Alignment.CenterEnd).width(4.dp).fillMaxHeight().pointerHoverIcon(PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR))).pointerInput(Unit) { detectDragGestures(onDragEnd = { desk.keep() }) { ch, o -> ch.consume(); desk.headers = (desk.headers + o.x / density).coerceIn(120f, 360f) } })
    } }

/** A step where a stat settled at a new level, from the month before to six weeks after, a ring around days far out of line. */
private fun DrawScope.found(s: Series, sh: Shelf, w: Win, top: Float, h: Float, t: Theme) { val st = S.entries.firstOrNull { "S:${it.name}" == s.key } ?: return; val pad = min(h * .12f, 8.dp.toPx()); val ih = h - 2 * pad; fun y(v: Double) = top + pad + (1 - s.part(v).toFloat()) * ih
    val l = sh.finds.shift[st].orEmpty(); l.forEachIndexed { i, x -> val a = x(w, x.day.toDouble()); val b = x(w, min(x.day + 45, min(x.last, sh.e.today)) + 1.0); val z = x(w, max(x.day - 30.0, if (i == 0) 0.0 else l[i - 1].day.toDouble())); if (b > 0 && z < size.width) { val c = t.ink.copy(alpha = .5f); drawLine(c, Offset(z, y(x.before)), Offset(a, y(x.before)), 1.2f * density); drawLine(c, Offset(a, y(x.before)), Offset(a, y(x.after)), 1.2f * density); drawLine(c, Offset(a, y(x.after)), Offset(b, y(x.after)), 1.2f * density) } }
    if (grain(perDay(w)) == Grain.DAY) sh.finds.odd[st].orEmpty().forEach { o -> val xx = x(w, o.day + .5); if (xx in 0f..size.width) drawCircle(t.ink, 6 * density, Offset(xx, y(o.value)), style = Stroke(1.3f * density)) } }
/** The colour of a track laid over another: its own, or ink when both would look the same. */
private fun over(o: Series, l: Lane, s: Series, t: Theme) = t.cat(o.cat).let { if (it == l.color(s, t)) t.ink else it }
@Composable private fun LaneMenu(st: Store, desk: Desk, l: Lane, s: Series, close: () -> Unit) = Pop(close) { var more by remember { mutableStateOf(false) }; val shelf = st.shelf; if (more && shelf != null) Chooser(shelf, "Lay a track over ${s.label}", { it == l.over }, l.over.isNotEmpty()) { k -> desk.lane(l.key) { it.copy(over = if (it.over == k) "" else k) }; close() } else Column(Modifier.width(210.dp)) {
    Txt(s.label, ty.label, m = Modifier.padding(10.dp, 6.dp)); Trace.entries.forEach { r -> Pick(TRACE_NAME.getValue(r), TRACE_ICON.getValue(r), l.shape(s, th) == r) { desk.lane(l.key) { it.copy(trace = r) }; close() } }
    Rule(); Row(Modifier.padding(horizontal = 6.dp), Arrangement.spacedBy(2.dp)) { listOf("Small" to 34f, "Medium" to 54f, "Large" to 104f).forEach { (n, h) -> TextBtn(n) { desk.lane(l.key) { it.copy(h = h) }; close() } } }
    Row(Modifier.padding(10.dp, 6.dp), Arrangement.spacedBy(6.dp)) { th.cats.forEachIndexed { i, c -> Box(Modifier.size(20.dp).background(c, CircleShape).border(2.dp, if (l.tint == i) th.ink else Color.Transparent, CircleShape).press("${Cat.entries[i].label} colour", shape = CircleShape) { desk.lane(l.key) { it.copy(tint = if (it.tint == i) -1 else i) } }) } }
    Rule(); Pick(if (l.over.isEmpty()) "Lay another track over it" else "Over it: ${shelf?.get(l.over)?.label ?: ""}", Icons.Rounded.Layers, l.over.isNotEmpty()) { more = true }
    Pick("Move up", Icons.Rounded.KeyboardArrowUp) { desk.move(l.key, -1) }; Pick("Move down", Icons.Rounded.KeyboardArrowDown) { desk.move(l.key, 1) }
    Pick(if (l.pin) "Unpin" else "Pin to the top", Icons.Rounded.PushPin, l.pin) { desk.lane(l.key) { it.copy(pin = !it.pin) }; close() }; Pick("Hide track", Icons.Rounded.VisibilityOff) { desk.toggle(l.key); close() } } }

/** The list of everything that can be a track, with a search. */
@Composable fun Chooser(shelf: Shelf, hint: String, on: (String) -> Boolean, clear: Boolean = false, foot: @Composable () -> Unit = {}, f: (String) -> Unit) { var q by remember { mutableStateOf("") }; val scroll = rememberScrollState()
    Column(Modifier.width(290.dp).heightIn(max = 520.dp)) { Search(q, hint, Modifier.padding(6.dp)) { q = it }; if (clear) Txt("Choose it again to take it off.", ty.small, th.dim, Modifier.padding(horizontal = 10.dp))
        Box(Modifier.weight(1f, false)) { Column(Modifier.verticalScroll(scroll).padding(end = 8.dp)) { var head: String? = null; val l = shelf.keys.mapNotNull { shelf[it] }.filter { Speech.has(q, it.label, it.cat?.label) }.sortedBy { if (it.key.startsWith("O:")) 99 else it.cat?.ordinal ?: -1 }
            if (l.isEmpty()) Txt("Nothing is called that.", c = th.dim, m = Modifier.padding(10.dp))
            l.forEach { s -> val h = s.cat?.label ?: "Everything together"; if (h != head) { head = h; Txt(h, ty.small, th.dim, Modifier.padding(start = 10.dp, top = 10.dp, bottom = 2.dp)) }
                Row(Modifier.fillMaxWidth().press { f(s.key) }.padding(10.dp, 5.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Tickbox(on(s.key), th.cat(s.cat)); Txt(s.label, max = 1) } } }
            VerticalScrollbar(rememberScrollbarAdapter(scroll), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar()) }
        foot() } }
@Composable private fun TrackChooser(st: Store, desk: Desk, shelf: Shelf, close: () -> Unit) = Pop(close) { Chooser(shelf, "Find a track", { k -> desk.lanes.any { it.key == k } }, foot = { Rule(); Pick("Mark unusual days and lasting changes", Icons.Rounded.Flare, desk.marks) { desk.marks = !desk.marks; desk.keep() }; TextBtn("Back to the usual tracks", Icons.Rounded.RestartAlt) { desk.arrange(LANES); close() } }) { desk.toggle(it) } }

/** Everything there is, with the visible part marked. Drag the window, its edges, or click anywhere. */
@Composable private fun Overview(st: Store, desk: Desk, shelf: Shelf) { val t = th; val ty = ty; val tm = rememberTextMeasurer(64); val s = shelf.of(S.LIFE)
    Row(Modifier.fillMaxWidth().height((62 * t.tall.coerceAtMost(1.3f)).dp).background(t.panel)) {
        Row(Modifier.width(desk.names.dp).fillMaxHeight().padding(start = 6.dp), Arrangement.spacedBy(0.dp), Alignment.CenterVertically) { listOf("W" to 7, "M" to 31, "Q" to 92, "Y" to 366).forEach { (n, d) -> Box(Modifier.size(32.dp).press("Show the last $d days") { desk.recent(d) }, Alignment.Center) { Txt(if (Speech.ro) mapOf("W" to "S", "M" to "L", "Q" to "T", "Y" to "A").getValue(n) else n, ty.label, raw = true) } }; Box(Modifier.height(32.dp).press("Show everything") { desk.all() }.padding(horizontal = 8.dp), Alignment.Center) { Txt("All", ty.label) } }
        Canvas(Modifier.weight(1f).fillMaxHeight().padding(vertical = 6.dp).clipToBounds().pointerHoverIcon(PointerIcon.Hand).pointerInput(Unit) { awaitPointerEventScope { var mode = 0
            while (true) { val ev = awaitPointerEvent(); val c = ev.changes.first(); val all = Win(desk.low, max(st.today + 1.0, desk.win.to)); val d = dayAt(all, c.position.x, size.width.toFloat()); val w = desk.win; val edge = 6 * density * all.days / size.width
                when (ev.type) { PointerEventType.Press -> { mode = if (abs(d - w.from) < edge) 1 else if (abs(d - w.to) < edge) 2 else 3; if (mode == 3 && (d < w.from || d > w.to)) desk.glide(w.pan(d - (w.from + w.to) / 2)); c.consume() }
                    PointerEventType.Move -> if (c.pressed && mode > 0) { val dx = (c.position.x - c.previousPosition.x) * all.days / size.width; desk.look(when (mode) { 1 -> Win(min(w.from + dx, w.to - 1), w.to); 2 -> Win(w.from, max(w.to + dx, w.from + 1)); else -> w.pan(dx) }); c.consume() }
                    PointerEventType.Release -> mode = 0
                    PointerEventType.Scroll -> { val q = c.scrollDelta; if (abs(q.x) > abs(q.y) || desk.wheel == Wheel.SIDE) desk.look(w.pan((if (abs(q.x) > abs(q.y)) q.x else q.y) * w.days * .06)) else desk.zoomBy(1.18.pow(q.y.toDouble()), smooth = true) } } } } }) {
            val all = Win(desk.low, max(st.today + 1.0, desk.win.to)); val w = desk.win
            series(s, all, 0f, size.height, Trace.AREA, t.copy(glow = 0f, stroke = 1f), null, null, goal = false, alpha = .7f)
            ticks(all, perDay(all), density * t.text).second.forEach { drawLine(t.line, Offset(x(all, it.day.toDouble()), 0f), Offset(x(all, it.day.toDouble()), size.height)); word(tm, it.text, ty.small, t.dim, x(all, it.day.toDouble()) + 5, 1f) }
            val a = x(all, w.from); val b = x(all, w.to); drawRect(t.panel.copy(alpha = .62f), Offset.Zero, Size(max(0f, a), size.height)); drawRect(t.panel.copy(alpha = .62f), Offset(b, 0f), Size(max(0f, size.width - b), size.height))
            drawRoundRect(t.accent, Offset(a, .5f), Size(max(3f, b - a), size.height - 1), CornerRadius(min(t.corner, 8f)), Stroke(1.5f)); listOf(a, b).forEach { drawRoundRect(t.accent, Offset(it - 2, size.height * .3f), Size(4f, size.height * .4f), CornerRadius(2f)) }
        }
        Row(Modifier.fillMaxHeight().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) { IconBtn(Icons.Rounded.ChevronLeft, "Earlier (Page Up)", size = 34.dp) { desk.panBy(-.6) }; IconBtn(Icons.Rounded.ChevronRight, "Later (Page Down)", size = 34.dp) { desk.panBy(.6) }
            IconBtn(when (desk.wheel) { Wheel.ZOOM -> Icons.Rounded.ZoomIn; Wheel.SIDE -> Icons.Rounded.SwapHoriz; Wheel.TRACKS -> Icons.Rounded.SwapVert }, "The mouse wheel ${desk.wheel.label.lowercase()}. Click to change", size = 34.dp, tint = t.accent) { desk.wheel = Wheel.entries[(desk.wheel.ordinal + 1) % 3]; desk.keep() } }
    } }

/** Painting the future: while a plan is open, dragging to the right of now sets values instead of selecting days. */
private fun Modifier.paint(desk: Desk, st: Store, lanes: State<List<Lane>>, k: State<Float>, shelf: State<Shelf>) = pointerInput(Unit) { awaitPointerEventScope { var lane: Lane? = null; var top = 0f; var last: Pair<Int, Double>? = null; var stroke = false
    while (true) { val ev = awaitPointerEvent(PointerEventPass.Initial); val c = ev.changes.first(); val b = desk.plans.now; val d = floor(dayAt(desk.win, c.position.x, size.width.toFloat())).toInt(); val from = max(b?.made ?: 0, st.today)
        if (ev.type == PointerEventType.Press && b != null && ev.buttons.isPrimaryPressed && !ev.keyboardModifiers.isShiftPressed && d > from) { var y = 0f; lane = lanes.value.firstOrNull { l -> val hh = l.h * k.value * density; if (c.position.y < y + hh) { top = y; true } else { y += hh; false } }?.takeIf { l -> PLANNABLE.any { "S:${it.name}" == l.key } }; last = null; stroke = false }
        val l = lane; val s = l?.let { shelf.value[it.key] }
        if (l != null && s != null && b != null && c.pressed && (ev.type == PointerEventType.Press || ev.type == PointerEventType.Move)) { val h = l.h * k.value * density; val pad = min(h * .12f, 8 * density); val key = S.entries.first { "S:${it.name}" == l.key }; val raw = s.lo + (1 - (c.position.y - top - pad) / (h - 2 * pad)).coerceIn(0f, 1f) * (s.hi - s.lo); val step = stepOf(key); val v = ((raw / step).roundToLong() * step).coerceIn(s.lo, s.hi); val day = d.coerceIn(from + 1, b.made + 170); val was = last
            var n: Branch = b; if (ev.keyboardModifiers.isAltPressed) for (q in min(was?.first ?: day, day)..max(was?.first ?: day, day)) n = n.put(q, key, null) else if (was == null || was.first == day) n = n.put(day, key, v) else for (q in min(was.first, day)..max(was.first, day)) n = n.put(q, key, was.second + (v - was.second) * (q - was.first) / (day - was.first))
            if (n != b) { desk.plans.put(n, !stroke); stroke = true }; last = day to v; desk.hover = day; c.consume() }
        if (ev.type == PointerEventType.Release && lane != null) { lane = null; last = null; c.consume() } } } }
