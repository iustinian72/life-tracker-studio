package com.lifetracker.studio

import java.io.*
import java.nio.channels.FileLock
import java.util.concurrent.TimeUnit

const val VERSION = "6.2.0"
/** What only Windows knows. */
object Windows {
    /** The installed program, or null while it runs from the build. */
    val exe: String? = System.getProperty("jpackage.app-path")
    /** Installed from the Microsoft Store. The Store then updates it, and Windows itself decides what starts with it. */
    val store: Boolean by lazy { exe != null && runCatching { val n = com.sun.jna.ptr.IntByReference(0); com.sun.jna.Function.getFunction("kernel32", "GetCurrentPackageFullName").invokeInt(arrayOf(n, null)) != 15700 }.getOrDefault(false) }
    /** Opens the page of Windows' settings with the programs that start by themselves. */ fun startPage() { runCatching { java.awt.Desktop.getDesktop().browse(java.net.URI("ms-settings:startupapps")) } }
    private const val RUN = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run"; private const val NAME = "Life Tracker Studio"
    private fun reg(vararg a: String) = runCatching { ProcessBuilder("reg", *a).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start().let { it.waitFor(5, TimeUnit.SECONDS) && it.exitValue() == 0 } }.getOrDefault(false)
    /** The pictures folder, wherever Windows or OneDrive moved it. */ fun pictures(): java.io.File = runCatching { java.io.File(com.sun.jna.platform.win32.Shell32Util.getKnownFolderPath(com.sun.jna.platform.win32.KnownFolders.FOLDERID_Pictures)) }.getOrNull() ?: java.io.File(System.getProperty("user.home"), "Pictures")
    fun starts() = reg("query", RUN, "/v", NAME)
    fun start(on: Boolean) = if (on) exe != null && reg("add", RUN, "/v", NAME, "/t", "REG_SZ", "/d", "\\\"$exe\\\" --quiet", "/f") else reg("delete", RUN, "/v", NAME, "/f")
}
/** Makes sure the data has one owner. A second start only wakes the first and leaves. */
class Only(home: File) : AutoCloseable { private val bell = File(home, "show"); private var file: RandomAccessFile? = null; private var lock: FileLock? = null; val first: Boolean
    init { home.mkdirs(); if (Host.linux) Linux.mine(home); first = runCatching { file = RandomAccessFile(File(home, "lock"), "rw"); lock = file!!.channel.tryLock(); lock != null }.getOrDefault(false); if (first) { bell.delete(); File(home, "quit").delete() } else runCatching { bell.writeText("") } }
    /** True once after someone started the app again. */
    fun rung() = first && bell.delete()
    private val out = File(home, "quit")
    /** True once after the installer asked the app to close. */ fun asked() = first && out.delete()
    override fun close() { runCatching { lock?.release() }; runCatching { file?.close() } } }

/** Where new versions and answers are. */
const val SITE = "https://github.com/iustinian72/life-tracker-studio"
/** What helps to find a problem: versions and the last errors. Nothing you logged, and your Windows name is taken out. */
fun report(home: java.io.File): String { val user = System.getProperty("user.name").orEmpty(); val last = runCatching { java.io.File(home, "problems.txt").takeIf { it.exists() }?.readText()?.takeLast(6000) }.getOrNull(); val raw = "Life Tracker Studio ${Host.version()}\n${System.getProperty("os.name")} ${System.getProperty("os.version")}, Java ${System.getProperty("java.version")}\nInstalled: ${if (Windows.exe != null) "yes" else "no"}, language: ${if (Speech.ro) "Romanian" else "English"}\n\n" + if (last.isNullOrBlank()) "No errors were written down." else "Last errors:\n${last.trim()}"
    return raw.replace(home.path, "<data>").replace(System.getProperty("user.home").orEmpty().ifEmpty { "\u0000" }, "<home>").let { if (user.length > 2) it.replace(user, "<name>", true) else it } }

/** Asks the computer which program is in front and since when nobody touched mouse or keyboard. Only the program's file name, nothing about what is open in it. */
object Watch { val able by lazy { Host.windows || Host.mac || Host.linux && Linux.able }; /** Whether the desktop says which program is in front. */ val names get() = !Host.linux || !Linux.wayland
    private val NAMES = mapOf("chrome" to "Google Chrome", "msedge" to "Microsoft Edge", "firefox" to "Firefox", "opera" to "Opera", "brave" to "Brave", "code" to "Visual Studio Code", "winword" to "Word", "excel" to "Excel", "powerpnt" to "PowerPoint", "onenote" to "OneNote", "outlook" to "Outlook", "explorer" to "File Explorer", "idea64" to "IntelliJ IDEA", "pycharm64" to "PyCharm", "studio64" to "Android Studio", "devenv" to "Visual Studio", "windowsterminal" to "Terminal", "steamwebhelper" to "Steam", "vlc" to "VLC", "acrobat" to "Acrobat", "acrord32" to "Acrobat", "notepad" to "Notepad", "whatsapp" to "WhatsApp", "ms-teams" to "Teams", "obs64" to "OBS Studio", "applicationframehost" to "Windows app", "claude" to "Claude",
        /* as programs call themselves on Linux */ "google-chrome" to "Google Chrome", "chromium-browser" to "Chromium", "microsoft-edge" to "Microsoft Edge", "brave-browser" to "Brave", "firefox_firefox" to "Firefox", "firefox-esr" to "Firefox", "nautilus" to "Files", "org.gnome.nautilus" to "Files", "thunar" to "Files", "nemo" to "Files", "dolphin" to "Dolphin", "gnome-terminal-server" to "Terminal", "gnome-terminal" to "Terminal", "xfce4-terminal" to "Terminal", "ptyxis" to "Terminal", "kgx" to "Terminal", "texteditor" to "Text Editor", "soffice" to "LibreOffice", "libreoffice-writer" to "LibreOffice Writer", "libreoffice-calc" to "LibreOffice Calc", "libreoffice-impress" to "LibreOffice Impress", "jetbrains-idea" to "IntelliJ IDEA", "jetbrains-idea-ce" to "IntelliJ IDEA", "jetbrains-pycharm" to "PyCharm", "jetbrains-pycharm-ce" to "PyCharm", "jetbrains-studio" to "Android Studio", "vscodium" to "VSCodium", "telegramdesktop" to "Telegram", "obs" to "OBS Studio", "life-tracker-studio" to "Life Tracker Studio")
    fun nice(file: String): String { val n = file.substringAfterLast('\\').removeSuffix(".exe").removeSuffix(".EXE"); val k = n.lowercase(); return NAMES[k] ?: /* org.gnome.TextEditor */ n.takeIf { Host.linux && Regex("[a-z]+(\\.[\\w-]+){2,}", RegexOption.IGNORE_CASE).matches(it) }?.substringAfterLast('.')?.let { NAMES[it.lowercase()] ?: it.replaceFirstChar(Char::uppercase) } ?: n.replaceFirstChar(Char::uppercase) }
    /** A game, a film or a presentation fills the screen, so nothing should pop up over it. */
    fun busy(): Boolean = if (Host.linux) Linux.busy() else Host.windows && runCatching { val r = com.sun.jna.ptr.IntByReference(); com.sun.jna.NativeLibrary.getInstance("shell32").getFunction("SHQueryUserNotificationState").invokeInt(arrayOf(r)) == 0 && r.value in 2..4 }.getOrDefault(false)
    /** Seconds without input and the program in front, or null when Windows doesn't say. */
    fun look(): Pair<Long, String>? = if (Host.mac) Mac.look() else if (Host.linux) Linux.look() else runCatching { val u = com.sun.jna.platform.win32.User32.INSTANCE; val i = com.sun.jna.platform.win32.WinUser.LASTINPUTINFO(); if (!u.GetLastInputInfo(i)) return null; val idle = ((com.sun.jna.platform.win32.Kernel32.INSTANCE.GetTickCount().toLong() and 0xFFFFFFFFL) - (i.dwTime.toLong() and 0xFFFFFFFFL)).coerceAtLeast(0) / 1000; val h = u.GetForegroundWindow() ?: return idle to ""; val id = com.sun.jna.ptr.IntByReference(); u.GetWindowThreadProcessId(h, id); idle to (ProcessHandle.of(id.value.toLong()).flatMap { it.info().command() }.orElse("").let { if (it.isEmpty()) "" else nice(it) }) }.getOrNull() }
