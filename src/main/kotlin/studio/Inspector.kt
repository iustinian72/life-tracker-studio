package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

fun IntRange.span() = if (first == last) "${Fmt.wdm(first)} ${first.date().year}" else if (first.date().year == last.date().year) "${Fmt.dm(first)} to ${Fmt.dm(last)} ${last.date().year}" else "${Fmt.dm(first)} ${first.date().year} to ${Fmt.dm(last)} ${last.date().year}"
fun IntRange.size() = last - first + 1
/** The stretch of the same length right before. */
fun IntRange.before() = first - size()..first - 1
fun days(n: Int) = if (n == 1) "1 day" else "$n days"

/** A series over one stretch. */
class Part(val s: Series, val r: IntRange) { val v = r.mapNotNull { d -> s.at(d).takeIf { it.ok }?.let { d to it } }; val mean = if (v.isEmpty()) Double.NaN else v.sumOf { it.second } / v.size; val sum = v.sumOf { it.second }
    val top get() = v.maxByOrNull { it.second }; val low get() = v.minByOrNull { it.second }
    val sd get() = if (v.size < 2) Double.NaN else sqrt(v.sumOf { (it.second - mean).pow(2) } / (v.size - 1))
    val met = v.mapNotNull { s.met(it.first) }.let { l -> if (l.isEmpty()) Double.NaN else l.count { it }.toDouble() / l.size }
    /** Change over the whole stretch along the straight line through it. */
    val drift: Double get() { if (v.size < 5) return Double.NaN; val mx = v.sumOf { it.first.toDouble() } / v.size; val q = v.sumOf { (it.first - mx).pow(2) }; return if (q == 0.0) Double.NaN else v.sumOf { (it.first - mx) * (it.second - mean) } / q * (r.size() - 1) }
    val week = (1..7).map { w -> v.filter { Fmt.wd(it.first) == w }.let { l -> if (l.isEmpty()) Double.NaN else l.sumOf { it.second } / l.size } } }
/** How a difference in this stat is written: with its unit, always with a sign. */
fun Series.change(d: Double): String = if (!d.ok) "" else { val a = abs(d); val t = if (key == "S:BED" || key == "S:WAKE") Fmt.dur(a) else show(a); (if (t.trimStart('0', '.', ',', ' ').firstOrNull()?.isDigit() != true) "same" else (if (d > 0) "+" else "\u2212") + t) }
/** 1 better, -1 worse, 0 no difference worth a colour. */
fun Series.sense(d: Double, sd: Double) = if (!d.ok || dir == 0 || sd.ok && abs(d) < sd * .15) 0 else sign(d * dir).toInt()
@Composable fun senseColor(k: Int) = if (k > 0) th.levels[5] else if (k < 0) th.levels[1] else th.dim

/** The laws inside one stretch, worked out by the same engine on just those days. */
fun lawsIn(a: AppData, r: IntRange): List<Law> { val e = Engine(a.copy(days = a.days.filterKeys { it in r }, txs = a.txs.filter { it.date in r }, start = r.first), r.last); val i = Insights(e); val min = a.num("a_lawr"); return (i.sameDay + i.nextDay).filter { it.strength >= min }.sortedByDescending { it.strength }.take(6) }

@Composable fun Inspector(st: Store, desk: Desk, shelf: Shelf) { val t = th; val scroll = rememberScrollState()
    Box(Modifier.width(desk.side.dp).fillMaxHeight().background(t.panel)) { Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp, 12.dp), Arrangement.spacedBy(10.dp)) { val p = desk.pick; val ev = desk.event
            if (ev != null) EventEditor(st, desk, ev)
            else if (p == null) { Txt("Look closer", ty.head); Txt("Drag across the timeline to look at a stretch of days, or click one day. Everything here is worked out again for just those days.", c = t.dim)
                Txt("Good places to start", ty.label, m = Modifier.padding(top = 8.dp)); Jumps(st, desk, shelf) }
            else if (p.first == p.last) DayCard(st, desk, shelf, p.first) else Stretch(st, desk, shelf, p) }
        VerticalScrollbar(rememberScrollbarAdapter(scroll), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar()) } }

@Composable private fun Jumps(st: Store, desk: Desk, shelf: Shelf) { val life = shelf.of(S.LIFE); val all = remember(shelf) { Part(life, shelf.e.first..shelf.e.today) }; val t = st.today
    val l = buildList { all.top?.let { add("Your best day: ${life.show(it.second)}" to it.first..it.first) }; all.low?.let { add("Your hardest day: ${life.show(it.second)}" to it.first..it.first) }; add("The last 30 days" to t - 29..t); val m = t.date().withDayOfMonth(1); add("${Fmt.month(m.minusDays(1).ep())}" to m.minusMonths(1).ep()..m.ep() - 1)
        st.data.events.filter { it.start <= t }.sortedByDescending { it.start }.take(3).forEach { add((it.name.ifBlank { it.type }) to it.start..min(t, it.end ?: t)) } }
    Column { l.forEach { (n, r) -> Row(Modifier.fillMaxWidth().press { desk.pick = r; desk.show(r) }.padding(8.dp, 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Txt(n, m = Modifier.weight(1f), max = 1); Txt(r.span(), ty.small, t(), max = 1) } } } }
@Composable private fun t() = th.dim

@Composable private fun Stretch(st: Store, desk: Desk, shelf: Shelf, r: IntRange) { val t = th; val held = desk.held?.takeIf { it != r }; val other = held ?: r.before()
    Column { Txt(r.span(), ty.head); val n = (r.first..min(r.last, st.today)).count { it >= shelf.e.first && shelf.e.logged[shelf.e.idx(it)] }; Txt("${days(r.size())}, $n logged", ty.small, t.dim) }
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { IconBtn(Icons.Rounded.ZoomIn, "Zoom to it (F)") { desk.show(r) }; IconBtn(Icons.Rounded.PushPin, if (desk.held == r) "Stop comparing with this stretch" else "Hold this stretch, then select another to compare", tint = if (desk.held == r) t.accent else t.ink) { desk.held = if (desk.held == r) null else r }
        IconBtn(Icons.Rounded.EventNote, "Make an event of it (E)") { desk.newEvent(r) }; IconBtn(Icons.Rounded.Close, "Clear the selection (Esc)") { desk.pick = null } }
    Row(verticalAlignment = Alignment.CenterVertically) { Txt("Compared with ${if (held != null) "the held stretch, " else ""}${other.span()}", ty.small, t.dim, Modifier.weight(1f)); if (held != null) TextBtn("Let go") { desk.held = null } }
    var open by remember { mutableStateOf<String?>(null) }
    Column { desk.lanes.mapNotNull { l -> shelf[l.key]?.let { l to it } }.forEach { (l, s) -> val a = remember(shelf, r, s) { Part(s, r) }; val b = remember(shelf, other, s) { Part(s, other) }; val d = a.mean - b.mean; val c = l.color(s, t)
        Column { Row(Modifier.fillMaxWidth().press("Details for ${s.label}") { open = if (open == s.key) null else s.key }.padding(4.dp, 5.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(3.dp, 18.dp).background(c)); Spacer(Modifier.width(8.dp)); Txt(s.label, m = Modifier.weight(1f), max = 1); Txt(s.show(a.mean), ty.num, max = 1); Box(Modifier.width(78.dp), Alignment.CenterEnd) { Txt(s.change(d), ty.small, senseColor(s.sense(d, a.sd)), max = 1) } }
            if (open == s.key) Detail(desk, s, a, b, c) } } }
    if (r.size() < 2) return
    Txt("What goes together here", ty.label, m = Modifier.padding(top = 6.dp)); val need = st.data.num("a_lawn").toInt(); val logged = (r.first..min(r.last, st.today)).count { it in st.data.days }
    if (logged < need) Txt("Patterns need $need logged days to mean anything. This stretch has $logged.", ty.small, t.dim) else { var laws by remember { mutableStateOf<List<Law>?>(null) }
        LaunchedEffect(shelf, r) { laws = null; delay(200); laws = withContext(Dispatchers.Default) { lawsIn(st.data, r) } }
        val l = laws; if (l == null) Txt("Working it out…", ty.small, t.dim) else if (l.isEmpty()) Txt("Nothing strong enough to call a pattern.", ty.small, t.dim) else l.forEach { LawRow(it, desk) } } }

/** A law in words. A click puts both stats on the timeline, one over the other. */
@Composable fun LawRow(l: Law, desk: Desk) { Row(Modifier.fillMaxWidth().press { desk.together(l.about) }.padding(4.dp), Arrangement.spacedBy(8.dp)) { Box(Modifier.padding(top = 5.dp).size(8.dp).background(senseColor(l.good), androidx.compose.foundation.shape.CircleShape)); Column { Txt(l.text, ty.small); Txt("${l.value}, ${l.days} days, ${l.status.lowercase()}", ty.tiny, th.dim) } } }

@Composable private fun Detail(desk: Desk, s: Series, a: Part, b: Part, c: Color) { val t = th; val ty = ty; val tm = rememberTextMeasurer(64)
    Column(Modifier.fillMaxWidth().padding(start = 11.dp, bottom = 8.dp).background(t.sunk, corner()).padding(10.dp), Arrangement.spacedBy(6.dp)) {
        if (a.v.isEmpty()) { Txt("Nothing logged here.", ty.small, t.dim); return@Column }
        Fact("Before", s.show(b.mean)); if (s.trace == Trace.BARS) Fact("In total", s.show(a.sum)); if (a.met.ok) Fact("Goal met", Fmt.pct(a.met)); val dr = a.drift; if (dr.ok) Fact("From start to end", s.change(dr), senseColor(s.sense(dr, a.sd)))
        a.top?.let { (d, v) -> Fact("Highest", "${s.show(v)}, ${Fmt.dm(d)}", link = { desk.goTo(d) }) }; a.low?.let { (d, v) -> Fact("Lowest", "${s.show(v)}, ${Fmt.dm(d)}", link = { desk.goTo(d) }) }
        if (a.r.size() >= 14) { Txt("By weekday", ty.small, t.dim); Canvas(Modifier.fillMaxWidth().height(58.dp)) { val w = size.width / 7; val th0 = 14.dp.toPx() * t.text; val v = a.week.filter { it.ok }; val lo = if (s.lo == 0.0) 0.0 else min(s.lo, v.minOrNull() ?: 0.0); val hi = max(v.maxOrNull() ?: 1.0, lo + 1e-9)
            a.week.forEachIndexed { i, q -> val bh = if (q.ok) ((q - lo) / (hi - lo)).toFloat() * (size.height - th0 - 4) else 0f; drawRoundRect(c.copy(alpha = if (i >= 5) .55f else 1f), Offset(i * w + 3, size.height - th0 - max(1.5f, bh)), Size(w - 6, max(1.5f, bh)), CornerRadius(min(t.corner, 3f))); word(tm, Fmt.WD[i].take(2), ty.tiny, t.dim, i * w + w / 2, size.height - th0, .5f) } } }
    } }
@Composable fun Fact(k: String, v: String, c: Color = th.ink, link: (() -> Unit)? = null) = Row(Modifier.fillMaxWidth().then(if (link != null) Modifier.press(f = link) else Modifier), verticalAlignment = Alignment.CenterVertically) { Txt(k, ty.small, th.dim, Modifier.weight(1f), 1); Txt(v, ty.small, if (link != null) th.accent else c, max = 1) }

/** One day, everything about it. */
@Composable fun DayCard(st: Store, desk: Desk, shelf: Shelf, d: Int) { val t = th; val e = shelf.e; val l = st.data.days[d]
    Row(verticalAlignment = Alignment.CenterVertically) { IconBtn(Icons.Rounded.ChevronLeft, "Day before") { desk.goTo(d - 1) }; Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Txt("${Fmt.WDL[Fmt.wd(d) - 1]}${if (d == st.today) ", today" else ""}", ty.head); Txt("${d.date().dayOfMonth} ${Fmt.month(d)}", ty.small, t.dim) }; IconBtn(Icons.Rounded.ChevronRight, "Day after") { desk.goTo(d + 1) } }
    st.data.events.filter { d >= it.start && d <= (it.end ?: st.today) }.forEach { Row(Modifier.fillMaxWidth().background(t.accent.copy(alpha = .14f), corner()).press { desk.openEvent(it) }.padding(10.dp, 6.dp)) { Txt(it.name.ifBlank { it.type }, ty.label, max = 1) } }
    if (d > st.today) { Txt("This day is still to come.", c = t.dim); return }
    if (d < e.first) { Txt("Before your first day here.", c = t.dim); return }
    val i = e.idx(d); val score = e[S.LIFE][i]
    if (score.ok) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(Fmt.n0(score), ty.big, tone(Level.score(score, st.data.num("t_LIFE")))); Spacer(Modifier.width(10.dp)); Txt("Life Score", c = t.dim) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { st.data.cats.forEach { c -> val v = e[S.of(c)][i]; Row(verticalAlignment = Alignment.CenterVertically) { Txt(c.short, ty.small, t.dim, Modifier.width(84.dp), 1); Box(Modifier.weight(1f).height(6.dp).background(t.sunk, corner())) { if (v.ok) Box(Modifier.fillMaxWidth((v / 100).toFloat().coerceIn(.01f, 1f)).fillMaxHeight().background(t.cat(c), corner())) }; Txt(Fmt.n0(v), ty.small, m = Modifier.width(30.dp).padding(start = 8.dp), max = 1) } } } }
    Column { desk.lanes.mapNotNull { shelf[it.key] }.filter { it.key.startsWith("S:") && it.show(it.at(d)) != "–" && it.key != "S:LIFE" }.forEach { s -> Fact(s.label, s.show(s.at(d)) + if (s.met(d) == true) "  \u2713" else "") } }
    if (!l?.note.isNullOrBlank()) Txt(l!!.note, m = Modifier.fillMaxWidth().background(t.sunk, corner()).padding(10.dp)) }
/** The colour of a result, kept readable as text. */
@Composable fun tone(level: Int): Color { val t = th; val c = t.levels[level.coerceIn(0, 6)]; return if (contrast(c, t.panel) >= 3f) c else (1..9).map { lerp(c, t.ink, it / 10f) }.first { contrast(it, t.panel) >= 3f || it == lerp(c, t.ink, .9f) } }
