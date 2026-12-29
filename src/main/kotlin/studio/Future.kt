package com.lifetracker.studio

import com.lifetracker.app.engine.*
import org.json.*
import kotlin.math.*

/**
 * What a series does next if nothing changes: the usual value for each weekday, plus how far off it is right now, fading day by day (an AR(1) on weekday-adjusted days).
 * Tomorrow uses the phone's own forecast where there is one, so both apps say the same.
 */
class Ahead(v: DoubleArray, first: Int, val lo: Double = Double.NaN, val hi: Double = Double.NaN, private val next: Fc? = null, /** What a coming event usually does on that day. */ private val push: (Int) -> Double = { 0.0 }) {
    private val today = first + v.size - 1; private val week = DoubleArray(8) { Double.NaN }; private var phi = 0.0; private var sd = Double.NaN; private var off = 0.0; val ok: Boolean
    init { val r = (max(0, v.size - 84) until v.size).filter { v[it].ok }; val mean = if (r.isEmpty()) Double.NaN else r.sumOf { v[it] } / r.size
        for (w in 1..7) { val l = r.filter { Fmt.wd(first + it) == w }; week[w] = if (l.isEmpty()) mean else (l.sumOf { v[it] } + mean * 2) / (l.size + 2) }
        ok = r.size >= 14; if (ok) { val d = DoubleArray(v.size) { if (v[it].ok) v[it] - week[Fmt.wd(first + it)] else Double.NaN }; val p = r.filter { it > 0 && d[it - 1].ok }; val c = p.sumOf { d[it] * d[it - 1] }; val q = p.sumOf { d[it - 1] * d[it - 1] }; phi = if (q > 0) (c / q).coerceIn(0.0, .95) else 0.0
            val e = p.map { d[it] - phi * d[it - 1] }; sd = if (e.size > 5) sqrt(e.sumOf { it * it } / (e.size - 1)) else sqrt(r.sumOf { d[it] * d[it] } / r.size); val last = r.last(); off = d[last] * phi.pow(v.size - 1 - last) } }
    private fun cut(x: Double) = x.let { if (lo.ok) max(lo, it) else it }.let { if (hi.ok) min(hi, it) else it }
    fun mean(d: Int): Double { val h = d - today; if (!ok || h < 1) return Double.NaN; if (h == 1 && next != null && next.value.ok) return next.value; return cut(week[Fmt.wd(d)] + off * phi.pow(h) + push(d)) }
    /** Half the width that holds the real value [z] standard deviations out. */
    fun half(d: Int, z: Double): Double { val h = d - today; if (h == 1 && next != null && next.lo.ok) return (next.hi - next.lo) / 2 * z / 1.2816; val w = z * sd * if (phi < .001) 1.0 else sqrt((1 - phi.pow(2 * h)) / (1 - phi * phi)); return if (next != null && next.lo.ok) max(w, (next.hi - next.lo) / 2 * z / 1.2816) else w }
    fun low(d: Int, z: Double = 1.2816) = cut(mean(d) - half(d, z))
        fun high(d: Int, z: Double = 1.2816) = cut(mean(d) + half(d, z)) }
fun ahead(s: Series, sn: Snap): Ahead { val st = S.entries.firstOrNull { "S:${it.name}" == s.key }; return Ahead(s.v, s.first, if (s.lo >= 0 && (s.cat != null || s.key == "S:LIFE") && s.key != "S:BED") 0.0 else Double.NaN, when { st?.f == "0" || st == S.FOCUS -> 100.0; st?.f == "1" && st != S.COUNTER -> 10.0; st?.f == "yn" || s.key.startsWith("H:") -> 1.0; else -> Double.NaN }, st?.let { x -> if (x in sn.fc.series) runCatching { sn.fc[x] }.getOrNull() else null }) { d -> st?.let { sn.fc.push(it, d) } ?: 0.0 } }

/** One thing you can plan: how to read it from a day and how to make a day have it. */
class Lever(val stat: S, val step: Double, val get: (DayLog) -> Double?, val set: (DayLog, Double) -> DayLog)
private fun h(m: Int?) = m?.let { it / 60.0 }
private fun m(h: Double) = (h * 60).roundToInt().coerceIn(0, 1439)
val LEVERS: Map<S, Lever> = listOf(
    Lever(S.WAKE, 1 / 12.0, { h(it.wake) }) { l, v -> l.copy(wake = Math.floorMod((v * 60).roundToInt(), 1440)) },
    Lever(S.SLEEP, 1 / 12.0, { l -> if (l.bed != null && l.wake != null) Math.floorMod(l.wake!! - l.bed!!, 1440) / 60.0 /* the coming nights, not a certain date */ else null }) { l, v -> val w = l.wake ?: 420; l.copy(wake = w, bed = Math.floorMod(w - (v * 60).roundToInt(), 1440)) },
    Lever(S.BED, 1 / 12.0, { l -> h(l.bed)?.let { if (it < 12) it + 24 else it } }) { l, v -> l.copy(bed = Math.floorMod((v * 60).roundToInt(), 1440)) },
    Lever(S.STEPS, 100.0, { it.steps }) { l, v -> l.copy(steps = v) }, Lever(S.EXER, 1 / 12.0, { h(it.workoutMin) }) { l, v -> l.copy(workoutMin = m(v), workout = v > 0) }, Lever(S.WEIGHT, .1, { it.weight }) { l, v -> l.copy(weight = v) },
    Lever(S.KCAL, 10.0, { it.kcal }) { l, v -> l.copy(kcal = v) }, Lever(S.CARBS, 1.0, { it.carbs }) { l, v -> l.copy(carbs = v) }, Lever(S.FATS, 1.0, { it.fats }) { l, v -> l.copy(fats = v) }, Lever(S.PROTEIN, 1.0, { it.protein }) { l, v -> l.copy(protein = v) }, Lever(S.WATER, 50.0, { it.water }) { l, v -> l.copy(water = v) },
    Lever(S.SCHOOL, 1 / 12.0, { h(it.school) }) { l, v -> l.copy(school = m(v)) }, Lever(S.OUTSIDE, 1 / 12.0, { h(it.outside) }) { l, v -> l.copy(outside = m(v)) },
    Lever(S.STUDY, 1 / 12.0, { l -> if (l.school == null && l.outside == null) null else ((l.school ?: 0) + (l.outside ?: 0)) / 60.0 }) { l, v -> val s = min(l.school ?: 0, m(v)); l.copy(school = s, outside = m(v) - s) },
    Lever(S.FOCUS, 1.0, { it.focus }) { l, v -> l.copy(focus = v) }, Lever(S.PROD, .5, { it.prod }) { l, v -> l.copy(prod = v.coerceIn(1.0, 10.0)) }, Lever(S.MOOD, .5, { it.mood }) { l, v -> l.copy(mood = v.coerceIn(1.0, 10.0)) }, Lever(S.SOCIAL, .5, { it.social }) { l, v -> l.copy(social = v.coerceIn(1.0, 10.0)) },
    Lever(S.PC, 1 / 12.0, { h(it.pc) }) { l, v -> l.copy(pc = m(v)) }, Lever(S.PHONE, 1 / 12.0, { h(it.phone) }) { l, v -> l.copy(phone = m(v)) },
    Lever(S.SCREEN, 1 / 12.0, { l -> if (l.pc == null && l.phone == null) null else ((l.pc ?: 0) + (l.phone ?: 0)) / 60.0 }) { l, v -> val was = (l.pc ?: 0) + (l.phone ?: 0); val p = if (was > 0) (m(v) * (l.phone ?: 0).toDouble() / was).roundToInt() else m(v) / 2; l.copy(phone = p, pc = m(v) - p) },
).associateBy { it.stat }
/** Planned like a lever, but not part of the day's own values. */
val PLANNABLE = LEVERS.keys + S.HABITN + S.SPENT
fun stepOf(s: S) = LEVERS[s]?.step ?: if (s == S.SPENT) 5.0 else .01

/** A future you made up. Holds only what you changed; the rest follows from how you usually live. */
data class Branch(val id: String = newId(), val name: String, val made: Int, val color: Int = 0, val plan: Map<Int, Map<S, Double>> = emptyMap(), val shown: Boolean = true) {
    val end get() = max(made + 30, (plan.keys.maxOrNull() ?: 0) + 7).coerceAtMost(made + 180)
    fun put(d: Int, s: S, v: Double?): Branch { val day = plan[d].orEmpty().let { if (v == null) it - s else it + (s to v) }; return copy(plan = if (day.isEmpty()) plan - d else plan + (d to day)) }
    fun json() = JSONObject().put("id", id).put("n", name).put("m", made).put("c", color).put("v", shown).put("p", JSONObject().apply { plan.forEach { (d, x) -> put("$d", JSONObject().apply { x.forEach { (s, v) -> put(s.name, v) } }) } })
    companion object { fun of(o: JSONObject) = Branch(o.getString("id"), o.getString("n"), o.getInt("m"), o.optInt("c"), o.getJSONObject("p").let { p -> p.keys().asSequence().associate { d -> d.toInt() to p.getJSONObject(d).let { x -> x.keys().asSequence().mapNotNull { k -> S.entries.firstOrNull { it.name == k }?.let { it to x.getDouble(k) } }.toMap() } } }, o.optBoolean("v", true)) } }

/** The past up to the day a plan was made, reduced to what the scores need. Shared by all plans made that day. */
class Ground(a: AppData, val made: Int) {
    val data = a.copy(start = max(a.start, made - 150), days = a.days.filterKeys { it <= made && it > made - 150 }, txs = a.txs.filter { it.date <= made && it.date > made - 150 }); val sn = Snap(data, made); val shelf = Shelf(sn)
    private val typical = LEVERS.keys.associateWith { s -> shelf["S:${s.name}"]?.let { ahead(it, sn) } }
    fun usual(s: S, d: Int) = if (s == S.HABITN) habits.mean(d) else if (s == S.SPENT) spent.mean(d) else typical[s]?.mean(d) ?: Double.NaN
    private val habits = ahead(shelf.of(S.HABITN), sn); private val spent = Ahead(DoubleArray(sn.e.n) { i -> sn.e[S.SPENT][i].let { if (it.ok) it else if (sn.e.logged[i]) 0.0 else Double.NaN } }, sn.e.first, 0.0); private val train = ahead(shelf.of(S.WORKOUT), sn)
    private val slots = data.habitSlots(made).sortedByDescending { h -> data.days.values.count { h in it.habits } }
    private val sds = S.entries.associateWith { s -> val x = sn.e.adj(s).filter { it.ok }; if (x.size < 14) Double.NaN else sqrt(x.sumOf { it * it } / x.size) }
    private val min = data.num("a_lawr"); private val G2 = Insights.GRID; private val I2 = Insights.INPUTS; private val O2 = Insights.OUT
    /** How much [y] moves for one unit of [x], on the same day or the day after. 0 when there is no law between them, or it could be chance. */
    private val real by lazy { solid(sn.ins) }
    private fun pull(x: S, y: S, lag: Int): Double { if (Triple(x, y, lag) !in real && (lag == 1 || Triple(y, x, 0) !in real)) return 0.0; val r = if (lag == 0) { val i = G2.indexOf(x); val j = G2.indexOf(y); if (i < 0 || j < 0) return 0.0; sn.ins.grid[i][j] } else { val i = I2.indexOf(x); val j = O2.indexOf(y); if (i < 0 || j < 0) return 0.0; sn.ins.nextGrid[i][j] }
        val k = sds.getValue(y) / sds.getValue(x); return if (r.ok && abs(r) >= min && k.ok) r * k else 0.0 }
    private val PARTS = mapOf(S.SLEEP to setOf(S.BED, S.WAKE), S.STUDY to setOf(S.SCHOOL, S.OUTSIDE), S.SCREEN to setOf(S.PC, S.PHONE)); private val FREE = listOf(S.SLEEP, S.STEPS, S.EXER, S.WATER, S.KCAL, S.PROTEIN, S.STUDY, S.FOCUS, S.PROD, S.MOOD, S.SOCIAL, S.SCREEN)

    /** The days a plan leads to, as if they had been logged. */
    fun live(b: Branch): AppData { val days = HashMap(data.days); val tx = ArrayList(data.txs); val mark = made.date()
        for (d in made + 1..b.end) { val plan = b.plan[d].orEmpty(); val before = b.plan[d - 1].orEmpty(); var l = DayLog(workout = train.mean(d).let { it.ok && it > .6 }); fun put(s: S, v: Double) { if (v.ok) l = LEVERS.getValue(s).set(l, v) }
            for (s in listOf(S.WAKE, S.SLEEP, S.STEPS, S.EXER, S.WEIGHT, S.KCAL, S.CARBS, S.FATS, S.PROTEIN, S.WATER, S.SCHOOL, S.OUTSIDE, S.FOCUS, S.PROD, S.MOOD, S.SOCIAL, S.PC, S.PHONE)) put(s, usual(s, d)); if (l.workoutMin == 0) l = l.copy(workoutMin = null)
            // what the plan drags along: only the strongest pull counts, so two causes are not added up
            for (y in FREE) if (y !in plan && PARTS[y].orEmpty().none { it in plan }) { fun shift(p: Map<S, Double>, day: Int, lag: Int) = p.filter { it.key != y }.map { (x, v) -> pull(x, y, lag) * (v - usual(x, day)) }.filter { it.ok }
                val k = (shift(plan, d, 0) + shift(before, d - 1, 1)).maxByOrNull { abs(it) } ?: 0.0
                if (abs(k) > 1e-9) LEVERS.getValue(y).get(l)?.let { put(y, max(0.0, it + k.coerceIn(-2 * sds.getValue(y), 2 * sds.getValue(y)))) } }
            for ((s, v) in plan.entries.sortedBy { LEVERS.keys.indexOf(it.key) }) if (s in LEVERS) put(s, v)
            val share = plan[S.HABITN] ?: habits.mean(d); if (share.ok && slots.isNotEmpty()) l = l.copy(habits = slots.take((share * slots.size).roundToInt().coerceIn(0, slots.size)).toSet()); days[d] = l
            val out = plan[S.SPENT] ?: spent.mean(d); if (out.ok && out >= 1) tx += Tx("p$d", d, amount = out, category = "Other", kind = "Need")
            val back = d.date().minusMonths(1).ep(); if (back <= made && ChronoMonths(mark, d) <= 1) data.txs.filter { it.type in listOf("Income", "Saving") && it.date == back }.forEach { tx += it.copy(id = "${it.id}+$d", date = d) } }
        return data.copy(days = days, txs = tx) }
    private fun ChronoMonths(m: java.time.LocalDate, d: Int) = java.time.temporal.ChronoUnit.MONTHS.between(m, d.date())
    private val roads = HashMap<String, Ahead>()
    private fun road(k: String) = synchronized(roads) { shelf[k]?.let { s -> roads.getOrPut(k) { ahead(s, sn) } } }
    /**
     * What a plan leads to on a day. Days made of averages score a little higher than real days, which go up and down. So only the difference the plan makes is taken from them, and added to the forecast.
     */
    fun led(b: Branch, v: Shelf, k: String, d: Int): Double { S.entries.firstOrNull { "S:${it.name}" == k }?.let { s -> b.plan[d]?.get(s) }?.let { return it }; val x = v[k]?.at(d) ?: return Double.NaN; val p = plain[k]?.at(d) ?: Double.NaN; val f = road(k)?.mean(d) ?: Double.NaN; if (!p.ok || !f.ok) return x; val y = f + x - p; return if (S.entries.any { "S:${it.name}" == k && it.f == "0" }) y.coerceIn(0.0, 100.0) else max(0.0, y) }
    /** Average Life Score of the 30 days after the plan was made, with it and without. */
    fun life(b: Branch, v: Shelf): Pair<Double, Double> { val r = made + 1..made + 30; val a = r.map { led(b, v, "S:LIFE", it) }.filter { it.ok }; val f = road("S:LIFE")!!; val q = r.map { if (f.ok) f.mean(it) else plain.of(S.LIFE).at(it) }.filter { it.ok }; return (if (a.isEmpty()) Double.NaN else a.average()) to (if (q.isEmpty()) Double.NaN else q.average()) }
    fun view(b: Branch) = Shelf(Snap(live(b), b.end))
    val plain by lazy { view(Branch(name = "", made = made)) }
    /** What would lift the coming month most, each tried alone at its goal: stat, goal, points of Life Score a day. */
    fun wins(): List<Triple<S, Double, Double>> { val now = lifeAhead(plain, made); return listOf(S.SLEEP, S.STEPS, S.EXER, S.WATER, S.KCAL, S.PROTEIN, S.STUDY, S.FOCUS, S.PROD, S.MOOD, S.SOCIAL, S.SCREEN, S.HABITN).mapNotNull { s -> val g = if (s == S.HABITN) 1.0 else shelf.of(s).goalAt(made); if (!g.ok) return@mapNotNull null
        val b = Branch(name = "", made = made, plan = (made + 1..made + 30).associateWith { mapOf(s to g) }); val gain = lifeAhead(view(b), made) - now; if (gain.ok && gain > .3) Triple(s, g, gain) else null }.sortedByDescending { it.third } } }
/** Average Life Score of the 30 days after [made]. */
fun lifeAhead(s: Shelf, made: Int): Double = Part(s.of(S.LIFE), made + 1..made + 30).mean
