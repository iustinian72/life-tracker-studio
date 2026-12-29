import androidx.compose.ui.input.key.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

class CommandTest {
    @Test fun wordsBecomeActions() = Rig().use { r -> val t = r.st.today; fun top(q: String) = commands(q, r.st, r.desk).first()
        // the bar only opens the log with the words in it, and there Enter writes them down
        fun log(q: String) { val n = r.st.data; top(q).run(); assertSame(n, r.st.data); assertEquals(Page.LOG, r.desk.page); assertEquals(q, r.desk.typed); entries(q.removeSuffix(" yesterday"), r.desk.logDay, r.st).first().second.run() }
        log("mood 8"); assertEquals(8.0, r.st.data.days[t]!!.mood); log("steps 9000 yesterday"); assertEquals(9000.0, r.st.data.days[t - 1]!!.steps); log("bed 23:30"); assertEquals(1410, r.st.data.days[t]!!.bed); log("water 1.5k"); assertEquals(1500.0, r.st.data.days[t]!!.water)
        log("35 lunch"); r.st.data.txs.last().let { assertEquals(35.0, it.amount); assertEquals("lunch", it.note); assertEquals("Eating out", it.category); assertEquals(t, it.date) }; log("spent 12,50 bus yesterday"); r.st.data.txs.last().let { assertEquals(12.5, it.amount); assertEquals("Transport", it.category); assertEquals(t - 1, it.date) }
        top("12 march").run(); assertEquals(3, r.desk.pick!!.first.date().monthValue); assertTrue(top("timel").text == "Timeline"); top("theme paper").run(); assertEquals("Paper", r.st.theme.name); assertTrue(commands("mood 99", r.st, r.desk).none { it.text.startsWith("Log") }); assertTrue(commands("zzzz qqqq", r.st, r.desk).isEmpty()) }
    @Test fun barOpensTypesAndRuns() = Rig().use { r -> r.key(Key.K, ctrl = true); assertEquals(Sheet.COMMAND, r.desk.sheet); r.draw(4); r.key(Key.Escape); assertNull(r.desk.sheet) }
    @Test fun sameWordsSameCategory() { val a = AppData(txs = listOf(Tx(date = 1, note = "Lunch", category = "School"))); assertEquals("School", guessCategory(a, "lunch")); assertEquals("Other", guessCategory(a, "xyz")) }
}
