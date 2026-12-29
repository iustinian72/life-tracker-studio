package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*

class Cmd(val text: String, val note: String, val icon: ImageVector, val run: () -> Unit)

/** How well [q] fits [s]: 0 not at all, more is better. Starts of words count most, then any part, then letters in order. */
fun fits(q: String, s: String): Int { val a = q.trim().lowercase(); val b = s.lowercase(); if (a.isEmpty()) return 1; if (b == a) return 100; if (b.startsWith(a)) return 80; if (b.split(' ', '&', '-').any { it.startsWith(a) }) return 60; if (a in b) return 40; if (a.length < 3) return 0
    var i = 0; b.forEach { if (i < a.length && it == a[i]) i++ }; return if (i == a.length) 10 else 0 }

/** In English or as it is shown. */ fun either(q: String, s: String) = maxOf(fits(q, s), if (Speech.ro) fits(Speech.plain(q), Speech.plain(Speech.say(s))) else 0)

/** The category a purchase most likely belongs to: the one you gave the same words before, else one that sounds like them. */
fun guessCategory(a: AppData, note: String): String { val n = note.trim().lowercase(); a.txs.asReversed().firstOrNull { it.type == "Expense" && it.note.trim().lowercase() == n && it.category.isNotBlank() }?.let { return it.category }
    return a.categories.firstOrNull { c -> n.split(' ').any { w -> w.length > 3 && c.lowercase().split(' ').any { it.startsWith(w) } } } ?: guessCat(note, a).let { g -> if (g != "Other" && g != a.categories.lastOrNull()) g else a.categories.firstOrNull { c -> HINT[c]?.split(' ')?.any { it in Speech.plain(n).split(' ') } == true } ?: g } }
private val HINT = mapOf("Food & groceries" to "food groceries milk bread supermarket lidl kaufland mega profi auchan carrefour penny paine lapte alimente mancare piata legume fructe", "Eating out" to "lunch dinner coffee pizza burger restaurant snack kebab pranz cina cafea shaorma covrig", "Transport" to "bus metro taxi uber bolt train fuel ticket autobuz metrou tren benzina motorina bilet", "Fun & going out" to "cinema movie concert game party bar film concert petrecere joc bere", "Clothes" to "shirt shoes jeans jacket tricou pantofi blugi geaca haine", "Health & sport" to "pharmacy doctor gym farmacie medicament sala dentist", "Tech" to "cable charger phone cablu incarcator telefon casti", "Gifts" to "gift present cadou flori", "School" to "book notebook pen carte caiet pix rechizite")

private val MONEY = listOf("Can I afford it?" to (MoneyTab.OVERVIEW to Icons.Rounded.QuestionAnswer), "Plan the month" to (MoneyTab.BUDGETS to Icons.Rounded.PieChart), "Bills and subscriptions" to (MoneyTab.BILLS to Icons.Rounded.Autorenew), "Wish list and loans" to (MoneyTab.POTS to Icons.Rounded.Savings), "Money check-in" to (MoneyTab.NET to Icons.Rounded.AccountBalance), "Bank statement" to (MoneyTab.LOG to Icons.Rounded.UploadFile))
private val WORDS = mapOf("bed" to S.BED, "bedtime" to S.BED, "wake" to S.WAKE, "woke" to S.WAKE, "gym" to S.EXER, "km" to S.RUN, "run" to S.RUN, "kcal" to S.KCAL, "study" to S.OUTSIDE, "social" to S.SOCIAL, "prod" to S.PROD, "culcare" to S.BED, "trezire" to S.WAKE, "sala" to S.EXER, "alergare" to S.RUN, "calorii" to S.KCAL, "studiu" to S.OUTSIDE, "apa" to S.WATER, "pasi" to S.STEPS, "stare" to S.MOOD, "greutate" to S.WEIGHT)
/** What the words mean as something to log: "mood 8", "bed 23:30", "35 lunch", "tick reading". Best first, with how well it fits. */
fun entries(q: String, d: Int, st: Store): List<Pair<Int, Cmd>> { val a = st.data; val out = ArrayList<Pair<Int, Cmd>>(); val whenText = if (d == st.today) "today" else Fmt.wdm(d); if (q.isBlank()) return out
    // "mood 8", "bed 23:30", "steps 9000 yesterday"
    if (st.canLog(d)) Regex("""(.+?)\s+(\S+)""").matchEntire(q)?.let { m -> val (n, v) = m.destructured; val s = WORDS[Speech.plain(n)]
        fields(a).map { f -> (if (f.stat == s && f.kind != Kind.RUN) 100 else either(n, f.label)) to f }.filter { it.first >= 40 && f(it.second, v) }.sortedByDescending { it.first }.take(3).forEach { (k, f) -> val x = f.read(v)!!; out += (120 + k) to Cmd("Log ${f.label.substringBefore(',').lowercase()} ${f.say(x)}", whenText, f.icon) { st.setDay(d) { f.set(it, x) } } } }
    // "35 lunch", "spent 35 lunch"
    if (st.canLog(d) && a.on(Cat.FIN) && Parse.date(q, st.today) == null) Regex("""(?:spent |paid |bought |am dat |plătit |platit |cheltuit )?(\d+(?:[.,]\d{1,2})?)(?: ?lei)?(?: (?:on |for |pe |pentru )?(.+))?""", RegexOption.IGNORE_CASE).matchEntire(q)?.let { m -> val v = m.groupValues[1].replace(',', '.').toDouble(); val note = m.groupValues[2].trim(); val c = guessCategory(a, note)
        if (v > 0 && (note.isNotEmpty() || q.lowercase().startsWith("spent") || q.lowercase().let { x -> listOf("paid", "am dat", "pl", "cheltuit").any(x::startsWith) })) out += 150 to Cmd("Spent ${Fmt.stat(S.SPENT, v)}${if (note.isEmpty()) "" else " on $note"}", "$c, $whenText", Icons.Rounded.ShoppingCart) { st.edit { it.copy(txs = it.txs + Tx(date = d, amount = v, category = c, note = note)) } } }
    habitsOn(a, d).forEach { h -> val on = h in st.day(d).habits; val c = Cmd("${if (on) "Untick" else "Tick"} ${a.habitName(h, d)}", "Habit, $whenText", Icons.Rounded.CheckBox) { st.setDay(d) { it.copy(habits = if (on) it.habits - h else it.habits + h) } }; val f = either(q, c.text); if (f >= 40 && st.canLog(d)) out += f + 6 to c }
    return out.sortedByDescending { it.first } }

/** What the words typed in the command bar can do, best first. */
fun commands(q0: String, st: Store, desk: Desk): List<Cmd> { val a = st.data; val out = ArrayList<Pair<Int, Cmd>>(); var q = q0.trim(); var d = st.today; if (q.isEmpty()) d = desk.pick?.takeIf { it.first == it.last && st.canLog(it.first) }?.first ?: st.today
    for ((w, n) in listOf(" yesterday" to 1, " today" to 0, " ieri" to 1, " azi" to 0)) if (q.lowercase().endsWith(w)) { q = q.dropLast(w.length); d = st.today - n }
    val whenText = if (d == st.today) "today" else Fmt.wdm(d)
    fun add(k: Int, c: Cmd) { val f = either(q, c.text); if (f > 0) out += (f + k) to c }
    entries(q, d, st).forEach { (k, c) -> out += k to Cmd(c.text, "${c.note}, opens the log", c.icon) { desk.typed = q0.trim(); desk.log(d) } }
    if (a.on(Cat.FIN)) { Regex("""(?:(?:can i )?afford|îmi permit|imi permit) (\d+(?:[.,]\d{1,2})?)(?: ?lei)?""", RegexOption.IGNORE_CASE).matchEntire(q)?.let { m -> val v = m.groupValues[1].replace(',', '.').toDouble(); if (v > 0) st.snap?.plan?.afford(v)?.let { r -> out += 160 to Cmd(r.title, r.text, Icons.Rounded.QuestionAnswer) { st.mark("afford"); desk.page = Page.MONEY; desk.money = MoneyTab.OVERVIEW } } }
        if (q.isNotEmpty()) MONEY.forEach { (n, x) -> add(5, Cmd(n, "Money", x.second) { desk.page = Page.MONEY; desk.money = x.first }) } }
    if (q.isNotEmpty()) Parse.date(q, st.today)?.let { x -> out += 110 to Cmd("Go to ${Fmt.wdm(x)} ${x.date().year}", "Timeline", Icons.Rounded.CalendarMonth) { desk.page = Page.TIMELINE; desk.goTo(x) } }
    (ROOMS + TRENDS.drop(1) + Page.PROFILE).forEachIndexed { i, p -> add(12, Cmd(p.label, if (i < 10) "Page, Ctrl + ${(i + 1) % 10}" else "Page", p.icon) { desk.page = p; desk.keep() }) }
    if (q.isNotEmpty()) { st.shelf?.let { sh -> sh.keys.mapNotNull { sh[it] }.forEach { s -> val on = desk.lanes.any { it.key == s.key }; add(4, Cmd(s.label, if (on) "Hide this track" else "Show this track", Icons.AutoMirrored.Rounded.ShowChart) { desk.page = Page.TIMELINE; desk.toggle(s.key) }) } }
        a.events.forEach { e -> add(5, Cmd(e.title, "Event, ${Fmt.date(e.start)}", Icons.Rounded.EventNote) { desk.page = Page.TIMELINE; val r = e.start..(e.end ?: st.today).coerceAtLeast(e.start); desk.show(r); desk.openEvent(e); desk.pick = r }) }
        (PRESETS + st.themes + PHONE_THEMES).forEach { t -> add(0, Cmd("Theme ${t.name}", "Look", Icons.Rounded.Palette) { st.pick(t) }) } }
    listOf(Cmd("Your year in pictures", "Any year or month as a story", Icons.Rounded.AutoStories) { desk.sheet = Sheet.REEL }, Cmd("Review the week or month", "R", Icons.Rounded.FactCheck) { desk.sheet = Sheet.REVIEW }, Cmd("Log today", "L", Icons.Rounded.Edit) { desk.log() }, Cmd("New plan", "Paint the coming weeks", Icons.Rounded.Route) { desk.newPlan() }, Cmd("New event", "From the selected days", Icons.Rounded.EventNote) { desk.page = Page.TIMELINE; desk.newEvent(desk.pick ?: st.today..st.today) }, Cmd("Show everything", "Timeline", Icons.Rounded.ZoomOutMap) { desk.page = Page.TIMELINE; desk.all() }, Cmd("Last 30 days", "Timeline", Icons.Rounded.DateRange) { desk.page = Page.TIMELINE; desk.recent(30) },
        Cmd("Guide", "What everything is for", Icons.AutoMirrored.Rounded.MenuBook) { desk.sheet = Sheet.GUIDE }, Cmd("Ask your own days", "Charts", Icons.Rounded.QuestionAnswer) { visit(desk, "ask") }, Cmd("Throw the ball for ${st.pet.name}", "Fetch", Icons.Rounded.Pets) { desk.pup?.let { p -> p.throwBall(androidx.compose.ui.geometry.Offset(p.x + p.w, p.y - p.h)) } },
        Cmd("Throw ${st.pet.name} through the room", "Launch", Icons.Rounded.RocketLaunch) { desk.pup?.launch() }, Cmd("Let the wheel decide", "For small choices", Icons.Rounded.Casino) { desk.sheet = Sheet.DECIDE }, Cmd("One minute of breathing", "A pause", Icons.Rounded.Air) { desk.sheet = Sheet.BREATHE }, Cmd("Add a friend", "Profile", Icons.Rounded.PersonAdd) { desk.page = Page.PROFILE }, Cmd("Effects on or off", "Settings", Icons.Rounded.AutoAwesome) { desk.settings = SetTab.FX; desk.page = Page.SETTINGS }, Cmd("Panels for the desktop", "Settings", Icons.Rounded.Widgets) { desk.settings = SetTab.BITS; desk.page = Page.SETTINGS }, Cmd("Reset or start over", "Settings", Icons.Rounded.RestartAlt) { desk.settings = SetTab.RESET; desk.page = Page.SETTINGS }, Cmd("Save this page as a picture", "PNG", Icons.Rounded.PhotoCamera) { desk.shoot++ }, Cmd("Finish the day", "The big show", Icons.Rounded.DoneAll) { desk.log(); desk.finale(st, st.today) },
        Cmd("Keys and mouse", "F1", Icons.Rounded.Keyboard) { desk.sheet = Sheet.KEYS }, Cmd(if (st.demo) "Close sample data" else "Show sample data", "Never mixes with yours", Icons.Rounded.Science) { st.showSample(!st.demo) }, Cmd("Connect a phone", "Settings", Icons.Rounded.PhonelinkSetup) { desk.settings = SetTab.PHONE; desk.page = Page.SETTINGS }, Cmd("Undo", "Ctrl + Z", Icons.AutoMirrored.Rounded.Undo) { st.undo() }, Cmd("Redo", "Ctrl + Y", Icons.AutoMirrored.Rounded.Redo) { st.redo() }).forEach { add(2, it) }
    st.snap?.w?.open?.forEach { a -> add(1, Cmd(a.detail!!, "Alert, ${a.name}", Icons.Rounded.NotificationsActive) { see(a, st, desk) }) }
    (READY + desk.layouts).forEach { l -> add(2, Cmd("Layout ${l.name}", "Timeline", Icons.Rounded.Bookmarks) { desk.use(l) }) }
    desk.plans.list.forEach { b -> add(3, Cmd(b.name, "Plan", Icons.Rounded.Route) { desk.page = Page.TIMELINE; desk.openPlan(b.id) }) }
    return out.sortedByDescending { it.first }.map { it.second }.distinctBy { it.text to it.note }.take(9) }
private fun f(x: DayField, v: String) = x.wrong(v) == null && x.read(v) != null

@Composable fun CommandBar(st: Store, desk: Desk, close: () -> Unit) { var q by remember { mutableStateOf("") }; val l = remember(q, st.data) { commands(q, st, desk) }; var at by remember(q) { mutableStateOf(0) }; val t = th
    fun go(c: Cmd) { close(); c.run() }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (t.dark) .45f else .25f)).pointerInput(Unit) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(); if (e.type == PointerEventType.Press && !e.changes.first().isConsumed) close() } } }, Alignment.TopCenter) {
        Column(Modifier.padding(top = if (narrow) 20.dp else 90.dp, start = 12.dp, end = 12.dp).widthIn(max = (620 * t.tall).dp).shadow(30.dp, corner()).background(t.panel, corner()).pane().pointerInput(Unit) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(); if (e.type == PointerEventType.Press) e.changes.forEach { it.consume() } } } }
            .onPreviewKeyEvent { e -> if (e.type != KeyEventType.KeyDown) false else when (e.key) { Key.DirectionDown -> { at = (at + 1).coerceAtMost(l.size - 1); true }; Key.DirectionUp -> { at = (at - 1).coerceAtLeast(0); true }; Key.Enter, Key.NumPadEnter -> { l.getOrNull(at)?.let(::go); true }; Key.Escape -> { close(); true }; else -> false } }.padding(8.dp)) {
            Field(q, "Go anywhere: a page, a day like 12 March, or what to log, like mood 8", Modifier.fillMaxWidth(), Icons.Rounded.Search, ty.body, focus = true) { q = it }
            Spacer(Modifier.height(6.dp)); if (l.isEmpty()) Txt("Nothing fits those words.", c = t.dim, m = Modifier.padding(10.dp))
            l.forEachIndexed { i, c -> Row(Modifier.fillMaxWidth().background(if (i == at) t.accent.copy(alpha = .18f) else Color.Transparent, corner()).press { go(c) }.padding(10.dp, 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Ico(c.icon, if (i == at) t.accent else t.dim); Txt(c.text, m = Modifier.weight(1f), max = 1); Txt(c.note, ty.small, t.dim, max = 1) } } } } }
