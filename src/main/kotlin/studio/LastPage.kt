package com.lifetracker.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*

/** Two kinds of questions: what goes together, and when something was the last time. */
@Composable fun Questions(st: Store, desk: Desk, shelf: Shelf, r: IntRange) = Column(Modifier.fillMaxSize(), Arrangement.spacedBy(14.dp)) { Tabs(listOf(false, true), desk.askLast, { if (it) "When did I last\u2026?" else "What goes together?" }) { desk.askLast = it }; Box(Modifier.weight(1f).fillMaxWidth()) { if (desk.askLast) LastPage(st, desk) else AskPage(st, desk, shelf, r) } }

/** Every sport, habit, purchase and tag with its last day. What is late compared to its own rhythm comes first. A click opens that day. */
@Composable private fun LastPage(st: Store, desk: Desk) { val t = th; var find by remember { mutableStateOf("") }; val all = remember(st.shown, st.today) { lasts(st.shown, st.today) }; val q = find.trim().removePrefix("#"); val l = if (q.isEmpty()) all else all.filter { it.label.contains(q, true) || Speech.say(it.label).contains(q, true) }
    if (all.isEmpty()) { Txt("Log a workout, a habit or a purchase, and this page knows when it was.", c = t.dim); return }
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp)) { Entry(find, "Gym, haircut, #friends\u2026", Modifier.width(320.dp), { null }, name = "Search") { find = it }; if (l.isEmpty()) Txt("Nothing by that name yet.", c = t.dim)
        LazyVerticalGrid(GridCells.Adaptive((300 * t.tall).dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { items(l, key = { it.key }) { x -> Row(Modifier.fillMaxWidth().lit().pane().press("Go to that day") { desk.page = Page.TIMELINE; desk.goTo(x.day) }.padding(14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Box(Modifier.size(6.dp, 46.dp).background(t.cat(x.cat), PILL)); Column(Modifier.weight(1f)) { Txt(x.label, ty.title, max = 1, raw = x.raw); Txt(x.whenText, max = 1); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { if (x.key.startsWith("buy:")) Txt("Purchase", ty.small, t.cat(x.cat)); if (x.usual != null) Txt(x.usualText, ty.small, t.dim, max = 1); if (x.late > 1.3) Txt("Longer than usual", ty.small, t.accent, max = 1) } } } } } } }
