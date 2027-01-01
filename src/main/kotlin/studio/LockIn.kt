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

/** How much study there is today, and the goal, in minutes. */
private fun studied(st: Store): Pair<Int, Int> { val l = st.day(st.today); val goal = listOf(G.SCHOOL, G.OUTSIDE).sumOf { st.data.goal(it, st.today) ?: 0.0 }; return ((l.school ?: 0) + (l.outside ?: 0)) to (goal * 60).roundToInt() }

/** Everything goes away except the clock and the one thing. Your ship flies along the line, and the Moon waits. Space holds the clock, Escape leaves, and the time runs on. */
@Composable fun LockIn(st: Store, desk: Desk, close: () -> Unit) { val f = desk.focus; val t = th; val plan = st.day(st.today).plan; val (had, goal) = studied(st); val now = had + if (f.on && f.phase == Phase.WORK) f.worked else 0; val part = if (!f.on || f.total == 0) 0f else 1 - f.left / (f.total * 60f); val k by animateFloatAsState(part, tween(950, easing = LinearEasing)); val sn = st.snap; val run = sn?.e?.streakNow(Streak.LOG) ?: 0; var still by remember { mutableStateOf(false) }; val rest = f.on && f.phase != Phase.WORK; val live = f.on && !f.paused; val blue = Hue.of(Cat.PROD)
    LaunchedEffect(f.left / 5, f.paused) { still = f.on && !f.paused && System.nanoTime() - desk.used > 4_000_000_000 }; val quiet by animateFloatAsState(if (still) .0f else 1f, tween(700))
    fun at(s: Int) = java.time.LocalTime.now().plusSeconds(s.toLong()).let { "%02d:%02d".format(it.hour, it.minute) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Hue.SKY[0]).pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent().changes.forEach { it.consume() }; still = false } } }) { val w = maxWidth; val h = maxHeight; val big = min(w.value * .19f, h.value * .34f); val line = h * .655f; val from = w * .125f; val long = w * .75f; val dial = ty.big.copy(fontSize = big.sp, lineHeight = (big * 1.02f).sp, letterSpacing = (-big * .02f).sp)
        Canvas(Modifier.fillMaxSize().drawWithCache { val q = (2 * density).roundToInt().coerceAtLeast(1); var r = 977L; fun next(): Float { r = r * 6364136223846793005L + 1442695040888963407L; return ((r ushr 33) and 0xFFFFFF).toFloat() / 0xFFFFFF }
                val stars = List(120) { Triple(Offset((next() * size.width / q).toInt() * q.toFloat(), (next() * size.height / q).toInt() * q.toFloat()), next(), q / 2f) }; onDrawBehind { stars.forEach { (o, a, z) -> drawRect(Hue.STAR.copy(alpha = .25f + .6f * a), o, Size(max(1f, z * 1.2f), max(1f, z * 1.2f))) } } }) { val q = dot; fun grid(x: Float) = (x / q).roundToInt() * q
            val goalAt = Offset(size.width * .878f, size.height * .178f); moon(goalAt, min(size.width * .032f, size.height * .06f)); val y = grid(line.toPx()); val a = grid(from.toPx()); val b = grid((from + long).toPx()); drawRect(Hue.LINE, Offset(a, y), Size(b - a, 2 * q)); if (k > 0) drawRect(if (rest) Hue.QUIET else Hue.TEXT, Offset(a, y - q), Size(grid((b - a) * k), 4 * q)) }
        if (sn != null) { val high = h * .085f; TurnShip(shipLook(sn), Modifier.offset(from + long * k - high * .45f, line - high * .5f).size(high * .9f, high * 1.2f).alpha(if (live || !f.on) 1f else .6f)) }
        Box(Modifier.align(Alignment.TopCenter).padding(top = line - (big * 1.34f).dp).semantics { contentDescription = f.clock }) { Text(if (f.on) f.clock else "%d:00".format(f.pomo.work), color = if (f.paused || !f.on) Hue.QUIET else Hue.TEXT, style = dial, maxLines = 1, softWrap = false) }
        if (live) { if (k > .1f) Box(Modifier.offset(from, line + 22.dp)) { Txt("started ${at(f.left - f.total * 60)}", ty.small, Hue.QUIET, max = 1) }; Box(Modifier.offset(from, line + 22.dp).width(long), Alignment.TopEnd) { Txt("ends ${at(f.left)}", ty.small, Hue.QUIET, max = 1) } }
        Column(Modifier.align(Alignment.TopStart).padding(w * .042f, h * .06f).widthIn(max = w * .62f), Arrangement.spacedBy(6.dp)) { Txt(if (!f.on) "Ready" else if (rest) f.phase.label else if (f.paused) "On hold" else "Locked in", ty.label, if (live && !rest) blue else Hue.QUIET); Text(plan.ifBlank { Speech.say("Nothing chosen for today") }, color = if (plan.isBlank()) Hue.QUIET else Hue.TEXT, style = huge(1.1f), maxLines = 3) }
        Row(Modifier.align(Alignment.BottomStart).padding(w * .042f, h * .07f).alpha(.35f + .65f * quiet), Arrangement.spacedBy(w * .05f)) { @Composable fun num(v: String, s: String) = Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { Txt(v, huge(.85f), Hue.TEXT, max = 1); Txt(s, ty.small, Hue.QUIET, max = 1) }
            num(Fmt.dur(now / 60.0), if (goal > 0) "of ${Fmt.dur(goal / 60.0)} today" else "studied today"); num("${f.today}", if (f.today == 1) "round today" else "rounds today"); num("$run", "days in a row") }
        Column(Modifier.align(Alignment.BottomEnd).padding(w * .042f, h * .07f).alpha(quiet), Arrangement.spacedBy(12.dp), Alignment.End) { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { @Composable fun key(s: String, main: Boolean = false, go: () -> Unit) = Box(Modifier.background(if (main) t.accent else Hue.RAISED, PILL).press(s, shape = PILL, f = go).padding(20.dp, 11.dp)) { Txt(s, ty.label, if (main) t.onAccent else Hue.TEXT, max = 1) }
                if (!f.on) (listOf(25, 50, 90) + f.pomo.work).distinct().sorted().forEach { n -> key("$n min", n == f.pomo.work) { f.start(n); Sound.of(Snd.GO) } } else { key(if (f.paused) "Go on" else "Hold", true) { if (f.paused) f.go() else f.pause() }; key("Finish") { f.stop(true); Sound.of(Snd.REST) } }; key("Leave", go = close) }; Txt("Space holds the clock. Esc leaves, and the time runs on.", ty.small, Hue.QUIET, max = 1) } } }

/** What a day looks like to somebody who is serious about it: the count, and what is left. */
fun stern(st: Store, sn: Snap): Pair<String, String> { val run = sn.e.streakNow(Streak.LOG); val f = fields(st.data); val l = st.day(st.today); val n = f.count { it.get(l) != null }; val left = f.size - n; return (if (run >= 2) "Day $run" else "Day one") to (if (!st.canLog(st.today)) "Set your targets. It starts on 1 January." else if (left == 0) "Everything is logged. Now move the numbers." else "$n of ${f.size} logged. $left to go.") }
