import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import java.io.File
import kotlin.test.*

/** The page for a doctor, drawn as it is printed. */
class VisitPageTest {
    @Test fun page() { val t = day(2027, 6, 30); val a = Demo.make(t, 200).copy(prefs = mapOf("name" to "Ana Popescu"), events = listOf(Event(type = "Illness", name = "Flu", start = t - 20, end = t - 16)), trackers = listOf(Tracker("h", "Headache", "yes", good = -1), Tracker("s", "Stress", "scale", good = -1, zero = false))).let { x -> x.copy(days = x.days.mapValues { (d, l) -> l.track("h", if (d % 6 == 0) 1.0 else 0.0).track("s", 2.0 + (d * 7) % 6) }) }; val sn = Snap(a, t); val f = File("build/visit").apply { mkdirs() }
        for ((n, days, ask) in listOf(Triple("a", 30, listOf("Why am I so tired after lunch?", "Is it normal that I wake up at five?")), Triple("b", 90, emptyList()))) { val v = Visit(sn, days, emptySet(), ask); assertTrue(v.enough); var pdf: ByteArray? = null; val s = Stage(100, 100) { Themed(PRESETS[0]) { val k = cardKit(lookOf(sn), 80.0); androidx.compose.foundation.Canvas(Modifier.size(10.dp)) { }; if (pdf == null) pdf = visitPdf { visitPage(v, a.name, k) } } }; s.render(0); s.close(); File(f, "$n.pdf").writeBytes(pdf!!); val at = String(pdf!!, Charsets.ISO_8859_1); assertTrue(at.startsWith("%PDF")); val j = at.indexOf("stream\n") + 7; File(f, "$n.jpg").writeBytes(pdf!!.copyOfRange(j, at.indexOf("\nendstream", j))) } }
}
