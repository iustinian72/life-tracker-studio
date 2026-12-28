package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*

/** One day, everything about it, every value open to change. */
@Composable fun DayCard(st: Store, desk: Desk, shelf: Shelf, d: Int) = CompositionLocalProvider(LocalChain provides remember(d) { Chain() }) { DayRows(st, desk, shelf, d) }
@Composable private fun DayRows(st: Store, desk: Desk, shelf: Shelf, d: Int) { val t = th; val e = shelf.e; val l = st.day(d); val a = st.data
    Row(verticalAlignment = Alignment.CenterVertically) { IconBtn(Icons.Rounded.ChevronLeft, "Day before") { desk.goTo(d - 1) }; Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Txt("${Fmt.WDL[Fmt.wd(d) - 1]}${if (d == st.today) ", today" else ""}", ty.head); Txt("${d.date().dayOfMonth} ${Fmt.month(d)}", ty.small, t.dim) }; IconBtn(Icons.Rounded.ChevronRight, "Day after") { desk.goTo(d + 1) } }
    a.events.filter { d >= it.start && d <= (it.end ?: st.today) }.forEach { Row(Modifier.fillMaxWidth().background(t.accent.copy(alpha = .14f), corner()).press { desk.openEvent(it) }.padding(10.dp, 6.dp)) { Txt(it.title, ty.label, max = 1) } }
    if (!st.canLog(d)) { Txt(if (d > st.today) "This day is still to come." else if (st.today < a.start) "Logging starts on ${a.start.date().dayOfMonth} ${Fmt.month(a.start)}, as on your phone. Until then, set goals and habits or try everything with sample data." else "Before your first day, ${Fmt.date(a.start)}.", c = t.dim); return }
    if (d >= e.first && d <= e.today) { val i = e.idx(d); val score = e[S.LIFE][i]
        if (score.ok) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(Fmt.n0(score), ty.big, tone(Level.score(score, a.num("t_LIFE")))); Spacer(Modifier.width(10.dp)); Txt("Life Score", c = t.dim) } } }
    val f = fields(a); val want = desk.typeIn; LaunchedEffect(want) { if (want != null) { kotlinx.coroutines.delay(80); desk.typeIn = null } }
    a.cats.filter { it != Cat.HABITS && it != Cat.FIN }.forEach { c -> key(c) { Group(c, e, d); Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { f.filter { it.cat == c }.forEach { x -> key(x.label) { ValueRow(st, x, d, l, focus = want == x.stat && (x.kind != Kind.RUN)) } }
        if (c == Cat.HEALTH) Workouts(st, d, l)
        if (c == Cat.MOOD && a.partnerOn) Row(verticalAlignment = Alignment.CenterVertically) { Txt("Time with partner", c = t.dim, m = Modifier.weight(1f)); Tabs(listOf(null, true, false), l.partner, { if (it == null) "–" else if (it) "Yes" else "No" }) { v -> st.setDay(d) { it.copy(partner = v) } } } } } }
    if (a.on(Cat.HABITS)) { Group(Cat.HABITS, e, d); HabitTicks(st, d, l) }
    if (a.on(Cat.FIN)) { Group(Cat.FIN, e, d); val x = a.txs.filter { it.date == d }; if (x.isEmpty()) Txt("No money in or out.", ty.small, t.dim) else x.forEach { Fact(it.title, when (it.type) { "Income" -> "+"; "Expense" -> ""; else -> typeName(it.type).lowercase() + " " } + Fmt.stat(S.SPENT, it.amount)) } }
    a.feats.filter { it.value == d }.keys.mapNotNull { FEAT_OF[it] }.forEach { f -> Row(Modifier.fillMaxWidth().press("About ${f.name}") { desk.feat = f }.padding(4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Badge(f, true, 34.dp); Column { Txt(f.name, ty.label, max = 1); Txt("${f.rarity.label} achievement", ty.small, t.dim) } } }
    Txt("Note", ty.label, m = Modifier.padding(top = 6.dp)); NoteBox(st, d, l.note, Modifier.fillMaxWidth().heightIn(min = 70.dp))
    if (!l.blank) TextBtn("Clear this day", Icons.Rounded.DeleteOutline) { st.setDay(d) { DayLog() } } }

@Composable private fun Group(c: Cat, e: Engine, d: Int) { val v = if (d in e.first..e.today) e[S.of(c)][e.idx(d)] else Double.NaN; Row(Modifier.padding(top = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Box(Modifier.size(3.dp, 16.dp).background(th.cat(c))); Txt(c.label, ty.label, m = Modifier.weight(1f)); if (v.ok) Txt(Fmt.n0(v), ty.label, th.cat(c)) } }
@Composable fun ValueRow(st: Store, x: DayField, d: Int, l: DayLog, focus: Boolean = false) { val e = st.snap?.e; Row(verticalAlignment = Alignment.CenterVertically) { Txt(x.label, c = th.dim, m = Modifier.weight(1f), max = 1); val goal = if (e != null && x.goal != null && x.kind != Kind.RUN) x.goalText(e) else ""
    Entry(x.raw(l), if (goal.isEmpty()) "–" else "goal $goal", Modifier.width((118 * th.tall.coerceAtMost(1.3f)).dp), { x.wrong(it) }, end = true, focus = focus, name = x.label) { s -> val v = x.read(s); st.setDay(d) { x.set(it, v) } } } }
@OptIn(ExperimentalLayoutApi::class) @Composable private fun Workouts(st: Store, d: Int, l: DayLog) { val t = th; var all by remember { mutableStateOf(false) }
    FlowRow(Modifier.padding(top = 3.dp), Arrangement.spacedBy(4.dp), Arrangement.spacedBy(4.dp)) { (st.data.workoutTypes + l.workouts).distinct().forEach { w -> Chip(w, w in l.workouts, t.cat(Cat.HEALTH)) { st.setDay(d) { it.flip(w).let { n -> if (n.workouts.isEmpty() && n.workoutMin == null) n.copy(workout = false) else n } } } }
        Box { Chip("More", false, t.dim) { all = true }; if (all) Pop({ all = false }) { SportList(l.workouts) { w -> st.setDay(d) { it.flip(w) }; all = false } } } } }
@Composable fun SportList(on: List<String>, f: (String) -> Unit) { var q by remember { mutableStateOf("") }; val s = rememberScrollState(); Column(Modifier.width(240.dp).heightIn(max = 420.dp)) { Search(q, "Find a sport", Modifier.padding(4.dp)) { q = it }
    Column(Modifier.verticalScroll(s)) { val hit = ALL_SPORTS.filter { q.isBlank() || it.contains(q.trim(), true) }; hit.take(60).forEach { Pick(it, null, it in on) { f(it) } }; if (hit.isEmpty() && q.isNotBlank()) Pick("Add \"${q.trim()}\"", Icons.Rounded.Add) { f(q.trim()) } } } }
@Composable fun Chip(s: String, on: Boolean, c: androidx.compose.ui.graphics.Color = th.accent, f: () -> Unit) = Box(Modifier.background(if (on) c.copy(alpha = .24f) else th.sunk, corner()).border(1.dp, if (on) c else androidx.compose.ui.graphics.Color.Transparent, corner()).press(f = f).padding(9.dp, 4.dp)) { Txt(s, ty.small, if (on) th.ink else th.dim, max = 1) }
/** The habits in use on a day, in the order you chose. */
fun habitsOn(a: AppData, d: Int) = a.habitSlots(d)
@Composable private fun HabitTicks(st: Store, d: Int, l: DayLog) { val h = habitsOn(st.data, d); if (h.isEmpty()) Txt("No habits yet. Add them on the Habits page.", ty.small, th.dim)
    Column { h.forEach { s -> val on = s in l.habits; Row(Modifier.fillMaxWidth().press(st.data.habitName(s, d)) { st.setDay(d) { it.copy(habits = if (on) it.habits - s else it.habits + s) } }.padding(4.dp, 5.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { Tickbox(on, th.cat(Cat.HABITS)); Txt(st.data.habitName(s, d), max = 1) } } } }
/** Saves a moment after you stop typing, and when you leave. */
@Composable fun NoteBox(st: Store, d: Int, note: String, m: Modifier = Modifier, hint: String = "What happened, what you noticed. #tags work here.", big: Boolean = false) { var x by remember(d) { mutableStateOf(note) }; var typed by remember(d) { mutableStateOf(false) }; if (!typed && x != note) x = note
    LaunchedEffect(x) { if (typed) { kotlinx.coroutines.delay(500); st.setDay(d) { it.copy(note = x) }; typed = false } }
    DisposableEffect(d) { onDispose { if (typed) st.setDay(d) { it.copy(note = x) } } }
    Field(x, hint, m, lines = true, pad = if (big) 22.dp else 9.dp, bare = big, st = if (big) ty.body.copy(fontSize = ty.body.fontSize * 1.2f, lineHeight = ty.body.lineHeight * 1.35f) else ty.body) { x = it.take(Diary.LONG); typed = true } }
