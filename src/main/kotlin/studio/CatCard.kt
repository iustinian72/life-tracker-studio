package com.lifetracker.studio

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.style.TextAlign
import com.lifetracker.app.engine.*
import com.lifetracker.app.engine.Streak
import kotlin.math.*

/** What a card about one part of life may say. Never weight, notes, names of habits, what somebody is quitting, or an amount of money. */
fun catFacts(sn: Snap, c: Cat): List<Pair<String, String>> { val e = sn.e; val a = sn.data; if (c == Cat.FIN) { val m = sn.money; val n = m.now; return listOfNotNull(if (m.totalBudget.ok && m.totalBudget > 0) "of the budget used" to Fmt.pct(n.spent / m.totalBudget) else null, if (n.savingsRate.ok) "of the income saved" to Fmt.pct(n.savingsRate) else null, "days without spending" to "${n.noSpend}", if (n.impulseShare.ok) "on impulse" to Fmt.pct(n.impulseShare) else null) }
    if (c == Cat.HABITS) { val v = e.mean(S.HABITN, 30); return listOfNotNull(if (v.ok) "of the habits done" to Fmt.pct(v) else null, "habits followed" to "${(0 until HABIT_SLOTS).count { a.habitName(it, sn.today).isNotBlank() }}", "days logged in a row" to "${e.streakNow(Streak.LOG)}") }
    return (listOf(S.SLEEP, S.STEPS, S.EXER, S.RUN) + S.entries).distinct().filter { it.cat == c && it != S.WORKOUT && it != S.of(c) && it != S.WEIGHT && it != S.COUNTER && it != S.PARTNER && a.shows(it) }.mapNotNull { s -> val v = if (s == S.RUN) (max(0, e.ti - 29)..e.ti).sumOf { i -> e[s][i].takeIf { it.ok } ?: 0.0 } else e.mean(s, 30); if (!v.ok || s == S.RUN && v < .1) null else (if (s == S.RUN) "Run in 30 days" else s.label) to Fmt.stat(s, v) }.take(6) }

/** One part of life over the last 30 days, 360 units wide like all cards. */
fun DrawScope.catCard(c: Cat, sn: Snap, name: String, k: CardKit) { val p = Ruler(this, k); val e = sn.e; val s = S.of(c); val hue = lerp(k.cat(c), Color.White, .18f); val soft = Color.White.copy(alpha = .74f); val faint = Color.White.copy(alpha = .14f); val tall = p.high > 520; val top = if (tall) 80f else 28f; val low = p.high - if (tall) 92f else 28f; drawRect(Color(0xFF07090D)); starsOver(sn.today)
    var y = top; if (name.isNotBlank()) y += p.text(name, 24f, y, 14f, 312f, soft, own = true) + 2; y += p.text(c.label, 24f, y, 34f, 312f) + 2; y += p.text("The last 30 days", 24f, y, 14f, 312f, soft, false) + 12; val v = e.mean(s, 30); val h = p.text(if (v.ok) Fmt.n0(v) else "–", 24f, y, if (tall) 92f else 74f, 190f, own = true); p.text("of 100 on average", 24f, y + h - 6, 14f, 190f, soft, false)
    val was = e.mean(s, 30, 30); if (v.ok && was.ok) { val d = v - was; p.text(if (abs(d) < 1) "like the month before" else if (d > 0) "up ${Fmt.n0(d)} on the month before" else "down ${Fmt.n0(-d)} on the month before", 200f, y + h - 6, 14f, 136f, soft, false, 2, TextAlign.End) }; y += h + (if (tall) 34 else 28)
    val facts = catFacts(sn, c).take(if (tall) 6 else 4); val rows = (facts.size + 1) / 2; val room = low - 26 - rows * 62f; val high = min(150f, room - 14 - y).coerceAtLeast(24f); for (i in 0 until 30) { val q = e.ti - 29 + i; val x = if (q in 0 until e.n && e.logged[q]) e[s][q] else NA; val b = if (x.ok) max(4f, high * (x / 100).toFloat()) else 2f; p.box(24 + i * 10.4f, y + high - b, 7.4f, b, if (x.ok) hue else faint, 2.5f) }; y = max(y + high + 14, if (tall) y + high + 22 else room)
    facts.forEachIndexed { i, (l, t) -> val x = 24f + i % 2 * 160; val yy = y + i / 2 * 62; p.box(x, yy, 150f, 1f, faint, 0f); p.text(t, x, yy + 8, 25f, 150f); p.text(l, x, yy + 38, 12f, 150f, soft, false) }; p.text("Life Tracker", 24f, low - 14, 11f, 150f, soft); p.text(Fmt.date(sn.today), 186f, low - 14, 11f, 150f, soft, false, al = TextAlign.End, own = true) }
