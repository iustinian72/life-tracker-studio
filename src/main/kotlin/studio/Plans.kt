package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

/** The plans you made, which one you are changing, and what each leads to. */
class Plans(private val st: Store, private val scope: CoroutineScope) {
    var list by mutableStateOf(st.branches()); private set
    var active by mutableStateOf<String?>(null); private set
    val views = mutableStateMapOf<String, Shelf>(); val now get() = list.firstOrNull { it.id == active }
    var ground by mutableStateOf<Ground?>(null); private set
    var wins by mutableStateOf<List<Triple<S, Double, Double>>?>(null); private set
    private val grounds = HashMap<Int, Ground>(); private var from: AppData? = null; private val jobs = HashMap<String, Job>()
    /** What the plan leads to on a day, or null while it is being worked out. */
    fun led(b: Branch, k: String): ((Int) -> Double)? { val v = views[b.id] ?: return null; val g = grounds2[b.id] ?: return null; return { d -> g.led(b, v, k, d) } }
    private val grounds2 = mutableStateMapOf<String, Ground>()
    private fun land(made: Int): Ground = synchronized(grounds) { if (from !== st.data) { grounds.clear(); from = st.data }; grounds.getOrPut(made) { Ground(st.data, made) } }
    private fun work(b: Branch) { jobs[b.id]?.cancel(); jobs[b.id] = scope.launch { val v = withContext(Dispatchers.Default) { land(b.made).let { g -> g.plain; g to g.view(b) } }; ensureActive(); grounds2[b.id] = v.first; views[b.id] = v.second; if (active == b.id) ground = v.first } }
    /** Works everything out again, after the past changed. */
    fun refresh() { wins = null; list.filter { it.shown || it.id == active }.forEach(::work); if (active != null) best() }
    private fun best() { val b = now ?: return; jobs["wins"]?.cancel(); jobs["wins"] = scope.launch { delay(250); wins = withContext(Dispatchers.Default) { land(b.made).wins() } } }
    fun open(id: String?) { active = id; ground = null; if (id != null) { list.firstOrNull { it.id == id }?.let { if (!it.shown) put(it.copy(shown = true)) else work(it) }; wins = null; best() } }
    private val past = ArrayDeque<Branch>(); private val again = ArrayDeque<Branch>()
    /** [step] false joins this change to the one before, so a whole stroke is undone at once. */
    fun put(b: Branch, step: Boolean = true) { if (step) { list.firstOrNull { it.id == b.id }?.let { past.addLast(it); if (past.size > 100) past.removeFirst() }; again.clear() }; list = if (list.any { it.id == b.id }) list.map { if (it.id == b.id) b else it } else list + b; work(b); st.keepBranch(b) }
    private fun swap(a: ArrayDeque<Branch>, z: ArrayDeque<Branch>): Boolean { val i = a.indexOfLast { it.id == active }; if (i < 0) return false; val b = a.removeAt(i); now?.let(z::addLast); put(b, false); return true }
    /** Both say whether there was something to do. */
    fun undo() = swap(past, again)
    fun redo() = swap(again, past)
    /** Every visible plan with the Life Score it leads to and the difference it makes. */
    val table: List<Triple<Branch, Double, Double>> get() = list.filter { it.shown }.mapNotNull { b -> val v = views[b.id]; val g = grounds2[b.id]; if (v == null || g == null) null else g.life(b, v).let { (a, q) -> Triple(b, a, a - q) } }.sortedByDescending { it.second }
    fun new(): Branch { val n = generateSequence(1) { it + 1 }.first { k -> list.none { it.name == "Plan $k" } }; val b = Branch(name = "Plan $n", made = st.today, color = list.size % 4); put(b); open(b.id); return b }
    fun drop(id: String) { if (active == id) open(null); list = list.filter { it.id != id }; views.remove(id); st.dropBranch(id) }
}
fun Branch.tint(t: Theme) = listOf(t.accent, t.levels[6], t.levels[5], t.levels[2])[color.mod(4)]

/** Where the series is heading, as fog: dense where the value will most likely be, thin where it could still be. */
fun DrawScope.fog(s: Series, f: Ahead, w: Win, top: Float, h: Float, style: Trace, t: Theme, today: Int, m: TextMeasurer?, ty: Type?, tint: Color? = null) { if (!f.ok || w.to <= today + 1) return; val c = tint ?: t.cat(s.cat); val pad = min(h * .12f, 8.dp.toPx()); val ih = h - 2 * pad; val ppd = perDay(w); fun y(v: Double) = top + pad + (1 - s.part(v).toFloat()) * ih
    val a = max(today + 1, floor(w.from).toInt()); val b = min(today + 120, ceil(w.to).toInt()); if (b < a) return
    if (style == Trace.HEAT) { for (d in a..b) { val k = s.part(f.mean(d)).toFloat(); drawRoundRect(lerp(t.sunk, c, .12f + .88f * k).copy(alpha = .4f), Offset(x(w, d.toDouble()) + .75f, top + pad), Size(max(1f, ppd - 1.5f), ih), CornerRadius(min(t.corner, 4f))) }; return }
    val last = (today downTo today - 7).firstOrNull { s.at(it).ok }
    listOf(1.2816, .84, .52, .25).forEach { z -> val p = Path(); if (last != null) p.moveTo(x(w, last + .5), y(s.at(last))) else p.moveTo(x(w, a + .5), y(f.mean(a))); for (d in a..b) p.lineTo(x(w, d + .5), y(f.high(d, z))); for (d in b downTo a) p.lineTo(x(w, d + .5), y(f.low(d, z))); p.close(); drawPath(p, Brush.horizontalGradient(listOf(c.copy(alpha = .20f * (.3f + t.fog)), c.copy(alpha = .05f * (.3f + t.fog))), x(w, today + 1.0), x(w, today + 60.0))) }
    val p = Path(); if (last != null) p.moveTo(x(w, last + .5), y(s.at(last))); for (d in a..b) x(w, d + .5).let { xx -> if (d == a && last == null) p.moveTo(xx, y(f.mean(d))) else p.lineTo(xx, y(f.mean(d))) }; drawPath(p, c.copy(alpha = .75f), style = Stroke(1.3f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 5f))))
    if (m != null && ty != null && ppd > 52 * t.text && h >= 40.dp.toPx()) for (d in a..min(b, today + 14)) word(m, s.show(f.mean(d)), ty.small, t.dim, x(w, d + .5), y(f.mean(d)) - 19 * density * t.text, .5f, ppd - 4) }
/** A plan drawn over the fog, with a handle on every day you set yourself. */
fun DrawScope.planned(s: Series, b: Branch, v: ((Int) -> Double)?, w: Win, top: Float, h: Float, t: Theme, hot: Boolean) { val c = b.tint(t); val pad = min(h * .12f, 8.dp.toPx()); val ih = h - 2 * pad; fun y(q: Double) = top + pad + (1 - s.part(q).toFloat()) * ih
    val st = S.entries.firstOrNull { "S:${it.name}" == s.key }; val a = max(b.made + 1, floor(w.from).toInt() - 1); val e = min(b.end, ceil(w.to).toInt() + 1)
    if (v != null) { val p = Path(); var on = false; for (d in a..e) { val q = v(d); if (!q.ok) { on = false; continue }; if (on) p.lineTo(x(w, d + .5), y(q)) else p.moveTo(x(w, d + .5), y(q)); on = true }; drawPath(p, c, style = Stroke((if (hot) 2f else 1.2f) * density, join = StrokeJoin.Round)) }
    if (st != null) for (d in a..e) b.plan[d]?.get(st)?.let { q -> val r = (if (hot) 4.2f else 2.6f) * density; val o = Offset(x(w, d + .5), y(q)); val p = Path().apply { moveTo(o.x, o.y - r); lineTo(o.x + r, o.y); lineTo(o.x, o.y + r); lineTo(o.x - r, o.y); close() }; drawPath(p, c); if (hot) drawPath(p, t.panel, style = Stroke(1f * density)) } }

@Composable fun PlanMenu(desk: Desk, close: () -> Unit) = Pop(close) { val p = desk.plans; val t = th; Column(Modifier.width(270.dp)) { if (p.list.isEmpty()) Txt("Paint how the coming weeks could go and see where it leads.", ty.small, t.dim, Modifier.padding(10.dp, 6.dp))
    p.list.forEach { b -> Row(Modifier.fillMaxWidth().press { desk.openPlan(if (p.active == b.id) null else b.id); close() }.padding(10.dp, 5.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(b.tint(t), CircleShape)); Column(Modifier.weight(1f)) { Txt(b.name, if (p.active == b.id) ty.label else ty.body, max = 1); Txt("From ${Fmt.date(b.made)}", ty.tiny, t.dim) }; IconBtn(if (b.shown) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, if (b.shown) "Hide ${b.name}" else "Show ${b.name}", size = 26.dp) { p.put(b.copy(shown = !b.shown)); if (b.shown && p.active == b.id) desk.openPlan(null) } } }
    Rule(); Pick("New plan", Icons.Rounded.Add) { desk.newPlan(); close() }; if (p.active != null) Pick("Stop planning", Icons.Rounded.Close) { desk.openPlan(null); close() } } }

@Composable fun PlanPanel(st: Store, desk: Desk, b: Branch) { val t = th; val p = desk.plans; val v = p.views[b.id]; val g = p.ground; val sh = st.shelf
    Row(verticalAlignment = Alignment.CenterVertically) { Entry(b.name, "Name", Modifier.weight(1f), { if (it.isBlank()) "A plan needs a name" else null }, st = ty.head, name = "Name of the plan") { p.put(b.copy(name = it.trim().take(40))) }; Spacer(Modifier.width(6.dp)); repeat(4) { i -> val c = b.copy(color = i).tint(t); Box(Modifier.padding(2.dp).size(18.dp).background(c, CircleShape).border(2.dp, if (b.color == i) t.ink else Color.Transparent, CircleShape).press("Colour ${i + 1}", shape = CircleShape) { p.put(b.copy(color = i)) }) }; IconBtn(Icons.Rounded.Close, "Stop planning (Esc)") { desk.openPlan(null) } }
    Txt("Drag up and down on any track to the right of now, across several days if you like. Hold Alt to take values away.", ty.small, t.dim)
    if (v == null || g == null) { Txt("Working it out…", ty.small, t.dim); return }
    val (plan, base) = remember(v, b, g) { g.life(b, v) }; val d = plan - base
    if (plan.ok) @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Big("Life Score with it", Fmt.n1(plan), "30 days on average", b.tint(t)); Big("As things are", Fmt.n1(base)); Big("Difference", if (abs(d) < .05) "0" else (if (d > 0) "+" else "\u2212") + Fmt.n1(abs(d)), c = senseColor(if (abs(d) < .3) 0 else sign(d).toInt())) }
    val set = b.plan.values.flatMap { it.keys }.distinct().sortedBy { it.ordinal }
    if (set.isNotEmpty()) { Txt("What you changed", ty.label); set.forEach { s -> val ds = b.plan.filter { s in it.value }; val m = ds.values.map { it.getValue(s) }.average(); val u = ds.keys.map { g.usual(s, it) }.filter { it.ok }.let { if (it.isEmpty()) Double.NaN else it.average() }
        Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(3.dp, 18.dp).background(t.cat(s.cat))); Spacer(Modifier.width(8.dp)); Column(Modifier.weight(1f)) { Txt("${s.label}: ${Fmt.stat(s, m)}", max = 1); Txt("${days(ds.size)}, usually ${Fmt.stat(s, u)}", ty.small, t.dim, max = 1) }; IconBtn(Icons.Rounded.Close, "Take ${s.label} out of the plan", size = 26.dp) { p.put(set.fold(b) { x, _ -> x }.copy(plan = b.plan.mapValues { it.value - s }.filterValues { it.isNotEmpty() })) } } } }
    if (p.list.count { it.shown } > 1) { Txt("Your plans side by side", ty.label); val l = remember(p.list, p.views.toMap()) { p.table }; l.forEach { (x, a, k) -> Row(Modifier.fillMaxWidth().press("Open ${x.name}") { desk.openPlan(x.id) }.padding(4.dp, 3.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(x.tint(t), CircleShape)); Txt(x.name, if (x.id == b.id) ty.label else ty.small, m = Modifier.weight(1f), max = 1); Txt(Fmt.n1(a), ty.small); Box(Modifier.width(44.dp), Alignment.CenterEnd) { Txt(Fmt.signed(k), ty.small, senseColor(if (abs(k) < .3) 0 else sign(k).toInt())) } } } }
    val past = b.made + 1..min(st.today, b.end); if (!past.isEmpty() && set.isNotEmpty() && sh != null) { Txt("Planned and what happened", ty.label); set.forEach { s -> val ds = b.plan.filter { it.key in past && s in it.value }.keys.filter { sh.of(s).at(it).ok }; if (ds.isNotEmpty()) { val pl = ds.map { b.plan.getValue(it).getValue(s) }.average(); val re = ds.map { sh.of(s).at(it) }.average(); Fact(s.label, "${Fmt.stat(s, pl)} planned, ${Fmt.stat(s, re)} real") } }
        val re = Part(sh.of(S.LIFE), past).mean; if (re.ok) Fact("Life Score", "${Fmt.n1(past.map { g.led(b, v, "S:LIFE", it) }.filter { it.ok }.average())} planned, ${Fmt.n1(re)} real") }
    Txt("Set it for the next 30 days", ty.label); val can = PLANNABLE.filter { st.data.shows(it) && (it.cat == null || st.data.on(it.cat!!)) }; var pick by remember { mutableStateOf(S.SLEEP) }; var whenn by remember { mutableStateOf("Every day") }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Choice(can.toList(), pick, { it.label }, Modifier.weight(1f)) { pick = it }; Entry("", hint(pick), Modifier.width(92.dp), { if (planRead(pick, it) == null) hint(pick) else null }, end = true, name = "Value for the plan") { x -> planRead(pick, x)?.let { q -> val from = max(b.made, st.today); p.put((from + 1..from + 30).filter { whenn == "Every day" || (Fmt.wd(it) >= 6) == (whenn == "Weekends") }.fold(b) { y, k -> y.put(k, pick, q) }) } } }
    Tabs(listOf("Every day", "Weekdays", "Weekends"), whenn, { it }) { whenn = it }
    val w = p.wins; Txt("What would lift you most", ty.label); if (w == null) Txt("Trying each one…", ty.small, t.dim) else if (w.isEmpty()) Txt("You are close to all your goals. Nothing stands out.", ty.small, t.dim) else w.take(5).forEach { (s, q, k) -> Row(Modifier.fillMaxWidth().press("Add ${s.label} to the plan") { val from = max(b.made, st.today); p.put((from + 1..from + 30).fold(b) { y, d2 -> y.put(d2, s, q) }) }.padding(4.dp, 3.dp), verticalAlignment = Alignment.CenterVertically) { Txt("${s.label}, ${Fmt.stat(s, q)}", ty.small, m = Modifier.weight(1f), max = 1); Txt("+${Fmt.n1(k)} a day", ty.small, tone(5)); Spacer(Modifier.width(4.dp)); Ico(Icons.Rounded.Add, size = 16.dp) } }
    Txt("Scores follow exactly from the days you paint. What other stats do is an estimate from your own patterns: they went together so far, which doesn't mean one causes the other.", ty.small, t.dim, Modifier.padding(top = 6.dp))
    Row { TextBtn("Copy", Icons.Rounded.ContentCopy) { p.put(b.copy(id = newId(), name = "${b.name} copy".take(40), color = b.color + 1)) }; TextBtn("Delete plan", Icons.Rounded.DeleteOutline) { p.drop(b.id) } } }
private fun hint(s: S) = when { s.f == "h" -> "7:30"; s.f == "clock" -> "23:00"; s.f == "yn" -> "80%"; else -> "Value" }
/** A typed value for a stat, or null when it makes no sense. */
fun planRead(s: S, x: String): Double? { val v = when (s.f) { "h" -> (if (':' in x || 'h' in x || 'm' in x) Parse.length(x)?.div(60) else Parse.number(x)); "clock" -> Parse.clock(x)?.div(60)?.let { if (s == S.BED && it < 12) it + 24 else it }; "yn" -> Parse.number(x.replace("%", ""))?.div(100); else -> Parse.number(x) } ?: return null
    val top = when (s.f) { "h" -> 24.0; "yn" -> 1.0; "1" -> 10.0; "pc" -> 100.0; "clock" -> 36.0; else -> 200000.0 }; return v.takeIf { it.ok && it in 0.0..top } }
