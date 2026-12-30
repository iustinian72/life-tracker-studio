package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.engine.Conquest
import kotlinx.coroutines.delay
import kotlin.math.*

val Course.deep get() = Color(tone); val Course.glow get() = Color(bright)
private val PLOT_ICON = mapOf("make" to Icons.Rounded.Palette, "order" to Icons.Rounded.CreateNewFolder, "wild" to Icons.Rounded.Explore, "run" to Icons.AutoMirrored.Rounded.DirectionsRun, "lift" to Icons.Rounded.FitnessCenter, "money" to Icons.Rounded.Savings, "morning" to Icons.Rounded.WbTwilight, "social" to Icons.Rounded.Groups, "exam" to Icons.Rounded.HourglassBottom, "quit" to Icons.Rounded.LinkOff, "reset" to Icons.Rounded.Healing, "skill" to Icons.Rounded.Extension, "words" to Icons.AutoMirrored.Rounded.MenuBook, "home" to Icons.Rounded.Cottage, "sleep" to Icons.Rounded.NightsStay, "body" to Icons.Rounded.SportsGymnastics, "mind" to Icons.Rounded.WbSunny, "study" to Icons.Rounded.School, "screen" to Icons.Rounded.PhonelinkOff, "food" to Icons.Rounded.Restaurant, "free" to Icons.Rounded.Flag)
val Course.sign: ImageVector get() = PLOT_ICON[id] ?: Icons.Rounded.Flag
/** The colour of a campaign for letters and lines on a card. */ @Composable fun Course.ink() = th.let { t -> if (contrast(glow, t.panel) >= 2.6f) glow else lerp(deep, t.ink, .15f) }

/** One number: where it was, where it is, where it should be, with every change you made as a small flag. */
@Composable fun FrontCard(g: Campaign, f: FrontState, m: Modifier) { val t = th; val c = t.cat(f.cat); val k by animateFloatAsState(f.done.toFloat(), tween((1100 * t.motion).toInt())); Column(m.background(t.sunk.copy(alpha = .7f), corner()).padding(16.dp, 14.dp), Arrangement.spacedBy(9.dp)) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) { Ico(iconFor(f.label) ?: CAT_ICON.getValue(f.cat), c, 21.dp); Txt(f.label, ty.title, m = Modifier.weight(1f), max = 1); Txt(Fmt.pct(f.done), ty.head, if (f.done >= 1) t.words(t.levels[5]) else t.ink, max = 1) }
        Canvas(Modifier.fillMaxWidth().height(96.dp)) { val v = f.days; val n = g.c.days; val near = DoubleArray(v.size) { i -> val l = (max(0, i - 4)..i).map { v[it] }.filter { it.ok }; if (l.isEmpty()) NA else l.average() }; val all = v.filter { it.ok } + listOf(f.base, f.front.target).filter { it.ok }; if (all.isEmpty()) return@Canvas; var lo = all.min(); var hi = all.max(); if (hi - lo < 1e-9) { hi += 1; lo -= 1 }; val b = size.height - 6 * density; fun x(i: Int) = size.width * (i + .5f) / n
        fun y(q: Double) = b - ((q - lo) / (hi - lo)).toFloat() * (b - 10 * density)
            drawLine(c.copy(alpha = .5f), Offset(0f, y(f.front.target)), Offset(size.width, y(f.front.target)), 1.4f * density); if (!f.share && f.base.ok) { val p = Path(); for (i in 0 until n) { val q = y(g.line(f, i)); if (i == 0) p.moveTo(x(i), q) else p.lineTo(x(i), q) }; drawPath(p, t.ink.copy(alpha = .4f), style = Stroke(1.5f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * density, 5 * density)))) }
            v.forEachIndexed { i, q -> if (q.ok) drawCircle(if (g.hit(f, i) == true) c else t.dim.copy(alpha = .5f), 2.6f * density, Offset(x(i), y(q))) }; val p = Path(); var open = false; near.forEachIndexed { i, q -> if (q.ok) { if (open) p.lineTo(x(i), y(q)) else { p.moveTo(x(i), y(q)); open = true } } }; drawPath(p, c, style = Stroke(2.8f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)); g.decrees.forEach { d -> val i = d.day - g.c.start; if (i in 0 until n) { val o = x(i); drawLine(g.c.plan.glow.copy(alpha = .8f), Offset(o, 0f), Offset(o, b), density); drawPath(Path().apply { moveTo(o, 0f); lineTo(o + 9 * density, 3.5f * density); lineTo(o, 7 * density); close() }, g.c.plan.glow) } } }
        Canvas(Modifier.fillMaxWidth().height(9.dp)) { val r = CornerRadius(size.height / 2); drawRoundRect(t.ink.copy(alpha = .1f), cornerRadius = r); if (k > .005f) drawRoundRect(Brush.horizontalGradient(listOf(lerp(c, t.panel, .35f), c)), size = Size(max(size.height, size.width * k), size.height), cornerRadius = r) }
        Row { Txt("Before ${f.say(f.base)}", ty.small, t.dim, Modifier.weight(1f), 1); Txt("Now ${f.say(f.now)}", ty.label, max = 1); Txt("Target ${f.say(f.front.target)}", ty.small, t.dim, Modifier.weight(1f).wrapContentWidth(Alignment.End), 1) } } }

/** Every change on the way, with the day it was made and what came after. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun Decrees(st: Store, desk: Desk, g: Campaign, m: Modifier) { val t = th; val ink = g.c.plan.ink(); var x by remember { mutableStateOf("") }; fun add() { if (x.isBlank()) return; st.edit { it.decree(g.c.id, g.today, x) }; x = ""; Sound.of(Snd.CARD) }
    Card("Course corrections", m, "Not how it goes, but what you do differently. Each one stands on your charts as a flag") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Day ${g.day}", ty.label, ink, max = 1); Field(x, "No more phones in the bedroom", Modifier.weight(1f), done = ::add) { x = it.take(200) }; MainBtn("Correct course", Icons.Rounded.Explore, x.isNotBlank()) { add() } }
        if (g.decrees.isEmpty()) Txt("The first change is the hardest one to write down.", c = t.dim); g.decrees.reversed().forEach { d -> val e = remember(g, d.key) { g.echo(d) }; Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) { Column(Modifier.width(14.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.padding(top = 5.dp).size(11.dp).background(ink, CircleShape)); Box(Modifier.width(2.dp).weight(1f).background(ink.copy(alpha = .3f))) }
            Column(Modifier.weight(1f).padding(bottom = 10.dp), Arrangement.spacedBy(5.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Day ${d.day - g.c.start + 1}, ${Fmt.dm(d.day)}", ty.small, t.dim); Txt(d.text, ty.label, raw = true) }; IconBtn(Icons.Rounded.Close, "Take it off", size = 26.dp, tint = t.dim) { st.edit { it.repeal(d) } } }
                if (e.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { e.forEach { q -> Row(Modifier.background(t.words(tone(if (q.good) 5 else 2)).copy(alpha = .14f), PILL).padding(10.dp, 4.dp), Arrangement.spacedBy(6.dp)) { Txt(q.front.label, ty.small, max = 1); Txt("${q.front.say(q.before)} to ${q.front.say(q.after)}", ty.small, t.words(tone(if (q.good) 5 else 2)), max = 1) } } } } } }
        if (g.decrees.any { g.echo(it).isNotEmpty() }) Txt("The ten days before against the days since. It came after, which doesn't prove it came from it.", ty.small, t.dim) } }

/** The part of the journal that belongs to the flight. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun Notes(st: Store, g: Campaign, m: Modifier) { val t = th; val x = g.c.plan; val ink = x.ink(); var day by remember(g.c.id, g.today) { mutableStateOf(g.today) }; var ask by remember(day) { mutableStateOf(0) }
    Card("Flight log", m, "A journal of its own, only about this") { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { (max(g.c.start, g.today - 6)..g.today).forEach { d -> val has = g.notes.any { it.day == d }; val on = d == day; Column(Modifier.background(if (on) ink.copy(alpha = .26f) else t.sunk, corner()).border(1.2.dp, if (on) ink else Color.Transparent, corner()).press("Write for ${Fmt.wdm(d)}") { day = d }.padding(11.dp, 6.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (d == g.today) "Today" else Fmt.WD[Fmt.wd(d) - 1], ty.small, if (on) t.ink else t.dim, max = 1); Box(Modifier.padding(top = 3.dp).size(6.dp).background(if (has) ink else t.ink.copy(alpha = .14f), CircleShape)) } } }
        key(g.c.id, day) { LogEntry(st, g, day, PROMPTS[Math.floorMod(PROMPTS.indexOf(g.prompt) + ask + (g.today - day) * 3, PROMPTS.size)], ink) { ask++ } }
        val l = g.notes.filter { it.morale > 0 }; if (l.size >= 2) { Txt("Morale so far", ty.small, t.dim); Canvas(Modifier.fillMaxWidth().height(58.dp)) { fun p(f: FieldNote) = Offset(size.width * (f.day - g.c.start + .5f) / g.c.days, size.height * (1.02f - f.morale * .19f))
            for (i in 1..5) drawLine(t.ink.copy(alpha = .07f), Offset(0f, size.height * (1.02f - i * .19f)), Offset(size.width, size.height * (1.02f - i * .19f)), density); val q = Path(); l.forEachIndexed { i, f -> if (i == 0) q.moveTo(p(f).x, p(f).y) else q.lineTo(p(f).x, p(f).y) }; drawPath(q, ink, style = Stroke(2.4f * density, join = StrokeJoin.Round, cap = StrokeCap.Round)); l.forEach { drawCircle(t.panel, 5 * density, p(it)); drawCircle(ink, 3.6f * density, p(it)) } } }
        val past = g.notes.filter { it.day != day && it.text.isNotBlank() }.reversed(); if (past.size >= 4) { val a = past.last(); Column(Modifier.fillMaxWidth().background(ink.copy(alpha = .13f), corner()).padding(14.dp, 11.dp), Arrangement.spacedBy(4.dp)) { Txt("Where it began: day ${a.day - g.c.start + 1}", ty.small, t.dim); Txt(a.text, raw = true) } }
        (if (past.size >= 4) past.dropLast(1) else past).forEach { f -> Column(Modifier.fillMaxWidth().background(t.sunk.copy(alpha = .7f), corner()).then(if (f.day >= g.today - 6) Modifier.press("Change this entry") { day = f.day } else Modifier).padding(14.dp, 11.dp), Arrangement.spacedBy(4.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Day ${f.day - g.c.start + 1}, ${Fmt.wdm(f.day)}", ty.small, t.dim, Modifier.weight(1f)); if (g.won.getOrNull(f.day - g.c.start) == true) Ico(Icons.Rounded.RocketLaunch, ink, 14.dp); Spacer(Modifier.width(6.dp)); repeat(f.morale) { Ico(Icons.Rounded.LocalFireDepartment, ink, 14.dp) } }; Txt(f.text, raw = true) } } } }
@Composable private fun LogEntry(st: Store, g: Campaign, day: Int, question: String, ink: Color, other: () -> Unit) { val t = th; val n = g.notes.firstOrNull { it.day == day }; var text by remember { mutableStateOf(n?.text ?: "") }; var mood by remember { mutableStateOf(n?.morale ?: 0) }; var typed by remember { mutableStateOf(false) }; val keep by rememberUpdatedState { st.edit { it.fieldNote(g.c.id, day, mood, text) } }
    LaunchedEffect(text, mood) { if (typed) { delay(600); keep(); typed = false } }; DisposableEffect(Unit) { onDispose { if (typed) keep() } }
    Row(verticalAlignment = Alignment.CenterVertically) { Txt(question, ty.label, ink, Modifier.weight(1f)); IconBtn(Icons.Rounded.Refresh, "Another question", size = 28.dp, tint = t.dim, f = other) }; Field(text, "Write as much or as little as you like", Modifier.fillMaxWidth().heightIn(min = 110.dp), lines = true) { typed = true; text = it.take(4000) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Txt("Morale", ty.small, t.dim, Modifier.padding(end = 4.dp)); (1..5).forEach { i -> val on = mood >= i; Box(Modifier.size(34.dp).background(if (on) ink.copy(alpha = .28f) else t.sunk, CircleShape).press("Morale $i of 5", shape = CircleShape) { typed = true; mood = if (mood == i) 0 else i; Sound.of(Snd.TICK, i) }, Alignment.Center) { Ico(Icons.Rounded.LocalFireDepartment, if (on) ink else t.dim.copy(alpha = .6f), 19.dp) } }; Spacer(Modifier.weight(1f)); val w = text.split(Regex("\\s+")).count { it.isNotBlank() }; if (w > 0) Txt(if (w == 1) "1 word" else "$w words", ty.small, t.dim, max = 1) } }

/** Reads a target the way people type it. */
fun target(key: String, s: String): Double? { val q = S.entries.firstOrNull { it.name == key }; return when { key.startsWith("habit:") -> Parse.number(s.replace("%", ""))?.div(100)?.takeIf { it in .05..1.0 }; q?.f == "h" -> (if (':' in s || 'h' in s || 'm' in s) Parse.length(s)?.div(60) else Parse.number(s)); q?.f == "clock" -> Parse.clock(s)?.div(60)?.let { if (q == S.BED && it < 12) it + 24 else it }; else -> Parse.number(s) }?.takeIf { it.ok && it >= 0 } }
fun sayTarget(sn: Snap, key: String, v: Double): String = if (key.startsWith("habit:")) Fmt.pct(v) else S.entries.firstOrNull { it.name == key }?.let { Fmt.stat(it, v) } ?: sn.data.trackers.firstOrNull { "own:" + it.id == key }?.say(round(v * 10) / 10) ?: Fmt.trim(v)

