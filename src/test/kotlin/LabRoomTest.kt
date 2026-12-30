import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

/** The laboratory as a page: every tab, in every shape, with and without experiments. */
class LabRoomTest {
    @BeforeTest fun clean() { LabView.tab = LabTab.NOW; LabView.report = null; LabView.idea = null; LabView.what = "" }
    @Test fun everyTabDraws() { for ((look, w, h) in listOf(Triple("Afterglow", 1500, 950), Triple("Paper", 880, 660))) for (demo in listOf(true, false)) Rig(demo, look = look, w = w, h = h).use { r -> r.desk.page = Page.LAB; LabTab.entries.forEach { LabView.tab = it; r.draw(5) }; LabView.tab = LabTab.NOW } }
    @Test fun aSmallWindowWithLargeText() = Rig(look = "Newsprint", w = 880, h = 640).use { r -> r.st.shape(r.st.theme.copy(text = 1.6f)); r.desk.page = Page.LAB; LabTab.entries.forEach { LabView.tab = it; r.draw(4) } }
    @Test fun everyReportOpens() = Rig(look = "Afterglow", w = 1500, h = 950).use { r -> r.desk.page = Page.LAB; LabView.tab = LabTab.REPORTS; r.st.data.trials.filter { it.done(r.st.today) }.also { assertTrue(it.size >= 4) }.forEach { x -> LabView.report = x.id; r.draw(6) }; LabView.report = "gone"; r.draw(3) }
    @Test fun anIdeaShowsItsScienceAndStarts() = Rig(look = "Afterglow", w = 1500, h = 950).use { r -> r.desk.page = Page.LAB; LabView.tab = LabTab.IDEAS; for (i in TRIAL_IDEAS) { LabView.idea = i; r.draw(2) }; LabView.idea = null; r.st.edit { a -> a.copy(trials = a.trials.filter { !it.running(r.st.today) }) }; r.settle(); val i = TRIAL_IDEAS.first { it.what == "Shoes ready by the door" }; tryIdea(r.desk, i); r.draw(5); assertEquals(LabTab.NOW, LabView.tab); assertEquals(i.what, LabView.what); assertEquals("STEPS", LabView.metric) }
    /** Letter, days, chance, belief, tier. Then the report. */
    @Test fun theOpeningHasFiveSteps() = Rig(look = "Afterglow", w = 1500, h = 900).use { r -> val x = r.st.data.trials.first { it.done(r.st.today) && !r.st.data.opened(it) }; r.desk.page = Page.LAB; r.desk.reveal = x.id; r.draw(3); repeat(4) { r.key(Key.Spacebar); r.draw(3); assertNotNull(r.desk.reveal, "step $it") }; r.key(Key.Enter); r.settle(); r.draw(3); assertNull(r.desk.reveal); assertTrue(r.st.data.opened(x)); assertTrue(labBoard(r.st.snap!!).any { it.trial.id == x.id }) }
    @Test fun otherPagesLeadIntoThePlan() = Rig().use { r -> r.desk.page = Page.LAB; LabView.tab = LabTab.TIERS; r.draw(3); r.desk.page = Page.TODAY; r.draw(2); r.desk.tryStat = "MOOD"; r.desk.page = Page.LAB; r.draw(4); assertEquals(LabTab.NOW, LabView.tab) }
    @Test fun theBodyKnowsEveryPart() { val s = Stage(300, 600) { Themed(PRESETS.first()) { val k = labInk(); Canvas(Modifier.fillMaxSize()) { for (a in Organ.entries) for (b in Organ.entries) for (g in listOf(0f, .5f, 1f)) body(k, a, b, g, 3.3f); for (m in Mark.entries) for (g in listOf(0f, .3f, .7f, 1f)) stamp(k, m, g, 2f) } } }; s.render(1); s.close() }
}
