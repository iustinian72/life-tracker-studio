package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** Puts everything a sentence said into its day, as one step to undo. */
fun Store.take(h: Heard, d: Int) { if (h.bits.isEmpty() || !canLog(d)) return; edit { a -> val was = a.days[d] ?: DayLog(); val l = h.into(was).let { if (it == was) was else it.owned(was) }; a.copy(days = if (l == was) a.days else if (l.blank) a.days - d else a.days + (d to l), txs = a.txs + h.txs) }; mark("sentence") }

/** What a sentence was understood as, in the colours of its lines. A click leaves one out. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun HeardRow(h: Heard, drop: Set<Int>, flip: (Int) -> Unit) { val t = th
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(7.dp), itemVerticalAlignment = Alignment.CenterVertically) { h.bits.forEachIndexed { i, b -> val on = i !in drop; val c = b.cat?.let { t.cat(it) } ?: t.accent
            Row(Modifier.background(if (on) c.copy(alpha = .26f) else t.sunk, PILL).press(if (on) "Leave out ${b.label}" else "Take ${b.label} back in", shape = PILL) { flip(i) }.padding(13.dp, 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ico(if (on) Icons.Rounded.Check else Icons.Rounded.Close, if (on) c else t.dim, 17.dp); Txt(b.label, ty.label, if (on) t.ink else t.dim, max = 1); Txt(b.value, ty.small, t.dim, max = 1) } }
        if (h.lost.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) { Ico(Icons.AutoMirrored.Rounded.HelpOutline, tone(2), 17.dp); Txt("Not understood: " + h.lost.joinToString(", "), ty.small, tone(2), max = 1) } } }

/** The habit that pulls the others along, as falling stones. Only shown when it holds up against luck. */
@Composable fun DominoCard(sn: Snap, m: Modifier) { val d = remember(sn) { domino(sn.e, sn.ins.anchors) } ?: return; val t = th; val c = t.cat(Cat.HABITS); val fall = remember(d.name) { Animatable(if (t.motion > 0) 0f else 1f) }; LaunchedEffect(d.name) { if (t.motion > 0) { kotlinx.coroutines.delay(500); fall.animateTo(1f, tween(1500, easing = LinearEasing)) } }
    Card("Your first domino", m, "The habit that pulls the others along. Tested against luck, but only an experiment can prove it") { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(28.dp), Alignment.CenterVertically) { val n = min(6, d.rest.size)
        Column(Modifier.width((300 * t.tall).dp), Arrangement.spacedBy(8.dp)) { Canvas(Modifier.fillMaxWidth().height(110.dp)) { val w = 15 * density; val h = 80 * density; val floor = size.height - 5 * density; val step = min(44 * density, size.width / (n + 2)); val x0 = (size.width - step * (n + 1)) / 2; drawLine(t.sunk, Offset(0f, floor + 2), Offset(size.width, floor + 2), 5 * density, StrokeCap.Round)
                for (i in n downTo 0) { val k = ((fall.value * (n + 2) - i) / 1.4f).coerceIn(0f, 1f).let { it * it }; val x = x0 + i * step; val top = Offset(x, floor - h); rotate((if (i == n) 74f else 58f) * k, Offset(x + w, floor)) { drawRoundRect(if (i == 0) c else lerp(c, t.sunk, .25f + .5f * i / (n + 1)), top, Size(w, h), CornerRadius(4 * density)); drawCircle(Color.White.copy(alpha = .85f), 2.4f * density, Offset(x + w / 2, floor - h * .72f)); drawCircle(Color.White.copy(alpha = .85f), 2.4f * density, Offset(x + w / 2, floor - h * .28f)) } } }
            Txt(d.name, ty.head, c, max = 1, raw = true); Txt("On its ${d.days} days you finish ${Fmt.pct(d.with)} of your other habits. Without it, ${Fmt.pct(d.without)}.", ty.small, t.dim) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) { d.rest.take(6).forEach { (name, a, b) -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Txt(name, m = Modifier.weight(1f), max = 1, raw = true); Txt(Fmt.pct(b), ty.small, t.dim, Modifier.width(44.dp), 1); Canvas(Modifier.weight(1.4f).height(10.dp)) { val r = CornerRadius(size.height / 2); drawRoundRect(t.sunk, cornerRadius = r); drawRoundRect(c, size = Size(max(size.height, size.width * a.toFloat()), size.height), cornerRadius = r); drawLine(t.ink, Offset(size.width * b.toFloat(), -2f), Offset(size.width * b.toFloat(), size.height + 2), 2 * density) }; Txt(Fmt.pct(a), ty.label, c, Modifier.width(48.dp), 1) } } } } } }
