import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import com.lifetracker.studio.*
import org.json.JSONObject
import java.io.File
import java.net.InetAddress
import java.util.concurrent.*
import kotlin.test.*

class StudioTest {
    private val today = day(2028, 3, 1)
    private fun ms(f: () -> Unit): Long { val t = System.nanoTime(); f(); return (System.nanoTime() - t) / 1_000_000 }
    private fun scores(a: AppData) = Engine(a, today).let { e -> (e.stat + e.met).map { it.toList() } }

    @Test fun phoneBackupKeepsEveryScore() {
        val a = Demo.make(today, 400); val b = AppData.restore(AppData.backup(a)); val f = File.createTempFile("studio", ".db").apply { delete(); deleteOnExit() }
        Db(f).use { it.save(AppData(), b) }
        Db(f).use { db -> val c = db.read().data; assertEquals(b.days, c.days); assertEquals(b.txs.toSet(), c.txs.toSet()); assertEquals(scores(a), scores(c))
            val gone = c.days.keys.first(); val d = c.copy(days = c.days - gone, txs = c.txs.drop(1), nums = c.nums + ("cup" to 300.0)); db.save(c, d); val r = db.read().data
            assertFalse(gone in r.days); assertEquals(c.txs.size - 1, r.txs.size); assertEquals(300.0, r.nums["cup"]) }
    }
    @Test fun theVeryFirstEditIsSaved() { val home = Rig(false).use { r -> r.st.edit { it.copy(prefs = it.prefs + ("name" to "Ana")) }; Thread.sleep(500); r.home }; val again = Rig(false, home).use { r -> assertEquals("Ana", r.st.data.name); r.st.setDay(r.st.today) { it.copy(mood = 7.0) }; Thread.sleep(500); r.home }; Rig(false, again).use { r -> assertEquals(7.0, r.st.data.days[r.st.today]?.mood) } }
    /** Small words in the colour of a category or a result, in every theme. */
    @Test fun colouredWordsAreReadable() { (PRESETS + PHONE_THEMES).forEach { t -> (t.cats + t.levels + t.accent).forEach { c -> assertTrue(contrast(t.words(c), t.panel) >= 4.45f, "${t.name}: ${contrast(t.words(c), t.panel)}") } }; val t = PRESETS[0]; assertEquals(t.ink, t.words(t.ink)) }
    @Test fun themesSurviveAFile() { (PRESETS + PHONE_THEMES).forEach { assertEquals(it, Theme.of(JSONObject(it.json().toString()))); assertTrue(it.problems().isEmpty(), "${it.name}: ${it.problems()}") }; PRESETS.forEach { assertTrue(contrast(it.ink, it.panel) >= 7, it.name); assertTrue(contrast(it.dim, it.panel) >= 4.5, "${it.name} dim ${contrast(it.dim, it.panel)}"); it.cats.forEach { c -> assertTrue(contrast(c, it.panel) >= 3, "${it.name} ${c.hex()} ${contrast(c, it.panel)}") } } }

    private val here = InetAddress.getLoopbackAddress()
    @Test fun pairThenTalk() {
        val keys = ConcurrentHashMap<String, ByteArray>(); val shown = LinkedBlockingQueue<String>(); val heard = LinkedBlockingQueue<String>()
        LanHost("pc", { keys[it] }, 0, here) { l -> if (l.pairing) { shown.add(l.digits); keys[l.peer] = l.confirm() } else { heard.add(l.read()); l.send("got it") } }.use { h ->
            assertFails { Wire.call("127.0.0.1", h.port, "phone", null) } // pairing is closed
            assertNull(findHost(null, 900, h.port, listOf(here)))
            h.pairing = true; val at = assertNotNull(findHost(null, 2500, h.port, listOf(here))); assertEquals("pc", at.third)
            val key = Wire.call("127.0.0.1", at.second, "phone", null).use { assertEquals(shown.take(), it.digits); assertEquals(6, it.digits.length); it.confirm() }; h.pairing = false
            Thread.sleep(100); val big = AppData.backup(Demo.make(today, 1826)); assertContentEquals(key, keys["phone"])
            Wire.call("127.0.0.1", h.port, "phone", key).use { l -> println("SYNC five years, ${big.length / 1024} KB: ${ms { l.send(big); assertEquals("got it", l.read()) }} ms") }
            assertEquals(big, heard.take())
            assertFails { Wire.call("127.0.0.1", h.port, "phone", ByteArray(32)).use { it.send("x"); it.read() } } // wrong key
            assertFails { Wire.call("127.0.0.1", h.port, "stranger", key).use { it.send("x"); it.read() } }
            assertTrue(heard.isEmpty())
        }
    }
}
