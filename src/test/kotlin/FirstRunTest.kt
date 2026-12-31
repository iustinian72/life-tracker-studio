@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlinx.coroutines.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.*

/** The first minutes of somebody who has never seen it: a fresh folder, every step of the setup, then every page while it is still empty. Pictures in build/first. */
class FirstRunTest {
    @Test fun firstMinutes() { val dir = File("build/first").apply { deleteRecursively(); mkdirs() }; val scope = CoroutineScope(Dispatchers.Unconfined); val st = Store(File(dir, "home"), scope) { java.time.LocalDate.of(2027, 6, 12) }; fun wait() { val end = System.nanoTime() + 10_000_000_000; while (st.snap?.data !== st.data && System.nanoTime() < end) Thread.sleep(20); assertNotNull(st.snap) }
        wait(); val desk = Desk(st, scope).also { it.roam = Roam.OFF }; var n = 0
        val s = Stage(1440, 900) { Themed(st.theme) { Studio(st, desk) { null } } }; var t = 0L
        fun draw(k: Int) = repeat(k) { t += 100_000_000; s.render(t) }
        fun shot(name: String) { draw(6); Thread.sleep(400); draw(22); File(dir, "%02d-%s.png".format(n++, name)).writeBytes(s.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes) }
        fun key(k: Key) { s.scene.sendKeyEvent(KeyEvent(k, KeyEventType.KeyDown)); s.scene.sendKeyEvent(KeyEvent(k, KeyEventType.KeyUp)); draw(4) }
        try { shot("welcome"); for (i in 1..WELCOME_STEPS) { key(Key.Enter); shot("step$i") }; st.welcome(); st.fresh(); wait(); desk.page = Page.TODAY; shot("today"); for (p in listOf(Page.LOG, Page.MONEY, Page.HABITS, Page.GOALS, Page.TRENDS, Page.MOONSHOT)) { desk.page = p; shot(p.label.lowercase()) }
            desk.page = Page.SETTINGS; desk.settings = SetTab.APP; shot("settings"); st.showSample(true); wait(); desk.page = Page.TODAY; shot("sample"); desk.page = Page.GOALS; shot("sample-goals") } finally { s.close(); st.close(); scope.cancel() } }
}
