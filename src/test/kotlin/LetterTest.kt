import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.*

/** Writing a letter to yourself the way a person does it: with real key presses and clicks beside the field. */
@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class) class LetterTest {
    private fun owners(root: Any): List<SemanticsOwner> { val seen = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Any, Boolean>()); val q = ArrayDeque<Pair<Any, Int>>(); q += root to 0; val out = ArrayList<SemanticsOwner>(); while (q.isNotEmpty()) { val (o, d) = q.removeFirst(); if (!seen.add(o) || seen.size > 60_000) continue; if (o is SemanticsOwner) { out += o; continue }; if (d > 9) continue; if (o is Collection<*>) { o.forEach { if (it != null) q += it to d + 1 }; continue }; if (o is Array<*>) { o.forEach { if (it != null) q += it to d + 1 }; continue }
        val n = o.javaClass.name; if (!n.startsWith("androidx.compose.ui") && !n.startsWith("androidx.compose.runtime.collection") && !n.contains("SnapshotMutableStateImpl")) continue; if ("LayoutNode" in n || "NodeCoordinator" in n || "Recomposer" in n) continue; var c: Class<*>? = o.javaClass; while (c != null && c != Any::class.java) { c.declaredFields.forEach { f -> if (!f.type.isPrimitive && !java.lang.reflect.Modifier.isStatic(f.modifiers)) runCatching { f.isAccessible = true; f.get(o)?.let { q += it to d + 1 } } }; c = c.superclass } }; return out }
    private fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { all(it) }
    private val pane = javax.swing.JPanel()
    private fun nodes(r: Rig) = owners(r.stage.scene).flatMap { all(it.unmergedRootSemanticsNode) }
    private fun look(r: Rig, name: String) { repeat(3) { r.draw(5); Thread.sleep(40) }; File("build/letters").mkdirs(); File("build/letters/$name.png").writeBytes(r.stage.render(System.nanoTime()).encodeToData(EncodedImageFormat.PNG)!!.bytes) }
    private fun says(n: SemanticsNode) = n.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text } + n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString(" ")
    private fun find(r: Rig, s: String) = nodes(r).lastOrNull { (it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { x -> x.text == s } || it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().contains(s)) && it.boundsInRoot.height > 4 }
    private fun tap(r: Rig, s: String) { val n = assertNotNull(find(r, s), "nothing called $s"); val c = n.boundsInRoot.center; r.click(c.x, c.y); repeat(2) { r.draw(4); Thread.sleep(20) } }
    private fun field(r: Rig) = nodes(r).filter { it.config.getOrNull(SemanticsProperties.EditableText) != null }.maxByOrNull { it.size.height }
    /** A key goes down, gives its letter, and comes up again, as a real keyboard does it. */
    private fun write(r: Rig, s: String) = s.forEach { c -> val k = when (c) { ' ' -> Key.Spacebar; '\n' -> Key.Enter; else -> Key(java.awt.event.KeyEvent.getExtendedKeyCodeForChar(c.code)) }; r.scene.sendKeyEvent(KeyEvent(k, KeyEventType.KeyDown)); if (c != '\n') r.scene.sendKeyEvent(KeyEvent(Key.Unknown, KeyEventType.Unknown, codePoint = c.code, nativeEvent = java.awt.event.KeyEvent(pane, java.awt.event.KeyEvent.KEY_TYPED, System.currentTimeMillis(), 0, java.awt.event.KeyEvent.VK_UNDEFINED, c))); r.scene.sendKeyEvent(KeyEvent(k, KeyEventType.KeyUp)); r.draw(1) }
    private fun words(r: Rig) = field(r)?.config?.getOrNull(SemanticsProperties.EditableText)?.text
    private fun start(r: Rig) { r.desk.page = Page.JOURNAL; repeat(2) { r.draw(4); Thread.sleep(20) }; tap(r, if (find(r, "Letters") == null) "Letters 1" else "Letters"); tap(r, "Write a letter"); r.cursor() }
    /** A space once closed the whole card, and so did a click beside the field. */
    @Test fun aWholeLetter() = Rig(false, w = 1440, h = 900, look = "Night", plain = true).use { r -> start(r); val s = "Hi me, how was it?\nI hope you still run."; write(r, s); assertEquals(s.replace("\n", ""), words(r)?.replace("\n", "")); look(r, "writing")
        val f = field(r)!!.boundsInRoot; for ((x, y) in listOf(f.left + 4 to f.bottom + 4, f.left - 8 to f.top + 40, f.right + 8 to f.top + 40, f.center.x to f.top - 6)) { r.click(x, y); assertNotNull(find(r, "Seal it"), "a click beside the field closed it") }
        // another page and back: not a word is lost
        r.desk.page = Page.TODAY; r.draw(4); r.desk.page = Page.JOURNAL; repeat(2) { r.draw(4); Thread.sleep(20) }; tap(r, "Letters"); assertTrue(words(r)!!.startsWith("Hi me, how"), "the draft is gone")
        tap(r, "In 3 months"); tap(r, "Seal it"); r.settle(); look(r, "sealed"); val l = r.st.data.letters().single(); assertTrue(l.text.startsWith("Hi me, how was it?")); assertEquals(Letter.choices(r.st.today).first().second, l.opens); assertNull(find(r, "Seal it")); assertFalse(nodes(r).any { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { "how was it" in it.text } }, "a sealed letter shows its words")
        // thrown away only after a second click
        tap(r, "Throw this letter away"); assertEquals(1, r.st.data.letters().size); tap(r, "Keep it"); assertEquals(1, r.st.data.letters().size); tap(r, "Throw this letter away"); tap(r, "Yes, throw it away"); r.settle(); assertEquals(0, r.st.data.letters().size) }
    /** On its day it can be opened, folded away and read again, and the door next to the pages says so. */
    @Test fun itsDayComes() = Rig(false, w = 1700, h = 950, look = "Night", plain = true).use { r -> r.st.edit { it.send(r.st.today - 40, r.st.today, "First line.\n\nSecond line, a longer one, so the letter looks like a letter and not like a note.").send(r.st.today - 10, r.st.today + 200, "not yet") }; r.settle(); r.desk.page = Page.JOURNAL; look(r, "door"); tap(r, "You have a letter"); tap(r, "Open the letter"); r.settle(); assertTrue(r.st.data.letters().first().read); look(r, "open"); assertNotNull(nodes(r).firstOrNull { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { "First line." in it.text } }); tap(r, "Close"); tap(r, "Read again"); assertEquals(2, r.st.data.letters().size) }
    @Test fun small() { for ((w, h, text) in listOf(Triple(900, 600, 1f), Triple(900, 600, 1.5f), Triple(1440, 900, 1.5f), Triple(2560, 1400, 1f))) Rig(false, w = w, h = h, look = "Night", plain = true).use { r -> r.st.pick(r.st.theme.copy(text = text)); r.st.edit { it.send(r.st.today, r.st.today + 90, "later").send(r.st.today - 40, r.st.today - 2, "now") }; r.settle(); start(r); write(r, "Hi me"); look(r, "size-$w-$h-${(text * 100).toInt()}"); val f = field(r)!!.boundsInRoot; assertTrue(f.left >= 0 && f.right <= w && f.width > 380, "$f in $w") } }
    /** No field stands inside something that can be clicked, on any page: every space typed there would be a click. */
    @Test fun noFieldInsideAButton() { val bad = sortedSetOf<String>(); var seen = 0; Rig(w = 1600, h = 1000, look = "Night", plain = true).use { r -> fun walk(n: SemanticsNode, over: String?, page: String) { val text = n.config.getOrNull(SemanticsProperties.EditableText) != null; if (text) { seen++; if (over != null) bad += "$page: a field inside \"$over\"" }; val click = !text && n.config.getOrNull(SemanticsActions.OnClick) != null; val name = if (click) says(n).ifBlank { n.children.joinToString(" ") { says(it) } } else over; n.children.forEach { walk(it, name, page) } }
        fun check(s: String) { r.draw(4); owners(r.stage.scene).forEach { walk(it.unmergedRootSemanticsNode, null, s) } }
        Page.entries.forEach { r.desk.page = it; check(it.name) }; MoneyTab.entries.forEach { r.desk.page = Page.MONEY; r.desk.money = it; check("MONEY $it") }; SetTab.entries.forEach { r.desk.page = Page.SETTINGS; r.desk.settings = it; check("SETTINGS $it") }; r.desk.page = Page.TODAY; Sheet.entries.filter { it != Sheet.LOCK }.forEach { r.desk.sheet = it; check("sheet $it") }; r.desk.sheet = null; r.desk.page = Page.JOURNAL; r.desk.letter.on = true; r.draw(4); tap(r, "Letters"); check("a letter") }; assertTrue(seen > 15, "only $seen fields"); assertTrue(bad.isEmpty(), bad.joinToString("\n")) }
}
