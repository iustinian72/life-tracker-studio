package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

fun GoalDef.raw(v: Double?): String = if (v == null) "" else when (kind) { "h" -> (v * 60).roundToInt().let { "%d:%02d".format(it / 60, it % 60) }; "clock" -> v.roundToInt().let { "%02d:%02d".format(it / 60, it % 60) }; "pct" -> Fmt.trim(v * 100).replace(",", ""); else -> Fmt.trim(v).replace(",", "") }
fun GoalDef.say(v: Double?): String = if (v == null) "none" else when (kind) { "h" -> Fmt.dur(v); "clock" -> Fmt.clock(v / 60); "pct" -> Fmt.pct(v); else -> (Fmt.trim(v) + " " + unit).trim() }
/** null: no goal. NaN: can't be read. */
fun GoalDef.read(s: String): Double? { if (s.isBlank()) return null; val v = when (kind) { "h" -> (if (':' in s || 'h' in s || 'm' in s) Parse.length(s)?.div(60) else Parse.number(s)); "clock" -> Parse.clock(s); "pct" -> Parse.number(s.replace("%", ""))?.div(100); else -> Parse.number(s) } ?: return null
    val top = when (kind) { "h" -> 24.0; "clock" -> 1439.0; "pct" -> 1.0; else -> if (unit == "of 10") 10.0 else if (unit == "%") 100.0 else if (unit == "days") 7.0 else 100000.0 }; return if (v > top) Double.NaN else v }
fun GoalDef.wrong(s: String) = if (read(s)?.isNaN() == true) when (kind) { "h" -> "Hours, like 7.5 or 7:30"; "clock" -> "A time, like 23:00"; else -> "A number that makes sense here" } else null
/** Goals from before the first day count from the start. */
fun AppData.setGoal(k: String, v: Double?, from: Int, today: Int): AppData { val at = if (today < start) BASE else from; return copy(goals = goals + (k to ((goals[k] ?: emptyList()).filter { it.date != at } + Change(at, v)).sortedBy { it.date })) }

private val STAT_OF = S.entries.mapNotNull { s -> goalKey(s)?.let { it to s } }.toMap() + mapOf(G.SLEEP_MAX to S.SLEEP, G.SAVINGS to S.SAVED, G.IMPULSE to S.IMPULSE, G.RUN to S.RUN, G.NOSPEND to S.SPENT)
/** Goals over a month or a week are judged by their score, the others by the day's own value. */
private val METRIC = mapOf(G.RUN to M.RUN, G.SAVINGS to M.SAVINGS, G.IMPULSE to M.IMPULSE, G.NOSPEND to M.NOSPEND)
/** On how many of the last 30 days a goal was met, and out of how many. */
fun goalMet(shelf: Shelf, k: String): Pair<Int, Int> { val e = shelf.e; METRIC[k]?.let { m -> val v = e.last(e[m], 30).filter { it.ok }; return v.count { it >= 99.9 } to v.size }
    val s = STAT_OF[k]?.let { shelf["S:${it.name}"] } ?: return 0 to 0; val days = e.today - 29..e.today; val v = if (k == G.SLEEP_MAX) days.mapNotNull { d -> s.at(d).takeIf { it.ok }?.let { it <= (s.goal2?.getOrNull(e.idx(d)) ?: 99.0) + 1e-9 } } else if (k == G.SLEEP_MIN) days.mapNotNull { d -> s.at(d).takeIf { it.ok && s.goalAt(d).ok }?.let { it >= s.goalAt(d) - 1e-9 } } else days.mapNotNull { s.met(it) }; return v.count { it } to v.size }

@Composable fun GoalsPage(st: Store, desk: Desk) { val t = th; val shelf = st.shelf ?: return; var from by remember(st.today) { mutableStateOf(st.today) }; val a = st.shown; val sp = rememberLazyGridState(); var view by remember { mutableStateOf(GoalView.ALL) }; val shown = EVERYDAY.filter { it.cat in a.cats }; val met = remember(shelf) { shown.associate { it.key to goalMet(shelf, it.key) } }; val dials = remember(shelf) { shown.associate { g -> g.key to Dial.of(g, STAT_OF[g.key]?.let { shelf["S:${it.name}"] }, st.today) } }; val missing = shown.filter { a.goal(it.key, st.today) == null }.mapNotNull { g -> dials[g.key]?.fair?.let { g to it } }
    fun fits(g: GoalDef): Boolean { val v = a.goal(g.key, st.today); val (m, n) = met.getValue(g.key); return when (view) { GoalView.ALL -> true; GoalView.NONE -> v == null; GoalView.HARD -> v != null && n > 4 && m < n * .4; GoalView.EASY -> v != null && n > 4 && m >= n * .85 } }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(20.dp, 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Goals", ty.big); Txt("Pull the line through your days, or type over the number. Days before the change keep the goal they had, so old scores stay fair.", c = t.dim) }; if (st.today >= a.start || st.demo) Labeled("Changes count from", Modifier.width(190.dp)) { DateBox(from, st.today, name = "Changes count from") { from = it ?: st.today } } }
        Box(Modifier.weight(1f)) { LazyVerticalGrid(GridCells.Adaptive((370 * t.tall).dp), state = sp, contentPadding = PaddingValues(20.dp, 0.dp, 24.dp, 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "top") { GoalTop(st, shown, met, missing, view) { view = it } }
            if (shown.none(::fits)) item(span = { GridItemSpan(maxLineSpan) }, key = "none") { Txt("Nothing here right now.", c = t.dim, m = Modifier.padding(8.dp)) }
            a.cats.forEach { c -> val l = shown.filter { it.cat == c && fits(it) }; if (l.isNotEmpty()) { item(span = { GridItemSpan(maxLineSpan) }, key = c.name) { Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Box(Modifier.size(3.dp, 18.dp).background(t.cat(c))); Txt(c.label, ty.head) } }; items(l, key = { it.key }) { GoalCard(st, desk, shelf, it, from, dials[it.key]) } } } }
            VerticalScrollbar(rememberScrollbarAdapter(sp), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar()) } } }

@Composable private fun GoalCard(st: Store, desk: Desk, shelf: Shelf, g: GoalDef, from: Int, dial: Dial?) { val t = th; val a = st.shown; val now = a.goal(g.key, max(from, st.today)); fun put(v: Double?, at: Int = from) = st.draft.put("goal:${g.key}", g.label, g.say(st.data.goal(g.key, max(at, st.today))), g.say(v)) { it.setGoal(g.key, v, at, st.today) }
        val s = STAT_OF[g.key]?.let { shelf["S:${it.name}"] }; var past by remember { mutableStateOf(false) }; val changes = a.goals[g.key].orEmpty().sortedByDescending { it.date }; val up = st.snap?.w?.ladder?.firstOrNull { it.g.key == g.key }?.suggestion
    Column(Modifier.fillMaxWidth().lit().pane().padding(16.dp), Arrangement.spacedBy(9.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size((36 * t.tall).dp).background(t.cat(g.cat).copy(alpha = .2f), PILL), Alignment.Center) { Ico(iconFor(g.label) ?: CAT_ICON.getValue(g.cat), t.cat(g.cat), 20.dp) }; Column(Modifier.weight(1f)) { Txt(g.label, ty.title, max = 1); val (met, of) = remember(shelf, g) { goalMet(shelf, g.key) }; Txt(if (now == null) "No goal set" else if (of == 0) "Nothing to compare yet" else if (of == 1) (if (met == 1) "Met on the one day so far" else "Not met on the one day so far") else "Met on $met of the last $of days", ty.small, t.dim, max = 1) }
            Entry(g.raw(now), "none", Modifier.width((90 * t.tall).dp), { g.wrong(it) }, end = true, st = ty.num, name = g.label) { x -> put(g.read(x)) } }
        if (dial != null) GoalDial(dial, now, t.cat(g.cat)) { v -> put(v) } else if (s != null) { val w = Win(st.today - 89.0, st.today + 1.0); Canvas(Modifier.fillMaxWidth().height(58.dp).background(t.sunk.copy(alpha = .6f), corner()).clipToBounds().press("Show ${s.label} on the timeline") { if (desk.lanes.none { it.key == s.key }) desk.toggle(s.key); desk.page = Page.TIMELINE; desk.recent(90) }) { series(s, w, 0f, size.height, if (s.trace == Trace.LINE) t.trace.let { if (it == Trace.HEAT) Trace.LINE else it } else s.trace, t, null, null) } }
        val eta = remember(shelf, g) { if (now == null) null else runCatching { shelf.etas.all.firstOrNull { it.key == g.key } }.getOrNull() }; if (eta != null && eta.state != Eta.State.FEW && eta.state != Eta.State.FLAT) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Ico(if (eta.state == Eta.State.REACHED) Icons.Rounded.CheckCircle else if (eta.state == Eta.State.AWAY) Icons.Rounded.TrendingDown else Icons.Rounded.Event, if (eta.state == Eta.State.AWAY || eta.behind) tone(3) else t.levels[5]); Column { Txt(eta.title, ty.label); if (eta.text.isNotBlank()) Txt(eta.text, ty.small, t.dim) } }
        shelf.e.reference(g.key)?.let { r -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Ico(Icons.Rounded.MenuBook, t.dim); Column { Txt(r.text, ty.small); Txt(r.source, ty.tiny, t.dim, raw = true) } } }
        if (g.key == G.KCAL) remember(shelf) { shelf.e.upkeep() }?.let { u -> Column(Modifier.fillMaxWidth().background(t.cat(Cat.NUTR).copy(alpha = .13f), corner()).padding(12.dp, 10.dp), Arrangement.spacedBy(3.dp)) { Txt("Your weight stays put at about ${Fmt.n0(round(u.kcal / 10) * 10)} kcal", ty.label); Txt("From ${days(u.days)} of food and weight: between ${Fmt.n0(round(u.low / 10) * 10)} and ${Fmt.n0(round(u.high / 10) * 10)}. You ate ${Fmt.n0(u.eaten)}, and your weight moved ${Fmt.signed(u.perWeek)} kg a week.", ty.small, t.dim) } }
        Row(verticalAlignment = Alignment.CenterVertically) { Txt(g.how, ty.small, t.dim, Modifier.weight(1f)); if (dial != null && s != null) IconBtn(Icons.Rounded.ViewTimeline, "Show ${s.label} on the timeline", tint = t.dim) { if (desk.lanes.none { it.key == s.key }) desk.toggle(s.key); desk.page = Page.TIMELINE; desk.recent(90) } }
        if (up != null) Row(verticalAlignment = Alignment.CenterVertically) { Txt("You meet this one easily.", ty.small, m = Modifier.weight(1f)); TextBtn("Raise to ${g.say(up)}", Icons.AutoMirrored.Rounded.TrendingUp) { put(up, st.today) } }
        if (changes.isNotEmpty()) { Row(Modifier.press { past = !past }.padding(4.dp), verticalAlignment = Alignment.CenterVertically) { Txt(if (changes.size == 1) "1 change" else "${changes.size} changes", ty.small, t.accent); Ico(if (past) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, t.accent, 16.dp) }
            if (past) changes.forEach { c -> Row(verticalAlignment = Alignment.CenterVertically) { Txt("${g.say(c.value)}, ${if (c.date <= BASE) "from the start" else "from ${Fmt.date(c.date)}"}${if (c.note.isBlank()) "" else ". ${c.note}"}", ty.small, m = Modifier.weight(1f), max = 1); IconBtn(Icons.Rounded.Close, "Remove this change", size = 24.dp) { st.draft.add("past:${g.key}", g.label, "One change removed") { x -> x.copy(goals = x.goals + (g.key to x.goals[g.key].orEmpty().filter { it != c })) } } } } } } }
