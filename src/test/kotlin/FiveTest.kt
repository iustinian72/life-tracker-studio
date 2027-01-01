import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

/** How much the row of tabs over the timeline takes. */ const val STRIP = 98f
/** What came with 5.0: Trends as one place, the planner with destinations, the profile studio and the cards. */
class FiveTest {
    @Test fun trendsHoldsItsPagesTogether() = Rig(look = "Afterglow", w = 1500, h = 950).use { r -> assertTrue(TRENDS.drop(1).none { it in ROOMS }); assertEquals(Page.entries.toSet(), (ROOMS + TRENDS + Page.SHEET + Page.PROFILE).toSet(), "every page has a way in"); TRENDS.forEach { r.desk.page = it; r.draw(4) }; r.desk.page = Page.TRENDS; r.draw(4); r.wheel(700f, 500f, 40f); r.draw(3) }
    @Test fun trendsWithNothingAndInASmallWindow() { Rig(false).use { r -> r.desk.page = Page.TRENDS; r.draw(4) }; Rig(look = "Paper", w = 900, h = 700).use { r -> r.desk.page = Page.TRENDS; r.draw(4); r.desk.page = Page.PROFILE; r.draw(4); r.desk.page = Page.MOONSHOT; r.draw(4) } }
    @Test fun everyCardIsDrawn() { for (demo in listOf(true, false)) Rig(demo).use { r -> val sn = r.st.snap!!; val look = lookOf(sn); val l = cardsFor(sn, look); assertTrue(l.isNotEmpty()); if (demo) assertEquals(CardKind.entries.toSet(), l.toSet()); for (k in l) for (h in listOf(450, 640)) { val s = Stage(360, h) { val kit = cardKit(look, 80.0); Canvas(Modifier.size(360.dp, h.dp)) { shareCard(k, sn, look, if (h == 450) "Ana" else "", kit) } }; s.render(0); s.close() } } }
    @Test fun everySignFrameAndBackground() { val s = Stage(400, 300) { Canvas(Modifier.size(400.dp, 300.dp)) { for (t in Tier.entries) { gem(t, center, 60f, 1f); for (f in FRAMES) frame(f.id, center, 80f, .6f, t, 2f) }; for ((id, _) in ARTS) banner(id, androidx.compose.ui.graphics.Color(TONES[0]), Tier.GOLD, 3f); for (g in 0..2) goal(g, center, 70f, 1f) } }; s.render(0); s.close(); val icons = SIGNS.flatMap { it.second }; assertEquals(icons.size, icons.toSet().size); icons.forEach { assertNotEquals("Person", signOf(it).name.substringAfter("."), it) } }
    @Test fun aFlightToEveryPlace() = Rig(look = "Afterglow", w = 1400, h = 900).use { r -> val was = r.st.data.conquest()!!; for (g in Goal.entries) { r.st.edit { it.put(was.copy(goal = g, plot = DRIVES[7 + g.ordinal].id, days = g.lens.last())) }; r.settle(); r.desk.page = Page.MOONSHOT; r.draw(5); r.desk.shot = Blast(Blast.Kind.LANDING, was.plan, "T", "x", true, 5, g.ordinal); r.draw(5); r.key(Key.Escape); r.draw(2) } }
    @Test fun tiersDebriefsAndTheWarning() = Rig(look = "Afterglow", w = 1500, h = 950).use { r -> r.desk.page = Page.MOONSHOT; r.draw(4); val past = r.st.data.conquests().filter { it.over != null }; assertEquals(2, past.size); past.forEach { r.desk.debrief = it.id; r.draw(4); assertNotNull(r.desk.debrief); r.key(Key.Escape); r.draw(2); assertNull(r.desk.debrief) }; val c = r.st.data.conquest()!!; for (g in Grade.entries) { r.st.edit { it.put(c.copy(grade = g)) }; r.settle(); r.draw(4) }; r.st.edit { it.put(c.copy(over = r.st.today)) }; r.settle(); r.desk.refly = past.first().id; r.draw(6); assertNull(r.desk.refly) }
    @Test fun everyPartOfTheFlightDraws() { for ((w, h) in listOf(1500 to 950, 880 to 700)) for (part in 0..3) { val s = Rig(look = "Lock in", w = w, h = h); s.use { r -> val sn = r.st.snap!!; val g = sn.campaign()!!; val st = Stage(w, 1400) { Themed(r.st.theme) { androidx.compose.foundation.layout.Column { when (part) { 0 -> Telemetry(g); 1 -> Board(g); 2 -> StarMap(r.st, r.desk, sn, sn.mastery()) {}; else -> { HoldsBack(g, Modifier); PastFlights(r.st, r.desk, sn, sn.data.conquests().filter { it.over != null }) } } } } }; st.render(0); st.close() } } }
}
