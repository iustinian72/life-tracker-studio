import androidx.compose.ui.input.key.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

class CommandTest {
    @Test fun wordsBecomeActions() = Rig().use { r -> val t = r.st.today; fun top(q: String) = commands(q, r.st, r.desk).first()
        top("mood 8").run(); assertEquals(8.0, r.st.data.days[t]!!.mood); top("steps 9000 yesterday").run(); assertEquals(9000.0, r.st.data.days[t - 1]!!.steps); top("bed 23:30").run(); assertEquals(1410, r.st.data.days[t]!!.bed); top("water 1.5k").run(); assertEquals(1500.0, r.st.data.days[t]!!.water)
        top("35 lunch").run(); r.st.data.txs.last().let { assertEquals(35.0, it.amount); assertEquals("lunch", it.note); assertEquals("Eating out", it.category); assertEquals(t, it.date) }; top("spent 12,50 bus yesterday").run(); r.st.data.txs.last().let { assertEquals(12.5, it.amount); assertEquals("Transport", it.category); assertEquals(t - 1, it.date) }
        top("12 march").run(); assertEquals(3, r.desk.pick!!.first.date().monthValue); assertTrue(top("timel").text == "Timeline"); top("theme paper").run(); assertEquals("Paper", r.st.theme.name); assertTrue(commands("mood 99", r.st, r.desk).none { it.text.startsWith("Log") }); assertTrue(commands("zzzz qqqq", r.st, r.desk).isEmpty()) }
    @Test fun barOpensTypesAndRuns() = Rig().use { r -> r.key(Key.K, ctrl = true); assertEquals(Sheet.COMMAND, r.desk.sheet); r.draw(4); r.key(Key.Escape); assertNull(r.desk.sheet) }
    @Test fun sameWordsSameCategory() { val a = AppData(txs = listOf(Tx(date = 1, note = "Lunch", category = "School"))); assertEquals("School", guessCategory(a, "lunch")); assertEquals("Other", guessCategory(a, "xyz")) }
}
