import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.semantics.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.*

/** The window for painting the ship, in every size a window can have: each of the ten colours is whole, large enough, and does something. */
@OptIn(ExperimentalComposeUiApi::class) class PaintTest {
    private fun owners(root: Any): List<SemanticsOwner> { val seen = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Any, Boolean>()); val q = ArrayDeque<Pair<Any, Int>>(); q += root to 0; val out = ArrayList<SemanticsOwner>(); while (q.isNotEmpty()) { val (o, d) = q.removeFirst(); if (!seen.add(o) || seen.size > 60_000) continue; if (o is SemanticsOwner) { out += o; continue }; if (d > 9) continue; if (o is Collection<*>) { o.forEach { if (it != null) q += it to d + 1 }; continue }; if (o is Array<*>) { o.forEach { if (it != null) q += it to d + 1 }; continue }
        val n = o.javaClass.name; if (!n.startsWith("androidx.compose.ui") && !n.startsWith("androidx.compose.runtime.collection") && !n.contains("SnapshotMutableStateImpl")) continue; if ("LayoutNode" in n || "NodeCoordinator" in n || "Recomposer" in n) continue; var c: Class<*>? = o.javaClass; while (c != null && c != Any::class.java) { c.declaredFields.forEach { f -> if (!f.type.isPrimitive && !java.lang.reflect.Modifier.isStatic(f.modifiers)) runCatching { f.isAccessible = true; f.get(o)?.let { q += it to d + 1 } } }; c = c.superclass } }; return out }
    private fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { all(it) }
    /** The colours on screen: their name, where they are, and how much of them can be seen. */
    private fun dabs(r: Rig) = owners(r.stage.scene).flatMap { all(it.rootSemanticsNode) }.filter { n -> n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { it.startsWith("Body: ") || it.startsWith("Fins and nose: ") } }
    private fun look(r: Rig, name: String) { repeat(3) { r.draw(5); Thread.sleep(40) }; File("build/paint").mkdirs(); File("build/paint/$name.png").writeBytes(r.stage.render(System.nanoTime()).encodeToData(EncodedImageFormat.PNG)!!.bytes) }
    private fun whole(r: Rig, name: String, least: Int, wide: Int) { val l = dabs(r); assertEquals(20, l.size, "$name: ten colours for the body and ten for the fins"); l.forEach { n -> val what = name + ", " + n.config[SemanticsProperties.ContentDescription].first(); assertEquals(n.size.width, n.size.height, "$what is squeezed: ${n.size}"); assertTrue(n.size.width >= least, "$what is only ${n.size.width} wide"); val x = n.positionInRoot.x; assertTrue(x >= 0 && x + n.size.width <= wide, "$what hangs out of the window") }
        assertTrue(l.map { it.size }.toSet().size == 1, "$name: all equally large") }
    private fun one(w: Int, h: Int, text: Float) { Rig(w = w, h = h, look = "Night", plain = true).use { r -> val name = "$w-$h-${(text * 100).toInt()}"; r.st.pick(r.st.theme.copy(text = text)); r.desk.page = Page.TODAY; r.desk.sheet = Sheet.PAINT; look(r, name); whole(r, name, 32, w)
        // all that can be seen can be clicked
        dabs(r).filter { it.boundsInRoot.height >= it.size.height && it.boundsInRoot.width >= it.size.width }.also { assertTrue(it.size >= 10, "$name: only ${it.size} colours can be seen without scrolling") }.forEach { n -> val s = n.config[SemanticsProperties.ContentDescription].first(); val c = n.boundsInRoot.center; r.click(c.x, c.y); assertEquals(Sheet.PAINT, r.desk.sheet, "$name: $s closed the window"); assertEquals(s.substringAfter(": "), Livery.NAMES[(if (s.startsWith("Body")) Livery.now.body else Livery.now.trim) ?: -1], "$name: $s") } } }
    @Test fun small() = one(900, 600, 1f)
    @Test fun smallWithLargeText() = one(900, 600, 1.5f)
    @Test fun middle() = one(1100, 700, 1f)
    @Test fun usual() = one(1440, 900, 1f)
    @Test fun usualWithLargeText() = one(1440, 900, 1.5f)
    @Test fun big() = one(2560, 1400, 1f)
    /** The same colours on Home of somebody new. Where there is no room for them, a button leads to them. */
    @Test fun home() { for ((w, h, text) in listOf(Triple(900, 600, 1f), Triple(900, 600, 1.5f), Triple(1100, 700, 1f), Triple(1440, 900, 1f), Triple(1920, 1080, 1f))) Rig(false, w = w, h = h, look = "Night", plain = true).use { r -> val name = "home-$w-$h-${(text * 100).toInt()}"; r.st.pick(r.st.theme.copy(text = text)); r.desk.page = Page.TODAY; look(r, name); if (dabs(r).isNotEmpty()) whole(r, name, 22, w) else { val b = owners(r.stage.scene).flatMap { all(it.rootSemanticsNode) }.first { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Paint your ship" } }; assertEquals(b.size.height.toFloat(), b.boundsInRoot.height, 1f, "$name: the button is cut off"); b.boundsInRoot.center.let { r.click(it.x, it.y) }; assertEquals(Sheet.PAINT, r.desk.sheet, name) } } }
}
