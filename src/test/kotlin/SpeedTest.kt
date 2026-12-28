import com.lifetracker.app.engine.*
import kotlin.test.*

/** Measures, so it runs alone: gradle test -Ponly=SpeedTest */
class SpeedTest {
    private val today = day(2028, 3, 1)
    private fun ms(f: () -> Unit): Long { val t = System.nanoTime(); f(); return (System.nanoTime() - t) / 1_000_000 }

    @Test fun speed() { listOf(365, 1826).forEach { n -> val a = Demo.make(today, n); repeat(2) { Snap(a, today).also { it.w.open; it.ins.topLaws } }
        fun best(f: () -> Unit) = (1..3).minOf { ms(f) }
        val l = a.days.getValue(today - 1)
        println("SPEED $n days: scores ${best { Engine(a, today) }} ms, laws ${Engine(a, today).let { e -> best { Insights(e).topLaws } }} ms, forecasts ${Engine(a, today).let { e -> best { Forecasts(e).all } }} ms, all ${best { Snap(a, today).also { it.w.open; it.ins.topLaws } }} ms, what-if ${best { whatIf(a, today, l) }} ms") } }
}
