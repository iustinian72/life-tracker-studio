@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)

import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.unit.Density
import com.lifetracker.studio.*
import kotlinx.coroutines.*
import java.io.File

/** A clipboard of its own, so tests never touch the real one. Every third time another program is holding it. */
class PretendClip(var busy: Int = 3) : androidx.compose.ui.platform.Clipboard { private var held: androidx.compose.ui.platform.ClipEntry? = null; var asked = 0; private val box = java.awt.datatransfer.Clipboard("test")
    private fun maybe() { asked++; if (busy > 0 && asked % busy == 0) throw IllegalStateException("cannot open system clipboard") }
    override val nativeClipboard: androidx.compose.ui.platform.NativeClipboard get() = box
    override suspend fun getClipEntry(): androidx.compose.ui.platform.ClipEntry? { maybe(); return held }
    override suspend fun setClipEntry(clipEntry: androidx.compose.ui.platform.ClipEntry?) { maybe(); held = clipEntry } }

/** Folders of tests that are over. A folder can be opened twice within one test, so they go when all of them are done. */
object Swept { private val all = java.util.concurrent.ConcurrentHashMap.newKeySet<File>(); init { Runtime.getRuntime().addShutdownHook(Thread { all.forEach { runCatching { it.deleteRecursively() } } }) }; fun later(f: File): File { if (f.path.startsWith(System.getProperty("java.io.tmpdir").trimEnd('\\', '/'))) all += f; return f } }
/** The whole app on a hidden screen, with a mouse and a keyboard. */
class Rig(sample: Boolean = true, val home: File = File.createTempFile("studio", "").apply { delete(); mkdirs() }, w: Int = 1440, h: Int = 900, /** Tests that click on fixed spots were written for the flat frame. */ look: String = "Graphite", clock: () -> java.time.LocalDate = java.time.LocalDate::now, /** Spots and sizes are the ones of today, not those of the old frame. */ plain: Boolean = false) : AutoCloseable {
    /** What would have been heard. */ val heard = java.util.Collections.synchronizedList(ArrayList<Pair<com.lifetracker.app.engine.Snd, Int>>())
    init { Sound.play = { s, n, _ -> heard += s to n }; Swept.later(home); if (Outside.board == null) Outside.board = PretendClip() }
    val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob()); val st = Store(home, scope, clock); init { settle(); if (sample) { st.showSample(true); settle(); award() } }
    /** Sample data gets its achievements a moment later; tests start after that. */
    private fun award() { val end = System.nanoTime() + 60_000_000_000; while (st.data.feats.isEmpty() && System.nanoTime() < end) Thread.sleep(10); settle() }
    init { st.welcome(); if (st.flag("theme") == null) st.pick(PRESETS.first { it.name == look }) }
    val desk = Desk(st, scope).also { it.page = Page.TIMELINE; /* tests click on fixed spots, where an animal could be sitting */ it.roam = Roam.OFF }; private val space = androidx.compose.runtime.mutableStateOf(false); private var t = 0L
    /** Tests that click on fixed spots were written when the bar on the left was narrower and the one on top taller. They still name those spots, and this is how far everything has moved since. The window grows by as much, so a page has the room it had. */
    var moved = if (plain) Offset.Zero else if (st.theme.soft) Offset(RAIL + 2 + 12 - 102, TOP - 66) else Offset(RAIL + 2 - 73, TOP - 55)
    val stage = Stage(w + moved.x.toInt(), h + moved.y.toInt()) { Themed(st.theme) { Studio(st, desk) { null } } }; val scene get() = stage.scene
    init { draw(3) }
    fun settle() { val end = System.nanoTime() + 60_000_000_000; Thread.sleep(30); while (System.nanoTime() < end) { if (st.snap?.data === st.data) return; Thread.sleep(10) }; error("never calculated") }
    fun draw(n: Int = 2) = repeat(n) { t += 60_000_000; stage.render(t) }
    fun at(x0: Float, y0: Float, e: PointerEventType, b: PointerButtons? = null, s: Offset = Offset.Zero, mod: PointerKeyboardModifiers? = null) { val x = x0 + moved.x; val y = y0 + moved.y; scene.sendPointerEvent(e, Offset(x, y), s, System.nanoTime() / 1_000_000, buttons = b, keyboardModifiers = mod, button = if (e == PointerEventType.Press || e == PointerEventType.Release) (if (b?.isSecondaryPressed == true) PointerButton.Secondary else PointerButton.Primary) else null); draw(1) }
    fun click(x: Float, y: Float) { at(x, y, PointerEventType.Move, PointerButtons()); at(x, y, PointerEventType.Press, PointerButtons(isPrimaryPressed = true)); at(x, y, PointerEventType.Release, PointerButtons()); draw(3) }
    /** Waits until a field has the cursor. Letters typed before that go nowhere, on a real keyboard too. */
    fun cursor() { val end = System.nanoTime() + 20_000_000_000; while (!Typing.on && System.nanoTime() < end) { draw(1); Thread.sleep(10) }; check(Typing.on) { "no field took the cursor" }; draw(2) }
    /** Two clicks right after each other. Nothing is drawn between them: on a busy computer that took longer than a double click may last. */
    fun twice(x: Float, y: Float) { at(x, y, PointerEventType.Move, PointerButtons()); draw(3); repeat(2) { for (down in listOf(true, false)) scene.sendPointerEvent(if (down) PointerEventType.Press else PointerEventType.Release, Offset(x, y) + moved, Offset.Zero, System.nanoTime() / 1_000_000, buttons = PointerButtons(isPrimaryPressed = down), button = PointerButton.Primary) }; draw(4) }
    fun drag(x0: Float, y0: Float, x1: Float, y1: Float) { at(x0, y0, PointerEventType.Move, PointerButtons()); at(x0, y0, PointerEventType.Press, PointerButtons(isPrimaryPressed = true)); for (i in 1..8) at(x0 + (x1 - x0) * i / 8, y0 + (y1 - y0) * i / 8, PointerEventType.Move, PointerButtons(isPrimaryPressed = true)); at(x1, y1, PointerEventType.Release, PointerButtons()); draw() }
    fun wheel(x: Float, y: Float, dy: Float, ctrl: Boolean = false) { at(x, y, PointerEventType.Scroll, PointerButtons(), Offset(0f, dy), PointerKeyboardModifiers(isCtrlPressed = ctrl && !Host.mac, isMetaPressed = ctrl && Host.mac)); draw(8) }
    fun key(k: Key, ctrl: Boolean = false, shift: Boolean = false) { val e = KeyEvent(k, KeyEventType.KeyDown, isCtrlPressed = ctrl && !Host.mac, isMetaPressed = ctrl && Host.mac, isShiftPressed = shift); if (!scene.sendKeyEvent(e)) keys(e, st, desk, space); draw(8) }
    private val pane = javax.swing.JPanel()
    fun type(s: String) { s.forEach { scene.sendKeyEvent(KeyEvent(Key.Unknown, KeyEventType.Unknown, codePoint = it.code, nativeEvent = java.awt.event.KeyEvent(pane, java.awt.event.KeyEvent.KEY_TYPED, System.currentTimeMillis(), 0, java.awt.event.KeyEvent.VK_UNDEFINED, it))); draw(1) } }
    override fun close() { stage.close(); runBlocking { withTimeoutOrNull(5000) { st.settle() } }; scope.cancel(); st.close() }
}
