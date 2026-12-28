package com.lifetracker.studio

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.awt.*
import java.io.File
import kotlin.system.exitProcess

private val ICON by lazy { BitmapPainter(org.jetbrains.skia.Image.makeFromEncoded(Windows::class.java.getResourceAsStream("/icon.png")!!.readBytes()).toComposeImageBitmap()) }

fun main(args: Array<String>) { if (args.firstOrNull() == "--selftest") exitProcess(if (selfTest(File(args[1]))) 0 else 1); val only = Only(HOME); if (!only.first) exitProcess(0); System.setProperty("sun.java2d.uiScale.enabled", "true")
    application { val scope = rememberCoroutineScope(); val store = remember { Store(scope = scope) }; val link = remember { PhoneLink(store, scope) }; val space = remember { mutableStateOf(false) }; var desk by remember { mutableStateOf<Desk?>(null) }; var open by remember { mutableStateOf("--quiet" !in args || !store.tray) }; var front by remember { mutableStateOf(0) }
        val pc = remember { PcTime(store, scope) }; val focus = remember { Focus(store) }; var want by remember { mutableStateOf<Page?>(null) }; var review by remember { mutableStateOf(false) }
        val tray = remember { arrayOfNulls<Corner>(1) }; fun quit() { scope.launch { tray[0]?.hide(); pc.close(); withTimeoutOrNull(4000) { store.settle() }; link.close(); store.close(); only.close(); exitApplication() } }
        val corner = remember { Corner(store, pc, focus, link, { p -> open = true; front++; desk?.let { d -> if (p == Page.LOG) d.log() else d.page = p } ?: run { want = p } }, { open = true; front++; desk?.let { it.sheet = Sheet.REVIEW } ?: run { review = true } }, ::quit).also { c -> tray[0] = c; c.show(); focus.done = { m -> desk?.let { it.party++ }; c.say("$m minutes of focus", "Added to your study time. Take a short break.") { open = true; front++ } } } }
        LaunchedEffect(Unit) { var n = 0; while (true) { delay(1000); focus.tick(); if (only.rung()) { open = true; front++ }; if (++n % 30 == 0) { store.tick(); corner.tick() } } }; CornerWindows(corner)
        val place = remember { store.flag("window")?.let { runCatching { JSONObject(it) }.getOrNull() } }; val state = rememberWindowState(size = DpSize((place?.optInt("w", 1440) ?: 1440).coerceIn(900, 6000).dp, (place?.optInt("h", 900) ?: 900).coerceIn(600, 4000).dp), placement = if (place?.optBoolean("max") == true) WindowPlacement.Maximized else WindowPlacement.Floating, position = WindowPosition(androidx.compose.ui.Alignment.Center))
        LaunchedEffect(state.size, state.placement) { delay(600); val big = state.placement == WindowPlacement.Maximized; store.flag("window", JSONObject().put("w", if (big) place?.optInt("w", 1440) ?: 1440 else state.size.width.value.toInt()).put("h", if (big) place?.optInt("h", 900) ?: 900 else state.size.height.value.toInt()).put("max", big).toString()) }
        if (open || !store.tray) Window({ if (store.tray) open = false else quit() }, state, title = "Life Tracker Studio", icon = ICON, onKeyEvent = { e -> desk?.let { keys(e, store, it, space) } ?: false }) {
            window.minimumSize = Dimension(900, 600); val own = rememberCoroutineScope(); val d = remember { Desk(store, own).also { desk = it; it.link = link; it.pc = pc; it.focus = focus; want?.let { p -> if (p == Page.LOG) it.log() else it.page = p; want = null }; if (review) { it.sheet = Sheet.REVIEW; review = false } } }
            DisposableEffect(Unit) { onDispose { desk = null } }; LaunchedEffect(front) { if (front > 0) { state.isMinimized = false; window.toFront(); window.requestFocus() } }
            Themed(store.theme) { CompositionLocalProvider(LocalSpace provides space) { Studio(store, d) { ask("Choose a backup from your phone", FileDialog.LOAD, "*.json") } } }
        }
    } }
