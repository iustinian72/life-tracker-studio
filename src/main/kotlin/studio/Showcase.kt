package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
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

/** Grows from 0 to 1 once, when a page opens. */
@Composable private fun rise(ms: Int = 700): State<Float> { val t = th; val k = remember { Animatable(if (t.motion > 0) 0f else 1f) }; LaunchedEffect(Unit) { k.animateTo(1f, tween((ms * t.motion).toInt().coerceAtLeast(1), easing = FastOutSlowInEasing)) }; return k.asState() }

// ---------- money: the month as a skyline ----------
/** What each day of the month went to. The five biggest categories of the last 90 days have a colour of their own, the rest share one. */
class City(m: Money) { private val a = m.e.data; private val near = m.exp.filter { it.date > m.e.today - 90 }; private val big = near.groupBy { it.category }.mapValues { x -> x.value.sumOf { it.amount } }.entries.sortedByDescending { it.value }.take(5).map { it.key }
    /** In the order of your own list, so a colour doesn't jump when the amounts change. */ val names = big.sortedBy { a.categories.indexOf(it).let { i -> if (i < 0) 999 else i } }
    /** For every day of the month: the parts from the ground up, the last one is everything else. */ val floors: List<DoubleArray> = List(m.dim) { DoubleArray(names.size + 1) }.also { l -> m.exp.filter { it.date >= m.mStart && it.date <= m.e.today }.forEach { x -> l[x.date - m.mStart][names.indexOf(x.category).let { if (it < 0) names.size else it }] += x.amount } }
    /** Bills on their way. */ val coming: Map<Int, List<Due>> = m.dueNow.filter { !it.income }.groupBy { it.date - m.mStart }
    val top = max(10.0, max(floors.maxOf { it.sum() }, coming.values.maxOfOrNull { l -> l.sumOf { it.amount } } ?: 0.0)) }
@OptIn(ExperimentalLayoutApi::class) @Composable fun Skyline(st: Store, desk: Desk, m: Money, w: Modifier) { val t = th; val ty = ty; val tm = rememberTextMeasurer(128); val city = remember(m) { City(m) }; val k = rise(); var hot by remember { mutableStateOf<Offset?>(null) }; val cs = city.names.indices.map { t.cats[it] } + t.dim; val free = (0 until m.dom).count { city.floors[it].sum() == 0.0 && st.data.start <= m.mStart + it }
    Card("${Fmt.month(st.today)}, day by day", w, if (free > 0) "${many(free, "day")} without spending, marked with a dot" else "Each block is what a day went to") {
        Canvas(Modifier.fillMaxWidth().height((210 * t.tall).dp).point({ hot = it }) { desk.money = MoneyTab.LOG }) { val p = plot(0.0, m.dim.toDouble(), 0.0, city.top * 1.06, t, tm, ty, { Fmt.n0(it) }); val cell = p.area.width / m.dim; val bw = min(cell * .74f, 34 * density); val r = if (t.soft) min(bw / 3.2f, 7 * density) else min(t.corner, 3f); val gap = 2 * density; val at = hot?.takeIf { p.area.contains(it) }?.let { ((it.x - p.area.left) / cell).toInt().coerceIn(0, m.dim - 1) }
            for (d in 0 until m.dim) { val x = p.area.left + (d + .5f) * cell - bw / 2; val today = d == m.dom - 1; val al = if (at == null || at == d) 1f else .45f; val up = (k.value * 1.5f - .5f * d / m.dim).coerceIn(0f, 1f)
                if (today) drawRoundRect(t.accent.copy(alpha = .13f), Offset(x - (cell - bw) / 2, p.area.top), Size(cell, p.area.height), CornerRadius(r))
                if (d % 5 == 4 || d == 0 || today) word(tm, "${d + 1}", ty.tiny, if (today) t.ink else t.dim, x + bw / 2, p.area.bottom + 4 * density, .5f)
                var y = p.area.bottom; val f = city.floors[d]; f.forEachIndexed { i, v -> if (v > 0) { val h = ((v / (city.top * 1.06)) * p.area.height).toFloat() * up; val hh = max(1.5f, h - gap); drawRoundRect(if (t.soft) Brush.verticalGradient(listOf(lerp(cs[i], Color.White, if (t.dark) .2f else 0f).copy(alpha = al), cs[i].copy(alpha = .78f * al)), y - hh, y) else SolidColor(cs[i].copy(alpha = al)), Offset(x, y - hh), Size(bw, hh), CornerRadius(min(r, hh / 2))); y -= h } }
                if (d < m.dom && f.sum() == 0.0 && st.data.start <= m.mStart + d) drawCircle(t.levels[5].copy(alpha = al * up), min(bw / 3, 4.5f * density), Offset(x + bw / 2, p.area.bottom - 8 * density))
                city.coming[d]?.let { l -> val h = ((l.sumOf { it.amount } / (city.top * 1.06)) * p.area.height).toFloat() * up; drawRoundRect(t.accent.copy(alpha = .14f * al), Offset(x, y - h), Size(bw, h), CornerRadius(min(r, h / 2))); drawRoundRect(t.accent.copy(alpha = al), Offset(x, y - h), Size(bw, h), CornerRadius(min(r, h / 2)), Stroke(1.4f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * density, 3 * density)))) } }
            at?.let { d -> val f = city.floors[d]; val l = f.toList().mapIndexedNotNull { i, v -> if (v > 0) "${city.names.getOrElse(i) { "Everything else" }}: ${lei(v)}" else null }.reversed() + city.coming[d].orEmpty().map { "${it.name}: ${exact(it.amount)} lei to come" }; tip(tm, (listOf(Fmt.wdm(m.mStart + d) + if (f.sum() > 0) ", ${lei(f.sum())}" else "") + l.ifEmpty { listOf(if (d >= m.dom) "Still to come" else "Nothing spent") }).joinToString("\n"), ty, t, hot!!) } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { city.names.forEachIndexed { i, n -> Key(n, cs[i]) }; Key("Everything else", t.dim); if (city.coming.isNotEmpty()) Key("Bills to come", t.accent) } } }

// ---------- journal: a year of moods ----------
/** The last year as dots, a week in each column. Coloured from your own low days to your own high ones, as most people use only a few of the ten numbers. A big dot has a page. */
fun moodRange(l: List<Double>): Pair<Double, Double> { if (l.size < 10) return 1.0 to 10.0; val s = l.sorted(); val a = s[(s.size * .05).toInt()]; val b = s[(s.size * .95).toInt().coerceAtMost(s.size - 1)]; return if (b - a < 2) (a + b) / 2 - 1 to (a + b) / 2 + 1 else a to b }
@Composable fun MoodYear(st: Store, shelf: Shelf, d: Int, pick: (Int) -> Unit) { val t = th; val ty = ty; val tm = rememberTextMeasurer(32); val s = shelf.of(S.MOOD); val c = t.cat(Cat.MOOD); val k = rise(900); var hot by remember { mutableStateOf<Offset?>(null) }; val from = st.today - Fmt.wd(st.today) + 1 - 52 * 7; val pages = remember(st.data.days) { st.data.days.filterValues { it.note.isNotBlank() }.keys }; val now = rememberUpdatedState(from); val (lo, hi) = remember(s) { moodRange((from..st.today).map { s.at(it) }.filter { it.ok }) }; val low = t.cats[2]
    fun day(p: Offset, w: Float, h: Float): Int? { val cw = w / 53; val ch = (h - 18 * st.density) / 7; val x = (p.x / cw).toInt(); val y = (p.y / ch).toInt(); return if (x in 0..52 && y in 0..6) (now.value + x * 7 + y).takeIf { it <= st.today } else null }
    Canvas(Modifier.fillMaxWidth().height(128.dp).point({ hot = it }) { p -> day(p, size.width.toFloat(), size.height.toFloat())?.let(pick) }) { val cw = size.width / 53; val ch = (size.height - 18 * density) / 7; val q = min(cw, ch); var last = 0; val on = hot?.let { day(it, size.width, size.height) }
        for (x in 0..52) { val m = (from + x * 7).date().monthValue; if (m != last && x < 51 && (x > 0 || (from + 21).date().monthValue == m)) word(tm, Fmt.MON[m - 1], ty.tiny, t.dim, x * cw, size.height - 16 * density); last = m
            for (y in 0..6) { val i = from + x * 7 + y; if (i > st.today) continue; val v = s.at(i); val o = Offset((x + .5f) * cw, (y + .5f) * ch); val up = (k.value * 1.6f - .6f * x / 53).coerceIn(0f, 1f); val page = i in pages
                if (v.ok) { val f = ((v - lo) / (hi - lo)).toFloat().coerceIn(0f, 1f); val mid = lerp(t.panel, c, .5f); val col = if (f < .5f) lerp(low, mid, f * 2) else lerp(mid, if (t.dark) lerp(c, Color.White, .12f) else c, (f - .5f) * 2); drawCircle(col, q * (if (page) .46f else .33f) * up, o) } else drawCircle(t.dim.copy(alpha = .35f), 1.1f * density, o)
                if (page) drawCircle(t.ink.copy(alpha = .85f * up), q * .13f, o); if (i == d || i == on) drawCircle(t.ink, q * .56f, o, style = Stroke(1.6f * density)) } }
        on?.let { i -> tip(tm, "${Fmt.wdm(i)}: ${s.at(i).let { if (it.ok) "mood ${Fmt.trim(it)}" else "no mood logged" }}${if (i in pages) ", with a page" else ""}", ty, t, hot!!) } } }
