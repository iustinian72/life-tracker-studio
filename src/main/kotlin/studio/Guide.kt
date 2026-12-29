package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.*

/** One thing the app can do: what it is for, how it works, and a button that goes there. */
class Lesson(val name: String, val icon: ImageVector, val lines: List<String>, val go: String, val open: (Store, Desk) -> Unit)
private fun to(p: Page): (Store, Desk) -> Unit = { _, d -> d.sheet = null; d.page = p }
val GUIDE: List<Pair<String, List<Lesson>>> = listOf(
    "Every day" to listOf(
        Lesson("Log", Icons.Rounded.EditNote, listOf("The one place where a day goes in. Everything else in the app only leads here.", "Type it the way you would say it: 35 lunch, mood 8, bed 23:30, steps 9000. Enter logs it.", "Or go down the cards. Enter jumps to the next value. Leave out what you don't know: a blank is skipped, never counted as zero.", "The table is for many days at once. Paste from Excel, or fill a column down."), "Open the log") { _, d -> d.log() },
        Lesson("Money", Icons.Rounded.Payments, listOf("Safe to spend today is what's left after bills, savings and the days still to come.", "Budgets, bills, pots, wishes, net worth and charts each have a tab. New purchases go in on the Log page.", "A bank statement in CSV can be read in the Money log tab. Doubles are found and left out."), "Open Money", to(Page.MONEY)),
        Lesson("Today", Icons.Rounded.WbSunny, listOf("How the day is going, what stands out, and a guess about tomorrow. A click on any card opens what is behind it."), "Open Today", to(Page.TODAY)),
        Lesson("Journal", Icons.Rounded.AutoStories, listOf("Read your days again. Words with # in front become tags, and each tag shows how those days felt.", "Writing happens on the Log page, next to everything else about that day."), "Open the journal", to(Page.JOURNAL))),
    "Find out what helps you" to listOf(
        Lesson("Laboratory", Icons.Rounded.Science, listOf("Pick one change and one thing to watch. Chance decides which days are on, so good weeks can't take the credit.", "Before you start, the curve shows how large a change your plan can find.", "The answer stays sealed until the last day. Then you open it and see how often chance alone would do the same."), "Open the laboratory", to(Page.LAB)),
        Lesson("Ask your own days", Icons.Rounded.QuestionAnswer, listOf("Build a question like: how is my mood on days with 7 hours of sleep or more?", "You get both averages, every day as a dot, and how likely it is to be luck."), "Ask something") { _, d -> visit(d, "ask") },
        Lesson("Patterns", Icons.Rounded.Hub, listOf("What rises and falls together in your days. Only links that chance rarely makes are shown.", "Which comes first tells you if one thing says something about the next day of the other."), "Open Patterns", to(Page.PATTERNS)),
        Lesson("Charts", Icons.Rounded.Insights, listOf("Every stat against every other, a calendar of each, the sleep clock, the spread, the terrain and where money flows."), "Open Charts") { _, d -> d.sheet = null; d.chart = ChartTab.MATRIX; d.page = Page.CHARTS }),
    "Look back and ahead" to listOf(
        Lesson("Timeline", Icons.Rounded.ViewTimeline, listOf("All your tracks on one line. Turn the wheel to zoom, drag to move, drag on a track to select days.", "Paint a plan into the coming weeks and see later how close you came.", "Events, such as a trip or exams, show what changed before, during and after."), "Open the timeline", to(Page.TIMELINE)),
        Lesson("Forecasts", Icons.Rounded.AutoGraph, listOf("A guess about tomorrow with a range that should hold on 8 of 10 days. It grows with every day ahead.", "You see how often it was right so far. If it was right less often than promised, the range gets wider by itself.", "An event that is coming counts with what its kind did to you before."), "Open Today", to(Page.TODAY)),
        Lesson("Habits", Icons.Rounded.CheckBox, listOf("Streaks, strength and the best weekday of each habit. Strength falls slowly after a missed day, it doesn't start over."), "Open Habits", to(Page.HABITS)),
        Lesson("Goals", Icons.Rounded.Flag, listOf("What a good day means to you. A change never touches older days.", "Under some goals you see what studies recommend, and what you need to eat to keep your weight."), "Open Goals", to(Page.GOALS)),
        Lesson("Your year in pictures", Icons.Rounded.AutoStories, listOf("Any year or month as a story of ten pictures you can save."), "Play it") { _, d -> d.sheet = Sheet.REEL },
        Lesson("Review", Icons.Rounded.FactCheck, listOf("Ten minutes at the end of a week or month: what went well, what didn't, and one thing to change."), "Start a review") { _, d -> d.sheet = Sheet.REVIEW }),
    "On this PC" to listOf(
        Lesson("Tsar and Jenica", Icons.Rounded.Pets, listOf("A borzoi who reads, and a cat who doesn't. One of them walks over your pages, sits on cards and says what they noticed.", "Click to hear something. Stroke with the mouse, carry by dragging, and right click for the ball, a trick or a swap. Jenica can turn into bread.", "Too lively? Right click, and they stay in their corner or leave.", "Under Settings, This app, they can also walk over the taskbar while the window is closed."), "Call them") { st, d -> d.sheet = null; d.roam = Roam.FREE; st.flag("tsar", Roam.FREE.name); d.pup?.perform() },
        Lesson("PC time and focus", Icons.Rounded.Computer, listOf("Counts the time you use this PC, by program. Nothing is sent anywhere.", "The focus timer works in rounds of 25 minutes, or any length you like, and adds them to your study time."), "Open PC time", to(Page.PC)),
        Lesson("Your phone", Icons.Rounded.Smartphone, listOf("Pair it once with a code. After that both sides stay the same whenever they are on the same Wi-Fi."), "Connect a phone") { _, d -> d.sheet = null; d.settings = SetTab.PHONE; d.page = Page.SETTINGS },
        Lesson("Alerts and awards", Icons.Rounded.NotificationsActive, listOf("Alerts say what needs a look and what to do about it. Awards are small jokes for real progress."), "Open Alerts", to(Page.ALERTS)),
        Lesson("Backups", Icons.Rounded.SaveAlt, listOf("A copy is kept every day. You can lock your own copies with a password and put them anywhere."), "Open backups") { _, d -> d.sheet = null; d.settings = SetTab.DATA; d.page = Page.SETTINGS },
        Lesson("Themes", Icons.Rounded.Palette, listOf("More than 40, and an editor that builds one from a single colour."), "Change the look") { _, d -> d.sheet = null; d.settings = SetTab.LOOK; d.page = Page.SETTINGS },
        Lesson("Keyboard", Icons.Rounded.Keyboard, listOf("Ctrl + K goes anywhere. L logs, R reviews, F1 lists every key."), "Show the keys") { _, d -> d.sheet = Sheet.KEYS }))

@OptIn(ExperimentalLayoutApi::class) @Composable fun GuideSheet(st: Store, desk: Desk, close: () -> Unit) = Over(close, Modifier.padding(20.dp).widthIn(max = (1180 * th.tall).dp).fillMaxHeight(.92f)) { val t = th; var q by remember { mutableStateOf("") }; val s = rememberScrollState(); val rest = sitting(true)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) { PetArt(rest, 2.dp); Column(Modifier.weight(1f)) { Txt("Guide", ty.big); Txt("What everything is for. Each button takes you there.", c = t.dim) }; Field(q, "Find", Modifier.width((210 * t.tall).dp), Icons.Rounded.Search) { q = it }; IconBtn(Icons.Rounded.Close, "Close", f = close) }
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = 14.dp).verticalScroll(s), Arrangement.spacedBy(18.dp)) { val w = Speech.plain(q.trim()); var any = false; GUIDE.forEach { (h, l) -> val hit = l.filter { x -> w.isEmpty() || (listOf(x.name) + x.lines).any { w in Speech.plain(Speech.say(it)) } }; if (hit.isNotEmpty()) { any = true; Txt(h, ty.head, t.accent); val per = if (LocalRoom.current >= 1150) 3 else if (LocalRoom.current >= 760) 2 else 1
            hit.chunked(per).forEach { r -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(14.dp)) { r.forEach { x -> Column(Modifier.weight(1f).fillMaxHeight().background(t.ink.copy(alpha = .05f), corner()).padding(18.dp, 15.dp), Arrangement.spacedBy(8.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Ico(x.icon, t.accent, 21.dp); Txt(x.name, ty.title) }; x.lines.forEach { Txt(it, c = t.dim) }; Spacer(Modifier.weight(1f)); TextBtn(x.go, Icons.AutoMirrored.Rounded.ArrowForward) { x.open(st, desk) } } }; repeat(per - r.size) { Spacer(Modifier.weight(1f)) } } } } }; if (!any) Txt("Nothing about that. Try a shorter word.", c = t.dim) } }
