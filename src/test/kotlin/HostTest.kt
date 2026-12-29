import com.lifetracker.studio.*
import java.nio.file.Files
import kotlin.test.*

/** What differs between computers, as far as any computer can check it. */
class HostTest {
    @Test fun exactlyOneSystem() { assertFalse(Host.windows && Host.mac); assertTrue(Host.home().path.contains(if (Host.windows) "AppData" else if (Host.mac) "Application Support" else "life-tracker-studio")) }
    @Test fun textsSpeakMac() {
        fun mac(s: String) = Host.words(s, true)
        assertEquals("Go anywhere, log anything (⌘ K)", mac("Go anywhere, log anything (Ctrl + K)")); assertEquals("⌘ wheel", mac("Ctrl + wheel")); assertEquals("Everything stays on this Mac.", mac("Everything stays on this PC."))
        assertEquals("Start with the Mac", mac("Start with Windows")); assertEquals("Same as the Mac", mac("Same as Windows")); assertEquals("Panels for the Mac desktop", mac("Panels for the Windows desktop")); assertEquals("or walk over the Dock.", mac("or walk over the taskbar."))
        assertEquals("Totul rămâne pe acest Mac.", mac("Totul rămâne pe acest PC.")); assertEquals("Pornește odată cu Mac-ul", mac("Pornește odată cu Windows")); assertEquals("Panouri pentru desktopul Mac-ului", mac("Panouri pentru desktopul Windows")); assertEquals("Ca pe Mac", mac("Ca în Windows"))
        assertEquals("PC time", mac("PC time"), "the name of a number stays"); assertEquals("Ctrl + K", Host.words("Ctrl + K", false))
    }
    /** Nothing in either dictionary still talks about Windows on a Mac. */
    @Test fun noWindowsLeft() { val left = Speech::class.java.getResourceAsStream("/ro-desk.txt")!!.readBytes().decodeToString().lines().filter { " => " in it }.flatMap { it.split(" => ", limit = 2) }.filter { Regex("Windows|taskbar|Ctrl|acest PC|this PC").containsMatchIn(Host.words(it, true)) && it != "This works on Windows." && it != "Funcționează pe Windows." }; assertEquals(emptyList(), left) }
    @Test fun startsWithTheMac() { val home = Files.createTempDirectory("host").toFile(); try { assertFalse(Mac.starts(home)); assertFalse(Mac.start(true, home, null)); assertTrue(Mac.start(true, home, "/Applications/A & B.app/Contents/MacOS/A & B")); assertTrue(Mac.starts(home))
        val f = home.walk().first { it.extension == "plist" }; val d = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }.newDocumentBuilder().parse(f); assertEquals("/Applications/A & B.app/Contents/MacOS/A & B", (0 until d.getElementsByTagName("string").length).map { d.getElementsByTagName("string").item(it).textContent }[1])
        assertTrue(Mac.start(false, home)); assertFalse(Mac.starts(home)) } finally { home.deleteRecursively() } }
    @Test fun keychainKeyLocks() { val k = ByteArray(32) { it.toByte() }; val a = Mac.lock("secret".toByteArray(), k); assertEquals("secret", Mac.open(a, k).decodeToString()); assertFalse("secret" in a.decodeToString()); assertFalse(a.contentEquals(Mac.lock("secret".toByteArray(), k))); assertFails { Mac.open(a, ByteArray(32)) } }
    @Test fun frontProgram() { assertEquals("Safari", Mac.front("\"LSDisplayName\"=\"Safari\"")); assertEquals("", Mac.front("[ NULL ]")) }
    /** Only on a Mac: the real Keychain and the real list of programs. */
    @Test fun realMac() { if (!Host.mac) return; assertEquals("key", Safe.open(Safe.lock("key"))); assertNotNull(Watch.look()) }
}
