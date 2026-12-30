import com.lifetracker.studio.*
import java.io.File
import java.nio.file.Files
import kotlin.test.*

/** What differs between computers, as far as any computer can check it. */
class HostTest {
    @Test fun exactlyOneSystem() { assertEquals(1, listOf(Host.windows, Host.mac, Host.linux).count { it }); assertTrue(Host.home().path.contains(if (Host.windows) "AppData" else if (Host.mac) "Application Support" else "life-tracker-studio")) }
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
    @Test fun textsSpeakLinux() {
        fun tux(s: String) = Host.words(s, false, true)
        assertEquals("Start with the computer", tux("Start with Windows")); assertEquals("Same as the computer", tux("Same as Windows")); assertEquals("Panels for the desktop", tux("Panels for the Windows desktop")); assertEquals("Everything stays on this PC. Ctrl + K", tux("Everything stays on this PC. Ctrl + K"))
        assertEquals("leave, or walk along the bottom of the screen.", tux("leave, or walk over the taskbar.")); assertEquals("Tap Find my computer. If a firewall blocks it, allow the app.", tux("Tap Find my computer. If Windows asks about the network, allow it."))
        assertEquals("Pornește odată cu calculatorul", tux("Pornește odată cu Windows")); assertEquals("Panouri pentru desktop", tux("Panouri pentru desktopul Windows")); assertEquals("Se plimbă pe marginea de jos a ecranului.", tux("Se plimbă pe bara de activități.")); assertEquals("Ca pe calculator", tux("Ca în Windows"))
        assertEquals("Apasă Găsește computerul. Dacă un firewall o blochează, permite aplicația.", tux("Apasă Găsește computerul. Dacă Windows întreabă de rețea, permite."))
    }
    @Test fun noWindowsLeftOnLinux() { val left = Speech::class.java.getResourceAsStream("/ro-desk.txt")!!.readBytes().decodeToString().lines().filter { " => " in it }.flatMap { it.split(" => ", limit = 2) }.filter { Regex("Windows|taskbar|bara de activități").containsMatchIn(Host.words(it, false, true)) && it !in setOf("This works on Windows.", "Funcționează pe Windows.") }; assertEquals(emptyList(), left) }
    @Test fun startsWithLinux() { val home = Files.createTempDirectory("host").toFile(); val none = { _: String -> null }; try { assertFalse(Linux.starts(home, none)); assertFalse(Linux.start(true, home, null, none)); assertTrue(Linux.start(true, home, "/opt/a b/x", none)); assertTrue(Linux.starts(home, none))
        assertTrue("Exec=\"/opt/a b/x\" --quiet\n" in File(home, ".config/autostart/life-tracker-studio.desktop").readText()); assertTrue("Exec=env \"/a%%b/x\" --quiet\n" in Linux.desktop("/a%b/x")); assertEquals("\"/a%%b\\\\$\"", Linux.quote("/a%b$")); assertTrue(Linux.start(false, home, null, none)); assertFalse(Linux.starts(home, none)) } finally { home.deleteRecursively() } }
    @Test fun foldersOfLinux() { if (Host.windows) return /* paths look different there */; val home = Files.createTempDirectory("host").toFile(); val none = { _: String -> null }; try { assertEquals(File(home, ".local/share/life-tracker-studio"), Linux.data(none, home)); assertEquals(File("/x/life-tracker-studio").path, Linux.data({ if (it == "XDG_DATA_HOME") "/x" else null }, home).path); assertEquals(File(home, "Pictures"), Linux.pictures(home, none))
        File(home, ".config").mkdirs(); File(home, ".config/user-dirs.dirs").writeText("# x\nXDG_PICTURES_DIR=\"\$HOME/Imagini\"\n"); assertEquals("Imagini", Linux.pictures(home, none).name); File(home, ".config/user-dirs.dirs").writeText("XDG_PICTURES_DIR=\"\$HOME/\"\n"); assertEquals("Pictures", Linux.pictures(home, none).name)
        val k = Linux.key(home, none); assertEquals(32, k.size); assertContentEquals(k, Linux.key(home, none)) } finally { home.deleteRecursively() } }
    @Test fun programsOfLinux() { if (!Host.linux) return; assertEquals("Google Chrome", Watch.nice("Google-chrome")); assertEquals("Files", Watch.nice("org.gnome.Nautilus")); assertEquals("Text Editor", Watch.nice("org.gnome.TextEditor")); assertEquals("XTerm", Watch.nice("XTerm")); assertEquals("Android Studio", Watch.nice("jetbrains-studio")) }
    @Test fun secretStaysSecretOnLinux() { if (!Host.linux) return; val a = Safe.lock("key"); assertEquals("key", Safe.open(a)); assertNotEquals("a2V5", a) }
    @Test fun googleLiesNextToTheProgram() { if (!Host.linux) return; val d = Files.createTempDirectory("host").toFile(); try { File(d, "bin").mkdirs(); File(d, "lib/app").mkdirs(); val x = File(d, "bin/x"); x.writeText(""); assertNull(Linux.google(x.path)); File(d, "lib/app/google.json").writeText("{}"); assertEquals("{}", Linux.google(x.path)) } finally { d.deleteRecursively() } }
    @Test fun screensOfEverySize() { mapOf(96.0 to (1 to 1f), 100.0 to (1 to 1f), 120.0 to (1 to 1.25f), 144.0 to (1 to 1.5f), 168.0 to (2 to .875f), 192.0 to (2 to 1f), 240.0 to (3 to 2.5f / 3), 288.0 to (3 to 1f), 50.0 to (1 to 1f)).forEach { (d, x) -> assertEquals(x, Linux.scale(d), "$d") } }
}
