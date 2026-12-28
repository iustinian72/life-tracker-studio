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
@Composable private fun Gauge(i: ImageVector, text: String, tip: String, c: Color, part: Float?, act: ImageVector? = null, f: () -> Unit) { val t = th; Tip(tip) { Row(Modifier.height((36 * t.tall).dp).then(if (t.soft) Modifier.pane(PILL) else Modifier.background(t.sunk, corner())).press(tip, shape = if (t.soft) PILL else corner(), f = f).drawBehind { if (part != null && part > 0) drawRect(c.copy(alpha = .3f), size = Size(size.width * part.coerceIn(0f, 1f), size.height)) }.padding(horizontal = 13.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) { Ico(i, c); Txt(text, ty.label, max = 1); if (act != null) Ico(act, t.dim, 15.dp) } } }

/** How today is going, on every page. Water and mood can be logged right here. */
@Composable fun Pulse(st: Store, desk: Desk, room: Float) { val t = th; val sn = st.snap ?: return; val a = st.data; val d = st.today; val l = st.day(d); val can = st.canLog(d); if (!can && !st.demo) return; var mood by remember { mutableStateOf(false) }
    val all = buildList<@Composable () -> Unit> {
        if (a.on(Cat.MOOD) && a.shows(S.MOOD)) add { Box { Gauge(Icons.Rounded.EmojiEmotions, l.mood?.let { "Mood ${Fmt.trim(it)}" } ?: "How are you?", if (l.mood == null) "Log your mood" else "Change your mood", t.cat(Cat.MOOD), l.mood?.let { (it / 10).toFloat() }) { mood = true }; if (mood) Pop({ mood = false }) { Txt("How is today, from 1 to 10?", ty.label, m = Modifier.padding(10.dp, 8.dp)); MoodPick(l.mood) { v -> st.setDay(d) { it.copy(mood = v) }; mood = false } } } }
        if (a.shows(S.WATER) && a.on(Cat.NUTR)) { val w = l.water ?: 0.0; val goal = a.goal(G.WATER, d) ?: 2500.0; add { Gauge(Icons.Rounded.WaterDrop, "${Fmt.n0(w)} ml", "Add a glass of ${a.cup} ml. Your goal is ${Fmt.n0(goal)}", t.cats[2], (w / goal).toFloat(), Icons.Rounded.Add) { if (can) st.setDay(d) { it.copy(water = min(10000.0, (it.water ?: 0.0) + a.cup)) } } } }
        val h = habitsOn(a, d); if (a.on(Cat.HABITS) && h.isNotEmpty()) { val n = h.count { it in l.habits }; add { Gauge(Icons.Rounded.CheckCircle, "$n of ${h.size}", "Habits done today", t.cat(Cat.HABITS), n.toFloat() / h.size) { desk.page = Page.HABITS } } }
        if (a.on(Cat.FIN) && (sn.money.totalBudget.ok || sn.money.walletSet)) add { Gauge(Icons.Rounded.Payments, lei(sn.money.safeToSpend), "Safe to spend today", t.cat(Cat.FIN), null) { desk.page = Page.MONEY; desk.money = MoneyTab.OVERVIEW } }
        val s = Streak.logged(sn.e); if (s >= 2) add { Gauge(Icons.Rounded.LocalFireDepartment, days(s), "Days logged in a row", t.accent, null) { desk.page = Page.AWARDS } } }
    val n = ((room - 880) / 145).toInt().coerceIn(0, all.size); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { all.take(n).forEach { it() } } }
object Streak { /** Logged days in a row. Today doesn't break it while it is still empty. */ fun logged(e: Engine): Int { var i = e.ti; if (i >= 0 && !e.logged[i]) i--; var n = 0; while (i >= 0 && e.logged[i]) { n++; i-- }; return n } }

/** Ten numbers from low to high. */
@Composable fun MoodPick(now: Double?, f: (Double) -> Unit) { val t = th; Row(Modifier.padding(8.dp, 4.dp, 8.dp, 8.dp), Arrangement.spacedBy(5.dp)) { for (i in 1..10) { val on = now?.roundToInt() == i; val c = lerp(t.cats[2], t.cat(Cat.MOOD), (i - 1) / 9f); Box(Modifier.size((34 * t.tall).dp).background(if (on) c else c.copy(alpha = .28f), CircleShape).press("Mood $i", shape = CircleShape) { f(i.toDouble()) }, Alignment.Center) { Txt("$i", ty.label, if (on) (if (contrast(c, Color.White) > 2.6f) Color.White else t.bg) else t.ink, max = 1) } } } }

/** The last seven days as rings. */
@Composable fun WeekRings(st: Store, desk: Desk, sn: Snap, on: Int? = null, pick: ((Int) -> Unit)? = null) { val t = th; val e = sn.e; val from = st.today - 6; val goal = sn.data.num("t_LIFE")
    Row(Modifier.then(if (t.soft) Modifier.pane() else Modifier.background(t.panel, corner()).border(1.dp, t.line, corner())).padding(14.dp, 9.dp), Arrangement.spacedBy(10.dp)) { for (d in from..from + 6) { val i = d - e.first; val v = if (i in 0 until e.n) e[S.LIFE][i] else Double.NaN; val now = d == (on ?: st.today); val c = if (v.ok) t.levels[Level.score(v, goal)] else t.dim
        Column(Modifier.press("${Fmt.WDL[Fmt.wd(d) - 1]}${if (v.ok) ", ${Fmt.n0(v)}" else ""}", d <= st.today) { if (pick != null) pick(d) else { desk.page = Page.TIMELINE; desk.sideOpen = true; desk.goTo(d) } }.padding(3.dp, 2.dp), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) { Txt(Fmt.WD[Fmt.wd(d) - 1], ty.small, if (now) t.ink else t.dim, max = 1)
            Box(Modifier.size((42 * t.tall).dp), Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val w = 4.5f * density; val o = Offset(w / 2 + 1, w / 2 + 1); val b = Size(size.width - w - 2, size.height - w - 2); if (now) drawCircle(t.accent.copy(alpha = .18f)); drawArc(t.ink.copy(alpha = if (d > st.today) .07f else .13f), 0f, 360f, false, o, b, style = Stroke(w)); if (v.ok) drawArc(c, -90f, 360 * (v / 100).toFloat(), false, o, b, style = Stroke(w, cap = StrokeCap.Round)) }; Txt(if (v.ok) Fmt.n0(v) else if (d > st.today) "" else "–", ty.label, max = 1) } } } } }

/** What is left to round off the day: the goals that are closest, and habits not ticked yet. */
class Left(val icon: ImageVector, val text: String, val cat: Cat, val part: Float, val go: (Store, Desk) -> Unit)
fun left(a: AppData, sn: Snap, today: Int): List<Left> { val l = a.days[today] ?: DayLog(); val out = ArrayList<Left>(); fun up(s: S, g: String, i: ImageVector, v: Double?, say: (Double) -> String) { val goal = a.goal(g, today) ?: return; if (a.shows(s) && (s.cat == null || a.on(s.cat!!)) && goal > 0 && (v ?: 0.0) < goal) out += Left(i, say(goal - (v ?: 0.0)), s.cat ?: Cat.HEALTH, ((v ?: 0.0) / goal).toFloat()) { _, d -> d.page = Page.TIMELINE; d.edit(today, s) } }
    up(S.WATER, G.WATER, Icons.Rounded.WaterDrop, l.water) { "${Fmt.n0(it)} ml of water" }; up(S.STEPS, G.STEPS, Icons.Rounded.DirectionsWalk, l.steps) { "${Fmt.n0(it)} steps" }; up(S.PROTEIN, G.PROTEIN, Icons.Rounded.Egg, l.protein) { "${Fmt.n0(it)} g of protein" }
    val h = habitsOn(a, today); val n = h.count { it !in l.habits }; if (a.on(Cat.HABITS) && n > 0) out += Left(Icons.Rounded.CheckCircle, if (n == 1) a.habitName(h.first { it !in l.habits }, today) else "$n habits", Cat.HABITS, 1f - n.toFloat() / h.size) { _, d -> d.page = Page.HABITS }
    if (a.on(Cat.MOOD) && a.shows(S.MOOD) && l.mood == null) out += Left(Icons.Rounded.EmojiEmotions, "Your mood", Cat.MOOD, 0f) { _, d -> d.page = Page.TIMELINE; d.edit(today, S.MOOD) }
    return out.sortedByDescending { it.part } }
@Composable fun RoundOff(st: Store, desk: Desk, sn: Snap, m: Modifier) { val t = th; val l = remember(sn) { left(sn.data, sn, st.today) }; if (!st.canLog(st.today)) return
    Row(m.then(if (t.soft) Modifier.pane() else Modifier.background(t.panel, corner()).border(1.dp, t.line, corner())).padding(18.dp, 12.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Column { Txt(if (l.isEmpty()) "All done for today" else "Still to go", ty.title, max = 1); Txt(if (l.isEmpty()) "Every goal is met" else "to round off today", ty.small, t.dim, max = 1) }
        l.take(4).forEach { x -> val c = t.cat(x.cat); Row(Modifier.weight(1f, false).background(c.copy(alpha = .14f), PILL).press("Log ${x.text}", shape = PILL) { x.go(st, desk) }.padding(6.dp, 6.dp, 14.dp, 6.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { Box(Modifier.size((32 * t.tall).dp), Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val w = 3.5f * density; val o = Offset(w / 2, w / 2); val b = Size(size.width - w, size.height - w); drawArc(t.ink.copy(alpha = .12f), 0f, 360f, false, o, b, style = Stroke(w)); if (x.part > 0) drawArc(c, -90f, 360 * x.part.coerceIn(0f, 1f), false, o, b, style = Stroke(w, cap = StrokeCap.Round)) }; Ico(x.icon, c, 16.dp) }; Txt(x.text, ty.label, max = 1) } } } }
