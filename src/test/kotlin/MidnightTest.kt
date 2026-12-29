import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import java.time.LocalDate
import kotlin.test.*

/** The window stays open and a new day begins. */
class MidnightTest {
    private val hour = 3_600_000_000_000
    /** 31 December 2026, somebody left Studio open on the Log page. A year of waiting ends at midnight. */
    @Test fun newYearOpensTheLog() { var now = LocalDate.of(2026, 12, 31); Rig(false, clock = { now }).use { r -> assertEquals(LOCK - 1, r.st.today); assertFalse(r.st.canLog(r.st.today)); r.desk.page = Page.LOG; r.draw(4); r.st.tick(); assertEquals(LOCK - 1, r.st.today)
        r.desk.used = System.nanoTime() - hour; val party = r.desk.party; now = LocalDate.of(2027, 1, 1); r.st.tick(); r.settle(); r.draw(6); assertEquals(LOCK, r.st.today); assertTrue(r.st.canLog(LOCK)); assertEquals(LOCK, r.desk.logDay); assertTrue(r.desk.party > party)
        r.desk.logTo("note"); r.draw(3); r.cursor(); r.type("First day"); r.desk.page = Page.TODAY; r.draw(4); assertEquals("First day", r.st.data.days[LOCK]!!.note); assertNull(r.st.data.days[LOCK - 1]) } }
    /** The usual case: left open in the evening, used again the next day. Nothing may land on yesterday. */
    @Test fun theNextMorningIsANewPage() { var now = LocalDate.of(2027, 3, 14); val d = day(2027, 3, 14); Rig(false, clock = { now }).use { r -> r.st.setDay(d) { it.copy(mood = 6.0) }; r.settle()
        for (p in listOf(Page.LOG, Page.TODAY, Page.MONEY)) { val at = r.st.today; r.desk.page = p; r.desk.logDay = at; r.draw(3); r.desk.used = System.nanoTime() - hour; now = now.plusDays(1); r.st.tick(); r.settle(); r.draw(6); assertEquals(at + 1, r.desk.logDay, "$p"); assertEquals(at + 1, r.st.today) }; assertEquals(6.0, r.st.data.days[d]!!.mood) } }
    /** Up late and in the middle of it: the page stays where it is, and what is typed belongs to the day it was typed on. */
    @Test fun nobodyIsInterrupted() { var now = LocalDate.of(2027, 3, 14); val d = day(2027, 3, 14); Rig(false, clock = { now }).use { r -> r.desk.logTo("note"); r.draw(3); r.cursor(); r.type("Long d"); now = now.plusDays(1); r.st.tick(); r.settle(); r.draw(4); assertEquals(d, r.desk.logDay); r.type("ay"); r.draw(2); assertFalse(r.desk.turn(d)); assertTrue(r.desk.turn(d, r.desk.used + hour)); r.draw(4); assertEquals(d + 1, r.desk.logDay); assertEquals("Long day", r.st.data.days[d]!!.note); assertNull(r.st.data.days[d + 1]) } }
    /** Who looks at an older day, or whose clock is set back, stays where they are. */
    @Test fun anotherDayIsLeftAlone() { var now = LocalDate.of(2027, 3, 14); val d = day(2027, 3, 14); Rig(false, clock = { now }).use { r -> r.desk.page = Page.LOG; r.desk.logDay = d - 5; r.draw(2); r.desk.used = System.nanoTime() - hour; now = now.plusDays(1); r.st.tick(); r.settle(); r.draw(6); assertEquals(d - 5, r.desk.logDay); now = now.minusDays(2); r.st.tick(); r.settle(); r.draw(6); assertEquals(d - 1, r.st.today); assertEquals(d - 5, r.desk.logDay) } }
}
