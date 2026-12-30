import androidx.compose.ui.input.key.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.Kind
import com.lifetracker.studio.*
import kotlin.test.*

class DayTest {
    @Test fun everyFieldReadsBackWhatItWrote() { val vals = mapOf(Kind.CLOCK to "23:30", Kind.LENGTH to "1:30", Kind.NUMBER to "62.5", Kind.RATING to "7", Kind.RUN to "25:30")
        FIELDS.forEach { f -> val s = vals.getValue(f.kind); assertNull(f.wrong(s), f.label); val l = f.set(DayLog(), f.read(s)); if (f.stat != S.COUNTER) assertEquals(s, f.raw(l), f.label); assertEquals(DayLog(), f.set(l, null), f.label); assertNotNull(f.wrong("abc"), f.label); assertNotNull(f.wrong("9999999"), f.label) } }
    @Test fun editsChangeScoresAndUndo() = Rig().use { r -> val d = r.st.today - 5; val was = r.st.data.days[d]!!; val before = r.st.snap!!.e[S.LIFE].let { it[it.size - 6] }; val steps = FIELDS.first { it.stat == S.STEPS }
        r.st.setDay(d) { steps.set(it, 100.0) }; r.settle(); assertEquals(100.0, r.st.data.days[d]!!.steps); assertTrue(r.st.snap!!.e[S.LIFE].let { it[it.size - 6] } < before); r.key(Key.Z, ctrl = true); assertEquals(was, r.st.data.days[d]); r.key(Key.Y, ctrl = true); assertEquals(100.0, r.st.data.days[d]!!.steps) }
    @Test fun doubleClickOpensAValue() = Rig().use { r -> r.draw(3); r.twice(800f, 250f); assertNotNull(r.desk.pick); assertEquals(Page.LOG, r.desk.page); assertEquals(r.desk.pick!!.first, r.desk.logDay) }
    @Test fun ownDataWaitsForTheFirstDay() = Rig(false).use { r -> assertEquals(r.st.today >= r.st.data.start, r.st.canLog(r.st.today)); assertFalse(r.st.canLog(r.st.today + 1)) }
    @Test fun clearingADayRemovesIt() = Rig().use { r -> val d = r.st.today - 2; r.st.setDay(d) { DayLog() }; assertFalse(d in r.st.data.days) }
}

class AwardTest {
    @Test fun earnedOnceKeptThroughUndoAndRestart() { val home = Rig(false).use { r -> r.st.edit { a -> a.copy(start = r.st.today - 40, days = (1..40).associate { r.st.today - it to DayLog(steps = 12000.0, mood = 8.0, bed = 1380, wake = 420, water = 2600.0) }) }; val end = System.nanoTime() + 20_000_000_000; while (r.st.data.feats.isEmpty() && System.nanoTime() < end) { Thread.sleep(20); r.draw(1) }
            val got = r.st.data.feats; assertTrue(got.isNotEmpty() && got.size <= 4, "${got.size}"); assertTrue(r.st.fresh.isNotEmpty()); r.draw(4); r.st.undo(); assertEquals(got, r.st.data.feats); r.st.redo(); r.settle(); Thread.sleep(400); assertEquals(got, r.st.data.feats); r.home }
        Rig(false, home).use { r -> assertTrue(r.st.data.feats.isNotEmpty()) } }
}
