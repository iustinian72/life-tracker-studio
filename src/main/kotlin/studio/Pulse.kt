package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** A pill of the top bar that fills up as the day goes. */
@Composable private fun Gauge(i: ImageVector, text: String, tip: String, c: Color, part: Float?, act: ImageVector? = null, f: () -> Unit) { val t = th; Tip(tip) { Row(Modifier.height((30 * t.tall).dp).background(t.sunk, PILL).press(tip, shape = PILL, f = f).drawBehind { if (part != null && part > 0) drawRect(c.copy(alpha = .3f), size = Size(size.width * part.coerceIn(0f, 1f), size.height)) }.padding(horizontal = 11.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) { Ico(i, c); Txt(text, ty.label, max = 1); if (act != null) Ico(act, t.dim, 15.dp) } } }

/** How today is going, on every page. A click opens the log at that value. */
@Composable fun Pulse(st: Store, desk: Desk, room: Float) { val t = th; val sn = st.snap ?: return; val a = st.data; val d = st.today; val l = st.day(d); val can = st.canLog(d); if (!can && !st.demo) return
    val all = buildList<@Composable () -> Unit> {
        if (a.on(Cat.MOOD) && a.shows(S.MOOD)) add { Gauge(Icons.Rounded.EmojiEmotions, l.mood?.let { "Mood ${Fmt.trim(it)}" } ?: "How are you?", if (l.mood == null) "Log your mood" else "Change your mood", t.cat(Cat.MOOD), l.mood?.let { (it / 10).toFloat() }) { desk.logTo(Cat.MOOD.name) } }
        if (a.shows(S.WATER) && a.on(Cat.NUTR)) { val w = l.water ?: 0.0; val goal = a.goal(G.WATER, d) ?: 2500.0; add { Gauge(Icons.Rounded.WaterDrop, "${Fmt.n0(w)} ml", "Add a glass of ${a.cup} ml. Your goal is ${Fmt.n0(goal)}", t.cats[2], (w / goal).toFloat(), null) { desk.logTo(Cat.NUTR.name) } } }
        val h = a.habitsDue(d, l); if (a.on(Cat.HABITS) && h.isNotEmpty()) { val n = h.count { it in l.habits }; add { Gauge(Icons.Rounded.CheckCircle, "$n of ${h.size}", "Habits done today", t.cat(Cat.HABITS), n.toFloat() / h.size) { desk.page = Page.HABITS } } }
        if (a.on(Cat.FIN) && (sn.money.totalBudget.ok || sn.money.walletSet)) add { Gauge(Icons.Rounded.Payments, lei(sn.money.safeToSpend), "Safe to spend today", t.cat(Cat.FIN), null) { desk.page = Page.MONEY; desk.money = MoneyTab.OVERVIEW } }
        val s = Streak.logged(sn.e); if (s >= 2) add { Gauge(Icons.Rounded.LocalFireDepartment, days(s), "Days logged in a row", t.accent, null) { desk.page = Page.AWARDS } } }
    val n = ((room - 960) / 135).toInt().coerceIn(0, all.size); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { all.take(n).forEach { it() } } }
object Streak { /** Logged days in a row. Today doesn't break it while it is still empty. */ fun logged(e: Engine): Int { var i = e.ti; if (i >= 0 && !e.logged[i]) i--; var n = 0; while (i >= 0 && e.logged[i]) { n++; i-- }; return n } }

/** Ten numbers from low to high. */
@Composable fun MoodPick(now: Double?, f: (Double) -> Unit) { val t = th; Row(Modifier.padding(8.dp, 4.dp, 8.dp, 8.dp), Arrangement.spacedBy(5.dp)) { for (i in 1..10) { val on = now?.roundToInt() == i; val c = lerp(t.cats[2], t.cat(Cat.MOOD), (i - 1) / 9f); Box(Modifier.size((34 * t.tall).dp).background(if (on) c else c.copy(alpha = .28f), CircleShape).press("Mood $i", shape = CircleShape) { f(i.toDouble()) }, Alignment.Center) { Txt("$i", ty.label, if (on) (if (contrast(c, Color.White) > 2.6f) Color.White else t.bg) else t.ink, max = 1) } } } }

/** What is left to round off the day: the goals that are closest, and habits not ticked yet. */
class Left(val icon: ImageVector, val text: String, val cat: Cat, val part: Float, val go: (Store, Desk) -> Unit)
fun left(a: AppData, sn: Snap, today: Int): List<Left> { val l = a.days[today] ?: DayLog(); val out = ArrayList<Left>(); fun up(s: S, g: String, i: ImageVector, v: Double?, say: (Double) -> String) { val goal = a.goal(g, today) ?: return; if (a.shows(s) && (s.cat == null || a.on(s.cat!!)) && goal > 0 && (v ?: 0.0) < goal) out += Left(i, say(goal - (v ?: 0.0)), s.cat ?: Cat.HEALTH, ((v ?: 0.0) / goal).toFloat()) { _, d -> d.page = Page.TIMELINE; d.edit(today, s) } }
    up(S.WATER, G.WATER, Icons.Rounded.WaterDrop, l.water) { "${Fmt.n0(it)} ml of water" }; up(S.STEPS, G.STEPS, Icons.Rounded.DirectionsWalk, l.steps) { "${Fmt.n0(it)} steps" }; up(S.PROTEIN, G.PROTEIN, Icons.Rounded.Egg, l.protein) { "${Fmt.n0(it)} g of protein" }
    val h = a.habitsDue(today, l); val n = h.count { it !in l.habits }; if (a.on(Cat.HABITS) && n > 0) out += Left(Icons.Rounded.CheckCircle, if (n == 1) a.habitName(h.first { it !in l.habits }, today) else "$n habits", Cat.HABITS, 1f - n.toFloat() / h.size) { _, d -> d.page = Page.HABITS }
    if (a.on(Cat.MOOD) && a.shows(S.MOOD) && l.mood == null) out += Left(Icons.Rounded.EmojiEmotions, "Your mood", Cat.MOOD, 0f) { _, d -> d.page = Page.TIMELINE; d.edit(today, S.MOOD) }
    return out.sortedByDescending { it.part } }
