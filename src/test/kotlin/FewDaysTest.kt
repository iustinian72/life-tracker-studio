import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

/** The first days with a flight: Home shows every card then, although there is hardly anything to calculate with. 6.2.0 crashed on the first logged day. */
class FewDaysTest {
    private fun few(r: Rig, n: Int, flight: Boolean, pick: (DayLog) -> DayLog = { it }) { val t = r.st.today; val made = Demo.make(t, 60)
        r.st.edit { a -> val b = a.copy(start = t - n, days = made.days.filterKeys { it > t - n && it <= t }.mapValues { pick(it.value) }, txs = made.txs.filter { it.date > t - n && it.date <= t }, prefs = a.prefs.filterKeys { !it.startsWith("cq") }); if (flight) b.put(Conquest("m", "Win back the night", "sleep", t - maxOf(n - 1, 0), 60, listOf(Front("SLEEP", 8.0)))) else b }; r.settle() }
    private fun walk(r: Rig, what: String) = Page.entries.forEach { p -> try { r.desk.page = p; r.draw(2) } catch (e: Throwable) { throw AssertionError("$what, page $p: $e", e) } }
    @Test fun everyPageFromTheFirstDayOn() = Rig(false, w = 1920, h = 2600, look = "Night", plain = true).use { r -> for (n in listOf(0, 1, 2, 3, 6, 7, 13, 14, 15)) for (flight in if (n in 1..3) listOf(true, false) else listOf(true)) { few(r, n, flight); walk(r, "$n days, flight $flight") } }
    /** One value a day is a day too. */
    @Test fun aSingleValueIsEnough() = Rig(false, w = 1100, h = 2600, look = "Night", plain = true).use { r -> for (n in listOf(1, 2, 3, 8)) { few(r, n, true) { DayLog(mood = 7.0) }; walk(r, "$n days of mood"); few(r, n, true) { DayLog(steps = 0.0) }; walk(r, "$n days of no steps") } }
    /** After an error the window opens on another page than the one that failed. */
    @Test fun anErrorLeadsElsewhere() { for (p in Page.entries + null) assertNotEquals(p, elsewhere(p)) }
}
