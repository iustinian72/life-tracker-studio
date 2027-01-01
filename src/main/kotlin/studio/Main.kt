package com.lifetracker.studio

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.awt.*
import java.io.File
import kotlin.system.exitProcess

private val ICON by lazy { BitmapPainter(org.jetbrains.skia.Image.makeFromEncoded(Windows::class.java.getResourceAsStream("/icon.png")!!.readBytes()).toComposeImageBitmap()) }

fun main(args: Array<String>) { java.util.Locale.setDefault(java.util.Locale.Category.FORMAT, java.util.Locale.ROOT); if (args.firstOrNull() == "--selftest") exitProcess(if (selfTest(File(args[1]))) 0 else 1); val only = Only(HOME); if (!only.first) exitProcess(0); System.setProperty("sun.java2d.uiScale.enabled", "true"); Linux.before(); Linux.named()
    application { val ui = rememberCoroutineScope(); val scope = remember { CoroutineScope(ui.coroutineContext.minusKey(Job) + SupervisorJob() + CoroutineExceptionHandler { _, e -> Trouble.note(HOME, e) }) }; val store = remember { opened(scope).also { Speech.use(Speech.of(it)) } }; val link = remember { PhoneLink(store, scope) }; val space = remember { mutableStateOf(false) }; var desk by remember { mutableStateOf<Desk?>(null) }; var open by remember { mutableStateOf("--quiet" !in args || !store.tray) }; var front by remember { mutableStateOf(0) }
        val pc = remember { PcTime(store, scope) }; val focus = remember { Focus(store) }; var want by remember { mutableStateOf<Page?>(null) }; var review by remember { mutableStateOf(false) }; var wantPlace by remember { mutableStateOf<String?>(null) }
        val tray = remember { arrayOfNulls<Corner>(1) }; fun quit() { scope.launch { tray[0]?.hide(); pc.close(); withTimeoutOrNull(4000) { store.settle() }; link.close(); store.close(); only.close(); exitApplication() } }
        val corner = remember { Corner(store, pc, focus, link, { p -> open = true; front++; desk?.let { d -> if (p == Page.LOG) d.log() else d.page = p } ?: run { want = p } }, { open = true; front++; desk?.let { it.sheet = Sheet.REVIEW } ?: run { review = true } }, ::quit).also { c -> tray[0] = c; c.show(); Mac.menu({ open = true; front++ }, { c.open(Page.SETTINGS) }, ::quit); focus.done = { p, m, n -> if (p == Phase.WORK) desk?.let { it.rare = 0; it.party++ }; c.ended(p, m, n) } } }
        LaunchedEffect(Unit) { delay(1500); Sound.warm() }
        LaunchedEffect(Unit) { var n = 0; while (true) { delay(1000); focus.tick(); corner.second(); if (only.rung()) { open = true; front++ }; if (only.asked()) { quit(); break }; if (++n % 30 == 0) { store.tick(); corner.tick() } } }; CornerWindows(corner)
        val place = remember { store.flag("window")?.let { runCatching { JSONObject(it) }.getOrNull() } }; val first = remember { if (!Host.linux || Linux.more == 1f) Dimension(1440, 900) else GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds.let { Dimension(minOf((1440 * Linux.more).toInt(), it.width), minOf((900 * Linux.more).toInt(), it.height)) } }; val state = rememberWindowState(size = DpSize((place?.optInt("w", first.width) ?: first.width).coerceIn(900, 6000).dp, (place?.optInt("h", first.height) ?: first.height).coerceIn(600, 4000).dp), placement = if (place?.optBoolean("max") == true) WindowPlacement.Maximized else WindowPlacement.Floating, position = WindowPosition(androidx.compose.ui.Alignment.Center))
        LaunchedEffect(state.size, state.placement) { delay(600); if (state.placement == WindowPlacement.Fullscreen) return@LaunchedEffect; val big = state.placement == WindowPlacement.Maximized; store.flag("window", JSONObject().put("w", if (big) place?.optInt("w", 1440) ?: 1440 else state.size.width.value.toInt()).put("h", if (big) place?.optInt("h", 900) ?: 900 else state.size.height.value.toInt()).put("max", big).toString()) }
        LaunchedEffect(Unit) { corner.goPlace = { k -> open = true; front++; desk?.let { visit(it, k) } ?: run { wantPlace = k } } }; if (store.petOutside && (!open || state.isMinimized)) PetOut(corner) { open = true; front++ }
        var life by remember { mutableStateOf(0) }; @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class) CompositionLocalProvider(LocalWindowExceptionHandlerFactory provides WindowExceptionHandlerFactory { w -> val once = java.util.concurrent.atomic.AtomicBoolean(); WindowExceptionHandler { e -> Trouble.note(HOME, e); val page = desk?.page; /* not from inside the frame that failed: closing the window there took the whole app with it, and only the icon by the clock was left */ if (once.compareAndSet(false, true)) java.awt.EventQueue.invokeLater { w.dispose(); if (Trouble.again()) { want = elsewhere(page); store.error = "Something went wrong and the window was opened again. Your data is safe."; life++ } else { javax.swing.JOptionPane.showMessageDialog(null, Speech.say("Life Tracker ran into the same problem several times and has to close. Your data is safe.") + "\n" + File(HOME, "problems.txt").path, "Life Tracker", javax.swing.JOptionPane.ERROR_MESSAGE); quit() } } } }) { key(life) { if (open || !store.tray) Window({ if (store.tray) open = false else quit() }, state, title = "Life Tracker Studio", icon = ICON, onKeyEvent = { e -> if (e.key == androidx.compose.ui.input.key.Key.F11 && e.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) { state.placement = if (state.placement == WindowPlacement.Fullscreen) WindowPlacement.Floating else WindowPlacement.Fullscreen; true } else desk?.let { keys(e, store, it, space) } ?: false }) {
            if (Host.mac) SideEffect { /* the title bar takes the colour of the page */ window.rootPane.putClientProperty("apple.awt.transparentTitleBar", true); window.rootPane.putClientProperty("apple.awt.windowTitleVisible", false); window.background = java.awt.Color(store.theme.bg.toArgb()) }
            val big = if (Host.linux) Linux.more else 1f; window.minimumSize = Dimension((900 * big).toInt(), (600 * big).toInt()); val own = rememberCoroutineScope(); val d = remember { Desk(store, own).also { desk = it; it.link = link; it.corner = corner; it.pc = pc; it.focus = focus; want?.let { p -> if (p == Page.LOG) it.log() else it.page = p; want = null }; if (review) { it.sheet = Sheet.REVIEW; review = false }; wantPlace?.let { k -> visit(it, k); wantPlace = null } } }
            DisposableEffect(Unit) { onDispose { desk = null } }; LaunchedEffect(front) { if (front > 0) { state.isMinimized = false; window.toFront(); window.requestFocus() } }
            Themed(store.theme) { CompositionLocalProvider(LocalSpace provides space, androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.platform.LocalDensity.current.let { Density(it.density * big, it.fontScale) }) { Studio(store, d) { ask("Choose a backup from your phone", FileDialog.LOAD, "*.json") } } }
        } } }
    } }

/** Where the window opens again after an error: not on the page that failed. */
fun elsewhere(failed: Page?) = if (failed == Page.LOG) Page.SETTINGS else Page.LOG

/** Opens the data, or says why not and leaves without touching it. */
private fun opened(scope: CoroutineScope): Store = try { Store(scope = scope) } catch (x: Exception) { Trouble.note(HOME, x); if (java.util.Locale.getDefault().language == "ro") Speech.use(Tongue.RO); javax.swing.JOptionPane.showMessageDialog(null, Speech.say(x.message ?: "The data could not be opened."), "Life Tracker", javax.swing.JOptionPane.ERROR_MESSAGE); exitProcess(1) }
/** Unexpected errors go into one small file next to the data, and never leave this PC. */
object Trouble { private val times = ArrayDeque<Long>()
    @Synchronized fun note(home: File, e: Throwable) { runCatching { val f = File(home, "problems.txt"); val old = if (f.exists()) f.readText().takeLast(40_000) else ""; f.writeText("$old\n${java.time.LocalDateTime.now().withNano(0)}, version $VERSION\n${e.stackTraceToString().take(6000)}\n") } }
    /** Whether it is worth another try: not when it happened three times within a minute. */
    @Synchronized fun again(now: Long = System.currentTimeMillis()): Boolean { times += now; while (times.first() < now - 60_000) times.removeFirst(); return times.size < 3 } }
