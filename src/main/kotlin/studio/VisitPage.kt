package com.lifetracker.studio

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.style.TextAlign
import com.lifetracker.app.engine.*
import kotlin.math.*

/* A sheet of paper for a doctor or therapist. The phone and the computer draw the same one. Black on white, so it survives any printer. */

/** How high A4 is for its width. */ const val A4 = 1.41421f
private val SHEET_BG = Color.White; private val SHEET_INK = Color(0xFF14181F); private val SHEET_DIM = Color(0xFF5B6472); private val SHEET_LINE = Color(0xFFD5DAE1); private val SHEET_BAND = Color(0xFFEDF0F4)

fun DrawScope.visitPage(x: Visit, name: String, k: CardKit) { val p = Ruler(this, k); val l = 24f; val w = 312f; drawRect(SHEET_BG); var y = 24f; fun rule(at: Float) = p.box(l, at, w, .6f, SHEET_LINE, 0f)
    fun head(s: String) { y += 9; y += p.text(s, l, y, 9f, w, SHEET_INK) + 3 }
    y += p.text("My last ${x.days} days", l, y, 19f, w, SHEET_INK) + 1; if (name.isNotBlank()) y += p.text(name, l, y, 10f, w, SHEET_INK, own = true) + 1
    y += p.text("${Fmt.date(x.first)} to ${Fmt.date(x.last)}. Something was written down on ${x.logged} of ${x.span} days.", l, y, 7.5f, w, SHEET_DIM, false) + 5; rule(y)
    if (x.ask.isNotEmpty()) { head("What I want to ask"); x.ask.take(5).forEach { q -> p.text("•", l, y, 9f, 8f, SHEET_INK, own = true); y += p.text(q, l + 9, y, 9f, w - 9, SHEET_INK, false, 2, own = true) + 2.5f }; y += 3; rule(y) }
    // the table: what, usually, from to, day by day, before
    val c = floatArrayOf(l, 100f, 146f, 204f, 306f); y += 8; listOf("", "Average", "Mostly between", "Day by day", "Before").forEachIndexed { i, s -> p.text(s, c[i], y, 6.6f, (if (i < 4) c[i + 1] else l + w) - c[i] - 4, SHEET_DIM, false) }; y += 11
    val foot = p.high - 58 - (if (x.facts.isEmpty()) 0f else 14f + x.facts.size * 11) - (if (x.events.isEmpty()) 0f else 26f + x.events.size * 11); val rows = x.rows; val h = ((foot - y) / max(1, rows.size)).coerceIn(17f, 30f)
    for (r in rows) { if (y + h > foot + 6) break; val t = y + (h - 9) / 2; p.text(r.label, c[0], t - 2, 8.6f, c[1] - c[0] - 5, SHEET_INK, own = r.own); p.text(k.say(r.usual), c[1], t - 2, 8.6f, c[2] - c[1] - 4, SHEET_INK, own = true); p.text(r.range, c[2], t - 1.2f, 7.4f, c[3] - c[2] - 5, SHEET_INK, false); p.text(r.before.ifEmpty { "–" }, c[4], t - 1.2f, 7.4f, l + w - c[4], SHEET_DIM, false)
        val bx = c[3]; val bw = c[4] - c[3] - 9; val bh = h - 6; p.box(bx, y + 1, bw, bh, SHEET_BAND, 1.5f); val n = r.v.size; val d = (r.hi - r.lo).let { if (it < 1e-9) 1.0 else it }; fun pt(i: Int) = p.at(bx + 3 + (bw - 6) * (if (n < 2) .5f else i / (n - 1f)), y + 1 + 2.5f + (bh - 5) * (1 - ((r.v[i] - r.lo) / d).toFloat().coerceIn(0f, 1f)))
        var was = -9; for (i in 0 until n) if (r.v[i].ok) { val q = pt(i); if (i - was == 1) drawLine(SHEET_INK, pt(was), q, .8f * p.u, StrokeCap.Round); if (n <= 31 || i - was > 1) drawCircle(SHEET_INK, (if (n <= 31) 1.15f else .7f) * p.u, q); was = i }; y += h }
    y += 2; rule(y)
    if (x.facts.isNotEmpty()) { head("Counted"); x.facts.forEach { y += p.text(it, l, y, 8.4f, w, SHEET_INK, false) + 1.5f } }
    if (x.events.isNotEmpty()) { head("What else was going on"); x.events.forEach { (e, s) -> val a = p.lay(k.say(e.type), 8.4f, 90f, SHEET_INK, true, 1, TextAlign.Start).size.width / p.u; p.text(e.type, l, y, 8.4f, 90f, SHEET_INK); y += p.text((if (e.name.isBlank()) "" else e.name + ", ") + k.say(s), l + min(a, 90f) + 6, y, 8.4f, w - 100, SHEET_INK, false, own = true) + 1.5f } }
    p.text("The numbers come from a diary, not from a medical device. This page describes. It doesn't diagnose.", l, p.high - 32, 6.8f, w - 62, SHEET_DIM, false, 2); p.text("Life Tracker", l + w - 60, p.high - 32, 7.4f, 60f, SHEET_DIM, al = TextAlign.End, own = true) }
