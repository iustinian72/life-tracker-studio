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
import androidx.compose.ui.draw.shadow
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
@Composable fun Badge(f: Feat, got: Boolean, size: Dp = 46.dp) { val t = th; val c = f.rarity.tint(t); Box(Modifier.size(size), Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val p = badge(f.rarity, this.size); if (got) { drawPath(p, Brush.linearGradient(listOf(lerp(c, Color.White, .22f), c))); if (f.rarity >= Rarity.EPIC) drawPath(p, lerp(c, Color.White, .6f), style = Stroke(1.6f * density)) } else { drawPath(p, t.sunk); drawPath(p, t.line, style = Stroke(1.2f * density)) } }; Ico(if (got || !f.hidden) iconFor(f.icon) ?: Icons.Rounded.EmojiEvents else Icons.Rounded.QuestionMark, if (got) (if (contrast(c, Color.White) > 2.6f) Color.White else Color.Black) else t.dim, size * .44f) } }

@Composable fun AwardsPage(st: Store, desk: Desk) { val t = th; val sn = st.snap ?: return; val got = sn.data.feats; var q by remember { mutableStateOf("") }; var tab by remember { mutableStateOf("All") }; var rare by remember { mutableStateOf<Rarity?>(null) }; val sc = rememberLazyGridState(); val wide = LocalRoom.current >= 1180
    if (!sn.data.featsOn) { Column(Modifier.width(420.dp), Arrangement.spacedBy(8.dp)) { Txt("Achievements are off", ty.big); Txt("Nothing is counted or shown. What you have is kept.", c = t.dim); MainBtn("Turn them on") { st.edit { it.copy(nums = it.nums - "feats_off") } } }; return }
    val all = remember(sn.e.cats) { FEATS.filter { it.cat == null || it.cat in sn.e.cats } }; var have by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }; var close by remember { mutableStateOf<List<Pair<Feat, Int>>>(emptyList()) }; LaunchedEffect(sn) { val (h, n) = withContext(Dispatchers.Default) { val d = Deeds(sn); FEATS.filter { it.need > 1 && it.id !in got }.associate { it.id to runCatching { it.have(d) }.getOrDefault(0) } to nearly(d, 3) }; have = h; close = n }
    val list = all.filter { f -> (tab == "All" || (tab == "Earned") == (f.id in got)) && (rare == null || f.rarity == rare) && (q.isBlank() || (f.id in got || !f.hidden) && (f.name.contains(q.trim(), true) || f.how.contains(q.trim(), true) || f.group.contains(q.trim(), true)) || f.name.contains(q.trim(), true)) }.sortedWith(compareBy<Feat>({ it.id !in got }, { -(got[it.id] ?: 0) }, { it.rarity }, { it.hidden }))
    Column(Modifier.fillMaxSize().padding(20.dp, 14.dp), Arrangement.spacedBy(12.dp)) {
        Head("Achievements") { Txt("${all.count { it.id in got }} of ${all.size}", c = t.dim, max = 1); Tabs(listOf("All", "Earned", "Still to get"), tab, { it }) { tab = it }; Field(q, "Search", Modifier.width(220.dp), Icons.Rounded.Search) { q = it } }
        if (!wide || rare != null || tab != "All" || q.isNotBlank()) @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Rarity.entries.forEach { r -> val n = all.count { it.rarity == r }; val g = all.count { it.rarity == r && it.id in got }; Row(Modifier.background(if (rare == r) r.tint(t).copy(alpha = .22f) else t.panel, corner()).border(1.dp, if (rare == r) r.tint(t) else t.line, corner()).press("Only ${r.label.lowercase()}") { rare = if (rare == r) null else r }.padding(12.dp, 7.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { Canvas(Modifier.size(15.dp)) { drawPath(badge(r, size), r.tint(t)) }; Txt(r.label, ty.label, max = 1); Txt("$g of $n", ty.small, t.dim, max = 1) } } }
        Box(Modifier.weight(1f)) { LazyVerticalGrid(GridCells.Adaptive((290 * t.tall).dp), state = sc, contentPadding = PaddingValues(end = 14.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val show = tab == "All" && q.isBlank() && rare == null && wide && got.isNotEmpty(); if (show) item(span = { GridItemSpan(maxLineSpan) }) { Podium(st, desk, all, close) { rare = it } }
            else if (tab != "Earned" && q.isBlank() && rare == null && close.isNotEmpty()) { item(span = { GridItemSpan(maxLineSpan) }) { Txt("Almost there", ty.label, t.dim) }; items(close, key = { "near" + it.first.id }) { (f, n) -> FeatRow(f, null, n) }; item(span = { GridItemSpan(maxLineSpan) }) { Txt("All", ty.label, t.dim) } }
            items(list, key = { it.id }) { f -> val d = got[f.id]; FeatRow(f, d, have[f.id] ?: 0) { if (d != null) { desk.page = Page.TIMELINE; desk.goTo(d) } } } }
            if (list.isEmpty()) Txt("No achievement fits that.", c = t.dim); VerticalScrollbar(rememberScrollbarAdapter(sc), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar()) } } }
@Composable private fun FeatRow(f: Feat, d: Int?, n: Int, go: (() -> Unit)? = null) { val t = th; val on = d != null; Row(Modifier.fillMaxWidth().height((86 * t.tall).dp).background(t.panel, corner()).border(1.dp, if (on) f.rarity.tint(t).copy(alpha = .55f) else t.line, corner()).then(if (go != null && on) Modifier.press("${f.name}, show the day", f = go) else Modifier).padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Badge(f, on); Column(Modifier.weight(1f)) { Txt(f.name, ty.label, if (on) t.ink else t.dim, max = 1); Txt(if (on) f.joke.ifBlank { f.how } else if (f.hidden) "${f.rarity.label}. A secret until you earn it." else f.how, ty.small, t.dim, max = 2); if (on) Txt("${f.rarity.label}, ${Fmt.date(d!!)}", ty.tiny, f.rarity.tint(t)) else if (f.need > 1 && !f.hidden && n > 0) Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f).height(4.dp).background(t.sunk, corner())) { Box(Modifier.fillMaxWidth((n.toFloat() / f.need).coerceIn(.01f, 1f)).fillMaxHeight().background(f.rarity.tint(t), corner())) }; Txt("${Fmt.n0(min(n, f.need).toDouble())} of ${Fmt.n0(f.need.toDouble())}", ty.tiny, t.dim, Modifier.padding(start = 8.dp)) } } } }

/** A quiet word in the corner when something is earned. */
@Composable fun BoxScope.FeatNote(st: Store, desk: Desk) { val f = st.fresh.firstOrNull(); var last by remember { mutableStateOf<Feat?>(null) }; if (f != null) last = f; LaunchedEffect(f?.id) { if (f != null) { desk.party++; delay(7000); st.seen(f) } }; val t = th
    AnimatedVisibility(f != null, Modifier.align(Alignment.BottomEnd).padding(22.dp), enter = fadeIn(tween((260 * t.motion).toInt())) + slideInVertically(tween((320 * t.motion).toInt())) { it / 2 }, exit = fadeOut(tween((200 * t.motion).toInt()))) { last?.let { x -> Row(Modifier.width(360.dp).shadow(16.dp, corner()).background(t.panel, corner()).border(1.dp, x.rarity.tint(t), corner()).press("Achievement ${x.name}") { st.seen(x); desk.page = Page.AWARDS }.padding(14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Badge(x, true, 52.dp); Column { Txt("${x.rarity.label} achievement", ty.small, x.rarity.tint(t)); Txt(x.name, ty.head, max = 1); Txt(x.joke.ifBlank { x.how }, ty.small, t.dim, max = 2) } } } } }
