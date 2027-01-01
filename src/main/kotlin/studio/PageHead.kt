package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/**
 * The strip on top of every page: a narrow look out of the window, with the name of the page, one line about it and its tabs.
 * [right] stands before the Moon, or before the edge when there is no room for the Moon. Where the window is narrow, the tabs go on a second line.
 */
@OptIn(ExperimentalLayoutApi::class) @Composable fun PageHead(st: Store, desk: Desk, title: String, note: String, m: Modifier = Modifier, raw: Boolean = false, before: (@Composable () -> Unit)? = null, after: (@Composable () -> Unit)? = null, right: (@Composable RowScope.() -> Unit)? = null, tabs: (@Composable () -> Unit)? = null) { val k = th.tall; val gl = glass; val stand = gl.pane.goal(); val room = LocalRoom.current; val sn = st.snap; val g = remember(sn) { sn?.campaign() }; val moon = room >= 1400
    Box(m.fillMaxWidth().heightIn(min = (92 * k).dp).drawWithCache { val q = (2 * density).roundToInt().coerceAtLeast(1); val a = ceil(size.width / q).toInt(); val b = ceil(size.height / q).toInt(); val view = skyView(a, b, emptyList(), listOf(Rect(0f, 0f, min(a * .46f, 210f), b.toFloat()), Rect(a - (if (right == null) 170f else 290f), 0f, a - (if (moon) 50f else 0f), b.toFloat())), gl, .95f); onDrawBehind { drawImage(view, dstSize = IntSize(a * q, b * q), filterQuality = FilterQuality.None); if (moon) clipRect(0f, 4f * q, size.width - 3f * q, size.height - 3f * q) { goalOrMoon(stand, Offset(size.width - 76 * density, 55 * density), 44 * density) } } }) {
        Row(Modifier.fillMaxWidth().heightIn(min = (92 * k).dp).padding(start = if (before != null) 14.dp else 28.dp, end = if (moon) 132.dp else 22.dp, top = 9.dp, bottom = 7.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            FlowRow(Modifier.weight(1f), Arrangement.spacedBy(24.dp), Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { before?.invoke(); Column(Modifier.widthIn(min = 128.dp)) { Txt(title, huge(1f), gl.text, max = 1, raw = raw); if (note.isNotEmpty()) Txt(note, ty.small, gl.quiet, max = 1) }; after?.invoke() }; tabs?.invoke() }
            right?.invoke(this); if (moon && g != null && !g.due) Column(Modifier.press("Open Moonshot", shape = PILL) { desk.page = Page.MOONSHOT }.padding(10.dp, 5.dp), horizontalAlignment = Alignment.End) { val left = g.c.goal.km * (1 - g.ground); Txt(if (g.arrived) "You can land" else if (left >= 1e6) "${Fmt.n1(left / 1e6)} million km" else "${Fmt.n0(left)} km", ty.label, gl.text, max = 1); if (!g.arrived) Txt(if (g.c.goal == Goal.MOON) (if (stand == null) "to the Moon" else "to go") else if (g.c.goal == Goal.MARS) "to Mars" else "to the station", ty.small, gl.quiet, max = 1) } } } }
/** What this theme flies to, or the Moon. */
fun DrawScope.goalOrMoon(l: List<StandIn>?, o: Offset, r: Float) = if (l != null) standIn(l, o, r * .78f) else moon(o, r)

/** A pie in three dimensions, in the grain of the ships. [at] says which slice lies under each dot, from 1, or 0. */
class PieView(val image: ImageBitmap, val at: IntArray, val w: Int)
/** Draws [v] as slices that stand [deep] dots high. The slice [out] is pulled out. Slices start at the top and go around to the right. */
fun pieView(v: List<Double>, cs: List<Color>, w: Int, h: Int, out: Int): PieView { val sum = v.sum().takeIf { it > 0 } ?: 1.0; val deep = (w * .11f).roundToInt(); val rx = w * .46f; val ry = min(rx * .58f, (h - deep) * .44f); val cx = w / 2f; val cy = (h - deep) / 2f; val ends = DoubleArray(v.size); var s = 0.0; for (i in v.indices) { s += v[i] / sum; ends[i] = s }; val pic = IntArray(w * h); val at = IntArray(w * h); val tau = 2 * PI
    val mid = v.indices.map { i -> ((if (i == 0) 0.0 else ends[i - 1]) + ends[i]) / 2 * tau }; val push = w * .035f
    /** The slice at a place on the top or on one of the layers below, and how far from the middle it is. */
    fun hit(i: Int, x: Int, y: Int): Double { val ox = if (i == out) sin(mid[i]) * push else 0.0; val oy = if (i == out) -cos(mid[i]) * push * ry / rx else 0.0; val u = (x + .5 - cx - ox) / rx; val q = (y + .5 - cy - oy) / ry; val d = u * u + q * q; if (d > 1) return -1.0; var a = atan2(u, -q) / tau; if (a < 0) a += 1; return if (a >= (if (i == 0) 0.0 else ends[i - 1]) && a < ends[i] + 1e-9) d else -1.0 }
    for (z in deep downTo 0) for (i in v.indices) { if (v[i] <= 0) continue; val c = cs[i % cs.size]; for (y in 0 until h - z) for (x in 0 until w) { val d = hit(i, x, y); if (d < 0) continue; val p = (y + z) * w + x; val grain = (((x and 1) * 2 + (y and 1) * 3) % 4 - 1.5f) * .03f; at[p] = i + 1
        pic[p] = (if (z > 0) lerp(c, Hue.BARS, if (x < cx) .58f else .46f) else if (d > .93) lerp(c, Color.White, .42f) else { val l = .14f - (x - cx) / rx * .12f - (y - cy) / ry * .14f + grain; if (l > 0) lerp(c, Color.White, l) else lerp(c, Hue.BARS, -l) }).toArgb() } }
    return PieView(pixelPicture(pic, w, h), at, w) }
/** The pie on a page. [on] is the slice that is pulled out, and [pick] hears which one was clicked. */
@Composable fun Pie(v: List<Double>, cs: List<Color>, on: Int, say: String, m: Modifier = Modifier, pick: (Int) -> Unit) { var view by remember { mutableStateOf<PieView?>(null) }; val now by rememberUpdatedState(pick); Canvas(m.semantics { contentDescription = say }.point({}) { p -> val q = (2 * density).roundToInt().coerceAtLeast(1); view?.let { x -> x.at.getOrElse((p.y / q).toInt() * x.w + (p.x / q).toInt()) { 0 }.let { if (it > 0) now(it - 1) } } }.drawWithCache { val q = (2 * density).roundToInt().coerceAtLeast(1); val x = pieView(v, cs, (size.width / q).toInt().coerceAtLeast(20), (size.height / q).toInt().coerceAtLeast(20), on); view = x; onDrawBehind { drawImage(x.image, dstSize = IntSize(x.image.width * q, x.image.height * q), filterQuality = FilterQuality.None) } }) { } }

/** Columns of thin blocks, one on top of the other: [l] holds the parts of each column from below, [top] is the full height. */
@Composable fun Stacks(l: List<List<Double>>, cs: List<Color>, top: Double, names: List<String>, m: Modifier = Modifier, lit: Int = -1, notes: List<String> = emptyList(), pick: ((Int) -> Unit)? = null) { val t = th; val now by rememberUpdatedState(pick); Column(m) {
    if (notes.isNotEmpty()) Row(Modifier.fillMaxWidth()) { notes.forEachIndexed { i, n -> Box(Modifier.weight(1f), Alignment.Center) { Txt(n, ty.tiny, if (i == lit) t.ink else t.dim, max = 1) } } }
    Canvas(Modifier.fillMaxWidth().weight(1f).padding(vertical = 3.dp).then(if (pick != null) Modifier.point({}) { p -> if (l.isNotEmpty()) now?.invoke((p.x / size.width * l.size).toInt().coerceIn(l.indices)) } else Modifier)) { val g = dot; val n = l.size.coerceAtLeast(1); val w = size.width / n; val rows = (size.height / (4 * g)).toInt().coerceAtLeast(1); l.forEachIndexed { i, parts -> var y = 0; val wide = ((w * .68f) / g).toInt() * g; val x = ((i * w + (w - wide) / 2) / g).roundToInt() * g; var sum = 0.0; parts.forEachIndexed { k, v -> sum += v.coerceAtLeast(0.0); val to = if (v > 0) max(y + 1, (sum / top.coerceAtLeast(1e-9) * rows).roundToInt()).coerceAtMost(rows) else y; for (r in y until to) drawRect(if (lit >= 0 && i != lit) lerp(cs[k % cs.size], t.panel, .38f) else cs[k % cs.size], Offset(x, size.height - (r + 1) * 4 * g + g), Size(wide, 3 * g)); y = to }; if (y == 0) drawRect(t.line, Offset(x, size.height - g), Size(wide, g)) } }
    Row(Modifier.fillMaxWidth()) { names.forEachIndexed { i, n -> Box(Modifier.weight(1f), Alignment.Center) { Txt(n, ty.tiny, if (i == lit) t.ink else t.dim, max = 1) } } } } }
/** A few thin columns of blocks side by side for each name, all on one scale. */
@Composable fun Groups(l: List<List<Double>>, cs: List<Color>, names: List<String>, m: Modifier = Modifier, lit: Int = -1, say: (Int) -> String, pick: (Int) -> Unit) { val t = th; val ty = ty; val tm = androidx.compose.ui.text.rememberTextMeasurer(16); var hot by remember { mutableStateOf<Offset?>(null) }; val now by rememberUpdatedState(pick); val size1 by rememberUpdatedState(l.size); val top = l.maxOfOrNull { it.maxOrNull() ?: 0.0 }?.coerceAtLeast(1e-9) ?: 1.0; fun at(x: Float, w: Float) = (x / w * size1).toInt().coerceIn(0, max(0, size1 - 1))
    Column(m) { Canvas(Modifier.fillMaxWidth().weight(1f).padding(vertical = 3.dp).point({ hot = it }) { p -> if (size1 > 0) now(at(p.x, size.width.toFloat())) }) { val g = dot; val w = size.width / l.size.coerceAtLeast(1); val rows = (size.height / (4 * g)).toInt().coerceAtLeast(1); val n = cs.size; val wide = (((w * .74f) / n / g).toInt() - 1).coerceAtLeast(1) * g
            l.forEachIndexed { i, v -> val x0 = ((i * w + (w - n * (wide + g)) / 2) / g).roundToInt() * g; v.forEachIndexed { k, q -> val to = if (q > 0) (q / top * rows).roundToInt().coerceIn(1, rows) else 0; val x = x0 + k * (wide + g); if (to == 0) drawRect(t.line, Offset(x, size.height - g), Size(wide, g)); for (r in 0 until to) drawRect(if (lit >= 0 && i != lit) lerp(cs[k], t.panel, .38f) else cs[k], Offset(x, size.height - (r + 1) * 4 * g + g), Size(wide, 3 * g)) } }
            hot?.let { p -> if (l.isNotEmpty()) tip(tm, say(at(p.x, size.width)), ty, t, p) } }
        Row(Modifier.fillMaxWidth()) { names.forEachIndexed { i, x -> Box(Modifier.weight(1f), Alignment.Center) { Txt(x, ty.tiny, if (i == lit) t.ink else t.dim, max = 1) } } } } }
