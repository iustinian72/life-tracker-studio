package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

@OptIn(ExperimentalLayoutApi::class) @Composable fun JournalPage(st: Store, desk: Desk) { val t = th; val shelf = st.shelf ?: return; val a = st.data; var q by remember { mutableStateOf("") }; var tag by remember { mutableStateOf<String?>(null) }
    val all = remember(a.days) { Diary.entries(a) }; val list = all.filter { (tag == null || tag in it.tags) && (q.isBlank() || it.text.contains(q.trim(), true)) }; val d = desk.pick?.last?.coerceAtMost(st.today) ?: st.today; val sc = rememberLazyListState()
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(if (narrow) (230 * t.tall.coerceAtMost(1.25f)).dp else (300 * t.tall.coerceAtMost(1.3f)).dp).fillMaxHeight().background(t.panel).padding(12.dp), Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Txt("Journal", ty.head, m = Modifier.weight(1f)); IconBtn(Icons.Rounded.Shuffle, "Open a random page") { Diary.random(all, st.today, d)?.let { desk.pick = it.day..it.day } }; IconBtn(Icons.Rounded.Edit, "Write today") { desk.pick = st.today..st.today } }
            Field(q, "Search ${many(all.size, "page")}", Modifier.fillMaxWidth(), Icons.Rounded.Search) { q = it }
            if (list.isEmpty()) Txt(if (all.isEmpty()) "Pages you write show up here." else "No page fits.", ty.small, t.dim, Modifier.padding(6.dp))
            Box(Modifier.weight(1f)) { LazyColumn(state = sc) { items(list.size, key = { list[it].day }) { i -> val x = list[i]; Column(Modifier.fillMaxWidth().padding(end = 10.dp).background(if (x.day == d) t.accent.copy(alpha = .16f) else Color.Transparent, corner()).press("Page of ${Fmt.date(x.day)}") { desk.pick = x.day..x.day }.padding(10.dp, 7.dp)) { Row { Txt("${Fmt.wdm(x.day)} ${x.day.date().year}", ty.small, t.dim, Modifier.weight(1f)); x.mood?.let { Txt("mood ${Fmt.trim(it)}", ty.small, t.cat(Cat.MOOD)) } }; Txt(x.text.replace('\n', ' '), max = 2) } } }
                VerticalScrollbar(rememberScrollbarAdapter(sc), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar()) } }
        Box(Modifier.width(1.dp).fillMaxHeight().background(t.line))
        Column(Modifier.weight(1f).fillMaxHeight().padding(if (narrow) 14.dp else 28.dp, 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) { Column(Modifier.widthIn(max = 760.dp).fillMaxSize(), Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { IconBtn(Icons.Rounded.ChevronLeft, "Day before") { desk.pick = d - 1..d - 1 }; Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Txt("${Fmt.WDL[Fmt.wd(d) - 1]} ${d.date().dayOfMonth} ${Fmt.month(d)}", ty.head); if (d == st.today) Txt("Today", ty.small, t.accent) }; IconBtn(Icons.Rounded.ChevronRight, "Day after", d < st.today) { desk.pick = d + 1..d + 1 } }
            if (!narrow && st.data.on(Cat.MOOD)) { MoodYear(st, shelf, d) { desk.pick = it..it }; Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Key("Low for you", t.cats[2]); Key("High for you", t.cat(Cat.MOOD)); Txt("A big dot has a page.", ty.small, t.dim, max = 1) } }
            if (d in shelf.e.first..shelf.e.today) Around(st, desk, shelf, d)
            if (!st.canLog(d)) Txt("Writing starts on ${Fmt.date(a.start)}.", c = t.dim) else { val note = st.day(d).note; NoteBox(st, d, note, Modifier.fillMaxWidth().weight(1f), "Write whatever comes to mind. Words with # in front become tags.", big = true)
                FlowRow(itemVerticalAlignment = Alignment.CenterVertically) { var turn by remember(d) { mutableStateOf(0) }; val asks = remember(shelf, d, turn) { Diary.ask(shelf.e, d, turn) }; Column(Modifier.weight(1f).widthIn(min = 200.dp)) { asks.take(2).forEach { s -> Txt(s, ty.small, t.dim, max = 2) } }; if (asks.isNotEmpty()) TextBtn("Other questions", Icons.Rounded.Refresh) { turn++ }; Txt(many(Diary.words(note), "word"), ty.small, t.dim, max = 1) } } } }
        if (narrow) return@Row; Box(Modifier.width(1.dp).fillMaxHeight().background(t.line)); val s2 = rememberScrollState()
        Column(Modifier.width((280 * t.tall).dp).fillMaxHeight().background(t.panel).verticalScroll(s2).padding(16.dp), Arrangement.spacedBy(10.dp)) {
            Diary.back(all, d)?.let { (w, x) -> Txt(w, ty.label); Column(Modifier.fillMaxWidth().background(t.sunk, corner()).press { desk.pick = x.day..x.day }.padding(10.dp)) { Txt(x.text, ty.small, max = 6) } }
            Txt("Tags", ty.label); val th2 = remember(all) { Diary.themes(all) }; if (th2.isEmpty()) Txt("Write #friends or #exam in a page and it shows up here, with the mood of those days.", ty.small, t.dim) else FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) { th2.take(30).forEach { x -> Chip("#${x.tag} ${x.n}" + if (x.mood.ok) ", mood ${Fmt.n1(x.mood)}" else "", tag == x.tag) { tag = if (tag == x.tag) null else x.tag } } }
            Diary.book(all)?.let { b -> Txt("Your journal", ty.label, m = Modifier.padding(top = 6.dp)); Fact("Pages", Fmt.n0(b.notes.toDouble())); Fact("Words", Fmt.n0(b.words.toDouble())); Fact("Days in a row", "${Diary.streak(all, st.today)}") }
            Letters(st) } } }

/** The days around a page: mood and score, with a dot for every page. */
@Composable private fun Around(st: Store, desk: Desk, shelf: Shelf, d: Int) { val t = th; val w = Win(d - 30.0, d + 31.0).let { val over = it.to - (st.today + 1); if (over > 0) it.pan(-over) else it }; val life = shelf.of(S.LIFE); val mood = shelf.of(S.MOOD); val now = rememberUpdatedState(w)
    Canvas(Modifier.fillMaxWidth().height(56.dp).background(t.panel, corner()).clipToBounds().time2 { x, wide -> desk.pick = floor(dayAt(now.value, x, wide)).toInt().coerceAtMost(st.today).let { it..it } }) { series(life, w, 0f, size.height, Trace.AREA, t.copy(glow = 0f), null, null, goal = false, alpha = .45f); series(mood, w, 0f, size.height, Trace.LINE, t, null, null, goal = false); drawRect(t.accent.copy(alpha = .16f), Offset(x(w, d.toDouble()), 0f), androidx.compose.ui.geometry.Size(perDay(w), size.height)); for (k in floor(w.from).toInt()..ceil(w.to).toInt()) if (st.day(k).note.isNotBlank()) drawCircle(t.ink, 1.8f * density, Offset(x(w, k + .5), size.height - 5 * density)) } }
private fun Modifier.time2(f: (Float, Float) -> Unit) = pointerInput(Unit) { detectTapGestures { f(it.x, size.width.toFloat()) } }

@Composable private fun Letters(st: Store) { val t = th; val l = remember(st.data.prefs) { st.data.letters() }; var write by remember { mutableStateOf(false) }; var text by remember { mutableStateOf("") }; var on by remember { mutableStateOf(st.today + 365) }
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Letters to yourself", ty.label, m = Modifier.weight(1f)); IconBtn(if (write) Icons.Rounded.Close else Icons.Rounded.Add, if (write) "Close" else "Write a letter") { write = !write } }
    if (write) { Field(text, "Dear me,", Modifier.fillMaxWidth().heightIn(min = 90.dp), lines = true) { text = it.take(2000) }; Labeled("Opens on") { DateBox(on, st.today, name = "Opens on") { if (it != null) on = it } }; MainBtn("Seal it", Icons.Rounded.Mail, text.isNotBlank() && on > st.today) { if (text.isNotBlank() && on > st.today) { st.edit { it.send(st.today, on, text) }; text = ""; write = false } } }
    if (l.isEmpty() && !write) Txt("Write something now, read it on a day you choose.", ty.small, t.dim)
    l.sortedBy { it.opens }.forEach { x -> val due = x.opens <= st.today; key(x.key) { Column(Modifier.fillMaxWidth().background(t.sunk, corner()).then(if (due && !x.read) Modifier.press("Open the letter") { st.edit { it.open(x) } } else Modifier).padding(10.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (due && x.read) "From ${Fmt.date(x.written)}" else if (due) "A letter from ${Fmt.date(x.written)}. Open it." else "Sealed until ${Fmt.date(x.opens)}", ty.small, if (due && !x.read) t.accent else t.dim, Modifier.weight(1f)); IconBtn(Icons.Rounded.Close, "Throw this letter away", size = 22.dp) { st.edit { it.drop(x) } } }; if (due && x.read) Txt(x.text, ty.small) } } } }
