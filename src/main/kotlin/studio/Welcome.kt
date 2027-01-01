package com.lifetracker.studio

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

/** How many times "Next" can be pressed. */ const val WELCOME_STEPS = 2
/** The first minute, in three pages: the language, a name, and where to begin. Everything else can wait. */
@Composable fun Welcome(st: Store, desk: Desk, choose: () -> java.io.File?) { val t = th; val ty = ty; var name by remember { mutableStateOf(st.data.name) }; var at by remember { mutableStateOf(0) }; val fr = remember { FocusRequester() }; val last = WELCOME_STEPS
    fun done(go: () -> Unit = {}) { val n = name.trim().take(20); if (n != st.data.name) st.edit { it.copy(prefs = if (n.isEmpty()) it.prefs - "name" else it.prefs + ("name" to n)) }; st.welcome(); go() }
    fun go(n: Int) { at = n.coerceIn(0, last) }
    LaunchedEffect(at) { if (at != 1) runCatching { fr.requestFocus() } }
    Box(Modifier.fillMaxSize().ground().focusRequester(fr).focusable().onPreviewKeyEvent { e -> if (e.type != KeyEventType.KeyDown) false else when (e.key) { Key.Enter, Key.NumPadEnter -> if (at < last) { go(at + 1); true } else false; else -> false } }) {
        BoxWithConstraints(Modifier.fillMaxSize()) { val k = t.tall; val wide = maxWidth.value / k > 980; val two = maxWidth.value / k > 820; val low = maxHeight.value / k < 760; val sky = (maxHeight.value * if (low) .2f else .3f).dp; val ro = Speech.ro; val gl = glass; val stand = gl.pane.goal()
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height(sky).drawWithCache { val q = (2 * density).roundToInt().coerceAtLeast(1); val w = ceil(size.width / q).toInt(); val h = ceil(size.height / q).toInt(); val view = skyView(w, h, emptyList(), listOf(Rect(0f, 0f, w * .42f, h.toFloat())), gl, .84f); onDrawBehind { drawImage(view, dstSize = IntSize(w * q, h * q), filterQuality = FilterQuality.None); goalOrMoon(stand, Offset(size.width * .84f, size.height * .54f), min(96 * density, size.height * .36f)) } }, Alignment.CenterStart) {
                    Column(Modifier.padding(start = if (wide) 80.dp else 30.dp), Arrangement.spacedBy(4.dp)) { Txt("Life Tracker Studio", huge(if (low) 1.1f else 1.5f), gl.text, max = 1); Txt(if (at == 0) "Your days on a big screen." else "Flight check, ${at + 1} of ${last + 1}", ty.title, gl.quiet, max = 1) } }
                Box(Modifier.fillMaxWidth().height(4.dp).background(gl.frame))
                Row(Modifier.widthIn(max = (1240 * k).dp).fillMaxWidth().weight(1f).padding(if (wide) 40.dp else 20.dp, if (low) 14.dp else 28.dp), Arrangement.spacedBy(16.dp)) {
                    if (wide) Plate("Flight check", Modifier.width((300 * k).dp), "$at of ${last + 1}", if (at > 0) t.good else t.dim) { listOf(Triple("Language", if (ro) "Rom\u00E2n\u0103" else "English", 0), Triple("Crew", listOf(name.trim(), Speech.coin.code).filter { it.isNotEmpty() }.joinToString(", "), 1), Triple("Start", "How do you want to start?", 2)).forEach { (n, v, i) -> val on = i == at
                            Row(Modifier.fillMaxWidth().background(if (on) t.here else t.sunk, PILL).then(if (i < at) Modifier.press("Back to $n", shape = PILL) { go(i) } else Modifier).padding(16.dp, 13.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Tickbox(i < at, if (i < at) t.good else t.accent); Column { Txt(n, ty.label, if (on) t.words(t.accent) else t.ink, max = 1); if (i <= at) Txt(v, ty.small, t.dim, max = 1, raw = i < 2) } } }; Txt("Everything can be changed later in Settings", ty.small, t.dim) }
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(14.dp)) { Column(Modifier.fillMaxWidth().tile(t.panel, t.line).padding(if (low) 20.dp else 30.dp), Arrangement.spacedBy(if (low) 12.dp else 18.dp)) {
                            @Composable fun title(x: String, y: String) { Txt(x, huge(1.1f)); Txt(y, ty.body, t.dim) }
                            when (at) {
                                0 -> { title("Language", "You can change it at any time."); val now = Speech.of(st); Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { listOf("English" to Tongue.entries.first { it.label == "English" }, "Rom\u00E2n\u0103" to Tongue.entries.first { it.label != "English" && it.label.startsWith("Rom") }).forEach { (x, l) -> val on = (x == "English") != ro; Row(Modifier.weight(1f).height((64 * k).dp).background(if (on) t.here else t.sunk, PILL).press(x, shape = PILL) { if (now != l) { st.flag("lang", l.name); Speech.use(l) } }.padding(horizontal = 20.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Tickbox(on, t.accent); Txt(x, ty.title, max = 1, raw = true) } } } }
                                1 -> { title("What's your name?", "Only this PC knows it. You can leave it empty."); Field(name, "Your first name", Modifier.fillMaxWidth(), st = ty.head, focus = true, pad = 16.dp, done = { go(2) }) { name = it.take(20) }; CoinPick(st) }
                                else -> { title("How do you want to start?", "Everything stays on this PC. You can do the others later too."); val tiles: List<@Composable (Modifier) -> Unit> = listOf(
                                    { m -> Way(Icons.Rounded.Smartphone, "Connect my phone", "You already use Life Tracker on Android. Your days come over your own Wi-Fi.", true, m) { done { desk.settings = SetTab.PHONE; desk.page = Page.SETTINGS; desk.link?.add() } } },
                                    { m -> Way(Icons.Rounded.Edit, "Start here", "Write down your first day on this PC.", false, m) { done { st.fresh(); desk.page = Page.TODAY } } },
                                    { m -> Way(Icons.Rounded.FileOpen, "Open a backup", "A file you saved from the phone or from this app.", false, m) { choose()?.let { f -> done { st.bringIn(f, ask = true) } } } },
                                    { m -> Way(Icons.Rounded.Visibility, "Just look around", "An example year that isn't yours. Leave it with one click.", false, m) { done { st.showSample(true); desk.page = Page.TODAY } } })
                                    tiles.chunked(if (two) 2 else 1).forEach { r -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) { r.forEach { it(Modifier.weight(1f).fillMaxHeight()) } } } } } }
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { if (at > 0) BigBtn("Back", null, false) { go(at - 1) }; Spacer(Modifier.weight(1f)); if (at < last) BigBtn("Next", null, true, Modifier.width((260 * k).dp)) { go(at + 1) } } } } } } } }
/** A button that can't be missed. */
@Composable fun BigBtn(s: String, i: androidx.compose.ui.graphics.vector.ImageVector?, main: Boolean, m: Modifier = Modifier, f: () -> Unit) { val t = th; val on = if (!main) t.ink else if (contrast(t.accent, Color.Black) > contrast(t.accent, Color.White)) Color.Black else Color.White; Row(m.heightIn(min = (54 * t.tall).dp).background(if (main) t.accent else t.sunk, PILL).press(s, shape = PILL, f = f).padding(22.dp, 12.dp), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { if (i != null) Ico(i, on, 22.dp); Txt(s, ty.title, on, max = 1) } }
/** One way to begin, large enough to be read from a chair. */
@Composable private fun Way(i: androidx.compose.ui.graphics.vector.ImageVector, a: String, b: String, main: Boolean, m: Modifier, f: () -> Unit) { val t = th; Row(m.heightIn(min = (104 * t.tall).dp).background(if (main) t.here else t.sunk, PILL).press(a, shape = PILL, f = f).padding(20.dp, 16.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) { Ico(i, if (main) t.words(t.accent) else t.dim, 32.dp); Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { Txt(a, ty.head); Txt(b, ty.body, t.dim) } } }
/** Both of them side by side, each doing something. */
@Composable fun PetPick(st: Store, large: Boolean = false) { val t = th; val still = t.motion <= 0; var k by remember { mutableStateOf(0) }; LaunchedEffect(still) { while (!still) { kotlinx.coroutines.delay(420); k++ } }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { PETS.forEach { p -> val on = st.pet === p; val show = if (!on) (if (k % 9 == 8) "sitblink" else "sit") else if (p === JENICA) listOf("sithappy", "sit", "sithappy", "sit", "lie", "bread", "bread2", "bread", "bread2", "bread", "derp", "derp")[k % 12] else listOf("sithappy", "sit", "sithappy", "sit", "bow", "bow", "wag", "stand", "wag", "sit_read", "sit_read", "sit_read")[k % 12]
        Column(Modifier.width(((if (large) 330 else 250) * t.tall).dp).background(if (on) t.accent.copy(alpha = .16f) else t.ink.copy(alpha = .05f), corner()).border(if (on) 2.dp else 1.dp, if (on) t.accent else t.line, corner()).press("Choose ${p.name}") { st.choosePet(p) }.padding(18.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { PetArt(show, (if (large) 5 else 3).dp * t.tall.coerceAtMost(1.2f), pet = p); Txt(p.name, ty.head, max = 1); Txt(p.about, ty.small.copy(textAlign = TextAlign.Center), t.dim) } } } }
