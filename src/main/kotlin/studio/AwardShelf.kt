package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/*
 * The awards as shelves: the newest medal large on the left, and on the right the collection, one board for each group, and what is nearly yours.
 */

/** The wood the medals stand on. */
@Composable fun Plank(m: Modifier = Modifier) { val wood = lerp(Hue.COATS[1], Hue.DEEP, .56f); Canvas(m.fillMaxWidth().height(12.dp)) { drawRect(wood, size = Size(size.width, size.height * .68f)); drawRect(lerp(wood, Hue.DEEP, .45f), Offset(0f, size.height * .68f), Size(size.width, size.height * .32f)) } }

/** The newest medal, large, with what it is for and when it came. */
@Composable fun NewestCard(st: Store, desk: Desk, f: Feat, all: List<Feat>, m: Modifier, /** In a small window it lies flat. */ flat: Boolean = false) { val t = th; val got = st.data.feats; val d = got.getValue(f.id); val g = all.filter { shelfOf(it) == shelfOf(f) }; val c = Color(f.rarity.color).let { lerp(it, Hue.TEXT, .15f) }
    @Composable fun line(a: String, v: String) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Txt(a, ty.small, t.dim, max = 1); Box(Modifier.weight(1f), Alignment.TopEnd) { Txt(v, ty.label, max = 2) } }
    @Composable fun words(a: TextAlign) { Txt(f.rarity.label, ty.label, c, max = 1); androidx.compose.material3.Text(Speech.say(f.name), color = Hue.TEXT, style = huge(.95f).copy(textAlign = a), maxLines = 2); androidx.compose.material3.Text(Speech.say(f.joke.ifBlank { f.how }), color = Hue.TEXT, style = ty.label.copy(textAlign = a), maxLines = 3) }
    Column(m.ledge().tile(t.panel, t.line).padding(6.dp)) { val ground = Modifier.fillMaxWidth().clipToBounds().nightGround().press("About ${f.name}", shape = RectangleShape) { desk.feat = f }; val day = "Newest, ${if (d == st.today) Speech.say("today") else Fmt.dm(d)}"
        if (flat) Row(ground.padding(22.dp, 18.dp), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) { Badge(f, true, 132.dp); Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) { Txt(day, ty.small, Hue.QUIET, max = 1); words(TextAlign.Start) } }
        else Box(ground.weight(1f).heightIn(min = 260.dp)) { Txt(day, ty.small, Hue.QUIET, Modifier.padding(16.dp, 12.dp), 1); Column(Modifier.fillMaxSize().padding(18.dp, 44.dp, 18.dp, 18.dp), Arrangement.spacedBy(10.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { Badge(f, true, 210.dp); words(TextAlign.Center) } }
        Column(Modifier.padding(12.dp, 12.dp), Arrangement.spacedBy(8.dp)) { line("You earned it on", "${Fmt.dm(d)} ${d.date().year}"); line("What for", f.how); line("Shelf", "${Speech.say(shelfOf(f))}, ${g.count { it.id in got }} of ${g.size}"); TextBtn("Show that day", Icons.Rounded.CalendarMonth, Modifier.fillMaxWidth()) { desk.page = Page.TIMELINE; desk.sideOpen = true; desk.goTo(d) } } } }

/** How many of each kind there are. A click shows only those. */
@Composable fun CollectionCard(all: List<Feat>, got: Map<String, Int>, rare: Rarity?, m: Modifier, pick: (Rarity) -> Unit) { val t = th; val n0 = all.count { it.id in got }; Plate("Your collection", m, "${Fmt.pct(n0.toDouble() / max(1, all.size))} of everything", t.ink) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp)) { Rarity.entries.forEach { r -> val n = all.count { it.rarity == r }; val g = all.count { it.rarity == r && it.id in got }; val c = t.words(r.tint(t)); Row(Modifier.weight(1f).then(if (rare == r) Modifier.background(t.sunk, PILL) else Modifier).press("Only ${r.label.lowercase()}", shape = PILL) { pick(r) }.padding(6.dp, 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { PixelCanvas(Modifier.size(38.dp), 19, true) { drawPath(badge(r, size), c) }; Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { Txt(r.label, ty.label, c, max = 1); Txt("$g of $n", ty.small, max = 1); Blocks(g.toDouble() / max(1, n), c, Modifier.fillMaxWidth(), height = 8.dp, wide = 6.dp) } } } } } }

/** One group: its medals on a board, those you have first. [more] opens all of them with their words. */
@Composable fun ShelfCard(desk: Desk, g: String, about: String, l: List<Feat>, got: Map<String, Int>, open: Boolean, m: Modifier, more: () -> Unit) { val t = th; val on = l.count { it.id in got }; Row(m.ledge().tile(t.panel, t.line).padding(20.dp, 12.dp), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) { Column(Modifier.width((206 * t.tall).dp), Arrangement.spacedBy(3.dp)) { Txt(g, ty.head, max = 1); Txt(about, ty.small, t.dim, max = 2); Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { if (on == l.size) Good("$on of ${l.size}", st = ty.label) else Txt("$on of ${l.size}", ty.label, max = 1); Box(Modifier.press(if (open) "Show fewer" else "Show all ${l.size}", shape = PILL, f = more).padding(8.dp, 4.dp)) { Txt(if (open) "Show fewer" else "Show all", ty.small, t.words(t.accent), max = 1) } } }
    BoxWithConstraints(Modifier.weight(1f)) { val n = ((maxWidth.value) / 74f).toInt().coerceAtLeast(3); Column { Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) { val show = l.take(n); show.forEach { f -> val has = f.id in got; Tip(if (has || !f.hidden) "${Speech.say(f.name)}. ${Speech.say(f.how)}" else Speech.say("A secret until you earn it.")) { Box(Modifier.press("About ${if (has || !f.hidden) f.name else "a secret"}", shape = PILL) { desk.feat = f }.padding(2.dp)) { Badge(f, has, 62.dp) } } }; repeat(n - show.size) { Spacer(Modifier.size(66.dp)) } }; Plank() } } } }

/** The three that are closest. */
@Composable fun NearlyCard(desk: Desk, close: List<Pair<Feat, Int>>, m: Modifier) { val t = th; Plate("Nearly yours", m, if (close.isEmpty()) "" else "the closest three") { if (close.isEmpty()) Txt("What you are closest to shows up here.", ty.small, t.dim); Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { close.take(3).forEach { (f, n) -> val c = t.words(f.rarity.tint(t)); Column(Modifier.weight(1f).background(t.sunk, corner()).press("About ${f.name}") { desk.feat = f }.padding(14.dp, 11.dp), Arrangement.spacedBy(9.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Badge(f, false, 46.dp); Column(Modifier.weight(1f)) { Txt(f.name, ty.label, max = 1); Txt(f.how, ty.small, t.dim, max = 2) } }; Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Blocks(n.toDouble() / f.need, c, Modifier.weight(1f), empty = t.line); Txt("${Fmt.n0(min(n, f.need).toDouble())}/${Fmt.n0(f.need.toDouble())}", ty.label, max = 1, raw = true) } } } } } }
