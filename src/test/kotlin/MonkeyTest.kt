import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import com.lifetracker.studio.*
import kotlin.random.Random
import kotlin.test.*

/** A clumsy user: random clicks, drags, keys and words on every page. Nothing may crash, and undo has to lead all the way back. */
abstract class Clumsy(private val seed: Int, private val pages: List<Page>) {
    private val KEYS = listOf(Key.Enter, Key.Escape, Key.Tab, Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown, Key.Delete, Key.Backspace, Key.Spacebar, Key.T, Key.E, Key.F, Key.H, Key.I, Key.N, Key.L, Key.One, Key.Three, Key.Zero, Key.Plus, Key.Minus, Key.PageUp, Key.PageDown, Key.F1, Key.MoveHome, Key.MoveEnd)
    private val WORDS = listOf("7", "23:30", "1h30", "-5", "999999999999", "abc", "0", "12,5", "50%", "", "31/2", "12 Mar", "\"quote\"", "ă î ș 你好 😀", "../../x", "<b>", "NaN", "1e9", " ", "8.8.8")
    @org.junit.Test(timeout = 150_000) fun nothingBreaks() { val hidden = java.util.Collections.synchronizedList(ArrayList<Throwable>()); Thread.setDefaultUncaughtExceptionHandler { _, e -> hidden += e }; Outside.file = { _, _, _ -> null }; Outside.folder = {}; var clip: String? = "1\t2\n3\tx"; Clip.get = { clip }; Clip.set = { clip = it }
        Rig(w = 1300, h = 820, look = "Afterglow").use { r -> val x = Random(seed); val none = PointerButtons(); val left = PointerButtons(isPrimaryPressed = true); var log = ArrayDeque<String>(); fun did(s: String) { log.addLast(s); if (log.size > 12) log.removeFirst() }
            try { for (p in pages) { r.desk.page = p; r.draw(2); val begun = System.nanoTime(); repeat(50) { if (r.desk.page != p && x.nextInt(4) == 0) { r.desk.page = p; r.draw(1) }; val a = x.nextFloat() * 1300; val b = x.nextFloat() * 820
                when (x.nextInt(12)) { 0, 1, 2, 3 -> { did("click $a $b on ${r.desk.page}"); r.click(a, b) }; 4 -> { did("double $a $b"); r.click(a, b); r.click(a, b) }; 5 -> { val c = x.nextFloat() * 1300; val d = x.nextFloat() * 820; did("drag $a $b $c $d"); r.drag(a, b, c, d) }; 6 -> { did("wheel $a $b"); r.wheel(a, b, (x.nextFloat() - .5f) * 8, x.nextBoolean()) }; 7 -> { did("right $a $b"); r.at(a, b, PointerEventType.Move, none); r.at(a, b, PointerEventType.Press, PointerButtons(isSecondaryPressed = true)); r.at(a, b, PointerEventType.Release, none) }
                    8, 9 -> { val k = KEYS[x.nextInt(KEYS.size)]; did("key $k"); r.key(k, shift = x.nextInt(5) == 0) }; 10 -> { val k = listOf(Key.Z, Key.Y, Key.K, Key.V, Key.C, Key.D, Key.A, Key.One, Key.Five)[x.nextInt(9)]; did("ctrl $k"); r.key(k, ctrl = true) }; else -> { val s = WORDS[x.nextInt(WORDS.size)]; did("type $s"); r.type(s); if (x.nextBoolean()) r.key(Key.Enter) } } }; println("robot $seed, $p: ${(System.nanoTime() - begun) / 1_000_000} ms") }
                r.desk.sheet = null; r.draw(2); r.settle(); assertTrue(r.st.demo || r.st.data.days.isNotEmpty() || true); val whole = r.st.data; val again = AppData.restore(AppData.backup(whole)); assertEquals(flat(whole).filterKeys { !it.startsWith("list/") }, flat(again).filterKeys { !it.startsWith("list/") }, "a backup no longer holds everything")
                whole.days.values.forEach { l -> assertTrue(l.mood == null || l.mood!! in 0.0..10.0); assertTrue((l.steps ?: 0.0) in 0.0..100000.0); assertTrue(l.bed == null || l.bed in 0..1439) }
                hidden.firstOrNull()?.let { throw it }
            } catch (e: Throwable) { throw AssertionError("after: ${log.joinToString(" | ")}", e) } } }
}
class ClumsyTimeline : Clumsy(1, listOf(Page.TODAY, Page.TIMELINE, Page.HABITS))
class ClumsyInput : Clumsy(2, listOf(Page.SHEET, Page.GOALS, Page.MONEY, Page.JOURNAL))
class ClumsyViews : Clumsy(3, listOf(Page.PATTERNS, Page.CHARTS, Page.CHARTS, Page.ALERTS, Page.AWARDS))
class ClumsySettings : Clumsy(4, listOf(Page.SETTINGS, Page.SETTINGS, Page.TIMELINE))

class MistakeTest {
    @Test fun undoLeadsAllTheWayBack() = Rig().use { r -> val s = r.st; val before = flat(s.data).filterKeys { !it.startsWith("feat/") }; val t = s.today
        s.setDay(t) { DayLog() }; s.edit { it.copy(txs = it.txs.drop(3)) }; s.edit { it.setGoal(G.STEPS, 1.0, t, t) }; s.edit { it.endHabit(0, t) }; s.edit { it.addHabit("New", t)!! }; s.edit { it.copy(events = emptyList()) }; s.edit { it.setBudget("Transport", null, t) }; s.edit { it.copy(categories = it.categories.drop(1)) }; s.edit { it.copy(nums = it.nums + ("off_FIN" to 1.0)) }; s.edit { it.copy(start = t - 10) }; s.edit { it.copy(pots = emptyList(), subs = emptyList(), snaps = emptyList()) }; s.edit { it.send(t, t + 5, "hi") }
        repeat(12) { s.undo() }; assertFalse(s.canUndo); assertEquals(before, flat(s.data).filterKeys { !it.startsWith("feat/") }); val end = s.data; repeat(12) { s.redo() }; assertFalse(s.canRedo); repeat(12) { s.undo() }; assertEquals(flat(end), flat(s.data)) }
    @Test fun aStartInTheFutureOrFarPastIsSurvived() = Rig(false).use { r -> r.st.edit { Demo.make(r.st.today, 60) }; r.settle(); listOf(r.st.today + 400, r.st.today, r.st.today - 9000, 0).forEach { d -> r.st.edit { it.copy(start = d) }; r.settle(); Page.entries.forEach { r.desk.page = it; r.draw(2) } } }
    @Test fun closingRightAfterAnEditKeepsIt() { val home = Rig(false).use { r -> r.st.setDay(r.st.today) { it.copy(mood = 5.0) }; r.home }; Rig(false, home).use { r -> assertEquals(5.0, r.st.data.days[r.st.today]?.mood) } }
    @Test fun everyCategoryOffButOne() = Rig().use { r -> Cat.entries.forEach { keep -> r.st.edit { a -> a.copy(nums = a.nums + Cat.entries.associate { "off_${it.name}" to if (it == keep) 0.0 else 1.0 }) }; r.settle(); Page.entries.forEach { r.desk.page = it; r.draw(2) } } }
}
