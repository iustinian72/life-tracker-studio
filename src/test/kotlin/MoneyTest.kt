import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

class MoneyTest {
    @Test fun allTabsDraw() = Rig().use { r -> r.desk.page = Page.MONEY; MoneyTab.entries.forEach { r.desk.money = it; r.draw(4) }; r.desk.money = MoneyTab.LOG; listOf("Expense", "Income", "Saving").forEach { k -> r.desk.tx = r.st.data.txs.last { it.type == k }; r.draw(3) } }
    @Test fun allTabsDrawEmpty() = Rig(false).use { r -> r.desk.page = Page.MONEY; MoneyTab.entries.forEach { r.desk.money = it; r.draw(3) } }
    @Test fun budgetsBelongToTheirMonth() { val a = AppData().setBudget("Food & groceries", 500.0, day(2027, 3, 1)); assertNull(a.budget("Food & groceries", day(2027, 2, 28))); assertEquals(500.0, a.budget("Food & groceries", day(2027, 5, 9))); assertEquals(1, a.setBudget("Food & groceries", 600.0, day(2027, 3, 1)).budgets.getValue("Food & groceries").size) }
    @Test fun axesAreRound() { assertEquals(listOf(0.0, 25.0, 50.0, 75.0, 100.0), nice(0.0, 100.0)); assertEquals(listOf(0.0, 500.0, 1000.0, 1500.0), nice(0.0, 1800.0)); assertEquals("12.50", exact(12.5)); assertEquals("12", exact(12.0)) }
}
