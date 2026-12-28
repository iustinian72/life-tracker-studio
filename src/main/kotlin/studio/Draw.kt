package com.lifetracker.studio

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/* The one drawing kit: every chart in the app is made of these pieces. */

fun DrawScope.x(w: Win, d: Double) = ((d - w.from) * size.width / w.days).toFloat()
fun DrawScope.perDay(w: Win) = (size.width / w.days).toFloat()
fun dayAt(w: Win, x: Float, width: Float) = w.from + x * w.days / max(1f, width)

/** Text that is only drawn when it can be. Returns its width. */
fun DrawScope.word(m: TextMeasurer, s: String, st: TextStyle, c: Color, x: Float, y: Float, align: Float = 0f, max: Float = Float.MAX_VALUE, middle: Boolean = false, raw: Boolean = false): Float {
    if (s.isEmpty() || max < 8f) return 0f
    val l = m.measure(if (raw) s else Speech.say(s), st.copy(color = c), maxLines = 1, softWrap = false, overflow = if (max == Float.MAX_VALUE) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        constraints = if (max == Float.MAX_VALUE) Constraints() else Constraints(maxWidth = max.toInt()))
    drawText(l, topLeft = Offset(x - l.size.width * align, if (middle) y - l.size.height / 2f else y)); return l.size.width.toFloat() }

/** Joins points with a curve that never goes above or below them, so it doesn't invent highs and lows (Fritsch and Carlson, 1980). */
fun Path.curve(l: List<Offset>, round: Boolean, start: Boolean = true) { if (l.isEmpty()) return; if (start) moveTo(l[0].x, l[0].y) else lineTo(l[0].x, l[0].y); if (l.size < 3 || !round) { for (i in 1 until l.size) lineTo(l[i].x, l[i].y); return }
    val n = l.size; val d = FloatArray(n - 1) { (l[it + 1].y - l[it].y) / max(.001f, l[it + 1].x - l[it].x) }; val m = FloatArray(n) { i -> if (i == 0) d[0] else if (i == n - 1) d[n - 2] else if (d[i - 1] * d[i] <= 0) 0f else (d[i - 1] + d[i]) / 2 }
    for (i in 0 until n - 1) if (d[i] == 0f) { m[i] = 0f; m[i + 1] = 0f } else { val a = m[i] / d[i]; val b = m[i + 1] / d[i]; val q = a * a + b * b; if (q > 9) { val k = 3 / sqrt(q); m[i] = k * a * d[i]; m[i + 1] = k * b * d[i] } }
    for (i in 0 until n - 1) { val h = (l[i + 1].x - l[i].x) / 3; cubicTo(l[i].x + h, l[i].y + m[i] * h, l[i + 1].x - h, l[i + 1].y - m[i + 1] * h, l[i + 1].x, l[i + 1].y) } }

enum class Grain { DAY, WEEK, MONTH }
fun grain(ppd: Float) = if (ppd >= 2.2f) Grain.DAY else if (ppd * 7 >= 4f) Grain.WEEK else Grain.MONTH

/** Draws one series into a strip. Far out it shows weekly or monthly averages with the range behind them, close up every day with its value. */
fun DrawScope.series(s: Series, w: Win, top: Float, h: Float, style: Trace, t: Theme, m: TextMeasurer?, ty: Type?, hot: Int? = null, alpha: Float = 1f, goal: Boolean = true, tint: Color? = null) {
    val c = (tint ?: t.cat(s.cat)).copy(alpha = alpha); val pad = min(h * .12f, 8.dp.toPx()); val ih = h - 2 * pad; val ppd = perDay(w); val stroke = t.stroke.dp.toPx()
    fun y(v: Double) = top + pad + (1 - s.part(v).toFloat()) * ih
    val a = max(s.first, floor(w.from).toInt() - 1); val b = min(s.first + s.v.size - 1, ceil(w.to).toInt() + 1); if (b < a) return
    val g = grain(ppd); val base = y(s.lo)
    if (goal && s.goal != null && h >= 34.dp.toPx() && style != Trace.HEAT) { val p = Path(); var last = Double.NaN; var on = false
        for (d in a..b) { val q = s.goalAt(d); if (!q.ok) { on = false; continue }; if (!on) p.moveTo(x(w, d.toDouble()), y(q)) else if (q != last) p.lineTo(x(w, d.toDouble()), y(q)); p.lineTo(x(w, d + 1.0), y(q)); on = true; last = q }
        drawPath(p, t.dim.copy(alpha = .55f * alpha), style = Stroke(1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))) }
    // points: centre, value
    val far = if (g == Grain.WEEK) s.weeks else if (g == Grain.MONTH) s.months else null
    val from = far?.indexOfFirst { it.to > a } ?: a; val to = far?.indexOfLast { it.from <= b } ?: b; if (from < 0) return
    fun mid(i: Int) = if (far == null) x(w, i + .5) else x(w, (far[i].from + far[i].to) / 2.0)
        fun v(i: Int) = if (far == null) s.at(i) else far[i].mean
    fun left(i: Int) = if (far == null) x(w, i.toDouble()) else x(w, far[i].from.toDouble())
        fun right(i: Int) = if (far == null) x(w, i + 1.0) else x(w, far[i].to.toDouble())
    when (style) {
        Trace.HEAT -> for (i in from..to) { val q = v(i); if (!q.ok) continue; val l = left(i); val gap = if (right(i) - l > 5f) 1.5f else 0f; val k = s.part(q).toFloat()
            drawRoundRect(lerp(t.sunk, c, .12f + .88f * k).copy(alpha = alpha), Offset(l + gap / 2, top + pad), Size(max(1f, right(i) - l - gap), ih), CornerRadius(min(t.corner, 4f))) }
        Trace.BARS -> { val paint: Brush = if (t.soft) Brush.verticalGradient(listOf(lerp(c, Color.White, if (t.dark) .18f else 0f).copy(alpha = alpha), c.copy(alpha = .55f * alpha)), top + pad, base) else SolidColor(c); for (i in from..to) { val q = v(i); if (!q.ok) continue; val l = left(i); val bw = max(1f, (right(i) - l) * if (right(i) - l > 4) .72f else 1f); val yy = y(q); val hh = max(if (q > 0) 1.5f else .8f, base - yy)
            drawRoundRect(if (hot != null && far == null && i == hot) SolidColor(t.ink) else if (q > 0) paint else SolidColor(c.copy(alpha = .3f * alpha)), Offset((left(i) + right(i)) / 2 - bw / 2, base - hh), Size(bw, hh), CornerRadius(if (t.soft) min(bw / 2, 7f) else min(bw / 3, min(t.corner, 3f)))) } }
        else -> {
            if (far != null) { val band = Path(); var run = ArrayList<Int>(); fun flush() { if (run.size > 1) { band.moveTo(mid(run[0]), y(far[run[0]].hi)); run.forEach { band.lineTo(mid(it), y(far[it].hi)) }; run.reversed().forEach { band.lineTo(mid(it), y(far[it].lo)) }; band.close() }; run = ArrayList() }
                for (i in from..to) if (far[i].mean.ok) run.add(i) else flush(); flush(); drawPath(band, c.copy(alpha = .16f * alpha)) }
            val p = Path(); val fill = Path(); val round = t.soft && (if (far == null) ppd else (mid(to) - mid(from)) / max(1, to - from)) > 3f; var run2 = ArrayList<Offset>()
            fun close() { if (run2.isNotEmpty()) { p.curve(run2, round); if (style == Trace.AREA && run2.size > 1) { fill.curve(run2, round); fill.lineTo(run2.last().x, base); fill.lineTo(run2[0].x, base); fill.close() } }; run2 = ArrayList() }
            if (style != Trace.DOTS) { for (i in from..to) { val q = v(i); if (!q.ok) close() else run2.add(Offset(mid(i), y(q))) }; close()
                if (style == Trace.AREA) drawPath(fill, Brush.verticalGradient(listOf(c.copy(alpha = .42f * alpha), c.copy(alpha = .03f * alpha)), top, top + h))
                if (t.glow > 0) { if (!t.soft) drawPath(p, c.copy(alpha = .10f * t.glow * alpha), style = Stroke(stroke * 9, join = StrokeJoin.Round, cap = StrokeCap.Round)); drawPath(p, c.copy(alpha = (if (t.soft) .3f else .22f) * t.glow * alpha), style = Stroke(stroke * if (t.soft) 3f else 4f, join = StrokeJoin.Round, cap = StrokeCap.Round)) }
                drawPath(p, c, style = Stroke(stroke, join = StrokeJoin.Round, cap = StrokeCap.Round)) }
            val r = (if (ppd > 26) 3.4f else 2.2f).dp.toPx() * .8f
            for (i in from..to) { val q = v(i); if (!q.ok) continue; val lone = !(i > from && v(i - 1).ok) && !(i < to && v(i + 1).ok)
                if (style == Trace.DOTS || lone || far == null && ppd > 13) { val o = Offset(mid(i), y(q)); val met = if (far == null) s.met(i) else null
                    if (style == Trace.DOTS && ppd <= 13) drawCircle(c, max(1.2f, min(r, ppd * .4f)), o) else { drawCircle(c, r, o); if (met == false) drawCircle(t.panel, r * .52f, o) } } }
        }
    }
    if (hot != null && far == null && s.at(hot).ok && style != Trace.HEAT && style != Trace.BARS) { val o = Offset(mid(hot), y(s.at(hot))); drawCircle(t.panel, 5.5.dp.toPx(), o); drawCircle(c, 4.dp.toPx(), o) }
    if (m != null && ty != null && far == null && ppd > 52 * t.text && h >= 40.dp.toPx() && style != Trace.HEAT) for (i in a..b) { val q = s.at(i); if (!q.ok) continue; val yy = y(q); val th = 15.dp.toPx() * t.text
        word(m, s.show(q), ty.small, t.ink.copy(alpha = .85f * alpha), mid(i), if (yy - th - 5 < top) yy + 5 else yy - th - 4, .5f, ppd - 4) }
}

class Tick(val day: Int, val text: String, val strong: Boolean)
/** Two rows of time: the small one fits the zoom, the big one says which month or year it is in. */
fun ticks(w: Win, ppd: Float, scale: Float): Pair<List<Tick>, List<Tick>> { val a = floor(w.from).toInt(); val b = ceil(w.to).toInt(); val u = ppd / scale
    fun months(step: Int, text: (Int) -> String, strong: (Int) -> Boolean) = buildList { var d = a.date().withDayOfMonth(1); while ((d.monthValue - 1) % step != 0) d = d.minusMonths(1); while (d.ep() <= b) { add(Tick(d.ep(), text(d.ep()), strong(d.ep()))); d = d.plusMonths(step.toLong()) } }
    fun years() = buildList { var y = a.date().year; while (day(y, 1, 1) <= b) { add(Tick(day(y, 1, 1), "$y", true)); y++ } }
    val mon = { d: Int -> Fmt.MON[d.date().monthValue - 1] }; val jan = { d: Int -> d.date().monthValue == 1 }
    return when {
        u >= 58 -> (a..b).map { Tick(it, "${Fmt.WD[Fmt.wd(it) - 1]} ${it.date().dayOfMonth}", Fmt.wd(it) == 1) } to months(1, { Fmt.month(it) }) { true }
        u >= 21 -> (a..b).map { Tick(it, "${it.date().dayOfMonth}", Fmt.wd(it) == 1) } to months(1, { Fmt.month(it) }) { true }
        u >= 5.5 -> (a - Fmt.wd(a) + 1..b step 7).map { Tick(it, "${it.date().dayOfMonth}", false) } to months(1, { Fmt.month(it) }) { true }
        u >= 1.1 -> months(1, mon, jan) to years(); u >= .36 -> months(3, mon, jan) to years(); else -> months(6, mon, jan) to years()
    } }

/** Round numbers for an axis. */
fun nice(lo: Double, hi: Double, n: Int = 4): List<Double> { if (!(hi > lo)) return listOf(lo); val raw = (hi - lo) / n; val p = 10.0.pow(floor(log10(raw))); val s = listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * p >= raw - 1e-12 } * p; var v = ceil(lo / s - 1e-9) * s; return buildList { while (v <= hi + s * 1e-9) { add(if (abs(v) < s * 1e-9) 0.0 else v); v += s } } }
/** Where a chart draws, with its scales. */
class Plot(val area: Rect, val x0: Double, val x1: Double, val y0: Double, val y1: Double) { fun x(v: Double) = (area.left + (v - x0) / (x1 - x0) * area.width).toFloat()
    fun y(v: Double) = (area.bottom - (v - y0) / (y1 - y0) * area.height).toFloat()
    fun at(v: Double, w: Double) = Offset(x(v), y(w)) }
/** Grid lines with their numbers on the left. Returns the plot to draw in. */
fun DrawScope.plot(x0: Double, x1: Double, y0: Double, y1: Double, t: Theme, tm: TextMeasurer, ty: Type, say: (Double) -> String, bottom: Float = 23f, left: Float = 56f): Plot { val k = density * t.text; val p = Plot(Rect(left * k, 8 * k, size.width - 8 * k, size.height - bottom * k), x0, x1, y0, y1)
    nice(y0, y1).forEach { v -> val yy = p.y(v); drawLine(t.line.copy(alpha = .7f), Offset(p.area.left, yy), Offset(p.area.right, yy)); word(tm, say(v), ty.tiny, t.dim, p.area.left - 7 * k, yy, 1f, p.area.left - 8 * k, true) }; return p }
fun DrawScope.line(p: Plot, l: List<Pair<Double, Double>>, c: Color, w: Float, dash: Boolean = false, fill: Boolean = false) { val path = Path(); var on = false; var first = 0f; var last = 0f; l.forEach { (a, b) -> if (!b.ok) on = false else { val o = p.at(a, b); if (on) path.lineTo(o.x, o.y) else { path.moveTo(o.x, o.y); first = o.x }; on = true; last = o.x } }
    if (fill && last > first) { val f = Path().apply { addPath(path); lineTo(last, p.area.bottom); lineTo(first, p.area.bottom); close() }; drawPath(f, Brush.verticalGradient(listOf(c.copy(alpha = .3f), c.copy(alpha = .02f)), p.area.top, p.area.bottom)) }
    if (w > 2f && !dash) drawPath(path, c.copy(alpha = .16f), style = Stroke(w * 4 * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, c, style = Stroke(w * density, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = if (dash) PathEffect.dashPathEffect(floatArrayOf(5f, 5f)) else null)) }
