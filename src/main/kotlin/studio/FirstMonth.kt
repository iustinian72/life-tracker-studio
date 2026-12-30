package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import java.awt.FileDialog
import java.io.File
import kotlin.math.*

/* What helps from the first day on: the next stop, days from another app, a letter about the week and habits that tick themselves. */

/** One thing to do today, or a memory of the best day while there are no links yet. Nothing when there is nothing true to say. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun NextStop(st: Store, desk: Desk, sn: Snap, m: Modifier = Modifier) { val t = th; var off by remember { mutableStateOf(st.flag("stepoff") == "${st.today}") }; if (off) return
    val s by produceState<NextStep?>(null, sn) { value = withContext(Dispatchers.Default) { runCatching { nextStep(sn) }.getOrNull() } }; val g = remember(sn) { glimpse(sn) }; val step = s; if (step == null && g == null) return
    val c = if (step != null) t.cat(step.stat.cat ?: Cat.PROD) else t.cat(Cat.MOOD); val line = t.ink.copy(alpha = .16f)
    Row(m.fillMaxWidth().ledge().pane().drawBehind { val y = size.height / 2; val w = 5 * density; drawLine(c, Offset(0f, y), Offset(44 * density, y), w); drawLine(line, Offset(44 * density, y), Offset(size.width, y), w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12 * density, 10 * density))) }.padding(horizontal = 24.dp, vertical = 13.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).background(t.panel, CircleShape).border(4.dp, c, CircleShape), Alignment.Center) { Ico(if (step == null) Icons.Rounded.WbSunny else if (step.done) Icons.Rounded.Check else Icons.Rounded.Flag, t.ink, 20.dp) }
        FlowRow(Modifier.weight(1f, false).background(t.panel, corner()).padding(horizontal = 14.dp, vertical = 2.dp), Arrangement.spacedBy(16.dp), Arrangement.spacedBy(2.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            if (step != null) { Txt(if (step.done) "Next stop, reached" else "Next stop", ty.small, t.dim); Txt(step.text, ty.title); Txt(step.why, ty.small, t.dim) } else { Txt(Fmt.wdm(g!!.day), ty.small, t.dim); Txt(g.head, ty.title); g.facts.forEach { Txt(it, ty.small) }; Txt("A memory, not a rule yet.", ty.small, t.dim) } }
        Box(Modifier.background(t.panel, CircleShape)) { IconBtn(Icons.Rounded.Close, "Not today") { off = true; st.flag("stepoff", "${st.today}") } } } }

/** What people look for and don't find: the focus timer, a minute of breathing, a question to your days, the phone. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun Tools(st: Store, desk: Desk) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
    TextBtn("Focus timer", Icons.Rounded.Timelapse) { desk.sheet = null; desk.page = Page.PC }; TextBtn("Breathe for a minute", Icons.Rounded.Air) { desk.sheet = Sheet.BREATHE }; TextBtn("Lock in", Icons.Rounded.CenterFocusStrong) { desk.lockIn = true }; TextBtn("Ask your own days", Icons.Rounded.QuestionAnswer) { visit(desk, "ask") }
    if (!st.linked) TextBtn("Connect your phone", Icons.Rounded.Smartphone) { desk.settings = SetTab.PHONE; desk.page = Page.SETTINGS } }

/** The week as a short letter, on top of its review. */
@Composable fun Letter(sn: Snap, from: Int) { val t = th; val w = remember(sn, from) { weekLetter(sn, from) } ?: return
    Row(Modifier.fillMaxWidth().background(t.accent.copy(alpha = .10f), corner()).padding(20.dp, 16.dp), Arrangement.spacedBy(16.dp)) { Ico(Icons.Rounded.Drafts, t.accent, 28.dp); Column(verticalArrangement = Arrangement.spacedBy(7.dp)) { Txt(w.hello, ty.title); w.lines.forEach { Txt(it) }; Txt(w.ask, ty.label, m = Modifier.padding(top = 4.dp)) } } }

// ---------- days from another app ----------
/** Asks for a file and shows what is in it before anything happens. */
@Composable fun PastCard(st: Store) { val t = th; var got by remember { mutableStateOf<Past?>(null) }; var wrong by remember { mutableStateOf("") }; var done by remember { mutableStateOf("") }
    Card("Bring your past", Modifier.fillMaxWidth(), "Days from Daylio, Loop Habit Tracker, StayFree, ActivityWatch, or any table with a date in each row. Patterns then don't have to wait for months.") {
        val p = got; if (p == null) { MainBtn("Choose a file", Icons.Rounded.History, !st.demo) { ask("Choose a file from another app", FileDialog.LOAD, "*.csv;*.zip;*.txt;*.json")?.let { f -> wrong = ""; done = ""; runCatching { require(f.length() < 60_000_000) { "That file is too large." }; past(f.readBytes(), st.today) }.fold({ got = it }, { wrong = it.message?.take(200) ?: "That file could not be read" }) } }; if (st.demo) Txt("Close the sample data first.", ty.small, t.dim); if (wrong.isNotEmpty()) Txt(wrong, ty.small, t.levels[1]); if (done.isNotEmpty()) Txt(done, ty.small, t.levels[5]) }
        else { val left = remember(p) { st.data.noRoom(p, st.today) }; Txt("${p.from}: ${days(p.all.size)}, ${Fmt.date(p.all.min())} to ${Fmt.date(p.all.max())}", ty.title); p.parts.forEach { (n, k) -> Fact(n, days(k)) }; if (p.habits.isNotEmpty()) Txt("Habits: ${p.habits.filter { it !in left }.joinToString(", ")}", ty.small); if (p.own.isNotEmpty()) Txt("Become trackers: ${p.own.keys.joinToString(", ")}", ty.small); if (left.isNotEmpty()) Txt("No room for: ${left.take(6).joinToString(", ")}. There are 20 places.", ty.small, t.levels[2]); p.lost.forEach { Txt(it, ty.small, t.dim) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { MainBtn("Bring it in", Icons.Rounded.Check) { val n = p.all.size; if (st.bring(p)) done = "${days(n)} are part of your story now. Undo takes them back."; got = null }; TextBtn("Leave it") { got = null } }; Txt("Only empty fields are filled, so nothing you typed changes.", ty.small, t.dim) } } }

// ---------- habits that tick themselves ----------
@OptIn(ExperimentalLayoutApi::class) @Composable fun SelfRow(st: Store, slot: Int) { val t = th; val a = st.data; val r = a.selfRule(slot); val kinds = SELF_KINDS.filter { it.stat.cat in a.cats && a.shows(it.stat) }; if (kinds.isEmpty()) return; fun set(k: SelfKind, v: Double) = st.edit { it.selfRule(slot, SelfRule(k.stat, k.up, v.coerceIn(k.low, k.top), r?.since ?: st.today)) }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { Switch("Tick it by itself", r != null, note = if (r == null) "From steps, sleep, screen time and more" else r.text) { on -> if (on) set(kinds[0], kinds[0].start) else st.edit { it.selfRule(slot, null) } }
        if (r != null) { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { kinds.forEach { k -> Chip(k.label, k.stat == r.stat) { set(k, k.start) } } }; kinds.firstOrNull { it.stat == r.stat }?.let { k -> Row(verticalAlignment = Alignment.CenterVertically) { IconBtn(Icons.Rounded.Remove, "Less") { set(k, r.value - k.step) }; Txt(r.text, ty.label); IconBtn(Icons.Rounded.Add, "More") { set(k, r.value + k.step) } } }
            Txt("If you take the tick off, it stays off.", ty.small, t.dim) } } }

// ---------- who you were ----------
/** A name for this month and the ones before it, chosen by the days. A click on one shows why. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun WhoCard(sn: Snap, m: Modifier = Modifier) { val t = th; val all by produceState<Pair<MonthName?, List<Pair<Int, MonthName>>>?>(null, sn) { value = withContext(Dispatchers.Default) { runCatching { character(sn) to characters(sn, 11) }.getOrNull() } }; val (now, old) = all ?: return
    if (now == null) { Card("Who you are this month", m, "After ten logged days your month gets a name: the Night Owl, the Wanderer, the Rock.") { }; return }
    var at by remember(sn) { mutableStateOf<Pair<Int, MonthName>?>(null) }; val x = at?.second ?: now; val c = x.cat?.let { t.cat(it) } ?: t.accent; val ground = lerp(c, Color.Black, .35f)
    Column(m.background(Brush.linearGradient(listOf(lerp(c, Color.Black, .18f), ground)), corner()).padding(24.dp, 20.dp), Arrangement.spacedBy(16.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(92.dp).background(Color.White.copy(alpha = .16f), CircleShape), Alignment.Center) { Ico(signOf(x.icon), Color.White, 52.dp) }; Column(Modifier.weight(1f)) { Txt(at?.let { Fmt.month(it.first) } ?: "This month you are", ty.small, Color.White); Txt(x.name, ty.big, Color.White); Txt(x.text, c = Color.White); Txt(x.proof, ty.small, Color.White.copy(alpha = .86f)) } }
        if (old.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { (listOf<Pair<Int, MonthName>?>(null) + old).forEach { o -> val q = o?.second ?: now; Row(Modifier.background(Color.White.copy(alpha = if (o?.first == at?.first) .34f else .14f), PILL).press("${o?.let { Fmt.month(it.first) } ?: "Now"}: ${q.name}", shape = PILL) { at = o }.padding(12.dp, 6.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) { Ico(signOf(q.icon), Color.White, 18.dp); Txt(o?.let { Fmt.MON[it.first.date().monthValue - 1] } ?: "Now", ty.small, Color.White, max = 1) } } } } }
