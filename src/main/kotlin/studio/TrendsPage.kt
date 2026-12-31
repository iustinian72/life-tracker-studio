package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.engine.Look
import kotlinx.coroutines.*
import kotlin.math.*

/** The pages under Trends, side by side. */
@Composable fun TrendStrip(st: Store, desk: Desk) { val n = st.snap?.w?.open?.count { it.level == 1 } ?: 0; Row(Modifier.fillMaxWidth().padding(start = if (th.soft) 6.dp else 20.dp, end = 20.dp, top = 8.dp, bottom = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Tabs(TRENDS, desk.page, { p -> if (p == Page.TRENDS) "Overview" else if (p == Page.ALERTS && n > 0) "${p.label} $n" else p.label }) { desk.page = it; desk.keep() } } }

/** One thing at a time: how it goes, what goes with it, and what tomorrow looks like. Everything finer is one tab away. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun TrendsPage(st: Store, desk: Desk) { val t = th; val sn = st.snap ?: return; val e = sn.e; val opts = remember(sn) { listOf(S.LIFE) + e.cats.map { S.of(it) } + listOf(S.SLEEP, S.STEPS, S.STUDY, S.PHONE).filter { it.cat in e.cats && sn.data.shows(it) } }; var pick by remember { mutableStateOf(S.LIFE) }; val s = if (pick in opts) pick else S.LIFE; var span by remember { mutableStateOf(90) }; val c = if (s.cat == null) t.accent else t.cat(s.cat); val wide = LocalRoom.current >= 1050
    val v = remember(sn, s, span) { e.last(e[s], span) }; val now = v.filter { it.ok }.let { if (it.isEmpty()) NA else it.average() }; val old = remember(sn, s, span) { e[s].toList().dropLast(span).takeLast(span).filter { it.ok }.let { if (it.size < min(5, span / 4)) NA else it.average() } }; val diff = now - old
    if (!st.demo && e.daysLogged < 3) { val left = 3 - e.daysLogged; Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) { Column(Modifier.widthIn(max = (560 * t.tall).dp).pane().padding(32.dp), Arrangement.spacedBy(12.dp)) { Ico(Icons.Rounded.Timeline, t.accent, 48.dp); Txt("Your first line needs three days", ty.big); Txt(if (left == 1) "One more day, and you'll see here how it goes." else "$left more days, and you'll see here how it goes.", ty.title.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal), t.dim); if (st.canLog(st.today) && !e.logged[e.ti]) BigBtn("Log today", Icons.Rounded.Edit, true) { desk.page = Page.TODAY } } }; return }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = if (t.soft) 6.dp else 20.dp, end = 22.dp, top = 8.dp, bottom = 22.dp), Arrangement.spacedBy(16.dp)) {
        Tabs(opts, s, { x -> if (x == S.LIFE) "Life Score" else if (x.cat != null && x == S.of(x.cat!!)) x.cat!!.short else x.label }) { pick = it }
        Column(Modifier.fillMaxWidth().ledge().lit().pane().padding(24.dp, 20.dp), Arrangement.spacedBy(14.dp)) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) { Txt(if (now.ok) Fmt.stat(s, now) else "–", ty.big.copy(fontSize = ty.big.fontSize * 2.1f, lineHeight = ty.big.lineHeight * 1.9f), max = 1, raw = true); Column(Modifier.weight(1f)) { Txt("average of the last $span days", ty.title, t.dim); if (diff.ok && old != 0.0) { val good = if (s.dir < 0) diff < 0 else diff > 0; Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { val k = if (abs(diff / old) < .01 || s.dir == 0) t.dim else tone(if (good) 5 else 2); Ico(if (diff >= 0) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown, k, 20.dp); Txt(if (diff >= 0) "${Fmt.pct(abs(diff / old))} more than the $span days before" else "${Fmt.pct(abs(diff / old))} less than the $span days before", ty.small, t.dim, max = 1) } } }; Tabs(listOf(30, 90, 365), span, { if (it == 365) "Year" else "$it days" }) { span = it } }
            Trace(v, c, s.cat == null || s == S.of(s.cat!!), Modifier.fillMaxWidth().height(if (wide) 330.dp else 240.dp)); Row { Txt(Fmt.date(e.today - span + 1), ty.small, t.dim, Modifier.weight(1f), raw = true); Txt("Today", ty.small, t.dim) } }
        val say = sn.say; val near = remember(sn, s) { (say.helps.map { it to 1 } + say.hurts.map { it to -1 }).filter { (x, _) -> s == S.LIFE || x.second.about.any { it == s || s.cat != null && s == S.of(s.cat!!) && it.cat == s.cat } }.take(4) }
        Pair2(Modifier.fillMaxWidth(), !wide, { m -> Card("What goes with it", m, "", { TextBtn("All links", Icons.Rounded.Hub) { desk.page = Page.PATTERNS } }) { if (near.isEmpty()) Txt(if (e.daysLogged < 20) "Links between things you track appear here after two or three months." else "Nothing is certain enough yet.", c = t.dim); near.forEach { (x, q) -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Ico(if (q > 0) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbDown, tone(if (q > 0) 5 else 2), 19.dp); Txt(x.first) } } } }) { m -> Column(m, Arrangement.spacedBy(16.dp)) {
            sn.fc.all[s]?.takeIf { sn.fc.hasEnough && it.value.ok }?.let { f -> Card("Tomorrow", Modifier.fillMaxWidth()) { Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) { Txt(Fmt.stat(s, f.value), ty.big, c, max = 1, raw = true); Txt("Most likely between ${Fmt.stat(s, f.lo)} and ${Fmt.stat(s, f.hi)}", c = t.dim) } } }
            Card("Icarus", Modifier.fillMaxWidth(), if (sn.w.open.isEmpty()) "Nothing needs your attention" else "", { TextBtn("All alerts", Icons.Rounded.NotificationsActive) { desk.page = Page.ALERTS } }) { sn.w.open.take(2).forEach { x -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(tone(if (x.level == 1) 1 else if (x.level == 2) 2 else 6), CircleShape)); Column { Txt(x.name, ty.label, max = 1); Txt(x.detail ?: x.rule, ty.small, t.dim, max = 2) } } } } } }
        Card("The last year", Modifier.fillMaxWidth(), "One square a day. A click opens it on the timeline") { Year(e, s, c) { d -> desk.page = Page.TIMELINE; desk.sideOpen = true; desk.goTo(d) } } } }
/** Every day as a faint dot, the usual course as a stroke. */
@Composable private fun Trace(v: List<Double>, c: Color, score: Boolean, m: Modifier) { val t = th; val g by animateFloatAsState(1f, tween((900 * t.motion).toInt())); Canvas(m) { val on = v.filter { it.ok }; if (on.size < 2) return@Canvas; var lo = on.min(); var hi = on.max(); if (score) { lo = min(lo, 40.0); hi = 100.0 }; val pad = (hi - lo).coerceAtLeast(1e-6) * .08; lo -= pad; hi += pad
    fun y(x: Double) = (size.height * (1 - (x - lo) / (hi - lo))).toFloat()
    fun x(i: Int) = size.width * i / (v.size - 1)
        for (k in 0..4) drawLine(t.line, Offset(0f, size.height * k / 4), Offset(size.width, size.height * k / 4), density)
    val w = max(3, v.size / 14); val avg = v.indices.map { i -> v.subList(max(0, i - w + 1), i + 1).filter { it.ok }.let { if (it.isEmpty()) NA else it.average() } }; val p = Path(); val f = Path(); var first = -1; var last = 0; avg.forEachIndexed { i, a -> if (a.ok) { if (first < 0) { p.moveTo(x(i), y(a)); f.moveTo(x(i), size.height); f.lineTo(x(i), y(a)); first = i } else { p.lineTo(x(i), y(a)); f.lineTo(x(i), y(a)) }; last = i } }; f.lineTo(x(last), size.height); f.close()
    clipRect(right = size.width * g + 6 * density) { drawPath(f, Brush.verticalGradient(listOf(c.copy(alpha = .28f), Color.Transparent))); v.forEachIndexed { i, a -> if (a.ok) drawCircle(t.dim.copy(alpha = .45f), (if (v.size > 120) 1.4f else 2.4f) * density, Offset(x(i), y(a))) }; drawPath(p, c, style = Stroke(3 * density, cap = StrokeCap.Round, join = StrokeJoin.Round)); if (avg[last].ok) { drawCircle(c.copy(alpha = .3f), 10 * density, Offset(x(last), y(avg[last]))); drawCircle(Color.White, 4.5f * density, Offset(x(last), y(avg[last]))) } } } }
@Composable private fun Year(e: Engine, s: S, c: Color, open: (Int) -> Unit) { val t = th; val n = 371; val lead = Fmt.wd(e.today) ; val v = remember(e, s) { (0 until n).map { i -> val d = e.today - (n - 7 + lead) + 1 + i; if (d > e.today) null else d to e[s].getOrElse(d - e.first) { NA } } }; val on = v.mapNotNull { it?.second?.takeIf { q -> q.ok } }; val lo = on.minOrNull() ?: 0.0; val hi = on.maxOrNull() ?: 1.0; val say = "${on.size} days of the last year have a value"
    BoxWithConstraints(Modifier.fillMaxWidth()) { val q = maxWidth / 53; Canvas(Modifier.fillMaxWidth().height(q * 7).semantics { contentDescription = Speech.say(say) }.pointerInput(v) { detectTapGestures { o -> val w = size.width / 53f; v.getOrNull((o.x / w).toInt().coerceIn(0, 52) * 7 + (o.y / w).toInt().coerceIn(0, 6))?.let { open(it.first) } } }) { val w = size.width / 53; v.forEachIndexed { i, x -> if (x != null) { val k = if (x.second.ok) ((x.second - lo) / (hi - lo).coerceAtLeast(1e-9)).toFloat() else 0f; drawRoundRect(if (x.second.ok) lerp(t.sunk, c, .18f + .82f * k) else t.sunk, Offset(i / 7 * w + w * .08f, i % 7 * w + w * .08f), Size(w * .84f, w * .84f), CornerRadius(w * .2f)) } } } } }
