package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/**
 * One simple thing your days say about you: what [b] was like on days with much of [a], against the rest.
 * Only links that passed the luck filter get here. [cut] splits the days in two halves, [high] and [low] are the averages of [b] in them.
 */
class Conclusion(val a: S, val b: S, val lag: Int, val dots: List<Triple<Double, Double, Int>>, val cut: Double, val high: Double, val low: Double, val sa: Series, val sb: Series) {
    val up get() = high > low; private val what = b.label.lowercase()
    val title: String get() = "${if (a == S.BED) "Later nights" else if (a == S.WAKE) "Later mornings" else "More ${a.label.lowercase()}"}, ${if (up) "more" else "less"} $what${if (lag == 1) " the next day" else ""}"
    val text: String get() { val n = dots.count { it.first >= cut }; return "On your ${days(n)} with ${a.label.lowercase()} at ${sa.show(cut)} or more, $what ${if (lag == 1) "on the next day " else ""}averaged ${sb.show(high)}. On the other ${days(dots.size - n)} it was ${sb.show(low)}." }
    /** 1 when more of [a] goes with a better [b]. */ val good get() = if (b.dir == 0) 0 else if (up == (b.dir > 0)) 1 else -1 }
fun conclusion(l: Law, e: Engine, sh: Shelf): Conclusion? { val a = l.about.getOrNull(0) ?: return null; val b = l.about.getOrNull(1) ?: return null; val lag = if (l in e.lawsNext(sh)) 1 else 0; val sa = sh["S:${a.name}"] ?: return null; val sb = sh["S:${b.name}"] ?: return null
    val dots = (0 until e.n - lag).filter { e.use[it] && e.use[it + lag] && e[a][it].ok && e[b][it + lag].ok }.map { Triple(e[a][it], e[b][it + lag], e.date(it)) }; if (dots.size < 20) return null; val cut = dots.map { it.first }.sorted()[dots.size / 2]; val (hi, lo) = dots.partition { it.first >= cut }; if (hi.size < 8 || lo.size < 8) return null
    return Conclusion(a, b, lag, dots, cut, hi.map { it.second }.average(), lo.map { it.second }.average(), sa, sb) }
private fun Engine.lawsNext(sh: Shelf) = sh.sn.ins.nextDay
/** What there is to say, a new order every day. The ones where the two halves really differ come first. */
fun conclusions(sn: Snap, sh: Shelf): List<Conclusion> { val skip = setOf(S.SPENT, S.IMPULSE); val l = (sn.ins.sameDay.take(14) + sn.ins.nextDay.take(6)).filter { it.about.size == 2 && it.about.none { s -> s in skip || s.cat == null && s != S.LIFE } }.mapNotNull { conclusion(it, sn.e, sh) }.filter { (sh["S:${it.b.name}"]?.sense(it.high - it.low, 0.0) ?: 0) != 0 || it.b.dir == 0 }
    return l.shuffled(java.util.Random(sn.today * 31L)) }

@OptIn(ExperimentalLayoutApi::class) @Composable fun ConclusionCard(st: Store, desk: Desk, sn: Snap, sh: Shelf, m: Modifier) { val t = th; val ty = ty; val tm = rememberTextMeasurer(64); val all = remember(sn) { conclusions(sn, sh) }; var i by remember(sn) { mutableStateOf(0) }; val c = all.getOrNull(i % max(1, all.size)); var hot by remember { mutableStateOf<Offset?>(null) }
    val k = remember(c) { Animatable(if (t.motion > 0) 0f else 1f) }; LaunchedEffect(c) { k.animateTo(1f, tween((700 * t.motion).toInt().coerceAtLeast(1), easing = FastOutSlowInEasing)) }
    Column(m.pane().padding(20.dp, 16.dp), Arrangement.spacedBy(10.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Ico(Icons.Rounded.Lightbulb, t.accent2, 20.dp); Spacer(Modifier.width(8.dp)); Txt("Today's conclusion", ty.label, t.dim, Modifier.weight(1f), 1); if (all.size > 1) IconBtn(Icons.Rounded.Refresh, "Another one", size = 32.dp) { i++ } }
        if (c == null) { val n = sn.e.daysLogged; Txt("It is still watching", ty.head); Txt("Two or three months of days are needed before a link is more than luck. You have ${days(n)} so far.", c = t.dim); Canvas(Modifier.fillMaxWidth().height(10.dp)) { val r = CornerRadius(size.height / 2); drawRoundRect(t.sunk, cornerRadius = r); if (n > 0) drawRoundRect(t.shine, size = Size(max(size.height, size.width * (n / 75f).coerceIn(0f, 1f)), size.height), cornerRadius = r) }; return@Column }
        val ca = if (c.good >= 0) t.levels[5] else t.levels[1]; val cb = t.dim
        Txt(c.title, ty.head.copy(fontSize = ty.head.fontSize * 1.15f, lineHeight = ty.head.lineHeight * 1.12f)); Txt(c.text, c = t.dim)
        Canvas(Modifier.fillMaxWidth().weight(1f).heightIn(min = 120.dp).point({ hot = it }) { p -> }) { val xs = c.dots.map { it.first }; val ys = c.dots.map { it.second }; val x0 = xs.min(); val x1 = max(xs.max(), x0 + 1e-6); val y0 = ys.min(); val y1 = max(ys.max(), y0 + 1e-6); val q = plot(x0 - (x1 - x0) * .03, x1 + (x1 - x0) * .03, y0 - (y1 - y0) * .08, y1 + (y1 - y0) * .08, t, tm, ty, { c.sb.show(it) }, left = 66f)
            val cx = q.x(c.cut); drawRect(ca.copy(alpha = .08f), Offset(cx, q.area.top), Size(q.area.right - cx, q.area.height)); drawLine(t.dim.copy(alpha = .6f), Offset(cx, q.area.top), Offset(cx, q.area.bottom), 1.2f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * density, 5 * density))); word(tm, c.sa.show(c.cut), ty.tiny, t.ink, cx, q.area.bottom + 4 * density, .5f)
            word(tm, c.sa.show(x0), ty.tiny, t.dim, q.area.left, q.area.bottom + 4 * density); word(tm, "${c.sa.show(x1)} ${c.a.label.lowercase()}", ty.tiny, t.dim, q.area.right, q.area.bottom + 4 * density, 1f)
            val near = hot?.let { h -> c.dots.minByOrNull { (q.at(it.first, it.second) - h).getDistance() }?.takeIf { (q.at(it.first, it.second) - h).getDistance() < 16 * density } }; val jit = java.util.Random(5)
            c.dots.forEach { (x, y, d) -> val o = q.at(x, y) + Offset(0f, (jit.nextFloat() - .5f) * 5 * density); val hi = x >= c.cut; val now = d == st.today || c.lag == 1 && d == st.today - 1; drawCircle((if (hi) ca else cb).copy(alpha = (if (now) 1f else .42f) * k.value), (if (now) 6f else 3.4f) * density, o); if (now) { drawCircle(t.ink, 8.5f * density, o, style = Stroke(2 * density)); word(tm, if (c.lag == 1) "Yesterday" else "Today", ty.small, t.ink, o.x, o.y - 26 * density, if (o.x > size.width * .85f) 1f else .5f) } }
            fun avg(a: Float, b: Float, v: Double, col: Color) { val y = q.y(v); drawLine(col, Offset(a, y), Offset(a + (b - a) * k.value, y), 4 * density, StrokeCap.Round); val q2 = tm.measure(c.sb.show(v), ty.label).size; drawRoundRect(t.panel.copy(alpha = .88f), Offset(a + 4 * density, y - 27 * density), Size(q2.width + 12f * density, q2.height + 3f * density), CornerRadius(8 * density)); word(tm, c.sb.show(v), ty.label, col, a + 10 * density, y - 26 * density) }; avg(q.area.left + 4, cx - 5 * density, c.low, lerp(t.dim, t.ink, .5f)); avg(cx + 5 * density, q.area.right - 4, c.high, ca)
            near?.let { (x, y, d) -> tip(tm, "${Fmt.wdm(d)}: ${c.sa.show(x)}, ${c.sb.show(y)}", ty, t, hot!!) } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { TextBtn("Try it for two weeks", Icons.Rounded.Science) { desk.page = Page.TIMELINE; desk.newEvent(st.today..st.today + 13) }; TextBtn("See both on the timeline", Icons.AutoMirrored.Rounded.ShowChart) { desk.together(listOf(c.a, c.b)) } } } }
