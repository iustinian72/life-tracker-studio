package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*

/** The first three days, as on the phone. After that Today has something to show. */
fun young(st: Store, sn: Snap) = !st.demo && st.canLog(st.today) && sn.e.daysLogged - (if (sn.e.logged[sn.e.ti]) 1 else 0) < 3 && sn.campaign() == null
private val FACES = listOf(Icons.Rounded.SentimentVeryDissatisfied, Icons.Rounded.SentimentDissatisfied, Icons.Rounded.SentimentNeutral, Icons.Rounded.SentimentSatisfied, Icons.Rounded.SentimentVerySatisfied)

/** Today for somebody new: one question with its answers to click, the money, and the phone. */
@Composable fun FirstToday(st: Store, desk: Desk, sn: Snap) { val t = th; val a = sn.data; val wide = LocalRoom.current >= 900
    Box(Modifier.fillMaxSize(), Alignment.TopCenter) { Column(Modifier.fillMaxHeight().widthIn(max = (940 * t.tall).dp).verticalScroll(rememberScrollState()).padding(24.dp, 18.dp), Arrangement.spacedBy(12.dp)) {
        val done = sn.e.logged[sn.e.ti]; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(28.dp), Alignment.CenterVertically) { TurnShip(remember(sn) { shipOf(sn) }, Modifier.width((if (wide) 260 else 170).dp).height(340.dp), lean = -.30f); Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) { Txt(if (a.name.isBlank()) "Hello" else "Hi, ${a.name}", ty.title, t.dim); Txt(if (!done) "How was your day?" else if (sn.e.daysLogged == 1) "Your first day is in" else "Today is in", ty.big.copy(fontSize = ty.big.fontSize * 1.6f, lineHeight = ty.big.lineHeight * 1.5f)); Txt(if (!done) "A few clicks, less than a minute. Every day you log moves your ship." else if (sn.e.daysLogged == 1) "Come back tomorrow. After three days there is something to see here." else "See you tomorrow. You can still change it.", c = t.dim); Spacer(Modifier.height(4.dp)); BigBtn(if (done) "Open today" else "Log today", if (done) Icons.Rounded.Edit else Icons.Rounded.Add, !done, Modifier.width((280 * t.tall).dp)) { desk.log() } } }
        val money: @Composable (Modifier) -> Unit = { m -> if (a.on(Cat.FIN)) MoneyFirst(st, desk, sn, m) }; val phone: @Composable (Modifier) -> Unit = { m -> if (!st.linked) Column(m.pane().padding(20.dp), Arrangement.spacedBy(8.dp)) { Txt("Your phone", ty.head); Txt("Write down your days on the go, and look at them here.", c = t.dim); Spacer(Modifier.height(4.dp)); BigBtn("Connect my phone", Icons.Rounded.Smartphone, false, Modifier.fillMaxWidth()) { desk.settings = SetTab.PHONE; desk.page = Page.SETTINGS } } }
        if (wide) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) { if (a.on(Cat.FIN)) money(Modifier.weight(1f).fillMaxHeight()); if (!st.linked) phone(Modifier.weight(1f).fillMaxHeight()) } else { money(Modifier.fillMaxWidth()); phone(Modifier.fillMaxWidth()) } } } }

/** One amount for the whole month, and a line for what was bought. */
@Composable fun MoneyFirst(st: Store, desk: Desk, sn: Snap, m: Modifier) { val t = th; val mo = sn.money; val all = sn.data.budget(EVERYTHING, st.today); Column(m.pane().padding(20.dp), Arrangement.spacedBy(8.dp)) { Txt("Money", ty.head); if (all != null && all > 0) { val left = all - mo.now.spent; Txt(if (left >= 0) "${lei(left)} left this month" else "${lei(-left)} over the budget", ty.title, if (left < 0) tone(1) else t.ink) } else Txt(if (mo.now.spent > 0) "${lei(mo.now.spent)} spent this month" else "Nothing spent this month yet", c = t.dim)
    BudgetLine(st, true) } }
/** How much may go this month, in one field. */
@Composable fun BudgetLine(st: Store, large: Boolean = false) { val t = th; val now = st.data.budget(EVERYTHING, st.today); val from = st.today.date().withDayOfMonth(1).toEpochDay().toInt(); val field: @Composable (Modifier) -> Unit = { m -> Entry(now?.let { Fmt.trim(it).replace(",", "") } ?: "", "Type an amount", m, { x -> if (x.isBlank() || (Parse.number(x) ?: -1.0) >= 0) null else "A number that makes sense here" }, st = ty.title, name = "Budget for the month") { x -> val v = Parse.number(x)?.takeIf { it > 0 }; st.edit { a -> a.copy(budgets = a.budgets + (EVERYTHING to ((a.budgets[EVERYTHING] ?: emptyList()).filter { it.date != from } + Change(from, v)).sortedBy { it.date })) } } }
    if (large) Column(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.spacedBy(6.dp)) { Txt("How much can you spend this month?", ty.label); field(Modifier.fillMaxWidth()) } else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt("Budget for the month", ty.label, m = Modifier.weight(1f)); field(Modifier.width((170 * t.tall).dp)) } }
