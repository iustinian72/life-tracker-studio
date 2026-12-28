import androidx.compose.ui.*
import androidx.compose.ui.unit.Density
import com.lifetracker.studio.*
import kotlinx.coroutines.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.*

/** Pictures of the real window without opening one: gradle test -Ponly=ShotTest, then look in build/shots. */
class ShotTest {
    @Test fun shots() { val dir = File("build/shots").apply { deleteRecursively(); mkdirs() }; val home = File(dir, "home"); val scope = CoroutineScope(Dispatchers.Unconfined)
        val st = Store(home, scope); fun wait() { val end = System.nanoTime() + 10_000_000_000; while (st.snap == null && System.nanoTime() < end) Thread.sleep(20); assertNotNull(st.snap) }
        fun shot(name: String) { val s = ImageComposeScene(1360, 860, Density(1f)) { Themed(st.theme) { Studio(st) { null } } }; try { s.render(0); File(dir, "$name.png").writeBytes(s.render(100_000_000).encodeToData(EncodedImageFormat.PNG)!!.bytes) } finally { s.close() } }
        wait(); shot("empty"); st.showSample(true); wait(); listOf("Graphite", "Paper", "Oscilloscope").forEach { n -> st.pick(PRESETS.first { it.name == n }); shot(n) } }
}
