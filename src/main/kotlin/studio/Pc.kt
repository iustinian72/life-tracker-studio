package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import org.json.*
import java.io.File
import java.time.*
import kotlin.math.*

/** One day on this PC: seconds of use in every hour, and in every program. */
class PcDay(val hours: IntArray = IntArray(24), val apps: MutableMap<String, Int> = HashMap()) { val total get() = hours.sum() }
/** What a program is for: 1 helps, -1 distracts, 0 neither. A first guess; every one can be changed. */
fun guessKind(app: String): Int { val w = app.lowercase().split(Regex("[^\\p{L}\\d]+")).filter { it.isNotEmpty() }; fun any(l: Set<String>) = w.any { it in l }
    return if (any(HELPS)) 1 else if (any(DISTRACTS)) -1 else 0 }
/** Whole words of a program's name: "Password Manager" is not Word. */
private val HELPS = "code studio idea intellij pycharm webstorm word winword excel powerpoint powerpnt onenote notion obsidian acrobat terminal windowsterminal powershell pwsh latex texstudio matlab geogebra anki claude chatgpt figma blender teams zoom writer calc libreoffice eclipse arduino autocad fusion360 rstudio jupyter overleaf zotero notepad cursor sublime".split(' ').toSet()
private val DISTRACTS = "steam steamwebhelper game games epic epicgameslauncher riot valorant league minecraft roblox robloxplayerbeta netflix tiktok instagram twitch fortnite battle overwatch dota2 cs2 genshinimpact facebook reddit".split(' ').toSet()

/**
 * Time on this PC, measured by itself when it is switched on. Counts while mouse or keyboard were used in the last three minutes.
 * Which program was in front stays in one file on this PC. It is never synced. Only the minutes of the day go into the log, unless you typed them yourself.
 */
class PcTime(private val st: Store, private val scope: CoroutineScope) : AutoCloseable { private val file = File(st.home, "pc-time.json"); private val real = HashMap<Int, PcDay>(); private val auto = HashMap<Int, Int>(); private val kinds = HashMap<String, Int>(); private var watching: Job? = null; private var last = 0L; private var kept = 0L; private var pushed = 0L
    /** Goes up when there is something new to draw. */ var turn by mutableStateOf(0); private set
    var on by mutableStateOf(st.flag("pctime") == "1"); private set
    val able get() = Watch.able
    init { runCatching { if (file.exists()) read(JSONObject(file.readText())) }; if (on) start() }
    private fun read(o: JSONObject) { o.optJSONObject("days")?.let { d -> d.keys().forEach { k -> val x = d.getJSONObject(k); val h = x.getJSONArray("h"); real[k.toInt()] = PcDay(IntArray(24) { h.getInt(it) }, HashMap<String, Int>().also { m -> x.getJSONObject("a").let { a -> a.keys().forEach { n -> m[n] = a.getInt(n) } } }) } }; o.optJSONObject("auto")?.let { a -> a.keys().forEach { auto[it.toInt()] = a.getInt(it) } }; o.optJSONObject("kinds")?.let { a -> a.keys().forEach { kinds[it] = a.getInt(it) } } }
    /** Forgets everything it measured, and stops measuring. */ @Synchronized fun blank() { real.clear(); auto.clear(); kinds.clear(); if (on) switch(false); runCatching { file.delete() }; turn++ }
    @Synchronized fun keep() { val o = JSONObject().put("days", JSONObject().apply { real.filterKeys { it > st.today - 800 }.forEach { (d, x) -> put("$d", JSONObject().put("h", JSONArray(x.hours.toList())).put("a", JSONObject(x.apps as Map<*, *>))) } }).put("auto", JSONObject(auto.mapKeys { "${it.key}" })).put("kinds", JSONObject(kinds as Map<*, *>)); runCatching { val t = File(file.path + ".tmp"); t.writeText(o.toString()); java.nio.file.Files.move(t.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING) } }
    fun switch(x: Boolean) { on = x; st.flag("pctime", if (x) "1" else "0"); if (x) start() else stop() }
    private fun start() { if (!able || watching?.isActive == true) return; watching = scope.launch(Dispatchers.IO) { while (true) { Watch.look()?.let { (idle, app) -> feed("$idle\t$app\t") }; delay(5000) } } }
    private fun stop() { watching?.cancel(); watching = null; last = 0; keep() }
    /** One look: seconds without input, program, its full name. */
    @Synchronized fun feed(line: String, now: LocalDateTime = LocalDateTime.now(), ms: Long = System.currentTimeMillis()) { val p = line.split('\t'); val idle = p[0].toLongOrNull() ?: return; val step = if (last == 0L) 5 else ((ms - last) / 1000).toInt().coerceIn(0, 15); last = ms; val name = p.getOrNull(1).orEmpty(); if (idle > 180 || name.isEmpty() || name in listOf("LockApp", "LogonUI", "SearchHost", "SearchApp")) return; val app = p.getOrNull(2)?.takeIf { it.isNotBlank() && it.length < 60 } ?: name.replaceFirstChar(Char::uppercase); val d = now.toLocalDate().toEpochDay().toInt()
        val x = real.getOrPut(d) { PcDay() }; x.hours[now.hour] = min(3600, x.hours[now.hour] + step); x.apps[app] = (x.apps[app] ?: 0) + step; if (ms - kept > 60_000) { kept = ms; keep(); scope.launch { turn++ } }; if (ms - pushed > 300_000) { pushed = ms; push(d) } }
    /** Puts the minutes into the log. A value somebody typed is left alone. */
    fun push(d: Int = st.today) { val m = (real[d]?.total ?: return) / 60; if (m < 1) return; scope.launch { if (st.demo || !st.canLog(d)) return@launch; val was = st.day(d).pc; if (was == null || was == auto[d]) { auto[d] = m; st.fill(d) { it.copy(pc = m) } } } }
    fun kind(app: String) = kinds[app] ?: guessKind(app)
    fun sort(app: String, k: Int) { kinds[app] = k; turn++; keep() }
    fun forget() { real.clear(); auto.clear(); keep(); turn++ }
    private val made by lazy { sample(st.today) }
    fun day(d: Int): PcDay? = if (st.demo) made[d] else synchronized(this) { real[d] }
    val any get() = st.demo || real.isNotEmpty()
    override fun close() { if (on) { push(); keep() }; watching?.cancel() }
    companion object { /** Made-up days for the sample data. */ fun sample(today: Int): Map<Int, PcDay> = (today - 60..today).associateWith { d -> val r = java.util.Random(d * 7L); val free = Fmt.wd(d) >= 6; val h = IntArray(24) { if (it < 8 || it > 23) 0 else { val k = (if (it in 9..14 && !free) .15 else if (it in 16..21) .75 else .35) + r.nextGaussian() * .22; (k.coerceIn(0.0, 1.0) * 3600).toInt() } }; val t = h.sum(); val w = listOf("Google Chrome" to 30, "Visual Studio Code" to 22, "Microsoft Word" to 14, "Spotify" to 7, "Discord" to 9, "Steam" to if (free) 26 else 8, "File Explorer" to 3).map { (n, x) -> n to x * (.5 + r.nextDouble()) }; val s = w.sumOf { it.second }; PcDay(h, w.associate { (n, x) -> n to (t * x / s).toInt() }.toMutableMap()) } } }

/** What the timer is doing. */
enum class Phase(val label: String) { WORK("Focus"), SHORT("Short break"), LONG("Long break") }
/** Minutes of work, short and long breaks, and how many rounds make a set. */
data class Pomo(val work: Int = 25, val short: Int = 5, val long: Int = 15, val rounds: Int = 4, /** The next part starts by itself. */ val auto: Boolean = true) { fun of(p: Phase) = when (p) { Phase.WORK -> work; Phase.SHORT -> short; Phase.LONG -> long }
    companion object { fun of(s: String?): Pomo { val l = s?.split(",")?.mapNotNull { it.trim().toIntOrNull() }.orEmpty(); return if (l.size < 5) Pomo() else Pomo(l[0].coerceIn(5, 120), l[1].coerceIn(1, 30), l[2].coerceIn(5, 60), l[3].coerceIn(2, 8), l[4] == 1) } }
    override fun toString() = "$work,$short,$long,$rounds,${if (auto) 1 else 0}" }
/**
 * A stretch of undisturbed work, alone or in rounds with breaks between them. Only work counts, and it is added to the day's study time.
 * It counts the time that really passed: after the PC slept, or the clock was changed, it waits instead of claiming work nobody did. A closed app finds its timer again.
 */
class Focus(private val st: Store) { var pomo by mutableStateOf(Pomo.of(st.flag("pomo"))); private set
    var phase by mutableStateOf(Phase.WORK); private set; var round by mutableStateOf(1); private set; /** In rounds, or one single stretch. */ var rounds by mutableStateOf(false); private set
    var total by mutableStateOf(0); private set
    /** Seconds left. */ var left by mutableStateOf(0); private set
    /** Waits for you: paused, or before the next part. */ var paused by mutableStateOf(false); private set
    /** Rounds finished today. */ var today by mutableStateOf(0); private set
    private var ms = 0L; private var last = 0L; private var kept = 0; private var day = 0; val on get() = total > 0; val fresh get() = left == total * 60
    /** Called when a part ends: what ended, its minutes, and what comes next, if anything does. */ var done: (Phase, Int, Phase?) -> Unit = { _, _, _ -> }
    init { st.flag("focusDay")?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 2 && it[0] == st.today }?.let { today = it[1]; day = it[0] }
        runCatching { st.flag("focus")?.takeIf { it.isNotEmpty() }?.let { JSONObject(it) }?.let { o -> val t = o.getInt("t"); val l = o.getInt("l"); if (t in 1..240 && l in 1..t * 60) { phase = Phase.valueOf(o.getString("p")); round = o.getInt("r").coerceIn(1, 8); rounds = o.getBoolean("m"); total = t; left = l; ms = l * 1000L; paused = true } } } }
    private fun keep() { kept = left; st.flag("focus", if (!on) "" else JSONObject().put("t", total).put("l", left).put("p", phase.name).put("r", round).put("m", rounds).toString()) }
    fun set(p: Pomo) { pomo = Pomo.of("$p"); st.flag("pomo", "$pomo") }
    private fun part(p: Phase, minutes: Int, wait: Boolean, now: Long) { phase = p; total = minutes; left = minutes * 60; ms = left * 1000L; last = now; paused = wait; keep() }
    /** One stretch of work without rounds. */
    fun start(minutes: Int, now: Long = System.currentTimeMillis()) { rounds = false; round = 1; part(Phase.WORK, minutes.coerceIn(1, 240), false, now) }
    fun startRounds(now: Long = System.currentTimeMillis()) { rounds = true; round = 1; part(Phase.WORK, pomo.work, false, now) }
    fun pause() { if (on) { paused = true; keep() } }
    fun go(now: Long = System.currentTimeMillis()) { if (on) { paused = false; last = now } }
    /** Minutes of work so far in this part. */ val worked get() = if (on && phase == Phase.WORK) (total * 60 - left) / 60 else 0
    /** Ends everything. The minutes already worked count, unless you say no. */
    fun stop(count: Boolean = false) { if (count) credit(worked); total = 0; left = 0; ms = 0; paused = false; keep() }
    fun skip(now: Long = System.currentTimeMillis()) { if (!on) return; if (phase == Phase.WORK) credit(worked); val n = next(); if (n == null) stop() else { if (phase != Phase.WORK) round++; part(n, pomo.of(n), false, now) } }
    private fun next(): Phase? = if (!rounds || phase == Phase.LONG) null else if (phase == Phase.SHORT) Phase.WORK else if (round >= pomo.rounds) Phase.LONG else Phase.SHORT
    private fun credit(m: Int) { if (m > 0 && st.canLog(st.today)) st.setDay(st.today) { it.copy(outside = min(1439, (it.outside ?: 0) + m)) } }
    fun tick(now: Long = System.currentTimeMillis()) { if (!on || paused) return; val d = now - last; last = now; if (d < 0) return; if (d > 90_000) { pause(); return }; ms -= d; left = max(0L, (ms + 999) / 1000).toInt(); if (left > 0) { if (kept - left >= 20) keep(); return }
        val was = phase; val m = total; if (was == Phase.WORK) { credit(m); today = if (day == st.today) today + 1 else 1; day = st.today; st.flag("focusDay", "${st.today},$today") }
        val n = next(); if (n == null) stop() else { if (was != Phase.WORK) round++; part(n, pomo.of(n), !pomo.auto, now) }; done(was, m, n) }
    val clock get() = if (left >= 3600) "%d:%02d:%02d".format(left / 3600, left / 60 % 60, left % 60) else "%d:%02d".format(left / 60, left % 60)
    val name get() = if (rounds && phase == Phase.WORK) "Round $round of ${pomo.rounds}" else phase.label }
@Composable fun FocusDial(f: Focus, size: Dp) { val t = th; val rest = f.on && f.phase != Phase.WORK; val a = if (rest) t.levels[5] else t.accent; val b0 = if (rest) t.cats[2] else t.accent2; Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) { Box(Modifier.size(size * t.tall), Alignment.Center) { Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = if (f.on && f.paused) .5f else 1f }) { val w = this.size.width * .07f; val o = Offset(w, w); val b = Size(this.size.width - 2 * w, this.size.height - 2 * w); drawArc(t.ink.copy(alpha = .09f), 0f, 360f, false, o, b, style = Stroke(w)); val k = if (f.on) f.left / (f.total * 60f) else 0f; if (k > 0) { if (t.glow > 0) drawArc(a.copy(alpha = .22f * t.glow), -90f, 360 * k, false, o, b, style = Stroke(w * 1.9f, cap = StrokeCap.Round)); drawArc(Brush.sweepGradient(listOf(b0, a, b0), center), -90f, 360 * k, false, o, b, style = Stroke(w, cap = StrokeCap.Round)) } }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (f.on) f.clock else "${f.pomo.work}:00", ty.big.copy(fontSize = ty.big.fontSize * (size.value / 175f * if (f.left >= 3600) .72f else 1f)), max = 1); Txt(if (!f.on) "ready" else if (f.paused) (if (f.fresh) "waiting" else "paused") else f.name, ty.small, t.dim, max = 1) } }
    if (f.rounds || !f.on) Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { for (i in 1..f.pomo.rounds) { val full = f.on && (i < f.round || i == f.round && f.phase != Phase.WORK); val now = f.on && i == f.round && f.phase == Phase.WORK; Box(Modifier.size(if (now) 22.dp else 9.dp, 9.dp).background(if (full || now) t.accent else t.ink.copy(alpha = .16f), PILL)) } } } }
/** Start, wait, go on, skip and stop. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun FocusButtons(f: Focus, m: Modifier = Modifier, small: Boolean = false) = FlowRow(m, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { if (!f.on) { MainBtn("Start ${f.pomo.rounds} rounds", Icons.Rounded.PlayArrow) { f.startRounds() }; if (!small) listOf(25, 50, 90).forEach { n -> TextBtn("$n min") { f.start(n) } } } else { if (f.paused) MainBtn(if (f.fresh) "Start" else "Go on", Icons.Rounded.PlayArrow) { f.go() } else MainBtn("Pause", Icons.Rounded.Pause) { f.pause() }; if (f.rounds) TextBtn(if (f.phase == Phase.WORK) "To the break" else "Skip the break", Icons.Rounded.SkipNext) { f.skip() }; TextBtn(if (f.worked > 0) "Stop, count ${f.worked} min" else "Stop", Icons.Rounded.Stop) { f.stop(true) }; if (f.worked > 0 && !small) TextBtn("Don't count it") { f.stop() } } }
@Composable private fun Step(n: String, v: String, less: (() -> Unit)?, more: (() -> Unit)?) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Txt(n, m = Modifier.weight(1f), max = 1); IconBtn(Icons.Rounded.Remove, "Less: $n", less != null, 32.dp) { less?.invoke() }; Box(Modifier.width((58 * th.tall).dp), Alignment.Center) { Txt(v, ty.num, max = 1) }; IconBtn(Icons.Rounded.Add, "More: $n", more != null, 32.dp) { more?.invoke() } }
@Composable fun FocusCard(f: Focus, m: Modifier) { var set by remember { mutableStateOf(false) }; val p = f.pomo; Card("Focus", m, if (f.today == 0) "Work in rounds with breaks between them. The work is added to your study time" else "${many(f.today, "round")} finished today", { TextBtn(if (set) "Done" else "Change times", if (set) Icons.Rounded.Check else Icons.Rounded.Tune) { set = !set } }) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(22.dp), Alignment.CenterVertically) { FocusDial(f, 170.dp)
        Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) { if (set) { fun one(n: String, v: Int, by: Int, r: IntRange, u: String, g: (Int) -> Pomo): @Composable () -> Unit = { Step(n, "$v$u", if (v - by >= r.first) ({ f.set(g(v - by)) }) else null, if (v + by <= r.last) ({ f.set(g(v + by)) }) else null) }
                one("Work", p.work, 5, 5..120, " min") { p.copy(work = it) }(); one("Short break", p.short, 1, 1..30, " min") { p.copy(short = it) }(); one("Long break", p.long, 5, 5..60, " min") { p.copy(long = it) }(); one("Rounds", p.rounds, 1, 2..8, "") { p.copy(rounds = it) }(); Switch("The next part starts by itself", p.auto) { f.set(p.copy(auto = it)) } }
            else { Txt(if (!f.on) "${p.work} min of work, ${p.short} min of rest. A long break of ${p.long} min after ${p.rounds} rounds." else if (f.paused && f.fresh) "Next: ${f.phase.label.lowercase()}" else if (f.phase == Phase.WORK) "One thing at a time." else "Stand up, look far away, drink some water.", c = th.dim); FocusButtons(f) } } } } }

private fun dur(s: Int) = Fmt.dur(s / 3600.0)
private val KIND = listOf(1 to "Helps", 0 to "Neither", -1 to "Distracts")
/** Where the hours on this PC go. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun PcPage(st: Store, desk: Desk, pc: PcTime, focus: Focus) { val t = th; val s = rememberScrollState(); pc.turn; var d by remember { mutableStateOf(st.today) }; val x = pc.day(d) ?: PcDay(); val room = LocalRoom.current; val ty = ty; val tm = rememberTextMeasurer(96); fun shade(k: Int) = when (k) { 1 -> t.levels[5]; -1 -> t.levels[2]; else -> t.cats[2] }
    Column(Modifier.fillMaxSize().verticalScroll(s).padding(20.dp, 14.dp), Arrangement.spacedBy(16.dp)) { Head("PC time") { if (pc.any) Row(verticalAlignment = Alignment.CenterVertically) { IconBtn(Icons.Rounded.ChevronLeft, "Day before", size = 38.dp) { d-- }; Txt(if (d == st.today) "Today" else if (d == st.today - 1) "Yesterday" else Fmt.wdm(d), ty.title, m = Modifier.widthIn(min = 110.dp), max = 1); IconBtn(Icons.Rounded.ChevronRight, "Day after", d < st.today, 38.dp) { d++ } } }
        if (!pc.on && !st.demo) Card("Let this PC keep count for you", Modifier.fillMaxWidth()) { Txt("Your PC time gets filled in by itself, and you see which programs it went to. It counts while you use mouse or keyboard, and stops three minutes after.", ty.title.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal)); Txt("It only looks at the name of the program in front. Never at titles, websites, files or keys. The list stays in one file on this PC and is not synced; your phone only gets the minutes of the day. You can switch it off and delete it here at any time.", c = t.dim); if (pc.able) MainBtn("Switch it on", Icons.Rounded.PlayArrow) { pc.switch(true) } else Txt(if (Host.linux) "This desktop doesn't tell the app when you are at the computer. It works on GNOME, and on every desktop that runs on X11." else "This works on Windows.", c = tone(3)); if (pc.able && !Watch.names) Txt("This desktop doesn't say which program is in front, so only the hours are counted.", ty.small, t.dim) }
        if (pc.any || pc.on) { val by = x.apps.entries.sortedByDescending { it.value }; val sum = max(1, by.sumOf { it.value }); val good = by.filter { pc.kind(it.key) == 1 }.sumOf { it.value }; val bad = by.filter { pc.kind(it.key) == -1 }.sumOf { it.value }
            val cs = listOf(t.cats[6], t.cats[4], t.cats[2], t.cats[3], t.cats[0], t.cats[1], t.levels[3]); val ring = by.take(7).mapIndexed { i, e -> Slice(e.key, e.value / 60.0, cs[i]) } + by.drop(7).sumOf { it.value }.let { if (it > 60) listOf(Slice("Everything else", it / 60.0, t.dim)) else emptyList() }
            Pair2(Modifier.fillMaxWidth(), room < 1200, { w -> Column(w, Arrangement.spacedBy(16.dp)) { Card(if (d == st.today) "So far today" else "That day", Modifier.fillMaxWidth(), if (x.total == 0) "Nothing measured" else "${Fmt.pct(good.toDouble() / sum)} on things that help, ${Fmt.pct(bad.toDouble() / sum)} on things that distract") { Txt(dur(x.total), ty.big.copy(fontSize = ty.big.fontSize * 1.4f, lineHeight = ty.big.lineHeight * 1.35f), max = 1); var hot by remember { mutableStateOf<Offset?>(null) }
                    Canvas(Modifier.fillMaxWidth().height((190 * t.tall).dp).point({ hot = it })) { val cw = size.width / 24; val b = size.height - 22 * density; for (h in 0..23) { val v = x.hours[h] / 3600f; val r = CornerRadius(cw * .28f); drawRoundRect(t.ink.copy(alpha = .045f), Offset(h * cw + cw * .12f, 0f), Size(cw * .76f, b), r); if (v > .01f) drawRoundRect(Brush.verticalGradient(listOf(t.accent2, t.accent), b - v * b, b), Offset(h * cw + cw * .12f, b - v * b), Size(cw * .76f, v * b), CornerRadius(min(cw * .28f, v * b / 2))); if (h % 3 == 0) word(tm, "$h", ty.small, t.dim, (h + .5f) * cw, b + 4 * density, .5f) }; hot?.let { p -> val h = (p.x / cw).toInt().coerceIn(0, 23); tip(tm, "$h:00 to ${h + 1}:00: ${dur(x.hours[h])}", ty, t, p) } } }
                Card("Programs", Modifier.fillMaxWidth(), "Say what helps you and what distracts, and the numbers follow") { if (by.isEmpty()) Txt("Fills in while you use the PC.", c = t.dim); by.take(9).forEachIndexed { i, (n, v) -> Column(Modifier.fillMaxWidth().padding(vertical = 3.dp), Arrangement.spacedBy(6.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Txt(n, ty.label, m = Modifier.weight(1f), max = 1); Tabs(KIND.map { it.first }, pc.kind(n), { k -> KIND.first { it.first == k }.second }) { pc.sort(n, it) }; Box(Modifier.width((70 * t.tall).dp), Alignment.CenterEnd) { Txt(dur(v), ty.num, max = 1) } }; Canvas(Modifier.fillMaxWidth().height(7.dp)) { val r = CornerRadius(size.height / 2); drawRoundRect(t.sunk, cornerRadius = r); drawRoundRect(shade(pc.kind(n)), size = Size(max(size.height, size.width * v / by[0].value), size.height), cornerRadius = r) } } } } } }) { w -> Column(w, Arrangement.spacedBy(16.dp)) { FocusCard(focus, Modifier.fillMaxWidth())
                    Card("The last two weeks", Modifier.fillMaxWidth(), "What helped, what distracted, and the rest") { var hot by remember { mutableStateOf<Offset?>(null) }; val l = (st.today - 13..st.today).map { it to (pc.day(it) ?: PcDay()) }; val top = max(3600, l.maxOf { it.second.total }); Canvas(Modifier.fillMaxWidth().height((200 * t.tall).dp).point({ hot = it }) { p -> d = st.today - 13 + (p.x / (size.width / 14f)).toInt().coerceIn(0, 13) }) { val cw = size.width / 14; val b = size.height - 22 * density; l.forEachIndexed { i, (q, y) -> var at = b; val all = max(1, y.apps.values.sum()); if (q == d) drawRoundRect(t.ink.copy(alpha = .07f), Offset(i * cw, 0f), Size(cw, b), CornerRadius(8 * density)); listOf(1, 0, -1).forEach { k -> val v = y.apps.filterKeys { pc.kind(it) == k }.values.sum(); val h = b * y.total / top * v / all; if (h > 1) { val hh = max(1.5f, h - 2 * density); drawRoundRect(shade(k), Offset(i * cw + cw * .2f, at - hh), Size(cw * .6f, hh), CornerRadius(min(5 * density, hh / 2))); at -= h } }; word(tm, Fmt.WD[Fmt.wd(q) - 1].take(2), ty.small, if (q == st.today) t.ink else t.dim, (i + .5f) * cw, b + 4 * density, .5f) }; hot?.let { p -> val (q, y) = l[(p.x / cw).toInt().coerceIn(0, 13)]; tip(tm, "${Fmt.wdm(q)}: ${dur(y.total)}", ty, t, p) } }; Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { KIND.forEach { (k, n) -> Key(n, shade(k)) } } }
                    if (ring.isNotEmpty()) Card("Share of the day", Modifier.fillMaxWidth()) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) { Donut(ring, 200.dp, "on this PC", say = { Fmt.dur(it / 60) }); Legend(ring, Modifier.weight(1f), say = { Fmt.dur(it / 60) }) } }
                    if (pc.on && !st.demo) Card("Your data", Modifier.fillMaxWidth(), "Program names are only in one file on this PC") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TextBtn("Switch off", Icons.Rounded.PowerSettingsNew) { pc.switch(false) }; TextBtn("Delete what was measured", Icons.Rounded.DeleteOutline) { pc.forget() } } } } } } } }
