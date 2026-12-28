package com.lifetracker.studio

import androidx.compose.ui.graphics.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/* The phone app's themes, from the same numbers. Each comes light and dark. */
private fun hue(x: Float) = ((x % 360) + 360) % 360
private fun under(h: Float, s: Float, l: Float, need: Float = 3.7f): Color { var k = l; var c = Color.hsl(h, s, k); while (contrast(c, Color.White) < need && k > .1f) { k -= .01f; c = Color.hsl(h, s, k) }; return c }
/** Lightens a colour until it stands out from [bg], or darkens it on light grounds. */
fun Color.clear(bg: Color, need: Float = 3.2f): Color { var c = this; val to = if (bg.luminance() < .4f) Color.White else Color.Black; var i = 0; while (contrast(c, bg) < need && i++ < 40) c = lerp(c, to, .05f); return c }
/** A whole theme grown from one hue. */
fun grow(name: String, h: Float, s: Float, accent: Color, cats: List<Color>, dark: Boolean): Theme = if (dark) { val p = Color.hsl(h, s * .34f, .125f); Theme(name, true, Color.hsl(h, s * .42f, .07f), Color.hsl(h, s * .5f, .11f), p, Color.hsl(h, s * .4f, .05f), Color.hsl(h, s * .25f, .95f), Color.hsl(h, s * .22f, .7f), Color.hsl(h, s * .26f, .25f), accent.clear(p, 4.5f), cats.map { it.clear(p, 4.2f) }) }
    else { val p = Color.hsl(h, s * .6f, .99f); Theme(name, false, Color.hsl(h, s * .55f, .925f), Color.hsl(h, s * .55f, .88f), p, Color.hsl(h, s * .5f, .9f), Color.hsl(h, s * .5f, .11f), Color.hsl(h, s * .22f, .36f), Color.hsl(h, s * .35f, .8f), accent.clear(p, 4.5f), cats.map { it.clear(p) }) }
private fun one(name: String, h: Float, s: Float = .72f, dark: Boolean): Theme { val k = listOf(.40f to 0f, .27f to 14f, .47f to -12f, .33f to -20f, .22f to 4f, .50f to 18f, .30f to -6f); return grow(name, h, s, under(h, s, .44f, 4.3f), k.map { (li, dh) -> under(hue(h + dh), s, li) }, dark) }
private class Mix(val name: String, val h: Float, val s: Float, val btn: Long, vararg val c: Long)
private val ONES = listOf(Triple("Red", 356f, .72f), Triple("Orange", 22f, .82f), Triple("Yellow", 43f, .9f), Triple("Green", 148f, .62f), Triple("Blue", 218f, .8f), Triple("Purple", 268f, .66f), Triple("Pink", 328f, .7f))
private val MIXES = listOf(Mix("Christmas", 12f, .5f, 0xFFB3202C, 0xFFB3202C, 0xFF17703A, 0xFF2B5C93, 0xFF8E2A5E, 0xFFA86A00, 0xFFD0393B, 0xFF0F5C52), Mix("Winter", 208f, .55f, 0xFF2A6FB0, 0xFF5B62C4, 0xFF1F7F86, 0xFF2A6FB0, 0xFF8A4F9E, 0xFF4C6A80, 0xFF3D8BC4, 0xFF1C4E80), Mix("Spring", 335f, .5f, 0xFFC93F7B, 0xFF9A58C9, 0xFF3F8A3A, 0xFF3B7FD1, 0xFFC93F7B, 0xFFB86B12, 0xFFD9568F, 0xFF2C8577), Mix("Easter", 268f, .5f, 0xFF7B57C2, 0xFF7B57C2, 0xFF4B8B3B, 0xFF3E84C6, 0xFFC94F7C, 0xFFB07400, 0xFFB4569F, 0xFF23877F),
    Mix("Summer", 42f, .75f, 0xFFC95A0B, 0xFF0085A8, 0xFF2E8B45, 0xFF1D74D8, 0xFFE0384F, 0xFFC95A0B, 0xFFD43D86, 0xFF00857A), Mix("Fall", 26f, .5f, 0xFFA8481A, 0xFF7C4A8A, 0xFF5E7A1F, 0xFF3F6B8C, 0xFFA32E2E, 0xFFB5651D, 0xFF9C3F5E, 0xFF3F6F5C), Mix("New Year", 246f, .5f, 0xFF4B3FB5, 0xFF4B3FB5, 0xFF1F7F74, 0xFF2467C4, 0xFFC22F6B, 0xFFA66A00, 0xFF9A3FB8, 0xFF3D5A80), Mix("Valentine", 346f, .6f, 0xFFC92A54, 0xFFA83279, 0xFF3F7F54, 0xFF5C6BC0, 0xFFC92A54, 0xFFB5562B, 0xFFE0457B, 0xFF7A3E57),
    Mix("Martisor", 2f, .35f, 0xFFC1272D, 0xFFC1272D, 0xFF4A7D3A, 0xFF3C6E9F, 0xFFD6466A, 0xFF9C6B1E, 0xFF8E3B4A, 0xFF2F7A72), Mix("Midsummer", 158f, .5f, 0xFF1B7A5A, 0xFF1B7A5A, 0xFF4F7F1C, 0xFF2D6FA3, 0xFFC04A63, 0xFFA3700A, 0xFF7E57B0, 0xFF17697A), Mix("Halloween", 24f, .7f, 0xFFB84A00, 0xFF6A3FA0, 0xFF4E7A1E, 0xFF3A5FA8, 0xFFA8283A, 0xFFC25A00, 0xFF8C2F8F, 0xFF3C6B62), Mix("November", 212f, .22f, 0xFF3F6285, 0xFF5A5F8F, 0xFF4C7560, 0xFF3F6285, 0xFF96506A, 0xFF85683F, 0xFF76589A, 0xFF35707A))
val PHONE_THEMES: List<Theme> by lazy { listOf(false, true).flatMap { d -> fun n(s: String) = if (d) "$s, dark" else s
    listOf(grow(n("Classic"), 160f, .22f, Color(0xFF0B8A4D), Cat.entries.map { Color(it.color) }, d)) + ONES.map { (a, h, s) -> one(n(a), h, s, d) } + MIXES.map { m -> grow(n(m.name), m.h, m.s, Color(m.btn), m.c.map { Color(it) }, d) } }.map { x -> val h = x.accent.hsv(); x.lively(Color.hsv(hue(h[0] + 34f), h[1], h[2]).clear(x.panel, if (x.dark) 4.5f else 4.3f)) } }
