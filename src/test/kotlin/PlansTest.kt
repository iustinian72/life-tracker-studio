import androidx.compose.ui.input.key.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

class PlansTest {
    private fun wait(r: Rig, f: () -> Boolean) { val end = System.nanoTime() + 60_000_000_000; while (!f() && System.nanoTime() < end) { Thread.sleep(20); r.draw(1) }; assertTrue(f()) }
    @Test fun paintingSetsDaysAndErases() = Rig().use { r -> r.key(Key.N); val b = assertNotNull(r.desk.plans.now); r.desk.look(Win(r.st.today - 20.0, r.st.today + 20.0)); r.draw(4); wait(r) { r.desk.plans.views[b.id] != null }
        val x0 = 61 + r.desk.headers; val cw = 1440 - x0 - r.desk.side - 5; fun px(d: Double) = (x0 + (d - r.desk.win.from) * cw / r.desk.win.days).toFloat()
            r.drag(px(r.st.today + 3.5), 250f + STRIP + BAND, px(r.st.today + 9.5), 240f + STRIP + BAND)
        val p = r.desk.plans.now!!.plan; assertEquals((r.st.today + 3..r.st.today + 9).toList(), p.keys.sorted()); assertTrue(p.values.all { it.keys == setOf(S.SLEEP) }); assertNull(r.desk.pick)
        wait(r) { r.desk.plans.views[b.id]!!.of(S.SLEEP).at(r.st.today + 5).let { v -> kotlin.math.abs(v - p.getValue(r.st.today + 5).getValue(S.SLEEP)) < .05 } }; r.key(Key.Escape); assertNull(r.desk.plans.active); assertEquals(1, r.desk.plans.list.size) }
    @Test fun plansAreKeptAndPanelsDraw() { val home = Rig(false).use { r -> val b = r.desk.plans.new(); r.desk.plans.put(b.put(r.st.today + 2, S.STEPS, 9000.0)); Thread.sleep(300); r.draw(3); r.home }; Rig(false, home).use { r -> assertEquals(9000.0, r.desk.plans.list.single().plan.getValue(r.st.today + 2).getValue(S.STEPS)) }
        Rig().use { r -> val b = Branch(name = "Old", made = r.st.today - 15).let { x -> (1..20).fold(x) { y, k -> y.put(x.made + k, S.STEPS, 10000.0).put(x.made + k, S.HABITN, 1.0).put(x.made + k, S.SPENT, 20.0) } }; r.desk.plans.put(b); r.desk.openPlan(b.id); wait(r) { r.desk.plans.wins != null }; r.draw(4); r.desk.plans.drop(b.id); r.draw(3) } }
    @Test fun typedPlanValues() { assertEquals(7.5, planRead(S.SLEEP, "7:30")); assertEquals(24.5, planRead(S.BED, "0:30")); assertEquals(.8, planRead(S.HABITN, "80%")); assertNull(planRead(S.MOOD, "11")); assertNull(planRead(S.STEPS, "lots")); assertNull(planRead(S.STEPS, "")) }
    @Test fun aStrokeIsUndoneAtOnce() = Rig().use { r -> r.key(Key.N); r.desk.look(Win(r.st.today - 20.0, r.st.today + 20.0)); r.draw(4); val x0 = 61 + r.desk.headers; val cw = 1440 - x0 - r.desk.side - 5; fun px(d: Double) = (x0 + (d - r.desk.win.from) * cw / r.desk.win.days).toFloat()
        r.drag(px(r.st.today + 3.5), 250f + STRIP + BAND, px(r.st.today + 9.5), 240f + STRIP + BAND); r.drag(px(r.st.today + 3.5), 330f + STRIP + BAND, px(r.st.today + 5.5), 330f + STRIP + BAND); assertEquals(2, r.desk.plans.now!!.plan.values.flatMap { it.keys }.distinct().size); r.key(Key.Z, ctrl = true); assertEquals(1, r.desk.plans.now!!.plan.values.flatMap { it.keys }.distinct().size); r.key(Key.Z, ctrl = true); assertTrue(r.desk.plans.now!!.plan.isEmpty()); r.key(Key.Y, ctrl = true); assertEquals(7, r.desk.plans.now!!.plan.size); assertEquals(Demo.make(r.st.today, 400).days, r.st.data.days) }
    @Test fun plansCompare() = Rig().use { r -> val t = r.st.today; val a = r.desk.plans.new(); r.desk.plans.put((1..30).fold(a) { b, k -> b.put(t + k, S.HABITN, 1.0) }); val z = r.desk.plans.new(); r.desk.plans.put((1..30).fold(z) { b, k -> b.put(t + k, S.HABITN, 0.0) }); wait(r) { r.desk.plans.table.size == 2 && r.desk.plans.table.let { it[0].third > 1 && it[1].third < -1 } }; assertEquals(a.id, r.desk.plans.table[0].first.id); r.draw(4) }
}
