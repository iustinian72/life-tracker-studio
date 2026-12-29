import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlinx.coroutines.runBlocking
import kotlin.test.*

/** One sentence for a whole day, from the field to the file. */
class SentenceTest {
    @Test fun aSentenceIsOneStepAndStays() { val home = Rig(false).use { r -> r.st.edit { it.copy(start = r.st.today - 30) }; val d = r.st.today; val was = r.st.data; r.st.take(understand("slept 7, 9k steps, 35 lunch, gym an hour, mood 7, 12 bus", r.st.data, d), d); val l = r.st.day(d); assertEquals(9000.0, l.steps); assertEquals(7.0, l.mood); assertEquals(60, l.workoutMin); assertEquals(listOf(35.0, 12.0), r.st.data.txs.map { it.amount }); r.st.undo(); assertEquals(was.days, r.st.data.days); assertEquals(was.txs, r.st.data.txs); r.st.redo(); assertEquals(2, r.st.data.txs.size); runBlocking { r.st.settle() }; r.home }
        Rig(false, home).use { r -> assertEquals(9000.0, r.st.day(r.st.today).steps); assertEquals(2, r.st.data.txs.size) } }
    @Test fun nothingBeforeTheFirstDay() = Rig(false).use { r -> r.st.edit { it.copy(start = r.st.today) }; val d = r.st.today - 3; r.st.take(understand("mood 7, 35 lunch", r.st.data, d), d); assertTrue(r.st.data.txs.isEmpty()); assertTrue(r.st.data.days.isEmpty()) }
    @Test fun theFieldShowsAndLogsAll() = Rig(w = 1500, h = 950).use { r -> r.desk.page = Page.LOG; r.desk.logDay = r.st.today; r.desk.typed = "mood 9, 2l water, 35 lunch"; r.draw(6); val n = r.st.data.txs.size; for (q in listOf("mood 9, 35 lunch and coffee, blue sky", "tick", "", "35", "slept 7")) { r.desk.typed = q; r.draw(4) }; assertEquals(n, r.st.data.txs.size, "nothing is logged by typing alone") }
    @Test fun habitsShowTheFirstDomino() { for (look in listOf("Afterglow", "Paper", "Lock in")) Rig(look = look, w = 1500, h = 1100).use { r -> r.desk.page = Page.HABITS; r.draw(5) } }
    @Test fun oldCommandsStillWork() = Rig().use { r -> val d = r.st.today; assertTrue(entries("mood 8", d, r.st).first().second.text.startsWith("Log mood 8")); assertEquals("Eating out", guessCategory(r.st.data.copy(txs = emptyList()), "lunch")) }
}
