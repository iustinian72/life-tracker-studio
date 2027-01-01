import androidx.compose.ui.input.key.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

/** The first days in Studio: every page while it is empty, the goals with everything opened, a budget for everything. */
class StartPagesTest {
    private fun fresh() = Rig(false, look = "Night").also { r -> r.st.edit { it.copy(start = r.st.today) }; r.settle() }
    @Test fun everyEmptyPageDraws() = fresh().use { r -> assertTrue(young(r.st, r.st.snap!!)); Page.entries.forEach { r.desk.page = it; r.draw(3) } }
    /** Clicking "Show all goals" looked for numbers that were only worked out for the first eight. */
    @Test fun allGoalsOpen() = fresh().use { r -> r.desk.page = Page.GOALS; r.draw(6); for (y in 400..890 step 14) { r.click(720f, y.toFloat()); r.draw(2) }; r.draw(4) }
    @Test fun oneBudgetIsKept() = fresh().use { r -> val m = r.st.today.date().withDayOfMonth(1).toEpochDay().toInt(); r.st.edit { it.setBudget(EVERYTHING, 500.0, m) }; r.settle(); assertEquals(500.0, r.st.snap!!.money.totalBudget); r.desk.page = Page.MONEY; r.draw(4); r.desk.page = Page.TODAY; r.draw(4) }
    @Test fun afterThreeDaysTodayOpensUp() = fresh().use { r -> r.st.edit { it.copy(start = r.st.today - 5) }; for (d in 1..3) r.st.setDay(r.st.today - d) { it.copy(mood = 7.0, steps = 9000.0) }; r.settle(); assertFalse(young(r.st, r.st.snap!!)); r.desk.page = Page.TODAY; r.draw(6) }
    /** Also in the lowest window there is: every page has its place in the bar on the left. */
    @Test fun theBarLeadsToEveryPage() { assertEquals(Page.entries.toSet() - Page.SHEET - TRENDS.drop(1).toSet(), ROOMS.toSet()); Rig(false, look = "Night", w = 1280, h = 720, plain = true).use { r -> r.st.edit { it.copy(start = r.st.today) }; r.settle(); ROOMS.forEachIndexed { i, p -> r.click(48f, 4 + (720 - 8f) / ROOMS.size * (i + .5f)); assertEquals(p, r.desk.page) } } }
}
