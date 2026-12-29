package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*

/** Every way to start over, from small to everything. Each says what goes and what stays, and asks once more. */
@Composable fun ResetPage(st: Store, desk: Desk) { val t = th; val s = rememberScrollState(); val a = st.data; var ask by remember { mutableStateOf("") }; var word by remember { mutableStateOf("") }; var said by remember { mutableStateOf("") }; val key = "RESET"
    @Composable fun one(id: String, name: String, text: String, i: ImageVector, on: Boolean = true, go: () -> Unit) = Row(Modifier.fillMaxWidth().ledge().lit().pane().padding(20.dp, 16.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) { Box(Modifier.size(46.dp).background(t.sunk, PILL), Alignment.Center) { Ico(i, t.ink, 23.dp) }; Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { Txt(name, ty.title); Txt(if (said == id) "Done." else text, ty.small, if (said == id) t.words(tone(5)) else t.dim) }
        if (ask == id) { MainBtn("Yes, reset", Icons.Rounded.RestartAlt) { ask = ""; said = id; go() }; TextBtn("Keep it") { ask = "" } } else Row(Modifier.alpha2(on)) { TextBtn("Reset", Icons.Rounded.RestartAlt) { if (on) { ask = id; said = "" } } } }
    Box(Modifier.fillMaxSize()) { Column(Modifier.fillMaxSize().verticalScroll(s).padding(start = 20.dp, end = 26.dp, bottom = 24.dp).widthIn(max = 980.dp), Arrangement.spacedBy(14.dp)) {
            if (st.demo) Row(Modifier.fillMaxWidth().background(t.accent.copy(alpha = .16f), corner()).padding(18.dp, 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt("You are looking at sample data. What you reset here only changes the sample, except for the last one.", m = Modifier.weight(1f)); TextBtn("Close sample data") { st.showSample(false) } }
            one("view", "Pages and timeline", "Tracks, panels and the mouse wheel as at the start. Layouts you saved stay", Icons.Rounded.ViewTimeline) { desk.asNew() }
            one("look", "Look, effects and sound", "The first theme and the usual effects. Themes you made stay in the list", Icons.Rounded.Palette) { st.resetLook() }
            one("goals", "Goals and scoring", "The usual goals and weights. Your days stay, but old scores change", Icons.Rounded.Flag) { st.resetGoals() }
            if (a.featsOn || a.feats.isNotEmpty()) one("feats", "Achievements", "${a.feats.size} earned. What you logged still counts, so many come back over the next weeks" + if (st.linked) ". Your phone follows" else "", Icons.Rounded.EmojiEvents, a.feats.isNotEmpty()) { st.resetFeats() }
            one("data", "Your days and money", "${days(a.days.size)} and ${many(a.txs.size, "purchase")}. Settings and themes stay" + if (st.linked) ". Your phone is disconnected first and keeps its data" else "", Icons.Rounded.DeleteSweep, a.days.isNotEmpty() || a.txs.isNotEmpty()) { st.reset() }
            Column(Modifier.fillMaxWidth().ledge().background(tone(1).copy(alpha = .12f), corner()).border(1.5.dp, tone(1).copy(alpha = .6f), corner()).padding(20.dp, 18.dp), Arrangement.spacedBy(12.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).background(tone(1), PILL), Alignment.Center) { Ico(Icons.Rounded.RestartAlt, Color.White, 25.dp) }; Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { Txt("Everything, as if just installed", ty.title); Txt("Days, money, goals, plans, themes, settings and PC time go. Then the app greets you like on the first day." + if (st.linked) " Your phone is disconnected first and keeps its data." else "", ty.small, t.dim) }; if (ask != "all") MainBtn("Reset everything", Icons.Rounded.RestartAlt) { ask = "all"; word = ""; said = "" } }
                if (ask == "all") Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Field(word, "Type $key", Modifier.width(170.dp), focus = true, done = { if (word.trim() == key) { ask = ""; st.factory() } }) { word = it.uppercase() }; MainBtn("Reset everything now", on = word.trim() == key) { if (word.trim() == key) { ask = ""; st.factory() } }; TextBtn("Keep it") { ask = "" } } }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.Shield, t.dim, 20.dp); Txt("A backup is made before anything of yours is cleared. You find it under Data, Backups, and can put it back.", ty.small, t.dim, Modifier.weight(1f)); TextBtn("Open backups") { desk.settings = SetTab.DATA } } }
        VerticalScrollbar(rememberScrollbarAdapter(s), Modifier.align(Alignment.CenterEnd).fillMaxHeight(), style = bar()) } }
private fun Modifier.alpha2(on: Boolean) = if (on) this else graphicsLayer { alpha = .4f }
