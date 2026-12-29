package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** How often one kind of training was done: in all, by week for the last twelve, and when last. */
class Trained(val n: Int, val last: Int, val weeks: IntArray)
fun trainedBy(a: AppData, today: Int): Map<String, Trained> { val by = HashMap<String, ArrayList<Int>>(); a.days.forEach { (d, l) -> if (d <= today) l.workouts.distinct().forEach { by.getOrPut(it) { ArrayList() } += d } }; return by.mapValues { (_, l) -> Trained(l.size, l.max(), IntArray(12) { w -> l.count { d -> (today - d) / 7 == 11 - w } }) } }
/** The kinds that come first: your own list and what you did, by use in the last two months. */
fun yourSports(a: AppData, today: Int): List<String> = byUse((a.workoutTypes + trainedBy(a, today).entries.sortedByDescending { it.value.last }.map { it.key }).distinct(), a.days, today)
/** Adds a kind to a day or takes it off. A day without any is a rest day again, unless it has a length. */
fun DayLog.train(w: String): DayLog = flip(w).let { n -> if (n.workouts.isEmpty() && n.workoutMin == null) n.copy(workout = false) else n }

private val GROUP_ICON = mapOf("Gym" to Icons.Rounded.FitnessCenter, "Cardio" to Icons.AutoMirrored.Rounded.DirectionsRun, "Team sports" to Icons.Rounded.SportsSoccer, "Racket sports" to Icons.Rounded.SportsTennis, "Combat sports" to Icons.Rounded.SportsMartialArts, "Water sports" to Icons.Rounded.Pool, "Winter sports" to Icons.Rounded.DownhillSkiing, "Outdoors" to Icons.Rounded.Terrain, "Body and mind" to Icons.Rounded.SelfImprovement, "Precision and other" to Icons.Rounded.SportsGolf)
private fun sportIcon(w: String): ImageVector = SPORT_ICONS[w] ?: iconFor(w) ?: Icons.Rounded.FitnessCenter

/** On a day: what you do most as large chips, and the way to everything else. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun Workouts(st: Store, d: Int, l: DayLog) { val t = th; val c = t.cat(Cat.HEALTH); val mine = remember(st.data.workoutTypes, st.snap) { yourSports(st.data, st.today) }
    FlowRow(Modifier.padding(top = 3.dp), Arrangement.spacedBy(7.dp), Arrangement.spacedBy(7.dp)) { (l.workouts + mine.take(8)).distinct().forEach { w -> val on = w in l.workouts; Row(Modifier.background(if (on) c.copy(alpha = .26f) else t.sunk, PILL).border(1.4.dp, if (on) c else Color.Transparent, PILL).press("$w: ${if (on) "on" else "off"}", shape = PILL) { st.setDay(d) { it.train(w) } }.padding(13.dp, 7.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) { Ico(if (on) Icons.Rounded.Check else sportIcon(w), if (on) t.ink else c, 17.dp); Txt(w, ty.label, if (on) t.ink else t.dim, max = 1) } }
        Row(Modifier.border(1.4.dp, c.copy(alpha = .7f), PILL).press("See all sports", shape = PILL) { st.sporting = d }.padding(13.dp, 7.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.Apps, c, 17.dp); Txt("All ${ALL_SPORTS.size} sports", ty.label, max = 1) } } }

/** Every sport as a tile, with how often you did it. Several can be chosen, and the length goes with them. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun SportSheet(st: Store, d: Int) { val t = th; val c = t.cat(Cat.HEALTH); val day = st.day(d); val a = st.data; val by = remember(st.snap) { trainedBy(a, st.today) }; val mine = remember(a.workoutTypes, st.snap) { yourSports(a, st.today) }; var q by remember { mutableStateOf("") }; var group by remember { mutableStateOf("Yours") }; val grid = rememberLazyGridState(); fun close() { st.sporting = null }
    fun flip(w: String) = st.setDay(d) { it.train(w) }
        fun star(w: String) = st.edit { it.copy(workoutTypes = if (w in it.workoutTypes) (if (it.workoutTypes.size > 1) it.workoutTypes - w else it.workoutTypes) else it.workoutTypes + w) }
    val all = (ALL_SPORTS + mine).distinct(); val hits = if (q.isBlank()) if (group == "Yours") mine else SPORTS.first { it.first == group }.second else all.filter { w -> Speech.has(q, w, SPORTS.firstOrNull { w in it.second }?.first) }.sortedByDescending { by[it]?.n ?: 0 }; val fresh = q.trim().replace(" + ", " ").take(40).takeIf { x -> x.length > 1 && all.none { Speech.plain(it) == Speech.plain(x) || Speech.plain(Speech.say(it)) == Speech.plain(x) } }
    LaunchedEffect(group, q) { grid.scrollToItem(0) }
    Over(::close, Modifier.padding(16.dp).widthIn(max = 1120.dp).fillMaxWidth().heightIn(max = 760.dp).fillMaxHeight().onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { if (q.isNotEmpty()) q = "" else close(); true } else false }) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(48.dp).background(Brush.linearGradient(listOf(c, lerp(c, t.accent2, .6f))), CircleShape), Alignment.Center) { Ico(Icons.Rounded.FitnessCenter, Color.White, 26.dp) }; Column(Modifier.weight(1f)) { Txt("What did you train?", ty.head); Txt(Fmt.wdm(d), ty.small, t.dim) }; Search(q, "Find any of ${ALL_SPORTS.size}, or type your own", Modifier.width(330.dp)) { q = it }; IconBtn(Icons.Rounded.Close, "Close") { close() } }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.weight(1f), Arrangement.spacedBy(16.dp)) {
            Column(Modifier.width((196 * t.tall).dp).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(3.dp)) { (listOf("Yours") + SPORTS.map { it.first }).forEach { g -> val on = q.isBlank() && g == group; val l = if (g == "Yours") mine else SPORTS.first { it.first == g }.second; val k = l.count { it in day.workouts }
                Row(Modifier.fillMaxWidth().background(if (on) c.copy(alpha = .22f) else Color.Transparent, corner()).press(g) { q = ""; group = g }.padding(12.dp, 9.dp), Arrangement.spacedBy(11.dp), Alignment.CenterVertically) { Ico(GROUP_ICON[g] ?: Icons.Rounded.Star, if (on) t.ink else c, 20.dp); Txt(g, ty.label, m = Modifier.weight(1f), max = 1); if (k > 0) Box(Modifier.background(c, PILL).padding(7.dp, 1.dp)) { Txt("$k", ty.small, Color.White, raw = true) } else Txt("${l.size}", ty.small, t.dim, raw = true) } } }
            Box(Modifier.weight(1f).fillMaxHeight()) { LazyVerticalGrid(GridCells.Adaptive((168 * t.tall).dp), Modifier.fillMaxSize(), grid, PaddingValues(end = 14.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(11.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                if (fresh != null) item(key = "+") { Column(Modifier.fillMaxWidth().height((134 * t.tall).dp).border(1.6.dp, c, corner()).press("Add $fresh") { st.edit { x -> x.copy(workoutTypes = (x.workoutTypes + fresh).distinct()) }; if (fresh !in day.workouts) flip(fresh); q = "" }.padding(14.dp), Arrangement.Center, Alignment.CenterHorizontally) { Ico(Icons.Rounded.AddCircle, c, 32.dp); Spacer(Modifier.height(8.dp)); Txt(fresh, ty.label, max = 1, raw = true); Txt("Add your own", ty.small, t.dim) } }
                items(hits, key = { it }) { w -> SportTile(w, w in day.workouts, w in a.workoutTypes, by[w], st.today, { star(w) }) { flip(w) } } }
                VerticalScrollbar(rememberScrollbarAdapter(grid), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar())
                if (hits.isEmpty() && fresh == null) Txt("Nothing called that.", c = t.dim, m = Modifier.padding(8.dp)) } }
        Spacer(Modifier.height(14.dp))
        // the day so far: what was chosen, and for how long
        FlowRow(Modifier.fillMaxWidth().background(t.sunk.copy(alpha = .7f), corner()).padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) { if (day.workouts.isEmpty()) Txt("Nothing chosen yet. A click on a tile adds it, and you can take several.", c = t.dim) else day.workouts.forEach { w -> Row(Modifier.background(c.copy(alpha = .26f), PILL).press("Take $w off", shape = PILL) { flip(w) }.padding(12.dp, 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Ico(sportIcon(w), t.ink, 16.dp); Txt(w, ty.label, max = 1); Ico(Icons.Rounded.Close, t.dim, 14.dp) } }
            if (day.workouts.isNotEmpty()) { Txt("How long?", ty.small, t.dim); fun min(m: Int?) = st.setDay(d) { it.copy(workoutMin = m?.coerceIn(0, 1440)?.takeIf { x -> x > 0 }, workout = true) }
        listOf(20, 30, 45, 60, 90).forEach { m -> Chip(Fmt.dur(m / 60.0), day.workoutMin == m, c) { min(if (day.workoutMin == m) null else m) } }; IconBtn(Icons.Rounded.Remove, "Five minutes less", (day.workoutMin ?: 0) > 0) { min((day.workoutMin ?: 0) - 5) }; Txt(day.workoutMin?.let { Fmt.dur(it / 60.0) } ?: "not set", ty.label, max = 1); IconBtn(Icons.Rounded.Add, "Five minutes more") { min((day.workoutMin ?: 0) + 5) } }
            MainBtn("Done", Icons.Rounded.Check) { close() } } } }

@Composable private fun SportTile(w: String, on: Boolean, star: Boolean, x: Trained?, today: Int, flipStar: () -> Unit, f: () -> Unit) { val t = th; val c = t.cat(Cat.HEALTH); val k by animateFloatAsState(if (on) 1f else 0f, if (t.motion > 0) spring(.55f, 420f) else snap()); val ink = lerp(t.ink, Color.White, k.coerceIn(0f, 1f)); val soft = lerp(t.dim, Color.White.copy(alpha = .88f), k.coerceIn(0f, 1f))
    Box(Modifier.fillMaxWidth().height((134 * t.tall).dp).lit().clip(corner()).background(t.sunk).drawBehind { if (k > .01f) drawCircle(Brush.linearGradient(listOf(c, lerp(c, Color.Black, .35f))), size.maxDimension * 1.15f * k, Offset(size.width * .2f, size.height * .25f)) }.press("$w: ${if (on) "on" else "off"}", f = f)) {
        Column(Modifier.fillMaxSize().padding(14.dp, 12.dp)) { Ico(sportIcon(w), if (on) Color.White else c, 30.dp); Spacer(Modifier.weight(1f)); if (x != null && x.weeks.any { it > 0 }) Canvas(Modifier.fillMaxWidth().height(18.dp).padding(bottom = 4.dp)) { val top = x.weeks.max().coerceAtLeast(1); val g = 3 * density; val b = (size.width - 11 * g) / 12; x.weeks.forEachIndexed { i, n -> val h = if (n == 0) 2 * density else size.height * n / top; drawRoundRect((if (n == 0) soft.copy(alpha = .3f) else if (on) Color.White else c), Offset(i * (b + g), size.height - h), Size(b, h), CornerRadius(2 * density)) } }
            Txt(w, ty.label, ink, max = 1); Txt(if (x == null) "Not yet" else "${if (x.n == 1) "Once" else "${x.n} times"}, ${when (val n = today - x.last) { 0 -> "today"; 1 -> "yesterday"; else -> "$n days ago" }}", ty.small, soft, max = 1) }
        Box(Modifier.align(Alignment.TopEnd).padding(5.dp)) { IconBtn(if (star) Icons.Rounded.Star else Icons.Rounded.StarOutline, if (star) "Take off your list" else "Keep on your list", tint = if (star) Color(0xFFE9B12C) else soft.copy(alpha = .6f), f = flipStar) } } }
