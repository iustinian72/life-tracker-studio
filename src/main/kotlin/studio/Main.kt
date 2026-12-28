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
        fun quit() { scope.launch { withTimeoutOrNull(4000) { store.settle() }; link.close(); store.close(); only.close(); exitApplication() } }
        LaunchedEffect(Unit) { var n = 0; while (true) { delay(1000); if (only.rung()) { open = true; front++ }; if (++n % 30 == 0) store.tick() } }
        if (store.tray) Tray(ICON, tooltip = "Life Tracker Studio", onAction = { open = true; front++ }) { Item("Open Life Tracker") { open = true; front++ }; Item("Quit", onClick = ::quit) }
        val place = remember { store.flag("window")?.let { runCatching { JSONObject(it) }.getOrNull() } }; val state = rememberWindowState(size = DpSize((place?.optInt("w", 1440) ?: 1440).coerceIn(900, 6000).dp, (place?.optInt("h", 900) ?: 900).coerceIn(600, 4000).dp), placement = if (place?.optBoolean("max") == true) WindowPlacement.Maximized else WindowPlacement.Floating, position = WindowPosition(androidx.compose.ui.Alignment.Center))
        LaunchedEffect(state.size, state.placement) { delay(600); val big = state.placement == WindowPlacement.Maximized; store.flag("window", JSONObject().put("w", if (big) place?.optInt("w", 1440) ?: 1440 else state.size.width.value.toInt()).put("h", if (big) place?.optInt("h", 900) ?: 900 else state.size.height.value.toInt()).put("max", big).toString()) }
        if (open || !store.tray) Window({ if (store.tray) open = false else quit() }, state, title = "Life Tracker Studio", icon = ICON, onKeyEvent = { e -> desk?.let { keys(e, store, it, space) } ?: false }) {
            window.minimumSize = Dimension(900, 600); val own = rememberCoroutineScope(); val d = remember { Desk(store, own).also { desk = it; it.link = link } }
            LaunchedEffect(front) { if (front > 0) { state.isMinimized = false; window.toFront(); window.requestFocus() } }
            Themed(store.theme) { CompositionLocalProvider(LocalSpace provides space) { Studio(store, d) { ask("Choose a backup from your phone", FileDialog.LOAD, "*.json") } } }
        }
    } }
