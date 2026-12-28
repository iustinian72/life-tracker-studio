package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** The first page anyone sees: what this is, how it should look, where the data comes from. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun Welcome(st: Store, desk: Desk, choose: () -> java.io.File?) { val t = th; var name by remember { mutableStateOf(st.data.name) }; val s = rememberScrollState()
    fun done(go: () -> Unit = {}) { val n = name.trim().take(20); if (n != st.data.name) st.edit { it.copy(prefs = if (n.isEmpty()) it.prefs - "name" else it.prefs + ("name" to n)) }; st.welcome(); go() }
    Column(Modifier.fillMaxSize().ground()) { Banner(Modifier.fillMaxWidth().weight(1f).heightIn(min = 90.dp)); Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(s).padding(56.dp, 22.dp, 56.dp, 30.dp), Arrangement.spacedBy(20.dp)) {
            Tongues(st); Column { Txt("Your life on one line", ty.big.copy(fontSize = ty.big.fontSize * 1.3f, lineHeight = ty.big.lineHeight * 1.3f)); Txt("Every day you log becomes part of a timeline you can zoom, question and plan on. It stays on this PC.", c = t.dim) }
            Pair2(Modifier.fillMaxWidth(), narrow, { w -> Column(w, Arrangement.spacedBy(10.dp)) { Txt("How should it look?", ty.label); FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { PRESETS.forEach { p -> Preview(p, p.name == t.name) { st.pick(p) } } }; Txt("There are 40 more, and an editor, in Settings.", ty.small, t.dim) } }) { w -> Column(w.widthIn(max = (460 * t.tall).dp), Arrangement.spacedBy(10.dp)) { Labeled("What should it call you?") { Field(name, "Your name, if you like", Modifier.fillMaxWidth()) { name = it.take(20) } }; Txt("Where do your days come from?", ty.label, m = Modifier.padding(top = 4.dp))
                    Way(Icons.Rounded.Smartphone, "My phone", "Connect Life Tracker for Android over Wi-Fi", true) { done { desk.settings = SetTab.PHONE; desk.page = Page.SETTINGS; desk.link?.add() } }; Way(Icons.Rounded.FileOpen, "A backup file", "Saved by the phone app or by this one") { choose()?.let { f -> done { st.bringIn(f, ask = true) } } }
                    Way(Icons.Rounded.Edit, "I'm starting fresh", "Pick goals and habits, log on this PC") { done { st.fresh(); desk.page = Page.GOALS } }; Way(Icons.Rounded.Science, "Just let me look around", "A made-up year that never mixes with yours") { done { st.showSample(true); desk.page = Page.TIMELINE } } } } } } }
@Composable private fun Way(i: androidx.compose.ui.graphics.vector.ImageVector, a: String, b: String, main: Boolean = false, f: () -> Unit) { val t = th; Row(Modifier.fillMaxWidth().background(t.panel, corner()).border(1.dp, if (main) t.accent else t.line, corner()).press(a, f = f).padding(14.dp, 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico(i, if (main) t.accent else t.ink, 22.dp); Column { Txt(a, ty.label); Txt(b, ty.small, t.dim) } } }
/** Lines that grow from the past into fog, the app's one idea in a picture. The shapes are made once and only slide: new ones for every frame would pile up in the graphics card. */
@Composable private fun Banner(m: Modifier) { val t = th; val time = drift(true)
    Box(m.clipToBounds().drawWithCache { val now = size.width * .64f; val speed = 9f * density; val reach = speed * 40; val step = 7f * density
        fun wave(i: Int, x: Float) = (sin(x / density * .011f + i * 1.9f) + .5f * sin(x / density * .031f + i * 4.1f)) * size.height * .045f
        class Line(val c: Color, val y: Float, val past: Path, val fog: List<Pair<Path, Brush>>); val lines = (0..5).map { i -> val c = t.cats[i]; val past = Path(); var x = -reach; while (x <= now + step) { if (x == -reach) past.moveTo(x, wave(i, x)) else past.lineTo(x, wave(i, x)); x += step }
            Line(c, size.height * (.16f + i * .145f), past, (1..3).map { k -> val f = Path(); f.moveTo(0f, 0f); val w = size.width - now; var a = 0f; while (a <= w) { f.lineTo(a, wave(i + 7, a) * .4f * (a / w) - a * .045f * k); a += step * 3 }; while (a > 0) { f.lineTo(a, wave(i + 7, a) * .4f * (a / w) + a * .045f * k); a -= step * 3 }; f.close(); f to Brush.horizontalGradient(listOf(c.copy(alpha = .3f), c.copy(alpha = .02f)), 0f, w) }) }
        val glow = Stroke(9f * density); val pen = Stroke(t.stroke * 1.2f * density, join = StrokeJoin.Round); val dots = PathEffect.dashPathEffect(floatArrayOf(3f * density, 5f * density))
        onDrawBehind { val slide = (time.value * speed).coerceAtMost(reach); lines.forEachIndexed { i, l -> clipRect(right = now) { translate(slide, l.y) { if (t.glow > 0) drawPath(l.past, l.c.copy(alpha = .2f * t.glow), style = glow); drawPath(l.past, l.c, style = pen) } }; val y = l.y + wave(i, now - slide); translate(now, y) { l.fog.forEach { (f, b) -> drawPath(f, b) } }; drawCircle(l.c, 4 * density, Offset(now, y)) }
            drawLine(t.accent, Offset(now, 0f), Offset(now, size.height), 1.5f * density, pathEffect = dots) } }) }
