import androidx.compose.ui.input.key.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

class ReviewTest {
    @Test fun movesTellWhatChanged() { val t = day(2028, 3, 12); val r = java.util.Random(4); val a = AppData(start = t - 89, days = (0..89).associate { t - it to DayLog(steps = (if (it < 7) 12000.0 else 8000.0) + r.nextInt(1500), phone = (if (it < 7) 300 else 200) + r.nextInt(30), water = 2000.0 + r.nextInt(400), mood = 7.0) }); val m = moves(Shelf(Snap(a, t)), weekOf(t)); assertEquals("S:STEPS", m.first().s.key); assertEquals("S:SCREEN", m.last().s.key); assertTrue(m.first().size > 0 && m.last().size < 0); assertTrue(m.none { it.s.key == "S:MOOD" }) }
    @Test fun weeksAndMonths() { assertEquals(day(2026, 12, 28)..day(2027, 1, 3), weekOf(day(2027, 1, 1))); assertEquals(day(2028, 2, 1)..day(2028, 2, 29), monthOf(day(2028, 2, 14))) }
    @Test fun opensOnRAndWorksEmpty() { Rig().use { r -> r.key(Key.R); assertEquals(Sheet.REVIEW, r.desk.sheet); r.draw(4); Thread.sleep(400); r.draw(3); r.key(Key.Escape); assertNull(r.desk.sheet) }; Rig(false).use { r -> r.desk.sheet = Sheet.REVIEW; r.draw(4) } }
}
