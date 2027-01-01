package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.engine.Look
import kotlin.math.*

/*
 * The top of the profile: your ship in the middle of your year, what you can be proud of, and your medals.
 */

/** The last twelve months as rays around an empty middle, [n] dots wide. Nothing is drawn where nothing was logged, except a short dark ray. */
fun yearRays(days: DoubleArray, shades: IntArray, t: Theme, n: Int): ImageBitmap { val o = IntArray(n * n); val c = (n - 1) / 2f; val r0 = c * .74f; val r1 = c * .99f; val m = days.size; val lv = t.levels.map { it.toArgb() }; val dull = Hue.RAISED.toArgb(); for (y in 0 until n) for (x in 0 until n) { val dx = x - c; val dy = y - c; val r = sqrt(dx * dx + dy * dy); if (r < r0 || r > r1) continue; var a = atan2(dx, -dy); if (a < 0) a += 2 * PI.toFloat(); val i = (a / (2 * PI.toFloat()) * m).toInt().coerceIn(0, m - 1); val v = days[i]; val k = (r - r0) / (r1 - r0); if (i % 2 == 1 && k > .55f) continue; if (v.isNaN()) { if (k < .16f) o[y * n + x] = dull } else if (k < .12f + .88f * (v / 100).toFloat().coerceIn(0f, 1f)) o[y * n + x] = lv[shades[i]] }; return pixelPicture(o, n, n) }

/** Your ship, turning by hand, inside the last twelve months. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun ShipDeck(sn: Snap, m: Modifier, style: () -> Unit, cards: () -> Unit, paint: () -> Unit, all: () -> Unit) { val t = th; val h = remember(sn) { Hours(sn) }; val look = shipLook(sn); val e = sn.e; val goal = sn.data.num("t_LIFE"); val dates = remember(sn) { lastYear(sn.today) }; val rays = remember(sn) { DoubleArray(dates.size) { i -> e[S.LIFE].getOrElse(dates[i] - e.first) { Double.NaN } } }; val shades = remember(sn) { IntArray(dates.size) { if (rays[it].ok) Level.score(rays[it], goal) else 0 } }; val name = Livery.now.name
    BoxWithConstraints(m.ledge().tile(Hue.SKY[0], t.line).padding(6.dp).clipToBounds().nightGround()) { val side = min(maxWidth.value - 40, maxHeight.value - 150).coerceAtLeast(200f).dp; Canvas(Modifier.align(Alignment.Center).size(side).semantics { contentDescription = Speech.say("The last twelve months, one ray for each day") }.drawWithCache { val q = (2 * density).roundToInt().coerceAtLeast(1); val n = (size.minDimension / q).toInt().coerceAtLeast(40); val im = yearRays(rays, shades, t, n); onDrawBehind { drawImage(im, dstSize = IntSize(n * q, n * q), filterQuality = FilterQuality.None) } }) { }
        TurnShip(look, Modifier.align(Alignment.Center).size(side * .5f, side * .62f), lean = .06f)
        Column(Modifier.align(Alignment.TopStart).padding(20.dp, 14.dp), Arrangement.spacedBy(2.dp)) { Txt("Your ship", ty.small, Hue.QUIET, max = 1); Txt(name.ifBlank { h.hull.label }, huge(1f), Hue.TEXT, max = 1, raw = name.isNotBlank()); Txt("${h.hull.label} hull, ${h.rank.label.lowercase()}", ty.label, Hue.TEXT, max = 1) }
        Column(Modifier.align(Alignment.TopEnd).padding(20.dp, 14.dp).width(200.dp).press("See all ships", shape = PILL, f = all).padding(6.dp, 4.dp), Arrangement.spacedBy(4.dp), Alignment.End) { Txt("${Fmt.n0(h.total.toDouble())} flight hours", ty.label, Hue.TEXT, max = 1); h.next?.let { n -> Txt("${n.label} in ${Fmt.n0(h.left.toDouble())} hours", ty.small, Hue.QUIET, max = 1); Blocks(h.part, t.onSky, Modifier.fillMaxWidth(), empty = Hue.RAISED); h.eta?.let { Txt(if (it == 1) "maybe tomorrow" else "about ${days(it)}", ty.small, Hue.QUIET, max = 1) } } }
        FlowRow(Modifier.align(Alignment.BottomStart).padding(18.dp, 16.dp), Arrangement.spacedBy(10.dp), Arrangement.spacedBy(8.dp)) { MainBtn("Paint your ship", Icons.Rounded.RocketLaunch) { paint() }; TextBtn("Make it yours", Icons.Rounded.Brush) { style() }; TextBtn("Share a picture", Icons.Rounded.IosShare) { cards() } } } }

/** The numbers you chose to show. */
@Composable fun ProudCard(look: Look, m: Modifier, choose: () -> Unit) { val t = th; val l = look.stats.mapNotNull { (k, v) -> fact(k)?.let { it to v } }; Plate("What you can be proud of", m, "Choose", t.accent, arrow = true, name = "Choose your numbers", go = choose) { if (l.isEmpty()) Txt("They appear with your first days.", c = t.dim); l.take(6).chunked(2).forEach { r -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { r.forEach { (f, v) -> Column(Modifier.weight(1f).background(t.sunk, corner()).padding(16.dp, 11.dp), Arrangement.spacedBy(3.dp)) { Txt(f.say(v), huge(.85f), max = 1); Txt(f.label, ty.small, t.dim, max = 1) } }; if (r.size == 1) Spacer(Modifier.weight(1f)) } } } }

/** Your medals: the ones you pinned on a board, and the newest. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun MedalCard(st: Store, desk: Desk, look: Look, m: Modifier, choose: () -> Unit) { val t = th; val a = st.data; Plate("Medals", m, "${a.feats.size} of ${FEATS.size}", t.ink, arrow = true, name = "See all", go = { desk.page = Page.AWARDS }) { Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { (0 until PINS).forEach { i -> val f = look.pins.getOrNull(i)?.let(::feat); Box(Modifier.press(f?.name ?: "Pin a medal here", shape = PILL) { if (f != null) desk.feat = f else choose() }.padding(2.dp)) { if (f != null) Badge(f, true, 60.dp) else Box(Modifier.size(60.dp).tile(t.panel, t.line), Alignment.Center) { Ico(Icons.Rounded.Add, t.dim, 22.dp) } } } }; Plank()
        Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (a.prefs["pf.pins"].isNullOrEmpty()) "The rarest ones stand here until you choose" else "The medals you chose", ty.small, t.dim, Modifier.weight(1f), 1); TextBtn("Choose", Icons.Rounded.PushPin) { choose() } }
        Hair(); a.feats.entries.sortedByDescending { it.value }.take(4).forEach { (id, d) -> feat(id)?.let { f -> Row(Modifier.fillMaxWidth().press(f.name, shape = PILL) { desk.feat = f }.padding(4.dp, 2.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Badge(f, true, 32.dp); Txt(f.name, ty.label, m = Modifier.weight(1f), max = 1); Txt(Fmt.dm(d), ty.small, t.dim, max = 1) } } } } }
