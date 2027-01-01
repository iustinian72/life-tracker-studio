package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/** The first three days, as on the phone. After that Today has something to show. */
fun young(st: Store, sn: Snap) = !st.demo && st.canLog(st.today) && sn.e.daysLogged - (if (sn.e.logged[sn.e.ti]) 1 else 0) < 3 && sn.campaign() == null

/** Home for somebody new: the same window, one question with one way to answer it, and what will stand here once there are a few days. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun FirstToday(st: Store, desk: Desk, sn: Snap) { val t = th; val a = sn.data; val shelf = st.shelf ?: return; val x = remember(sn, st.demo) { Cockpit(st, desk, sn, shelf) }; val s = rememberScrollState(); val done = sn.e.logged[sn.e.ti]; val n = sn.e.daysLogged
    BoxWithConstraints(Modifier.fillMaxSize()) { val wide = maxWidth.value / t.tall >= 1000; val glass = (maxHeight.value * .6f).coerceIn(300f * t.tall, 700f * t.tall); val rest = (maxHeight.value - glass - 42).coerceIn(206f * t.tall, 330f * t.tall); Column(Modifier.fillMaxSize().verticalScroll(s).padding(start = 14.dp, end = 16.dp, top = 6.dp, bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(glass.dp)) { val w = maxWidth; val h = maxHeight; val luna = remember(st.today) { lunaAt(System.currentTimeMillis()) }
                Canvas(Modifier.fillMaxSize().drawWithCache { val q = (2 * density).roundToInt().coerceAtLeast(1); val c = ceil(size.width / q).toInt(); val b = ceil(size.height / q).toInt(); val view = skyView(c, b, listOf(.738f), listOf(Rect(0f, 0f, c * (if (wide) .5f else .62f), b.toFloat()))); onDrawBehind { drawImage(view, dstSize = IntSize(c * q, b * q), filterQuality = FilterQuality.None) } }) { val q = dot; clipRect(3 * q, 0f, size.width - 3 * q, size.height - 3 * q) { val r = size.width * .42f; horizon(Offset(size.width * .78f, size.height * .74f + r), r); moonTonight(Offset(size.width * .90f, size.height * .26f), size.height * .10f, luna) } }
                TurnShip(shipLook(sn), Modifier.align(Alignment.CenterStart).offset(x = w * (if (wide) .52f else .62f)).size(h * .62f, h * .84f), lean = .30f)
                Column(Modifier.align(Alignment.CenterStart).padding(start = 40.dp).width(w * (if (wide) .46f else .56f)), Arrangement.spacedBy(10.dp)) { Txt(if (a.name.isBlank()) "Hello" else "Hi, ${a.name}", ty.title, Hue.QUIET); Txt(if (!done) "How was your day?" else if (n == 1) "Your first day is in" else "Today is in", huge(1.5f), Hue.TEXT); Txt(if (!done) "A few clicks, less than a minute. Every day you log moves your ship." else if (n == 1) "Come back tomorrow. After three days there is something to see here." else "See you tomorrow. You can still change it.", c = Hue.TEXT); Spacer(Modifier.height(6.dp))
                    Row(Modifier.width((250 * t.tall).dp).height((52 * t.tall).dp).background(if (done) t.sunk else t.accent, PILL).keepFree().press(if (done) "Open today" else "Log today", shape = PILL) { desk.log() }, Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { SignArt(if (done) Sign.LOG else Sign.ADD, if (done) t.ink else t.onAccent, 15.dp); Txt(if (done) "Open today" else "Log today", ty.title, if (done) t.ink else t.onAccent, max = 1) }
                    Spacer(Modifier.height(10.dp)); Txt("This is your ship. Make it yours.", ty.label, Hue.TEXT); PaintRows(st, Hue.TEXT, Hue.QUIET, h > 430.dp) } }
            @Composable fun year(m: Modifier) = Plate("The year ${st.today.date().year}", m) { Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { YearWheel(x, Modifier.fillMaxHeight().aspectRatio(1f)); Txt("Each day you log lights one ray. In December this wheel is your year.", ty.body, m = Modifier.weight(1f)) } }
            @Composable fun money(m: Modifier) { val all = a.budget(EVERYTHING, st.today)?.takeIf { it > 0 }; val spent = sn.money.now.spent; Plate("Money", m, arrow = true, side = if (all == null) "Set a budget" else "Money", tone = if (all == null) t.ink else t.dim, go = { desk.page = Page.MONEY; desk.money = MoneyTab.OVERVIEW }) { if (all == null) { Txt("How much can you spend this month?", ty.head); Txt("Say it once, and you see every day how much is left.", c = t.dim) } else { Txt(if (all >= spent) "${lei(all - spent)} left this month" else "${lei(spent - all)} over the budget", huge(1f)); Blocks(spent / all, t.cat(Cat.FIN), Modifier.fillMaxWidth(), mark = sn.money.dom.toFloat() / sn.money.dim); Txt("${lei(spent)} of ${lei(all)} spent. The mark is today.", ty.small, t.dim) } } }
            @Composable fun phone(m: Modifier) = Plate("Your phone", m, "Connect", t.ink, true, "Connect my phone", go = { desk.settings = SetTab.PHONE; desk.page = Page.SETTINGS }) { Txt("Log on the go", ty.head); Txt("Write down your days on the phone, and look at them here.", c = t.dim) }
            val cards = ArrayList<@Composable (Modifier) -> Unit>(); cards.add { m -> year(m) }; if (a.on(Cat.FIN)) cards.add { m -> money(m) }; if (!st.linked) cards.add { m -> phone(m) }; cards.chunked(if (wide) 3 else 1).forEach { r -> Row(Modifier.fillMaxWidth().height(rest.dp), Arrangement.spacedBy(12.dp)) { r.forEach { it(Modifier.weight(1f).fillMaxHeight()) } } } }
        VerticalScrollbar(rememberScrollbarAdapter(s), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar()) } }

/** One amount for the whole month, and a line for what was bought. */
@Composable fun MoneyFirst(st: Store, desk: Desk, sn: Snap, m: Modifier) { val t = th; val mo = sn.money; val all = sn.data.budget(EVERYTHING, st.today); Column(m.pane().padding(20.dp), Arrangement.spacedBy(8.dp)) { Txt("Money", ty.head); if (all != null && all > 0) { val left = all - mo.now.spent; Txt(if (left >= 0) "${lei(left)} left this month" else "${lei(-left)} over the budget", ty.title, if (left < 0) tone(1) else t.ink) } else Txt(if (mo.now.spent > 0) "${lei(mo.now.spent)} spent this month" else "Nothing spent this month yet", c = t.dim)
    BudgetLine(st, true) } }
/** How much may go this month, in one field. */
@Composable fun BudgetLine(st: Store, large: Boolean = false) { val t = th; val now = st.data.budget(EVERYTHING, st.today); val from = st.today.date().withDayOfMonth(1).toEpochDay().toInt(); val field: @Composable (Modifier) -> Unit = { m -> Entry(now?.let { Fmt.trim(it).replace(",", "") } ?: "", "Type an amount", m, { x -> if (x.isBlank() || (Parse.number(x) ?: -1.0) >= 0) null else "A number that makes sense here" }, st = ty.title, name = "Budget for the month") { x -> val v = Parse.number(x)?.takeIf { it > 0 }; st.edit { a -> a.copy(budgets = a.budgets + (EVERYTHING to ((a.budgets[EVERYTHING] ?: emptyList()).filter { it.date != from } + Change(from, v)).sortedBy { it.date })) } } }
    if (large) Column(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.spacedBy(6.dp)) { Txt("How much can you spend this month?", ty.label); field(Modifier.fillMaxWidth()) } else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt("Budget for the month", ty.label, m = Modifier.weight(1f)); field(Modifier.width((170 * t.tall).dp)) } }
