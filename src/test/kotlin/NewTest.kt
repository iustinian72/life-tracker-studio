import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

/** Changes to goals and settings wait for a yes. */
class DraftTest {
    @Test fun nothingCountsBeforeTheYes() = Rig(false).use { r -> val was = r.st.data; r.st.draft.put("goal:steps", "Steps per day", "10,000", "8,000") { it.setGoal(G.STEPS, 8000.0, r.st.today, r.st.today) }; r.draw(4); assertEquals(was, r.st.data); assertEquals(8000.0, r.st.shown.goal(G.STEPS, r.st.today)); assertEquals(1, r.st.draft.l.size); r.st.draft.keep(); assertEquals(8000.0, r.st.data.goal(G.STEPS, r.st.today)); assertTrue(r.st.draft.l.isEmpty()); r.st.undo(); assertEquals(was, r.st.data) }
    @Test fun manyAtOnceAreOneStep() = Rig(false).use { r -> val was = r.st.data; for (k in listOf("a_sleepdebt", "t_LIFE", "t_MOOD")) r.st.draft.put("num:$k", k, "", "50") { a -> a.copy(nums = a.nums + (k to 50.0)) }; r.draw(3); r.key(Key.S, ctrl = true); assertEquals(50.0, r.st.data.nums["t_LIFE"]); assertEquals(50.0, r.st.data.nums["t_MOOD"]); r.st.undo(); assertEquals(was.nums, r.st.data.nums) }
    @Test fun backToWhereItWasIsNoChange() = Rig(false).use { r -> val a = r.st.data.goal(G.STEPS, r.st.today)!!; fun put(v: Double) = r.st.draft.put("g", "Steps", "", "") { it.copy(nums = if (v == a) it.nums else it.nums + ("x" to v)) }
        put(1.0); assertEquals(1, r.st.draft.l.size); put(2.0); assertEquals(1, r.st.draft.l.size); put(a); assertTrue(r.st.draft.l.isEmpty()) }
    @Test fun cancelPutsTheFieldsBack() = Rig(false).use { r -> val n = r.st.draft.turn; r.st.draft.put("name", "Name", "", "Ana") { it.copy(prefs = it.prefs + ("name" to "Ana")) }; r.st.draft.cancel(); assertEquals("", r.st.data.name); assertEquals("", r.st.shown.name); assertTrue(r.st.draft.turn > n) }
    @Test fun oneCanLeaveTheOthersStay() = Rig(false).use { r -> r.st.draft.put("a", "A") { it.copy(nums = it.nums + ("q1" to 1.0)) }; r.st.draft.put("b", "B") { it.copy(nums = it.nums + ("q2" to 1.0)) }; r.st.draft.drop("a"); r.st.draft.keep(); assertFalse("q1" in r.st.data.nums); assertTrue("q2" in r.st.data.nums) }
    @Test fun everyPageDrawsWithSomethingWaiting() = Rig(look = "Afterglow", w = 1500, h = 900).use { r -> r.st.draft.put("goal:steps", "Steps per day", "10,000", "8,000") { it.setGoal(G.STEPS, 8000.0, r.st.today, r.st.today) }; for (p in listOf(Page.GOALS, Page.ALERTS, Page.MONEY, Page.PROFILE)) { r.desk.page = p; r.draw(4) }; r.desk.page = Page.SETTINGS; SetTab.entries.forEach { r.desk.settings = it; r.draw(3) }; assertEquals(1, r.st.draft.l.size); r.st.showSample(false); r.settle(); r.draw(3); assertTrue(r.st.draft.l.isEmpty(), "nothing moves from the sample into your own data") }
}
class DialTest {
    private fun def(k: String) = GOALS.first { it.key == k }
    @Test fun countsWhatWouldBeMet() { val d = Dial(def(G.STEPS), (1..30).map { it * 1000.0 }, 250.0); assertEquals(Dial.Way.UP, d.way); assertEquals(21 to 30, d.met(10_000.0)); assertTrue(d.ideas.map { it.first } == listOf("Easy", "Fair", "Stretch")); assertTrue(d.met(d.ideas[0].second).first >= 22); assertTrue(d.met(d.ideas[2].second).first <= 9) }
    @Test fun lateNightsAreLaterThanEarlyOnes() { val d = Dial(def(G.BED), listOf(22.5, 23.0, 23.5, 24.5, 25.0, 23.25, 23.0, 22.75, 24.0, 23.5), 1 / 12.0); assertEquals(23.0, d.scale(1380.0)); assertEquals(24.5, d.scale(30.0)); assertEquals(30.0, d.back(24.5)); assertEquals(1380.0, d.back(23.0)); assertEquals(3 to 10, d.met(24.0).let { 10 - it.first + 1 to it.second }); assertTrue(d.ideas.isNotEmpty()) }
    @Test fun foodIsNearNotAbove() { val d = Dial(def(G.KCAL), List(12) { 1800.0 + it * 50 }, 10.0); assertEquals(Dial.Way.NEAR, d.way); assertTrue(d.hit(2000.0, 2090.0)); assertFalse(d.hit(2000.0, 2200.0)); assertEquals(listOf("As usual"), d.ideas.map { it.first }) }
    @Test fun aClickInTheDialWaitsForAYes() = Rig(look = "Afterglow", w = 1500, h = 1000).use { r -> r.desk.page = Page.GOALS; r.draw(6); val was = r.st.data; for (y in 640..780 step 12) { r.click(300f, y.toFloat()); if (r.st.draft.l.isNotEmpty()) break }; assertEquals(was.goals, r.st.data.goals); assertTrue(r.st.draft.l.isNotEmpty(), "no dial was hit"); r.st.draft.keep(); assertNotEquals(was.goals, r.st.data.goals) }
}
class SportPickTest {
    @Test fun countsByWeekAndLast() { val a = AppData(days = mapOf(100 to DayLog().train("Yoga"), 99 to DayLog().train("Yoga").train("Boxing"), 20 to DayLog().train("Yoga"))); val x = trainedBy(a, 100); assertEquals(3, x.getValue("Yoga").n); assertEquals(100, x.getValue("Yoga").last); assertEquals(2, x.getValue("Yoga").weeks[11]); assertEquals(2, x.getValue("Yoga").weeks.sum() - x.getValue("Yoga").weeks[0]); assertEquals(1, x.getValue("Boxing").n) }
    @Test fun offAgainIsARestDay() { val l = DayLog().train("Yoga"); assertTrue(l.workout); assertFalse(l.train("Yoga").workout); assertTrue(l.copy(workoutMin = 30).train("Yoga").workout) }
    @Test fun theSheetOpensFindsAndCloses() = Rig(look = "Afterglow", w = 1400, h = 900).use { r -> r.st.sporting = r.st.today; r.cursor(); "padel".forEach { c -> r.type("$c") }; r.draw(4); r.key(Key.Escape); assertNotNull(r.st.sporting, "the first Escape only empties the search"); r.key(Key.Escape); r.draw(3); assertNull(r.st.sporting) }
}
class SceneryTest {
    @Test fun powersStandUp() { assertEquals("(80 / 100)1.5 · 2", maths("(80 / 100)^1.5 · 2").text); assertEquals("1 − e−(3 − 1) / 30", maths("1 − e^(−(3 − 1) / 30)").text); assertEquals("a^", maths("a^").text) }
    @Test fun everyTierHasItsStone() = Rig(look = "Afterglow", w = 1500, h = 1000).use { r -> r.desk.page = Page.PROFILE; r.st.fx(Fx.entries.toSet()); r.draw(8); r.wheel(700f, 600f, 40f); r.draw(6); r.at(700f, 500f, PointerEventType.Move, PointerButtons()); r.draw(4) }
    @Test fun loggingSparks() = Rig(look = "Afterglow").use { r -> r.st.fx(setOf(Fx.LOGGED)); r.desk.page = Page.TODAY; r.draw(3); r.at(500f, 400f, PointerEventType.Move, PointerButtons()); r.draw(2); r.st.setDay(r.st.today) { it.copy(note = it.note.ifBlank { "x" }, habits = if (it.note.isBlank()) it.habits else it.habits.let { h -> (0..19).first { s -> s !in h }.let { s -> h + s } }) }; r.draw(3); assertTrue(r.desk.motes.l.isNotEmpty()) }
}
class WarTest {
    @Test fun thePageShowsPlansAndEnds() = Rig(look = "Afterglow", w = 1500, h = 1000).use { r -> r.desk.page = Page.MOONSHOT; r.draw(8); val c = assertNotNull(r.st.data.conquest()); val g = Campaign(r.st.snap!!, c); val q = g.atWork.first(); r.st.edit { it.tick(c.id, q.idea.id, r.st.today) }; r.settle(); r.draw(4); r.st.edit { it.put(c.copy(over = r.st.today)) }; r.settle(); r.draw(6); assertNull(r.st.data.conquest()); r.st.edit { it.dropConquest(c.id) }; r.settle(); r.draw(6) }
    @Test fun itFitsASmallWindow() = Rig(look = "Paper", w = 900, h = 700).use { r -> r.desk.page = Page.MOONSHOT; r.draw(6); r.wheel(500f, 400f, 60f); r.desk.page = Page.LOG; r.draw(4); r.desk.page = Page.JOURNAL; r.draw(4) }
}
