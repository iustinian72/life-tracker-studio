package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** One habit in numbers. Strength grows with every day it is done and forgives a single miss, along the curve habits were found to follow (Lally and others, 2010). */
class HabitFacts(e: Engine, val slot: Int) { private val on = (0 until e.n).filter { e.habitNames[slot][it].isNotBlank() && (e.logged[it] || e.habitDone[slot][it]) }; val days = on.size
    val done = on.count { e.habitDone[slot][it] }; val month = on.filter { it > e.ti - 30 }.let { l -> if (l.isEmpty()) Double.NaN else l.count { e.habitDone[slot][it] }.toDouble() / l.size }
    /** A day not ticked yet doesn't break today's streak. */ val streak = e.habitStreak[slot].let { s -> if (e.n == 0) 0 else if (e.habitDone[slot][e.ti]) s[e.ti] else if (e.ti > 0) s[e.ti - 1] else 0 }; val best = e.habitStreak[slot].maxOrNull() ?: 0
    val strength: Double = on.filter { it < e.ti || e.habitDone[slot][it] }.fold(0.0) { a, i -> a + ((if (e.habitDone[slot][i]) 1.0 else 0.0) - a) * .05 } * 100
    val week = (1..7).map { w -> on.filter { e.wd[it] == w }.let { l -> if (l.isEmpty()) Double.NaN else l.count { e.habitDone[slot][it] }.toDouble() / l.size } } }

fun AppData.renameHabit(slot: Int, name: String, today: Int): AppData { val last = habitNames.filter { it.slot == slot && it.date <= today }.maxByOrNull { it.date } ?: return this; return copy(habitNames = habitNames.map { if (it === last) it.copy(name = name) else it }) }
/** A slot nobody used is best; else one whose habit has ended. null when all twenty are taken. */
fun AppData.endHabit(slot: Int, today: Int) = copy(habitNames = habitNames.filterNot { it.slot == slot && it.date >= today } + NameChange(today, slot, ""))

/** Every day of every habit, on the same scale as the timeline, and each habit in a card below. */
@Composable fun HabitDays(st: Store, desk: Desk, shelf: Shelf, l: List<Int>, facts: Map<Int, HabitFacts>, sel: Int?, day: Int, m: Modifier, look: (Int) -> Unit) { val t = th; val e = shelf.e; val a = st.data; val scroll = rememberScrollState(); val rowH = 38 * t.dense * t.tall
    Column(m.padding(bottom = 16.dp).tile(t.panel, t.line).padding(6.dp)) { val side = if (narrow) (LocalRoom.current * .46f * t.tall).dp else (430 * t.tall).dp
        Row(Modifier.fillMaxWidth().height((52 * t.tall).dp)) { Row(Modifier.width(side).fillMaxHeight().padding(start = 16.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Turn the wheel to zoom", ty.small, t.dim, Modifier.weight(1f), 1); (if (narrow) listOf("Streak" to 56) else listOf("30 days" to 62, "Streak" to 56, "Strength" to 66)).forEach { (n, w) -> Box(Modifier.width((w * t.tall).dp), Alignment.CenterEnd) { Txt(n, ty.tiny, t.dim) } } }; Ruler(st, desk, Modifier.weight(1f).fillMaxHeight()) }
        Column(Modifier.weight(1f).verticalScroll(scroll)) {
            Row { Column(Modifier.width(side)) { l.forEach { s -> val f = facts.getValue(s); key(s) { Row(Modifier.fillMaxWidth().height(rowH.dp).background(if (s == sel) t.cat(Cat.HABITS).copy(alpha = .14f) else Color.Transparent).press("Habit ${a.habitName(s, day)}") { look(s) }.padding(start = 12.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    val on = s in st.day(st.today).habits; Box(Modifier.size(28.dp).press("Tick it in the log", st.canLog(st.today)) { desk.logTo(Cat.HABITS.name) }, Alignment.Center) { Tickbox(on, t.cat(Cat.HABITS)) }; Spacer(Modifier.width(6.dp)); Txt(a.habitName(s, day), if (s == sel) ty.label else ty.body, m = Modifier.weight(1f), max = 1)
                    if (!narrow) Box(Modifier.width((62 * t.tall).dp), Alignment.CenterEnd) { Txt(Fmt.pct(f.month), ty.small) }; Box(Modifier.width((56 * t.tall).dp), Alignment.CenterEnd) { Txt("${f.streak}", ty.small, if (f.streak >= 7) t.accent else t.ink) }; if (!narrow) Box(Modifier.width((66 * t.tall).dp).padding(start = 14.dp), Alignment.CenterEnd) { Box(Modifier.fillMaxWidth().height(6.dp).background(t.sunk, corner())) { Box(Modifier.fillMaxWidth((f.strength / 100).toFloat().coerceIn(.01f, 1f)).fillMaxHeight().background(t.cat(Cat.HABITS), corner())) } } } } } }
                if (l.isNotEmpty()) Canvas(Modifier.weight(1f).height((rowH * l.size).dp).clipToBounds().pointerInput(l) { awaitPointerEventScope { while (true) { val ev = awaitPointerEvent(PointerEventPass.Initial); val c = ev.changes.first(); if (ev.type == PointerEventType.Press && ev.buttons.isPrimaryPressed && !ev.keyboardModifiers.isShiftPressed && size.width / desk.win.days >= 9 * density) { val d = floor(dayAt(desk.win, c.position.x, size.width.toFloat())).toInt(); val s = l.getOrNull((c.position.y / (rowH * density)).toInt()); if (s != null && st.canLog(d)) { look(s); desk.logTo(Cat.HABITS.name, d); c.consume() } } } } }.time(desk, st, scroll = scroll)) { val w = desk.win; val ppd = perDay(w); back(st, w, t, size.height)
                    l.forEachIndexed { i, s -> val y = i * rowH * density; val h = rowH * density; for (d in max(e.first, floor(w.from).toInt())..min(st.today, ceil(w.to).toInt())) { if (a.habitName(s, d).isBlank()) continue; val on = s in st.day(d).habits; val b = min(ppd - 1.5f, h * .62f).coerceAtLeast(1f); val cx = x(w, d + .5); if (on) drawRoundRect(t.cat(Cat.HABITS), Offset(cx - b / 2, y + h / 2 - h * .31f), Size(b, h * .62f), CornerRadius(min(b / 3, min(t.corner, 5f)))) else if (d in a.days && ppd > 7) drawCircle(t.dim.copy(alpha = .5f), 1.5f * density, Offset(cx, y + h / 2)) }
                        drawLine(t.line.copy(alpha = .5f), Offset(0f, y + h), Offset(size.width, y + h)) }; front(desk, w, t, st.today, size.height) } }
            if (l.isNotEmpty()) { val per = (LocalRoom.current / 270).toInt().coerceIn(1, 6); Column(Modifier.padding(16.dp, 14.dp), Arrangement.spacedBy(12.dp)) { Txt("At a glance", ty.title); l.chunked(per).forEach { r -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { r.forEach { s -> HabitTile(a.habitName(s, day), facts.getValue(s), s == sel, Modifier.weight(1f)) { look(s) } }; repeat(per - r.size) { Spacer(Modifier.weight(1f)) } } } } } } } }
/** One habit in a card: how often lately, the streak against the record, and the best weekday. */
@Composable private fun HabitTile(name: String, f: HabitFacts, on: Boolean, m: Modifier, go: () -> Unit) { val t = th; val c = t.cat(Cat.HABITS); val top = f.week.withIndex().filter { it.value.ok }.maxByOrNull { it.value }; Row(m.background(t.ink.copy(alpha = .045f), corner()).then(if (on) Modifier.border(1.5.dp, c, corner()) else Modifier).press("Look at $name", f = go).padding(16.dp, 14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Box(Modifier.size((64 * t.tall).dp), Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val w = 6 * density; val o = Offset(w / 2, w / 2); val b = Size(size.width - w, size.height - w); val k = if (f.month.ok) f.month.toFloat() else 0f; drawArc(t.ink.copy(alpha = .1f), 0f, 360f, false, o, b, style = Stroke(w)); if (k > 0) drawArc(c, -90f, 360 * k, false, o, b, style = Stroke(w, cap = StrokeCap.Round)) }; Txt(if (f.month.ok) Fmt.pct(f.month) else "–", ty.label, max = 1) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Txt(name, ty.label, max = 1); Txt("${days(f.streak)} in a row, best ${f.best}", ty.small, if (f.streak >= 7) t.accent else t.dim, max = 1); if (top != null) Txt("Easiest on ${Fmt.WDL[top.index]}", ty.small, t.dim, max = 1) } } }

@Composable fun HabitDetail(st: Store, desk: Desk, shelf: Shelf, f: HabitFacts, name: String, day: Int) { val t = th; val ty = ty; val tm = rememberTextMeasurer(32); val ins = st.snap!!.ins; val quoted = "\u201C$name\u201D"
    @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.fillMaxWidth().padding(16.dp, 8.dp), Arrangement.spacedBy(36.dp), Arrangement.spacedBy(16.dp)) {
        Column(Modifier.width(300.dp), Arrangement.spacedBy(6.dp)) { Entry(st.draft["habit:${f.slot}"] ?: name, "Name", Modifier.fillMaxWidth(), { if (it.isBlank()) "A habit needs a name" else null }, st = ty.head, name = "Name of the habit") { n -> st.draft.put("habit:${f.slot}", "Name of the habit", name, n.trim()) { it.renameHabit(f.slot, n.trim().take(60), day) } }
            Fact("Done", "${f.done} of ${days(f.days)}"); Fact("Longest streak", days(f.best)); Fact("Strength", "${Fmt.n0(f.strength)} of 100"); Txt("Strength grows a little with every day you do it and barely moves when you miss one.", ty.small, t.dim)
            SelfRow(st, f.slot)
            Row { IconBtn(Icons.Rounded.KeyboardArrowUp, "Move up") { st.edit { it.moveHabit(f.slot, -1, day) } }; IconBtn(Icons.Rounded.KeyboardArrowDown, "Move down") { st.edit { it.moveHabit(f.slot, 1, day) } }; IconBtn(Icons.AutoMirrored.Rounded.ShowChart, "Show on the timeline") { if (desk.lanes.none { it.key == "H:${f.slot}" }) desk.toggle("H:${f.slot}"); desk.page = Page.TIMELINE }; IconBtn(Icons.Rounded.StopCircle, "End this habit today. Past days are kept.") { st.edit { it.endHabit(f.slot, day) } } } }
        Column(Modifier.width((250 * t.tall).dp), Arrangement.spacedBy(6.dp)) { Txt("By weekday", ty.label); Canvas(Modifier.fillMaxWidth().height(96.dp)) { val w = size.width / 7; val b = 16.dp.toPx() * t.text; f.week.forEachIndexed { i, v -> val h = (if (v.ok) v.toFloat() else 0f) * (size.height - b * 2); drawRoundRect(t.sunk, Offset(i * w + 3, b), Size(w - 6, size.height - b * 2), CornerRadius(3f)); drawRoundRect(t.cat(Cat.HABITS), Offset(i * w + 3, size.height - b - h), Size(w - 6, h), CornerRadius(3f)); word(tm, Fmt.WD[i].take(2), ty.tiny, t.dim, i * w + w / 2, size.height - b, .5f); if (v.ok) word(tm, Fmt.pct(v), ty.tiny, t.ink, i * w + w / 2, 0f, .5f) } } }
        Column(Modifier.weight(1f).widthIn(min = 260.dp), Arrangement.spacedBy(4.dp)) { Txt("What it goes with", ty.label); ins.groups.firstOrNull { f.slot in it.slots }?.let { Txt(it.text, ty.small) }; val laws = (ins.habitLaws + ins.anchors + ins.habitPairs).filter { quoted in it.text }.take(5); if (laws.isEmpty()) Txt("Nothing clear yet. Most links need two or three months of days, some done and some missed.", ty.small, t.dim) else laws.forEach { x -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Box(Modifier.padding(top = 5.dp).size(8.dp).background(senseColor(x.good), androidx.compose.foundation.shape.CircleShape)); Txt(x.text, ty.small) } } } } }
