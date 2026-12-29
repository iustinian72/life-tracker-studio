package com.lifetracker.studio

import androidx.compose.animation.core.*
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
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

/** Where a wheel of [n] fields stops when it is turned by [angle] degrees and the pointer is at the top. */
fun wheelAt(n: Int, angle: Float): Int = if (n < 1) -1 else ((((360 - angle % 360) + 360) % 360) / (360f / n)).toInt().coerceIn(0, n - 1)
/** For people who can't decide: write the choices, turn the wheel. Fair, and it clicks. */
@OptIn(ExperimentalTextApi::class) @Composable fun DecideSheet(st: Store, close: () -> Unit) = Over(close, Modifier.padding(16.dp).width(820.dp)) { val t = th; val tm = rememberTextMeasurer(); val type = ty; val own = rememberCoroutineScope(); val a = st.data; val first = remember { st.flag("wheel") ?: habitsOn(a, st.today).map { a.habitName(it, st.today) }.take(6).let { if (it.size < 2) listOf("Go for a walk", "Read a chapter", "Call a friend", "Tidy one thing") else it }.joinToString("\n") }; var text by remember { mutableStateOf(first) }; val l = text.split("\n", ",").map { it.trim() }.filter { it.isNotEmpty() }.take(12); val turn = remember { Animatable(0f) }; var got by remember { mutableStateOf(-1) }; var busy by remember { mutableStateOf(false) }
    fun go() { if (busy || l.size < 2) return; busy = true; got = -1; st.flag("wheel", text); own.launch { var last = wheelAt(l.size, turn.value); val to = turn.value + 360 * 5 + java.util.Random().nextFloat() * 360; val click = launch { snapshotFlow { wheelAt(l.size, turn.value) }.collect { if (it != last) { last = it; Sound.of(Snd.TICK) } } }; turn.animateTo(to, tween(if (t.motion <= 0) 1 else 3600, easing = CubicBezierEasing(.12f, .7f, .1f, 1f))); click.cancel(); got = wheelAt(l.size, turn.value); busy = false; Sound.of(Snd.WIN) } }
    Row(verticalAlignment = Alignment.CenterVertically) { Txt("Let the wheel decide", ty.head, m = Modifier.weight(1f)); IconBtn(Icons.Rounded.Close, "Close", f = close) }
    Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(26.dp), Alignment.CenterVertically) { Canvas(Modifier.size(380.dp).press("Turn the wheel", shape = androidx.compose.foundation.shape.CircleShape) { go() }) { val r = size.width / 2 - 14 * density; val o = Offset(size.width / 2, size.height / 2); if (l.isNotEmpty()) { val s = 360f / l.size; rotate(turn.value, o) { l.forEachIndexed { i, x -> val c = t.cats[i % 7].let { if (l.size % 7 == 1 && i == l.size - 1) t.accent2 else it }; drawArc(if (got == i) lerp(c, Color.White, .28f) else c, -90 + i * s, s, true, Offset(o.x - r, o.y - r), Size(2 * r, 2 * r)); drawArc(t.panel, -90 + i * s, s, true, Offset(o.x - r, o.y - r), Size(2 * r, 2 * r), style = Stroke(2 * density)); rotate(i * s + s / 2, o) { rotate(-90f, o) { word(tm, x, type.label, if (contrast(c, Color.White) > 3f) Color.White else Color.Black, o.x + r * .94f, o.y, 1f, r * .62f, middle = true, raw = true) } } } } }
            drawCircle(t.panel, 26 * density, o); drawCircle(t.accent, 13 * density, o); drawPath(Path().apply { moveTo(o.x - 14 * density, 2f); lineTo(o.x + 14 * density, 2f); lineTo(o.x, 34 * density); this.close() }, t.ink) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(12.dp)) { Txt("One choice per line, up to twelve.", ty.small, t.dim); Field(text, "Pizza\nPasta\nSoup", Modifier.fillMaxWidth().heightIn(min = 170.dp, max = 230.dp), lines = true) { text = it.take(600); got = -1 }; if (got in l.indices) Column(Modifier.fillMaxWidth().background(t.shine, corner()).padding(16.dp)) { Txt("It's settled", ty.small, t.onShine); Txt(l[got], ty.head, t.onShine, raw = true) }; MainBtn(if (got >= 0) "Again" else "Turn the wheel", Icons.Rounded.Casino, l.size > 1 && !busy) { go() }; Txt("Disappointed by the answer? Then you know what you wanted.", ty.small, t.dim) } } }

/** A minute of slow breathing: four seconds in, six out. */
@Composable fun BreatheSheet(st: Store, close: () -> Unit) = Over(close, Modifier.padding(16.dp).width(520.dp)) { val t = th; var s by remember { mutableStateOf(0f) }; LaunchedEffect(Unit) { var last = 0L; while (s < 60) withFrameMillis { if (last != 0L) s += (it - last) / 1000f; last = it }; st.mark("breathe"); Sound.of(Snd.REST) }; val c = s % 10; val inn = c < 4; val k = if (inn) c / 4 else 1 - (c - 4) / 6; val e = .5f - .5f * cos(k * PI.toFloat()); val done = s >= 60
    Row(verticalAlignment = Alignment.CenterVertically) { Txt("One minute", ty.head, m = Modifier.weight(1f)); IconBtn(Icons.Rounded.Close, "Close", f = close) }; Column(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) { Box(Modifier.size(330.dp), Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val o = Offset(size.width / 2, size.height / 2); val r = size.width * (.2f + .24f * if (done) .6f else e); for (i in 3 downTo 1) drawCircle(t.accent.copy(alpha = .09f), r * (1 + i * .22f * (.4f + e)), o); drawCircle(Brush.linearGradient(listOf(t.accent, t.accent2)), r, o); drawArc(t.ink.copy(alpha = .3f), -90f, 6 * s, false, Offset(6f, 6f), Size(size.width - 12, size.height - 12), style = Stroke(4 * density, cap = StrokeCap.Round)) }; Txt(if (done) "Good" else if (inn) "In" else "Out", ty.big, t.onShine) }; Txt(if (done) "Your shoulders are lower now." else "In through the nose, out twice as slowly.", c = t.dim); if (done) MainBtn("Done", Icons.Rounded.Check) { close() } } }

/** What was going on around this day before: the page of a year, half a year or a month ago. */
@Composable fun LookBack(st: Store, desk: Desk, sn: Snap, m: Modifier = Modifier) { val t = th; val x = remember(sn) { Diary.back(Diary.entries(sn.data), st.today) } ?: return; Card(x.first, m, Fmt.date(x.second.day), { TextBtn("Read on", Icons.Rounded.AutoStories) { desk.page = Page.JOURNAL } }) { Txt("“" + x.second.text.trim().take(320) + (if (x.second.text.trim().length > 320) "…" else "") + "”", ty.body, max = 6, raw = true) } }
