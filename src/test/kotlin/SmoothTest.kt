import androidx.compose.ui.*
import androidx.compose.ui.unit.Density
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlinx.coroutines.*
import java.io.File
import kotlin.test.*

/** Five years of data: how long one picture of each page takes. Part of the shots, so nothing else runs beside it. */
object Smooth { fun run(): String { val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob()); val st = Store(File.createTempFile("five", "").apply { delete() }, scope); st.welcome(); val t = st.today; st.edit { Demo.make(t, 1826) }; fun calm() { val e = System.nanoTime() + 20_000_000_000; Thread.sleep(200); while (st.snap?.data !== st.data && System.nanoTime() < e) Thread.sleep(10) }; calm(); val desk = Desk(st, scope); val out = StringBuilder("edit to result ${st.took} ms\n"); desk.arrange(st.shelf!!.keys.filter { it.startsWith("S:") }.take(20).map { Lane(it, 54f) })
        val s = ImageComposeScene(1920, 1080, Density(1f)) { Themed(st.theme) { Studio(st, desk) { null } } }; var clock = 0L; fun frame() { clock += 16_000_000; s.render(clock) }; fun time(n: String, k: Int = 20, f: (Int) -> Unit) { repeat(6) { f(it); frame() }; Thread.sleep(300); frame(); val a = LongArray(k) { i -> f(i); val x = System.nanoTime(); frame(); System.nanoTime() - x }.sorted(); out.append("%-28s middle %5.1f ms, slowest %5.1f ms\n".format(n, a[k / 2] / 1e6, a.last() / 1e6)) }
        time("timeline, all years, pan") { desk.look(Win(t - 1800.0 + it, t + 10.0 + it)) }; time("timeline, one year, pan") { desk.look(Win(t - 400.0 + it * 3, t - 35.0 + it * 3)) }; time("timeline, month, pan") { desk.look(Win(t - 60.0 + it, t - 29.0 + it)) }; time("timeline, zoom") { desk.look(Win(t - 1800.0 + it * 60, t + 1.0)) }; time("timeline, future, pan") { desk.look(Win(t - 30.0 + it, t + 60.0 + it)) }; time("timeline, selecting") { desk.look(Win(t - 400.0, t + 1.0)); desk.pick = t - 300..t - 200 + it }
        desk.pick = null; Page.entries.filter { it != Page.TIMELINE && it != Page.CHARTS }.forEach { p -> desk.page = p; time(p.label) { desk.hover = t - it } }; desk.page = Page.CHARTS; ChartTab.entries.forEach { c -> desk.chart = c; time("chart ${c.label}") { desk.hover = t - it } }; s.close(); scope.cancel(); return out.toString() } }
