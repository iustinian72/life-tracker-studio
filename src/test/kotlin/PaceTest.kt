import com.lifetracker.studio.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.Density
import kotlin.test.*

/** How long one frame takes without a graphics card, page by page, in the round themes against the flat one. */
class PaceTest {
    @Test fun framesStayQuick() { val out = StringBuilder(); for (n in listOf("Graphite", "Afterglow")) Rig().use { r -> r.st.pick(PRESETS.first { it.name == n }); r.draw(3); for (p in Page.entries) { r.desk.page = p; val a = System.nanoTime(); r.draw(1); val first = (System.nanoTime() - a) / 1e6; r.draw(12); val b = System.nanoTime(); r.draw(6); out.append("%-10s %-9s first %6.0f ms, then %5.1f ms%n".format(n, p.name, first, (System.nanoTime() - b) / 6e6)) } }; java.io.File("build/pace.txt").writeText(out.toString()); println(out) }
}
