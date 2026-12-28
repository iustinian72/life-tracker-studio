import androidx.compose.ui.input.key.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

class SheetTest {
    private fun sheet(f: (Rig) -> Unit) = Rig().use { r -> var clip: String? = null; Clip.get = { clip }; Clip.set = { clip = it }; r.desk.page = Page.SHEET; r.draw(4); f(r) }
    @Test fun typingFillsAndMovesDown() = sheet { r -> val t = r.st.today; repeat(3) { r.key(Key.DirectionUp) }; repeat(2) { r.key(Key.DirectionRight) }
        r.type("7"); r.type("500"); r.key(Key.Enter); assertEquals(7500.0, r.st.data.days[t - 3]!!.steps); r.type("8"); r.key(Key.Escape); assertNotEquals(8.0, r.st.data.days[t - 2]?.steps); r.key(Key.Delete); assertNull(r.st.data.days[t - 2]?.steps) }
    @Test fun copyPasteAndFillDown() = sheet { r -> val t = r.st.today; repeat(2) { r.key(Key.DirectionRight) }; r.key(Key.C, ctrl = true); assertEquals("%.0f".format(r.st.data.days[t]!!.steps), Clip.get())
        repeat(4) { r.key(Key.DirectionUp) }; Clip.set("1000\t45\n2000\t0:50\n3000\tzebra"); r.key(Key.V, ctrl = true); val d = r.st.data.days; assertEquals(listOf(1000.0, 2000.0, 3000.0), (4 downTo 2).map { d[t - it]!!.steps }); assertEquals(listOf(45, 50), (4 downTo 3).map { d[t - it]!!.workoutMin })
        r.key(Key.Z, ctrl = true); assertNotEquals(1000.0, r.st.data.days[t - 4]!!.steps)
        r.key(Key.DirectionUp); Clip.set("4321"); r.key(Key.V, ctrl = true); r.key(Key.DirectionDown, shift = true); r.key(Key.D, ctrl = true); }
    @Test fun badValuesAreNotKept() = sheet { r -> r.key(Key.DirectionRight); val was = r.st.data; r.type("9"); r.type("9:99"); r.key(Key.Enter); assertSame(was, r.st.data) }
    @Test fun columnsReadBackTheirText() { val a = Demo.make(day(2028, 3, 1), 60); val c = columns(a, day(2028, 3, 1)); assertTrue(c.count { it.tick } == 6); a.days.values.forEach { l -> assertEquals(l.copy(note = l.note.replace('\n', ' ')), c.fold(l) { x, k -> k.read(k.text(l))!!(x) }.copy(run = l.run, workout = l.workout)) } }
}
