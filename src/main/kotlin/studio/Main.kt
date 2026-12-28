package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.delay
import java.awt.*
import java.io.File

fun main() = application {
    val scope = rememberCoroutineScope(); val store = remember { Store(scope = scope) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); store.tick() } }
    Window(::exitApplication, rememberWindowState(size = DpSize(1360.dp, 860.dp)), title = "Life Tracker Studio") { window.minimumSize = Dimension(900, 600); Themed(store.theme) { Studio(store) { pickFile(window) } } }
}
private fun pickFile(w: Frame): File? = FileDialog(w, "Choose a backup from your phone", FileDialog.LOAD).apply { file = "*.json"; isVisible = true }.let { d -> d.file?.let { File(d.directory, it) } }

/** Step 1's window: proof that data, engine and themes work together. The timeline replaces the middle in step 2. */
@Composable fun Studio(st: Store, choose: () -> File?) = Column(Modifier.fillMaxSize().ground()) {
    val t = th
    Row(Modifier.fillMaxWidth().background(t.panel).padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        Txt("Life Tracker Studio", ty.head); Spacer(Modifier.width(12.dp)); Txt(if (st.demo) "Sample data" else "Your data", ty.small, if (st.demo) t.accent else t.dim); Spacer(Modifier.weight(1f))
        IconBtn(Icons.AutoMirrored.Rounded.Undo, "Undo", st.canUndo, st::undo); IconBtn(Icons.AutoMirrored.Rounded.Redo, "Redo", st.canRedo, st::redo)
        TextBtn("Import phone backup", Icons.Rounded.FileOpen) { choose()?.let(st::bringIn) }; TextBtn(if (st.demo) "Close sample data" else "Show sample data", Icons.Rounded.Science) { st.showSample(!st.demo) }
    }
    st.error?.let { Row(Modifier.fillMaxWidth().background(t.levels[1]).padding(10.dp), verticalAlignment = Alignment.CenterVertically) { Txt(it, c = Color.White, m = Modifier.weight(1f)); IconBtn(Icons.Rounded.Close, "Close") { st.error = null } } }
    val sn = st.snap
    Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
        if (sn == null) Txt("Calculating…", c = t.dim)
        else if (sn.data.days.isEmpty() && sn.data.txs.isEmpty()) Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt("Nothing here yet", ty.head); Txt("Import a backup from your phone, or look around with sample data.", c = t.dim) }
        else Column(Modifier.fillMaxSize().padding(14.dp), Arrangement.spacedBy(2.dp)) { S.entries.filter { it.f == "0" }.forEach { s -> Track(sn.e, s, Modifier.weight(if (s == S.LIFE) 2f else 1f)) } }
    }
    Row(Modifier.fillMaxWidth().background(t.panel).padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        PRESETS.forEach { p -> Box(Modifier.size(26.dp).press("Theme ${p.name}", shape = CircleShape) { st.pick(p) }.padding(3.dp).background(p.bg, CircleShape).border(if (p.name == t.name) 2.dp else 1.dp, if (p.name == t.name) t.accent else t.dim, CircleShape), Alignment.Center) { Box(Modifier.size(8.dp).background(p.accent, CircleShape)) } }
        Txt(t.name, ty.small, t.dim); Spacer(Modifier.weight(1f)); if (sn != null) Txt("${sn.data.days.size} days, ${sn.data.txs.size} money rows, calculated in ${st.took} ms", ty.small, t.dim)
    }
}

@Composable private fun Track(e: Engine, s: S, m: Modifier) { val t = th; val c = t.cat(s.cat); val a = e[s]; val last = a.lastOrNull { it.ok } ?: Double.NaN
    Row(m.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(170.dp)) { Txt(s.label, ty.label, max = 1); Txt(Fmt.stat(s, last), if (s == S.LIFE) ty.big else ty.num, c) }
        Box(Modifier.weight(1f).fillMaxHeight().background(t.panel.copy(alpha = .6f)).drawWithCache {
            val p = Path(); var pen = false; a.forEachIndexed { i, v -> if (!v.ok) pen = false else { val x = size.width * i / maxOf(1, a.size - 1); val y = size.height * (1 - v.toFloat() / 100); if (pen) p.lineTo(x, y) else p.moveTo(x, y); pen = true } }
            onDrawBehind { drawLine(t.line, Offset(0f, size.height), Offset(size.width, size.height)); if (t.glow > 0) drawPath(p, c.copy(alpha = .22f * t.glow), style = Stroke(t.stroke.dp.toPx() * 5, join = StrokeJoin.Round)); drawPath(p, c, style = Stroke(t.stroke.dp.toPx(), join = StrokeJoin.Round)) }
        })
    } }
