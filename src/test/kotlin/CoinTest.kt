import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

/** The currency on the desktop: chosen once, shown everywhere, and never changed behind anybody's back. */
class CoinTest {
    @AfterTest fun back() { Speech.pay("RON"); Speech.heard = null }
    @Test fun aClickIsEnoughAndItStays() { val home = Rig(false).use { r -> assertEquals("65 lei", Speech.say("65 lei")); r.st.setCoin("EUR"); r.settle(); assertEquals("\u20AC65", Speech.say("65 lei")); Thread.sleep(300); r.home }; Speech.pay("RON"); Rig(false, home).use { r -> r.settle(); assertEquals("EUR", r.st.data.prefs["coin"]); assertEquals("\u20AC65", Speech.say("65 lei")); r.st.setCoin("RON"); r.settle(); assertEquals("65 lei", Speech.say("65 lei")); assertEquals("RON", r.st.data.prefs["coin"], "lei are a choice too") } }
    @Test fun nobodyGuesses() = Rig(false).use { r -> r.desk.page = Page.SETTINGS; r.draw(4); assertNull(r.st.data.prefs["coin"]) }
    @Test fun alsoWithSampleData() = Rig(true).use { r -> r.st.setCoin("GBP"); r.settle(); assertEquals("\u00A365", Speech.say("65 lei")); assertTrue(r.st.demo); r.st.showSample(false); r.settle(); assertEquals("GBP", r.st.data.prefs["coin"]) }
    @Test fun noLeiLeftOnAnyPage() = Rig(true, look = "Afterglow", w = 1500, h = 1000).use { r -> r.st.setCoin("EUR"); r.settle(); val l = java.util.concurrent.ConcurrentHashMap<String, String>(); Speech.heard = l; for (p in Page.entries) { r.desk.page = p; r.draw(4) }; r.desk.page = Page.MONEY; for (t in MoneyTab.entries) { r.desk.money = t; r.draw(4) }
        assertTrue(l.values.any { "\u20AC" in it }); val bad = l.values.filter { Regex("""(?<!\p{L})(lei|leu)(?!\p{L})""", RegexOption.IGNORE_CASE).containsMatchIn(it) }; assertTrue(bad.isEmpty(), bad.take(5).toString()) }
}
