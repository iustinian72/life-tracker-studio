import androidx.compose.ui.input.pointer.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

class ChartsTest {
    @Test fun allChartsAllSpans() = Rig().use { r -> r.desk.page = Page.CHARTS; r.desk.pick = r.st.today - 40..r.st.today - 5; ChartTab.entries.forEach { c -> r.desk.chart = c; Span.entries.forEach { s -> r.desk.span = s; r.draw(3); r.at(600f, 450f, PointerEventType.Move, PointerButtons()); r.draw(1) } }; r.desk.chart = ChartTab.SPREAD; r.st.shelf!!.keys.forEach { r.desk.spread = it; r.draw(1) } }
    @Test fun allChartsWithNothing() = Rig(false).use { r -> r.desk.page = Page.CHARTS; ChartTab.entries.forEach { r.desk.chart = it; r.draw(3) } }
    @Test fun matrixClickOpensThePair() = Rig().use { r -> r.desk.page = Page.CHARTS; r.desk.chart = ChartTab.MATRIX; r.draw(4); r.click(520f, 520f); r.draw(3) }
    @Test fun moneyAddsUp() { val a = Demo.make(day(2028, 3, 1), 300); listOf(day(2028, 2, 1)..day(2028, 2, 29), day(2028, 2, 27)..day(2028, 3, 1), day(2027, 9, 1)..day(2028, 3, 1)).forEach { r -> val (i, o) = flows(a, r); assertEquals(i.sumOf { it.second }, o.sumOf { it.second }, .51) } }
    @Test fun landFollowsTheDays() { val s = Series("S:X", "x", null, day(2028, 1, 1), DoubleArray(60) { it.toDouble() }, 1, { "$it" }, com.lifetracker.studio.Trace.LINE); val l = Land(s, day(2028, 1, 1)..day(2028, 2, 29)); for (w in 0 until l.weeks) for (d in 0..6) assertEquals(s.at(l.day(w, d)), l.real[w][d]); assertEquals(1, Fmt.wd(l.day(0, 0))) }
}
