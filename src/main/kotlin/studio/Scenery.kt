package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import com.lifetracker.app.engine.*
import kotlinx.coroutines.delay
import java.time.LocalTime
import kotlin.math.*

/** Seconds that pass only while somebody looks: the window is in front and the mouse or a key moved in the last minute. */
@Composable fun alive(desk: Desk, on: Boolean = true, pause: Long = 34): State<Float> { val s = remember { mutableStateOf(0f) }; val front = inFront; if (on && th.motion > 0) LaunchedEffect(front) { var last = 0L; while (front) { if (System.nanoTime() - desk.used < 60_000_000_000) withFrameNanos { n -> if (last != 0L) s.value += ((n - last) / 1e9f).coerceAtMost(.1f); last = n } else last = 0L; delay(pause) } }; return s }

/** What lies behind the cards: light of the hour, a grid that wakes up near the mouse, shooting stars, and the tide of today's score. */
@Composable fun Scenery(st: Store, desk: Desk) { val t = th
    if (fx(Fx.DAYLIGHT)) { var h by remember { mutableStateOf(LocalTime.now().let { it.hour + it.minute / 60f }) }; LaunchedEffect(Unit) { while (true) { delay(120_000); h = LocalTime.now().let { it.hour + it.minute / 60f } } }; Canvas(Modifier.fillMaxSize()) { daylight(h, t.dark) } }
    if (fx(Fx.GRID)) { val gap = with(LocalDensity.current) { 30f * density }; var size by remember { mutableStateOf(Size.Zero) }; val all = remember(size, gap) { ArrayList<Offset>().also { l -> var y = gap / 2; while (y < size.height) { var x = gap / 2; while (x < size.width) { l += Offset(x, y); x += gap }; y += gap } } }
        val clock = alive(desk); Canvas(Modifier.fillMaxSize().graphicsLayer { }) { if (size != this.size) size = this.size; drawPoints(all, PointMode.Points, t.ink.copy(alpha = .09f), 2.2f * density, StrokeCap.Round) }
        Canvas(Modifier.fillMaxSize()) { clock.value; desk.mouse?.let { m -> val r = 7; val cx = (m.x / gap).toInt(); val cy = (m.y / gap).toInt(); for (i in cx - r..cx + r) for (j in cy - r..cy + r) { val o = Offset(gap / 2 + i * gap, gap / 2 + j * gap); val k = 1 - (o - m).getDistance() / (r * gap); if (k > 0) drawCircle(lerp(t.accent, t.accent2, k).copy(alpha = .75f * k), (1.2f + 2.4f * k) * density, o) } } } }
    if (fx(Fx.COMET) && t.dark) { val clock = alive(desk); val stars = remember { val r = java.util.Random(5); List(70) { floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat()) } }; Canvas(Modifier.fillMaxSize()) { val s = clock.value; stars.forEach { (x, y, z) -> drawCircle(Color.White.copy(alpha = (.12f + .3f * z) * (.6f + .4f * sin(s * (.5f + z) + x * 40))), (.6f + z) * density, Offset(x * size.width, y * size.height)) }
        val each = 7f; val n = (s / each).toInt(); val p = (s - n * each) / 1.15f; if (p < 1f && n > 0) { val r = java.util.Random(n * 31L); val a = Offset((.1f + .8f * r.nextFloat()) * size.width, r.nextFloat() * size.height * .45f); val d = Offset((if (r.nextBoolean()) 1 else -1) * size.width * .3f, size.height * .22f); val q = 1 - (1 - p) * (1 - p); val o = a + d * q; val tail = d * (.24f * (1 - p)); drawLine(Brush.linearGradient(listOf(Color.White.copy(alpha = .9f * (1 - p)), Color.Transparent), o, o - tail), o, o - tail, 2.2f * density, StrokeCap.Round); drawCircle(Color.White.copy(alpha = 1 - p), 2 * density, o) } } }
    if (fx(Fx.TIDE)) { val clock = alive(desk); val sn = st.snap; val v = sn?.e?.let { e -> e[S.LIFE][e.li].takeIf { it.ok } } ?: 0.0; val k by animateFloatAsState((v / 100).toFloat(), tween(1600)); Canvas(Modifier.fillMaxSize()) { val s = clock.value; for (w in 0..2) { val p = Path(); val top = size.height * (1 - .24f * k) + w * 12 * density; p.moveTo(0f, size.height); for (i in 0..60) { val x = size.width * i / 60; p.lineTo(x, top + sin(i * .16f * (1 + w * .35f) + s * (.55f + w * .2f) + w * 2) * (9 - w * 2) * density) }; p.lineTo(size.width, size.height); p.close(); drawPath(p, (if (w == 1) t.accent2 else t.accent).copy(alpha = if (t.dark) .13f else .10f)) } } } }
/** Gold in the morning, clear at noon, red in the evening and blue at night. */
private fun lightOf(h: Float): Pair<Color, Float> = when { h < 5 || h >= 21.5f -> Color(0xFF2B3FBF) to .5f; h < 9 -> Color(0xFFFFB648) to .12f; h < 16.5f -> Color(0xFFBFE3FF) to .5f; else -> Color(0xFFFF6A4D) to .9f }
private fun androidx.compose.ui.graphics.drawscope.DrawScope.daylight(h: Float, dark: Boolean) { val (c, at) = lightOf(h); val o = Offset(size.width * at, if (h in 9f..16.5f) -size.height * .2f else size.height * .06f); drawCircle(Brush.radialGradient(listOf(c.copy(alpha = if (dark) .26f else .3f), Color.Transparent), o, size.width * .75f), size.width * .75f, o) }

/** A stripe of light that crosses a button every few seconds. */
@Composable fun Modifier.sheen(shape: Shape): Modifier { if (!fx(Fx.SHEEN)) return this; val s = drift(true); return clip(shape).drawWithContent { drawContent(); val p = (s.value % 5f) / .9f; if (p < 1f) { val x = size.width * (-.4f + 1.8f * p); val w = size.height * 1.1f; drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = .38f), Color.Transparent), Offset(x - w, 0f), Offset(x + w, size.height * .7f))) } } }

/** Watches today: every new value sends up a few sparks from where the mouse is. */
@Composable fun LogSparks(st: Store, desk: Desk) { if (!fx(Fx.LOGGED)) return; val t = th; val l = st.day(st.today); val n = remember(l, st.data.cats) { fields(st.data).count { it.get(l) != null } + l.habits.size + l.workouts.size + if (l.note.isBlank()) 0 else 1 }; val was = remember(st.today, st.demo) { intArrayOf(n) }; val d = LocalDensity.current.density
    LaunchedEffect(n) { if (n == was[0] + 1) desk.mouse?.let { m -> desk.motes.ring(m, t.accent, d); desk.motes.burst(m, listOf(t.accent, t.accent2) + t.cats, d, 16, 230f) }; was[0] = n } }
