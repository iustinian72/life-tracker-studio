package com.lifetracker.studio

import com.lifetracker.app.engine.*
import kotlin.math.*

/** A stretch of days in view. Day n covers n to n+1. */
data class Win(val from: Double, val to: Double) {
    val days get() = to - from
    fun zoom(k: Double, at: Double) = Win(at - (at - from) * k, at + (to - at) * k)
    fun pan(d: Double) = Win(from + d, to + d)
    /** Keeps the window inside [lo]..[hi] and between one day and everything. */
    fun fit(lo: Double, hi: Double): Win { val n = days.coerceIn(1.0, max(1.0, hi - lo)); val m = (from + to) / 2; val f = (m - n / 2).coerceIn(lo, max(lo, hi - n)); return Win(f, f + n) }
    fun mix(o: Win, k: Double) = Win(from + (o.from - from) * k, to + (o.to - to) * k)
}

class Bucket(val from: Int, val to: Int, val mean: Double, val lo: Double, val hi: Double)

/** One line of numbers over days, ready to draw: a stat, a habit or money in one category. */
class Series(val key: String, val label: String, val cat: Cat?, val first: Int, val v: DoubleArray, val dir: Int, val show: (Double) -> String, val trace: Trace, val goal: DoubleArray? = null, val goal2: DoubleArray? = null, zero: Boolean = false, top: Double = Double.NaN, /** Scores start at the ten below their lowest day, so changes stay visible. */ score: Boolean = false) {
    val lo: Double; val hi: Double
    init { val ok = v.filter { it.ok }; val g = goal?.lastOrNull { it.ok }; var a = if (zero) 0.0 else (ok.minOrNull() ?: 0.0); var b = if (top.ok) top else ok.maxOrNull() ?: 1.0
        if (g != null && !top.ok) { a = min(a, g); b = max(b, g) }; if (b - a < 1e-9) { b += 1; if (!zero) a -= 1 }; if (!zero && !top.ok) { val m = (b - a) * .06; a -= m; b += m }; if (score) a = min(60.0, floor((ok.minOrNull() ?: 0.0) / 10) * 10); lo = a; hi = b }
    fun at(d: Int) = v.getOrElse(d - first) { Double.NaN }
    fun goalAt(d: Int) = goal?.let { g -> if (g.isEmpty()) Double.NaN else g[(d - first).coerceIn(0, g.size - 1)] } ?: Double.NaN
    fun part(x: Double) = ((x - lo) / (hi - lo)).coerceIn(0.0, 1.0)
    /** null when there is nothing to compare. */
    fun met(d: Int): Boolean? { val x = at(d); val g = goalAt(d); if (!x.ok || !g.ok) return null; val g2 = goal2?.getOrNull(d - first) ?: Double.NaN
        return when { g2.ok -> x >= g - 1e-9 && x <= g2 + 1e-9; dir > 0 -> x >= g - 1e-9; dir < 0 -> x <= g + 1e-9; key == "S:WAKE" -> x <= g + 1e-9; else -> abs(x - g) <= abs(g) * .05 + 1e-9 } }
    private fun buckets(start: (Int) -> Int, next: (Int) -> Int): List<Bucket> = buildList { if (v.isEmpty()) return@buildList; var d = start(first); val end = first + v.size
        while (d < end) { val n = next(d); var s = 0.0; var c = 0; var a = Double.MAX_VALUE; var b = -Double.MAX_VALUE
            for (i in max(d, first) until min(n, end)) { val x = v[i - first]; if (x.ok) { s += x; c++; a = min(a, x); b = max(b, x) } }
            add(if (c == 0) Bucket(d, n, Double.NaN, Double.NaN, Double.NaN) else Bucket(d, n, s / c, a, b)); d = n } }
    val weeks by lazy { buckets({ it - Fmt.wd(it) + 1 }, { it + 7 }) }
    val months by lazy { buckets({ it.date().withDayOfMonth(1).ep() }, { it.date().withDayOfMonth(1).plusMonths(1).ep() }) }
}

private val GOAL_OF = mapOf(S.SLEEP to G.SLEEP_MIN, S.BED to G.BED, S.WAKE to G.WAKE, S.STEPS to G.STEPS, S.EXER to G.EXER, S.WEIGHT to G.WEIGHT, S.KCAL to G.KCAL, S.CARBS to G.CARBS, S.FATS to G.FATS, S.PROTEIN to G.PROTEIN, S.WATER to G.WATER,
    S.SCHOOL to G.SCHOOL, S.OUTSIDE to G.OUTSIDE, S.FOCUS to G.FOCUS, S.PROD to G.PROD, S.MOOD to G.MOOD, S.SOCIAL to G.SOCIAL, S.PC to G.PC, S.PHONE to G.PHONE)
/** The goal that belongs to a stat, if it has one of its own. */
fun goalKey(s: S) = GOAL_OF[s]

/** Everything that can be a track, made on demand from one calculation. */
class Shelf(val sn: Snap) {
    val e = sn.e; private val made = HashMap<String, Series?>()
    val keys: List<String> by lazy { S.entries.filter { sn.data.shows(it) && (it.cat == null || sn.data.on(it.cat!!)) }.map { "S:${it.name}" } +
        (if (sn.data.on(Cat.HABITS)) (0 until HABIT_SLOTS).filter { e.habitNames[it].lastOrNull()?.isNotBlank() == true }.map { "H:$it" } else emptyList()) +
        (if (sn.data.on(Cat.FIN)) sn.money.exp.map { it.category }.filter { it.isNotBlank() }.distinct().sorted().map { "C:$it" } else emptyList()) + sn.data.live.map { "O:${it.id}" } }
    operator fun get(k: String): Series? = synchronized(made) { made.getOrPut(k) { runCatching { make(k) }.getOrNull() } }
    val finds by lazy { Finds(e) }; /** When goals will be reached. */ val etas by lazy { Etas(e, sn.money) }
    fun of(s: S) = get("S:${s.name}")!!
    private fun make(k: String): Series? { val id = k.drop(2)
        return when (k.take(2)) {
            "S:" -> { val s = S.entries.firstOrNull { it.name == id } ?: return null; val score = s.f == "0"
                val g = if (score) DoubleArray(e.n) { sn.data.num("t_" + (s.cat?.name ?: "LIFE")) } else if (s == S.SCREEN) e.screenLimit else if (s == S.STUDY) e.studyGoal else goalKey(s)?.let { gk -> val a = e.goal(gk); if (s == S.BED || s == S.WAKE) DoubleArray(e.n) { (a[it] / 60).let { h -> if (s == S.BED && h < 12) h + 24 else h } } else a }
                val money = s.cat == Cat.FIN && !score
                Series(k, s.name2.removeSuffix(" score").let { if (score && s.cat != null) "$it score" else s.label }, s.cat, e.first, if (money) DoubleArray(e.n) { e[s][it].let { v -> if (v.ok) v else Double.NaN } } else e[s], s.dir, { Fmt.stat(s, it) },
                    when { money || s in listOf(S.STEPS, S.EXER, S.STUDY, S.SCHOOL, S.OUTSIDE, S.WATER, S.RUN) -> Trace.BARS; s.f == "yn" && s != S.HABITN -> Trace.HEAT; else -> Trace.LINE }, g, if (s == S.SLEEP) e.goal(G.SLEEP_MAX) else null,
                    zero = score || money || s in listOf(S.STEPS, S.EXER, S.STUDY, S.SCHOOL, S.OUTSIDE, S.WATER, S.RUN, S.SCREEN, S.PC, S.PHONE, S.HABITN, S.WORKOUT, S.PARTNER, S.FOCUS), top = if (score || s == S.FOCUS) 100.0 else if (s.f == "yn") 1.0 else Double.NaN, score = score) }
            "H:" -> { val h = id.toInt(); val name = e.habitNames[h].lastOrNull()?.ifBlank { null } ?: return null
                Series(k, name, Cat.HABITS, e.first, DoubleArray(e.n) { if (e.habitNames[h][it].isBlank() || !e.logged[it]) Double.NaN else if (e.habitDone[h][it]) 1.0 else 0.0 }, 1, { if (!it.ok) "–" else if (it == 1.0) "Done" else if (it == 0.0) "Not done" else Fmt.pct(it) }, Trace.HEAT, zero = true, top = 1.0) }
            "C:" -> { val by = sn.money.exp.filter { it.category == id }.groupBy { it.date }.mapValues { (_, l) -> l.sumOf { it.amount } }
                Series(k, id, Cat.FIN, e.first, DoubleArray(e.n) { by[e.date(it)] ?: if (e.logged[it]) 0.0 else Double.NaN }, -1, { Fmt.stat(S.SPENT, it) }, Trace.BARS, zero = true) }
            "O:" -> sn.data.trackers.firstOrNull { it.id == id }?.let { t -> Series(k, t.name, null, e.first, e.own(t), t.good, { t.say(it) }, if (t.kind == "yes") Trace.HEAT else if (t.kind == "scale") Trace.LINE else Trace.BARS, zero = t.kind != "scale", top = if (t.kind == "scale") 10.0 else if (t.kind == "yes") 1.0 else Double.NaN) }
            else -> null
        } }
}
