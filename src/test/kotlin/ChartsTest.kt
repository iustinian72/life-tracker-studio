import androidx.compose.ui.input.pointer.*
import com.lifetracker.studio.*
import kotlin.test.*

class ChartsTest {
    @Test fun allChartsAllSpans() = Rig().use { r -> r.desk.page = Page.CHARTS; r.desk.pick = r.st.today - 40..r.st.today - 5; ChartTab.entries.forEach { c -> r.desk.chart = c; Span.entries.forEach { s -> r.desk.span = s; r.draw(3); r.at(600f, 450f, PointerEventType.Move, PointerButtons()); r.draw(1) } }; r.desk.chart = ChartTab.SPREAD; r.st.shelf!!.keys.forEach { r.desk.spread = it; r.draw(1) } }
    @Test fun allChartsWithNothing() = Rig(false).use { r -> r.desk.page = Page.CHARTS; ChartTab.entries.forEach { r.desk.chart = it; r.draw(3) } }
    @Test fun matrixClickOpensThePair() = Rig().use { r -> r.desk.page = Page.CHARTS; r.desk.chart = ChartTab.MATRIX; r.draw(4); r.click(520f, 520f); r.draw(3) }
}
