import com.lifetracker.studio.swapIn
import java.io.File
import kotlin.test.*

/** A backup file is the old one or the new one, never half of it. */
class SwapTest {
    @Test fun replacesWhole() { val d = File("build/swap").apply { deleteRecursively(); mkdirs() }; val f = File(d, "a b \u0219.json"); f.swapIn("one"); assertEquals("one", f.readText()); f.swapIn("two \u0219"); assertEquals("two \u0219", f.readText()); assertEquals(listOf(f.name), d.list()!!.toList()) }
    @Test fun aFailedWriteLeavesTheOldFile() { val d = File("build/swap2").apply { deleteRecursively(); mkdirs() }; val f = File(d, "x.json"); f.swapIn("good"); File(d, "x.json.part").mkdirs(); File(d, "x.json.part/in").writeText("in the way"); assertTrue(runCatching { f.swapIn("new") }.isFailure); assertEquals("good", f.readText()) }
    /** Somebody reads the file all the time while it is replaced: every read is whole. */
    @Test fun neverHalf() { val d = File("build/swap3").apply { deleteRecursively(); mkdirs() }; val f = File(d, "x.json"); val a = "a".repeat(400_000); val b = "b".repeat(400_000); f.swapIn(a); var stop = false; var bad = 0; var seen = 0; val t = kotlin.concurrent.thread { while (!stop) { val s = runCatching { f.readText() }.getOrNull() ?: continue; seen++; if (s != a && s != b) bad++ } }; repeat(60) { runCatching { f.swapIn(if (it % 2 == 0) b else a) } }; stop = true; t.join(); assertEquals(0, bad); assertTrue(seen > 0) }
}
