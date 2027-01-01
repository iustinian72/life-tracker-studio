package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*

/** Whether someone is typing. Letters then belong to the field, not to the shortcuts. */
object Typing { private var who: Any? = null; val on get() = who != null; fun start(x: Any) { who = x }; fun stop(x: Any) { if (who === x) who = null } }
/** The values of one form in reading order, so Enter goes to the next value and skips buttons between them. */
class Chain { private val l = LinkedHashMap<FocusRequester, androidx.compose.ui.geometry.Offset>(); private val rank = HashMap<FocusRequester, Int>(); fun put(f: FocusRequester, p: androidx.compose.ui.geometry.Offset, r: Int = 0) { l[f] = p; rank[f] = r }; fun drop(f: FocusRequester) { l.remove(f) }; fun next(f: FocusRequester): Boolean { val s = l.entries.sortedWith(compareBy({ rank[it.key] ?: 0 }, { it.value.y }, { it.value.x })).map { it.key }; val n = s.getOrNull(s.indexOf(f) + 1) ?: return false; return runCatching { n.requestFocus() }.isSuccess } }
val LocalChain = compositionLocalOf<Chain?> { null }
/** Goes up when typed values have to go back to what they were. */ val LocalTurn = compositionLocalOf { 0 }
/** The place of a value in its form, when its place on the screen says something else. */ val LocalRank = compositionLocalOf { 0 }

/** A value you can type over. Kept on Enter or when you leave it, put back on Escape. [bad] says what is wrong, or null. */
@Composable fun Entry(v: String, hint: String, m: Modifier = Modifier, bad: (String) -> String? = { null }, end: Boolean = false, st: TextStyle = ty.body, focus: Boolean = false, name: String = hint, /** The colour of [hint], when it asks for something. */ ask: Color? = null, set: (String) -> Unit) { val t = th
    var x by remember(v, LocalTurn.current) { mutableStateOf(TextFieldValue(v)) }; var hot by remember { mutableStateOf(false) }; val fm = LocalFocusManager.current; val fr = remember { FocusRequester() }; val err = if (x.text == v) null else bad(x.text); val chain = LocalChain.current; val rank = LocalRank.current; DisposableEffect(chain) { onDispose { chain?.drop(fr); Typing.stop(fr) } }
    fun keep() { if (x.text != v) { if (bad(x.text) == null) set(x.text) else x = TextFieldValue(v) } }
    LaunchedEffect(focus) { if (focus) runCatching { fr.requestFocus() } }
    Column(m) { BasicTextField(x, { if (it.text.length <= 2000) x = it }, Modifier.fillMaxWidth().then(if (chain != null) Modifier.onGloballyPositioned { chain.put(fr, it.positionInRoot(), rank) } else Modifier).semantics { contentDescription = Speech.say(name) }.focusRequester(fr).onFocusChanged { f -> if (f.isFocused && !hot) x = x.copy(selection = TextRange(0, x.text.length)); if (!f.isFocused && hot) keep(); hot = f.isFocused; if (hot) Typing.start(fr) else Typing.stop(fr) }
            .onPreviewKeyEvent { e -> if (e.type != KeyEventType.KeyDown) false else when (e.key) { Key.Enter, Key.NumPadEnter -> { if (err == null) { keep(); if (chain?.next(fr) != true) fm.moveFocus(FocusDirection.Next) }; true }; Key.Escape -> { x = TextFieldValue(v); fm.clearFocus(); true }; Key.DirectionDown -> { fm.moveFocus(FocusDirection.Next); true }; Key.DirectionUp -> { fm.moveFocus(FocusDirection.Previous); true }; else -> false } },
        textStyle = st.copy(color = t.ink, textAlign = if (end) TextAlign.End else TextAlign.Start), singleLine = true, cursorBrush = SolidColor(t.accent)) { inner ->
        Box(Modifier.tile(t.sunk, if (err != null) t.levels[1] else if (hot) t.accent else t.sunk, if (t.steps == 0) 0 else 1).padding(10.dp, 5.dp), if (end) Alignment.CenterEnd else Alignment.CenterStart) { if (x.text.isEmpty()) Txt(hint, st, ask ?: t.dim, max = 1); inner() } }
        if (err != null && hot) Txt(err, ty.tiny, tone(1), Modifier.padding(start = 8.dp, top = 2.dp)) } }

/** Pick one from a short list. */
@Composable fun <T> Choice(l: List<T>, now: T, name: (T) -> String, m: Modifier = Modifier, icon: ((T) -> androidx.compose.ui.graphics.vector.ImageVector)? = null, f: (T) -> Unit) { var open by remember { mutableStateOf(false) }; val t = th
    Box(m) { Row(Modifier.fillMaxWidth().background(t.sunk, corner()).press { open = true }.padding(9.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(name(now).ifBlank { "Choose" }, m = Modifier.weight(1f), max = 1); Ico(Icons.Rounded.ExpandMore, size = 16.dp) }
        if (open) Pop({ open = false }) { val s = rememberScrollState(); Column(Modifier.width(IntrinsicSize.Max).widthIn(min = 180.dp).heightIn(max = 360.dp).verticalScroll(s)) { l.forEach { x -> Pick(name(x).ifBlank { "None" }, icon?.invoke(x), x == now) { f(x); open = false } } } } } }
/** Two to five options side by side. [page]: they change what the page shows, so the one you're on is orange. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun <T> Tabs(l: List<T>, now: T, name: (T) -> String, m: Modifier = Modifier, page: Boolean = false, f: (T) -> Unit) { val t = th; FlowRow(if (page) m else m.background(t.sunk, PILL).padding(2.dp), Arrangement.spacedBy(if (page) 8.dp else 0.dp), Arrangement.spacedBy(if (page) 6.dp else 0.dp)) { l.forEach { x -> val on = x == now; val fill = if (page) (if (on) t.accent else t.sunk) else if (on) t.line else Color.Transparent; Box(Modifier.background(fill, PILL).press(shape = PILL, f = { f(x) }).padding(if (page) 15.dp else 12.dp, if (page) 8.dp else 5.dp), Alignment.Center) { Txt(name(x), if (on || page) ty.label else ty.small, if (page && on) t.onAccent else if (on || page) t.ink else t.dim, max = 1) } } } }
@Composable fun Switch(s: String, on: Boolean, m: Modifier = Modifier, note: String = "", f: (Boolean) -> Unit) { val t = th
    Row(m.fillMaxWidth().press(f = { f(!on) }).padding(4.dp, 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(s); if (note.isNotEmpty()) Txt(note, ty.small, t.dim) }
        if (t.soft) { val k by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, androidx.compose.animation.core.spring(.6f, 600f)); Box(Modifier.size(44.dp, 25.dp).background(t.sunk, CircleShape).border(1.dp, t.line, CircleShape)) { Box(Modifier.matchParentSize().alpha(k.coerceIn(0f, 1f)).background(t.shine, CircleShape)); Box(Modifier.offset((3 + 19 * k).dp, 3.dp).size(19.dp).background(if (on) Color.White else t.dim, CircleShape)) } } else Box(Modifier.size(34.dp, 19.dp).background(if (on) t.accent else t.sunk, CircleShape).border(1.dp, if (on) t.accent else t.dim, CircleShape).padding(3.dp), if (on) Alignment.CenterEnd else Alignment.CenterStart) { Box(Modifier.size(13.dp).background(if (on) t.panel else t.dim, CircleShape)) } } }
@Composable fun Labeled(s: String, m: Modifier = Modifier, f: @Composable () -> Unit) = Column(m, Arrangement.spacedBy(3.dp)) { Txt(s, ty.small, th.dim); f() }

/** A date you can type (12 Mar, 12/3, today, +7) or pick. */
@Composable fun DateBox(d: Int?, today: Int, m: Modifier = Modifier, none: String? = null, name: String = "Date", set: (Int?) -> Unit) { var open by remember { mutableStateOf(false) }
    Row(m, verticalAlignment = Alignment.CenterVertically) { Entry(d?.let { "${it.date().dayOfMonth} ${Fmt.month(it)}" } ?: "", none ?: "Date", Modifier.weight(1f), { s -> if (s.isBlank()) (if (none == null) "A date, like 12 Mar or 12/3" else null) else if (Parse.date(s, today) == null) "A date, like 12 Mar or 12/3" else null }, name = name) { s -> set(if (s.isBlank()) null else Parse.date(s, today)) }
        Box { IconBtn(Icons.Rounded.CalendarMonth, "Pick a date", size = 28.dp) { open = true }; if (open) Pop({ open = false }, end = true) { MonthGrid(d ?: today, today) { set(it); open = false } } } } }
@Composable fun MonthGrid(at: Int, today: Int, f: (Int) -> Unit) { var m by remember { mutableStateOf(at.date().withDayOfMonth(1)) }; val t = th
    Column(Modifier.width(252.dp).padding(6.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { IconBtn(Icons.Rounded.ChevronLeft, "Month before") { m = m.minusMonths(1) }; Txt(Fmt.month(m.ep()), ty.label, m = Modifier.weight(1f).wrapContentWidth()); IconBtn(Icons.Rounded.ChevronRight, "Month after") { m = m.plusMonths(1) } }
        Row { Fmt.WD.forEach { Box(Modifier.weight(1f), Alignment.Center) { Txt(it.take(2), ty.tiny, t.dim) } } }; val first = m.ep() - Fmt.wd(m.ep()) + 1
        repeat(6) { w -> Row { repeat(7) { i -> val d = first + w * 7 + i; val inside = d.date().monthValue == m.monthValue; Box(Modifier.weight(1f).height(30.dp).background(if (d == at) t.accent else Color.Transparent, corner()).press { f(d) }, Alignment.Center) { Txt("${d.date().dayOfMonth}", if (d == today) ty.label else ty.small, if (d == at) t.panel else if (!inside) t.dim.copy(alpha = .5f) else if (d == today) t.accent else t.ink) } } } } } }

/** A slider. Arrow keys move it when it has the focus. */
@Composable fun Slide(v: Float, r: ClosedFloatingPointRange<Float>, m: Modifier = Modifier, name: String = "", step: Float = (r.endInclusive - r.start) / 50, f: (Float) -> Unit) { val t = th; var hot by remember { mutableStateOf(false) }; val now = rememberUpdatedState(f); val val2 = rememberUpdatedState(v)
    Canvas(m.height(22.dp).semantics { contentDescription = Speech.say(name); progressBarRangeInfo = ProgressBarRangeInfo(v, r) }.onFocusChanged { hot = it.isFocused }.onKeyEvent { e -> if (e.type != KeyEventType.KeyDown) false else when (e.key) { Key.DirectionLeft -> { now.value((val2.value - step).coerceIn(r)); true }; Key.DirectionRight -> { now.value((val2.value + step).coerceIn(r)); true }; else -> false } }.focusable().pointerInput(r) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(); val c = e.changes.first(); if (c.pressed) { now.value((r.start + ((c.position.x - 8.dp.toPx()) / (size.width - 16.dp.toPx())).coerceIn(0f, 1f) * (r.endInclusive - r.start)).coerceIn(r)); c.consume() } } } }) {
        val p = 8.dp.toPx(); val x = p + (size.width - 2 * p) * ((v - r.start) / (r.endInclusive - r.start)).coerceIn(0f, 1f); val y = size.height / 2; drawLine(t.line, Offset(p, y), Offset(size.width - p, y), 4.dp.toPx(), StrokeCap.Round); drawLine(t.accent, Offset(p, y), Offset(x, y), 4.dp.toPx(), StrokeCap.Round); drawCircle(t.accent, 7.dp.toPx(), Offset(x, y)); if (hot) drawCircle(t.ink, 9.dp.toPx(), Offset(x, y), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f)) } }
