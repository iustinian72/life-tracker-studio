package com.lifetracker.studio

import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import java.io.File
import java.util.concurrent.TimeUnit

/** Which computer this is, and everything that differs between them. Pages ask here and never look at the system themselves. */
object Host {
    private val name = System.getProperty("os.name").orEmpty()
    val windows = name.startsWith("Windows"); val mac = name.startsWith("Mac"); val linux = name.startsWith("Linux")
    /** The first Mac version has its own number. Data and sync follow [VERSION] on both. */
    const val MAC = "1.0"; /** Since 6.0 Linux has the same number as Windows. Before, 1.0.2 was 5.2.2. */ const val LINUX = "6.2.2"
    fun version(onMac: Boolean = mac, onLinux: Boolean = linux) = if (onMac) "$MAC for Mac, same as $VERSION for Windows" else if (onLinux) "$LINUX for Linux" else VERSION
    /** The number people know it by here. */ val short get() = if (mac) MAC else if (linux) LINUX else VERSION
    /** Where new versions are: "latest" is always the one for Windows. */
    val downloads get() = if (!windows) "$SITE/releases" else "$SITE/releases/latest"
    /** The program it was installed as, or null while it runs from the build. */
    val exe: String? get() = Windows.exe
    /** A shop looks after updates and after starting by itself. */
    val store: Boolean get() = windows && Windows.store
    /** Whether it can start together with the computer at all. */
    val canStart: Boolean get() = exe != null && (windows || mac || linux)
    fun starts() = if (mac) Mac.starts() else if (linux) Linux.starts() else windows && Windows.starts()
    fun start(on: Boolean) = if (mac) Mac.start(on) else if (linux) Linux.start(on) else windows && Windows.start(on)
    fun startPage() { if (windows) Windows.startPage() }
    fun pictures(): File = if (windows) Windows.pictures() else if (linux) Linux.pictures() else File(System.getProperty("user.home"), "Pictures")
    /** Where the data lives when nobody said otherwise. */
    fun home(): File = when { windows -> File("${System.getenv("APPDATA")}/Life Tracker Studio").let { if (Windows.store) moveIn(it, File("${System.getenv("USERPROFILE")}/Life Tracker Studio")) else it }
        mac -> File(System.getProperty("user.home"), "Library/Application Support/Life Tracker Studio"); else -> Linux.data() }
    /** What the texts say on this computer. They are written for Windows. */
    fun words(s: String, onMac: Boolean = mac, onLinux: Boolean = linux): String = if (!onMac && !onLinux || s.isEmpty()) s else (if (onMac) SWAPS else TUX).fold(s) { a, (from, to) -> if (from.containsMatchIn(a)) from.replace(a, to) else a }
    private val TUX = listOf("""\bodat\u0103 cu Windows\b""" to "odat\u0103 cu calculatorul", """\bdesktopul Windows\b""" to "desktop", """\bdac\u0103 Windows \u00eentreab\u0103 de re\u021bea, permite\b""" to "Dac\u0103 un firewall o blocheaz\u0103, permite aplica\u021bia", """\bCa \u00een Windows\b""" to "Ca pe calculator",
        """\bif Windows asks about the network, allow it\b""" to "If a firewall blocks it, allow the app", """\bstart with Windows\b""" to "Start with the computer", """\bsame as Windows\b""" to "Same as the computer", """\bthe Windows desktop\b""" to "the desktop", """\bWindows desktop\b""" to "desktop",
        """\bwalks over the taskbar\b""" to "Walks along the bottom of the screen", """\bwalk over the taskbar\b""" to "walk along the bottom of the screen", """\bpe bara de activit\u0103\u021bi\b""" to "pe marginea de jos a ecranului").map { (a, b) -> Regex(a, RegexOption.IGNORE_CASE) to b }
    private val SWAPS = listOf(
        """\bCtrl \+ """ to "\u2318 ", """\bCtrl\b""" to "\u2318", """\b([Tt]his|[Yy]our) PC\b""" to "$1 Mac", """\bPC-(ul|ului)\b""" to "Mac-$1", """\bacest PC\b""" to "acest Mac", """\bacestui PC\b""" to "acestui Mac",
        """\bodat\u0103 cu Windows\b""" to "odat\u0103 cu Mac-ul", """\bdesktopul Windows\b""" to "desktopul Mac-ului", """\bdac\u0103 Windows\b""" to "dac\u0103 Mac-ul", """\bCa \u00een Windows\b""" to "Ca pe Mac", """\b([Ss]tart with|[Ii]f|[Ss]ame as) Windows\b""" to "$1 the Mac", """\bWindows desktop\b""" to "Mac desktop",
        """\bthe taskbar\b""" to "the Dock", """\bbara de activit\u0103\u021bi\b""" to "Dock").map { (a, b) -> Regex(a, RegexOption.IGNORE_CASE) to b }
}
/** The key that goes with letters: Ctrl, or Command on a Mac. */
val KeyEvent.cmd: Boolean get() = if (Host.mac) isMetaPressed else isCtrlPressed
val PointerKeyboardModifiers.cmd: Boolean get() = if (Host.mac) isMetaPressed else isCtrlPressed

/** What only a Mac knows. */
object Mac {
    private const val ID = "com.lifetracker.studio"
    /** What macOS reads to start a program with the user. The way that needs no permission. */
    private fun agent(home: File) = File(home, "Library/LaunchAgents/$ID.plist")
    private val user get() = File(System.getProperty("user.home"))
    fun starts(home: File = user) = agent(home).exists()
    fun start(on: Boolean, home: File = user, exe: String? = Host.exe): Boolean = runCatching { val f = agent(home); if (!on) { f.delete(); return !f.exists() }; if (exe == null) return false; f.parentFile.mkdirs(); f.writeText(plist(exe)); true }.getOrDefault(false)
    fun plist(exe: String): String { fun x(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        return """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict><key>Label</key><string>$ID</string><key>ProgramArguments</key><array><string>${x(exe)}</string><string>--quiet</string></array><key>RunAtLoad</key><true/><key>ProcessType</key><string>Interactive</string></dict></plist>
""" }
    /** The menu every Mac program has: a click in the Dock opens the window again, Command + Q saves first, and Settings is where people look for it. */
    fun menu(reopen: () -> Unit, settings: () -> Unit, quit: () -> Unit) { if (!Host.mac || !java.awt.Desktop.isDesktopSupported()) return; val d = java.awt.Desktop.getDesktop(); fun has(a: java.awt.Desktop.Action, f: () -> Unit) { if (d.isSupported(a)) runCatching(f) }
        has(java.awt.Desktop.Action.APP_EVENT_REOPENED) { d.addAppEventListener(java.awt.desktop.AppReopenedListener { reopen() }) }; has(java.awt.Desktop.Action.APP_PREFERENCES) { d.setPreferencesHandler { settings() } }
        has(java.awt.Desktop.Action.APP_QUIT_HANDLER) { /* no answer to the Mac: it waits until the app has saved and is gone, also when it shuts down */ d.setQuitHandler { _, _ -> quit() } } }
    /** Seconds without mouse or keyboard, and the program in front. Neither needs a permission: no titles, no keys. */
    fun look(): Pair<Long, String>? = runCatching { val idle = com.sun.jna.NativeLibrary.getInstance("CoreGraphics").getFunction("CGEventSourceSecondsSinceLastEventType").invokeDouble(arrayOf<Any>(0, -1)); val front = run("/usr/bin/lsappinfo", "front") ?: return null; idle.toLong().coerceAtLeast(0) to if (front.isEmpty()) "" else front(run("/usr/bin/lsappinfo", "info", "-only", "name", front).orEmpty()) }.getOrNull()
    /** The name out of a line like "LSDisplayName"="Safari". */
    fun front(line: String): String = Regex("""=\s*"([^"]*)"""").find(line)?.groupValues?.get(1).orEmpty()
    private fun run(vararg a: String, give: String? = null): String? = runCatching { val p = ProcessBuilder(*a).redirectError(ProcessBuilder.Redirect.DISCARD).start(); if (give != null) p.outputStream.use { it.write(give.toByteArray()) } else p.outputStream.close(); val o = p.inputStream.readBytes().decodeToString(); if (p.waitFor(8, TimeUnit.SECONDS) && p.exitValue() == 0) o.trim() else null }.getOrNull()
    /** One key in the Keychain locks everything the app has to keep secret. It is made once, and never leaves the Mac. */
    val key: ByteArray? by lazy { val b = java.util.Base64.getDecoder()
        (run("/usr/bin/security", "find-generic-password", "-s", ID, "-a", "studio", "-w") ?: run { val k = java.util.Base64.getEncoder().encodeToString(ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }); if (run("/usr/bin/security", "-i", give = "add-generic-password -U -s $ID -a studio -w $k\n") != null) k else null })?.let { runCatching { b.decode(it) }.getOrNull() }?.takeIf { it.size == 32 } }
    fun lock(b: ByteArray, k: ByteArray? = key): ByteArray { checkNotNull(k) { "The Keychain can't be opened" }; val iv = ByteArray(12).also { java.security.SecureRandom().nextBytes(it) }; return iv + cipher(1, k, iv).doFinal(b) }
    fun open(b: ByteArray, k: ByteArray? = key): ByteArray { checkNotNull(k) { "The Keychain can't be opened" }; return cipher(2, k, b.copyOf(12)).doFinal(b, 12, b.size - 12) }
    private fun cipher(mode: Int, k: ByteArray, iv: ByteArray) = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode, javax.crypto.spec.SecretKeySpec(k, "AES"), javax.crypto.spec.GCMParameterSpec(128, iv)) }
}
