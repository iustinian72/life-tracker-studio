package com.lifetracker.studio

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/* From paper to singularity: every ship with a light, a flame and an arrival of its own. The website shows the same. */

/** The light of each ship. */
val SHIP_LIGHT = longArrayOf(0xFFF4EFE2, 0xFFE0703E, 0xFF4CC7A0, 0xFFD69A3C, 0xFF8A93AD, 0xFFC8D6F6, 0xFFFFC72E, 0xFFFF9A2A, 0xFF2FD07A, 0xFF8FE6B4, 0xFF3E7BFF, 0xFFA45CFF, 0xFFFF2F4E, 0xFFC9F0E0, 0xFF9BE4FF, 0xFFDCE4F2, 0xFFB45CFF, 0xFFC98A5A, 0xFF4CFFC0, 0xFFFF5FC4, 0xFF54E6FF, 0xFFFF9A3A, 0xFFD07CFF, 0xFFFFD27A).map { Color(it) }
private fun rn(i: Int, k: Double) = (sin(i * k) * 43758.5453).let { it - floor(it) }.toFloat()
private class Turning(val view: ShipView = ShipView(), val seen: LinkedHashMap<Int, ImageBitmap> = LinkedHashMap())

/** The stage without words. [at]: which ship. A finger turns it. */
@Composable fun ShipParade(at: Int, m: Modifier, calm: Boolean) { val sheet = remember { PixelSheet(150) }; val turn = remember { Turning() }; var t by remember { mutableFloatStateOf(if (calm) 9f else 0f) }; var born by remember { mutableFloatStateOf(0f) }; var spin by remember { mutableFloatStateOf(0f) }; var ang by remember { mutableFloatStateOf(1.6f) }
    LaunchedEffect(at) { born = if (calm) -9f else t }; LaunchedEffect(calm) { if (!calm) { var last = 0L; while (true) withFrameNanos { n -> if (last != 0L) { val d = ((n - last) / 1e9f).coerceAtMost(.05f); t += d; ang += d * 2.4f + spin; spin *= .94f }; last = n } } }
    androidx.compose.foundation.Canvas(m.pointerInput(Unit) { detectHorizontalDragGestures { c, d -> c.consume(); ang += d / 42f / density; spin = d / 90f / density } }) { val e = t - born; sheet.paint(this) { val W = size.width; val H = size.height; val c = SHIP_LIGHT[at]; val p = (e / .75f).coerceIn(0f, 1f); val o = 1 - (1 - p).pow(3); val mid = Offset(W / 2, H * .47f); val end = at == 23; drawRect(Color(0xFF05070C))
        // stars: they rush by when a ship arrives, and at the end they fall into the hole
        for (i in 0 until 130) { val z = .25f + rn(i, 7.1) * 1.6f; val col = if (i % 6 == 0) lerp(c, Color.White, .45f) else Color.White.copy(alpha = .2f + .55f * rn(i, 3.7)); if (end) { val q = (rn(i, 9.9) + t * .11f * z) % 1f; val r = (1 - q).pow(1.6f) * W * .75f; val a = rn(i, 5.3) * 6.283f + 5f * q * q + t * .2f; drawRect(col, Offset(mid.x + cos(a) * r, mid.y + sin(a) * r * .8f), Size(1f, 1f)) } else { val y = (rn(i, 9.9) * H + t * (9f + at * .8f) * z + (1 - (1 - (e / 1.4f).coerceIn(0f, 1f)).pow(3)) * 160f * z) % H; drawRect(col, Offset(rn(i, 5.3) * W, y), Size(1f, 1f + (1 - o) * 12f * z)) } }
        // light in flat rings with a pattern between them
        val R = min(W * .62f, H * .52f) * (1 + .04f * sin(t * 1.7f)); for (k in 5 downTo 1) drawCircle(c.copy(alpha = .055f), R * k / 5f, mid); for (i in 0 until 260) { val a = i * 2.39996f; val r = R * sqrt(i / 260f) * 1.12f; drawRect(c.copy(alpha = .16f), Offset(mid.x + cos(a) * r, mid.y + sin(a) * r), Size(1f, 1f)) }
        if (end) for (i in 0 until 300) { val f = rn(i, 6.18); val d = H * (.16f + .30f * f * f); val a = t * (3.2f - 2.4f * f) + i * 2.4f; drawRect(lerp(Color(0xFFFFFAE6), Color(0xFFFF7828), f).copy(alpha = (.25f + .6f * (1 - f)) * o), Offset(mid.x + cos(a) * d * 1.7f, mid.y + H * .02f + sin(a) * d * .40f), Size(if (f < .3f) 2f else 1f, 1f)) }
        // the ship itself, from sixteen sides
        val side = Math.floorMod(ang.toInt(), 16); val f = if (calm) 1 else (t * 14).toInt().mod(4); val n = 120; val pic = turn.seen.getOrPut(at * 1000 + side * 10 + f) { pixelPicture(shipGrid(turn.view, ShipLook(at, 10, if (at > 11) 3 else 0), n, 150, -1.05f + side * (PI / 8).toFloat(), .12f, 0f, .78f, 1f, f / 14f, Livery()), n, 150) }.also { while (turn.seen.size > 70) turn.seen.remove(turn.seen.keys.first()) }
        val s = max(1f, floor(H * .74f / 150f * 2) / 2f); val shake = if (p < 1) sin(t * 60) * 2 * (1 - p) else 0f; drawImage(pic, dstOffset = IntOffset((mid.x - n * s / 2 + shake).roundToInt(), (mid.y - 75 * s + (1 - o) * H * .5f + sin(t * 1.1f) * 2 + 8 * s).roundToInt()), dstSize = IntSize((n * s).toInt(), (150 * s).toInt()), filterQuality = FilterQuality.None)
        if (e < 1.6f && !calm) { for (i in 0 until 70 + at * 4) { val a = rn(i, 11.3) * 6.283f; val v = (20 + rn(i, 4.1) * (60 + at * 3)) * (1 - (1 - e / 1.6f).pow(2)); drawRect((if (i % 3 == 0) Color.White else c).copy(alpha = (1 - e / 1.6f)), Offset(mid.x + cos(a) * v, mid.y + sin(a) * v * .85f + 26 * e * e), Size(1f + i % 2, 1f + i % 2)) }
            for (k in listOf(1f, 1.5f)) { val r = o * H * .62f * k; if (p < 1) for (i in 0 until 110) { val a = i * 6.283f / 110; drawRect(lerp(c, Color.White, .4f).copy(alpha = 1 - p), Offset(mid.x + cos(a) * r, mid.y + sin(a) * r * .8f), Size(2f, 2f)) } }; if (p < .5f) drawRect(lerp(c, Color.White, .7f).copy(alpha = (1 - 2 * p) * .5f)) } } } }

/** All 24 ships as a show: what you fly, what you have flown, and what the hours will bring. */
@Composable fun ParadeShow(st: Store, sn: Snap, close: () -> Unit) { val h = remember(sn) { Hours(sn) }; var at by remember { mutableIntStateOf(h.at) }; val c = SHIP_LIGHT[at]; fun go(d: Int) { at = Math.floorMod(at + d, 24); Sound.of(if (at == 23) Snd.LEVEL else Snd.MEDAL, min(4, at / 5)) }
    Box(Modifier.fillMaxSize().background(Color(0xFF05070C)).pointerInput(Unit) { }) { ShipParade(at, Modifier.fillMaxSize(), th.motion <= 0)
        Row(Modifier.fillMaxWidth().padding(24.dp), verticalAlignment = Alignment.CenterVertically) { Txt("${at + 1} / 24", ty.title, Color.White.copy(alpha = .7f), raw = true); Spacer(Modifier.weight(1f)); IconBtn(Icons.Rounded.Close, "Close", size = 44.dp, tint = Color.White, f = close) }
        Column(Modifier.align(Alignment.BottomCenter).padding(28.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) { Txt(Tier.entries[at].label, ty.big.copy(fontSize = ty.big.fontSize * 3f, lineHeight = ty.big.lineHeight * 2.7f), Color.White, max = 1); Txt(if (at == h.at) "This one is yours right now" else if (at < h.at) h.reached(at)?.let { "Yours since ${Fmt.date(it)}" } ?: "Yours" else "At ${Fmt.n0(HULL_HOURS[at].toDouble())} flight hours", ty.title, c); Spacer(Modifier.height(8.dp)); Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { BigBtn("Before", Icons.AutoMirrored.Rounded.ArrowBack, false, Modifier.width(190.dp)) { go(-1) }; BigBtn("Next", Icons.AutoMirrored.Rounded.ArrowForward, true, Modifier.width(190.dp)) { go(1) } } } } }
