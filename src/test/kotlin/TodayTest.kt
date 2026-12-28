import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import org.json.JSONObject
import kotlin.math.*
import kotlin.test.*

class TodayTest {
    @Test fun pageDrawsForEveryone() { listOf("Afterglow", "Sorbet", "Graphite").forEach { n -> Rig(look = n).use { r -> r.desk.page = Page.TODAY; r.draw(6); assertTrue(r.desk.greeted) } }; Rig(false, look = "Afterglow").use { r -> r.st.edit { it.copy(start = r.st.today) }; r.settle(); r.desk.page = Page.TODAY; r.draw(4); r.st.setDay(r.st.today) { it.copy(mood = 7.0) }; r.settle(); r.draw(4) }; Rig(w = 900, h = 600, look = "Afterglow").use { r -> r.desk.page = Page.TODAY; r.draw(4) } }
    @Test fun storiesAreTrue() { val t = day(2028, 6, 10); val a = Demo.make(t, 400); val sn = Snap(a, t); val l = stories(sn, Shelf(sn)); assertTrue(l.size >= 6, "${l.size}"); assertEquals(l.map { it.title }, stories(sn, Shelf(sn)).map { it.title }); assertTrue(l.all { it.title.isNotBlank() && it.text.isNotBlank() && "NaN" !in it.title + it.text })
        val y = day(2028, 1, 1); val steps = a.days.filterKeys { it in y..t }.values.mapNotNull { it.steps }.sum(); val m = l.first { "marathon" in it.title }; assertEquals((steps * .00075 / 42.195).toInt(), m.title.substringBefore(' ').replace(",", "").toInt()); assertTrue(Fmt.n0(steps) in m.text)
        val top = (y..t).mapNotNull { d -> sn.e[S.LIFE][sn.e.idx(d)].takeIf { it.ok }?.let { d to it } }.maxByOrNull { it.second }!!; assertTrue(l.any { it.title == "${Fmt.n0(top.second)} on ${Fmt.dm(top.first)}" }); val none = Snap(AppData(start = t), t); assertEquals(1, stories(none, Shelf(none)).size) }
    @Test fun aRayLeadsToItsDay() = Rig(look = "Afterglow").use { r -> r.desk.page = Page.TODAY; r.draw(30); var went = false; for (x in 200..640 step 22) { if (went) break; r.desk.page = Page.TODAY; r.draw(2); r.click(x.toFloat(), 300f); if (r.desk.page == Page.TIMELINE) { went = true; val p = r.desk.pick!!; assertEquals(p.first, p.last); assertEquals(r.st.today.date().year, p.first.date().year); assertTrue(p.first <= r.st.today) } }; assertTrue(went) }
    @Test fun daysAreStillPickedInTheRoundFrame() = Rig(look = "Afterglow").use { r -> r.desk.pick = null; r.draw(6); r.drag(600f, 420f, 800f, 420f); assertTrue(r.desk.pick!!.count() > 5); r.click(700f, 420f); assertEquals(1, r.desk.pick!!.count()) }
    @Test fun aPartyEndsAndMovementCanBeOff() = Rig(look = "Afterglow").use { r -> r.desk.page = Page.TODAY; r.desk.party++; r.draw(50); r.st.shape(r.st.theme.copy(motion = 0f)); r.desk.party++; r.draw(3); Page.entries.forEach { r.desk.page = it; r.draw(2) } }
    /** A curve must not show highs or lows that never happened. */
    @Test fun curvesStayBetweenTheirPoints() { val r = java.util.Random(3); repeat(200) { val l = List(12) { i -> Offset(i * 10f, r.nextInt(100).toFloat()) }; val p = Path().apply { curve(l, true) }; val m = PathMeasure().apply { setPath(p, false) }; for (k in 0..400) { val o = m.getPosition(m.length * k / 400); val i = (o.x / 10).toInt().coerceIn(0, 10); val a = min(l[i].y, l[i + 1].y); val b = max(l[i].y, l[i + 1].y); assertTrue(o.y in a - .6f..b + .6f, "$o not in $a..$b") } } }
    @Test fun olderThemeFilesStillOpen() { val o = PRESETS[0].json(); o.remove("accent2"); val t = Theme.of(JSONObject(o.toString())); assertEquals(t.accent, t.accent2) }
    @Test fun lettersOnButtonsAreReadable() { (PRESETS + PHONE_THEMES).forEach { t -> listOf(t.accent, t.accent2).forEach { assertTrue(contrast(it, if (t.soft) t.onShine else if (contrast(t.accent, Color.Black) > contrast(t.accent, Color.White)) Color.Black else Color.White) >= 3.5f, "${t.name} ${contrast(it, t.onShine)}") } } }
}
