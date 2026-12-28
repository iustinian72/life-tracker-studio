import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.math.*
import kotlin.test.*

class PatternsTest {
    private val t = day(2028, 3, 1)
    @Test fun luckIsCalledLuck() { 
        val r = java.util.Random(1); val noise = AppData(start = t - 199, days = (0..199).associate { t - it to DayLog(steps = 5000.0 + r.nextInt(5000), water = 1000.0 + r.nextInt(2000), mood = 1.0 + r.nextInt(10), prod = 1.0 + r.nextInt(10), social = 1.0 + r.nextInt(10), focus = r.nextInt(100).toDouble(), kcal = 1500.0 + r.nextInt(1500), school = r.nextInt(400), phone = r.nextInt(400)) })
        val l = ties(Engine(noise, t), 30); assertTrue(l.size > 50); assertTrue(l.count { it.sure } <= 2, "${l.count { it.sure }}")
        val real = noise.copy(days = noise.days.mapValues { (_, d) -> d.copy(mood = (d.steps!! / 1000 + r.nextGaussian()).coerceIn(1.0, 10.0)) }); val top = ties(Engine(real, t), 30).first { it.lag == 0 }; assertEquals(setOf(S.STEPS, S.MOOD), setOf(top.a, top.b)); assertTrue(top.sure && top.good == 1) }
    @Test fun theMapSaysWhatThePhoneSays() { val a = Demo.make(t, 200); val i = Insights(Engine(a, t)); val l = ties(Engine(a, t), 30); assertTrue(l.any { it.sure } && l.any { !it.sure }); l.forEach { x -> val law = (if (x.lag == 0) i.sameDay else i.nextDay).firstOrNull { it.about == listOf(x.a, x.b) }; assertEquals(law != null, x.sure, "${x.a} ${x.b}"); if (law != null) { assertEquals(law.test!!.p, x.p); assertTrue(x.eff <= x.n + 1e-9) } } }
    @Test fun everyStatKeepsItsPlace() { val l = listOf(Tie(S.SLEEP, S.MOOD, 0, .8, 90, .0), Tie(S.STEPS, S.MOOD, 1, .4, 90, .0), Tie(S.FOCUS, S.WATER, 0, -.3, 90, .0)); val r = ring(l); assertEquals(r, ring(l.reversed())); assertEquals(5, r.size); assertEquals(r.map { it.cat }, r.map { it.cat }.sortedBy { it?.ordinal ?: -1 }); assertEquals("Strong link: more sleep goes with more mood", l[0].words()); assertTrue(l[1].words().endsWith("the next day")) }
    @Test fun pageDraws() = Rig().use { r -> r.desk.page = Page.PATTERNS; r.draw(3); Thread.sleep(600); r.draw(6); r.click(700f, 400f); r.desk.pick = r.st.today - 90..r.st.today; r.draw(4) }
}
