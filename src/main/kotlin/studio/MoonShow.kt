package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** A show over the whole window. */
class Blast(val kind: Kind, val course: Course, val title: String, val text: String, /** Reached the Moon or its orbit. */ val moon: Boolean = true, /** How far the rocket is built. */ val parts: Int = 0, /** What it flies to, by [Goal]. */ val to: Int = 1, /** Its [Grade], from 1. */ val rank: Int = 1) { enum class Kind(val long: Float) { LAUNCH(com.lifetracker.studio.LAUNCH), STAGE(com.lifetracker.studio.STAGE), LANDING(com.lifetracker.studio.LANDING) } }

/** Plays a launch, a stage coming off or a landing. A click skips to the end, and another one closes it. */
@Composable fun MoonShow(x: Blast, close: () -> Unit) { val t = th; val still = t.motion <= 0; var s by remember(x) { mutableStateOf(if (still) x.kind.long else 0f) }; val c = x.course; val shut by rememberUpdatedState(close); val said = remember(x) { HashSet<Int>() }
    LaunchedEffect(x) { fun once(n: Int, at: Float, snd: Snd, step: Int = 0) { if (s >= at && said.add(n)) Sound.of(snd, step) }; var last = 0L; while (s < x.kind.long) withFrameNanos { n -> if (last != 0L) s += ((n - last) / 1e9f).coerceAtMost(.05f); last = n; when (x.kind) { Blast.Kind.LAUNCH -> { for (i in 0..2) once(i, i + .05f, Snd.BEEP, 3 - i); once(3, 3f, Snd.BEEP, 0); once(4, 3f, Snd.ROAR) }; Blast.Kind.STAGE -> { once(0, .85f, Snd.CLUNK); once(1, 1.7f, Snd.MEDAL) }; Blast.Kind.LANDING -> { once(0, 4f, Snd.LAND); once(1, 5.2f, if (x.moon) Snd.LEVEL else Snd.DONE) } } }; if (x.kind == Blast.Kind.STAGE) shut() }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(x) { detectTapGestures { if (s < x.kind.long) s = x.kind.long else shut() } }.semantics { contentDescription = Speech.say(x.title) }) { Canvas(Modifier.fillMaxSize()) { when (x.kind) { Blast.Kind.LAUNCH -> launchShow(s, c.deep, c.glow, x.parts, x.rank); Blast.Kind.STAGE -> stageShow(s, c.deep, c.glow, x.parts, x.rank); Blast.Kind.LANDING -> landingShow(s, c.deep, c.glow, x.moon, x.parts, x.to, x.rank) } }
        val big = ty.big.copy(fontSize = ty.big.fontSize * 2.1f, lineHeight = ty.big.lineHeight * 1.9f, textAlign = TextAlign.Center); if (x.kind == Blast.Kind.LAUNCH && s < 3f) { val k = s % 1f; Text("${3 - s.toInt()}", Modifier.align(Alignment.Center).graphicsLayer { scaleX = 1.9f - .9f * min(1f, k * 3.2f); scaleY = scaleX; alpha = min(1f, k * 5) * (1 - ((k - .72f) / .28f).coerceIn(0f, 1f)); translationY = -size.height * .55f }, color = Color.White, style = big.copy(fontSize = big.fontSize * 3.2f, lineHeight = big.lineHeight * 3f)) }
        val from = when (x.kind) { Blast.Kind.LAUNCH -> 5.9f; Blast.Kind.STAGE -> 1.2f; Blast.Kind.LANDING -> 5f }; val k = ((s - from) / .7f).coerceIn(0f, 1f); if (k > 0) Column(Modifier.align(if (x.kind == Blast.Kind.LANDING) Alignment.TopCenter else Alignment.BottomCenter).padding(40.dp, 64.dp).graphicsLayer { alpha = k; translationY = (1 - k) * 40 * density }, Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { Text(Speech.say(x.title), color = Color.White, style = big.copy(shadow = Shadow(Color.Black, Offset(0f, 3f), 16f))); Text(Speech.say(x.text), color = Color.White.copy(alpha = .92f), style = ty.head.copy(textAlign = TextAlign.Center, shadow = Shadow(Color.Black, Offset(0f, 2f), 12f))); if (s >= x.kind.long && x.kind != Blast.Kind.STAGE) Txt("Click to go on", ty.small, Color.White.copy(alpha = .75f)) } } }

/** A bar with stripes that flow through it, like fuel. */
@Composable fun Tube(name: String, value: String, k: Double, c: Color, clock: State<Float>, m: Modifier = Modifier, marks: List<Float> = emptyList(), on: Color = Color.White) { val g by animateFloatAsState(k.toFloat().coerceIn(0f, 1f), tween((1300 * th.motion).toInt(), easing = CubicBezierEasing(.16f, .9f, .3f, 1f))); Column(m.semantics(true) {}, Arrangement.spacedBy(5.dp)) { Row { Txt(name, ty.small, on.copy(alpha = .8f), Modifier.weight(1f), 1); Txt(value, ty.label, on, max = 1) }
    Canvas(Modifier.fillMaxWidth().height(18.dp)) { val r = CornerRadius(size.height / 2); drawRoundRect(on.copy(alpha = .13f), cornerRadius = r); val w = size.width * g; if (w > 2) { val shape = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, max(size.height, w), size.height, r)) }; clipPath(shape) { drawRect(Brush.horizontalGradient(listOf(lerp(c, Color.Black, .35f), c, lerp(c, Color.White, .45f)), 0f, max(size.height, w))); val gap = 18 * density; val go = (clock.value * 22 * density) % gap; var x = -size.height + go; while (x < w) { drawLine(Color.White.copy(alpha = .17f), Offset(x, size.height), Offset(x + size.height, 0f), 5 * density); x += gap }; drawRect(Color.White.copy(alpha = .22f), size = Size(w, size.height * .36f)) }; drawCircle(Color.White.copy(alpha = .35f + .25f * sin(clock.value * 5)), size.height * .30f, Offset(max(size.height, w) - size.height / 2, size.height / 2)) }; marks.forEach { drawLine(on.copy(alpha = .8f), Offset(size.width * it, -2 * density), Offset(size.width * it, size.height + 2 * density), 1.5f * density) } } } }

/** One small field for every day of the flight: a flame for a good burn, dark for none, and the rest still to come. */
@Composable fun Tape(g: Campaign, m: Modifier, clock: State<Float>) { val c = g.c.plan; val say = "${g.wins} of ${g.day} days were good burns"; Canvas(m.semantics { contentDescription = Speech.say(say) }) { val n = g.c.days; val rows = if (size.width / n < 11 * density) 2 else 1; val per = (n + rows - 1) / rows; val w = size.width / per; val h = size.height / rows; for (i in 0 until n) { val o = Offset(w * (i % per + .5f), h * (i / per + .5f)); val r = min(w, h) * .40f; val won = g.won.getOrNull(i); val now = i == g.day - 1 && !g.due; if (i < g.day && won == true) { drawCircle(c.glow.copy(alpha = .25f), r * 1.45f, o); drawPath(Path().apply { val f = r * (1.05f + .10f * sin(clock.value * 6 + i)); moveTo(o.x, o.y - f * 1.15f); cubicTo(o.x + f * .95f, o.y - f * .1f, o.x + f * .75f, o.y + f, o.x, o.y + f); cubicTo(o.x - f * .75f, o.y + f, o.x - f * .95f, o.y - f * .1f, o.x, o.y - f * 1.15f); close() }, Brush.verticalGradient(listOf(Color.White, c.glow, lerp(c.glow, Color(0xFFFF7A2F), .6f)), o.y - r, o.y + r)) } else drawCircle(Color.White.copy(alpha = if (i < g.day) .30f else .12f), r * .62f, o, style = if (i < g.day && won == false) Stroke(1.6f * density) else Fill); if (now) drawCircle(Color.White.copy(alpha = .6f + .4f * sin(clock.value * 3)), r * 1.5f, o, style = Stroke(1.6f * density)) } } }
