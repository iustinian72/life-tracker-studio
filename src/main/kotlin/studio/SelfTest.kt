package com.lifetracker.studio

import androidx.compose.ui.*
import androidx.compose.ui.unit.Density
import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import kotlinx.coroutines.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.net.InetAddress
import java.util.concurrent.CompletableFuture

/** A window nobody sees. All its work happens on the thread that draws it, as in a real window. */
class Stage(w: Int, h: Int, f: @androidx.compose.runtime.Composable () -> Unit) : AutoCloseable {
    private class Line : CoroutineDispatcher() { val q = java.util.concurrent.ConcurrentLinkedQueue<Runnable>(); override fun dispatch(context: kotlin.coroutines.CoroutineContext, block: Runnable) { q += block }; fun run() { repeat(10_000) { (q.poll() ?: return).run() } } }
    /** What went wrong while drawing. A page that breaks has to be noticed, not only printed. */ @Volatile var trouble: Throwable? = null
    private val line = Line(); val scene = ImageComposeScene(w, h, Density(1f), line + CoroutineExceptionHandler { _, e -> if (trouble == null) trouble = e }, f)
    fun render(t: Long): org.jetbrains.skia.Image { line.run(); return scene.render(t).also { line.run(); trouble?.let { throw IllegalStateException("The page broke while drawing", it) } } }
    override fun close() { scene.close(); line.run() } }

/** Proves that an installed copy has everything it needs: storage, engine, encryption, network and drawing. Used after packaging: --selftest <empty folder>. */
fun selfTest(dir: File): Boolean { val out = StringBuilder(); var ok = true; fun step(n: String, f: () -> Unit) { val t = System.nanoTime(); try { f(); out.append("ok   $n, ${(System.nanoTime() - t) / 1_000_000} ms\n") } catch (x: Throwable) { ok = false; out.append("FAIL $n: $x\n") } }
    val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob()); val home = File(dir, "home"); val a = Demo.make(20800, 60); fun wait(f: () -> Boolean) { val end = System.nanoTime() + 20_000_000_000; while (!f()) { check(System.nanoTime() < end) { "took too long" }; Thread.sleep(20) } }
    step("storage") { val s = Store(home, scope); s.edit { a }; runBlocking { s.settle() }; s.close(); val z = Store(home, scope); check(z.data.days == a.days); wait { z.snap != null }; z.close() }
    step("encryption and network") { var got = ""; LanHost("pc", { null }, 0, InetAddress.getLoopbackAddress()) { w -> w.confirm(); got = w.read(); w.send("yes") }.use { h -> h.pairing = true; Wire.call("127.0.0.1", h.port, "ph", null).use { w -> w.confirm(); w.send("hello"); check(w.read() == "yes") }; check(got == "hello") } }
    step("drawing") { val s = Store(File(dir, "home2"), scope); s.showSample(true); wait { s.snap?.data === s.data }; val d = Desk(s, scope); s.welcome(); val c = Stage(1440, 900) { Themed(s.theme) { Studio(s, d) { null } } }; repeat(4) { c.render(it * 200_000_000L) }; File(dir, "screen.png").writeBytes(c.render(1_000_000_000).encodeToData(EncodedImageFormat.PNG)!!.bytes); c.close(); s.close() }
    step("sound, and the key to Google Drive") { check(Tones.make(Snd.DONE).size > 40_000); javax.sound.sampled.AudioFormat(44_100f, 16, 1, true, false); check(Safe.open(Safe.lock("key")) == "key"); check(Safe.lock("key") != "a2V5" ); javax.net.ssl.SSLContext.getDefault(); check(java.net.URI("https://www.googleapis.com/").toURL().openConnection() is javax.net.ssl.HttpsURLConnection) }
    if (Host.linux) step("fonts and licences") { check(Windows::class.java.getResource("/LICENSES-linux.txt") != null); listOf(FONT_TEXT, FONT_HEAD).forEach { n -> listOf("Regular", "SemiBold", "Bold").forEach { w -> val f = Windows::class.java.getResourceAsStream("/fonts/${n.replace(" ", "")}-$w.ttf")!!.use { org.jetbrains.skia.FontMgr.default.makeFromData(org.jetbrains.skia.Data.makeFromBytes(it.readBytes()))!! }; val no = "ăâîșțĂÂÎȘȚéöß„”“’–−×°•…€%".filter { c -> f.getUTF32Glyph(c.code) == 0.toShort() && !(c == '−' && n == FONT_TEXT) /* taken from another font */ }; check(no.isEmpty()) { "$n $w lacks $no" } } } }
    step("changelog and icon") { check(Windows::class.java.getResource("/CHANGELOG.md") != null && Windows::class.java.getResource("/icon.png") != null) }; out.append("Connect with Google: ${if (GoogleApp.now != null) "yes" else "no"}\n"); out.append("from the Store: ${Windows.store}, data in ${HOME.path.substringAfterLast('\\')}\n"); scope.cancel(); File(dir, "selftest.txt").writeText(out.toString()); return ok }
