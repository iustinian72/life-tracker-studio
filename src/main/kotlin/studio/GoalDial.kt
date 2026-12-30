package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** A goal against the days you really had: where it lies among them, and how often it would have been met. */
class Dial(val g: GoalDef, /** Values of the last 90 days, the newest last. Times are in hours, and bedtimes after midnight count on from 24. */ val vals: List<Double>, private val unit: Double) {
    enum class Way { UP, DOWN, NEAR }
    val way = when (g.key) { in NEAR -> Way.NEAR; in DOWN -> Way.DOWN; else -> Way.UP }
    /** From what is stored to what is drawn, and back. */ fun scale(v: Double) = if (g.kind != "clock") v else (v / 60).let { if (g.key == G.BED && it < 12) it + 24 else it }
    fun back(x: Double): Double { val s = round(x / unit) * unit; return if (g.kind != "clock") round(s * 1e6) / 1e6 else round(s * 60).mod(1440.0) }
    fun hit(v: Double, x: Double) = when (way) { Way.UP -> x >= v - 1e-9; Way.DOWN -> x <= v + 1e-9; Way.NEAR -> abs(x - v) <= abs(v) * .05 + 1e-9 }
    /** How many of the last 30 values would meet a goal at [x]. */ fun met(x: Double): Pair<Int, Int> = vals.takeLast(30).let { l -> l.count { hit(x, it) } to l.size }
    private val sorted = vals.sorted(); private fun q(p: Double) = sorted[((sorted.size - 1) * p).roundToInt()]
    /** Goals taken from your own days, with a word for each. */ val ideas: List<Pair<String, Double>> = if (vals.size < 10) emptyList() else when (way) { Way.UP -> listOf("Easy" to .2, "Fair" to .42, "Ambitious" to .75); Way.DOWN -> listOf("Easy" to .8, "Fair" to .58, "Ambitious" to .25); Way.NEAR -> listOf("As usual" to .5) }.map { (n, p) -> n to back(q(p)) }.distinctBy { it.second }.filter { it.second > 0 || g.kind == "clock" }
    val fair: Double? get() = ideas.firstOrNull { it.first == "Fair" || it.first == "As usual" }?.second
    val lo: Double; val hi: Double
    init { val a = sorted.first(); val b = sorted.last(); val pad = max((b - a) * .12, unit * 3); val top = if (g.unit == "of 10") 10.0 else if (g.unit == "%") 100.0 else Double.MAX_VALUE; lo = max(if (g.kind == "clock") -1e9 else 0.0, a - pad); hi = min(top, b + pad) }
    companion object { private val DOWN = setOf(G.SLEEP_MAX, G.BED, G.WAKE, G.PC, G.PHONE); private val NEAR = setOf(G.KCAL, G.CARBS, G.FATS, G.PROTEIN)
        private val UNIT = mapOf(G.STEPS to 250.0, G.WATER to 50.0, G.KCAL to 10.0, G.FOCUS to 5.0, G.PROD to .5, G.MOOD to .5, G.SOCIAL to .5)
        /** null when it is a goal over weeks or months, or when there are too few days to say anything. */
        fun of(g: GoalDef, s: Series?, today: Int): Dial? { if (s == null || g.key in setOf(G.RUN, G.WEIGHT, G.SAVINGS, G.IMPULSE, G.NOSPEND)) return null; val l = (today - 89..today).map { s.at(it) }.filter { it.ok }; return if (l.size < 5 || l.max() - l.min() < 1e-9) null else Dial(g, l, UNIT[g.key] ?: if (g.kind == "h" || g.kind == "clock") 1 / 12.0 else 1.0) } } }

/** Your days as dots, and the goal as a line to pull. What changes while you pull is told at once; it is kept when you let go. */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.ui.text.ExperimentalTextApi::class) @Composable fun GoalDial(x: Dial, now: Double?, c: Color, set: (Double) -> Unit) { val t = th; val tm = rememberTextMeasurer(); val type = ty; var pull by remember(now, x) { mutableStateOf<Double?>(null) }; val at = pull ?: now?.let(x::scale); val ease by animateFloatAsState((at ?: x.lo).toFloat(), if (pull != null || t.motion <= 0) snap() else spring(.7f, 260f)); val save by rememberUpdatedState(set); val (m, n) = if (at == null) 0 to x.vals.takeLast(30).size else x.met(at)
    val bins = remember(x) { val k = 40; val by = IntArray(k); x.vals.map { v -> val b = ((v - x.lo) / (x.hi - x.lo) * k).toInt().coerceIn(0, k - 1); Triple(v, b, by[b]++) } to by.max() }
    Canvas(Modifier.fillMaxWidth().height((104 * t.tall).dp).pointerHoverIcon(PointerIcon(java.awt.Cursor(java.awt.Cursor.E_RESIZE_CURSOR))).semantics { contentDescription = Speech.say("${x.g.label}: ${x.g.say(now)}. Pull to change") }.pointerInput(x) { fun v(px: Float) = x.scale(x.back(x.lo + (px / size.width).coerceIn(0f, 1f) * (x.hi - x.lo)))
        awaitEachGesture { val d = awaitFirstDown(); pull = v(d.position.x); d.consume(); while (true) { val e = awaitPointerEvent().changes.firstOrNull() ?: break; if (!e.pressed) { pull?.let { save(x.back(it)) }; break }; pull = v(e.position.x); e.consume() } } }) {
        val base = size.height - 20 * density; val w = size.width / 40; val r = min(w * .42f, (base - 24 * density) / (2.2f * bins.second.coerceAtLeast(3))); fun px(v: Double) = ((v - x.lo) / (x.hi - x.lo)).toFloat() * size.width
        val g = px(ease.toDouble()).coerceIn(4 * density, size.width - 4 * density)
        if (at != null) when (x.way) { Dial.Way.UP -> drawRect(Brush.horizontalGradient(listOf(c.copy(alpha = .2f), c.copy(alpha = .05f)), g, size.width), Offset(g, 22 * density), Size(size.width - g, base - 22 * density)); Dial.Way.DOWN -> drawRect(Brush.horizontalGradient(listOf(c.copy(alpha = .05f), c.copy(alpha = .2f)), 0f, g), Offset(0f, 22 * density), Size(g, base - 22 * density)); Dial.Way.NEAR -> { val a = px(ease * .95).coerceIn(0f, size.width); val b = px(ease * 1.05).coerceIn(0f, size.width); drawRect(c.copy(alpha = .17f), Offset(a, 22 * density), Size(b - a, base - 22 * density)) } }
        drawLine(t.ink.copy(alpha = .22f), Offset(0f, base), Offset(size.width, base), density)
        bins.first.forEachIndexed { i, (v, b, k) -> val on = at != null && x.hit(ease.toDouble(), v); val age = .45f + .55f * i / bins.first.size; drawCircle(if (on) c.copy(alpha = age) else t.dim.copy(alpha = .38f * age), r, Offset((b + .5f) * w, base - r - 1.5f * density - k * r * 2.2f)) }
        if (at != null) { drawLine(c, Offset(g, 20 * density), Offset(g, base), 2.6f * density, StrokeCap.Round); drawCircle(t.panel, 8.5f * density, Offset(g, base)); drawCircle(c, 6f * density, Offset(g, base)); word(tm, x.g.say(x.back(at)), type.label, t.ink, g.coerceIn(34 * density, size.width - 34 * density), 9 * density, .5f, middle = true) }
        word(tm, x.g.say(x.back(x.lo)), type.tiny, t.dim, 0f, size.height - 7 * density, 0f, middle = true); word(tm, x.g.say(x.back(x.hi)), type.tiny, t.dim, size.width, size.height - 7 * density, 1f, middle = true) }
    if (at == null) Txt("Click among your days to set it.", ty.small, t.dim) else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Canvas(Modifier.weight(1f).height(8.dp)) { val q = CornerRadius(size.height / 2); drawRoundRect(t.sunk, cornerRadius = q); if (n > 0 && m > 0) drawRoundRect(c, size = Size(max(size.height, size.width * m / n), size.height), cornerRadius = q) }; Txt("Met on $m of $n days", ty.small, if (pull != null) t.ink else t.dim, max = 1) }
    if (x.ideas.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { x.ideas.forEach { (n1, v) -> val on = now != null && abs(now - v) < 1e-6; Row(Modifier.background(if (on) c.copy(alpha = .26f) else t.sunk, PILL).press("$n1: ${x.g.say(v)}", shape = PILL) { save(v) }.padding(11.dp, 5.dp), Arrangement.spacedBy(6.dp)) { Txt(n1, ty.small, t.dim, max = 1); Txt(x.g.say(v), ty.small, max = 1) } } } }

/** On top of the page: how many goals there are, how it goes, and what to look at. */
enum class GoalView(val label: String) { ALL("All"), HARD("Often missed"), EASY("Met with ease"), NONE("Without a goal") }
@OptIn(ExperimentalLayoutApi::class) @Composable fun GoalTop(st: Store, l: List<GoalDef>, met: Map<String, Pair<Int, Int>>, missing: List<Pair<GoalDef, Double>>, view: GoalView, show: (GoalView) -> Unit) { val t = th; val a = st.shown; val set = l.filter { a.goal(it.key, st.today) != null }; val had = set.mapNotNull { met[it.key]?.takeIf { x -> x.second > 0 } }; val rate = if (had.isEmpty()) NA else had.sumOf { it.first }.toDouble() / had.sumOf { it.second }
    Row(Modifier.fillMaxWidth().lit().pane().padding(20.dp, 16.dp), Arrangement.spacedBy(22.dp), Alignment.CenterVertically) { val k by animateFloatAsState(if (rate.ok) rate.toFloat() else 0f, tween((900 * t.motion).toInt()))
        Box(Modifier.size(104.dp), Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val w = 7 * density; val n = max(1, set.size); set.forEachIndexed { i, g -> val c = t.cat(g.cat); val x = met[g.key]; val v = if (x == null || x.second == 0) 0f else x.first.toFloat() / x.second; val gap = 5f; val each = 360f / n; drawArc(c.copy(alpha = .2f), -90 + i * each + gap / 2, each - gap, false, Offset(w, w), Size(size.width - 2 * w, size.height - 2 * w), style = Stroke(w, cap = StrokeCap.Round)); if (v > .02f) drawArc(c, -90 + i * each + gap / 2, (each - gap) * v * (if (rate.ok && rate > 0) k / rate.toFloat() else 1f).coerceIn(0f, 1f), false, Offset(w, w), Size(size.width - 2 * w, size.height - 2 * w), style = Stroke(w, cap = StrokeCap.Round)) } }; Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (rate.ok) Fmt.pct(rate) else "–", ty.head, max = 1); Txt("met", ty.tiny, t.dim, max = 1) } }
        Column(Modifier.weight(1f), Arrangement.spacedBy(9.dp)) { Txt("${set.size} of ${l.size} goals are set", ty.title); Txt("Each piece of the ring is one goal, filled by how often you met it in the last 30 days. Pull the line in a card, or take one of the suggestions from your own days.", ty.small, t.dim)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { GoalView.entries.forEach { v -> Chip(v.label, view == v, t.accent) { show(v) } }; if (missing.isNotEmpty()) TextBtn("Fill in ${missing.size} from my days", Icons.Rounded.AutoFixHigh) { missing.forEach { (g, v) -> st.draft.put("goal:${g.key}", g.label, g.say(null), g.say(v)) { it.setGoal(g.key, v, st.today, st.today) } } } } } } }
