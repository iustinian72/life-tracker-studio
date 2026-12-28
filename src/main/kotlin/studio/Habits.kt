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
fun AppData.addHabit(name: String, today: Int): AppData? { val free = (0 until HABIT_SLOTS).filter { s -> habitName(s, today).isBlank() }; val s = free.firstOrNull { f -> habitNames.none { it.slot == f && it.name.isNotBlank() } } ?: free.firstOrNull() ?: return null
    return copy(habitNames = habitNames.filterNot { it.slot == s && it.date >= today } + NameChange(if (habitNames.none { it.slot == s } && today <= start) BASE else today, s, name)) }
fun AppData.endHabit(slot: Int, today: Int) = copy(habitNames = habitNames.filterNot { it.slot == slot && it.date >= today } + NameChange(today, slot, ""))

@Composable fun HabitsPage(st: Store, desk: Desk) { val t = th; val shelf = st.shelf ?: return; val e = shelf.e; val a = st.data; val day = max(st.today, a.start.coerceAtMost(st.today)); val l = a.habitSlots(day); var open by remember { mutableStateOf<Int?>(null) }; val sel = open?.takeIf { it in l } ?: l.firstOrNull(); val scroll = rememberScrollState(); val rowH = 38 * t.dense
    val facts = remember(shelf, l) { l.associateWith { HabitFacts(e, it) } }
    Column(Modifier.fillMaxSize()) { val side = 430.dp
        Row(Modifier.fillMaxWidth().height(46.dp)) { Row(Modifier.width(side).fillMaxHeight().padding(start = 16.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Habits", ty.head, m = Modifier.weight(1f)); listOf("30 days" to 62, "Streak" to 56, "Strength" to 66).forEach { (n, w) -> Box(Modifier.width(w.dp), Alignment.CenterEnd) { Txt(n, ty.tiny, t.dim) } } }; Ruler(st, desk, Modifier.weight(1f).fillMaxHeight()) }
        Column(Modifier.weight(1f).verticalScroll(scroll)) {
            Row { Column(Modifier.width(side)) { l.forEach { s -> val f = facts.getValue(s); key(s) { Row(Modifier.fillMaxWidth().height(rowH.dp).background(if (s == sel) t.cat(Cat.HABITS).copy(alpha = .14f) else Color.Transparent).press("Habit ${a.habitName(s, day)}") { open = s }.padding(start = 12.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    val on = s in st.day(st.today).habits; Box(Modifier.size(28.dp).press("Tick today", st.canLog(st.today)) { st.setDay(st.today) { it.copy(habits = if (on) it.habits - s else it.habits + s) } }, Alignment.Center) { Tickbox(on, t.cat(Cat.HABITS)) }; Spacer(Modifier.width(6.dp)); Txt(a.habitName(s, day), if (s == sel) ty.label else ty.body, m = Modifier.weight(1f), max = 1)
                    Box(Modifier.width(62.dp), Alignment.CenterEnd) { Txt(Fmt.pct(f.month), ty.small) }; Box(Modifier.width(56.dp), Alignment.CenterEnd) { Txt("${f.streak}", ty.small, if (f.streak >= 7) t.accent else t.ink) }; Box(Modifier.width(66.dp).padding(start = 14.dp), Alignment.CenterEnd) { Box(Modifier.fillMaxWidth().height(6.dp).background(t.sunk, corner())) { Box(Modifier.fillMaxWidth((f.strength / 100).toFloat().coerceIn(.01f, 1f)).fillMaxHeight().background(t.cat(Cat.HABITS), corner())) } } } } } }
                if (l.isNotEmpty()) Canvas(Modifier.weight(1f).height((rowH * l.size).dp).clipToBounds().pointerInput(l) { awaitPointerEventScope { while (true) { val ev = awaitPointerEvent(PointerEventPass.Initial); val c = ev.changes.first(); if (ev.type == PointerEventType.Press && ev.buttons.isPrimaryPressed && !ev.keyboardModifiers.isShiftPressed && size.width / desk.win.days >= 9 * density) { val d = floor(dayAt(desk.win, c.position.x, size.width.toFloat())).toInt(); val s = l.getOrNull((c.position.y / (rowH * density)).toInt()); if (s != null && st.canLog(d)) { open = s; st.setDay(d) { it.copy(habits = if (s in it.habits) it.habits - s else it.habits + s) }; c.consume() } } } } }.time(desk, st, scroll = scroll)) { val w = desk.win; val ppd = perDay(w); back(st, w, t, size.height)
                    l.forEachIndexed { i, s -> val y = i * rowH * density; val h = rowH * density; for (d in max(e.first, floor(w.from).toInt())..min(st.today, ceil(w.to).toInt())) { if (a.habitName(s, d).isBlank()) continue; val on = s in st.day(d).habits; val b = min(ppd - 1.5f, h * .62f).coerceAtLeast(1f); val cx = x(w, d + .5); if (on) drawRoundRect(t.cat(Cat.HABITS), Offset(cx - b / 2, y + h / 2 - h * .31f), Size(b, h * .62f), CornerRadius(min(b / 3, min(t.corner, 5f)))) else if (d in a.days && ppd > 7) drawCircle(t.dim.copy(alpha = .5f), 1.5f * density, Offset(cx, y + h / 2)) }
                        drawLine(t.line.copy(alpha = .5f), Offset(0f, y + h), Offset(size.width, y + h)) }; front(desk, w, t, st.today, size.height) } }
            Row(Modifier.padding(16.dp, 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { var x by remember { mutableStateOf("") }; val left = HABIT_SLOTS - l.size; if (left > 0) { Field(x, if (l.isEmpty()) "Your first habit, like Read 10 pages" else "Another habit", Modifier.width(300.dp), Icons.Rounded.Add, done = { if (x.isNotBlank()) { st.edit { it.addHabit(x.trim().take(60), day) ?: it }; x = "" } }) { x = it }; MainBtn("Add", on = x.isNotBlank()) { if (x.isNotBlank()) { st.edit { it.addHabit(x.trim().take(60), day) ?: it }; x = "" } }; Txt(if (l.isEmpty()) "Small and clear works best." else "$left of $HABIT_SLOTS places left", ty.small, t.dim) } else Txt("All $HABIT_SLOTS places are taken. End a habit to make room.", ty.small, t.dim) }
            if (l.size < 4) Row(Modifier.padding(start = 16.dp, bottom = 12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Txt("Ideas:", ty.small, t.dim); listOf("Read 10 pages", "No phone in bed", "Stretch", "Plan tomorrow", "Walk outside", "Tidy for 5 minutes").filter { n -> l.none { a.habitName(it, day) == n } }.take(5).forEach { n -> Chip(n, false) { st.edit { it.addHabit(n, day) ?: it } } } }
            if (sel != null) { Rule(); HabitDetail(st, desk, shelf, facts.getValue(sel), a.habitName(sel, day), day) } } } }

@Composable private fun HabitDetail(st: Store, desk: Desk, shelf: Shelf, f: HabitFacts, name: String, day: Int) { val t = th; val ty = ty; val tm = rememberTextMeasurer(32); val ins = st.snap!!.ins; val quoted = "\u201C$name\u201D"
    Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp), Arrangement.spacedBy(36.dp)) {
        Column(Modifier.width(300.dp), Arrangement.spacedBy(6.dp)) { Entry(name, "Name", Modifier.fillMaxWidth(), { if (it.isBlank()) "A habit needs a name" else null }, st = ty.head, name = "Name of the habit") { n -> st.edit { it.renameHabit(f.slot, n.trim().take(60), day) } }
            Fact("Done", "${f.done} of ${days(f.days)}"); Fact("Longest streak", days(f.best)); Fact("Strength", "${Fmt.n0(f.strength)} of 100"); Txt("Strength grows a little with every day you do it and barely moves when you miss one.", ty.small, t.dim)
            Row { IconBtn(Icons.Rounded.KeyboardArrowUp, "Move up") { st.edit { it.moveHabit(f.slot, -1, day) } }; IconBtn(Icons.Rounded.KeyboardArrowDown, "Move down") { st.edit { it.moveHabit(f.slot, 1, day) } }; IconBtn(Icons.AutoMirrored.Rounded.ShowChart, "Show on the timeline") { if (desk.lanes.none { it.key == "H:${f.slot}" }) desk.toggle("H:${f.slot}"); desk.page = Page.TIMELINE }; IconBtn(Icons.Rounded.StopCircle, "End this habit today. Past days are kept.") { st.edit { it.endHabit(f.slot, day) } } } }
        Column(Modifier.width(220.dp), Arrangement.spacedBy(6.dp)) { Txt("By weekday", ty.label); Canvas(Modifier.fillMaxWidth().height(96.dp)) { val w = size.width / 7; val b = 16.dp.toPx() * t.text; f.week.forEachIndexed { i, v -> val h = (if (v.ok) v.toFloat() else 0f) * (size.height - b * 2); drawRoundRect(t.sunk, Offset(i * w + 3, b), Size(w - 6, size.height - b * 2), CornerRadius(3f)); drawRoundRect(t.cat(Cat.HABITS), Offset(i * w + 3, size.height - b - h), Size(w - 6, h), CornerRadius(3f)); word(tm, Fmt.WD[i].take(2), ty.tiny, t.dim, i * w + w / 2, size.height - b, .5f); if (v.ok) word(tm, Fmt.pct(v), ty.tiny, t.ink, i * w + w / 2, 0f, .5f) } } }
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { Txt("What it goes with", ty.label); val laws = (ins.habitLaws + ins.anchors + ins.habitPairs).filter { quoted in it.text }.take(5); if (laws.isEmpty()) Txt("Nothing clear yet. This fills in once there are enough days with and without it.", ty.small, t.dim) else laws.forEach { x -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Box(Modifier.padding(top = 5.dp).size(8.dp).background(senseColor(x.good), androidx.compose.foundation.shape.CircleShape)); Txt(x.text, ty.small) } } } } }
