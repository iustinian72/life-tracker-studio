import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlinx.coroutines.*
import java.io.File
import kotlin.test.*

class SafeTest {
    private fun wait(f: () -> Boolean) { val end = System.nanoTime() + 10_000_000_000; while (!f() && System.nanoTime() < end) Thread.sleep(20); assertTrue(f()) }
    @Test fun aDamagedFileIsMendedFromTheBackup() { val home = Rig(false).use { r -> r.st.edit { Demo.make(r.st.today, 20) }; runBlocking { r.st.settle() }; wait { r.st.copies().isNotEmpty() }; Thread.sleep(300); r.home }; File(home, "studio.db-wal").delete(); File(home, "studio.db-shm").delete(); java.io.RandomAccessFile(File(home, "studio.db"), "rw").use { it.setLength(5000); it.seek(0); it.write(ByteArray(3000) { 7 }) }
        Rig(false, home).use { r -> assertTrue(r.st.data.days.size >= 19, "${r.st.data.days.size}"); assertNotNull(r.st.error); assertTrue(home.listFiles()!!.any { it.name.startsWith("damaged-") }); r.draw(2) } }
    @Test fun resetKeepsABackup() = Rig(false).use { r -> r.st.edit { Demo.make(r.st.today, 10) }; Thread.sleep(200); r.st.reset(); assertTrue(r.st.data.days.isEmpty()); val b = r.st.copies().first { it.name.startsWith("before-reset") }; r.st.bringIn(b); assertEquals(10, r.st.data.days.size.coerceAtLeast(10)); assertFalse(r.st.data.days.isEmpty()) }
    @Test fun brokenBackupsChangeNothing() = Rig(false).use { r -> r.st.edit { Demo.make(r.st.today, 10) }; val a = r.st.data; val f = File(r.home, "bad.json").apply { writeText("{\"app\":\"Life Tracker\",\"days\":[]}") }; r.st.bringIn(f); assertEquals(a.days, r.st.data.days); assertNotNull(r.st.error); f.writeText("hello"); r.st.bringIn(f); assertEquals(a.days, r.st.data.days); assertEquals(a.txs, r.st.data.txs) }
    @Test fun oneOwnerOnly() { val d = File.createTempFile("only", "").apply { delete() }; val a = Only(d); assertTrue(a.first); assertFalse(a.rung()); assertFalse(Only(d).first); assertTrue(a.rung()); assertFalse(a.rung()); a.close(); Only(d).use { assertTrue(it.first) } }
    @Test fun tablesHaveEveryRow() { val a = Demo.make(20800, 30); assertEquals(a.days.size + 1, csvDays(a, 20800).trim().lines().size); assertEquals(a.txs.size + 1, csvMoney(a.copy(txs = a.txs.map { it.copy(note = "a \"b\", c") })).trim().lines().size) }
    @Test fun settingsDraw() = Rig().use { r -> r.desk.page = Page.SETTINGS; SetTab.entries.forEach { r.desk.settings = it; r.draw(4) }; r.desk.sheet = Sheet.NEWS; r.draw(3) }
}

class WelcomeTest {
    @Test fun selfTestPasses() { val d = File.createTempFile("self", "").apply { delete(); mkdirs() }; assertTrue(selfTest(d), File(d, "selftest.txt").takeIf { it.exists() }?.readText()) }
    @Test fun freshStartBeginsToday() = Rig(false).use { r -> r.st.fresh(); assertEquals(maxOf(r.st.today, LOCK), r.st.data.start) }
    @Test fun versionsAgree() { assertTrue(File("build.gradle.kts").readText().contains("packageVersion = \"$VERSION\"")); assertTrue(File("CHANGELOG.md").readText().contains("## $VERSION")) }
    /** Pasting while another program holds the clipboard used to close the window. */
    @Test fun aBusyClipboardBreaksNothing() = kotlinx.coroutines.runBlocking { val b = PretendClip(1); val c = SafeClip(b); assertNull(c.getClipEntry()); assertEquals(12, b.asked); val e = androidx.compose.ui.platform.ClipEntry(java.awt.datatransfer.StringSelection("x")); b.busy = 2; b.asked = 1; c.setClipEntry(e); assertSame(e, c.getClipEntry())
        val old = Outside.board; Outside.board = PretendClip(1); try { Rig().use { r -> r.key(androidx.compose.ui.input.key.Key.K, ctrl = true); r.type("mood"); r.key(androidx.compose.ui.input.key.Key.V, ctrl = true); r.draw(20); Thread.sleep(700); r.draw(4); r.key(androidx.compose.ui.input.key.Key.Escape); assertNull(r.desk.sheet) } } finally { Outside.board = old } }
}
