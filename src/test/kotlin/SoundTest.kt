import com.lifetracker.app.engine.Snd
import com.lifetracker.studio.*
import kotlin.test.*

/** Sounds start when they are asked for, also while others are still playing. They used to wait in a queue: 1.7 seconds at the end of a day, 1.8 at a landing. */
class SoundTest {
    /** Asks for sounds at their times and says how many milliseconds late the latest one started. The pretended speaker takes as long as the sound is. */
    private fun latest(l: List<Pair<Long, Pair<Snd, Int>>>): Long { val old = Sound.speaker; val began = java.util.Collections.synchronizedList(ArrayList<Pair<Int, Long>>()); Sound.speaker = { b, _ -> began += b.size to System.nanoTime(); Thread.sleep(b.size / 88L) }
        try { val asked = ArrayList<Long>(); val t0 = System.nanoTime(); l.forEach { (at, s) -> while ((System.nanoTime() - t0) / 1_000_000 < at) Thread.sleep(1); asked += System.nanoTime(); Sound.real(s.first, s.second, .5f) }; val end = System.nanoTime() + 5_000_000_000; while (began.size < l.size && System.nanoTime() < end) Thread.sleep(2); assertEquals(l.size, began.size, "every sound is heard"); return asked.zip(began.map { it.second }.sorted()).maxOf { (a, b) -> (b - a) / 1_000_000 } } finally { Sound.speaker = old } }
    /** A computer that does something else in between may be slow once, but not three times. */
    private fun onTime(what: String, l: List<Pair<Long, Pair<Snd, Int>>>) { val tries = ArrayList<Long>(); repeat(3) { tries += latest(l); if (tries.last() <= 60) return; Thread.sleep(4000) }; fail("$what: $tries ms late") }
    @Test fun theEndOfADay() { Sound.warm().join(); onTime("the end of a day", (0..6).map { it * 150L to (Snd.STEP to it) } + (1230L to (Snd.DONE to 0)) + (1730L to (Snd.LEVEL to 0))) }
    @Test fun aLanding() { Sound.warm().join(); onTime("a landing", listOf(0L to (Snd.LAND to 0), 1200L to (Snd.LEVEL to 0))) }
    @Test fun aLaunch() { Sound.warm().join(); onTime("a launch", listOf(0L to (Snd.BEEP to 3), 1000L to (Snd.BEEP to 2), 2000L to (Snd.BEEP to 1), 3000L to (Snd.BEEP to 0), 3000L to (Snd.ROAR to 0))) }
}
