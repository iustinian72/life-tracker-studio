package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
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
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import java.time.LocalTime
import kotlin.math.*

val CAT_ICON: Map<Cat, ImageVector> = mapOf(Cat.HEALTH to Icons.Rounded.Favorite, Cat.NUTR to Icons.Rounded.Restaurant, Cat.PROD to Icons.Rounded.CenterFocusStrong, Cat.MOOD to Icons.Rounded.EmojiEmotions, Cat.SCREEN to Icons.Rounded.Devices, Cat.HABITS to Icons.Rounded.CheckCircle, Cat.FIN to Icons.Rounded.Payments)

private val TAU = 2 * PI.toFloat()
private fun Offset.turn(a: Float, r: Float) = Offset(x + r * sin(a), y - r * cos(a))

// ---------- stories ----------
enum class Art { PEAK, PATH, MOON, FLAME, WAVES, COINS, STAR, PIXELS }
/** Something about you worth telling: a line to remember, what is behind it, and where to see more. */
class Story(val title: String, val text: String, val cat: Cat?, val art: Art, val go: (Desk) -> Unit)
private fun toLane(vararg k: String): (Desk) -> Unit = { d -> k.forEach { x -> if (d.lanes.none { it.key == x }) d.toggle(x) }; d.page = Page.TIMELINE }

fun stories(sn: Snap, shelf: Shelf): List<Story> { val e = sn.e; val a = sn.data; val out = ArrayList<Story>(); val ti = e.ti; val y0 = max(0, day(sn.today.date().year, 1, 1) - e.first); val life = e[S.LIFE]; fun sum(s: S, r: IntRange) = r.map { e[s][it] }.filter { it.ok }.sum()
    fun avg(s: S, r: IntRange) = r.map { e[s][it] }.filter { it.ok }.let { if (it.isEmpty()) Double.NaN else it.average() }
    val yr = y0..ti
    if (ti < 0 || life.none { it.ok }) return listOf(Story("365 rays, all dark", "Each day you log lights one. In December this wheel is your year.", null, Art.STAR) { it.log() })
    val best = yr.filter { life[it].ok }.maxByOrNull { life[it] }; if (best != null && yr.count { life[it].ok } > 20) out += Story("${Fmt.n0(life[best])} on ${Fmt.dm(e.date(best))}", "Your best day of ${sn.today.date().year}. ${best(e, best)}", null, Art.PEAK) { d -> d.page = Page.TIMELINE; d.sideOpen = true; d.goTo(e.date(best)) }
    if (a.on(Cat.HABITS)) habitsOn(a, sn.today).map { HabitFacts(e, it) }.maxByOrNull { it.streak }?.takeIf { it.streak >= 3 }?.let { h -> out += Story("${h.streak} days of ${a.habitName(h.slot, sn.today)}", if (h.streak >= h.best) "That is your longest run so far. Keep it going." else "Your record is ${h.best}. ${days(h.best - h.streak + 1)} more and it falls.", Cat.HABITS, Art.FLAME) { it.page = Page.HABITS } }
    if (a.shows(S.STEPS)) sum(S.STEPS, yr).let { x -> val km = x * .00075; if (km >= 42.2) out += Story("${many((km / 42.195).toInt(), "marathon")} on foot", "${Fmt.n0(x)} steps this year, about ${Fmt.n0(km)} km at 75 cm a step.", Cat.HEALTH, Art.PATH, toLane("S:STEPS")) }
    if (a.shows(S.SLEEP)) sum(S.SLEEP, yr).let { x -> if (x > 72) out += Story("${days((x / 24).toInt())} asleep", "That is this year's sleep in one piece, ${Fmt.dur(avg(S.SLEEP, yr))} a night.", Cat.HEALTH, Art.MOON, toLane("S:SLEEP")) }
    sn.ins.sameDay.firstOrNull { it.good != 0 && it.strength >= .3 }?.let { l -> out += Story("${l.about[0].label} and ${l.about[1].label.lowercase()} move together", l.text, l.about[0].cat, Art.WAVES) { it.page = Page.PATTERNS } }
    sn.ins.split.shares.firstOrNull { it.cat != null }?.let { x -> out += Story("${x.cat!!.label} ${if (x.cat == Cat.HABITS || x.cat == Cat.FIN) "move" else "moves"} your score most", "${Fmt.pct(x.share)} of the ups and downs of your Life Score come from here.", x.cat, Art.WAVES) { it.page = Page.PATTERNS } }
    if (a.shows(S.SCREEN)) sum(S.SCREEN, yr).let { x -> if (x > 48) { val now = avg(S.SCREEN, max(0, ti - 29)..ti); val was = avg(S.SCREEN, max(0, ti - 59)..max(0, ti - 30)); out += Story("${days((x / 24).toInt())} of screen", "Added up over this year." + if (now.ok && was.ok && abs(now - was) > .1) " The last 30 days were ${Fmt.dur(abs(now - was))} a day ${if (now < was) "lighter" else "heavier"} than the 30 before." else "", Cat.SCREEN, Art.PIXELS, toLane("S:SCREEN")) } }
    if (a.shows(S.STUDY)) sum(S.STUDY, max(0, ti - 29)..ti).let { x -> if (x >= 10) out += Story("${Fmt.n0(x)} hours of study", "In the last 30 days, school included.", Cat.PROD, Art.PEAK, toLane("S:STUDY")) }
    if (a.on(Cat.FIN)) { val put = sn.money.sav.filter { it.date >= e.date(y0) }.sumOf { it.amount }; if (put >= 50) out += Story("${lei(put)} put aside", "This year" + sn.money.inc.filter { it.date >= e.date(y0) }.sumOf { it.amount }.let { if (it > 0) ", ${Fmt.pct(put / it)} of what came in." else "." }, Cat.FIN, Art.COINS) { it.page = Page.MONEY; it.money = MoneyTab.POTS } }
    val ago = ti - 365; if (ago >= 0 && life[ago].ok) { val v = life[ago]; val now = (max(0, ti - 6)..ti).map { life[it] }.filter { it.ok }.average(); out += Story("A year ago today: ${Fmt.n0(v)}", if (now.ok) "This week you average ${Fmt.n0(now)}." else "Have a look at that day.", null, Art.STAR) { d -> d.page = Page.TIMELINE; d.sideOpen = true; d.goTo(e.date(ago)) } }
    // the order changes every day, so there is something new each morning
    return out.shuffled(java.util.Random(sn.today.toLong())) }
private fun best(e: Engine, i: Int): String { val c = e.cats.filter { e[S.of(it)][i].ok }.sortedByDescending { e[S.of(it)][i] }.take(2).map { it.label }; return if (c.size < 2) "" else "${c[0]} and ${c[1]} were at their strongest." }

@Composable fun StoryCard(l: List<Story>, desk: Desk, m: Modifier) { val t = th; if (l.isEmpty()) return; var i by remember(l) { mutableStateOf(0) }; val turn = remember { Animatable(1f) }; val g = remember { MutableInteractionSource() }; val hot by g.collectIsHoveredAsState(); val front = inFront; var round by remember { mutableStateOf(0) }
    // turns by itself while you are here: it waits under the mouse, and rests after a few rounds nobody watched
    LaunchedEffect(hot) { if (hot) round = 0 }; LaunchedEffect(i, hot, front) { if (l.size > 1 && !hot && front && round < l.size * 4) { kotlinx.coroutines.delay(6500); round++; i = (i + 1) % l.size } }; LaunchedEffect(i) { if (t.motion > 0) { turn.snapTo(0f); turn.animateTo(1f, tween((420 * t.motion).toInt(), easing = FastOutSlowInEasing)) } }
    val s = l[i.coerceIn(l.indices)]; val c = s.cat?.let { t.cat(it) } ?: t.accent; val dark = lerp(c, Color.Black, .52f); fun go(n: Int) { round = 0; i = (i + n + l.size) % l.size }
    Box(m.hoverable(g).clip(corner()).background(dark).press("Story: ${s.title}") { s.go(desk) }) { val clock = key(i) { drift(true) }
        // each scene is painted once and kept; after that only the picture floats, which costs next to nothing
        val shelf = remember { HashMap<Any, ImageBitmap>() }; Box(Modifier.matchParentSize().graphicsLayer { val k = turn.value; alpha = k; translationX = (1 - k) * 40 * density; translationY = sin(clock.value * .8f) * 5 * density; val q = 1.03f + .012f * sin(clock.value * .5f); scaleX = q; scaleY = q }.drawWithCache { val size0 = size; val key = Triple(s.art, size.width.toInt(), size.height.toInt()); if (shelf.keys.any { (it as Triple<*, *, *>).second != key.second || it.third != key.third }) shelf.clear()
            val im = shelf.getOrPut(key) { ImageBitmap(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)).also { CanvasDrawScope().draw(this, layoutDirection, androidx.compose.ui.graphics.Canvas(it), size0) { art(s.art, 1f, .6f) } } }; onDrawBehind { drawImage(im) } })
        Column(Modifier.fillMaxSize().padding(24.dp, 20.dp), Arrangement.SpaceBetween) { Column(Modifier.fillMaxWidth(.62f).widthIn(max = (440 * t.tall).dp).graphicsLayer { alpha = turn.value; translationY = (1 - turn.value) * 14 }, Arrangement.spacedBy(6.dp)) { Txt(s.title, if (LocalRoom.current < 1480) ty.head else ty.big.copy(fontSize = ty.big.fontSize * 1.2f, lineHeight = ty.big.lineHeight * 1.15f), Color.White, max = 3); Txt(s.text, ty.title.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, lineHeight = ty.title.lineHeight * 1.1f), Color.White.copy(alpha = .86f), max = 3) }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { l.indices.forEach { k -> val w by animateDpAsState(if (k == i) 22.dp else 7.dp); Box(Modifier.size(w, 7.dp).background(Color.White.copy(alpha = if (k == i) .95f else .35f))) }; Spacer(Modifier.weight(1f)); listOf(-1 to Icons.AutoMirrored.Rounded.ArrowBack, 1 to Icons.AutoMirrored.Rounded.ArrowForward).forEach { (d, ic) -> Box(Modifier.size(34.dp).background(Color.White.copy(alpha = .16f), PILL).press(if (d < 0) "Story before" else "Next story", shape = PILL) { go(d) }, Alignment.Center) { Ico(ic, Color.White) } } } } } }
/** Small scenes for the stories, in white over the card's colour. [k] draws them in, [time] lets them live a little. */
fun DrawScope.art(a: Art, k: Float, time: Float) { val w = size.width; val h = size.height; val u = min(w, h); val ink = Color.White; val c = Offset(w - u * .42f, h * .46f)
    when (a) {
        Art.MOON -> { val r = u * .26f; drawCircle(ink.copy(alpha = .10f), r * 1.7f, c); drawCircle(ink.copy(alpha = .10f), r * 1.32f, c); val moon = Path().apply { op(Path().apply { addOval(Rect(c, r)) }, Path().apply { addOval(Rect(c + Offset(r * .5f, -r * .28f), r * .86f)) }, PathOperation.Difference) }; drawPath(moon, ink.copy(alpha = .92f * k)); for (i in 0..16) { val x = w * (.42f + .57f * ((i * 73 % 100) / 100f)); val y = h * ((i * 37 % 100) / 100f); drawCircle(ink.copy(alpha = k * (.35f + .3f * sin(time * 1.4f + i))), (1.2f + i % 3) * density, Offset(x, y)) } }
        Art.PEAK -> listOf(.9f to .16f, .72f to .22f, .5f to .34f).forEachIndexed { i, (top, al) -> val p = Path().apply { moveTo(w * .34f, h); val pts = listOf(.42f to .3f, .55f to .52f, .66f to .4f, .8f to 1f, .9f to .62f, 1.02f to .75f); pts.forEach { (x, y) -> lineTo(w * (x + i * .03f), h - h * top * y * k) }; lineTo(w * 1.1f, h); close() }; drawPath(p, ink.copy(alpha = al)); if (i == 0) { val f = Offset(w * .8f, h - h * .9f * k); drawLine(ink.copy(alpha = k), f, f - Offset(0f, 20 * density), 2 * density); drawPath(Path().apply { moveTo(f.x, f.y - 20 * density); lineTo(f.x + (15 + 2 * sin(time * 3)) * density, f.y - 15 * density); lineTo(f.x, f.y - 10 * density); close() }, ink.copy(alpha = k)) } }
        Art.PATH -> { val p = Path().apply { moveTo(w * .46f, h * 1.02f); cubicTo(w * 1.02f, h * .92f, w * .42f, h * .62f, w * .78f, h * .5f); cubicTo(w * 1.02f, h * .42f, w * .74f, h * .24f, w * .92f, h * .1f) }; drawPath(p, ink.copy(alpha = .16f), style = Stroke(26 * density, cap = StrokeCap.Round)); drawPath(p, ink.copy(alpha = .9f * k), style = Stroke(3 * density, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10 * density, 12 * density), -time * 9 * density))); drawCircle(ink, 7 * density * k, Offset(w * .92f, h * .1f)) }
        Art.FLAME -> { fun flame(r: Float, al: Float, sway: Float) = drawPath(Path().apply { val x = c.x; val y = c.y + r * .95f; moveTo(x, y); cubicTo(x - r * .95f, y, x - r * .85f, y - r * .95f, x - r * .3f, y - r * 1.25f); cubicTo(x - r * .28f, y - r * .95f, x - r * .1f, y - r * .85f, x + sway * .2f, y - r * .98f); cubicTo(x + r * .02f + sway, y - r * 1.5f, x - r * .1f + sway, y - r * 1.8f, x + r * .1f + sway, y - r * 2.05f); cubicTo(x + r * .3f, y - r * 1.5f, x + r * .98f, y - r * 1.15f, x + r * .82f, y - r * .45f); cubicTo(x + r * .74f, y - r * .12f, x + r * .4f, y, x, y); close() }, ink.copy(alpha = al * k))
            val sw = sin(time * 2.6f) * 5 * density; flame(u * .36f, .14f, sw); flame(u * .28f, .34f, sw * .8f); flame(u * .17f, .95f, sw * .5f) }
        Art.WAVES -> for (i in 0..4) { val x0 = w * .58f; val p = Path(); var x = x0; while (x <= w) { val q = (x - x0) / (w - x0); val y = h * (.2f + i * .12f) + sin(q * 7 + i * .7f + time * .7f) * h * .09f * q; if (x == x0) p.moveTo(x, y) else p.lineTo(x, y); x += 7 * density }; drawPath(p, ink.copy(alpha = k * (.75f - i * .13f)), style = Stroke((3.4f - i * .4f) * density, cap = StrokeCap.Round)) }
        Art.COINS -> for (i in 0..6) for (j in 0..(listOf(1, 3, 2, 5, 4, 6, 3)[i])) { val x = w - u * 1.02f + i * u * .16f; val y = h * .78f - j * u * .085f * k; drawOval(ink.copy(alpha = .16f + .1f * (j % 2)), Offset(x - u * .07f, y - u * .035f), Size(u * .14f, u * .07f)); drawOval(ink.copy(alpha = .8f), Offset(x - u * .07f, y - u * .035f), Size(u * .14f, u * .07f), style = Stroke(1.6f * density)) }
        Art.STAR -> { fun star(o: Offset, r: Float, al: Float, turn: Float) = drawPath(Path().apply { for (i in 0 until 8) { val q = o.turn(turn + i * TAU / 8, if (i % 2 == 0) r else r * .36f); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() }, ink.copy(alpha = al * k))
            star(c, u * .3f * k, .92f, .12f * sin(time * .5f)); star(c + Offset(-u * .36f, u * .26f), u * .1f, .6f, 0f); star(c + Offset(u * .28f, -u * .3f), u * .08f, .5f, 0f); star(c + Offset(-u * .3f, -u * .28f), u * .06f, .4f, 0f) }
        Art.PIXELS -> { val n = 9; val q = u * .82f / n; for (i in 0 until n) for (j in 0 until 7) { val v = ((i * 31 + j * 57 + i * j * 7) % 100) / 100f; val on = .5f + .5f * sin(time * .8f + v * 12); if (v < k) drawRoundRect(ink.copy(alpha = .08f + .5f * v * on), Offset(w - u * .9f + i * q, h * .09f + j * q), Size(q * .82f, q * .82f), CornerRadius(q * .22f)) } }
    } }

// ---------- a small party ----------
/** A burst of paper when [n] goes up. Only after something you did. */
@Composable fun Confetti(n: Int) { val t = th; if (n == 0 || t.motion <= 0) return; val k = remember(n) { Animatable(0f) }; LaunchedEffect(n) { k.animateTo(1f, tween(2200, easing = LinearEasing)) }; if (k.value >= 1f) return
    val bits = remember(n) { val r = java.util.Random(n.toLong()); List(110) { floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat()) } }; val cs = listOf(t.accent, t.accent2) + t.cats
    Canvas(Modifier.fillMaxSize()) { val x = k.value * 2.2f; bits.forEachIndexed { i, b -> val left = i % 2 == 0; val a = (if (left) .9f else PI.toFloat() - .9f) + (b[0] - .5f) * .9f; val v = size.height * (.95f + b[1] * .75f); val px = (if (left) -10f else size.width + 10f) + cos(a) * v * x * .8f; val py = size.height * .92f - sin(a) * v * x + size.height * .62f * x * x; val s = (6 + 6 * b[2]) * density; val al = (1.6f - k.value * 1.6f).coerceIn(0f, 1f); rotate(b[3] * 360 + x * 420 * (b[4] - .5f), Offset(px, py)) { drawRoundRect(cs[i % cs.size].copy(alpha = al), Offset(px - s / 2, py - s * .3f), Size(s, s * .6f * (.35f + .65f * abs(sin(x * 7 + i)))), CornerRadius(s * .15f)) } } } }
