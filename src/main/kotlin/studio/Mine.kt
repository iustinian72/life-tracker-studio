package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import kotlin.math.*

// ---------- one thing for the day ----------
/** The one thing you want to get done that day. It is not a score, only a promise. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun OneThing(st: Store, d: Int) { val t = th; val l = st.day(d); val sn = st.snap ?: return; val plans = remember(sn) { Plans(sn.e) }; var typing by remember(d) { mutableStateOf(false) }; val (kept, of) = plans.kept(); fun put(s: String) { typing = false; st.setDay(d) { it.copy(plan = s.trim().take(120), planDone = null) } }
    Row { Txt("One thing", ty.small, t.dim, Modifier.weight(1f), 1); if (of >= 3) Txt("$kept of the last $of got done", ty.tiny, t.dim, max = 1) }
    if (l.plan.isBlank() || typing) { Entry(l.plan, "If only one thing gets done, which one?", Modifier.fillMaxWidth(), name = "One thing for the day") { if (it.isNotBlank() || typing) put(it) }
        val ideas = (listOfNotNull(plans.open) + plans.recent).distinct().filter { it != l.plan }.take(3); if (ideas.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { ideas.forEach { s -> Box(Modifier.background(t.sunk, PILL).press(s, shape = PILL) { put(s) }.padding(12.dp, 6.dp)) { Txt(s, ty.small, max = 1, raw = true) } } } }
    else { val done = l.planDone == true; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Row(Modifier.weight(1f).press(if (done) "Not done after all" else "It's done", shape = PILL) { st.setDay(d) { it.copy(planDone = if (done) null else true) } }.padding(vertical = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Tickbox(done, t.accent); Txt(l.plan, ty.label, m = Modifier.weight(1f), max = 2, raw = true) }; IconBtn(Icons.Rounded.Edit, "Change it", size = 30.dp, tint = t.dim) { typing = true } }
        if (!done && d < st.today) TextBtn(if (l.planDone == false) "Marked as not done" else "It didn't happen", Icons.Rounded.Close) { st.setDay(d) { it.copy(planDone = if (l.planDone == false) null else false) } } } }

// ---------- your own trackers ----------
fun trackIcon(t: Tracker) = iconFor(t.name) ?: when (t.kind) { "time" -> Icons.Rounded.Timer; "scale" -> Icons.Rounded.LinearScale; "yes" -> Icons.Rounded.TaskAlt; "number" -> Icons.Rounded.Numbers; else -> Icons.Rounded.AddCircleOutline }
private val KIND_NAME = mapOf("count" to "Count", "number" to "Number", "scale" to "1 to 10", "time" to "Time", "yes" to "Yes or no")
/** What you count for yourself, one row each. It never changes a score. */
@Composable fun TrackerCard(st: Store, desk: Desk, d: Int, m: Modifier = Modifier) { val t = th; val l = st.day(d); val live = st.data.live; var edit by remember { mutableStateOf<Tracker?>(null) }
    Plate("Your own trackers", m, extra = { if (edit == null) TextBtn("Add", Icons.Rounded.Add) { edit = Tracker("", "", since = st.today) } }) { if (live.isEmpty() && edit == null) Txt("Count anything you like. It never changes your scores", ty.small, t.dim)
        edit?.let { x -> TrackerForm(st, x) { edit = null } } ?: live.forEachIndexed { i, x -> key(x.id) { CompositionLocalProvider(LocalRank provides 1000 + i) { TrackerRow(st, desk, x, l.own[x.id], t.cats[Math.floorMod(x.color, 7)], d) { edit = x } } } } } }
@Composable private fun TrackerRow(st: Store, desk: Desk, x: Tracker, v: Double?, c: Color, d: Int, change: () -> Unit) { val t = th; fun put(n: Double?) = st.setDay(d) { it.track(x.id, n?.coerceIn(0.0, x.max)) }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(11.dp), Alignment.CenterVertically) { Ico(trackIcon(x), if (v != null) c else t.dim, 20.dp); Box(Modifier.width((126 * t.tall).dp).press("Change ${x.name}", f = change)) { Txt(x.name, max = 1, raw = true) }
        Row(Modifier.weight(1f), Arrangement.spacedBy(6.dp, Alignment.End), Alignment.CenterVertically) { when (x.kind) { "yes" -> Tabs(listOf(null, 1.0, 0.0), v, { if (it == null) "–" else if (it == 1.0) "Yes" else "No" }) { put(it) }; "scale" -> {}
                else -> { val by = if (x.kind == "time") listOf(15.0, 60.0) else if (x.kind == "number") listOf(1.0, 10.0) else listOf(1.0); if (v != null) IconBtn(Icons.Rounded.Remove, "One less ${x.name}", size = 30.dp) { put((v - by[0]).takeIf { it > 0 }) }; by.forEach { n -> Box(Modifier.background(t.ink.copy(alpha = .06f), PILL).press("Add to ${x.name}", shape = PILL) { put((v ?: 0.0) + n) }.padding(12.dp, 6.dp)) { Txt(if (x.kind == "time") (if (n < 60) "+15 min" else "+1 h") else "+${n.toInt()}", ty.small, max = 1) } } } } }
        if (x.kind != "yes") Entry(if (v == null) "" else if (x.kind == "time") "%d:%02d".format(v.toInt() / 60, v.toInt() % 60) else Fmt.trim(v).replace(",", ""), "–", Modifier.width((84 * t.tall).dp), { s -> if (s.isNotBlank() && read(x, s)?.let { it.isNaN() || it > x.max } != false) "A number that makes sense here" else null }, end = true, st = ty.num, name = x.name) { s -> put(read(x, s)?.takeIf { it.isFinite() }) }
        var out by remember { mutableStateOf(false) }; Box { IconBtn(Icons.Rounded.Close, "Remove ${x.name}", size = 28.dp, tint = t.dim) { out = true }; if (out) Pop({ out = false }, end = true) { val used = remember { st.data.days.count { x.id in it.value.own } }; Column(Modifier.width(290.dp).padding(10.dp), Arrangement.spacedBy(8.dp)) { Txt("Remove it from the log? You can keep its history or let it go too.", ty.small, t.dim); MainBtn("Stop it and keep the values", Icons.Rounded.Archive) { out = false; st.edit { it.setTracker(x.copy(off = true)) } }; TextBtn(if (used == 0) "Delete it" else "Delete it with ${if (used == 1) "1 value" else "$used values"}", Icons.Rounded.DeleteForever) { out = false; st.edit { it.dropTracker(x.id) } } } } } }; if (x.kind == "scale") Rate(v, c, x.name) { put(if (v == it) null else it) } } }
private fun read(x: Tracker, s: String): Double? = if (s.isBlank()) null else if (x.kind == "time") Parse.length(s)?.toDouble() ?: Double.NaN else Parse.number(s)
@OptIn(ExperimentalLayoutApi::class) @Composable private fun ColumnScope.TrackerForm(st: Store, first: Tracker, close: () -> Unit) { var x by remember(first.id) { mutableStateOf(first) }; val old = first.id.isNotEmpty(); val t = th; var sure by remember { mutableStateOf(false) }
    if (!old) FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { TRACKER_IDEAS.filter { i -> st.data.live.none { it.name == i.name || it.name == Speech.say(i.name) } }.forEach { i -> Chip(i.name, Speech.say(i.name) == x.name) { x = i.copy(name = Speech.say(i.name), unit = Speech.say(i.unit), since = st.today) } } }
    Labeled("Name") { Entry(x.name, "Coffee", Modifier.fillMaxWidth(), name = "Name of the tracker") { x = x.copy(name = it.trim().take(40)) } }
    if (!old) Labeled("How you count it") { Tabs(Tracker.KINDS, x.kind, { KIND_NAME.getValue(it) }) { x = x.copy(kind = it, zero = it != "scale") } }; if (x.kind in listOf("count", "number")) Labeled("Unit") { Entry(x.unit, "cups", Modifier.width(160.dp), name = "Unit") { x = x.copy(unit = it.trim().take(16)) } }
    Labeled("More of it is") { Tabs(listOf(1, 0, -1), x.good, { if (it == 1) "Good" else if (it == 0) "Neither" else "Bad" }) { x = x.copy(good = it) } }; Labeled("Colour") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (i in 0..6) Box(Modifier.size(26.dp).background(t.cats[i], CircleShape).border(if (Math.floorMod(x.color, 7) == i) 3.dp else 0.dp, if (Math.floorMod(x.color, 7) == i) t.ink else Color.Transparent, CircleShape).press("Colour ${i + 1}", shape = CircleShape) { x = x.copy(color = i) }) } }
    Switch("An empty day means zero", x.zero, note = "Off: only days with a value count.") { x = x.copy(zero = it) }
    val taken = st.data.live.any { it.id != x.id && it.name.equals(x.name, true) }; if (taken) Txt("You already have one with that name.", c = tone(1))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { MainBtn(if (old) "Save" else "Add tracker", Icons.Rounded.Check, x.name.isNotBlank() && !taken) { val n = if (old) x else x.copy(id = newId()); st.edit { it.setTracker(n) }; close() }; TextBtn("Cancel") { close() }; if (old) TextBtn("Stop tracking", Icons.Rounded.Archive) { st.edit { it.setTracker(first.copy(off = true)) }; close() }; if (old) TextBtn(if (sure) "Yes, with all its values" else "Delete", Icons.Rounded.DeleteOutline) { if (!sure) sure = true else { st.edit { it.dropTracker(first.id) }; close() } } } }
