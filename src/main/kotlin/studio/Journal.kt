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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** The colour of a mood between your own low and high days. */
private fun moodColor(v: Double?, t: Theme): Color = if (v == null) t.dim else lerp(t.cats[2], t.cat(Cat.MOOD), ((v - 1) / 9).toFloat().coerceIn(0f, 1f))

/** A quiet place to write: your pages on the left, the day in the middle, and what your pages say about you on the right. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun JournalPage(st: Store, desk: Desk) { val t = th; val shelf = st.shelf ?: return; val a = st.data; var q by remember { mutableStateOf("") }; var tag by remember { mutableStateOf<String?>(null) }; val e = shelf.e
    val all = remember(a.days) { Diary.entries(a) }; val list = all.filter { (tag == null || tag in it.tags) && Speech.plain(q.trim()) in Speech.plain(it.text) }; val d = desk.pick?.last?.coerceAtMost(st.today) ?: st.today; val sc = rememberLazyListState(); val can = st.canLog(d); val room = LocalRoom.current; val wide = room >= 1250
    Row(Modifier.fillMaxSize()) {
        // ---------- all pages, by month
        Column(Modifier.width((if (narrow) 240 * t.tall.coerceAtMost(1.25f) else 320 * t.tall.coerceAtMost(1.3f)).dp).fillMaxHeight().background(t.panel.copy(alpha = if (t.soft) .5f else 1f)).padding(16.dp, 14.dp), Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Journal", ty.big.copy(fontSize = ty.big.fontSize * .86f), max = 1); Txt(many(all.size, "page"), ty.small, t.dim, max = 1) }; IconBtn(Icons.Rounded.Shuffle, "Open a random page", all.isNotEmpty(), 38.dp) { Diary.random(all, st.today, d)?.let { desk.pick = it.day..it.day } } }
            if (st.canLog(st.today)) MainBtn("Write today", Icons.Rounded.Edit) { desk.logTo("note") }
            a.conquest()?.let { c -> Row(Modifier.fillMaxWidth().background(c.plan.ink().copy(alpha = .16f), corner()).press("Open the Flight log") { desk.page = Page.MOONSHOT }.padding(12.dp, 9.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.RocketLaunch, c.plan.ink(), 20.dp); Column { Txt("Flight log", ty.label, max = 1); Txt(c.name, ty.small, t.dim, max = 1, raw = true) } } }
            Field(q, "Search your pages", Modifier.fillMaxWidth(), Icons.Rounded.Search) { q = it }; tag?.let { x -> Row { Chip("#$x  \u2715", true) { tag = null } } }
            if (list.isEmpty()) Column(Modifier.padding(6.dp, 14.dp), Arrangement.spacedBy(8.dp)) { Ico(Icons.Rounded.AutoStories, t.dim, 34.dp); Txt(if (all.isEmpty()) "Your pages will stand here, newest first. One sentence a day is plenty." else "No page fits.", c = t.dim) }
            Box(Modifier.weight(1f)) { LazyColumn(state = sc, verticalArrangement = Arrangement.spacedBy(6.dp)) { items(list.size, key = { list[it].day }) { i -> val x = list[i]; val on = x.day == d; val c = moodColor(x.mood, t); val dt = x.day.date()
                    if (i == 0 || list[i - 1].day.date().let { it.month != dt.month || it.year != dt.year }) Txt("${MONTH[dt.monthValue - 1]} ${dt.year}", ty.title, t.dim, Modifier.padding(top = if (i == 0) 0.dp else 14.dp, bottom = 6.dp))
                    Row(Modifier.fillMaxWidth().padding(end = 12.dp).height(IntrinsicSize.Min).then(if (on) Modifier.background(t.accent.copy(alpha = .16f), corner()) else Modifier.background(t.ink.copy(alpha = .035f), corner())).press("Page of ${Fmt.date(x.day)}") { desk.pick = x.day..x.day }.padding(12.dp, 11.dp), Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.width((42 * t.tall).dp).fillMaxHeight().background(c.copy(alpha = .26f), RoundedCornerShape(min(12f, t.corner).dp)).padding(vertical = 5.dp), Arrangement.Center, Alignment.CenterHorizontally) { Txt("${dt.dayOfMonth}", ty.head, max = 1); Txt(Fmt.WD[Fmt.wd(x.day) - 1], ty.small, t.dim, max = 1) }
                        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { Txt(x.text.replace('\n', ' '), max = if (narrow) 2 else 3, raw = true); val say = listOfNotNull(x.mood?.let { "Mood ${Fmt.trim(it)}" }) + x.tags.take(2).map { "#$it" }; if (say.isNotEmpty()) Txt(say.joinToString("   "), ty.small, t.dim, max = 1) } } } }
                VerticalScrollbar(rememberScrollbarAdapter(sc), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar()) } }
        Box(Modifier.width(1.dp).fillMaxHeight().background(t.line))
        // ---------- the day
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().padding(if (narrow) 16.dp else 28.dp, 16.dp)) { val high = maxHeight.value > 640 * t.tall; val roomy = maxWidth.value > 820 * t.tall; val note = st.day(d).note; val l = st.day(d); val i = d - e.first; val score = if (i in 0 until e.n) e[S.LIFE][i] else Double.NaN
            /* the day in three numbers: beside its name, or below when there is no room */ val facts = @Composable { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { if (score.ok) Tag(Icons.Rounded.WbSunny, "Life Score ${Fmt.n0(score)}", tone(Level.score(score, a.num("t_LIFE")))); if (i in 0 until e.n && e[S.SLEEP][i].ok) Tag(Icons.Rounded.Bedtime, "${Fmt.dur(e[S.SLEEP][i])} of sleep", t.cat(Cat.HEALTH)); if (wide) l.steps?.let { Tag(Icons.AutoMirrored.Rounded.DirectionsWalk, "${Fmt.n0(it)} steps", t.cat(Cat.HEALTH)) } } }
            Column(Modifier.fillMaxSize(), Arrangement.spacedBy(14.dp)) {
                if (high && !narrow && a.on(Cat.MOOD)) Column(Modifier.fillMaxWidth().pane().padding(18.dp, 14.dp), Arrangement.spacedBy(8.dp)) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Txt("A year of moods", ty.title, m = Modifier.weight(1f)); Key("Low for you", t.cats[2]); Key("High for you", t.cat(Cat.MOOD)); if (wide) Txt("A big dot has a page", ty.small, t.dim, max = 1) }; MoodYear(st, shelf, d) { desk.pick = it..it } }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Row(Modifier, Arrangement.spacedBy(10.dp), Alignment.Bottom) { Txt(Fmt.WDL[Fmt.wd(d) - 1], ty.big, max = 1); if (d == st.today) Txt("Today", ty.label, t.accent, Modifier.padding(bottom = 6.dp), max = 1) }; Txt("${d.date().dayOfMonth} ${MONTH[d.date().monthValue - 1]} ${d.date().year}", ty.title, t.dim, max = 1) }
                    if (!narrow && roomy) facts()
                    IconBtn(Icons.Rounded.ChevronLeft, "Day before", size = 40.dp) { desk.pick = d - 1..d - 1 }; IconBtn(Icons.Rounded.ChevronRight, "Day after", d < st.today, 40.dp) { desk.pick = d + 1..d + 1 } }
                if (!narrow && !roomy) facts()
                if (!can) Txt(if (d > st.today) "This day is still to come." else "Writing starts on ${Fmt.date(a.start)}.", c = t.dim) else {
                    // the paper: a stripe in the colour of the mood, wide lines, large letters. Writing happens in the log
                    val s3 = rememberScrollState(); Row(Modifier.fillMaxWidth().weight(1f).pane().clip(corner())) { Box(Modifier.width(6.dp).fillMaxHeight().background(moodColor(l.mood, t))); Column(Modifier.fillMaxSize().verticalScroll(s3).padding(24.dp, 20.dp), Arrangement.spacedBy(12.dp)) { l.mood?.let { Txt("Mood ${Fmt.trim(it)}", ty.label, t.dim) }; if (note.isBlank()) { Txt("Nothing written on this day.", ty.head, t.dim); Txt("One sentence is plenty. A year from now it is worth a lot.", c = t.dim) } else Txt(note, ty.body.copy(fontSize = ty.body.fontSize * 1.2f, lineHeight = ty.body.lineHeight * 1.35f), raw = true) } }
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { MainBtn(if (note.isBlank()) "Write it in the log" else "Change it in the log", Icons.Rounded.EditNote) { desk.logTo("note", d) }; Spacer(Modifier.weight(1f)); Txt(many(Diary.words(note), "word"), c = t.dim, max = 1) } } } }
        if (narrow || room < 1180) return@Row; Box(Modifier.width(1.dp).fillMaxHeight().background(t.line)); val s2 = rememberScrollState()
        // ---------- what the pages say
        Column(Modifier.width((330 * t.tall).dp).fillMaxHeight().background(t.panel.copy(alpha = if (t.soft) .5f else 1f)).verticalScroll(s2).padding(18.dp, 16.dp), Arrangement.spacedBy(16.dp)) {
            val b = remember(all) { Diary.book(all) }; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { listOf(Triple(Fmt.n0(all.size.toDouble()), if (all.size == 1) "page" else "pages", t.cat(Cat.MOOD)), Triple(Fmt.n0((b?.words ?: 0).toDouble()), "words", t.cats[2]), Triple("${Diary.streak(all, st.today)}", "in a row", t.accent)).forEach { (v, n, c) -> Column(Modifier.weight(1f).background(c.copy(alpha = .16f), corner()).padding(6.dp, 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(v, ty.head, max = 1); Txt(n, ty.small, t.dim, max = 1) } } }
            Diary.back(all, d)?.let { (w, x) -> Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(lerp(moodColor(x.mood, t), Color.Black, .35f), lerp(moodColor(x.mood, t), Color.Black, .62f))), corner()).press("Open that page") { desk.pick = x.day..x.day }.padding(16.dp, 14.dp), Arrangement.spacedBy(6.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Ico(Icons.Rounded.History, Color.White); Txt(w, ty.title, Color.White) }; Txt(x.text, c = Color.White.copy(alpha = .9f), max = 5, raw = true) } }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Txt("Tags", ty.title); val th2 = remember(all) { Diary.themes(all) }; if (th2.isEmpty()) Txt("Write #friends or #exam in a page and it shows up here, with the mood of those days.", ty.small, t.dim) else { val top = th2.maxOf { it.n }; FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp), itemVerticalAlignment = Alignment.CenterVertically) { th2.take(30).forEach { x -> val c = if (x.mood.ok) moodColor(x.mood, t) else t.dim; val on = tag == x.tag; val k = .9f + .35f * sqrt(x.n.toFloat() / top); Tip("${many(x.n, "page")}${if (x.mood.ok) ", mood ${Fmt.n1(x.mood)} on average" else ""}") { Box(Modifier.background(c.copy(alpha = if (on) .55f else .22f), PILL).press("Only pages with #${x.tag}", shape = PILL) { tag = if (on) null else x.tag }.padding((12 * k).dp, (6 * k).dp)) { Txt("#${x.tag}", ty.label.copy(fontSize = ty.label.fontSize * k), max = 1) } } } } } }
            Letters(st) } } }
private val MONTH = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
@Composable private fun Tag(i: androidx.compose.ui.graphics.vector.ImageVector, s: String, c: Color) = Row(Modifier.background(c.copy(alpha = .16f), PILL).padding(12.dp, 7.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) { Ico(i, c, 17.dp); Txt(s, ty.label, max = 1) }

/** Something written today for a day you choose. */
@Composable private fun Letters(st: Store) { val t = th; val l = remember(st.data.prefs) { st.data.letters() }; var write by remember { mutableStateOf(false) }; var text by remember { mutableStateOf("") }; var on by remember { mutableStateOf(st.today + 365) }
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Letters to yourself", ty.title, m = Modifier.weight(1f)); IconBtn(if (write) Icons.Rounded.Close else Icons.Rounded.Add, if (write) "Close" else "Write a letter", size = 36.dp) { write = !write } }
        if (write) { Field(text, "Dear me,", Modifier.fillMaxWidth().heightIn(min = 130.dp), lines = true) { text = it.take(2000) }; Labeled("Opens on") { DateBox(on, st.today, name = "Opens on") { if (it != null) on = it } }; MainBtn("Seal it", Icons.Rounded.Mail, text.isNotBlank() && on > st.today) { if (text.isNotBlank() && on > st.today) { st.edit { it.send(st.today, on, text) }; text = ""; write = false } } }
        if (l.isEmpty() && !write) Txt("Write something now, read it on a day you choose.", ty.small, t.dim)
        l.sortedBy { it.opens }.forEach { x -> val due = x.opens <= st.today; val c = if (due) t.accent else t.dim; key(x.key) { Column(Modifier.fillMaxWidth().background(c.copy(alpha = .14f), corner()).then(if (due && !x.read) Modifier.press("Open the letter") { st.edit { it.open(x) } } else Modifier).padding(14.dp, 11.dp), Arrangement.spacedBy(6.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Ico(if (due && x.read) Icons.Rounded.Drafts else Icons.Rounded.Mail, c, 22.dp); Txt(if (due && x.read) "From ${Fmt.date(x.written)}" else if (due) "A letter from ${Fmt.date(x.written)}. Open it." else "Sealed until ${Fmt.date(x.opens)}", ty.label, m = Modifier.weight(1f)); IconBtn(Icons.Rounded.Close, "Throw this letter away", size = 26.dp) { st.edit { it.drop(x) } } }; if (due && x.read) Txt(x.text, raw = true) } } } } }
