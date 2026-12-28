package com.lifetracker.studio

import androidx.compose.runtime.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import kotlinx.coroutines.delay
import java.awt.*
import java.io.File

fun main() = application {
    val scope = rememberCoroutineScope(); val store = remember { Store(scope = scope) }; val space = remember { mutableStateOf(false) }; var desk by remember { mutableStateOf<Desk?>(null) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); store.tick() } }
    Window(::exitApplication, rememberWindowState(size = DpSize(1440.dp, 900.dp)), title = "Life Tracker Studio", onKeyEvent = { e -> desk?.let { keys(e, store, it, space) } ?: false }) {
        window.minimumSize = Dimension(900, 600); val own = rememberCoroutineScope(); val d = remember { Desk(store, own).also { desk = it; it.link = PhoneLink(store, scope) } }
        Themed(store.theme) { CompositionLocalProvider(LocalSpace provides space) { Studio(store, d) { pickFile(window) } } }
    }
}
private fun pickFile(w: Frame): File? = FileDialog(w, "Choose a backup from your phone", FileDialog.LOAD).apply { file = "*.json"; isVisible = true }.let { d -> d.file?.let { File(d.directory, it) } }
