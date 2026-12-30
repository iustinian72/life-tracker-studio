import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

/** What came with the first month: the next stop, days from other apps, the letter, habits that tick themselves and the seasons. */
class MonthTest {
    @Test fun todayShowsTheNextStop() { for (look in listOf("Afterglow", "Paper")) for (w in listOf(1500, 900)) Rig(look = look, w = w, h = 1000).use { r -> r.desk.page = Page.TODAY; r.draw(8); assertNull(r.st.error) } }
    @Test fun reviewBeginsWithALetter() { Rig(w = 1300, h = 1000).use { r -> r.desk.sheet = Sheet.REVIEW; r.draw(6); assertNotNull(weekLetter(r.st.snap!!, weekOf(r.st.today).first - 7)) } }
    @Test fun thePastComesIn() { Rig(sample = false).use { r -> val t = r.st.today; val csv = "date,mood,steps\n" + (1..40).joinToString("") { "${(t - it).date()},${it % 5 + 4},${4000 + it * 100}\n" }; assertTrue(r.st.bring(past(csv.toByteArray(), t))); r.settle(); assertEquals(40, r.st.data.days.size); assertEquals(t - 40, r.st.data.start); r.st.undo(); r.settle(); assertEquals(0, r.st.data.days.size) } }
    @Test fun habitsTickThemselves() { Rig(sample = false).use { r -> val t = r.st.today; r.st.edit { it.copy(start = t - 5).addHabit("Walk", t - 3)!!.selfRule(0, SelfRule(S.STEPS, true, 8000.0, t - 3)) }; r.st.setDay(t) { it.copy(steps = 9000.0) }; assertTrue(0 in r.st.day(t).habits); r.st.setDay(t) { it.copy(habits = emptySet()) }; assertFalse(0 in r.st.day(t).habits); r.st.setDay(t) { it.copy(water = 500.0) }; assertFalse(0 in r.st.day(t).habits, "stays off"); r.desk.page = Page.HABITS; r.draw(5) } }
    /** Since 6.0 everybody starts with the Night look. The seasons are one click away. */
    @Test fun nightIsTheFirstLook() { val home = java.io.File.createTempFile("season", "").apply { delete(); mkdirs() }; val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined + kotlinx.coroutines.SupervisorJob()); val s = Store(home, scope) { java.time.LocalDate.of(2027, 10, 28) }; assertEquals(Follow.ONE, s.follow); assertEquals("Night", s.theme.name); s.followWith(Follow.SEASON); assertTrue(s.theme.name.startsWith(seasonOf(s.today)), s.theme.name); s.pick(PRESETS.first { it.name == "Paper" }); assertEquals(Follow.ONE, s.follow); assertEquals("Paper", s.theme.name) }
    @Test fun everyPictureDraws() { Rig(look = "Afterglow", w = 900, h = 700).use { r -> for (x in PORTRAITS) { r.st.edit { it.look("face", "art:${x.id}") }; r.desk.page = Page.PROFILE; r.draw(1) }; assertEquals("art:${PORTRAITS.last().id}", lookOf(r.st.snap!!).face.let { f -> r.settle(); lookOf(r.st.snap!!).face }) } }
}
