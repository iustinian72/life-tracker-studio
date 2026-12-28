package com.lifetracker.studio

import com.lifetracker.app.engine.*
import kotlin.math.*

/** A lasting change of level: from [day] on the average is [after], where it was [before]. */
class Shift(val s: S, val day: Int, val before: Double, val after: Double, val last: Int)
/** A day far outside what is usual for its weekday. */
class Odd(val s: S, val day: Int, val value: Double, val usual: Double, val times: Double)

/** Stats like weight drift from the day before instead of jumping around a level. Neither method below is fair to them. */
fun drifts(a: DoubleArray): Boolean { val p = (1 until a.size).filter { a[it].ok && a[it - 1].ok }; if (p.size < 20) return false; val m = a.filter { it.ok }.average(); val q = p.sumOf { (a[it - 1] - m).pow(2) }; return q > 0 && p.sumOf { (a[it] - m) * (a[it - 1] - m) } / q > .6 }
/** Control chart for single values: limits at three sigma, sigma from the average step between neighbouring days (Shewhart; Benneyan and others, 2003). */
fun oddDays(e: Engine, s: S): List<Odd> { val a = e.adj(s); val ix = a.indices.filter { a[it].ok }; if (ix.size < 30 || drifts(a)) return emptyList(); val mr = ix.zipWithNext { x, y -> abs(a[y] - a[x]) }.average() / 1.128; if (mr < 1e-9) return emptyList(); val m = ix.sumOf { a[it] } / ix.size
    return ix.filter { abs(a[it] - m) > 3 * mr }.map { Odd(s, e.date(it), e[s][it], e[s][it] - a[it] + m, abs(a[it] - m) / mr) } }
/** Cumulative sums (Page, 1954): small steps in one direction add up until they can't be chance. Each find starts a new normal. */
fun shifts(e: Engine, s: S): List<Shift> { val a = e.adj(s); val ix = a.indices.filter { a[it].ok }; val out = ArrayList<Shift>(); var from = 0; if (drifts(a)) return out
    while (ix.size - from > 37) { val base = ix.subList(from, from + 30).map { a[it] }; val m = base.average(); val sd = sqrt(base.sumOf { (it - m).pow(2) } / 29); if (sd < 1e-9) break; var up = 0.0; var down = 0.0; var u0 = from + 30; var d0 = from + 30; var hit = -1
        for (i in from + 30 until ix.size) { val z = (a[ix[i]] - m) / sd; up = max(0.0, up + z - .5); down = max(0.0, down - z - .5); if (up == 0.0) u0 = i + 1; if (down == 0.0) d0 = i + 1; if (up > 6 || down > 6) { hit = if (up > 6) u0 else d0; break } }
        if (hit < 0) break; val pre = ix.subList(max(from, hit - 30), hit).map { e[s][it] }; val post = ix.subList(hit, min(ix.size, hit + 30)).map { e[s][it] }; if (post.size >= 7 && pre.size >= 7) { val x = pre.average(); val y = post.average(); if (abs(y - x) > .5 * sd) out += Shift(s, e.date(ix[hit]), x, y, 0) }; from = max(hit, from + 7) }
    return out.mapIndexed { i, x -> Shift(x.s, x.day, x.before, x.after, (out.getOrNull(i + 1)?.day ?: (e.today + 1)) - 1) } }
/** Are the days right before a gap in the log worse than the others? Then averages look better than life was. Gives both averages and how many gaps. */
fun gaps(e: Engine): Triple<Double, Double, Int>? { val l = e[S.LIFE]; val pre = (0 until e.n - 1).filter { e.logged[it] && !e.logged[it + 1] && l[it].ok && it + 1 < e.ti }; if (pre.size < 5) return null; val rest = (0 until e.n).filter { l[it].ok && it !in pre }; if (rest.size < 20) return null
    val a = pre.map { l[it] }.average(); val b = rest.map { l[it] }.average(); val sd = sqrt(rest.sumOf { (l[it] - b).pow(2) } / rest.size); return if (b - a > 1.65 * sd / sqrt(pre.size.toDouble())) Triple(a, b, pre.size) else null }
val WATCHED = listOf(S.SLEEP, S.BED, S.WAKE, S.STEPS, S.EXER, S.WEIGHT, S.KCAL, S.PROTEIN, S.WATER, S.STUDY, S.FOCUS, S.PROD, S.MOOD, S.SOCIAL, S.PHONE, S.PC, S.SCREEN, S.SPENT, S.LIFE)
/** Everything found, worked out once per calculation. */
class Finds(val e: Engine) { /** Drawing waits for this instead of working it out itself. */ @Volatile var ready = false; fun all() { odd; shift; gap; ready = true }
     private val l = WATCHED.filter { e.data.shows(it) && (it.cat == null || e.data.on(it.cat!!)) }; val odd by lazy { l.associateWith { oddDays(e, it) } }; val shift by lazy { l.filter { it != S.PHONE && it != S.PC }.associateWith { shifts(e, it) } }; val gap by lazy { gaps(e) } }
