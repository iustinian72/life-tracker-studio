import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import com.lifetracker.studio.*
import org.json.JSONObject
import java.net.InetAddress
import kotlin.test.*

/** The desktop's real store and listener, with a stand-in for the phone. */
class LinkTest {
    private val here = InetAddress.getLoopbackAddress(); private fun wait(f: () -> Boolean) { val end = System.nanoTime() + 50_000_000_000; while (!f() && System.nanoTime() < end) Thread.sleep(15); assertTrue(f()) }
    private class Handy(a: AppData) { val side = Side2(a, HashMap(), 0, "ph"); var key: ByteArray? = null; var since = 0L; var acked = 0L; var first = true
        fun pair(port: Int): String { val w = Wire.call("127.0.0.1", port, "ph", null); return w.use { val d = it.digits; key = it.confirm(); it.send(JSONObject().put("name", "Test phone").toString()); JSONObject(it.read()).getString("name"); d } }
        fun meet(port: Int) { Wire.call("127.0.0.1", port, "ph", key).use { w -> w.send(side.ask(since, acked, first, "merge", "Test phone", System.currentTimeMillis()).toString()); val r = JSONObject(w.read()); assertFalse(r.has("error")); side.take(r, "pc", System.currentTimeMillis()) {}; since = r.getLong("top"); acked = r.getLong("got"); first = false } } }
    @Test fun pairSyncEditBothWaysAndRestart() { var port = 0; val a = Demo.make(java.time.LocalDate.now().ep(), 30); val h = Handy(a); val t = java.time.LocalDate.now().ep()
        val home = Rig(false).use { r -> val l = PhoneLink(r.st, r.scope, 0, here); r.desk.link = l; r.desk.page = Page.SETTINGS; r.desk.settings = SetTab.PHONE; r.draw(3); l.add(); r.draw(3); port = l.openPort!!; val seen = java.util.concurrent.CompletableFuture.supplyAsync { h.pair(port) }; wait { l.digits != null }; val shown = l.digits; r.draw(3); l.say(true); assertEquals(shown, seen.get()); wait { l.phone != null && !l.adding }
            h.meet(port); wait { r.st.data.days.size == a.days.size }; assertEquals(a.days, r.st.data.days); wait { l.phone!!.last > 0 }; r.draw(3)
            r.st.setDay(t) { it.copy(mood = 9.0) }; kotlinx.coroutines.runBlocking { r.st.settle() }; Thread.sleep(60); h.side.edited(h.side.data.let { d -> d.copy(days = d.days + (t to d.days.getValue(t).copy(steps = 4321.0))) }, System.currentTimeMillis()); h.meet(port); wait { r.st.data.days[t]?.steps == 4321.0 }; assertEquals(9.0, h.side.data.days[t]!!.mood)
            r.st.undo(); r.settle(); assertEquals(4321.0, r.st.data.days[t]!!.steps); assertEquals(a.days[t]!!.mood, r.st.data.days[t]!!.mood); kotlinx.coroutines.runBlocking { r.st.settle() }; Thread.sleep(60); h.meet(port); assertEquals(a.days[t]!!.mood, h.side.data.days[t]!!.mood)
            r.st.setDay(t) { it.copy(water = 1.0) }; kotlinx.coroutines.runBlocking { r.st.settle() }; Thread.sleep(60); h.side.edited(h.side.data.let { d -> d.copy(days = d.days + (t to d.days.getValue(t).copy(water = 2.0))) }, System.currentTimeMillis()); h.meet(port); wait { r.st.data.days[t]?.water == 2.0 && r.st.lost.isNotEmpty() }; r.draw(3); r.st.bringBack(r.st.lost.single()); assertEquals(1.0, r.st.data.days[t]!!.water); kotlinx.coroutines.runBlocking { r.st.settle() }; Thread.sleep(60); l.close(); r.home }
        Rig(false, home).use { r -> val l = PhoneLink(r.st, r.scope, 0, here); assertEquals("Test phone", l.phone?.name); assertTrue(r.st.lost.isEmpty()); h.meet(l.openPort!!); assertEquals(1.0, h.side.data.days[t]!!.water); val x = flat(r.st.data); val y = flat(h.side.data); assertEquals(x.filterKeys { !it.startsWith("feat/") }, y.filterKeys { !it.startsWith("feat/") }); l.forget(); assertNull(l.openPort) } }
    @Test fun sayingNoLeavesNothing() = Rig(false).use { r -> val l = PhoneLink(r.st, r.scope, 0, here); l.add(); val f = java.util.concurrent.CompletableFuture.supplyAsync { runCatching { Handy(AppData()).pair(l.openPort!!) } }; wait { l.digits != null }; l.say(false); assertTrue(f.get().isFailure); assertNull(l.phone); l.stopAdding(); assertNull(l.openPort) }
    /** Another program holds one of the two sockets: it says so, keeps nothing open, and works once the port is free. */
    @Test fun aTakenPortIsLetGoAgain() { val u = java.net.DatagramSocket(0, here); val p = u.localPort; repeat(3) { assertTrue(runCatching { LanHost("x", { null }, p, here) {} }.isFailure) }; java.net.ServerSocket(p, 1, here).close(); u.close(); LanHost("x", { null }, p, here) {}.close(); val all = List(12) { LanHost("x", { null }, 0, here) {} }; assertEquals(12, all.map { it.port }.toSet().size); all.forEach { it.close() } }
    @Test fun wordsForPieces() { val a = Demo.make(20000, 5); assertEquals("Mood on ${Fmt.date(20000)}", named("day/20000/mood", a)); assertEquals("23:30", shown("day/1/bed", "1410")); assertEquals("nothing", shown("day/1/mood", null)); assertEquals("just now", ago(1000, 2000)); assertEquals("2 h ago", ago(0, 7_300_000)) }
}
