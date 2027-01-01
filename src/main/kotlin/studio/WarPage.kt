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
@Composable fun FrontCard(g: Campaign, f: FrontState, m: Modifier) { val t = th; val c = t.cat(f.cat); val flag = t.accent; Column(m.background(t.sunk.copy(alpha = .45f), corner()).padding(16.dp, 14.dp), Arrangement.spacedBy(9.dp)) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) { Ico(iconFor(f.label) ?: CAT_ICON.getValue(f.cat), t.words(c), 21.dp); Txt(f.label, ty.title, m = Modifier.weight(1f), max = 1); if (f.done >= 1) Good(Fmt.pct(f.done), st = ty.head) else Txt(Fmt.pct(f.done), ty.head, max = 1) }
        Canvas(Modifier.fillMaxWidth().height(96.dp)) { val v = f.days; val n = g.c.days; val near = DoubleArray(v.size) { i -> val l = (max(0, i - 4)..i).map { v[it] }.filter { it.ok }; if (l.isEmpty()) NA else l.average() }; val all = v.filter { it.ok } + listOf(f.base, f.front.target).filter { it.ok }; if (all.isEmpty()) return@Canvas; var lo = all.min(); var hi = all.max(); if (hi - lo < 1e-9) { hi += 1; lo -= 1 }; val q = dot; val b = size.height - 4 * q; fun grid(x: Float) = (x / q).roundToInt() * q
fun x(i: Int) = grid(size.width * (i + .5f) / n)
            fun y(k: Double) = grid(b - ((k - lo) / (hi - lo)).toFloat() * (b - 8 * q))
            drawRect(t.line, Offset(0f, y(f.front.target)), Size(size.width, q)); if (!f.share && f.base.ok) for (i in 0 until n step 2) drawRect(t.dim, Offset(x(i), y(g.line(f, i))), Size(2 * q, q)); v.forEachIndexed { i, k -> if (k.ok) drawRect(if (g.hit(f, i) == true) lerp(t.sunk, c, .75f) else t.line, Offset(x(i) - q, y(k) - q), Size(2 * q, 2 * q)) }
            var old = -1; near.forEachIndexed { i, k -> if (k.ok) { if (old >= 0) { val a = y(near[old]); val e = y(k); drawRect(c, Offset(x(old), a), Size(x(i) - x(old) + 2 * q, 2 * q)); drawRect(c, Offset(x(i), min(a, e)), Size(2 * q, abs(a - e) + 2 * q)) }; old = i } }; g.decrees.forEach { d -> val i = d.day - g.c.start; if (i in 0 until n) { drawRect(flag, Offset(x(i), 0f), Size(q, b)); drawRect(flag, Offset(x(i) + q, 0f), Size(4 * q, 3 * q)) } } }
        Blocks(f.done, c, Modifier.fillMaxWidth())
        Row { Txt("Before ${f.say(f.base)}", ty.small, t.dim, Modifier.weight(1f), 1); Txt("Now ${f.say(f.now)}", ty.label, max = 1); Txt("Target ${f.say(f.front.target)}", ty.small, t.dim, Modifier.weight(1f).wrapContentWidth(Alignment.End), 1) } } }

/** Every change on the way, with the day it was made and what came after. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun Decrees(st: Store, desk: Desk, g: Campaign, m: Modifier) { val t = th; val ink = g.c.plan.ink(); var x by remember { mutableStateOf("") }; fun add() { if (x.isBlank()) return; st.edit { it.decree(g.c.id, g.today, x) }; x = ""; Sound.of(Snd.CARD) }
    Card("Course corrections", m, "Not how it goes, but what you do differently. Each one stands on your charts as a flag") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Day ${g.day}", ty.label, ink, max = 1); Field(x, "No more phones in the bedroom", Modifier.weight(1f), done = ::add) { x = it.take(200) }; MainBtn("Correct course", Icons.Rounded.Explore, x.isNotBlank()) { add() } }
        if (g.decrees.isEmpty()) Txt("The first change is the hardest one to write down.", c = t.dim); g.decrees.reversed().forEach { d -> val e = remember(g, d.key) { g.echo(d) }; Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) { Column(Modifier.width(14.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.padding(top = 5.dp).size(10.dp).background(ink)); Box(Modifier.width(2.dp).weight(1f).background(t.line)) }
            Column(Modifier.weight(1f).padding(bottom = 10.dp), Arrangement.spacedBy(5.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Day ${d.day - g.c.start + 1}, ${Fmt.dm(d.day)}", ty.small, t.dim); Txt(d.text, ty.label, raw = true) }; IconBtn(Icons.Rounded.Close, "Take it off", size = 26.dp, tint = t.dim) { st.edit { it.repeal(d) } } }
                if (e.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { e.forEach { q -> Row(Modifier.background(t.words(tone(if (q.good) 5 else 2)).copy(alpha = .14f), PILL).padding(10.dp, 4.dp), Arrangement.spacedBy(6.dp)) { Txt(q.front.label, ty.small, max = 1); Txt("${q.front.say(q.before)} to ${q.front.say(q.after)}", ty.small, t.words(tone(if (q.good) 5 else 2)), max = 1) } } } } } }
        if (g.decrees.any { g.echo(it).isNotEmpty() }) Txt("The ten days before against the days since. It came after, which doesn't prove it came from it.", ty.small, t.dim) } }

/** The part of the journal that belongs to the flight. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun Notes(st: Store, g: Campaign, m: Modifier) { val t = th; val x = g.c.plan; val ink = x.ink(); var day by remember(g.c.id, g.today) { mutableStateOf(g.today) }; var ask by remember(day) { mutableStateOf(0) }
    Card("Flight log", m, "A journal of its own, only about this") { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { (max(g.c.start, g.today - 6)..g.today).forEach { d -> val has = g.notes.any { it.day == d }; val on = d == day; Column(Modifier.background(if (on) t.accent else t.sunk, PILL).press("Write for ${Fmt.wdm(d)}", shape = PILL) { day = d }.padding(13.dp, 7.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (d == g.today) "Today" else Fmt.WD[Fmt.wd(d) - 1], ty.small, if (on) t.onAccent else t.dim, max = 1); Box(Modifier.padding(top = 4.dp).size(6.dp).background(if (on) (if (has) t.onAccent else t.accent) else if (has) ink else t.line)) } } }
        key(g.c.id, day) { LogEntry(st, g, day, PROMPTS[Math.floorMod(PROMPTS.indexOf(g.prompt) + ask + (g.today - day) * 3, PROMPTS.size)], ink) { ask++ } }
        val l = g.notes.filter { it.morale > 0 }; if (l.size >= 2) { Txt("Morale so far", ty.small, t.dim); Canvas(Modifier.fillMaxWidth().height(58.dp)) { val q = dot; fun grid(x: Float) = (x / q).roundToInt() * q
fun p(f: FieldNote) = Offset(grid(size.width * (f.day - g.c.start + .5f) / g.c.days), grid(size.height * (1.02f - f.morale * .19f)))
            for (i in 1..5) drawRect(t.hair, Offset(0f, grid(size.height * (1.02f - i * .19f))), Size(size.width, q)); l.zipWithNext { a, b -> val u = p(a); val v = p(b); drawRect(ink, u, Size(v.x - u.x + 2 * q, 2 * q)); drawRect(ink, Offset(v.x, min(u.y, v.y)), Size(2 * q, abs(u.y - v.y) + 2 * q)) }; l.forEach { drawRect(t.ink, p(it) - Offset(q, q), Size(4 * q, 4 * q)) } } }
        val past = g.notes.filter { it.day != day && it.text.isNotBlank() }.reversed(); if (past.size >= 4) { val a = past.last(); Column(Modifier.fillMaxWidth().background(t.sunk, corner()).padding(14.dp, 11.dp), Arrangement.spacedBy(4.dp)) { Txt("Where it began: day ${a.day - g.c.start + 1}", ty.small, t.dim); Txt(a.text, raw = true) } }
        (if (past.size >= 4) past.dropLast(1) else past).forEach { f -> Column(Modifier.fillMaxWidth().background(t.sunk.copy(alpha = .7f), corner()).then(if (f.day >= g.today - 6) Modifier.press("Change this entry") { day = f.day } else Modifier).padding(14.dp, 11.dp), Arrangement.spacedBy(4.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Day ${f.day - g.c.start + 1}, ${Fmt.wdm(f.day)}", ty.small, t.dim, Modifier.weight(1f)); if (g.won.getOrNull(f.day - g.c.start) == true) Ico(Icons.Rounded.RocketLaunch, ink, 14.dp); Spacer(Modifier.width(6.dp)); repeat(f.morale) { Ico(Icons.Rounded.LocalFireDepartment, ink, 14.dp) } }; Txt(f.text, raw = true) } } } }
@Composable private fun LogEntry(st: Store, g: Campaign, day: Int, question: String, ink: Color, other: () -> Unit) { val t = th; val n = g.notes.firstOrNull { it.day == day }; var text by remember { mutableStateOf(n?.text ?: "") }; var mood by remember { mutableStateOf(n?.morale ?: 0) }; var typed by remember { mutableStateOf(false) }; val keep by rememberUpdatedState { st.edit { it.fieldNote(g.c.id, day, mood, text) } }
    LaunchedEffect(text, mood) { if (typed) { delay(600); keep(); typed = false } }; DisposableEffect(Unit) { onDispose { if (typed) keep() } }
    Row(verticalAlignment = Alignment.CenterVertically) { Txt(question, ty.label, ink, Modifier.weight(1f)); IconBtn(Icons.Rounded.Refresh, "Another question", size = 28.dp, tint = t.dim, f = other) }; Field(text, "Write as much or as little as you like", Modifier.fillMaxWidth().heightIn(min = 110.dp), lines = true) { typed = true; text = it.take(4000) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Txt("Morale", ty.small, t.dim, Modifier.padding(end = 4.dp)); (1..5).forEach { i -> val on = mood >= i; Box(Modifier.size(34.dp).background(t.sunk, PILL).press("Morale $i of 5", shape = PILL) { typed = true; mood = if (mood == i) 0 else i; Sound.of(Snd.TICK, i) }, Alignment.Center) { Ico(Icons.Rounded.LocalFireDepartment, if (on) ink else t.dim.copy(alpha = .6f), 19.dp) } }; Spacer(Modifier.weight(1f)); val w = text.split(Regex("\\s+")).count { it.isNotBlank() }; if (w > 0) Txt(if (w == 1) "1 word" else "$w words", ty.small, t.dim, max = 1) } }

/** Reads a target the way people type it. */
fun target(key: String, s: String): Double? { val q = S.entries.firstOrNull { it.name == key }; return when { key.startsWith("habit:") -> Parse.number(s.replace("%", ""))?.div(100)?.takeIf { it in .05..1.0 }; q?.f == "h" -> (if (':' in s || 'h' in s || 'm' in s) Parse.length(s)?.div(60) else Parse.number(s)); q?.f == "clock" -> Parse.clock(s)?.div(60)?.let { if (q == S.BED && it < 12) it + 24 else it }; else -> Parse.number(s) }?.takeIf { it.ok && it >= 0 } }
fun sayTarget(sn: Snap, key: String, v: Double): String = if (key.startsWith("habit:")) Fmt.pct(v) else S.entries.firstOrNull { it.name == key }?.let { Fmt.stat(it, v) } ?: sn.data.trackers.firstOrNull { "own:" + it.id == key }?.say(round(v * 10) / 10) ?: Fmt.trim(v)

