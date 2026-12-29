package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import java.awt.Cursor
import kotlin.math.*

val Event.title get() = name.ifBlank { type }
/** Overlapping events go on separate rows. */
fun rows(l: List<Event>, today: Int): List<Pair<Event, Int>> { val end = ArrayList<Int>(); return l.sortedBy { it.start }.map { e -> val last = e.end ?: max(today, e.start); var r = end.indexOfFirst { it < e.start }; if (r < 0) { r = end.size; end.add(last) } else end[r] = last; e to r } }

/** The strip of events above the tracks. Drag one to move it, drag its edges to change it, double-click an empty spot for a new one. */
@Composable fun EventStrip(st: Store, desk: Desk, m: Modifier) { val t = th; val ty = ty; val tm = rememberTextMeasurer(64); var draft by remember { mutableStateOf<Event?>(null) }; var cursor by remember { mutableStateOf(Cursor.DEFAULT_CURSOR) }
    val list = rows(st.data.events.map { if (it.id == draft?.id) draft!! else it }, st.today); val n = min(3, max(1, (list.maxOfOrNull { it.second } ?: 0) + 1)); val rowH = 20 * t.text; val live = rememberUpdatedState(list)
    Canvas(m.height((rowH * n + 6).dp).background(t.panel.copy(alpha = .5f)).clipToBounds().pointerHoverIcon(PointerIcon(Cursor(cursor))).pointerInput(Unit) { awaitPointerEventScope { var grab: Event? = null; var mode = 0; var from = 0.0; var moved = false; var lastTap = 0L
        fun hit(p: Offset): Pair<Event, Int>? { val w = desk.win; fun px(d: Double) = ((d - w.from) * size.width / w.days).toFloat()
            return live.value.lastOrNull { (e, r) -> r == ((p.y - 3) / (rowH * density)).toInt() && p.x in px(e.start.toDouble()) - 3..max(px(e.start.toDouble()) + 14, px((e.end ?: st.today) + 1.0)) + 3 }?.let { (e, _) -> val a = px(e.start.toDouble()); val b = px((e.end ?: st.today) + 1.0); e to if (p.x < a + 6 && b - a > 20) 1 else if (e.end != null && p.x > b - 6 && b - a > 20) 2 else 3 } }
        while (true) { val ev = awaitPointerEvent(); val c = ev.changes.first(); val w = desk.win; val d = dayAt(w, c.position.x, size.width.toFloat())
            when (ev.type) {
                PointerEventType.Press -> { val h = hit(c.position); grab = h?.first; mode = h?.second ?: 0; from = d; moved = false; if (h == null) { if (c.uptimeMillis - lastTap < 350) desk.newEvent(floor(d).toInt()..floor(d).toInt()); lastTap = c.uptimeMillis }; c.consume() }
                PointerEventType.Move -> { desk.hover = floor(d).toInt(); val g = grab
                    if (g != null && c.pressed) { val by = (d - from).roundToInt(); if (by != 0 || moved) { moved = true; draft = when (mode) { 1 -> g.copy(start = min(g.start + by, g.end ?: st.today)); 2 -> g.copy(end = max(g.end!! + by, g.start)); else -> g.copy(start = g.start + by, end = g.end?.plus(by)) } } }
                    else cursor = when (hit(c.position)?.second) { 1, 2 -> Cursor.E_RESIZE_CURSOR; 3 -> Cursor.HAND_CURSOR; else -> Cursor.DEFAULT_CURSOR } }
                PointerEventType.Release -> { val g = grab; val x = draft; if (g != null) { if (moved && x != null) st.edit { a -> a.copy(events = a.events.map { if (it.id == x.id) x else it }) } else { desk.openEvent(g); desk.pick = g.start..(g.end ?: max(st.today, g.start)) } }; grab = null; draft = null }
                PointerEventType.Scroll -> desk.zoomBy(1.18.pow(c.scrollDelta.y.toDouble()), d)
                PointerEventType.Exit -> desk.hover = null } } } }) {
        val w = desk.win; if (list.isEmpty()) word(tm, "Double-click here to mark an event: exams, a trip, an illness", ty.small, t.dim.copy(alpha = .7f), 10f, size.height / 2, middle = true)
        list.forEach { (e, r) -> if (r < 3) { val a = x(w, e.start.toDouble()); val b = max(a + 6, x(w, (e.end ?: st.today) + 1.0)); if (b > 0 && a < size.width) { val y = 3 + r * rowH * density; val h = (rowH - 3) * density; val on = desk.event?.id == e.id; val c = if (e.experiment) t.cats[4] else t.accent
            drawRoundRect(c.copy(alpha = if (on) .75f else .3f), Offset(a, y), Size(b - a, h), CornerRadius(min(t.corner, 6f) * density)); if (e.experiment) drawRoundRect(c, Offset(a, y), Size(b - a, h), CornerRadius(min(t.corner, 6f) * density), Stroke(1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f))))
            word(tm, e.title, ty.small, t.ink, max(a, 0f) + 6, y + h / 2, max = min(b, size.width) - max(a, 0f) - 10, middle = true) } } }
        drawLine(t.line, Offset(0f, size.height - .5f), Offset(size.width, size.height - .5f)) } }

@Composable fun EventEditor(st: Store, desk: Desk, first: Event) { var e by remember(first.id) { mutableStateOf(first) }; val old = st.data.events.any { it.id == first.id }; val t = th
    fun close() { desk.event = null }
    Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (old) "Event" else "New event", ty.head, m = Modifier.weight(1f)); IconBtn(Icons.Rounded.Close, "Close", f = ::close) }
    Labeled("Name") { Entry(e.name, e.type, Modifier.fillMaxWidth(), focus = !old, name = "Name of the event") { e = e.copy(name = it.trim().take(80)) } }
    Labeled("Kind") { Choice((st.data.eventTypes + e.type).distinct(), e.type, { it }) { e = e.copy(type = it) } }
    Pair2(Modifier.fillMaxWidth(), t.tall > 1.15f, { w -> Labeled("First day", w) { DateBox(e.start, st.today, name = "First day") { d -> if (d != null) e = e.copy(start = d, end = e.end?.let { max(it, d) }) } } }, { w -> Labeled("Last day", w) { DateBox(e.end, st.today, none = "Still going", name = "Last day") { d -> e = e.copy(end = d?.let { max(it, e.start) }) } } })
    Switch("Count these days in averages", e.include, note = "Off keeps unusual days from bending your usual numbers.") { e = e.copy(include = it) }
    if (!e.experiment) Switch("Pause streaks on these days", e.pauses, note = "A missed day in here doesn't end a streak.") { e = e.copy(pause = it) }
    Switch("This is an experiment", e.experiment, note = "Compares one stat with the two weeks before, after 14 days.") { on -> e = e.copy(experiment = on, metric = if (on && e.metric.isEmpty()) S.MOOD.name else e.metric) }
    if (e.experiment) Labeled("Stat to watch") { val l = S.entries.filter { it.dir != 0 && st.data.shows(it) }; Choice(l, l.firstOrNull { it.name == e.metric } ?: S.MOOD, { it.name2 }) { e = e.copy(metric = it.name) } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { MainBtn(if (old) "Save" else "Add event", Icons.Rounded.Check, on = !old || e != first) { st.edit { a -> a.copy(events = if (old) a.events.map { if (it.id == e.id) e else it } else a.events + e) }; close() }
        if (old) TextBtn("Delete", Icons.Rounded.DeleteOutline) { st.edit { a -> a.copy(events = a.events.filter { it.id != e.id }) }; close() } }
    val r = st.snap?.w?.events?.firstOrNull { it.ev.id == first.id }; if (r != null && r.ev == first) { Rule(); Txt("What happened to your Life Score", ty.label); fun n(v: Double) = if (v.ok) Fmt.n0(v) else "–"
        val back = remember(st.snap, first.id) { st.snap?.e?.rebound(S.LIFE, first.start) }; if (back != null) Txt("The two weeks before were unusually ${if (back.far < 0) "low" else "high"}. About ${Fmt.signed(back.came)} of any change would have come by itself.", ty.small, tone(3))
        Fact("Two weeks before", n(r.before)); Fact("During", n(r.during), senseColor(if (!r.change.ok || abs(r.change) < 1) 0 else sign(r.change).toInt())); Fact("Two weeks after", n(r.after)); if (r.bounce.isNotEmpty()) Fact("Back to normal after", r.bounce); if (r.usual.ok && r.ev.type != "Other") Fact("Usual effect of ${r.ev.type.lowercase()}", Fmt.signed(r.usual))
        if (r.verdict.isNotEmpty()) { val m = S.entries.firstOrNull { it.name == r.ev.metric }; Txt("Experiment: ${r.verdict}", ty.label, senseColor(if (r.verdict == "Helped") 1 else if (r.verdict == "Made it worse") -1 else 0)); if (m != null && r.exp.ok && r.base.ok) Txt("${m.label}: ${Fmt.stat(m, r.base)} before, ${Fmt.stat(m, r.exp)} during.", ty.small, t.dim) } } }
