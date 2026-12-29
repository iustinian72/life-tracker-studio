import androidx.compose.ui.input.key.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

class KeyTest {
    @Test fun lettersInAFieldAreOnlyLetters() = Rig().use { r -> r.desk.pick = r.st.today..r.st.today; r.draw(3); r.desk.edit(r.st.today, S.STEPS); r.draw(8); assertTrue(Typing.on); val n = r.st.data.events.size; listOf(Key.T, Key.E, Key.I, Key.H, Key.N, Key.F, Key.L, Key.One, Key.Zero, Key.DirectionLeft).forEach { r.key(it) }
        assertNull(r.desk.event); assertTrue(r.desk.sideOpen); assertNull(r.desk.held); assertNull(r.desk.plans.active); assertEquals(r.st.today..r.st.today, r.desk.pick); assertEquals(n, r.st.data.events.size); r.key(Key.Escape); r.draw(3); assertFalse(Typing.on); r.desk.page = Page.TIMELINE; r.draw(3); r.key(Key.E); assertTrue(r.desk.event != null) }
    @Test fun aWholeDayFromTheKeyboard() = Rig().use { r -> r.st.setDay(r.st.today) { DayLog() }; r.desk.page = Page.GOALS; r.draw(3); var keys = 0; fun put(s: String) { r.type(s); keys += s.length }
        r.key(Key.L); keys++; r.draw(8); assertEquals(Page.LOG, r.desk.page); listOf("2330", "715", "8500", "1h", "", "", "72.5", "2300", "140", "250", "70", "2.5k", "5h", "45", "80", "7", "8", "6", "2h", "90").forEach { put(it); r.key(Key.Enter); keys++; r.draw(3) }
        val l = r.st.day(r.st.today); assertEquals(DayLog(bed = 1410, wake = 435, steps = 8500.0, workout = true, workoutMin = 60, weight = 72.5, kcal = 2300.0, protein = 140.0, carbs = 250.0, fats = 70.0, water = 2500.0, school = 300, outside = 45, focus = 80.0, prod = 7.0, mood = 8.0, social = 6.0, pc = 120, phone = 90), l); assertTrue(keys < 90, "$keys keys") }
}
