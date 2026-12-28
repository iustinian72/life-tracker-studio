package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.delay
import kotlin.math.*

/** The first page anyone sees: what this is, how it should look, where the data comes from. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun Welcome(st: Store, desk: Desk, choose: () -> java.io.File?) { val t = th; var name by remember { mutableStateOf(st.data.name) }; val s = rememberScrollState()
    fun done(go: () -> Unit = {}) { val n = name.trim().take(20); if (n != st.data.name) st.edit { it.copy(prefs = if (n.isEmpty()) it.prefs - "name" else it.prefs + ("name" to n)) }; st.welcome(); go() }
    Column(Modifier.fillMaxSize().ground()) { Banner(Modifier.fillMaxWidth().weight(1f)); Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(s).padding(56.dp, 22.dp, 56.dp, 30.dp), Arrangement.spacedBy(20.dp)) {
            Column { Txt("Your life on one line", ty.big.copy(fontSize = ty.big.fontSize * 1.3f, lineHeight = ty.big.lineHeight * 1.3f)); Txt("Every day you log becomes part of a timeline you can zoom, question and plan on. It stays on this PC.", c = t.dim) }
            Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) { Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) { Txt("How should it look?", ty.label); FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { PRESETS.forEach { p -> Preview(p, p.name == t.name) { st.pick(p) } } }; Txt("There are 40 more, and an editor, in Settings.", ty.small, t.dim) }
                Column(Modifier.width(400.dp), Arrangement.spacedBy(10.dp)) { Labeled("What should it call you?") { Field(name, "Your name, if you like", Modifier.fillMaxWidth()) { name = it.take(20) } }; Txt("Where do your days come from?", ty.label, m = Modifier.padding(top = 4.dp))
                    Way(Icons.Rounded.Smartphone, "My phone", "Connect Life Tracker for Android over Wi-Fi", true) { done { desk.settings = SetTab.PHONE; desk.page = Page.SETTINGS; desk.link?.add() } }; Way(Icons.Rounded.FileOpen, "A backup file", "Saved by the phone app or by this one") { choose()?.let { f -> done { st.bringIn(f) } } }
                    Way(Icons.Rounded.Edit, "I'm starting fresh", "Pick goals and habits, log on this PC") { done { st.fresh(); desk.page = Page.GOALS } }; Way(Icons.Rounded.Science, "Just let me look around", "A made-up year that never mixes with yours") { done { st.showSample(true); desk.page = Page.TIMELINE } } } } } } }
@Composable private fun Way(i: androidx.compose.ui.graphics.vector.ImageVector, a: String, b: String, main: Boolean = false, f: () -> Unit) { val t = th; Row(Modifier.fillMaxWidth().background(t.panel, corner()).border(1.dp, if (main) t.accent else t.line, corner()).press(a, f = f).padding(14.dp, 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico(i, if (main) t.accent else t.ink, 22.dp); Column { Txt(a, ty.label); Txt(b, ty.small, t.dim) } } }
/** Lines that grow from the past into fog, the app's one idea in a picture. */
@Composable private fun Banner(m: Modifier) { val t = th; var clock by remember { mutableStateOf(0f) }; if (t.motion > 0) LaunchedEffect(t.motion) { while (true) { withFrameMillis { clock = (it % 3_600_000) / 1000f }; delay(33) } }
    Canvas(m.clipToBounds()) { val now = size.width * .64f; for (i in 0..5) { val c = t.cats[i]; val y0 = size.height * (.16f + i * .145f); val amp = size.height * .045f; fun y(x: Float) = y0 + (sin(x * .011f + i * 1.9f - clock * .25f) + .5f * sin(x * .031f + i * 4.1f - clock * .4f)) * amp
            val p = Path(); var x = 0f; while (x <= now) { if (x == 0f) p.moveTo(x, y(x)) else p.lineTo(x, y(x)); x += 7f }; if (t.glow > 0) drawPath(p, c.copy(alpha = .2f * t.glow), style = androidx.compose.ui.graphics.drawscope.Stroke(9f * density)); drawPath(p, c, style = androidx.compose.ui.graphics.drawscope.Stroke(t.stroke * 1.2f * density, join = StrokeJoin.Round))
            for (k in 3 downTo 1) { val f = Path(); f.moveTo(now, y(now)); x = now; while (x <= size.width) { f.lineTo(x, y(now) + (y(x) - y(now)) * .5f - (x - now) * .045f * k); x += 14f }; while (x > now) { f.lineTo(x, y(now) + (y(x) - y(now)) * .5f + (x - now) * .045f * k); x -= 14f }; f.close(); drawPath(f, Brush.horizontalGradient(listOf(c.copy(alpha = .3f), c.copy(alpha = .02f)), now, size.width)) }; drawCircle(c, 4 * density, Offset(now, y(now))) }
        drawLine(t.accent, Offset(now, 0f), Offset(now, size.height), 1.5f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * density, 5f * density))) } }
