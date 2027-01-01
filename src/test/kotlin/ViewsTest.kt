import androidx.compose.ui.graphics.Color
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import java.io.File
import kotlin.test.*

/** What the themes show out of the window, and what some of them fly to instead of the Moon. */
class ViewsTest {
    @Test fun everyDesktopThemeHasItsView() { for (t in PRESETS) { val v = ThemeViews.of(t.name); if (t.name == "Night") { assertNull(v); continue }; assertNotNull(v, t.name); assertEquals(900, v.w, t.name); assertEquals(300, v.h, t.name); assertEquals(!t.dark, v.light, "${t.name} looks into the day") }; assertEquals(PRESETS.drop(1).map { it.name }.toSet(), ThemeViews.names) }
    @Test fun theStandInsGrowLikeTheMoon() { var n = 0; for (t in PRESETS) { val l = ThemeViews.of(t.name).goal() ?: continue; n++; assertEquals(l.map { it.r }.sorted(), l.map { it.r }); assertTrue(l.zipWithNext().all { (a, b) -> b.pic.width > a.pic.width }, t.name) }; assertEquals(21, n) }
    @Test fun theMoonComesBackWhenAskedFor() { try { OurMoon.on = true; assertNull(ThemeViews.of("Peach").goal()) } finally { OurMoon.on = false }; assertNotNull(ThemeViews.of("Peach").goal()) }
    /** Words on the window can be read in every theme: against each of the colours that make up most of the sky behind them. */
    @Test fun wordsOnTheWindowCanBeRead() { val bad = ArrayList<String>(); for (t in PRESETS.drop(1)) { val v = ThemeViews.of(t.name)!!; val sky = HashMap<Int, Int>(); for (y in 120 until 230) for (x in 60 until 330) { val c = v.dots[y * v.w + x]; sky[c] = (sky[c] ?: 0) + 1 }; val all = sky.values.sum(); sky.filter { it.value > all * .04 }.keys.forEach { c -> val k = contrast(t.ink, Color(c)); if (k < 4.5f) bad += "${t.name}: $k on ${Integer.toHexString(c)}" } }; assertEquals(emptyList(), bad) }
    /** Pictures for looking at, only when asked: .overnight/boards says "views". */
    @Test fun pictures() { if (File(".overnight/boards").takeIf { it.exists() }?.readText()?.contains("views") != true) return; val to = File("build/views").apply { mkdirs() }; Rig(false, w = 1920, h = 1080, look = "Night", plain = true).use { r -> val d = r.st.today; val made = Demo.make(d, 90); r.st.edit { a -> made.copy(start = d - 89, prefs = a.prefs) }; r.settle(); for (t in PRESETS) { r.st.pick(t); r.desk.page = Page.TODAY; r.draw(6); File(to, "${t.name}.png").writeBytes(r.stage.render(System.nanoTime()).encodeToData()!!.bytes) } } }
}
