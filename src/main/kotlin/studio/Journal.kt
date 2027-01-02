package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

enum class JournalView(val label: String) { READ("Pages"), YEAR("Year of moods"), LETTERS("Letters") }
private val MONTH = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
/** The colour of a mood between your own low and high days. */
private fun moodColor(v: Double?, t: Theme): Color = if (v == null) t.dim else lerp(t.cats[2], t.cat(Cat.MOOD), ((v - 1) / 9).toFloat().coerceIn(0f, 1f))

/** All pages on the left, one of them in the middle, and what they say together on the right. Writing happens in the log. */
@Composable fun JournalPage(st: Store, desk: Desk) { val t = th; val shelf = st.shelf ?: return; val a = st.data; var q by remember { mutableStateOf("") }; var tag by remember { mutableStateOf<String?>(null) }; var view by remember { mutableStateOf(JournalView.READ) }
    val all = remember(a.days) { Diary.entries(a) }; val list = remember(all, q, tag) { all.filter { (tag == null || tag in it.tags) && Speech.plain(q.trim()) in Speech.plain(it.text) } }; val d = desk.pick?.last?.coerceAtMost(st.today) ?: st.today; val due = Letter.ready(a.letters(), st.today).size; val room = LocalRoom.current; val open: (Int) -> Unit = { desk.pick = it..it; view = JournalView.READ }
    Column(Modifier.fillMaxSize().padding(start = 14.dp, end = 16.dp, top = 6.dp, bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
        PageHead(st, desk, "Journal", many(all.size, "page"), right = { IconBtn(Icons.Rounded.Shuffle, "Open a random page", all.isNotEmpty(), 38.dp, glass.text) { Diary.random(all, st.today, d)?.let { open(it.day) } } }) { Tabs(JournalView.entries.filter { it != JournalView.YEAR || a.on(Cat.MOOD) }, view, { if (it == JournalView.LETTERS && due > 0) "${Speech.say(it.label)} $due" else it.label }, page = true) { view = it } }
        when (view) { JournalView.YEAR -> Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) { Plate("A year of moods", Modifier.fillMaxWidth(), "A big dot has a page") { MoodYear(st, shelf, d) { open(it) }; Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Key("Low for you", t.cats[2]); Key("High for you", t.cat(Cat.MOOD)) } }; Pair2(Modifier.fillMaxWidth(), room < 900, { m -> TagsCard(all, tag, m) { tag = it; view = JournalView.READ } }) { m -> ShelfCard(all, st.today, m.height((240 * t.tall).dp)) { open(it) } } }
            JournalView.LETTERS -> Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), Alignment.TopCenter) { LettersPage(st, desk, Modifier.widthIn(max = (820 * t.tall).dp).fillMaxWidth()) }
            JournalView.READ -> Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(12.dp)) { PagesCard(st, desk, all, list, d, q, tag, Modifier.width(((if (room < 1180) 270 else 340) * t.tall.coerceAtMost(1.3f)).dp).fillMaxHeight(), { q = it }, { tag = it }, open); OnePage(st, desk, shelf, d, Modifier.weight(1f).fillMaxHeight()) { tag = it }
                if (room >= 1400) Column(Modifier.width((400 * t.tall.coerceAtMost(1.2f)).dp).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) { LettersDoor(st, desk, Modifier.fillMaxWidth()) { view = JournalView.LETTERS }; BackCard(shelf.e, all, d, Modifier.fillMaxWidth(), open); TagsCard(all, tag, Modifier.fillMaxWidth()) { tag = it }; ShelfCard(all, st.today, Modifier.fillMaxWidth().height((210 * t.tall).dp), open) } } } } }

/** Every page, newest first. */
@Composable private fun PagesCard(st: Store, desk: Desk, all: List<Diary.Entry>, list: List<Diary.Entry>, d: Int, q: String, tag: String?, m: Modifier, find: (String) -> Unit, only: (String?) -> Unit, open: (Int) -> Unit) { val t = th; val sc = rememberLazyListState(); val b = remember(all) { Diary.book(all) }; val run = Diary.streak(all, st.today)
    Plate("Pages", m, if (run > 1) "${days(run)} in a row" else "", t.good) { Field(q, "Search your pages", Modifier.fillMaxWidth(), Icons.Rounded.Search) { find(it) }; tag?.let { x -> Chip("#$x  \u2715", true) { only(null) } }
        st.data.conquest()?.let { c -> Row(Modifier.fillMaxWidth().background(t.sunk, PILL).press("Open the Flight log", shape = PILL) { desk.page = Page.MOONSHOT }.padding(13.dp, 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { SignArt(Sign.MOONSHOT, t.accent, 15.dp); Txt("Flight log", ty.label, max = 1); Txt(c.name, ty.small, t.dim, Modifier.weight(1f), 1, raw = true) } }
        if (list.isEmpty()) Txt(if (all.isEmpty()) "Your pages will stand here, newest first. One sentence a day is plenty." else "No page fits.", c = t.dim)
        Box(Modifier.weight(1f)) { LazyColumn(state = sc, verticalArrangement = Arrangement.spacedBy(7.dp)) { items(list.size, key = { list[it].day }) { i -> val x = list[i]; val on = x.day == d; val dt = x.day.date()
                    if (i > 0 && list[i - 1].day.date().let { it.month != dt.month || it.year != dt.year }) Txt("${MONTH[dt.monthValue - 1]} ${dt.year}", ty.small, t.dim, Modifier.padding(top = 10.dp, bottom = 4.dp))
                    Column(Modifier.fillMaxWidth().padding(end = 11.dp).background(if (on) t.here else t.sunk, PILL).press("Page of ${Fmt.date(x.day)}", shape = PILL) { open(x.day) }.padding(13.dp, 9.dp), Arrangement.spacedBy(4.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (x.day == st.today) "Today" else Fmt.wdm(x.day), ty.label, if (on) t.words(t.accent) else t.ink, Modifier.weight(1f), 1); x.mood?.let { Blocks(it / 10, t.cat(Cat.MOOD), Modifier.width(60.dp), 10.dp) } }; Txt(x.text.replace('\n', ' '), ty.small, max = 2, raw = true) } } }
            VerticalScrollbar(rememberScrollbarAdapter(sc), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar()) }
        if (b != null) Txt("${Fmt.n0(b.words.toDouble())} words so far", ty.small, t.dim, max = 1) } }

/** One page under the sky of its evening, with the numbers of the day below. */
@OptIn(ExperimentalLayoutApi::class) @Composable private fun OnePage(st: Store, desk: Desk, shelf: Shelf, d: Int, m: Modifier, only: (String) -> Unit) { val t = th; val e = shelf.e; val l = st.day(d); val note = l.note; val i = d - e.first; val can = st.canLog(d); fun v(s: S) = if (i in 0 until e.n && st.data.shows(s)) e[s][i] else NA
    val facts = listOf(S.SLEEP to "sleep", S.STEPS to "steps", S.STUDY to "study", S.SCREEN to "screen", S.LIFE to "score").mapNotNull { (s, n) -> v(s).takeIf { it.ok }?.let { Fmt.stat(s, it) to n } }
    BoxWithConstraints(m) { val sky = maxHeight.value > 620 * t.tall; Column(Modifier.fillMaxSize().tile(t.panel, t.line).padding(6.dp)) { if (sky) Evening(l.mood, Modifier.fillMaxWidth().height(150.dp))
            Column(Modifier.fillMaxWidth().weight(1f).padding(22.dp, 14.dp), Arrangement.spacedBy(12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(if (d == st.today) "Today" else Fmt.WDL[Fmt.wd(d) - 1], huge(1f), max = 1); Txt("${d.date().dayOfMonth} ${MONTH[d.date().monthValue - 1]} ${d.date().year}", ty.small, t.dim, max = 1) }; l.mood?.let { Txt("Mood ${Fmt.trim(it)}", ty.label, t.words(t.cat(Cat.MOOD)), Modifier.padding(end = 10.dp), 1) }; IconBtn(Icons.Rounded.ChevronLeft, "Day before", size = 36.dp) { desk.pick = d - 1..d - 1 }; IconBtn(Icons.Rounded.ChevronRight, "Day after", d < st.today, 36.dp) { desk.pick = d + 1..d + 1 } }
                if (!can) { Txt(if (d > st.today) "This day is still to come." else "Writing starts on ${Fmt.date(st.data.start)}.", c = t.dim); return@Column }
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { if (note.isBlank()) { Txt("Nothing written on this day.", ty.head, t.dim); Txt("One sentence is plenty. A year from now it is worth a lot.", c = t.dim); if (i in 0 until e.n) Diary.ask(e, d).firstOrNull()?.let { Txt(it, ty.label) } } else Txt(note, ty.body.copy(fontSize = ty.body.fontSize * 1.15f, lineHeight = ty.body.lineHeight * 1.3f), m = Modifier.widthIn(max = (720 * t.tall).dp), raw = true) }
                if (facts.isNotEmpty()) { Hair(); Txt("Your day next to it", ty.small, t.dim); FlowRow(horizontalArrangement = Arrangement.spacedBy(30.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { facts.forEach { (x, n) -> Column { Txt(x, ty.head, max = 1); Txt(n, ty.small, t.dim, max = 1) } } } }
                val tags = Diary.tags(note); if (tags.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { tags.take(8).forEach { x -> Chip("#$x", false) { only(x) } } }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { MainBtn(if (note.isBlank()) "Write it in the log" else "Change it in the log", Icons.Rounded.EditNote) { desk.logTo("note", d) }; Spacer(Modifier.weight(1f)); if (note.isNotBlank()) Txt(many(Diary.words(note), "word"), ty.small, t.dim, max = 1) } } } } }
/** A house under the night sky. Its windows are lit, the more the better the mood was. */
@Composable private fun Evening(mood: Double?, m: Modifier) { val t = th; val gl = glass; val stand = gl.pane.goal(); val lit = if (mood == null) 0 else ((mood + 1) / 2.5).roundToInt().coerceIn(1, 4); val lamp = t.levels[if (t.dark) 4 else 3]; Spacer(m.drawWithCache { val q = (2 * density).roundToInt().coerceAtLeast(1); val w = ceil(size.width / q).toInt(); val h = ceil(size.height / q).toInt(); val view = skyView(w, h, emptyList(), emptyList(), gl, .82f); onDrawBehind { clipRect { drawImage(view, dstSize = IntSize(w * q, h * q), filterQuality = FilterQuality.None); goalOrMoon(stand, Offset(size.width * .82f, size.height * .47f), 50 * density)
                for (x in 0 until w) { val y = (h - 12 + 4 * sin(x * .045) + 2 * sin(x * .11 + 1)).roundToInt(); drawRect(t.sunk, Offset((x * q).toFloat(), (y * q).toFloat()), Size(q.toFloat(), ((h - y) * q).toFloat())) }
                val x0 = (w * .16f).roundToInt(); val y0 = h - 34; fun box(x: Int, y: Int, a: Int, b: Int, c: Color) = drawRect(c, Offset(((x0 + x) * q).toFloat(), ((y0 + y) * q).toFloat()), Size((a * q).toFloat(), (b * q).toFloat()))
                for (r in 0 until 12) box(20 - r * 2, r - 12, 8 + r * 4, 1, t.line)
                box(2, 0, 44, 26, t.sunk); for (n in 0 until 4) box(6 + n * 10, 8, 6, 8, if (n < lit) lamp else t.bars) } } }) }

/** The page from a month, half a year or a year before. */
@Composable private fun BackCard(e: Engine, all: List<Diary.Entry>, d: Int, m: Modifier, open: (Int) -> Unit) { val t = th; val (w, x) = Diary.back(all, d) ?: return; val a = e[S.LIFE].getOrElse(x.day - e.first) { NA }; val b = e[S.LIFE].getOrElse(d - e.first) { NA }; Plate(w, m, "Open that page", arrow = true, go = { open(x.day) }) { Txt(x.text, max = 4, raw = true); if (a.ok && b.ok) Txt("Score then ${Fmt.n0(a)}, this day ${Fmt.n0(b)}", ty.small, t.dim, max = 1) } }
/** The words with a # and the mood of their days. */
@Composable private fun TagsCard(all: List<Diary.Entry>, tag: String?, m: Modifier, only: (String?) -> Unit) { val t = th; val l = remember(all) { Diary.themes(all) }; val some = l.filter { it.mood.ok }.sortedByDescending { it.mood }; val rest = l.filter { !it.mood.ok }; Plate("Tags", m, if (some.isNotEmpty()) "mood on those days" else "") { if (l.isEmpty()) Txt("Write #friends or #exam in a page and it shows up here, with the mood of those days.", ty.small, t.dim)
        (some + rest).take(12).forEach { x -> val on = tag == x.tag; Row(Modifier.fillMaxWidth().background(if (on) t.sunk else Color.Transparent, PILL).press("Only pages with #${x.tag}", shape = PILL) { only(if (on) null else x.tag) }.padding(8.dp, 5.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Txt("#${x.tag}", ty.small, m = Modifier.weight(1f), max = 1, raw = true); Txt(many(x.n, "page"), ty.small, t.dim, max = 1); if (x.mood.ok) Blocks(x.mood / 10, t.cat(Cat.MOOD), Modifier.width((110 * t.tall).dp)); Txt(if (x.mood.ok) Fmt.n1(x.mood) else "", ty.label, m = Modifier.width((34 * t.tall).dp), max = 1) } } } }
/** A book for each of the last twelve months, the taller the more pages it has. */
@Composable private fun ShelfCard(all: List<Diary.Entry>, today: Int, m: Modifier, open: (Int) -> Unit) { val t = th; val ty = ty; val tm = rememberTextMeasurer(24); val first = today.date().withDayOfMonth(1); val l = remember(all, today) { (11 downTo 0).map { k -> val a = first.minusMonths(k.toLong()); a to all.filter { it.day in a.ep() until a.plusMonths(1).ep() } } }; val top = l.maxOf { it.second.size }.coerceAtLeast(1); var hot by remember { mutableStateOf<Offset?>(null) }; val now by rememberUpdatedState(l); val say = Speech.say("${many(all.size, "page")} in the last twelve months")
    Plate("Your shelf", m, "the last 12 months") { Canvas(Modifier.fillMaxWidth().weight(1f).semantics { contentDescription = say }.point({ hot = it }) { p -> now[(p.x / size.width * 12).toInt().coerceIn(0, 11)].second.firstOrNull()?.let { open(it.day) } }) { val g = dot; val w = size.width / 12; val foot = size.height - 22 * density; val bw = ((w * .8f) / g).toInt() * g
            l.forEachIndexed { i, (a, p) -> val x = ((i * w + (w - bw) / 2) / g).roundToInt() * g; if (p.isNotEmpty()) { val h = ((.34f + .66f * p.size / top) * (foot - 4 * g) / g).roundToInt() * g; val c = t.cats[i % t.cats.size]; drawRect(c, Offset(x + g, foot - h), Size(bw - 2 * g, h)); drawRect(c, Offset(x, foot - h + 2 * g), Size(bw, h - 4 * g)); drawRect(lerp(c, Color.White, .5f), Offset(x + 2 * g, foot - h + 4 * g), Size(bw - 4 * g, g)) }; word(tm, Fmt.MON[a.monthValue - 1].take(1), ty.tiny, t.dim, x + bw / 2, foot + 5 * density, .5f) }
            drawRect(t.line, Offset(0f, foot), Size(size.width, 2 * g)); hot?.let { p -> val (a, q) = l[(p.x / size.width * 12).toInt().coerceIn(0, 11)]; tip(tm, "${Fmt.month(a.ep())}: ${many(q.size, "page")}", ty, t, p) } } } }

