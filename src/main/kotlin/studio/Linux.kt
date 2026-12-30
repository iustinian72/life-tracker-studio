package com.lifetracker.studio

import com.lifetracker.studio.bus.Bus
import com.sun.jna.*
import com.sun.jna.platform.unix.X11
import com.sun.jna.ptr.*
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.TimeUnit

/** What only Linux knows. */
object Linux {
    /** The name of the package, the icon and the entry in the list of programs. */
    const val ID = "life-tracker-studio"
    private val user get() = File(System.getProperty("user.home"))
    private fun xdg(v: String, or: String, env: (String) -> String? = System::getenv, home: File = user) = env(v)?.takeIf { it.startsWith("/") }?.let(::File) ?: File(home, or)
    fun data(env: (String) -> String? = System::getenv, home: File = user) = File(xdg("XDG_DATA_HOME", ".local/share", env, home), ID)
    private fun config(env: (String) -> String? = System::getenv, home: File = user) = xdg("XDG_CONFIG_HOME", ".config", env, home)
    /** Wayland tells no program what the others do. */
    val wayland = Host.linux && (System.getenv("XDG_SESSION_TYPE") == "wayland" || !System.getenv("WAYLAND_DISPLAY").isNullOrEmpty())

    /** What the desktop reads to start a program with the user. */
    private fun entry(home: File, env: (String) -> String?) = File(config(env, home), "autostart/$ID.desktop")
    fun starts(home: File = user, env: (String) -> String? = System::getenv) = entry(home, env).exists()
    fun start(on: Boolean, home: File = user, exe: String? = Host.exe, env: (String) -> String? = System::getenv): Boolean = runCatching { val f = entry(home, env); if (!on) { f.delete(); return !f.exists() }; if (exe == null) return false; f.parentFile.mkdirs(); f.writeText(desktop(exe)); true }.getOrDefault(false)
    /** GNOME looks for the first word of the line before it understands a doubled percent sign, so there "env" comes first. */
    fun desktop(exe: String) = "[Desktop Entry]\nType=Application\nName=Life Tracker Studio\nExec=${if ('%' in exe) "env " else ""}${quote(exe)} --quiet\nIcon=$ID\nTerminal=false\nX-GNOME-Autostart-enabled=true\n"
    /** A path the way such a file wants it: in quotes, with its own signs escaped twice, and a percent sign doubled. */
    fun quote(s: String) = "\"" + s.replace(Regex("[\"`$\\\\]")) { "\\" + it.value }.replace("\\", "\\\\").replace("%", "%%") + "\""

    /** The pictures folder has another name in every language. */
    fun pictures(home: File = user, env: (String) -> String? = System::getenv): File { val line = runCatching { File(config(env, home), "user-dirs.dirs").readLines().firstOrNull { it.startsWith("XDG_PICTURES_DIR=") } }.getOrNull(); val p = line?.substringAfter('=')?.trim('"', ' ')?.replace("\$HOME", home.path); return if (p != null && p.startsWith("/") && File(p) != home) File(p) else File(home, "Pictures") }
    fun name(): String? = runCatching { File("/etc/hostname").readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() && it != "localhost" }

    /** Opens a page or a folder with whatever the desktop uses for it. The program's own libraries must not reach the browser. */
    fun open(what: String): Boolean = runCatching { ProcessBuilder("xdg-open", what).apply { environment().remove("LD_LIBRARY_PATH"); redirectErrorStream(true); redirectOutput(ProcessBuilder.Redirect.DISCARD) }.start(); true }.getOrDefault(false)

    /** Only for the person who uses the computer: a diary is nobody else's business. */
    fun mine(f: File) { runCatching { Files.setPosixFilePermissions(f.toPath(), PosixFilePermissions.fromString(if (f.isDirectory) "rwx------" else "rw-------")) } }
    /** One key locks what has to stay secret. It lies apart from the data, so a copy of the data folder opens nothing. */
    fun key(home: File = user, env: (String) -> String? = System::getenv): ByteArray { val f = File(config(env, home), "$ID/key"); runCatching { f.readBytes() }.getOrNull()?.takeIf { it.size == 32 }?.let { return it }
        val k = ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }; f.parentFile.mkdirs(); mine(f.parentFile); if (!f.exists()) f.createNewFile(); mine(f); f.writeBytes(k); return k }

    /** The registration with Google, which is put next to the finished program and not into its code. */
    fun google(exe: String? = Host.exe): String? = if (!Host.linux || exe == null) null else File(File(exe).canonicalFile.parentFile.parentFile, "lib/app/google.json").takeIf { it.exists() }?.readText()
    /** Before the first window: large screens, which Java only knows from GNOME. */
    fun before() { if (!Host.linux || System.getProperty("sun.java2d.uiScale") != null || System.getenv("GDK_SCALE") != null) return; val (whole, rest) = scale(Screen.dpi() ?: return); if (whole > 1) System.setProperty("sun.java2d.uiScale", "$whole"); more = rest }
    /** Java only knows whole steps on Linux. What is left of 125 or 150 percent is done by the window itself. */ var more = 1f; private set
    fun scale(dpi: Double): Pair<Int, Float> { val f = (dpi / 96).coerceIn(1.0, 4.0); val whole = if (f >= 1.75) Math.round(f).toInt() else 1; val rest = (f / whole).toFloat(); return whole to if (rest in .95f..1.1f) 1f else rest }
    /** The name under which the desktop files the window, so it gets the right icon. */
    fun named() { if (Host.linux) runCatching { val k = java.awt.Toolkit.getDefaultToolkit(); k.javaClass.getDeclaredField("awtAppClassName").apply { isAccessible = true }.set(k, ID) } }

    /** Seconds without mouse or keyboard, and the program in front. */
    fun look(): Pair<Long, String>? = if (wayland) Bus.idle()?.let { it to ALL } else Screen.look()
    /** Counted under this name where the desktop doesn't say which program it was. */ const val ALL = "All programs"
    val able: Boolean by lazy { Host.linux && look() != null }
    fun busy() = !wayland && Screen.full()
}

/** Asks X11, the classic way Linux draws windows. One line of its own, so it never gets in the way of the app's windows. */
private object Screen { private val x: X11? by lazy { runCatching { X11.INSTANCE }.getOrNull() }; private val idle: NativeLibrary? by lazy { runCatching { NativeLibrary.getInstance("Xss") }.getOrNull() }
    private var old: X11.XErrorHandler? = null; private val ours = object : X11.XErrorHandler { override fun apply(d: X11.Display?, e: X11.XErrorEvent?): Int = if (d != null && d == line) 0 else old?.apply(d, e) ?: 0 }
    private val line: X11.Display? by lazy { runCatching { x?.XOpenDisplay(null) }.getOrNull() }; private var calm = false
    /** A window can close between two questions. Without this, X11 would end the whole program for asking about it. */
    private fun calm() { if (!calm) { calm = true; old = x!!.XSetErrorHandler(ours) } }
    @Synchronized fun dpi(): Double? = runCatching { val f = NativeLibrary.getInstance("X11").getFunction("XGetDefault"); f.invokeString(arrayOf(line ?: return null, "Xft", "dpi"), false)?.trim()?.toDoubleOrNull() }.getOrNull()
    /** The raw value of a property, 32 bits a piece come as longs. */
    private fun <T> prop(w: X11.Window, name: String, read: (Pointer, Int) -> T): T? { val x = x!!; val type = X11.AtomByReference(); val form = IntByReference(); val n = NativeLongByReference(); val after = NativeLongByReference(); val p = PointerByReference()
        if (x.XGetWindowProperty(line, w, x.XInternAtom(line, name, false), NativeLong(0), NativeLong(1024), false, X11.Atom(0), type, form, n, after, p) != 0) return null; val v = p.value ?: return null; try { return if (n.value.toInt() == 0) null else read(v, n.value.toInt()) } finally { x.XFree(v) } }
    private fun front(): X11.Window? = prop(x!!.XDefaultRootWindow(line), "_NET_ACTIVE_WINDOW") { p, _ -> p.getNativeLong(0).toLong() }?.takeIf { it != 0L }?.let { X11.Window(it) }
    /** Two names, each ending with a zero. The second is the program's. */
    private fun program(w: X11.Window): String = prop(w, "WM_CLASS") { p, n -> p.getByteArray(0, n).decodeToString().split('\u0000').filter { it.isNotEmpty() }.let { it.getOrNull(1) ?: it.firstOrNull() } }.orEmpty()
    @Synchronized fun look(): Pair<Long, String>? = runCatching { val d = line ?: return null; calm(); val s = idle ?: return null; val i = s.getFunction("XScreenSaverAllocInfo").invokePointer(arrayOf()) ?: return null
        val ms = try { if (s.getFunction("XScreenSaverQueryInfo").invokeInt(arrayOf(d, x!!.XDefaultRootWindow(d), i)) == 0) return null; /* window, state, kind, since, idle */ i.getNativeLong(Native.POINTER_SIZE.toLong() + 8 + NativeLong.SIZE).toLong() } finally { x!!.XFree(i) }
        ms / 1000 to (front()?.let { Watch.nice(program(it)) } ?: "") }.getOrNull()
    @Synchronized fun full(): Boolean = runCatching { if (line == null) return false; calm(); val w = front() ?: return false; val f = x!!.XInternAtom(line, "_NET_WM_STATE_FULLSCREEN", false).toLong(); prop(w, "_NET_WM_STATE") { p, n -> (0 until n).any { p.getNativeLong(it.toLong() * NativeLong.SIZE).toLong() == f } } ?: false }.getOrDefault(false)
}
