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
        Banner(Modifier.fillMaxWidth().fillMaxHeight(.30f).alpha(if (at == 0) .8f else .16f))
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 24.dp), Alignment.Center) { val wide = maxWidth.value / t.tall > 760; AnimatedContent(at, transitionSpec = { val ms = (260 * t.motion).toInt().coerceAtLeast(1); fadeIn(tween(ms)) togetherWith fadeOut(tween(ms / 2)) }) { n -> Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), Arrangement.spacedBy(22.dp), Alignment.CenterHorizontally) {
            @Composable fun title(x: String, y: String) { Txt(x, ty.big.copy(fontSize = ty.big.fontSize * 1.8f, lineHeight = ty.big.lineHeight * 1.7f, textAlign = TextAlign.Center)); Txt(y, ty.title.copy(fontWeight = FontWeight.Normal, textAlign = TextAlign.Center), t.dim, Modifier.widthIn(max = (760 * t.tall).dp)) }
            @Composable fun next(s: String) = BigBtn(s, Icons.AutoMirrored.Rounded.ArrowForward, true, Modifier.width((420 * t.tall).dp)) { go(at + 1) }
            when (n) {
                0 -> { title("Life Tracker Studio", "Your days on a big screen."); val now = Speech.of(st); val ro = Speech.ro; Row(Modifier.width((420 * t.tall).dp), Arrangement.spacedBy(12.dp)) { listOf("English" to Tongue.entries.first { it.label == "English" }, "Rom\u00E2n\u0103" to Tongue.entries.first { it.label != "English" && it.label.startsWith("Rom") }).forEach { (x, k) -> val on = (x == "English") != ro; Box(Modifier.weight(1f).height((64 * t.tall).dp).background(if (on) t.accent.copy(alpha = .16f) else t.panel, corner()).border(if (on) 2.dp else 1.dp, if (on) t.accent else t.line, corner()).press(x) { if (now != k) { st.flag("lang", k.name); Speech.use(k) } }, Alignment.Center) { Txt(x, ty.title, raw = true) } } }; next("Next") }
                1 -> { title("What's your name?", "Only this PC knows it. You can leave it empty."); Column(Modifier.width((420 * t.tall).dp), Arrangement.spacedBy(12.dp)) { Field(name, "Your first name", Modifier.fillMaxWidth(), st = ty.head, focus = true, pad = 16.dp, done = { go(2) }) { name = it.take(20) }; CoinPick(st) }; next("Next") }
                else -> { title("How do you want to start?", "Everything stays on this PC. You can do the others later too."); val tiles: List<@Composable (Modifier) -> Unit> = listOf(
                    { m -> Way(Icons.Rounded.Smartphone, "Connect my phone", "You already use Life Tracker on Android. Your days come over your own Wi-Fi.", true, m) { done { desk.settings = SetTab.PHONE; desk.page = Page.SETTINGS; desk.link?.add() } } },
                    { m -> Way(Icons.Rounded.Edit, "Start here", "Write down your first day on this PC.", false, m) { done { st.fresh(); desk.page = Page.TODAY } } },
                    { m -> Way(Icons.Rounded.FileOpen, "Open a backup", "A file you saved from the phone or from this app.", false, m) { choose()?.let { f -> done { st.bringIn(f, ask = true) } } } },
                    { m -> Way(Icons.Rounded.Visibility, "Just look around", "An example year that isn't yours. Leave it with one click.", false, m) { done { st.showSample(true); desk.page = Page.TODAY } } })
                    Column(Modifier.widthIn(max = (980 * t.tall).dp), Arrangement.spacedBy(16.dp)) { tiles.chunked(if (wide) 2 else 1).forEach { r -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(16.dp)) { r.forEach { it(Modifier.weight(1f).fillMaxHeight()) } } } } } } } } }
        if (at > 0) Box(Modifier.align(Alignment.TopStart).padding(24.dp)) { BigBtn("Back", Icons.AutoMirrored.Rounded.ArrowBack, false) { go(at - 1) } } } }
/** A button that can't be missed. */
@Composable fun BigBtn(s: String, i: androidx.compose.ui.graphics.vector.ImageVector?, main: Boolean, m: Modifier = Modifier, f: () -> Unit) { val t = th; val on = if (!main) t.ink else if (contrast(t.accent, Color.Black) > contrast(t.accent, Color.White)) Color.Black else Color.White; Row(m.heightIn(min = (54 * t.tall).dp).background(if (main) t.accent else t.panel, corner()).then(if (main) Modifier else Modifier.border(1.dp, t.line, corner())).press(s, f = f).padding(22.dp, 12.dp), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { if (i != null) Ico(i, on, 22.dp); Txt(s, ty.title, on, max = 1) } }
/** One way to begin, large enough to be read from a chair. */
@Composable private fun Way(i: androidx.compose.ui.graphics.vector.ImageVector, a: String, b: String, main: Boolean, m: Modifier, f: () -> Unit) { val t = th; Row(m.heightIn(min = (132 * t.tall).dp).background(if (main) t.accent.copy(alpha = .12f) else t.panel, corner()).border(if (main) 2.dp else 1.dp, if (main) t.accent else t.line, corner()).press(a, f = f).padding(24.dp), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) { Box(Modifier.size((60 * t.tall).dp).background(t.accent.copy(alpha = .18f), PILL), Alignment.Center) { Ico(i, t.accent, 32.dp) }; Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { Txt(a, ty.head); Txt(b, ty.body, t.dim) } } }
/** Lines that grow from the past into fog, the app's one idea in a picture. The shapes are made once and only slide: new ones for every frame would pile up in the graphics card. */
@Composable private fun Banner(m: Modifier) { val t = th; val time = drift(true)
    Box(m.clipToBounds().drawWithCache { val now = size.width * .64f; val speed = 9f * density; val reach = speed * 40; val step = 7f * density
        fun wave(i: Int, x: Float) = (sin(x / density * .011f + i * 1.9f) + .5f * sin(x / density * .031f + i * 4.1f)) * size.height * .045f
        class Line(val c: Color, val y: Float, val past: Path, val fog: List<Pair<Path, Brush>>); val lines = (0..5).map { i -> val c = t.cats[i]; val past = Path(); var x = -reach; while (x <= now + step) { if (x == -reach) past.moveTo(x, wave(i, x)) else past.lineTo(x, wave(i, x)); x += step }
            Line(c, size.height * (.16f + i * .145f), past, (1..3).map { k -> val f = Path(); f.moveTo(0f, 0f); val w = size.width - now; var a = 0f; while (a <= w) { f.lineTo(a, wave(i + 7, a) * .4f * (a / w) - a * .045f * k); a += step * 3 }; while (a > 0) { f.lineTo(a, wave(i + 7, a) * .4f * (a / w) + a * .045f * k); a -= step * 3 }; f.close(); f to Brush.horizontalGradient(listOf(c.copy(alpha = .3f), c.copy(alpha = .02f)), 0f, w) }) }
        val glow = Stroke(9f * density); val pen = Stroke(t.stroke * 1.2f * density, join = StrokeJoin.Round); val dots = PathEffect.dashPathEffect(floatArrayOf(3f * density, 5f * density))
        onDrawBehind { val slide = (time.value * speed).coerceAtMost(reach); lines.forEachIndexed { i, l -> clipRect(right = now) { translate(slide, l.y) { if (t.glow > 0) drawPath(l.past, l.c.copy(alpha = .2f * t.glow), style = glow); drawPath(l.past, l.c, style = pen) } }; val y = l.y + wave(i, now - slide); translate(now, y) { l.fog.forEach { (f, b) -> drawPath(f, b) } }; drawCircle(l.c, 4 * density, Offset(now, y)) }
            drawLine(t.accent, Offset(now, 0f), Offset(now, size.height), 1.5f * density, pathEffect = dots) } }) }

/** Both of them side by side, each doing something. */
@Composable fun PetPick(st: Store, large: Boolean = false) { val t = th; val still = t.motion <= 0; var k by remember { mutableStateOf(0) }; LaunchedEffect(still) { while (!still) { kotlinx.coroutines.delay(420); k++ } }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { PETS.forEach { p -> val on = st.pet === p; val show = if (!on) (if (k % 9 == 8) "sitblink" else "sit") else if (p === JENICA) listOf("sithappy", "sit", "sithappy", "sit", "lie", "bread", "bread2", "bread", "bread2", "bread", "derp", "derp")[k % 12] else listOf("sithappy", "sit", "sithappy", "sit", "bow", "bow", "wag", "stand", "wag", "sit_read", "sit_read", "sit_read")[k % 12]
        Column(Modifier.width(((if (large) 330 else 250) * t.tall).dp).background(if (on) t.accent.copy(alpha = .16f) else t.ink.copy(alpha = .05f), corner()).border(if (on) 2.dp else 1.dp, if (on) t.accent else t.line, corner()).press("Choose ${p.name}") { st.choosePet(p) }.padding(18.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { PetArt(show, (if (large) 5 else 3).dp * t.tall.coerceAtMost(1.2f), pet = p); Txt(p.name, ty.head, max = 1); Txt(p.about, ty.small.copy(textAlign = TextAlign.Center), t.dim) } } } }
