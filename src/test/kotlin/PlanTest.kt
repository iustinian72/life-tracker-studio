import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

class PlanTest {
    private val t = day(2028, 3, 1)
    @Test fun habitsComeAndGo() { val a = AppData(start = t - 100); val b = a.addHabit("Read", t)!!.addHabit("Walk", t)!!; assertEquals(listOf("Read", "Walk"), b.habitSlots(t).map { b.habitName(it, t) }); assertEquals("", b.habitName(0, t - 1)); val c = b.renameHabit(0, "Read more", t); assertEquals("Read more", c.habitName(0, t)); val d = c.endHabit(0, t + 30); assertEquals("Read more", d.habitName(0, t + 29)); assertEquals("", d.habitName(0, t + 30))
        assertEquals(2, d.addHabit("Run", t + 31)!!.habitSlots(t + 31).max()); var full = a; repeat(HABIT_SLOTS) { full = full.addHabit("h$it", t)!! }; assertNull(full.addHabit("one more", t)); assertEquals("Early", AppData().addHabit("Early", day(2026, 12, 28))!!.habitName(0, day(2027, 1, 1))) }
    @Test fun strengthRewardsConsistency() { fun f(p: (Int) -> Boolean) = HabitFacts(Engine(AppData(start = t - 99, habitNames = listOf(NameChange(BASE, 0, "x")), days = (0..99).associate { t - 99 + it to DayLog(mood = 7.0, habits = if (p(it)) setOf(0) else emptySet()) }), t), 0)
        val all = f { true }; val miss = f { it != 98 }; val half = f { it % 2 == 0 }; assertTrue(all.strength > 99); assertTrue(miss.strength in 93.0..99.0); assertTrue(half.strength in 40.0..60.0); assertEquals(100, all.streak); assertEquals(1, miss.streak); assertEquals(0, f { it < 50 }.streak); assertEquals(50, f { it < 50 }.best) }
    @Test fun goalsReadBackAndKeepHistory() { GOALS.forEach { g -> val v = g.preset ?: 100.0.coerceAtMost(if (g.kind == "h") 5.0 else 100.0); assertEquals(v, g.read(g.raw(v))!!, 1e-6, g.key); assertNull(g.read("")); assertTrue(g.read("abc")!!.isNaN()) }
        val a = AppData(start = t - 100).setGoal(G.STEPS, 12000.0, t, t); assertEquals(10000.0, a.goal(G.STEPS, t - 1)); assertEquals(12000.0, a.goal(G.STEPS, t)); assertEquals(1, a.setGoal(G.STEPS, 13000.0, t, t).goals[G.STEPS]!!.size); assertEquals(9000.0, AppData().setGoal(G.STEPS, 9000.0, day(2026, 12, 28), day(2026, 12, 28)).goal(G.STEPS, day(2027, 1, 1))) }
    @Test fun goalsCountTheirOwnDays() { val a = AppData(start = t - 9, days = (0..9).associate { t - 9 + it to DayLog(bed = 0, wake = if (it < 4) 480 else 420, steps = if (it < 7) 10000.0 else 10.0) }); val sh = Shelf(Snap(a, t)); assertEquals(4 to 10, goalMet(sh, G.SLEEP_MIN)); assertEquals(10 to 10, goalMet(sh, G.SLEEP_MAX)); assertEquals(7 to 10, goalMet(sh, G.STEPS)); assertEquals(6 to 10, goalMet(sh, G.WAKE)); assertEquals(0 to 0, goalMet(sh, G.WATER)) }
    @Test fun pagesDraw() = Rig().use { r -> listOf(Page.HABITS, Page.GOALS).forEach { r.desk.page = it; r.draw(4) } }
    @Test fun pagesDrawWithNothing() = Rig(false).use { r -> Page.entries.forEach { r.desk.page = it; r.draw(3) } }
}
