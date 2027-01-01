package com.lifetracker.studio

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

val FEAT_OF by lazy { FEATS.associateBy { it.id } }
fun Rarity.tint(t: Theme) = Color(color).let { if (t.dark) lerp(it, Color.White, .3f) else it }
/** The shape says how rare it is, so colour isn't the only sign. */
fun badge(r: Rarity, s: Size): Path { val c = Offset(s.width / 2, s.height / 2); val q = min(s.width, s.height) / 2; fun poly(n: Int, inner: Float, turn: Float = -90f) = Path().apply { for (i in 0 until n * (if (inner < 1) 2 else 1)) { val a = Math.toRadians((turn + i * 360.0 / (n * if (inner < 1) 2 else 1))); val k = if (inner < 1 && i % 2 == 1) q * inner else q; val x = c.x + (cos(a) * k).toFloat(); val y = c.y + (sin(a) * k).toFloat(); if (i == 0) moveTo(x, y) else lineTo(x, y) }; close() }
    return when (r) { Rarity.COMMON -> Path().apply { addOval(Rect(c, q * .92f)) }; Rarity.UNCOMMON -> Path().apply { addRoundRect(RoundRect(Rect(c, q * .86f), CornerRadius(q * .3f))) }; Rarity.RARE -> poly(6, 1f); Rarity.EPIC -> poly(8, .82f); Rarity.LEGENDARY -> poly(12, .84f) } }
@Composable fun Badge(f: Feat, got: Boolean, size: Dp = 46.dp) { val t = th; val c = f.rarity.tint(t); Box(Modifier.size(size), Alignment.Center) { Box(Modifier.fillMaxSize().pixelated(f.rarity, got, c, t.sunk, grain = (size / 30f).coerceAtLeast(1.5.dp)) { if (got) medal(f.rarity, c) else { drawCircle(lerp(t.sunk, Color.Black, .35f), this.size.minDimension * .485f); drawCircle(t.sunk, this.size.minDimension * .42f) } }); Ico(if (got || !f.hidden) iconFor(f.icon) ?: Icons.Rounded.EmojiEvents else Icons.Rounded.QuestionMark, if (got) Color.White else t.dim, size * .40f) } }

@Composable fun AwardsPage(st: Store, desk: Desk) { val t = th; val sn = st.snap ?: return; val got = sn.data.feats; var q by remember { mutableStateOf("") }; var tab by remember { mutableStateOf("All") }; var rare by remember { mutableStateOf<Rarity?>(null) }; val sc = rememberLazyGridState()
    if (!sn.data.featsOn) { Column(Modifier.width(420.dp), Arrangement.spacedBy(8.dp)) { Txt("Achievements are off", ty.big); Txt("Nothing is counted or shown. What you have is kept.", c = t.dim); MainBtn("Turn them on") { st.edit { it.copy(nums = it.nums - "feats_off") } } }; return }
    val all = remember(sn.e.cats) { FEATS.filter { it.cat == null || it.cat in sn.e.cats } }; var have by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }; var close by remember { mutableStateOf<List<Pair<Feat, Int>>>(emptyList()) }; LaunchedEffect(sn) { val (h, n) = withContext(Dispatchers.Default) { val d = Deeds(sn); FEATS.filter { it.need > 1 && it.id !in got }.associate { it.id to runCatching { it.have(d) }.getOrDefault(0) } to nearly(d, 3) }; have = h; close = n }
    var sort by remember { mutableStateOf("In groups") }; var full by remember { mutableStateOf(setOf<String>()) }
    val list = all.filter { f -> (tab == "All" || (tab == "Earned") == (f.id in got)) && (rare == null || f.rarity == rare) && (q.isBlank() || (f.id in got || !f.hidden) && (Speech.has(q, f.name, f.how, f.group)) || f.name.contains(q.trim(), true)) }
    // earned ones first, then what is closest, then the easy ones; secrets last
    fun near(f: Feat) = if (f.need > 1) (have[f.id] ?: 0).toDouble() / f.need else 0.0
        val inside = compareBy<Feat>({ it.id !in got }, { -(got[it.id] ?: 0) }, { it.hidden }, { -near(it) }, { it.rarity })
    val plain = tab == "All" && q.isBlank() && rare == null && sort == "In groups"; val newest = all.filter { it.id in got }.maxWithOrNull(compareBy({ got[it.id] }, { it.rarity })); val side = LocalRoom.current >= 1300 && newest != null && plain
    Column(Modifier.fillMaxSize().padding(start = 14.dp, end = 16.dp, top = 6.dp), Arrangement.spacedBy(12.dp)) {
        PageHead(st, desk, "Awards", "${all.count { it.id in got }} of ${all.size}", right = { Field(q, "Search", Modifier.width(190.dp), Icons.Rounded.Search) { q = it } }) { Tabs(listOf("All", "Earned", "Still to get"), tab, { it }, page = true) { tab = it }; Tabs(listOf("In groups", "Newest first", "By rarity"), sort, { it }) { sort = it } }
        Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(12.dp)) { if (side) NewestCard(st, desk, newest!!, all, Modifier.width((430 * t.tall).dp).fillMaxHeight().padding(bottom = 14.dp))
        BoxWithConstraints(Modifier.weight(1f)) { LazyVerticalGrid(GridCells.Adaptive((330 * t.tall).dp), state = sc, contentPadding = PaddingValues(end = 4.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "collection", span = { GridItemSpan(maxLineSpan) }) { CollectionCard(all, got, rare, Modifier.fillMaxWidth()) { rare = if (rare == it) null else it } }
            if (plain && !side && newest != null) item(key = "newest", span = { GridItemSpan(maxLineSpan) }) { NewestCard(st, desk, newest, all, Modifier.fillMaxWidth(), true) }
            if (tab != "Earned" && q.isBlank() && rare == null && close.isNotEmpty()) item(key = "nearly", span = { GridItemSpan(maxLineSpan) }) { NearlyCard(desk, close, Modifier.fillMaxWidth()) }
            if (sort != "In groups") items(list.sortedWith(if (sort == "By rarity") compareBy<Feat> { -it.rarity.ordinal }.then(inside) else compareBy<Feat>({ it.id !in got }, { -(got[it.id] ?: 0) }).then(inside)), key = { it.id }) { f -> FeatRow(f, got[f.id], have[f.id] ?: 0) { desk.feat = f } }
            else list.groupBy(::shelfOf).toSortedMap(compareBy { SHELVES.indexOf(it).let { i -> if (i < 0) 99 else i } }).forEach { (g, l) -> val open = g in full || q.isNotBlank(); val sorted = l.sortedWith(inside); item(key = "head$g", span = { GridItemSpan(maxLineSpan) }) { ShelfCard(desk, g, ABOUT[g] ?: "", sorted, got, open, Modifier.fillMaxWidth()) { full = if (g in full) full - g else full + g } }
                if (open) items(sorted, key = { it.id }) { f -> FeatRow(f, got[f.id], have[f.id] ?: 0) { desk.feat = f } } } }
            if (list.isEmpty()) Txt("No achievement fits that.", c = t.dim, m = Modifier.align(Alignment.Center)); VerticalScrollbar(rememberScrollbarAdapter(sc), Modifier.align(Alignment.CenterEnd).fillMaxHeight().offset(x = 12.dp), style = bar()) } } } }
/** The groups of the page, in order. */
fun shelfOf(f: Feat): String = f.group
val SHELVES = listOf("Showing up", "Flight hours", "Good days", "Goal streaks", "Habits", "Sport", "Journal", "Adding up", "Moments", "Moonshot", "Company", "Exploring", "Secrets")
private val ABOUT = mapOf("Showing up" to "For coming back, day after day", "Good days" to "For days that went well all round", "Goal streaks" to "For meeting a goal again and again", "Habits" to "For small things done often", "Sport" to "For moving, in any way you like", "Journal" to "For writing things down", "Adding up" to "For totals that keep growing", "Moments" to "For one special day", "Flight hours" to "For the days you wrote down, one by one", "Moonshot" to "For flying toward one thing, day by day", "Company" to "For time well wasted with Tsar", "Exploring" to "For trying what the app can do", "Secrets" to "Nobody tells you how. You find out when it happens")
/** Everything about one achievement: how to get it, how far you are, when you did, and its bigger and smaller versions. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun FeatSheet(st: Store, desk: Desk, f: Feat) { val t = th; val got = st.data.feats; val d = got[f.id]; val sn = st.snap ?: return; val c = f.rarity.tint(t); val shy = d == null && f.hidden; var n by remember(f, sn) { mutableStateOf(0) }; LaunchedEffect(f, sn) { n = withContext(Dispatchers.Default) { runCatching { f.have(Deeds(sn)) }.getOrDefault(0) } }
    val stem = f.id.removeSuffix("${f.need}"); val steps = remember(f) { if (f.need < 1 || stem == f.id) emptyList() else FEATS.filter { it.group == f.group && it.id.removeSuffix("${it.need}") == stem && it.id != stem }.sortedBy { it.need } }; val shut = { desk.feat = null }
    Over(shut, Modifier.padding(16.dp).widthIn(max = 820.dp)) { Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(26.dp)) {
            Box(Modifier.width((230 * t.tall).dp).fillMaxHeight().heightIn(min = 280.dp).clip(corner()).nightGround(), Alignment.Center) { Badge(f, d != null, 150.dp) }
            Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) { Row(verticalAlignment = Alignment.Top) { Column(Modifier.weight(1f)) { Txt("${f.rarity.label}, ${shelfOf(f)}", ty.label, th.words(c)); Txt(if (shy) "A secret" else f.name, ty.big) }; IconBtn(Icons.Rounded.Close, "Close (Esc)", f = shut) }
                Txt(if (shy) "You find out how when it happens." else f.how, ty.title.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal)); if (d != null && f.joke.isNotBlank()) Txt("\u201C${f.joke}\u201D", c = t.dim)
                if (d != null) Row(Modifier.background(t.sunk, PILL).padding(14.dp, 9.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.EmojiEvents, c); Txt("Earned on ${Fmt.wdm(d)} ${d.date().year}", ty.label) }
                else if (f.need > 1 && !shy) { val k = (n.toFloat() / f.need).coerceIn(0f, 1f); Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Blocks(k.toDouble(), c, Modifier.fillMaxWidth(), height = 12.dp); Txt("${Fmt.n0(min(n, f.need).toDouble())} of ${Fmt.n0(f.need.toDouble())}" + if (k > 0) ", ${Fmt.n0((f.need - n).coerceAtLeast(0).toDouble())} to go" else "", ty.label) } } else Txt("Not earned yet.", c = t.dim)
                if (steps.size > 1) { Txt("The whole ladder", ty.title, m = Modifier.padding(top = 6.dp)); FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { steps.forEach { x -> val has = x.id in got; Column(Modifier.then(if (x === f) Modifier.background(c.copy(alpha = .18f), corner()) else Modifier).press("${x.name}, ${Fmt.n0(x.need.toDouble())}") { desk.feat = x }.padding(8.dp, 6.dp), horizontalAlignment = Alignment.CenterHorizontally) { Badge(x, has, 40.dp); Txt(Fmt.n0(x.need.toDouble()), ty.small, if (has) t.ink else t.dim, max = 1) } } } }
                Spacer(Modifier.weight(1f)); if (d != null) Row { TextBtn("Show that day", Icons.Rounded.CalendarMonth) { desk.feat = null; desk.page = Page.TIMELINE; desk.sideOpen = true; desk.goTo(d) } } } } } }
@Composable private fun FeatRow(f: Feat, d: Int?, n: Int, go: (() -> Unit)? = null) { val t = th; val on = d != null; Row(Modifier.fillMaxWidth().height((104 * t.tall).dp).tile(t.panel, if (on) lerp(t.line, f.rarity.tint(t), .6f) else t.line).then(if (go != null) Modifier.press("About ${if (on || !f.hidden) f.name else "a secret"}", f = go) else Modifier).padding(14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Badge(f, on, 54.dp); Column(Modifier.weight(1f)) { Txt(f.name, ty.label, if (on) t.ink else t.dim, max = 1); Txt(if (on) f.joke.ifBlank { f.how } else if (f.hidden) "${f.rarity.label}. A secret until you earn it." else f.how, ty.small, t.dim, max = 2); if (on) Txt("${f.rarity.label}, ${Fmt.date(d!!)}", ty.small, f.rarity.tint(t)) else if (f.need > 1 && !f.hidden && n > 0) Row(verticalAlignment = Alignment.CenterVertically) { Blocks(n.toDouble() / f.need, f.rarity.tint(t), Modifier.weight(1f), height = 8.dp, wide = 6.dp); Txt("${Fmt.n0(min(n, f.need).toDouble())} of ${Fmt.n0(f.need.toDouble())}", ty.small, t.dim, Modifier.padding(start = 8.dp)) } } } }

/** A quiet word in the corner when something is earned. */
@Composable fun BoxScope.FeatNote(st: Store, desk: Desk) { val f = st.fresh.firstOrNull(); var last by remember { mutableStateOf<Feat?>(null) }; if (f != null) last = f; LaunchedEffect(f?.id) { if (f != null) { desk.rare = f.rarity.ordinal; desk.party++; Sound.of(Snd.MEDAL, f.rarity.ordinal); if (desk.roam != Roam.OFF) desk.pup?.praise(f.rarity.ordinal - 1); delay(7000); st.seen(f) } }; val t = th
    AnimatedVisibility(f != null, Modifier.align(Alignment.BottomEnd).padding(22.dp), enter = fadeIn(tween((260 * t.motion).toInt())) + slideInVertically(tween((320 * t.motion).toInt())) { it / 2 }, exit = fadeOut(tween((200 * t.motion).toInt()))) { last?.let { x -> Row(Modifier.width(360.dp).shadow(16.dp, corner()).background(t.panel, corner()).border(1.dp, x.rarity.tint(t), corner()).press("Achievement ${x.name}") { st.seen(x); desk.feat = x }.padding(14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Badge(x, true, 52.dp); Column { Txt("${x.rarity.label} achievement", ty.small, x.rarity.tint(t)); Txt(x.name, ty.head, max = 1); Txt(x.joke.ifBlank { x.how }, ty.small, t.dim, max = 2) } } } } }
