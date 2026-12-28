import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import org.json.JSONObject
import kotlin.math.*
import kotlin.test.*

class FutureTest {
    private val t = day(2028, 3, 1); private val a = Demo.make(t, 300); private val sn = Snap(a, t); private val sh = Shelf(sn)
    @Test fun aheadIsHonest() { val s = sh.of(S.SLEEP); val f = ahead(s, sn); assertEquals(sn.fc[S.SLEEP].value, f.mean(t + 1)); assertTrue(f.half(t + 20, 1.28) >= f.half(t + 2, 1.28) - 1e-9); assertTrue(Double.NaN.equals(f.mean(t))); assertFalse(Ahead(DoubleArray(5) { 1.0 }, t - 4).ok)
        // real days fall inside the 80 percent range about that often
        var hit = 0; var n = 0; val v = sh.of(S.STEPS); for (k in 100 until 293) { val g = Ahead(v.v.copyOf(k), v.first, 0.0); for (h in 1..7) { val x = v.v[k + h - 1]; if (x.ok) { n++; if (x in g.low(v.first + k + h - 1)..g.high(v.first + k + h - 1)) hit++ } } }; assertTrue(hit.toDouble() / n in .70.. .90, "$hit of $n") }
    @Test fun weekdaysCarryOver() { val f = Ahead(DoubleArray(70) { if (Fmt.wd(t - 69 + it) >= 6) 10.0 else 2.0 }, t - 69); (t + 1..t + 14).forEach { assertEquals(if (Fmt.wd(it) >= 6) 10.0 else 2.0, f.mean(it), 1.5) } }
    @Test fun leversReadBack() { LEVERS.values.forEach { x -> val v = when (x.stat) { S.BED -> 23.5; S.WEIGHT -> 70.0; S.STEPS, S.KCAL -> 2000.0; S.FOCUS, S.WATER, S.CARBS, S.FATS, S.PROTEIN -> 50.0; else -> 6.5 }; assertEquals(v, x.get(x.set(DayLog(wake = 400, bed = 1380, school = 60, pc = 100, phone = 100), v))!!, .02, x.stat.name) } }
    @Test fun plansChangeTheFutureOnly() { val g = Ground(a, t); val base = lifeAhead(g.plain, t); val recent = Part(sh.of(S.LIFE), t - 59..t).mean; assertEquals(recent, base, 12.0); val none = Branch(name = "", made = t); val (w0, f0) = g.life(none, g.plain); assertEquals(f0, w0, .3); assertEquals(recent, f0, 3.0)
        var b = Branch(name = "Early nights", made = t); (t + 1..t + 30).forEach { d -> b = b.put(d, S.SLEEP, 8.5).put(d, S.STEPS, 12000.0) }; val v = g.view(b); assertEquals(8.5, v.of(S.SLEEP).at(t + 5), .01); assertEquals(12000.0, v.of(S.STEPS).at(t + 9)); assertTrue(lifeAhead(v, t) > base, "${lifeAhead(v, t)} $base"); assertEquals(sh.of(S.STEPS).at(t - 3), v.of(S.STEPS).at(t - 3))
        assertEquals(b, Branch.of(JSONObject(b.json().toString()))); assertEquals(b.end, t + 37); assertTrue(b.put(t + 1, S.SLEEP, null).plan.getValue(t + 1).keys == setOf(S.STEPS)) }
    @Test fun linkedStatsFollowTheirLaw() { val g = Ground(a, t); val i = Insights.GRID; val r = g.sn.ins.grid[i.indexOf(S.SLEEP)][i.indexOf(S.PROD)]; var b = Branch(name = "x", made = t); (t + 1..t + 20).forEach { b = b.put(it, S.SLEEP, 9.5) }; val d = Part(g.view(b).of(S.PROD), t + 2..t + 20).mean - Part(g.plain.of(S.PROD), t + 2..t + 20).mean; if (r.ok && abs(r) >= .3) assertEquals(sign(r), sign(d)) ; assertTrue(abs(d) < 4) }
    @Test fun winsAreRealWins() { val w = Ground(a, t).wins(); assertTrue(w.isNotEmpty()); assertTrue(w.zipWithNext().all { it.first.third >= it.second.third }) }
    @Test fun noHistoryIsFine() { val g = Ground(AppData(start = t - 3), t); assertTrue(g.plain.of(S.LIFE).v.isNotEmpty()); g.wins(); g.view(Branch(name = "x", made = t).put(t + 1, S.SLEEP, 8.0)) }
}
