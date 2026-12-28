import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.math.*
import kotlin.test.*

class AlertTest {
    private val t = day(2028, 3, 1)
    private fun data(n: Int, seed: Long, f: (Int, Double) -> Double): AppData { val r = java.util.Random(seed); return AppData(start = t - n + 1, days = (0 until n).associate { t - n + 1 + it to DayLog(water = f(it, r.nextGaussian())) }) }
    @Test fun noiseIsLeftAlone() { var s = 0; var o = 0; for (k in 1L..20) { val e = Engine(data(300, k) { _, g -> 2000 + 200 * g }, t); s += shifts(e, S.WATER).size; o += oddDays(e, S.WATER).size }; assertTrue(s <= 10, "$s false shifts in 20 times 300 days"); assertTrue(o <= 40, "$o") }
    @Test fun aRealShiftIsFoundNearItsDay() { var hit = 0; for (k in 1L..20) { val l = shifts(Engine(data(200, k) { i, g -> (if (i < 120) 2000 else 1700) + 200 * g }, t), S.WATER); if (l.any { abs(it.day - (t - 79)) <= 8 && it.after < it.before }) hit++ }; assertTrue(hit >= 16, "$hit of 20") }
    @Test fun aStrangeDayIsFound() { val l = oddDays(Engine(data(120, 3) { i, g -> if (i == 60) 6000.0 else 2000 + 150 * g }, t), S.WATER); assertTrue(l.any { it.day == t - 59 && it.value == 6000.0 }) }
    @Test fun everyAlertLeadsSomewhere() = Rig().use { r -> r.st.snap!!.w.alerts.forEach { a -> see(a.copy(detail = a.detail ?: "Sleep, Mood, Nutrition, Run, Weight"), r.st, r.desk); r.draw(1) }; r.desk.page = Page.ALERTS; r.draw(4); Thread.sleep(500); r.draw(4) }
    @Test fun driftingStatsAreLeftOut() { var w = 80.0; val r = java.util.Random(2); val e = Engine(AppData(start = t - 199, days = (0 until 200).associate { w += r.nextGaussian() * .2; t - 199 + it to DayLog(weight = w) }), t); assertTrue(drifts(e.adj(S.WEIGHT))); assertTrue(oddDays(e, S.WEIGHT).isEmpty() && shifts(e, S.WEIGHT).isEmpty()) }
    @Test fun gapsAreJudged() { val r = java.util.Random(5); val days = HashMap<Int, DayLog>(); for (i in 0 until 200) { if (i % 20 == 19) continue; val bad = i % 20 == 18; days[t - 199 + i] = DayLog(mood = (if (bad) 2.0 else 8.0) + r.nextDouble(), social = if (bad) 2.0 else 8.0) }; val g = assertNotNull(gaps(Engine(AppData(start = t - 199, days = days, nums = mapOf("easy" to 1.0)), t))); assertTrue(g.first < g.second) }
}
