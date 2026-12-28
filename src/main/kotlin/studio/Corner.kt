package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import com.lifetracker.app.engine.*
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.ui.graphics.drawscope.Stroke
import java.awt.GraphicsEnvironment
import java.awt.MouseInfo
import java.awt.Point
import java.awt.SystemTray
import java.awt.Toolkit
import java.awt.TrayIcon
import java.awt.event.*
import java.time.LocalTime

/** What can be done from the icon by the clock, without opening the window. */
class Corner(val st: Store, val pc: PcTime, val focus: Focus, val link: PhoneLink, /** Opens the window on a page. */ val open: (Page) -> Unit, val review: () -> Unit, val quit: () -> Unit) { enum class View { NONE, PANEL, MENU }
    var view by mutableStateOf(View.NONE); var at by mutableStateOf(Point(0, 0)); /** The panel stays on the desktop, over other windows. */ var pinned by mutableStateOf(st.flag("pinned") == "1"); private var icon: TrayIcon? = null; private var said = 0; private var click: () -> Unit = {}
    /** When to ask about the day, as "21:00", or empty. */ var remind by mutableStateOf(st.flag("remind").orEmpty())
    fun pin(x: Boolean) { pinned = x; st.flag("pinned", if (x) "1" else "0"); if (x) view = View.NONE }
    fun remindAt(s: String) { remind = s; st.flag("remind", s) }
    fun show() { /* for looking at the small windows without a click */ System.getenv("LT_CORNER")?.let { v -> at = Point(600, 600); view = View.valueOf(v) }; if (!SystemTray.isSupported() || icon != null) return; val i = TrayIcon(Toolkit.getDefaultToolkit().createImage(Windows::class.java.getResource("/icon.png")), "Life Tracker").apply { isImageAutoSize = true }; i.addMouseListener(object : MouseAdapter() { override fun mouseReleased(e: MouseEvent) { at = MouseInfo.getPointerInfo()?.location ?: e.point; view = if (e.isPopupTrigger || e.button == MouseEvent.BUTTON3) View.MENU else if (e.clickCount > 1) View.NONE.also { open(Page.TODAY) } else View.PANEL } }); i.addActionListener { val f = click; click = {}; f() }; runCatching { SystemTray.getSystemTray().add(i); icon = i } }
    fun hide() { icon?.let { SystemTray.getSystemTray().remove(it) }; icon = null }
    fun say(title: String, text: String, then: () -> Unit = {}) { click = then; icon?.displayMessage(title, text, TrayIcon.MessageType.NONE) }
    /** Every half minute: the evening question, once a day, and only when the day is still mostly empty. */
    fun tick(now: LocalTime = LocalTime.now()) { icon?.toolTip = if (focus.on) "Focus, ${focus.clock} to go" else st.snap?.e?.let { e -> e[S.LIFE].lastOrNull()?.takeIf { it.ok }?.let { "Today is at ${Fmt.n0(it)}" } } ?: "Life Tracker"; if (due(now)) { said = st.today; say("How was today?", "It takes a minute. Click to fill it in.") { open(Page.LOG) } } }
    fun due(now: LocalTime): Boolean { val t = runCatching { LocalTime.parse(remind) }.getOrNull() ?: return false; if (now < t || said == st.today || st.demo || !st.canLog(st.today)) return false; val l = st.day(st.today); val f = fields(st.data); return f.count { it.get(l) != null } < f.size / 2 } }

private fun place(w: java.awt.Window, at: Point, side: Boolean) { val g = GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.map { it.defaultConfiguration }.firstOrNull { it.bounds.contains(at) } ?: GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration; val b = g.bounds; val i = Toolkit.getDefaultToolkit().getScreenInsets(g); val x1 = b.x + b.width - i.right - 10; val y1 = b.y + b.height - i.bottom - 10; w.setLocation((if (side) x1 - w.width else at.x - w.width / 2).coerceIn(b.x + i.left + 10, maxOf(b.x + i.left + 10, x1 - w.width)), (y1 - w.height).coerceAtLeast(b.y + i.top + 10)) }
/** The small windows by the clock. */
@Composable fun CornerWindows(c: Corner) { val v = c.view; if (v != Corner.View.NONE) key(v) { DialogWindow({ c.view = Corner.View.NONE }, rememberDialogState(width = if (v == Corner.View.MENU) 340.dp else 440.dp, height = Dp.Unspecified), undecorated = true, transparent = true, alwaysOnTop = true, resizable = false, title = "Life Tracker") {
            DisposableEffect(Unit) { val l = object : WindowAdapter() { override fun windowLostFocus(e: WindowEvent) { c.view = Corner.View.NONE } }; window.addWindowFocusListener(l); onDispose { window.removeWindowFocusListener(l) } }; LaunchedEffect(Unit) { place(window, c.at, false); window.toFront(); window.requestFocus() }
            Themed(c.st.theme) { Small { if (v == Corner.View.MENU) CornerMenu(c) else QuickPanel(c) } } } }
    if (c.pinned) DialogWindow({ c.pin(false) }, rememberDialogState(width = 400.dp, height = Dp.Unspecified, position = WindowPosition(Alignment.BottomEnd)), undecorated = true, transparent = true, alwaysOnTop = true, resizable = false, title = "Life Tracker") { LaunchedEffect(Unit) { val p = c.st.flag("pinAt")?.split(","); if (p != null && p.size == 2) runCatching { val q = Point(p[0].toInt(), p[1].toInt()); if (GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.any { it.defaultConfiguration.bounds.contains(q) }) window.location = q else place(window, q, true) } else place(window, MouseInfo.getPointerInfo()?.location ?: Point(0, 0), true) }
        DisposableEffect(Unit) { onDispose { c.st.flag("pinAt", "${window.x},${window.y}") } }; Themed(c.st.theme) { WindowDraggableArea { Small { QuickPanel(c, true) } } } } }
/** A rounded sheet with room for its shadow. */
@Composable fun Small(f: @Composable ColumnScope.() -> Unit) { val t = th; val r = RoundedCornerShape(maxOf(12f, t.corner).dp); Column(Modifier.fillMaxWidth().padding(12.dp).shadow(16.dp, r).background(t.panel, r).pane(r).clip(r).padding(16.dp), Arrangement.spacedBy(12.dp), content = f) }

/** The day at a glance and the few things worth doing in a second. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun ColumnScope.QuickPanel(c: Corner, pinned: Boolean = false) { val t = th; val st = c.st; val sn = st.snap; val a = st.data; val d = st.today; val l = st.day(d); val e = sn?.e; val i = e?.let { d - it.first } ?: -1; val v = if (e != null && i in 0 until e.n) e[S.LIFE][i] else Double.NaN; val can = st.canLog(d); fun go(p: Page) { if (!pinned) c.view = Corner.View.NONE; c.open(p) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { val col = if (v.ok) t.levels[Level.score(v, a.num("t_LIFE"))] else t.dim; Box(Modifier.size(66.dp).press("Open Today", shape = CircleShape) { go(Page.TODAY) }, Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val w = 7 * density; val o = Offset(w / 2, w / 2); val b = Size(size.width - w, size.height - w); drawArc(t.ink.copy(alpha = .1f), 0f, 360f, false, o, b, style = Stroke(w)); if (v.ok) drawArc(col, -90f, 3.6f * v.toFloat(), false, o, b, style = Stroke(w, cap = StrokeCap.Round)) }; Txt(if (v.ok) Fmt.n0(v) else "–", ty.head, max = 1) }
        Column(Modifier.weight(1f)) { Txt("${Fmt.WDL[Fmt.wd(d) - 1]}, ${d.date().dayOfMonth} ${Fmt.MON[d.date().monthValue - 1]}", ty.title, max = 1); Txt(if (!can) "Logging starts on ${Fmt.dm(a.start)}" else { val f = fields(a); "${f.count { it.get(l) != null }} of ${f.size} filled in" }, ty.small, t.dim, max = 1) }; IconBtn(if (pinned) Icons.Rounded.Close else Icons.Rounded.PushPin, if (pinned) "Take it off the desktop" else "Keep it on the desktop", size = 36.dp) { c.pin(!pinned) }; IconBtn(Icons.AutoMirrored.Rounded.OpenInNew, "Open Life Tracker", size = 36.dp) { go(Page.TODAY) } }
    if (can) { if (a.on(Cat.MOOD) && a.shows(S.MOOD)) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Txt("Mood", ty.small, t.dim); Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { for (n in 1..10) { val on = l.mood?.toInt() == n; val q = lerp(t.cats[2], t.cat(Cat.MOOD), (n - 1) / 9f); Box(Modifier.size(31.dp).background(if (on) q else q.copy(alpha = .26f), CircleShape).press("Mood $n", shape = CircleShape) { st.setDay(d) { it.copy(mood = n.toDouble()) } }, Alignment.Center) { Txt("$n", ty.small, if (on) Color.White else t.ink, max = 1) } } } }
        if (a.on(Cat.NUTR) && a.shows(S.WATER)) { val w = l.water ?: 0.0; val goal = a.goal(G.WATER, d) ?: 2500.0; Row(Modifier.fillMaxWidth().height(40.dp).clip(PILL).background(t.sunk).drawBehind { drawRect(t.cats[2].copy(alpha = .5f), size = Size(size.width * (w / goal).toFloat().coerceIn(0f, 1f), size.height)) }.press("Add ${a.cup} ml of water", shape = PILL) { st.setDay(d) { it.copy(water = minOf(10000.0, (it.water ?: 0.0) + a.cup)) } }.padding(horizontal = 14.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.WaterDrop, t.ink, 18.dp); Txt("${Fmt.n0(w)} of ${Fmt.n0(goal)} ml", ty.label, m = Modifier.weight(1f), max = 1); Txt("+${a.cup}", ty.label, max = 1) } }
        val h = habitsOn(a, d); if (a.on(Cat.HABITS) && h.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { h.take(8).forEach { x -> val on = x in l.habits; HabitPill(a.habitName(x, d), on, t.cat(Cat.HABITS)) { st.setDay(d) { it.copy(habits = if (on) it.habits - x else it.habits + x) } } } }
        if (a.on(Cat.FIN)) QuickBuy(st, d, Modifier.fillMaxWidth()) } else TextBtn(if (st.demo) "Close sample data" else "Look around with sample data", Icons.Rounded.Science) { st.showSample(!st.demo) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.Timer, t.accent, 20.dp); if (c.focus.on) { Txt("Focus, ${c.focus.clock} to go", ty.label, m = Modifier.weight(1f), max = 1); TextBtn("Stop") { c.focus.stop() } } else { Txt("Focus for", ty.small, t.dim, Modifier.weight(1f), 1); listOf(25, 50, 90).forEach { n -> TextBtn("$n") { c.focus.start(n) } }; Txt("min", ty.small, t.dim, max = 1) } }
    c.pc.turn; c.pc.day(d)?.takeIf { it.total > 60 }?.let { x -> Row(Modifier.fillMaxWidth().press("PC time") { go(Page.PC) }.padding(2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.Computer, t.cat(Cat.SCREEN), 20.dp); Txt("On this PC today", ty.small, t.dim, Modifier.weight(1f), 1); Txt(Fmt.dur(x.total / 3600.0), ty.label, max = 1) } } }

/** Everything the icon by the clock can do, on a right click. */
@Composable fun ColumnScope.CornerMenu(c: Corner) { val t = th; val st = c.st; fun go(f: () -> Unit) { c.view = Corner.View.NONE; f() }; var starts by remember { mutableStateOf(Windows.exe != null && Windows.starts()) }
    Column(Modifier.fillMaxWidth()) { Pick("Open Life Tracker", Icons.AutoMirrored.Rounded.OpenInNew) { go { c.open(Page.TODAY) } }; Pick("Log today", Icons.Rounded.EditNote) { go { c.open(Page.LOG) } }; Pick("Quick panel", Icons.Rounded.Bolt) { c.view = Corner.View.PANEL }; Pick("Review of the week", Icons.Rounded.FactCheck) { go(c.review) }; Pick("Money", Icons.Rounded.Payments) { go { c.open(Page.MONEY) } } }
    Rule(); Row(Modifier.fillMaxWidth().padding(start = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.Timer); if (c.focus.on) { Txt("${c.focus.clock} to go", ty.label, m = Modifier.weight(1f), max = 1); TextBtn("Stop") { c.focus.stop() } } else { Txt("Focus", m = Modifier.weight(1f), max = 1); listOf(25, 50, 90).forEach { n -> TextBtn("$n") { go { c.focus.start(n) } } } } }
    Rule(); Column(Modifier.fillMaxWidth()) { if (Windows.exe != null) Switch("Start with Windows", starts) { Windows.start(it); starts = Windows.starts(); if (starts) st.stayInTray(true) }; Switch("Keep running when closed", st.tray) { st.stayInTray(it) }; Switch("Panel on the desktop", c.pinned) { c.pin(it) }; if (c.pc.able) Switch("Measure PC time", c.pc.on) { c.pc.switch(it) }
        Switch("Ask me in the evening", c.remind.isNotEmpty(), note = if (c.remind.isEmpty()) "" else "At ${c.remind}, if the day is still empty") { c.remindAt(if (it) "21:00" else "") }; if (c.remind.isNotEmpty()) Row(Modifier.padding(start = 4.dp, bottom = 6.dp), Arrangement.spacedBy(6.dp)) { listOf("19:00", "20:00", "21:00", "22:00", "23:00").forEach { h -> Chip(h.take(2), c.remind == h) { c.remindAt(h) } } } }
    c.link.phone?.let { p -> Rule(); Row(Modifier.padding(10.dp, 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico(if (c.link.trouble != null) Icons.Rounded.SyncProblem else Icons.Rounded.Smartphone, if (c.link.trouble != null) tone(1) else t.dim); Txt(c.link.trouble ?: if (p.last == 0L) "Waiting for the phone" else "Phone synced ${ago(p.last)}", ty.small, t.dim, max = 2) } }
    Rule(); Pick("Quit", Icons.Rounded.PowerSettingsNew) { go(c.quit) } }
