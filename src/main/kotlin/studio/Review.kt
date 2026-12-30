package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

/** What moved in a stretch against the one before. [size]: how many of the stat's own ups and downs the change is worth, above 0 when it is for the better. */
class Move(val s: Series, val now: Double, val was: Double, val size: Double)
/** The changes worth telling, best first. A change smaller than a third of the usual ups and downs is not news. */
fun moves(sh: Shelf, r: IntRange): List<Move> { val b = r.before(); val need = min(4, r.size() / 2); return listOf(S.SLEEP, S.BED, S.STEPS, S.EXER, S.WATER, S.KCAL, S.PROTEIN, S.STUDY, S.FOCUS, S.PROD, S.MOOD, S.SOCIAL, S.SCREEN, S.HABITN, S.SPENT).mapNotNull { s -> sh.get("S:${s.name}")?.takeIf { "S:${s.name}" in sh.keys } }.mapNotNull { s -> val x = Part(s, r); val y = Part(s, b); if (x.size < need || y.size < need) return@mapNotNull null; val sd = Part(s, r.last - 89..r.last).sd; if (!sd.ok || sd < 1e-9) return@mapNotNull null
        // sleep and calories have no better direction, so closeness to the goal decides
        val g = s.goalAt(r.last); val gain = if (s.dir != 0) (x.mean - y.mean) * s.dir else if (g.ok) abs(y.mean - g) - abs(x.mean - g) else return@mapNotNull null; Move(s, x.mean, y.mean, gain / sd) }.filter { abs(it.size) >= .33 }.sortedByDescending { it.size } }
fun weekOf(d: Int) = d - Fmt.wd(d) + 1..d - Fmt.wd(d) + 7
fun monthOf(d: Int) = d.date().withDayOfMonth(1).let { it.ep()..it.plusMonths(1).ep() - 1 }

/** The week or month in one look: what changed, what stood out, what to try next. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun ReviewSheet(st: Store, desk: Desk, close: () -> Unit) = Over(close, Modifier.padding(14.dp).widthIn(max = (880 * th.tall).dp)) { val t = th; val sh = st.shelf ?: return@Over; var month by remember { mutableStateOf(false) }; var at by remember { mutableStateOf(weekOf(st.today).let { if (Fmt.wd(st.today) <= 2) it.first - 7 else it.first }) }
    val whole = if (month) monthOf(at) else weekOf(at); val r = whole.first..min(whole.last, st.today); val life = remember(sh, r) { Part(sh.of(S.LIFE), r) }; val was = remember(sh, r) { Part(sh.of(S.LIFE), if (month) monthOf(whole.first - 1) else r.before()) }; val m = remember(sh, r) { moves(sh, r) }; val logged = r.count { it in st.data.days }
    fun go(n: Int) { at = if (month) whole.first.date().plusMonths(n.toLong()).ep() else whole.first + 7 * n }
    Row(verticalAlignment = Alignment.CenterVertically) { IconBtn(Icons.Rounded.ChevronLeft, if (month) "Month before" else "Week before", whole.first > sh.e.first) { go(-1) }; Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (month) Fmt.month(whole.first) else whole.span(), ty.head, max = 1); if (r.last < whole.last) Txt("Still going, ${days(whole.last - r.last)} left", ty.small, t.dim) }; IconBtn(Icons.Rounded.ChevronRight, if (month) "Month after" else "Week after", whole.last < st.today) { go(1) }; Tabs(listOf(false, true), month, { if (it) "Month" else "Week" }) { month = it; at = min(whole.last, st.today) }; IconBtn(Icons.Rounded.Close, "Close (Esc)", f = close) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 14.dp), Arrangement.spacedBy(18.dp)) {
        if (!month) st.snap?.let { Letter(it, whole.first) }
        if (logged < 2) { Txt("Only ${days(logged)} logged here. A review needs at least two.", c = t.dim); return@Column }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { val d = life.mean - was.mean; Big("Life Score", Fmt.n0(life.mean), if (d.ok) sh.of(S.LIFE).change(d).let { if (it == "same") "same as" else "$it on" } + if (month) " the month before" else " the week before" else "", tone(Level.score(life.mean, st.data.num("t_LIFE")))); Big("Logged", "$logged of ${r.size()}", "days"); if (life.met.ok) Big("Good days", "${life.v.count { sh.of(S.LIFE).met(it.first) == true }}", "at your target of ${Fmt.n0(st.data.num("t_LIFE"))}"); if (st.data.on(Cat.FIN)) Big("Spent", lei(Part(sh.of(S.SPENT), r).sum), "before: ${lei(Part(sh.of(S.SPENT), if (month) monthOf(whole.first - 1) else r.before()).sum)}") }
        Strip(sh, r) { desk.sheet = null; desk.page = Page.TIMELINE; desk.goTo(it) }
        val up = m.filter { it.size > 0 }.take(4); val down = m.filter { it.size < 0 }.reversed().take(4); Pair2(Modifier.fillMaxWidth(), narrow, { w -> Card("What went better", w) { if (up.isEmpty()) Txt("Nothing clearly better than before.", ty.small, t.dim); up.forEach { MoveRow(it, 1) { desk.sheet = null; desk.look2(it.s.key, r) } } } }) { w -> Card("What slipped", w) { if (down.isEmpty()) Txt("Nothing clearly worse than before.", ty.small, t.dim); down.forEach { MoveRow(it, -1) { desk.sheet = null; desk.look2(it.s.key, r) } } } }
        Pair2(Modifier.fillMaxWidth(), narrow, { w -> Card("Two days to remember", w) { life.top?.let { (d, v) -> Fact("Best: ${Fmt.wdm(d)}", sh.of(S.LIFE).show(v), link = { desk.sheet = null; desk.page = Page.TIMELINE; desk.goTo(d) }); note(st, d) }; life.low?.takeIf { it.first != life.top?.first }?.let { (d, v) -> Fact("Hardest: ${Fmt.wdm(d)}", sh.of(S.LIFE).show(v), link = { desk.sheet = null; desk.page = Page.TIMELINE; desk.goTo(d) }); note(st, d) } } }) { w -> Next(st, desk, w) } } }
@Composable private fun note(st: Store, d: Int) = st.day(d).note.trim().takeIf { it.isNotEmpty() }?.let { Txt(it, ty.small, th.dim, max = 2) }
@Composable private fun MoveRow(m: Move, k: Int, f: () -> Unit) = Row(Modifier.fillMaxWidth().press("Show ${m.s.label}", f = f).padding(4.dp, 4.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { Ico(if (k > 0) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward, tone(if (k > 0) 5 else 1), 16.dp); Column(Modifier.weight(1f)) { Txt(m.s.label, max = 1); Txt("${m.s.show(m.was)} before, ${m.s.show(m.now)} now", ty.small, th.dim, max = 1) }; Txt(m.s.change(m.now - m.was), ty.small, max = 1) }
/** One column per day: the Life Score as a bar, a tick for every goal of the day underneath. */
@Composable private fun Strip(sh: Shelf, r: IntRange, go: (Int) -> Unit) { val t = th; val ty = ty; val tm = androidx.compose.ui.text.rememberTextMeasurer(64); val s = sh.of(S.LIFE); val now = rememberUpdatedState(r)
    Canvas(Modifier.fillMaxWidth().height((120 * t.tall).dp).point({}) { p -> go(now.value.first + (p.x / (width(this) / now.value.size())).toInt()) }) { val w = size.width / r.size(); val low = 20 * density * t.text; r.forEachIndexed { i, d -> val v = s.at(d); val h = (size.height - low * 2) * (if (v.ok) v.toFloat() / 100 else 0f); val met = s.met(d) == true; drawRoundRect(t.sunk, Offset(i * w + 2, low), Size(w - 4, size.height - low * 2), CornerRadius(min(t.corner, 5f) * density)); if (v.ok) { drawRoundRect(t.levels[Level.score(v, s.goalAt(d))], Offset(i * w + 2, size.height - low - h), Size(w - 4, h), CornerRadius(min(t.corner, 5f) * density)); if (w > 26 * density * t.text) word(tm, Fmt.n0(v) + if (met) " \u2713" else "", ty.small, t.ink, i * w + w / 2, 0f, .5f) }; if (w > 26 * density * t.text) word(tm, if (r.size() <= 7) Fmt.wdm(d) else "${d.date().dayOfMonth}", ty.tiny, t.dim, i * w + w / 2, size.height - low + 4 * density, .5f, w) } } }
private fun width(x: androidx.compose.ui.input.pointer.PointerInputScope) = x.size.width.toFloat()
/** The one change that would lift the coming week most, one click from a plan. */
@Composable private fun Next(st: Store, desk: Desk, m: Modifier) = Card("Worth trying next week", m) { val t = th; var w by remember(st.data) { mutableStateOf<List<Triple<S, Double, Double>>?>(null) }; LaunchedEffect(st.data) { w = withContext(Dispatchers.Default) { runCatching { Ground(st.data, st.today).wins() }.getOrDefault(emptyList()) } }; val l = w
    if (l == null) Txt("Trying each one…", ty.small, t.dim) else if (l.isEmpty()) Txt("You are close to all your goals. Keep going as you are.", ty.small, t.dim) else l.take(3).forEach { (s, g, k) -> Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("${s.label}: ${Fmt.stat(s, g)}", max = 1); Txt("about +${Fmt.n1(k)} Life Score a day", ty.small, t.dim, max = 1) }; TextBtn("Plan it", Icons.Rounded.Route) { desk.sheet = null; val b = desk.plans.new(); desk.plans.put((st.today + 1..st.today + 7).fold(b.copy(name = "${s.label} week".take(40))) { x, d -> x.put(d, s, g) }); desk.openPlan(b.id); desk.page = Page.TIMELINE } } } }
