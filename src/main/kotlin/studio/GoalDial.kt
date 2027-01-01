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
    /** One small step up or down from [now], in what is stored. */ fun step(now: Double?, by: Int): Double = back((now?.let(::scale) ?: scale(fair ?: back(sorted[sorted.size / 2]))) + by * unit * (if (g.kind == "h" || g.kind == "clock") 3 else if (g.key == G.STEPS) 2 else if (g.key == G.KCAL) 5 else if (g.key == G.WATER) 5 else 1)).let { v -> if (g.kind == "clock") v else v.coerceAtLeast(0.0) }
    val fair: Double? get() = ideas.firstOrNull { it.first == "Fair" || it.first == "As usual" }?.second
    val lo: Double; val hi: Double
    init { val a = sorted.first(); val b = sorted.last(); val pad = max((b - a) * .12, unit * 3); val top = if (g.unit == "of 10") 10.0 else if (g.unit == "%") 100.0 else Double.MAX_VALUE; lo = max(if (g.kind == "clock") -1e9 else 0.0, a - pad); hi = min(top, b + pad) }
    companion object { private val DOWN = setOf(G.SLEEP_MAX, G.BED, G.WAKE, G.PC, G.PHONE); private val NEAR = setOf(G.KCAL, G.CARBS, G.FATS, G.PROTEIN)
        private val UNIT = mapOf(G.STEPS to 250.0, G.WATER to 50.0, G.KCAL to 10.0, G.FOCUS to 5.0, G.PROD to .5, G.MOOD to .5, G.SOCIAL to .5)
        /** null when it is a goal over weeks or months, or when there are too few days to say anything. */
        fun of(g: GoalDef, s: Series?, today: Int): Dial? { if (s == null || g.key in setOf(G.RUN, G.WEIGHT, G.SAVINGS, G.IMPULSE, G.NOSPEND)) return null; val l = (today - 89..today).map { s.at(it) }.filter { it.ok }; return if (l.size < 5 || l.max() - l.min() < 1e-9) null else Dial(g, l, UNIT[g.key] ?: if (g.kind == "h" || g.kind == "clock") 1 / 12.0 else 1.0) } } }

/** Your days as dots, and the goal as a line to pull. What changes while you pull is told at once; it is kept when you let go. */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.ui.text.ExperimentalTextApi::class) @Composable fun GoalDial(x: Dial, now: Double?, c: Color, set: (Double) -> Unit) { val t = th; val tm = rememberTextMeasurer(); val type = ty; var pull by remember(now, x) { mutableStateOf<Double?>(null) }; val at = pull ?: now?.let(x::scale); val ease by animateFloatAsState((at ?: x.lo).toFloat(), if (pull != null || t.motion <= 0) snap() else spring(.7f, 260f)); val save by rememberUpdatedState(set); val (m, n) = if (at == null) 0 to x.vals.takeLast(30).size else x.met(at)
    Canvas(Modifier.fillMaxWidth().height((132 * t.tall).dp).pointerHoverIcon(PointerIcon(java.awt.Cursor(java.awt.Cursor.E_RESIZE_CURSOR))).semantics { contentDescription = Speech.say("${x.g.label}: ${x.g.say(now)}. Pull to change") }.pointerInput(x) { fun v(px: Float) = x.scale(x.back(x.lo + (px / size.width).coerceIn(0f, 1f) * (x.hi - x.lo)))
        awaitEachGesture { val d = awaitFirstDown(); pull = v(d.position.x); d.consume(); while (true) { val e = awaitPointerEvent().changes.firstOrNull() ?: break; if (!e.pressed) { pull?.let { save(x.back(it)) }; break }; pull = v(e.position.x); e.consume() } } }) {
        val q = dot; val base = ((size.height - 20 * density) / q).roundToInt() * q; val n0 = 26; val w = size.width / n0; val rows = ((base - 16 * density) / (4 * q)).toInt().coerceAtLeast(3); fun px(v: Double) = ((v - x.lo) / (x.hi - x.lo)).toFloat() * size.width
        val by = IntArray(n0); val hits = IntArray(n0); x.vals.forEach { v -> val b = ((v - x.lo) / (x.hi - x.lo) * n0).toInt().coerceIn(0, n0 - 1); by[b]++; if (at != null && x.hit(ease.toDouble(), v)) hits[b]++ }; val most = by.max().coerceAtLeast(1)
        for (b in 0 until n0) { val k = if (by[b] == 0) 0 else (by[b].toFloat() / most * rows).roundToInt().coerceAtLeast(1); val lit = if (by[b] == 0) 0 else (k * hits[b].toFloat() / by[b]).roundToInt(); val bx = (b * w / q).roundToInt() * q; val bw = ((w / q).toInt() - 1).coerceAtLeast(1) * q; for (r in 0 until k) drawRect(if (r < lit) c else lerp(c, t.panel, .68f), Offset(bx, base - (r + 1) * 4 * q + q), Size(bw, 3 * q)) }
        drawRect(t.hair, Offset(0f, base + q), Size(size.width, q))
        if (at != null) { val g = (px(ease.toDouble()).coerceIn(4 * q, size.width - 4 * q) / q).roundToInt() * q; drawRect(t.panel, Offset(g - 2 * q, 0f), Size(4 * q, base)); drawRect(t.ink, Offset(g - q / 2, 0f), Size(q, base)); drawRect(t.ink, Offset(g - 4 * q, 0f), Size(8 * q, 8 * q)); if (pull != null) word(tm, x.g.say(x.back(at)), type.label, t.ink, (g + 9 * q).coerceAtMost(size.width - 60 * density), 8 * q / 2, 0f, middle = true) }
        word(tm, x.g.say(x.back(x.lo)), type.tiny, t.dim, 0f, size.height - 7 * density, 0f, middle = true); word(tm, "your last 90 days", type.tiny, t.dim, size.width / 2, size.height - 7 * density, .5f, middle = true); word(tm, x.g.say(x.back(x.hi)), type.tiny, t.dim, size.width, size.height - 7 * density, 1f, middle = true) }
    if (at == null) Txt("Click among your days to set it.", ty.small, t.dim) else if (pull != null) Txt("Met on $m of $n days", ty.small)
    if (x.ideas.isNotEmpty()) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(7.dp)) { x.ideas.forEach { (n1, v) -> val on = now != null && abs(now - v) < 1e-6; Column(Modifier.weight(1f).background(if (on) lerp(t.sunk, t.cats[2], .34f) else t.sunk, PILL).press("$n1: ${x.g.say(v)}", shape = PILL) { save(v) }.padding(6.dp, 5.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(n1, ty.tiny, if (on) t.ink else t.dim, max = 1); Txt(x.g.say(v).removeSuffix(" steps"), ty.label, max = 1) } } } }

/** Which goals the page shows. */
enum class GoalView(val label: String) { ALL("All"), HARD("Often missed"), EASY("Met with ease"), NONE("Without a goal") }
