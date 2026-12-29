package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import java.awt.Toolkit
import java.awt.datatransfer.*
import kotlin.math.*

/** The clipboard, replaceable in tests. */
object Clip { var get: () -> String? = { runCatching { Toolkit.getDefaultToolkit().systemClipboard.getData(DataFlavor.stringFlavor) as? String }.getOrNull() }; var set: (String) -> Unit = { s -> runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(s), null) } } }

/** One column. [read] turns typed text into a change, or null when it can't be read. */
class Col(val name: String, val cat: Cat?, val w: Int, val tick: Boolean = false, val series: String? = null, val num: ((DayLog) -> Double?)? = null, val say: ((Double) -> String)? = null, val ask: String = "", val text: (DayLog) -> String, val read: (String) -> ((DayLog) -> DayLog)?)
fun columns(a: AppData, today: Int): List<Col> = fields(a).map { f -> Col(f.label, f.cat, if (f.label.length > 12) 118 else 92, series = if (f.kind == Kind.RUN) null else "S:${f.stat.name}", num = f.get, say = f::say, ask = f.ask, text = { f.raw(it) }) { s -> if (f.wrong(s) != null) null else f.read(s).let { v -> { l: DayLog -> f.set(l, v) } } } } +
    (if (a.on(Cat.HABITS)) habitsOn(a, today).map { h -> Col(a.habitName(h, today), Cat.HABITS, 84, tick = true, ask = "x or 1 for done, empty or 0 for not", text = { if (h in it.habits) "1" else "" }) { s -> when (s.trim().lowercase()) { "", "0", "no", "false" -> { l: DayLog -> l.copy(habits = l.habits - h) }; "1", "x", "yes", "true", "\u2713" -> { l: DayLog -> l.copy(habits = l.habits + h) }; else -> null } } } else emptyList()) +
    Col("Note", null, 320, text = { it.note.replace('\n', ' ') }) { s -> { l: DayLog -> l.copy(note = s.take(Diary.LONG)) } }

data class At(val r: Int, val c: Int)

@Composable fun SheetPage(st: Store, desk: Desk) { val t = th; val ty = ty; val dens = LocalDensity.current.density; val tm = rememberTextMeasurer(2048); val shelf = st.shelf ?: return
    val first = if (st.demo) shelf.e.first else st.data.start; val n = st.today - first + 1
    if (n <= 0) { Column(Modifier.width(460.dp), Arrangement.spacedBy(6.dp)) { Txt("The table opens on ${first.date().dayOfMonth} ${Fmt.month(first)}", ty.big); Txt("That is your first day, as on your phone. Until then you can try the table with sample data.", c = t.dim); TextBtn("Show sample data", Icons.Rounded.Science) { st.showSample(true) } }; return }
    val cols = remember(st.data, st.today) { columns(st.data, st.today) }
    val rowH = 29 * t.dense * t.text * dens; val headH = 56 * t.text * dens; val dateW = 108 * t.text * dens; val ws = remember(cols, t.text, dens) { FloatArray(cols.size) { cols[it].w * 1.12f * t.text * dens } }; val lefts = remember(ws) { FloatArray(ws.size + 1).also { for (i in ws.indices) it[i + 1] = it[i] + ws[i] } }
    var cur by remember { mutableStateOf(At(n - 1, 0)) }; var anchor by remember { mutableStateOf(cur) }; var sx by remember { mutableStateOf(0f) }; var sy by remember { mutableStateOf(Float.MAX_VALUE) }; var size by remember { mutableStateOf(IntSize.Zero) }; var typing by remember { mutableStateOf<TextFieldValue?>(null) }; var bad by remember { mutableStateOf("") }
    val fr = remember { FocusRequester() }; LaunchedEffect(Unit) { fr.requestFocus() }
    val maxY = max(0f, n * rowH - (size.height - headH)); val maxX = max(0f, lefts.last() - (size.width - dateW)); val top = sy.coerceIn(0f, maxY); val left = sx.coerceIn(0f, maxX)
    val box = Rect(min(cur.c, anchor.c).toFloat(), min(cur.r, anchor.r).toFloat(), max(cur.c, anchor.c).toFloat(), max(cur.r, anchor.r).toFloat())
    fun day(r: Int) = first + r
    fun move(r: Int, c: Int, keep: Boolean = false) { cur = At(r.coerceIn(0, n - 1), c.coerceIn(0, cols.size - 1)); if (!keep) anchor = cur; bad = ""; val y = cur.r * rowH; val h = size.height - headH; if (y < top) sy = y else if (y + rowH > top + h) sy = y + rowH - h
        val x = lefts[cur.c]; val w = size.width - dateW; if (x < left) sx = x else if (x + ws[cur.c] > left + w) sx = x + ws[cur.c] - w; desk.hover = null }
    fun put(changes: List<Triple<Int, Int, String>>) { var miss = 0; val by = changes.mapNotNull { (r, c, s) -> if (r !in 0 until n || c !in cols.indices) null else { val f = cols[c].read(s); if (f == null) { miss++; null } else day(r) to f } }.groupBy({ it.first }, { it.second })
        st.edit { a -> a.copy(days = a.days.toMutableMap().also { m -> by.forEach { (d, fs) -> val old = m[d] ?: DayLog(); val l = fs.fold(old) { l, f -> f(l) }.owned(old); if (l.blank) m.remove(d) else m[d] = l } }) }
        bad = if (miss == 0) "" else if (changes.size == 1) cols[changes[0].second].ask else many(miss, "cell") + " could not be read. Nothing was changed there." }
    fun commit(): Boolean { val x = typing ?: return true; if (cols[cur.c].read(x.text) == null) { bad = cols[cur.c].ask; return false }; typing = null; put(listOf(Triple(cur.r, cur.c, x.text))); fr.requestFocus(); return true }
    fun cells() = (box.top.toInt()..box.bottom.toInt()).flatMap { r -> (box.left.toInt()..box.right.toInt()).map { At(r, it) } }
    fun copy() = Clip.set((box.top.toInt()..box.bottom.toInt()).joinToString("\n") { r -> (box.left.toInt()..box.right.toInt()).joinToString("\t") { c -> cols[c].text(st.day(day(r))) } })
    fun paste() { val rows = Clip.get()?.trimEnd('\n', '\r')?.split(Regex("\r?\n"))?.map { it.split('\t') } ?: return; val one = rows.size == 1 && rows[0].size == 1
        put(if (one) cells().map { Triple(it.r, it.c, rows[0][0]) } else rows.flatMapIndexed { i, l -> l.mapIndexed { j, s -> Triple(box.top.toInt() + i, box.left.toInt() + j, s) } }); if (!one) { anchor = At(box.top.toInt(), box.left.toInt()); cur = At((box.top.toInt() + rows.size - 1).coerceAtMost(n - 1), (box.left.toInt() + rows.maxOf { it.size } - 1).coerceAtMost(cols.size - 1)) } }
    fun begin(s: String?) { val c = cols[cur.c]; if (c.tick && s == null) put(cells().filter { cols[it.c].tick }.map { Triple(it.r, it.c, if (cols[cur.c].text(st.day(day(cur.r))) == "1") "0" else "1") }) else { val x = s ?: c.text(st.day(day(cur.r))); typing = TextFieldValue(x, TextRange(x.length)); anchor = cur } }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = Speech.say("Daily log as a table") }.onKeyEvent { e -> val sh = e.isShiftPressed
                if (typing != null) false else if (e.type == KeyEventType.Unknown) { val c = e.utf16CodePoint; if (!e.isCtrlPressed && !e.isAltPressed && c > 32 && c != 127 && c < 0xFFFF) { begin(c.toChar().toString()); true } else false }
                else if (e.type != KeyEventType.KeyDown) false else if (e.isCtrlPressed) when (e.key) { Key.C -> { copy(); true }; Key.X -> { copy(); put(cells().map { Triple(it.r, it.c, "") }); true }; Key.V -> { paste(); true }
                    Key.D -> { val r0 = box.top.toInt(); put(cells().filter { it.r > r0 }.map { Triple(it.r, it.c, cols[it.c].text(st.day(day(r0)))) }); true }; Key.A -> { anchor = At(0, 0); cur = At(n - 1, cols.size - 1); true }; Key.DirectionUp, Key.MoveHome -> { move(0, cur.c, sh); true }; Key.DirectionDown, Key.MoveEnd -> { move(n - 1, cur.c, sh); true }; Key.DirectionLeft -> { move(cur.r, 0, sh); true }; Key.DirectionRight -> { move(cur.r, cols.size - 1, sh); true }; else -> false }
                else when (e.key) { Key.DirectionUp -> { move(cur.r - 1, cur.c, sh); true }; Key.DirectionDown -> { move(cur.r + 1, cur.c, sh); true }; Key.DirectionLeft -> { move(cur.r, cur.c - 1, sh); true }; Key.DirectionRight -> { move(cur.r, cur.c + 1, sh); true }; Key.Tab -> { move(cur.r, cur.c + if (sh) -1 else 1); true }
                    Key.PageUp -> { move(cur.r - 20, cur.c, sh); true }; Key.PageDown -> { move(cur.r + 20, cur.c, sh); true }; Key.MoveHome -> { move(cur.r, 0, sh); true }; Key.MoveEnd -> { move(cur.r, cols.size - 1, sh); true }; Key.Enter, Key.NumPadEnter, Key.F2 -> { begin(null); true }; Key.Spacebar -> { if (cols[cur.c].tick) begin(null); true }; Key.Delete, Key.Backspace -> { put(cells().map { Triple(it.r, it.c, "") }); true }; else -> false } }
                .focusRequester(fr).focusable().onSizeChanged { size = it }.pointerInput(cols, n) { awaitPointerEventScope { var last = 0L; var lastAt: At? = null
                    while (true) { val e = awaitPointerEvent(); val c = e.changes.first(); val p = c.position; val tp = sy.coerceIn(0f, max(0f, n * rowH - (this.size.height - headH))); val lf = sx.coerceIn(0f, max(0f, lefts.last() - (this.size.width - dateW)))
                        fun hit() = At(floor((p.y - headH + tp) / rowH).toInt().coerceIn(0, n - 1), (lefts.indexOfLast { it <= p.x - dateW + lf }).coerceIn(0, cols.size - 1))
                        when (e.type) { PointerEventType.Scroll -> { val s = c.scrollDelta; if (e.keyboardModifiers.isShiftPressed || abs(s.x) > abs(s.y)) sx = (lf + (if (abs(s.x) > abs(s.y)) s.x else s.y) * 80 * dens).coerceAtLeast(0f) else { sy = (tp + s.y * rowH * 3).coerceAtLeast(0f); sx = (lf + s.x * 80 * dens).coerceAtLeast(0f) } }
                            PointerEventType.Press -> if (e.buttons.isPrimaryPressed && commit()) { fr.requestFocus(); val a = hit(); if (p.x < dateW && p.y > headH) { anchor = At(a.r, 0); cur = At(a.r, cols.size - 1) } else if (p.y < headH) { anchor = At(0, a.c); cur = At(n - 1, a.c) } else { val twice = a == lastAt && c.uptimeMillis - last < 350; move(a.r, a.c, e.keyboardModifiers.isShiftPressed); if (twice || cols[a.c].tick && !e.keyboardModifiers.isShiftPressed) begin(null) }; last = c.uptimeMillis; lastAt = a }
                            PointerEventType.Move -> if (c.pressed && typing == null && p.y > headH && p.x > dateW && !(cols[hit().c].tick && anchor == hit())) move(hit().r, hit().c, true) } } } }) {
                drawRect(t.panel.copy(alpha = .6f)); val r0 = floor(top / rowH).toInt(); val r1 = min(n - 1, ceil((top + this.size.height - headH) / rowH).toInt()); val c0 = max(0, lefts.indexOfLast { it <= left }); fun cx(c: Int) = dateW + lefts[c] - left
                fun ry(r: Int) = headH + r * rowH - top
                clipRect(top = headH) { for (r in r0..r1) { val d = day(r); val y = ry(r); val l = st.day(d); if (Fmt.wd(d) >= 6) drawRect(t.ink.copy(alpha = .035f), Offset(0f, y), Size(this.size.width, rowH)); if (d == st.today) drawRect(t.accent.copy(alpha = .10f), Offset(0f, y), Size(this.size.width, rowH))
                    clipRect(left = dateW) { for (c in c0 until cols.size) { val x = cx(c); if (x > this.size.width) break; val k = cols[c]; val s = k.text(l); val col = k.cat?.let { t.cat(it) } ?: t.ink; if (k.tick) { val b = 13 * dens; if (s == "1") drawRoundRect(col, Offset(x + ws[c] / 2 - b / 2, y + rowH / 2 - b / 2), Size(b, b), CornerRadius(3 * dens)) else drawCircle(t.line, 2 * dens, Offset(x + ws[c] / 2, y + rowH / 2)) }
                        else if (s.isNotEmpty()) { val met = k.series?.let { shelf[it]?.met(d) } == true; if (met) drawRect(col.copy(alpha = .13f), Offset(x, y), Size(ws[c], rowH)); val num = k.num != null; word(tm, s, ty.small, if (met) t.ink else t.ink.copy(alpha = .82f), if (num) x + ws[c] - 9 * dens else x + 9 * dens, y + rowH / 2, if (num) 1f else 0f, ws[c] - 14 * dens, true) }
                        drawLine(t.line.copy(alpha = .35f), Offset(x + ws[c], y), Offset(x + ws[c], y + rowH)) } }
                    word(tm, "${Fmt.WD[Fmt.wd(d) - 1]} ${Fmt.dm(d)}", if (d == st.today) ty.label else ty.small, if (d == st.today) t.accent else t.dim, 12 * dens, y + rowH / 2, middle = true); drawLine(if (d.date().dayOfMonth == 1) t.dim else t.line.copy(alpha = .35f), Offset(0f, y), Offset(this.size.width, y)) }
                    clipRect(left = dateW) { val a = Offset(cx(box.left.toInt()), ry(box.top.toInt())); val b = Offset(cx(box.right.toInt()) + ws[box.right.toInt()], ry(box.bottom.toInt()) + rowH); if (cur != anchor) drawRect(t.accent.copy(alpha = .14f), a, Size(b.x - a.x, b.y - a.y)); drawRect(t.accent, a, Size(b.x - a.x, b.y - a.y), style = Stroke(1.6f * dens)) } }
                drawRect(t.panel, Offset.Zero, Size(this.size.width, headH)); clipRect(left = dateW) { cols.indices.groupBy { cols[it].cat }.forEach { (c, l) -> val x = cx(l.first()); val w = lefts[l.last() + 1] - lefts[l.first()]; if (c != null) { drawRect(t.cat(c), Offset(x, 0f), Size(w - 1, 3 * dens)); word(tm, c.label, ty.tiny, t.cat(c), max(x, dateW) + 9 * dens, 6 * dens, max = x + w - max(x, dateW) - 12 * dens) } }
                    for (c in cols.indices) word(tm, cols[c].name, ty.small, if (c in box.left.toInt()..box.right.toInt()) t.ink else t.dim, cx(c) + 9 * dens, headH - 13 * dens * t.text, max = ws[c] - 12 * dens, middle = true) }
                drawLine(t.line, Offset(0f, headH), Offset(this.size.width, headH)); drawLine(t.line, Offset(dateW, 0f), Offset(dateW, this.size.height)) }
            val x = typing; DisposableEffect(x != null) { if (x != null) Typing.start(fr); onDispose { Typing.stop(fr) } }; if (x != null) { val f2 = remember { FocusRequester() }; LaunchedEffect(Unit) { f2.requestFocus() }; val px = dateW + lefts[cur.c] - left; val py = headH + cur.r * rowH - top
                BasicTextField(x, { typing = it; bad = "" }, Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) }.size((ws[cur.c] / dens).dp, (rowH / dens).dp).background(t.bg).border(2.dp, if (bad.isEmpty()) t.accent else t.levels[1]).padding(horizontal = 8.dp).wrapContentHeight().focusRequester(f2).onPreviewKeyEvent { e -> if (e.type != KeyEventType.KeyDown) false else when (e.key) { Key.Enter, Key.NumPadEnter, Key.DirectionDown -> { if (commit()) move(cur.r + 1, cur.c); true }; Key.DirectionUp -> { if (commit()) move(cur.r - 1, cur.c); true }; Key.Tab -> { if (commit()) move(cur.r, cur.c + if (e.isShiftPressed) -1 else 1); true }; Key.Escape -> { typing = null; bad = ""; fr.requestFocus(); true }; else -> false } },
                    textStyle = ty.small.copy(color = t.ink, textAlign = if (cols[cur.c].num != null) TextAlign.End else TextAlign.Start), singleLine = true, cursorBrush = SolidColor(t.accent)) }
        }
        // a bar to drag sideways, with the visible columns marked
        val whole = lefts.last(); val seen = size.width - dateW; if (whole > seen && seen > 0) { val at = sx.coerceIn(0f, whole - seen); val go = rememberUpdatedState { x: Float, wide: Float -> sx = ((x / wide) * whole - seen / 2).coerceIn(0f, whole - seen) }
            Canvas(Modifier.fillMaxWidth().padding(start = (dateW / dens).dp).height(14.dp).semantics { contentDescription = Speech.say("Scroll sideways") }.pointerHoverIcon(PointerIcon.Hand).pointerInput(Unit) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(); val c = e.changes.first(); if (c.pressed && (e.type == PointerEventType.Press || e.type == PointerEventType.Move)) { go.value(c.position.x, this.size.width.toFloat()); c.consume() } } } }) { val r = CornerRadius(4 * dens); drawRoundRect(t.sunk, Offset(0f, 3 * dens), Size(this.size.width, 8 * dens), r); drawRoundRect(t.accent.copy(alpha = .75f), Offset(this.size.width * at / whole, 3 * dens), Size(this.size.width * seen / whole, 8 * dens), r) } }
        Row(Modifier.fillMaxWidth().background(t.panel).padding(14.dp, 7.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) { val v = cells().take(20000).mapNotNull { a -> cols[a.c].num?.invoke(st.day(day(a.r))) }; val same = box.left == box.right; LogTabs(desk)
            if (bad.isNotEmpty()) Txt(bad, ty.small, tone(1)) else if (v.size > 1 && same) { val say = cols[cur.c].say!!; Txt("${v.size} values", ty.small, t.dim); Txt("Average ${say(v.average())}", ty.small); Txt("Lowest ${say(v.min())}", ty.small); Txt("Highest ${say(v.max())}", ty.small) } else Txt("${Fmt.wdm(day(cur.r))}, ${cols[cur.c].name}", ty.small, t.dim)
            Spacer(Modifier.weight(1f)); Txt("Type to fill in, Enter goes down, Tab goes right. Shift + wheel moves sideways.", ty.small, t.dim, max = 1) }
    } }
