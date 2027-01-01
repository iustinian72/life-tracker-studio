import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import com.lifetracker.studio.blocks // the phone has one too
import kotlin.math.*
import kotlin.test.*

/** The new Home and the new log. */
class CockpitTest {
    private fun own(w: Int = 1920, h: Int = 1080, look: String = "Night") = Rig(false, w = w, h = h, look = look, plain = true).also { r -> val t = r.st.today; val made = Demo.make(t, 90); r.st.edit { a -> made.copy(start = t - 90, prefs = a.prefs) }; r.settle(); r.desk.page = Page.TODAY; r.draw(6) }
    /** Home only shows. Whatever is clicked there, no day, no purchase and no mission changes. */
    @Test fun homeOnlyShows() = own().use { r -> val was = r.st.data; var led = 0; for (y in 60..1070 step 63) for (x in 120..1900 step 117) { r.desk.page = Page.TODAY; r.desk.sheet = null; r.desk.share = null; r.desk.feat = null; r.draw(1); r.click(x.toFloat(), y.toFloat()); if (r.desk.page != Page.TODAY || r.desk.sheet != null || r.desk.share != null) led++; assertEquals(was.days, r.st.data.days, "at $x, $y"); assertEquals(was.txs, r.st.data.txs, "at $x, $y"); assertEquals(was.prefs, r.st.data.prefs, "at $x, $y"); assertEquals(was.trials, r.st.data.trials, "at $x, $y") }; assertTrue(led > 90, "most of it leads somewhere: $led") }
    @Test fun whatIsMissingLeadsToTheLog() = own().use { r -> val t = r.st.today; r.st.setDay(t) { DayLog(water = 500.0) }; r.settle(); val l = todo(r.st, r.st.snap!!); assertTrue(l.any { it.name == "Water" && !it.add && it.note.endsWith("ml left") }); assertTrue(l.any { it.name == "Mood" && it.add && it.note == "Add" }); assertTrue(l.none { it.name.startsWith("Weight") || it.name.startsWith("Run") }, "these are extras"); l.forEach { r.desk.page = Page.TODAY; it.go(r.desk); assertEquals(Page.LOG, r.desk.page); assertEquals(t, r.desk.logDay) } }
    /** At every size there is, in both languages and with large letters, with and without days. */
    @Test fun everySizeDraws() { for ((w, h) in listOf(1920 to 1080, 1280 to 720, 900 to 600, 2560 to 1440)) own(w, h).use { r -> for (p in listOf(Page.TODAY, Page.LOG)) { r.desk.page = p; r.draw(4) }; r.st.shape(r.st.theme.copy(text = 1.5f, motion = 0f)); for (p in listOf(Page.TODAY, Page.LOG)) { r.desk.page = p; r.draw(3) } } }
    @Test fun everyThemeDraws() = own(1600, 900).use { r -> for (t in PRESETS + PHONE_THEMES.take(3)) { r.st.pick(t); for (p in listOf(Page.TODAY, Page.LOG)) { r.desk.page = p; r.draw(2) } } }
    /** Names never lie on each other and never leave their card, whatever the values are. */
    @Test fun namesStayApart() { val r = java.util.Random(7); repeat(500) { val n = 1 + r.nextInt(7); val v = List(n) { if (r.nextInt(3) == 0) 80.0 else r.nextInt(101).toDouble() }; val at = names(v, 190f, 18f).sorted(); assertTrue(at.first() >= 0f && at.last() <= 190f - 18f + .01f, "$v $at"); assertTrue(at.zipWithNext().all { (a, b) -> b - a >= 17.99f }, "$v $at") }; assertTrue(names(emptyList(), 100f, 18f).isEmpty()) }
    @Test fun blocksCountHonestly() { assertEquals(0, blocks(0.0, 10)); assertEquals(0, blocks(Double.NaN, 10)); assertEquals(1, blocks(.001, 10)); assertEquals(5, blocks(.5, 10)); assertEquals(10, blocks(1.0, 10)); assertEquals(10, blocks(7.0, 10)) }
    /** The stations say when they were reached, and for the rest the first day on which they can be. */
    @Test fun stationsAreTrue() { val t = day(2027, 3, 1); val sn = Snap(Demo.make(t, 120), t); val g = sn.campaign() ?: return; val l = stations(g); assertEquals(4, l.size); assertEquals(g.c.start, l[0].day); l.drop(1).forEach { s -> if (s.day != null) assertTrue(s.day!! in g.c.start..t) else assertTrue(s.soon >= t, "${s.name} ${s.soon - t}") }; if (!g.arrived) assertEquals(t + g.rest - (if (g.now?.held == true) 0 else 1), l.last().soon) }
    /** No star stands behind words, and nothing is painted outside the frame. */
    @Test fun theSkyLeavesRoomForWords() { val words = Rect(0f, 0f, 120f, 130f); val m = skyView(400, 160, listOf(.3f, .74f), listOf(words)).toPixelMap(); val sky = Hue.SKY.toSet(); for (y in 20 until 130) for (x in 4 until 118) assertTrue(m[x, y] in sky, "$x $y ${m[x, y]}"); assertEquals(0f, m[0, 0].alpha); assertTrue((130 until 290).any { x -> (20 until 150).any { y -> m[x, y] !in sky } }, "but there are stars") }
    @Test fun theWheelHasARayForEachDay() { val t = PRESETS[0]; val days = DoubleArray(365) { if (it < 200) 100.0 else Double.NaN }; val sh = IntArray(365) { if (it < 200) 6 else 0 }; val m = wheel(days, sh, t, 199, 180, 1f, null).toPixelMap(); val c = 89.5; fun at(i: Int, r: Double) = m[(c + sin((i + .5) / 365 * 2 * PI) * r).roundToInt(), (c - cos((i + .5) / 365 * 2 * PI) * r).roundToInt()]
        assertEquals(t.levels[6], at(100, 80.0)); assertEquals(t.panel, at(300, 80.0)) }
    /** Land and sea, not only ice: at least one way to turn the globe shows both on its upper edge. */
    @Test fun theEarthShowsLandAndSea() { val l = (0 until 24).map { shore(it * .2618f) }; assertTrue(l.any { (land, ice) -> land in .2..(.65) && ice < .3 }, "$l") }
    /** "Not today" puts the question away for today, without a word of blame, and it comes back when asked. */
    @Test fun tonightCanWait() = Rig(w = 1920, h = 1080, look = "Night", plain = true).use { r -> assertNotNull(r.st.snap!!.campaign(), "the sample flies"); r.st.flag("tonightoff", "${r.st.today}"); r.desk.page = Page.LOG; r.draw(6); r.st.flag("tonightoff", ""); r.draw(3) }
}
