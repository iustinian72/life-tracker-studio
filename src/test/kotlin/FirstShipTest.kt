import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toArgb
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.*

/** The ship everybody starts with, and the colours people give to theirs. */
class FirstShipTest {
    private fun grid(hull: Int, parts: Int = 10, coat: Livery = Livery(), turn: Float = -1.05f, fire: Float = 0f) = shipGrid(ShipView(), ShipLook(hull, parts), 90, 116, turn, coat = coat, fire = fire).copyOf()
    /** From the first day it is a ship and no cone: it has a window, and it fills its picture. */
    @Test fun itIsAShipFromTheFirstDay() { val p = grid(0, 1); val full = p.count { it != 0 }; assertTrue(full > 1100, "$full"); assertTrue(p.count { it == 0xFF3AA0E0.toInt() || it == 0xFF8AD8FF.toInt() || it == 0xFF1F5F9A.toInt() } > 12, "the window"); for (k in 0..11) assertTrue(grid(0, 1, turn = k * .52f).count { it != 0 } > 800, "from every side") }
    /** Every part that is earned can be seen. */
    @Test fun everyPartShows() { for (n in 2..10) assertFalse(grid(0, n - 1).contentEquals(grid(0, n)) && grid(0, n - 1, turn = .4f).contentEquals(grid(0, n, turn = .4f)), "part $n") }
    /** The colours somebody chose are on all 24, and nothing else changes: the outline, the window and the engine stay. */
    @Test fun theColoursStayOnEveryShip() { val c = Livery(5, 8); for (h in 0..23) { val was = grid(h); val now = grid(h, coat = c); assertTrue(was.indices.all { (was[it] == 0) == (now[it] == 0) }, "ship $h keeps its shape"); val other = was.indices.count { was[it] != now[it] }.toDouble() / was.count { it != 0 }; assertTrue(other > .18, "ship $h: only $other is painted. Did the engine change its colours? See BUILT in FirstShip.kt") } }
    @Test fun withoutAChoiceShipsAreAsBuilt() { for (h in 1..23) assertContentEquals(ShipView().pixels(90, 116, ShipLook(h, 10), -1.05f), grid(h), "ship $h") }
    @Test fun theEngineBurns() = assertTrue(grid(0, fire = 1f).count { it != 0 } > grid(0).count { it != 0 } + 30)
    /** They are kept with the data, so a backup and the phone have them too, and undo takes them back. */
    @Test fun coloursAreKept() { val home = Rig(false).use { r -> r.st.edit { it.paint(Livery.BODY, "3").paint(Livery.NAME, "Comet") }; r.settle(); assertEquals(Livery(3, null, "Comet"), Livery.now); r.st.undo(); r.settle(); assertEquals(Livery(), Livery.now); r.st.redo(); r.settle(); Thread.sleep(400); r.home }; Rig(false, home).use { r -> assertEquals(Livery(3, null, "Comet"), Livery.of(r.st.data.prefs)); val a = AppData.restore(AppData.backup(r.st.data)); assertEquals("3", a.prefs[Livery.BODY]); r.desk.sheet = Sheet.PAINT; r.draw(4); r.st.factory(); r.settle(); assertEquals(Livery(), Livery.now, "gone after starting over") } }
    @Test fun nonsenseIsIgnored() { assertEquals(Livery(), Livery.of(mapOf(Livery.BODY to "99", Livery.TRIM to "blue"))); assertEquals(20, Livery.of(mapOf(Livery.NAME to "x".repeat(300))).name.length) }
    /** A picture to look at: build/first-ship.png */
    @Test fun sheet() { val w = 150; val h = 190; val l = listOf(ShipLook(0, 1) to Livery(), ShipLook(0, 1) to Livery(5, 8), ShipLook(0, 1) to Livery(3, 4), ShipLook(0, 3) to Livery(6, 2), ShipLook(0, 5) to Livery(9, 1), ShipLook(0, 10) to Livery(), ShipLook(1, 1) to Livery(5, 8), ShipLook(2, 3) to Livery(3, 4), ShipLook(6, 10) to Livery(6, 2), ShipLook(15, 10) to Livery(5, 8), ShipLook(19, 10) to Livery(8, 2), ShipLook(22, 10) to Livery(7, 8)); val o = IntArray(w * 6 * h * 2) { Hue.BARS.toArgb() }; l.forEachIndexed { i, (s, c) -> val p = shipGrid(ShipView(), s, w, h, -1.05f, lean = if (i % 2 == 0) 0f else .3f, coat = c); for (y in 0 until h) for (x in 0 until w) if (p[y * w + x] != 0) o[(i / 6 * h + y) * w * 6 + i % 6 * w + x] = p[y * w + x] }
        File("build").mkdirs(); File("build/first-ship.png").writeBytes(org.jetbrains.skia.Image.makeFromBitmap(pixelPicture(o, w * 6, h * 2).asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes) }
}
