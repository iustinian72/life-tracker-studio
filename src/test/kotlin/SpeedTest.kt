import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import kotlin.test.*

/** Measures, so it runs alone: gradle test -Ponly=SpeedTest */
class SpeedTest {
    private val today = day(2028, 3, 1)
    private fun ms(f: () -> Unit): Double { val t = System.nanoTime(); f(); return (System.nanoTime() - t) / 1e6 }
    private fun best(f: () -> Unit) = (1..4).minOf { ms(f) }

    /** What one tick costs after one, five and ten years. */
    @Test fun speed() { listOf(365, 1826, 3652).forEach { n -> val a = Demo.make(today, n); repeat(2) { Snap(a, today).also { it.w.open; it.ins.topLaws; it.wins } }
        val l = a.days.getValue(today - 1); val e = Engine(a, today); val s = Snap(a, today); val text = AppData.backup(a); val b = a.copy(days = a.days + (today to l.copy(mood = 9.0)))
        val rows = listOf<Pair<String, () -> Unit>>(
            "scores" to { Engine(a, today) }, "laws" to { Insights(e).topLaws }, "forecasts" to { Forecasts(e).all }, "alerts" to { Watch(e, s.ins, s.fc, s.money, s.plan).open }, "money" to { Plan(Money(e)) }, "awards" to { wins(Snap(a, today).also { it.w.open; it.ins.topLaws }) },
            "all" to { Snap(a, today).also { it.w.open; it.ins.topLaws; it.wins } }, "what-if" to { whatIf(a, today, l) }, "levels" to { Levels(s) }, "hours" to { Hours(s) }, "month" to { Recap(s, today - 30, today) }, "year" to { Recap(s, today - 365, today) },
            "backup" to { AppData.backup(a) }, "restore" to { AppData.restore(text) }, "good copy" to { GoodCopy.read(text, a, 0L) }, "sync flat" to { flat(a) }, "sync diff" to { changes(a, b) }, "journal" to { Diary.entries(a) })
        println("SPEED $n days, ${a.txs.size} purchases, ${text.length / 1024} KB: " + rows.joinToString { (k, f) -> "$k ${"%.1f".format(java.util.Locale.ROOT, best(f))}" }) } }

    /** Which achievements take longest to check after five years. */
    @Test fun awards() { val a = Demo.make(today, 1826).copy(feats = emptyMap()); repeat(2) { earned(Deeds(Snap(a, today))) }; val sn = Snap(a, today); sn.w.open; sn.ins.topLaws; val d = Deeds(sn)
        println("SPEED ready: words ${"%.1f".format(java.util.Locale.ROOT, ms { d.words })}, flights ${"%.1f".format(java.util.Locale.ROOT, ms { sn.conquests.forEach { sn.flight(it) } })}, levels ${"%.1f".format(java.util.Locale.ROOT, ms { sn.levels })}, hours ${"%.1f".format(java.util.Locale.ROOT, ms { d.flown })}")
        val l = FEATS.distinctBy { System.identityHashCode(it.have) }.map { it.id to ms { d.got(it) } }.sortedByDescending { it.second }; println("SPEED awards: ${l.size} checks, ${"%.1f".format(java.util.Locale.ROOT, l.sumOf { it.second })} ms: " + l.take(40).joinToString { "${it.first} ${"%.1f".format(java.util.Locale.ROOT, it.second)}" }) }
}
