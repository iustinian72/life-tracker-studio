package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import kotlin.math.*

/** How much of a day is filled in: values, habits don't count, because not ticking one is an answer too. */
fun filledIn(st: Store, d: Int): Pair<Int, Int> { val f = fields(st.data); val l = st.day(d); return f.count { it.get(l) != null } to f.size }
/** Starts the show for a day. */
fun Desk.finale(st: Store, d: Int) { val sn = st.snap ?: return; val (a, b) = filledIn(st, d); sheet = null; done = finish(sn, d, a, b); if (d == st.today && !st.demo) st.flag("finished", "$d"); st.mark("closed") }

/**
 * The end of a day that was logged. The categories light up one after the other, each a note higher, run together into the score, and then everything
 * goes off at once. About four seconds, and a click at any time jumps to the end.
 */
@OptIn(ExperimentalLayoutApi::class) @Composable fun FinaleShow(st: Store, desk: Desk, f: Finish) { val t = th; val still = t.motion <= 0; val pet = LocalPet.current; val own = rememberCoroutineScope(); val d = LocalDensity.current.density; val fr = remember { FocusRequester() }
    val open = remember(f) { Animatable(if (still) 1f else 0f) }; var lit by remember(f) { mutableStateOf(if (still) f.cats.size else 0) }; val meet = remember(f) { Animatable(if (still) 1f else 0f) }; var boom by remember(f) { mutableStateOf(still) }; val count = remember(f) { Animatable(if (still) 1f else 0f) }; val wave = remember(f) { Animatable(0f) }; val xp = remember(f) { Animatable(if (still) 1f else 0f) }; var skip by remember(f) { mutableStateOf(false) }; val clock = drift(true); var room by remember { mutableStateOf(IntSize.Zero) }
    val before = remember(f) { max(0, f.points.into - f.gain).toFloat() / f.points.size }; val c = if (f.score.ok) t.levels[Level.score(f.score, st.data.num("t_LIFE"))] else t.accent; val shut = { desk.done = null }
    LaunchedEffect(f, skip) { runCatching { fr.requestFocus() }; if (still) { if (!skip) Sound.of(Snd.DONE); return@LaunchedEffect }
        if (!skip) { open.animateTo(1f, tween(320)); delay(120); f.cats.indices.forEach { i -> lit = i + 1; Sound.of(Snd.STEP, i); delay(max(90L, 190L - i * 12)) }; delay(180); launch { count.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }; meet.animateTo(1f, tween(620, easing = FastOutSlowInEasing)) } else { open.snapTo(1f); lit = f.cats.size; meet.snapTo(1f); count.snapTo(1f) }
        if (!boom) { boom = true; Sound.of(Snd.DONE); desk.pup?.joy(); launch { wave.snapTo(0f); wave.animateTo(1f, tween(1300, easing = LinearOutSlowInEasing)) }; launch { delay(500); xp.animateTo(1f, tween(1300, easing = FastOutSlowInEasing)); if (f.levelUp) Sound.of(Snd.LEVEL) }; val cs = listOf(t.accent, t.accent2) + t.cats; val w = room.width.toFloat(); val h = room.height.toFloat(); desk.motes.burst(Offset(w / 2, h * .36f), cs, d, 90, 760f); repeat(if (f.whole) 7 else 4) { k -> delay(210); desk.motes.shell(Offset(w * listOf(.18f, .82f, .3f, .7f, .1f, .9f, .5f)[k], h * listOf(.3f, .26f, .16f, .18f, .5f, .48f, .12f)[k]), cs[k % cs.size], d, 30, 330f) } } }
    Box(Modifier.fillMaxSize().onSizeChanged { room = it }.focusRequester(fr).focusable().onPreviewKeyEvent { e -> if (e.type != KeyEventType.KeyDown) false else { if (!boom) skip = true else shut(); true } }.pointerInput(f) { detectTapGestures { if (!boom) skip = true else shut() } }
        .drawBehind { val k = open.value; val o = Offset(size.width / 2, size.height * .36f); drawRect(Brush.radialGradient(listOf(lerp(t.bg, c, if (t.dark) .34f else .22f).copy(alpha = .97f * k), lerp(t.bg, Color.Black, if (t.dark) .45f else 0f).copy(alpha = .97f * k)), o, max(size.width, size.height) * .75f))
            if (boom) { rotate(clock.value * 5f, o) { for (i in 0 until 16) { val a = i * .3927f; val r = max(size.width, size.height); val p = Path().apply { moveTo(o.x, o.y); lineTo(o.x + cos(a) * r, o.y + sin(a) * r); lineTo(o.x + cos(a + .17f) * r, o.y + sin(a + .17f) * r); close() }; drawPath(p, c.copy(alpha = .07f)) } }; for (i in 0..2) { val q = (wave.value * 1.35f - i * .17f).coerceIn(0f, 1f); if (q > 0 && q < 1) drawCircle(c.copy(alpha = (1 - q) * .8f), size.width * .62f * q, o, style = Stroke((14 - 10 * q) * density)) } } }, Alignment.TopCenter) {
        val tall = with(LocalDensity.current) { room.height.toDp().value }.coerceAtLeast(500f); val dial = min(290f, tall * .36f); Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = (tall * .36f - dial / 2).coerceAtLeast(20f).dp, bottom = 24.dp).graphicsLayer { alpha = open.value }, Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
            Box(Modifier.size(dial.dp), Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val o = Offset(size.width / 2, size.height / 2); val r = size.width / 2; val m = meet.value; val n = f.cats.size; val w = 19 * density
                    if (m > 0) { drawCircle(t.ink.copy(alpha = .1f * m), r - w / 2, o, style = Stroke(w)); val s = 360 * (f.score.orZero() / 100).toFloat() * count.value; if (s > 1) { drawArc(c.copy(alpha = .25f), -90f, s, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w * 1.9f, cap = StrokeCap.Round)); drawArc(Brush.sweepGradient(listOf(c, lerp(c, Color.White, .35f), c), o), -90f, s, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round)) } }
                    // the categories: a ring of lights that runs into the middle
                    f.cats.forEachIndexed { i, (k, v) -> val on = i < lit; val a = -1.5708f + i * 6.2832f / n; val far = r * .74f * (1 - m); val q = Offset(o.x + cos(a + m * 2.4f) * far, o.y + sin(a + m * 2.4f) * far); if (m < 1) { drawCircle(t.ink.copy(alpha = .12f * (1 - m)), 25 * density, q); if (on) { drawCircle(t.cat(k).copy(alpha = .3f * (1 - m)), 40 * density, q); drawCircle(t.cat(k).copy(alpha = 1 - m * m), (13 + 14 * (v / 100).toFloat()) * density, q) } } } }
                if (meet.value > .5f) Column(Modifier.graphicsLayer { val z = .5f + .5f * ((meet.value - .5f) * 2); scaleX = z; scaleY = z; alpha = (meet.value - .5f) * 2 }, horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (f.score.ok) Fmt.n0(f.score * count.value) else "✓", ty.big.copy(fontSize = ty.big.fontSize * 2.5f, lineHeight = ty.big.lineHeight * 2.3f), max = 1, raw = true); if (f.score.ok) Txt("Life Score", ty.label, t.dim) } }
            if (boom) { val rise = remember { Animatable(if (still) 1f else 0f) }; LaunchedEffect(Unit) { rise.animateTo(1f, spring(.55f, 210f)) }; Column(Modifier.widthIn(max = 720.dp).graphicsLayer { translationY = (1 - rise.value) * 70 * density; alpha = rise.value.coerceIn(0f, 1f) }, Arrangement.spacedBy(13.dp), Alignment.CenterHorizontally) {
                    Txt((if (f.whole) "Day complete" else "Day finished") + st.data.name.let { if (it.isBlank()) "" else ", $it" }, ty.big.copy(fontSize = ty.big.fontSize * 1.35f, lineHeight = ty.big.lineHeight * 1.3f), max = 1); f.notes.forEachIndexed { i, s -> Row(Modifier.background(if (i == 0) t.shine else SolidColor(t.ink.copy(alpha = .1f)), PILL).padding(18.dp, 9.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { Ico(if (i == 0) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.TrendingUp, if (i == 0) t.onShine else t.ink, 19.dp); Txt(s, ty.title, if (i == 0) t.onShine else t.ink, max = 1) } }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(10.dp), itemVerticalAlignment = Alignment.CenterVertically) { if (f.streak > 0) Row(Modifier.background(Color(0xFFFF8A1F).copy(alpha = .2f), PILL).padding(18.dp, 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.LocalFireDepartment, Color(0xFFFF8A1F), 26.dp); Txt("${(f.streak * count.value).roundToInt()}", ty.head, max = 1, raw = true); Txt(if (f.streak == 1) "day in a row" else "days in a row", ty.body, max = 1) }
                        if (f.all > 0) Row(Modifier.background(t.ink.copy(alpha = .1f), PILL).padding(18.dp, 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.DoneAll, t.ink, 22.dp); Txt("${f.filled} of ${f.all} filled in", ty.body, max = 1) } }
                    if (f.gain > 0) Column(Modifier.width(460.dp), Arrangement.spacedBy(6.dp)) { Row { Txt(if (f.levelUp && xp.value > .98f) "Level ${f.points.level}!" else "Level ${f.points.level - if (f.levelUp) 1 else 0}", ty.label, m = Modifier.weight(1f)); Txt("+${(f.gain * xp.value).roundToInt()} points", ty.label, th.words(t.accent), max = 1) }; Canvas(Modifier.fillMaxWidth().height(14.dp)) { val r = CornerRadius(size.height / 2); drawRoundRect(t.ink.copy(alpha = .12f), cornerRadius = r); val now = f.points.into.toFloat() / f.points.size; val k = if (f.levelUp) (if (xp.value < .98f) .86f + .14f * xp.value else now) else before + (now - before) * xp.value; val w = max(size.height, size.width * k.coerceIn(0f, 1f)); drawRoundRect(t.accent.copy(alpha = .3f), Offset(-3 * density, -3 * density), Size(w + 6 * density, size.height + 6 * density), CornerRadius(size.height)); drawRoundRect(t.shine, size = Size(w, size.height), cornerRadius = r) }; Txt("${rankOf(f.points.level)}. ${Fmt.n0((f.points.size - f.points.into).toDouble())} points to level ${f.points.level + 1}.", ty.small, t.dim) }
                    Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(14.dp), Alignment.Bottom) { if (desk.roam != Roam.OFF) { var k by remember { mutableStateOf(0) }; LaunchedEffect(Unit) { while (!still) { delay(190); k++ } }; PetArt(if (pet === JENICA) listOf("sithappy", "sit", "come1", "come2")[k / 2 % 4] else listOf("wag", "stand", "wag", "stand", "bow", "bow")[k / 2 % 6], 2.6.dp) }; (java.time.LocalTime.now().hour.let { it >= 20 || it < 4 }).let { late -> MainBtn(if (late) "Good night" else "Carry on", if (late) Icons.Rounded.Bedtime else Icons.Rounded.Check) { shut() } }; TextBtn("See the day", Icons.Rounded.ViewTimeline) { shut(); desk.page = Page.TIMELINE; desk.sideOpen = true; desk.goTo(f.day) } } } } else Txt(if (lit < f.cats.size) f.cats.getOrNull(max(0, lit - 1))?.first?.label.orEmpty() else "", ty.title, t.dim) } } }
private fun Double.orZero() = if (ok) this else 0.0
