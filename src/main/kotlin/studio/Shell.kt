package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import java.io.File

enum class Page(val label: String, val icon: ImageVector) { TIMELINE("Timeline", Icons.Rounded.ViewTimeline), SHEET("Sheet", Icons.Rounded.TableChart), HABITS("Habits", Icons.Rounded.CheckBox), GOALS("Goals", Icons.Rounded.Flag), MONEY("Money", Icons.Rounded.Payments), JOURNAL("Journal", Icons.Rounded.AutoStories), PATTERNS("Patterns", Icons.Rounded.Hub), CHARTS("Charts", Icons.Rounded.Insights), ALERTS("Alerts", Icons.Rounded.NotificationsActive), AWARDS("Awards", Icons.Rounded.EmojiEvents), SETTINGS("Settings", Icons.Rounded.Settings) }

@Composable fun Studio(st: Store, desk: Desk, choose: () -> File?) = BoxWithConstraints(Modifier.fillMaxSize()) { SideEffect { desk.space = maxWidth.value }; CompositionLocalProvider(LocalRoom provides maxWidth.value / th.tall) { Inside(st, desk, choose) } }
@Composable private fun Inside(st: Store, desk: Desk, choose: () -> File?) = Box(Modifier.fillMaxSize()) { LaunchedEffect(Unit) { if (st.updated) { st.updated = false; desk.sheet = Sheet.NEWS } }; if (!st.welcomed) { Welcome(st, desk, choose); return@Box }; Rooms(st, desk, choose); FeatNote(st, desk); when (desk.sheet) { Sheet.KEYS -> KeySheet { desk.sheet = null }; Sheet.COMMAND -> CommandBar(st, desk) { desk.sheet = null }; Sheet.NEWS -> NewsSheet { desk.sheet = null }; Sheet.REVIEW -> ReviewSheet(st, desk) { desk.sheet = null }; null -> {} } }
@Composable private fun Rooms(st: Store, desk: Desk, choose: () -> File?) { val t = th; st.density = LocalDensity.current.density; var demo by remember { mutableStateOf(st.demo) }
    LaunchedEffect(st.snap) { if (st.snap != null) desk.plans.refresh() }; LaunchedEffect(st.demo) { if (demo != st.demo) { demo = st.demo; desk.reload() } }
    LaunchedEffect(st.snap == null) { if (st.snap != null) { desk.recent(if (st.data.days.size < 20) 30 else 120); if (st.data.days.isEmpty() && st.canLog(st.today)) { desk.pick = st.today..st.today; desk.sideOpen = true } } }
    Column(Modifier.fillMaxSize().ground()) {
        TopBar(st, desk, choose)
        st.error?.let { Row(Modifier.fillMaxWidth().background(t.levels[1]).padding(12.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) { Txt(it, c = Color.White, m = Modifier.weight(1f)); Box(Modifier.size(32.dp).press("Close message") { st.error = null }, Alignment.Center) { Ico(Icons.Rounded.Close, Color.White) } } }
        Row(Modifier.weight(1f)) {
            Column(Modifier.width((60 * t.tall).dp).fillMaxHeight().background(t.panel).verticalScroll(rememberScrollState()).padding(vertical = 8.dp), Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) { Page.entries.forEach { p -> NavBtn(p, desk.page == p, if (p == Page.ALERTS) st.snap?.w?.open?.count { it.level == 1 } ?: 0 else 0) { desk.page = p; desk.keep() } } }
            Box(Modifier.width(1.dp).fillMaxHeight().background(t.line))
            Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) { val sn = st.snap
                if (sn == null) Txt("Calculating…", c = t.dim)
                else if (sn.data.days.isEmpty() && sn.data.txs.isEmpty() && desk.page == Page.TIMELINE && !st.canLog(st.today)) Empty(st, desk, choose)
                else when (desk.page) { Page.TIMELINE -> TimelinePage(st, desk); Page.SHEET -> SheetPage(st, desk); Page.HABITS -> HabitsPage(st, desk); Page.GOALS -> GoalsPage(st, desk); Page.MONEY -> MoneyPage(st, desk); Page.JOURNAL -> JournalPage(st, desk); Page.PATTERNS -> PatternsPage(st, desk); Page.CHARTS -> ChartsPage(st, desk); Page.ALERTS -> AlertsPage(st, desk); Page.AWARDS -> AwardsPage(st, desk); Page.SETTINGS -> SettingsPage(st, desk) } }
        }
    } }
@Composable private fun NavBtn(p: Page, on: Boolean, n: Int, f: () -> Unit) { val t = th; Column(Modifier.width((54 * t.tall).dp).background(if (on) t.accent.copy(alpha = .16f) else Color.Transparent, corner()).press(p.label, f = f).padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box { Ico(p.icon, if (on) t.accent else t.dim, 20.dp); if (n > 0) Box(Modifier.align(Alignment.TopEnd).offset(9.dp, (-4).dp).background(t.levels[1], CircleShape).padding(horizontal = 4.dp)) { Txt("$n", ty.tiny, Color.White) } }; Txt(p.label, ty.tiny, if (on) t.ink else t.dim, max = 1) } }
@Composable private fun TopBar(st: Store, desk: Desk, choose: () -> File?) { val t = th; var menu by remember { mutableStateOf(false) }; val room = LocalRoom.current
    Row(Modifier.fillMaxWidth().height((46 * t.tall).dp).background(t.panel).padding(horizontal = 14.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        if (room > 1080) Txt("Life Tracker Studio", ty.head, max = 1); if (st.demo) { Spacer(Modifier.width(8.dp)); Row(Modifier.background(t.accent.copy(alpha = .16f), corner()).padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Sample data", ty.small, t.ink); TextBtn("Close") { st.showSample(false) } } }
        Spacer(Modifier.weight(1f)); if (room < 760) IconBtn(Icons.Rounded.Search, "Go anywhere, log anything (Ctrl + K)") { desk.sheet = Sheet.COMMAND } else Row(Modifier.width((if (room < 1080) 200 * t.tall else 300 * t.tall).dp).background(t.sunk, corner()).border(1.dp, t.line, corner()).press("Command bar") { desk.sheet = Sheet.COMMAND }.padding(10.dp, 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.Search, size = 16.dp); Txt("Go anywhere, log anything", ty.small, t.dim, Modifier.weight(1f), 1); Txt("Ctrl K", ty.tiny, t.dim) }
        Spacer(Modifier.weight(1f)); IconBtn(Icons.AutoMirrored.Rounded.Undo, "Undo", st.canUndo, f = st::undo); IconBtn(Icons.AutoMirrored.Rounded.Redo, "Redo", st.canRedo, f = st::redo)
        Box { IconBtn(Icons.Rounded.Palette, "Themes") { menu = true }; if (menu) Pop({ menu = false }, end = true) { Column(Modifier.width(220.dp)) { PRESETS.forEach { p -> Row(Modifier.fillMaxWidth().press { st.pick(p) }.padding(8.dp, 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Swatch(p); Txt(p.name, if (p.name == t.name) ty.label else ty.body) } }; Rule(); Pick("More themes, and make your own", Icons.Rounded.Tune) { menu = false; desk.settings = SetTab.LOOK; desk.page = Page.SETTINGS } } } }
        if (st.canLog(st.today)) { if (room < 900) IconBtn(Icons.Rounded.Edit, "Log today (L)") { desk.log() } else TextBtn("Log today", Icons.Rounded.Edit) { desk.log() } }
        IconBtn(Icons.Rounded.FactCheck, "Review the week or month (R)") { desk.sheet = Sheet.REVIEW }
        if (desk.page == Page.TIMELINE) IconBtn(Icons.Rounded.VerticalSplit, if (desk.sideOpen) "Hide the side panel (I)" else "Show the side panel (I)", tint = if (desk.sideOpen) t.accent else t.ink) { desk.sideOpen = !desk.sideOpen; desk.keep() }
        desk.link?.let { l -> if (l.phone != null || l.trouble != null) IconBtn(if (l.trouble != null) Icons.Rounded.SyncProblem else if (l.busy) Icons.Rounded.Sync else Icons.Rounded.Smartphone, l.trouble ?: l.phone?.let { if (it.last == 0L) "${it.name}: waiting for the first sync" else "${it.name}: synced ${ago(it.last)}" } ?: "", tint = if (l.trouble != null) tone(1) else t.ink) { desk.settings = SetTab.PHONE; desk.page = Page.SETTINGS } }
        IconBtn(Icons.Rounded.Keyboard, "Keys (F1)") { desk.sheet = Sheet.KEYS }
        IconBtn(Icons.Rounded.FileOpen, "Import a phone backup") { choose()?.let(st::bringIn) }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(t.line)) }
@Composable fun Swatch(p: Theme) = Row(Modifier.size(44.dp, 22.dp).background(p.bg, corner()).border(1.dp, th.line, corner()).padding(5.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) { listOf(p.accent, p.cats[0], p.cats[1], p.cats[3]).forEach { Box(Modifier.weight(1f).fillMaxHeight().background(it)) } }
@Composable private fun Empty(st: Store, desk: Desk, choose: () -> File?) = Column(Modifier.width(520.dp), Arrangement.spacedBy(6.dp)) { val left = st.data.start - st.today; Txt(if (left == 1) "It starts tomorrow" else "It starts in $left days", ty.big); Txt("Logging opens on ${st.data.start.date().dayOfMonth} ${Fmt.month(st.data.start)}, the same day as on the phone. What you set up now counts from the first day.", c = th.dim)
    Column(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(6.dp)) { Todo("Set your goals", "What a good day looks like", st.data.goals.isNotEmpty()) { desk.page = Page.GOALS }; Todo("Pick a few habits", "Small ones work best", st.data.habitNames.any { it.name.isNotBlank() }) { desk.page = Page.HABITS }; Todo("Connect your phone", "Log on the go, look at it here", st.linked) { desk.settings = SetTab.PHONE; desk.page = Page.SETTINGS } }
    Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) { TextBtn("Open a backup", Icons.Rounded.FileOpen) { choose()?.let(st::bringIn) }; TextBtn("Look around with sample data", Icons.Rounded.Science) { st.showSample(true) } } }

@Composable private fun Todo(a: String, b: String, done: Boolean, f: () -> Unit) = Row(Modifier.fillMaxWidth().background(th.panel, corner()).border(1.dp, th.line, corner()).press(a, f = f).padding(14.dp, 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Tickbox(done); Column(Modifier.weight(1f)) { Txt(a, ty.label, if (done) th.dim else th.ink); Txt(b, ty.small, th.dim) }; Ico(Icons.AutoMirrored.Rounded.ArrowForward, size = 16.dp) }

/** Keys that work everywhere, unless you are typing. */
fun keys(e: KeyEvent, st: Store, desk: Desk, space: MutableState<Boolean>): Boolean { if (e.key == Key.Spacebar) { space.value = e.type == KeyEventType.KeyDown; return false }; if (e.type != KeyEventType.KeyDown) return false
    if (e.isCtrlPressed) return when (e.key) { Key.K, Key.P -> { desk.sheet = if (desk.sheet == Sheet.COMMAND) null else Sheet.COMMAND; true }; Key.Z -> { if (e.isShiftPressed) { if (!desk.plans.redo()) st.redo() } else if (!desk.plans.undo()) st.undo(); true }; Key.Y -> { if (!desk.plans.redo()) st.redo(); true }; else -> { val i = listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine, Key.Zero).indexOf(e.key); Page.entries.getOrNull(i)?.let { desk.page = it; desk.keep(); true } ?: false } }
    if (Typing.on && e.key != Key.F1) return false
    if (e.key == Key.L && !e.isAltPressed) { desk.log(); return true }
    if (e.key == Key.R && !e.isAltPressed) { desk.sheet = if (desk.sheet == Sheet.REVIEW) null else Sheet.REVIEW; return true }
    if (e.key == Key.F1 || e.key == Key.Slash && e.isShiftPressed) { desk.sheet = if (desk.sheet == Sheet.KEYS) null else Sheet.KEYS; return true }; if (e.key == Key.Escape && desk.sheet != null) { desk.sheet = null; return true }
    if (desk.page != Page.TIMELINE) return false; val p = desk.pick; val day = p?.last ?: st.today
    fun step(n: Int) { if (e.isShiftPressed && p != null) { desk.pick = if (p.last + n >= p.first) p.first..(p.last + n) else (p.last + n)..p.first } else desk.goTo(if (p == null) day else day + n) }
    when (e.key) { Key.DirectionLeft -> step(-1); Key.DirectionRight -> step(1); Key.DirectionUp -> step(-7); Key.DirectionDown -> step(7); Key.PageUp -> desk.panBy(-.8); Key.PageDown -> desk.panBy(.8)
        Key.Plus, Key.Equals, Key.NumPadAdd -> desk.zoomBy(.7, p?.let { (it.first + it.last + 1) / 2.0 } ?: ((desk.win.from + desk.win.to) / 2)); Key.Minus, Key.NumPadSubtract -> desk.zoomBy(1.4)
        Key.One -> desk.recent(7); Key.Two -> desk.recent(31); Key.Three -> desk.recent(92); Key.Four -> desk.recent(366); Key.Zero, Key.Five -> desk.all(); Key.T -> desk.goTo(st.today); Key.Enter, Key.NumPadEnter -> desk.log(day); Key.F -> p?.let(desk::show); Key.Escape -> if (desk.event != null) desk.event = null else if (desk.pick != null) desk.pick = null else desk.openPlan(null); Key.N -> desk.newPlan(); Key.E -> desk.newEvent(p ?: day..day); Key.I -> { desk.sideOpen = !desk.sideOpen; desk.keep() }; Key.H -> desk.held = if (desk.held == p) null else p; else -> return false }
    return true }

/** The changelog that ships with the app, newest first. */
private val NEWS by lazy { Windows::class.java.getResourceAsStream("/CHANGELOG.md")?.reader()?.readText().orEmpty().split("\n## ").drop(1).map { it.lines().let { l -> l[0].trim() to l.drop(1).filter { x -> x.startsWith("- ") }.map { x -> x.drop(2) } } } }
@Composable private fun NewsSheet(close: () -> Unit) = Over(close, Modifier.width(720.dp).heightIn(max = 640.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("What's new", ty.head, m = Modifier.weight(1f)); IconBtn(Icons.Rounded.Close, "Close", f = close) }; Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { NEWS.forEach { (v, l) -> Txt("Version $v", ty.label, th.accent, Modifier.padding(top = 10.dp)); l.forEach { x -> val (a, b) = x.split(": ", limit = 2).let { if (it.size == 2 && it[0].length < 26) it[0] to it[1].replaceFirstChar(Char::uppercase) else null to x }; if (a != null) Txt(a, ty.label); Txt(b, c = if (a != null) th.dim else th.ink) } } } }
private val KEYS = listOf(
    "Moving in time" to listOf("Wheel" to "Zoom around the pointer", "Shift + wheel" to "Move earlier or later", "Ctrl + wheel" to "Scroll the tracks", "Right-drag, Space + drag" to "Move", "+  \u2212" to "Zoom in, zoom out", "Page Up, Page Down" to "Earlier, later", "1  2  3  4  0" to "Week, month, quarter, year, everything", "T" to "Today"),
    "Choosing days" to listOf("Click" to "One day", "Drag, or Shift + click" to "Several days", "\u2190  \u2192" to "Day before, day after", "\u2191  \u2193" to "Week before, week after", "Shift + arrows" to "Make the selection longer or shorter", "F" to "Zoom to the selection", "E" to "Make an event of it", "H" to "Hold it to compare with another", "I" to "Side panel", "Esc" to "Clear the selection"),
    "Planning" to listOf("N" to "New plan", "Drag after now" to "Paint values", "Alt + drag" to "Take them away"),
    "Everywhere" to listOf("L" to "Log today", "R" to "Review the week or month", "Enter" to "Next value, or fill in the chosen day", "Ctrl + K" to "Go anywhere, log anything", "Ctrl + 1 to 0" to "Pages", "Ctrl + Z, Ctrl + Y" to "Undo, redo", "F1 or ?" to "This list"))
/** A panel in the middle, over everything. A click beside it or Escape closes it. */
@Composable fun Over(close: () -> Unit, m: Modifier = Modifier, f: @Composable ColumnScope.() -> Unit) { val t = th; Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (t.dark) .55f else .35f)).pointerInput(Unit) { detectTapGestures { close() } }, Alignment.Center) {
    Column(m.shadow(24.dp, corner()).background(t.panel, corner()).border(1.dp, t.line, corner()).pointerInput(Unit) { detectTapGestures { } }.padding(22.dp), content = f) } }
@Composable private fun KeySheet(close: () -> Unit) = Over(close, Modifier.padding(16.dp).widthIn(max = 1240.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("Keys and mouse", ty.head, m = Modifier.weight(1f)); IconBtn(Icons.Rounded.Close, "Close", f = close) }
    @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.verticalScroll(rememberScrollState()).padding(top = 12.dp), Arrangement.spacedBy(28.dp), Arrangement.spacedBy(20.dp)) { KEYS.forEach { (h, l) -> Column(verticalArrangement = Arrangement.spacedBy(7.dp)) { Txt(h, ty.label, th.accent); l.forEach { (k, d) -> Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.width((130 * th.tall).dp)) { Txt(k, ty.small, m = Modifier.background(th.sunk, corner()).padding(7.dp, 3.dp)) }; Txt(d, ty.small, th.dim, Modifier.width((140 * th.tall).dp)) } } } } } }
