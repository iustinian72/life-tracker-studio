package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.engine.Streak
import kotlin.math.*

private val WHITE = Color(0xFFF4F6F8); private val GREY = Color(0xFF7C848D); private val HAIR = Color(0xFF23272D)
/** The wide, narrow letters of the big numbers. */
@Composable private fun digits(size: TextUnit, w: FontWeight = FontWeight.SemiBold) = TextStyle(fontFamily = if (Host.linux) typeface(haveFont("Bahnschrift")) else FontFamily(haveFont("Bahnschrift")), fontSize = size, lineHeight = size * 1.02f, fontWeight = w, fontFeatureSettings = "tnum")
/** How much study there is today, and the goal, in minutes. */
private fun studied(st: Store): Pair<Int, Int> { val l = st.day(st.today); val goal = listOf(G.SCHOOL, G.OUTSIDE).sumOf { st.data.goal(it, st.today) ?: 0.0 }; return ((l.school ?: 0) + (l.outside ?: 0)) to (goal * 60).roundToInt() }

/** Everything goes away except the clock and the one thing. Space holds the clock, Escape leaves, and the time runs on. */
@Composable fun LockIn(st: Store, desk: Desk, close: () -> Unit) { val f = desk.focus; val t = th; val plan = st.day(st.today).plan; val (had, goal) = studied(st); val now = had + if (f.on && f.phase == Phase.WORK) f.worked else 0; val part = if (!f.on || f.total == 0) 0f else 1 - f.left / (f.total * 60f); val k by animateFloatAsState(part, tween(950, easing = LinearEasing)); val run = st.snap?.e?.streakNow(Streak.LOG) ?: 0; val clock = alive(desk, f.on && !f.paused); var still by remember { mutableStateOf(false) }
    LaunchedEffect(f.left / 5, f.paused) { still = f.on && !f.paused && System.nanoTime() - desk.used > 4_000_000_000 }; val quiet by animateFloatAsState(if (still) .0f else 1f, tween(700))
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF040506)).pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent().changes.forEach { it.consume() }; still = false } } }) { val big = min(maxWidth.value * .23f, maxHeight.value * .40f); val rest = f.on && f.phase != Phase.WORK
        Canvas(Modifier.fillMaxSize()) { val y = size.height * .5f + big * density * .66f; drawLine(HAIR, Offset(size.width * .12f, y), Offset(size.width * .88f, y), 2 * density); if (k > 0) { val x = size.width * (.12f + .76f * k); drawLine(if (rest) GREY else WHITE, Offset(size.width * .12f, y), Offset(x, y), 2.4f * density); val b = if (f.paused) .3f else .55f + .45f * sin(clock.value * 2.2f); drawCircle(Brush.radialGradient(listOf(Color(0xFF3D6BFF).copy(alpha = .8f * b), Color.Transparent), Offset(x, y), 26 * density), 26 * density, Offset(x, y)); drawCircle(WHITE, 3.4f * density, Offset(x, y)) } }
        Column(Modifier.align(Alignment.Center).semantics { contentDescription = f.clock }, horizontalAlignment = Alignment.CenterHorizontally) { Text(if (f.on) f.clock else "%d:00".format(f.pomo.work), color = if (f.paused || !f.on) GREY else WHITE, style = digits(big.sp), maxLines = 1, softWrap = false) }
        Column(Modifier.align(Alignment.TopStart).padding(44.dp, 38.dp).widthIn(max = 700.dp), Arrangement.spacedBy(6.dp)) { Txt(if (!f.on) "Ready" else if (rest) f.phase.label else if (f.paused) "On hold" else "Locked in", ty.label, if (f.on && !f.paused && !rest) Color(0xFF7E9BFF) else GREY); Text(plan.ifBlank { Speech.say("Nothing chosen for today") }, color = if (plan.isBlank()) GREY else WHITE, style = ty.big.copy(fontSize = ty.big.fontSize * 1.25f, lineHeight = ty.big.lineHeight * 1.2f), maxLines = 3) }
        Row(Modifier.align(Alignment.BottomStart).padding(44.dp, 40.dp).alpha(.35f + .65f * quiet), Arrangement.spacedBy(46.dp)) { @Composable fun num(v: String, s: String) = Column { Text(v, color = WHITE, style = digits(34.sp), maxLines = 1); Txt(s, ty.small, GREY, max = 1) }
            num(Fmt.dur(now / 60.0), if (goal > 0) "of ${Fmt.dur(goal / 60.0)} today" else "studied today"); num("${f.today}", if (f.today == 1) "round today" else "rounds today"); num("$run", "days in a row") }
        Row(Modifier.align(Alignment.BottomEnd).padding(44.dp, 40.dp).alpha(quiet), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { @Composable fun key(s: String, main: Boolean = false, go: () -> Unit) = Box(Modifier.background(if (main) WHITE else Color.Transparent, RoundedCornerShape(6.dp)).border(1.dp, if (main) WHITE else Color(0xFF343A42), RoundedCornerShape(6.dp)).press(s, shape = RoundedCornerShape(6.dp), f = go).padding(20.dp, 11.dp)) { Txt(s, ty.label, if (main) Color(0xFF040506) else WHITE, max = 1) }
            if (!f.on) { listOf(25, 50, 90).forEach { n -> key("$n min", n == 50) { f.start(n); Sound.of(Snd.GO) } } } else { key(if (f.paused) "Go on" else "Hold", true) { if (f.paused) f.go() else f.pause() }; key("Finish") { f.stop(true); Sound.of(Snd.REST) } }; key("Leave", go = close) } } }

/** What a day looks like to somebody who is serious about it: the count, and what is left. */
fun stern(st: Store, sn: Snap): Pair<String, String> { val run = sn.e.streakNow(Streak.LOG); val f = fields(st.data); val l = st.day(st.today); val n = f.count { it.get(l) != null }; val left = f.size - n; return (if (run >= 2) "Day $run" else "Day one") to (if (!st.canLog(st.today)) "Set your targets. It starts on 1 January." else if (left == 0) "Everything is logged. Now move the numbers." else "$n of ${f.size} logged. $left to go.") }
