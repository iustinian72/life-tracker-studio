import androidx.compose.ui.input.key.*
import com.lifetracker.studio.*
import kotlin.math.*
import kotlin.test.*

class DeskTest {
    @Test fun wheelZoomsAroundThePointer() = Rig().use { r -> val x = 900f; val w = r.desk.win; val cw = 1440 - 61 - r.desk.headers; val at = dayAt(w, x - 61 - r.desk.headers, cw)
        r.wheel(x, 300f, -1f); val n = r.desk.win; assertTrue(n.days < w.days * .9, "${n.days} of ${w.days}"); assertEquals(at, dayAt(n, x - 61 - r.desk.headers, cw), w.days * .02) }
    @Test fun dragSelectsAndEscapeClears() = Rig().use { r -> r.drag(500f, 300f, 900f, 320f); val p = assertNotNull(r.desk.pick); assertTrue(p.last - p.first in 30..60, "$p"); r.key(Key.Escape); assertNull(r.desk.pick); r.click(700f, 300f); assertEquals(1, r.desk.pick!!.count()) }
    @Test fun arrowsWalkTheDays() = Rig().use { r -> r.key(Key.T); assertEquals(r.st.today..r.st.today, r.desk.pick); r.key(Key.DirectionLeft); r.key(Key.DirectionUp); assertEquals(r.st.today - 8, r.desk.pick!!.first); r.key(Key.DirectionRight, shift = true); assertEquals(2, r.desk.pick!!.count()) }
    @Test fun tracksAreKept() { val home = Rig().use { r -> r.desk.arrange(LANES); r.desk.toggle("S:WATER"); r.desk.move("S:WATER", -2); r.desk.lane("S:WATER") { it.copy(trace = Trace.DOTS, tint = 3, over = "S:MOOD") }; r.desk.toggle("S:MOOD"); r.draw(); Thread.sleep(150); assertFalse(r.desk.lanes.any { it.key == "S:MOOD" }); r.home }
        Rig(false, home).use { r -> val l = r.desk.lanes.first { it.key == "S:WATER" }; assertEquals(Lane("S:WATER", trace = Trace.DOTS, tint = 3, over = "S:MOOD"), l); assertTrue(r.desk.lanes.first().pin); assertTrue(r.st.demo) } }
    @Test fun everyTrackDrawsAtEveryZoom() = Rig().use { r -> val s = r.st.shelf!!; assertTrue(s.keys.size > 35, "${s.keys.size}"); s.keys.forEach { assertNotNull(s[it], it) }
        Trace.entries.forEach { k -> r.desk.arrange(s.keys.map { Lane(it, 40f, k) }); listOf(3.0, 40.0, 390.0, 5000.0).forEach { n -> r.desk.look(Win(r.st.today - n, r.st.today + n * .1)); r.draw(1) } } }
    @Test fun windowStaysInside() = Rig().use { r -> repeat(40) { r.desk.look(r.desk.win.zoom(.5, r.st.today.toDouble())) }; assertEquals(1.0, r.desk.win.days, 1e-6); repeat(60) { r.desk.look(r.desk.win.zoom(2.0, 0.0)) }; assertTrue(r.desk.win.from >= r.desk.low - 1e-6 && r.desk.win.to <= r.desk.high + 1e-6) }
}
