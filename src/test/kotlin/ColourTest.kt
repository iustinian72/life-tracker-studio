import androidx.compose.ui.graphics.Color
import com.lifetracker.app.engine.Cat
import com.lifetracker.studio.*
import java.io.File
import kotlin.test.*

/** Every colour in one place. */
class ColourTest {
    /** Colours that were typed into a page before there was one place for them. A number here may only get smaller. Pictures of ships, planets and animals have colours of their own. */
    private val OLD = mapOf("Bits.kt" to 1, "Cards.kt" to 4, "CatCard.kt" to 1, "Emblem.kt" to 10, "Finale.kt" to 2, "FlightPage.kt" to 11, "FocusBoard.kt" to 27, "FocusPage.kt" to 21, "Fx.kt" to 4, "LabArt.kt" to 2, "LabRoom.kt" to 3, "LabShow.kt" to 4, "LockIn.kt" to 8, "Look.kt" to 1, "MoneyPlan.kt" to 14, "MoonDeck.kt" to 2, "MoonShow.kt" to 1, "Night.kt" to 5, "Parade.kt" to 28, "PetRoom.kt" to 2, "Pixels.kt" to 3, "ProfilePage.kt" to 3, "Reel.kt" to 1, "Rocket.kt" to 78, "Scenery.kt" to 4, "SportPick.kt" to 1, "VisitPage.kt" to 4, "WarPlan.kt" to 9)
    private val TYPED = Regex("""0x[0-9A-Fa-f]{8}\b|Color\(\s*0x""")
    /** The places where colours live: the themes, and the ones that came from the phone. */ private val HOME = setOf("Theme.kt", "Phone.kt")
    @Test fun noNewColoursAreTypedIn() { val now = File("src/main/kotlin/studio").listFiles()!!.filter { it.extension == "kt" && it.name !in HOME }.associate { f -> f.name to TYPED.findAll(f.readText()).count() }.filterValues { it > 0 }
        val more = now.filter { (f, n) -> n > (OLD[f] ?: 0) }; assertTrue(more.isEmpty(), "New colours were typed in. Take one from the theme (th) or from Hue in Theme.kt: " + more.entries.joinToString { "${it.key} ${it.value}, allowed ${OLD[it.key] ?: 0}" })
        val less = OLD.filter { (f, n) -> (now[f] ?: 0) < n }; assertTrue(less.isEmpty(), "Well done, there are fewer now. Lower the numbers in ColourTest: " + less.keys.joinToString { "$it ${now[it] ?: 0}" }) }
    /** Night has exactly the values both apps agreed on. */
    @Test fun nightIsAsAgreed() { val t = PRESETS[0]; assertEquals("Night", t.name); fun same(hex: Long, c: Color) = assertEquals(Color(hex), c)
        same(0xFF0D1424, t.bg); same(0xFF090E1A, t.bars); same(0xFF0D121C, t.panel); same(0xFF182237, t.sunk); same(0xFF2A3550, t.line); same(0xFFF3F5FA, t.ink); same(0xFF8E98AC, t.dim); same(0xFFFF6A3D, t.accent); same(0xFF1B0A03, t.onAccent)
        mapOf(Cat.FIN to 0xFFFFD22D, Cat.HEALTH to 0xFF8D53FB, Cat.NUTR to 0xFF6BC273, Cat.PROD to 0xFF35A7FE, Cat.MOOD to 0xFFF43F4E, Cat.SCREEN to 0xFFD0D7E8, Cat.HABITS to 0xFFF859C2).forEach { (c, x) -> same(x, t.cat(c)) }; assertEquals(Color(0xFF35D07F), t.good); assertEquals(Color(0xFFFFB02E), t.missing) }
    /** Lines and rings can be seen on a card, words can be read on it, in every theme. */
    @Test fun everythingCanBeSeen() { Cat.entries.forEach { assertTrue(contrast(PRESETS[0].cat(it), PRESETS[0].panel) >= 3f, "$it") }; (PRESETS + PHONE_THEMES).forEach { t -> assertTrue(contrast(t.onAccent, t.accent) >= 3.5f, "${t.name}: button ${contrast(t.onAccent, t.accent)}"); assertTrue(contrast(t.onSky, Hue.BARS) >= 4.5f, t.name); for (c in listOf(t.good, t.missing)) assertTrue(contrast(c, t.panel) >= 4.4f, t.name) } }
    /** The themes people chose stay, in their colours. */
    @Test fun theOtherThemesKeepTheirColours() { assertEquals(listOf("Night", "Lock in", "Afterglow", "Lagoon", "Ember", "Sorbet", "Neon", "Aurora", "Rosewood", "Deep sea", "Matcha", "Peach", "Sky", "Graphite", "Paper", "Blueprint", "Oscilloscope", "Terminal", "Ledger", "Observatory", "Nordic", "Espresso", "Newsprint", "Vaporwave", "High contrast"), PRESETS.map { it.name }.take(25)); assertEquals(listOf("Eclipse", "Thunder", "First snow", "Cherry night", "Neon city", "Handheld"), PRESETS.map { it.name }.drop(25)); val sum = (PRESETS.subList(1, 25) + PHONE_THEMES).joinToString { t -> t.name + t.colours().values.joinToString("") { it.hex() } + t.cats.joinToString("") { it.hex() } + t.levels.joinToString("") { it.hex() } }.hashCode(); assertEquals(SUM, sum) }
    /** Their colours in 6.1, added up. */ private val SUM = -2116848836
}
/** The two fonts of the look are inside the app, with every letter both languages need. */
class FontTest { private val NEED = "abcxyzABCXYZ0123456789ăâîșțĂÂÎȘȚ€$£–−·…%+,.:()"
    @Test fun everyLetterIsThere() { for (f in listOf("DMSans", "BricolageGrotesque")) for (w in listOf("Regular", "SemiBold", "Bold")) { val b = Windows::class.java.getResourceAsStream("/fonts/$f-$w.ttf")!!.readBytes(); val t = org.jetbrains.skia.FontMgr.default.makeFromData(org.jetbrains.skia.Data.makeFromBytes(b))!!; NEED.forEach { assertNotEquals(0.toShort(), t.getUTF32Glyph(it.code), "$f $w has no $it") } } }
    @Test fun theLicencesTravelAlong() { val l = Windows::class.java.getResourceAsStream("/LICENSES.txt")!!.reader().readText(); for (x in listOf("Bricolage Grotesque Project Authors", "DM Sans Project Authors", "SIL OPEN FONT LICENSE Version 1.1")) assertTrue(x in l, x) }
    @Test fun nothingIsSmallerThanThirteen() { for (t in PRESETS) Type(t).let { y -> listOf(y.tiny, y.small, y.label, y.body, y.num, y.title, y.head, y.big).forEach { assertTrue(it.fontSize.value >= 13f, "${t.name} ${it.fontSize}") } } }
}
