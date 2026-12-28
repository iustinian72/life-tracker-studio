import androidx.compose.ui.graphics.*
import com.lifetracker.studio.*
import java.io.File
import kotlin.math.abs
import kotlin.test.*

class LookTest {
    @Test fun colourMathsGoesBothWays() { listOf(0xFF9479D1, 0xFF0CAD6A, 0xFFFFFFFF, 0xFF000000, 0xFF123456, 0xFFFF0000).forEach { c -> val x = Color(c); val h = x.hsv(); val y = Color.hsv(h[0], h[1], h[2]); assertTrue(abs(x.red - y.red) + abs(x.green - y.green) + abs(x.blue - y.blue) < .02f) }; assertEquals(Color(0xFF12ABEF), readHex("#12abef")); assertNull(readHex("12ab")) }
    @Test fun badThemesAreCalledOut() { assertTrue(PRESETS[0].copy(ink = PRESETS[0].panel).problems().size >= 2) }
    @Test fun ownThemesAreKeptSharedAndDeleted() { val file = File.createTempFile("theme", ".theme.json"); val home = Rig(false).use { r -> val calm = PRESETS.first { it.name == "Graphite" }; r.st.pick(calm); r.st.shape(r.st.theme.copy(accent = Color.Magenta)); assertEquals("My Graphite", r.st.theme.name); assertNotEquals(Color.Magenta, calm.accent); r.st.shape(r.st.theme.copy(corner = 20f)); assertEquals(1, r.st.themes.size); r.st.renameTheme(r.st.theme, "Neon"); r.st.saveTheme(r.st.theme, file); r.st.openTheme(file); assertEquals("Neon 2", r.st.theme.name); r.st.dropTheme(r.st.theme); r.st.pick(r.st.themes.single()); Thread.sleep(500); r.home }
        Rig(false, home).use { r -> assertEquals("Neon", r.st.theme.name); assertEquals(20f, r.st.theme.corner); file.writeText("{}"); r.st.openTheme(file); assertNotNull(r.st.error); assertEquals("Neon", r.st.theme.name); listOf(Follow.DAY, Follow.SEASON).forEach { r.st.followWith(it); r.draw(2) } } }
    @Test fun editorDrawsForEveryKind() = Rig().use { r -> r.desk.page = Page.SETTINGS; Backdrop.entries.forEach { b -> r.st.shape(r.st.theme.copy(backdrop = b, picture = "gone.png", glow = 1f, text = 1.6f)); r.draw(2) } }
}
