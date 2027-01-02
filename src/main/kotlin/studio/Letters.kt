package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlin.math.*

/*
 * Letters to yourself. Writing has a sheet of its own on the page, never inside something that can be clicked: a card that is one big button
 * closes at the first space and at every click beside the field. What you started stays until it is sealed or thrown away.
 */

/** A letter that isn't sealed yet. It lives as long as the window, so a look at another page doesn't cost a word. */
class LetterDraft { var on by mutableStateOf(false); var text by mutableStateOf(""); /** The day it opens. null: in a year, whatever today is. */ var day by mutableStateOf<Int?>(null); fun clear() { on = false; text = ""; day = null } }

/** The page with all letters: writing on top, then those to read, then those still closed. */
@Composable fun LettersPage(st: Store, desk: Desk, m: Modifier) { val t = th; val all = remember(st.data.prefs) { st.data.letters() }; val (here, shut) = all.partition { it.opens <= st.today }; val p = desk.letter
    Column(m, Arrangement.spacedBy(12.dp)) { if (p.on) WriteCard(st, p) else Plate("Letters to yourself", Modifier.fillMaxWidth()) { Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) { Envelope(false, 66.dp); Txt("Write to the person you will be. The letter stays closed until the day you choose.", m = Modifier.weight(1f)); MainBtn(if (p.text.isBlank()) "Write a letter" else "Keep writing", Icons.Rounded.Edit) { p.on = true } } }
        if (here.isNotEmpty()) Plate("Yours to read", Modifier.fillMaxWidth()) { here.sortedWith(compareBy({ it.read }, { -it.opens })).forEachIndexed { i, x -> if (i > 0) Hair(); key(x.key) { ReadRow(st, x) } } }
        if (shut.isNotEmpty()) Plate("Still closed", Modifier.fillMaxWidth(), "Not even you can peek") { shut.sortedBy { it.opens }.forEachIndexed { i, x -> if (i > 0) Hair(); key(x.key) { ShutRow(st, x) } } } } }

/** Writing one: a large sheet, when it opens, and one button. */
@OptIn(ExperimentalLayoutApi::class) @Composable private fun WriteCard(st: Store, p: LetterDraft) { val t = th; val choices = remember(st.today) { Letter.choices(st.today) }; val day = p.day ?: choices.last().second; val ok = day > st.today; val full = p.text.isNotBlank()
    Plate("Write a letter", Modifier.fillMaxWidth(), extra = { TextBtn("Close") { p.on = false } }) {
        Field(p.text, "Dear me,", Modifier.fillMaxWidth().heightIn(min = (220 * t.tall).dp, max = (440 * t.tall).dp), focus = true, lines = true, pad = 16.dp) { p.text = it.take(Diary.LONG) }
        Txt("Opens on", ty.label, max = 1)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { choices.distinctBy { it.second }.forEach { (n, d) -> Chip(n, d == day) { p.day = d } }; DateBox(day, st.today, Modifier.width((210 * t.tall).dp), name = "Opens on") { if (it != null) p.day = it } }
        if (!ok) Txt("Choose a day after today", ty.small, tone(1), max = 1)
        Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { MainBtn("Seal it", Icons.Rounded.Mail, full && ok) { if (full && ok) { st.edit { it.send(st.today, day, p.text) }; Sound.of(Snd.OPEN); p.clear() } }; if (full) Sure("Throw it away", "Yes, throw it away") { p.clear() } } } }

/** Asks once more before something is gone. */
@Composable private fun Sure(s: String, yes: String, f: () -> Unit) { var ask by remember { mutableStateOf(false) }; if (!ask) TextBtn(s) { ask = true } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TextBtn(yes, Icons.Rounded.DeleteForever) { ask = false; f() }; TextBtn("Keep it") { ask = false } } }

/** A letter whose day has come. Opening it shows it, and it can be folded away and read again. */
@Composable private fun ReadRow(st: Store, x: Letter) { val t = th; var open by remember { mutableStateOf(false) }; Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(12.dp)) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Envelope(x.read); Column(Modifier.weight(1f)) { Txt("From ${Fmt.date(x.written)}", ty.label, max = 1); if (!x.read) Txt("You have a letter", ty.small, t.words(t.accent), max = 1) }
        val go = { if (!x.read) { st.edit { it.open(x) }; Sound.of(Snd.OPEN); open = true } else open = !open }; if (x.read) TextBtn(if (open) "Close" else "Read again", f = go) else MainBtn("Open the letter", Icons.Rounded.Drafts, f = go) }
    if (open && x.read) { Box(Modifier.fillMaxWidth().background(t.sunk, corner()).padding(20.dp, 16.dp)) { androidx.compose.foundation.text.selection.SelectionContainer { Txt(x.text, raw = true) } }; Sure("Throw this letter away", "Yes, throw it away") { st.edit { it.drop(x) } } } } }

/** A letter that waits. Its words stay hidden, the days until then don't. */
@Composable private fun ShutRow(st: Store, x: Letter) { val t = th; var ask by remember { mutableStateOf(false) }; Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Envelope(false); Column(Modifier.weight(1f)) { Txt("Sealed until ${Fmt.date(x.opens)}", ty.label, max = 1); Txt("Written by you on ${Fmt.date(x.written)}", ty.small, t.dim, max = 1) }; Txt(days(x.opens - st.today), ty.small, t.dim, max = 1); IconBtn(Icons.Rounded.Close, "Throw this letter away", size = 30.dp, tint = t.dim) { ask = !ask } }
    if (ask) { Txt("It is still closed. You would never find out what it says.", ty.small, t.dim); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TextBtn("Yes, throw it away", Icons.Rounded.DeleteForever) { ask = false; st.edit { it.drop(x) } }; TextBtn("Keep it") { ask = false } } } } }

/** The way in, next to the pages: what waits, and one click to the letters. */
@Composable fun LettersDoor(st: Store, desk: Desk, m: Modifier, go: () -> Unit) { val t = th; val all = remember(st.data.prefs) { st.data.letters() }; val due = Letter.ready(all, st.today).size; val next = all.filter { it.opens > st.today }.minByOrNull { it.opens }; val begun = desk.letter.text.isNotBlank()
    Plate("Letters to yourself", m, if (due > 0) "Open" else if (begun) "Keep writing" else "Write one", if (due > 0 || begun) t.accent else t.dim, arrow = true, go = { if (due == 0) desk.letter.on = true; go() }) { Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) { Envelope(false); Txt(if (due > 0) "You have a letter" else if (next != null) "Sealed until ${Fmt.date(next.opens)}" else "Write something now, read it on a day you choose.", if (due > 0) ty.label else ty.small, if (due > 0) t.ink else t.dim, Modifier.weight(1f), 2) } } }

/** An envelope of 22 by 15 dots, with a red seal until it was opened. */
@Composable fun Envelope(open: Boolean, wide: Dp = 44.dp) { val t = th; val paper = Hue.TEXT; val fold = Hue.QUIET; val seal = t.levels[1]; Canvas(Modifier.size(wide, wide * 15 / 22)) { val g = size.width / 22; fun p(x: Int, y: Int, a: Int, b: Int, c: Color) = drawRect(c, Offset(x * g, y * g), Size(a * g, b * g))
    p(0, 0, 22, 15, if (open) fold else paper); for (i in 0 until 8) { val x = (i * 1.4f).roundToInt(); p(x, i, 1, 1, if (open) paper else fold); p(21 - x, i, 1, 1, if (open) paper else fold) }; if (!open) { p(9, 6, 4, 4, seal); p(8, 7, 6, 2, seal) } } }
