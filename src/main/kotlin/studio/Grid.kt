package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlin.math.*

/*
 * What the cockpit is built from: blocks, dials and signs on one grid. One dot of the grid is two pixels on a normal screen.
 * Every line, ring and bar here belongs next to its name, because some people can't tell the seven colours apart.
 */

/** The size of one dot, a whole number of pixels on every screen. */
val DrawScope.dot: Float get() = (2 * density).roundToInt().coerceAtLeast(1).toFloat()
/** To the next line of the grid. */
private fun DrawScope.snap(x: Float) = (x / dot).roundToInt() * dot

/** A bar made of blocks. Something above nothing always fills one of them. [mark]: a thin line, such as where the month is. */
@Composable fun Blocks(part: Double, c: Color, m: Modifier = Modifier, height: Dp = 10.dp, wide: Dp = 8.dp, mark: Float? = null, empty: Color = th.sunk) { val ink = th.ink; Canvas(m.height(height)) { val g = dot; val w = snap(wide.toPx()).coerceAtLeast(g); val n = ((size.width + g) / (w + g)).toInt().coerceAtLeast(1); val full = blocks(part, n)
    for (i in 0 until n) drawRect(if (i < full) c else empty, Offset(i * (w + g), 0f), Size(w, size.height)); if (mark != null) drawRect(ink, Offset(snap(mark.coerceIn(0f, 1f) * (n * (w + g) - g)) - g / 2, -g), Size(g, size.height + 2 * g)) } }
/** How many of [n] blocks are full. */
fun blocks(part: Double, n: Int): Int = if (part.isNaN() || part <= 0) 0 else (part * n).roundToInt().coerceIn(1, n)

/** One block for each day: true is full, false is empty, null is not asked for and smaller. */
@Composable fun Days(l: List<Boolean?>, c: Color, m: Modifier = Modifier, block: Dp = 10.dp, gap: Dp = 4.dp) { val t = th; Canvas(m.size((block + gap) * l.size - gap, block)) { val b = snap(block.toPx()); val g = snap(gap.toPx()); l.forEachIndexed { i, on -> val x = i * (b + g); if (on == null) drawRect(t.sunk, Offset(x + b / 4, b / 4), Size(b / 2, b / 2)) else drawRect(if (on) c else t.sunk, Offset(x, 0f), Size(b, b)) } } }

/** A dial: blocks on a ring and a needle. Without a value it is empty and has none. */
@Composable fun Dial(part: Double, c: Color, m: Modifier = Modifier) { val t = th; Canvas(m) { val g = dot; val b = 3 * g; val r = size.minDimension / 2 - b; val o = Offset(snap(center.x), snap(center.y + r * .12f)); val ok = !part.isNaN(); val k = if (ok) part.coerceIn(0.0, 1.0).toFloat() else 0f
    for (i in 0..20) { val a = (-125 + 12.5f * i) * PI.toFloat() / 180; val on = ok && i <= k * 20 && k > 0; drawRect(if (on) c else t.line, Offset(snap(o.x + sin(a) * r - b / 2), snap(o.y - cos(a) * r - b / 2)), Size(b, b)) }
    if (ok) { val a = (-125 + 250 * k) * PI.toFloat() / 180; var q = 0f; while (q < r * .68f) { drawRect(t.ink, Offset(snap(o.x + sin(a) * q - g), snap(o.y - cos(a) * q - g)), Size(2 * g, 2 * g)); q += g } }; drawRect(if (ok) t.ink else t.line, Offset(o.x - 2 * g, o.y - 2 * g), Size(4 * g, 4 * g)) } }

/** The last days as small columns, the newest one bright. */
@Composable fun Columns(l: List<Double>, c: Color, m: Modifier = Modifier, last: Boolean = true) { val t = th; val dull = lerp(c, t.panel, .55f); Canvas(m) { val g = dot; val n = l.size.coerceAtLeast(1); val w = (snap(size.width / n) - g).coerceAtLeast(g); l.forEachIndexed { i, v -> val h = if (v.isNaN()) g else snap(size.height * v.coerceIn(0.0, 1.0).toFloat()).coerceAtLeast(2 * g); drawRect(if (v.isNaN()) t.line else if (last && i == n - 1) c else dull, Offset(i * (w + g), size.height - h), Size(w, h)) } } }

/** Several lines that move in steps from day to day, each in its own colour. [lit]: the one that stays bright while the mouse is on its name. [top] and [low] are the ends of the scale. */
fun DrawScope.stepLine(l: List<Double>, c: Color, ground: Color, low: Double, top: Double, end: Color? = null) {
    val g = dot; val n = l.size; if (n < 2) return; val w = size.width; var was = Float.NaN; var q = 0f
    fun high(v: Double): Float { val k = (1 - (v - low) / (top - low)).coerceIn(0.0, 1.0); return snap((k * (size.height - 2 * g)).toFloat()) }
    while (q < w) {
        val f = q / w * (n - 1); val a = min(n - 2, f.toInt()); val u = f - a; val v0 = l[a]; val v1 = l[a + 1]; val move = ((u - .28f) / .44f).coerceIn(0f, 1f)
        // between a day with a value and one without, the line stops halfway instead of guessing
        val v = if (!v0.isNaN() && !v1.isNaN()) v0 + (v1 - v0) * move else if (u < .28f) v0 else if (u > .72f) v1 else Double.NaN
        if (v.isNaN()) was = Float.NaN else { val p = high(v); val hi = if (was.isNaN()) p else min(was, p); val lo = if (was.isNaN()) p else max(was, p); drawRect(ground, Offset(q, hi - g), Size(g, lo - hi + 4 * g)); drawRect(c, Offset(q, hi), Size(g, lo - hi + 2 * g)); was = p }
        q += g }
    val z = l.last(); if (end != null && !z.isNaN()) { val p = high(z); val x = snap(w); drawRect(ground, Offset(x - 3 * g, p - 2 * g), Size(5 * g, 6 * g)); drawRect(end, Offset(x - 2 * g, p - g), Size(3 * g, 4 * g)) } }

// ---------- signs ----------
/** Signs on a grid of 15 by 15, drawn for this app. Each sits exactly in the middle of what it fills. */
enum class Sign(vararg rows: String) {
    HOME("......##.......", ".....####......", "....######.....", "...###..###....", "..###....###...", ".###......###..", ".##........##..", ".##........##..", ".##..####..##..", ".##..#..#..##..", ".##..#..#..##..", ".####....####.."),
    LOG("..........##...", ".........####..", "........##.###.", ".......##...##.", "......##...##..", ".....##...##...", "....##...##....", "...##...##.....", "..##...##......", "..#...##.......", "..#..##........", "..####........."),
    MONEY("..###########..", ".#...........#.", ".#############.", ".#...........#.", ".#........####.", ".#.......#..##.", ".#.......#..##.", ".#........####.", ".#...........#.", "..###########.."),
    HABITS("...........##..", "..........###..", ".........###...", "........###....", ".##....###.....", ".###..###......", "..######.......", "...####........", "....##........."),
    GOALS("....#######....", "...#.......#...", "..#..#####..#..", ".#..#.....#..#.", ".#.#..###..#.#.", ".#.#.#####.#.#.", ".#.#.#####.#.#.", ".#.#.#####.#.#.", ".#.#..###..#.#.", ".#..#.....#..#.", "..#..#####..#..", "...#.......#...", "....#######...."),
    TRENDS(".#.............", ".#.............", ".#.........##..", ".#........#..#.", ".#...##..#.....", ".#..#..##......", ".#.#...........", ".#.............", ".#.............", ".#.............", ".#############."),
    MOONSHOT(".......#.......", "......###......", "......###......", ".....##.##.....", ".....#...#.....", ".....#...#.....", ".....##.##.....", "....#######....", "...##.###.##...", "..###.###.###..", "..##..###..##..", "..#....#....#..", "......#.#......", ".......#......."),
    LAB("....#######....", ".....#...#.....", ".....#...#.....", ".....#...#.....", ".....#...#.....", "....#.....#....", "...#.......#...", "...#.#.....#...", "..#...###...#..", "..###########..", ".#############.", ".#############.", "..###########.."),
    PC(".#############.", ".#...........#.", ".#.#.........#.", ".#.#...#.....#.", ".#.#.#.#..#..#.", ".#.#.#.#.##..#.", ".#...........#.", ".#############.", "......###......", "......###......", "...#########..."),
    JOURNAL("..##########...", ".#..........#..", ".#..#####...#..", ".#..........#..", ".#..#######.#..", ".#..........#..", ".#..####....#..", ".#..........#..", ".#.#########...", ".##.........#..", ".#..........#..", "..###########.."),
    AWARDS("...#########...", ".###.......###.", ".#.#.......#.#.", ".#.#.......#.#.", ".#.#.......#.#.", "..##.......##..", "....#.....#....", ".....#...#.....", "......###......", ".......#.......", ".......#.......", ".....#####....."),
    PROFILE(".....#####.....", "....#.....#....", "...#..###..#...", "...#.#####.#...", "...#.#####.#...", "...#.......#...", "....#.....#....", "....#######....", "..##.......##..", ".#...........#.", ".#...........#.", ".#############."),
    SETTINGS(".#######.###...", ".......###.....", ".......#.#.....", ".......###.....", "...............", ".###.#########.", "...###.........", "...#.#.........", "...###.........", "...............", ".#########.###.", ".........###...", ".........#.#...", ".........###..."),
    ADD("......###......", "......###......", "......###......", "......###......", "..###########..", "..###########..", "..###########..", "......###......", "......###......", "......###......", "......###......"),
    LESS("..###########..", "..###########..", "..###########.."),
    GOOD("............##.", "...........###.", "..........###..", ".........###...", ".##.....###....", ".###...###.....", "..###.###......", "...#####.......", "....###........", ".....#........."),
    NEXT("....##.........", ".....##........", "......##.......", ".......##......", "........##.....", ".......##......", "......##.......", ".....##........", "....##........."),
    BACK(".........##....", "........##.....", ".......##......", "......##.......", ".....##........", "......##.......", ".......##......", "........##.....", ".........##...."),
    SHARE("..........###..", ".........#####.", "........######.", "......##.#####.", "....##....###..", ".###...........", "#####..........", "#####..........", ".###...........", "....##....###..", "......##.#####.", "........######.", ".........#####.", "..........###.."),
    MOON(".....####......", "...###.........", "..###..........", "..##...........", ".###...........", ".###...........", ".###...........", ".####.......#..", "..####.....##..", "..###########..", "...#########...", ".....#####....."),
    FOOD("..#.#.#....##..", "..#.#.#...###..", "..#.#.#...###..", "..#.#.#...###..", "..#####...###..", "...###....###..", "....#.....###..", "....#......#...", "....#......#...", "....#......#...", "....#......#...", "....#......#..."),
    WORK(".....#####.....", ".....#...#.....", ".#############.", ".#...........#.", ".#...........#.", ".#####.#.#####.", ".#...#####...#.", ".#...........#.", ".#...........#.", ".#############."),
    MOOD("....#######....", "..##.......##..", ".#...........#.", ".#..##...##..#.", "#...##...##...#", "#.............#", "#.............#", "#..#.......#..#", "#..##.....##..#", ".#..#######..#.", ".#...#####...#.", "..##.......##..", "....#######...."),
    SCREEN("...#########...", "...#.......#...", "...#.......#...", "...#.......#...", "...#.......#...", "...#.......#...", "...#.......#...", "...#.......#...", "...#.......#...", "...#########...", "...#...#...#...", "...#########...");
    /** Where the dots are, moved so that the sign sits in the middle. */
    val dots: List<Offset> = rows.flatMapIndexed { y, r -> r.mapIndexedNotNull { x, c -> if (c == '#') Offset(x.toFloat(), y.toFloat()) else null } }.let { l -> val w = (l.minOf { it.x } + l.maxOf { it.x } + 1) / 2; val h = (l.minOf { it.y } + l.maxOf { it.y } + 1) / 2; l.map { Offset(it.x - w, it.y - h) } }
}
fun DrawScope.sign(s: Sign, c: Color, px: Float = dot, at: Offset = center) { for (d in s.dots) drawRect(c, Offset((at.x + d.x * px).roundToInt().toFloat(), (at.y + d.y * px).roundToInt().toFloat()), Size(px, px)) }
/** A sign, [dots] as large as the grid: 1 is thirty pixels wide on a normal screen, .5 is fifteen. */
@Composable fun SignArt(s: Sign, c: Color = th.dim, size: Dp = 30.dp, m: Modifier = Modifier, name: String? = null) = Canvas(m.size(size).then(if (name == null) Modifier else Modifier.semantics { contentDescription = Speech.say(name) })) { sign(s, c, (size.toPx() / 15).roundToInt().coerceAtLeast(1).toFloat()) }
/** The sign of an area. */
val com.lifetracker.app.engine.Cat.sign get() = when (this) { com.lifetracker.app.engine.Cat.FIN -> Sign.MONEY; com.lifetracker.app.engine.Cat.HEALTH -> Sign.MOON; com.lifetracker.app.engine.Cat.NUTR -> Sign.FOOD; com.lifetracker.app.engine.Cat.PROD -> Sign.WORK; com.lifetracker.app.engine.Cat.MOOD -> Sign.MOOD; com.lifetracker.app.engine.Cat.SCREEN -> Sign.SCREEN; com.lifetracker.app.engine.Cat.HABITS -> Sign.HABITS }
