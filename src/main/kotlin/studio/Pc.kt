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
fun guessKind(app: String): Int { val a = app.lowercase(); return if (listOf("code", "studio", "idea", "pycharm", "word", "excel", "powerpoint", "onenote", "notion", "obsidian", "acrobat", "terminal", "powershell", "latex", "matlab", "geogebra", "anki", "claude", "figma", "blender", "teams", "zoom").any { it in a }) 1 else if (listOf("steam", "game", "epic", "riot", "valorant", "league", "minecraft", "roblox", "netflix", "tiktok", "instagram", "twitch", "fortnite", "battle").any { it in a }) -1 else 0 }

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

/** A stretch of undisturbed work. At the end its minutes are added to the day's study time. */
class Focus(private val st: Store) { var total by mutableStateOf(0); private set
    /** Seconds left. */ var left by mutableStateOf(0); private set
    private var end = 0L; val on get() = total > 0
    /** Called once when time is up, with the minutes. */ var done: (Int) -> Unit = {}
    fun start(minutes: Int, now: Long = System.currentTimeMillis()) { total = minutes; end = now + minutes * 60_000L; left = minutes * 60 }
    fun stop() { total = 0; left = 0 }
    fun tick(now: Long = System.currentTimeMillis()) { if (!on) return; left = max(0L, (end - now + 999) / 1000).toInt(); if (left == 0) { val m = total; total = 0; if (st.canLog(st.today)) st.setDay(st.today) { it.copy(outside = min(1439, (it.outside ?: 0) + m)) }; done(m) } }
    val clock get() = "%d:%02d".format(left / 60, left % 60) }
@Composable fun FocusDial(f: Focus, size: Dp) { val t = th; Box(Modifier.size(size * t.tall), Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val w = this.size.width * .07f; val o = Offset(w, w); val b = Size(this.size.width - 2 * w, this.size.height - 2 * w); drawArc(t.ink.copy(alpha = .09f), 0f, 360f, false, o, b, style = Stroke(w)); val k = if (f.on) f.left / (f.total * 60f) else 0f; if (k > 0) { if (t.glow > 0) drawArc(t.accent.copy(alpha = .22f * t.glow), -90f, 360 * k, false, o, b, style = Stroke(w * 1.9f, cap = StrokeCap.Round)); drawArc(Brush.sweepGradient(listOf(t.accent2, t.accent, t.accent2), center), -90f, 360 * k, false, o, b, style = Stroke(w, cap = StrokeCap.Round)) } }; Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (f.on) f.clock else "0:00", ty.big.copy(fontSize = ty.big.fontSize * (size.value / 190f)), max = 1); if (size > 120.dp) Txt(if (f.on) "to go" else "ready", ty.small, t.dim, max = 1) } } }
@OptIn(ExperimentalLayoutApi::class) @Composable fun FocusCard(f: Focus, m: Modifier) = Card("Focus", m, "One thing at a time. The minutes are added to your study time") { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) { FocusDial(f, 170.dp); if (f.on) TextBtn("Stop, without counting it", Icons.Rounded.Stop) { f.stop() } else FlowRow(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { listOf(15, 25, 50, 90).forEach { n -> if (n == 25) MainBtn("$n min", Icons.Rounded.PlayArrow) { f.start(n) } else TextBtn("$n min") { f.start(n) } } } } }

private fun dur(s: Int) = Fmt.dur(s / 3600.0)
private val KIND = listOf(1 to "Helps", 0 to "Neither", -1 to "Distracts")
/** Where the hours on this PC go. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun PcPage(st: Store, desk: Desk, pc: PcTime, focus: Focus) { val t = th; val s = rememberScrollState(); pc.turn; var d by remember { mutableStateOf(st.today) }; val x = pc.day(d) ?: PcDay(); val room = LocalRoom.current; val ty = ty; val tm = rememberTextMeasurer(96); fun shade(k: Int) = when (k) { 1 -> t.levels[5]; -1 -> t.levels[2]; else -> t.cats[2] }
    Column(Modifier.fillMaxSize().verticalScroll(s).padding(20.dp, 14.dp), Arrangement.spacedBy(16.dp)) { Head("PC time") { if (pc.any) Row(verticalAlignment = Alignment.CenterVertically) { IconBtn(Icons.Rounded.ChevronLeft, "Day before", size = 38.dp) { d-- }; Txt(if (d == st.today) "Today" else if (d == st.today - 1) "Yesterday" else Fmt.wdm(d), ty.title, m = Modifier.widthIn(min = 110.dp), max = 1); IconBtn(Icons.Rounded.ChevronRight, "Day after", d < st.today, 38.dp) { d++ } } }
        if (!pc.on && !st.demo) Card("Let this PC keep count for you", Modifier.fillMaxWidth()) { Txt("Your PC time gets filled in by itself, and you see which programs it went to. It counts while you use mouse or keyboard, and stops three minutes after.", ty.title.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal)); Txt("It only looks at the name of the program in front. Never at titles, websites, files or keys. The list stays in one file on this PC and is not synced; your phone only gets the minutes of the day. You can switch it off and delete it here at any time.", c = t.dim); if (pc.able) MainBtn("Switch it on", Icons.Rounded.PlayArrow) { pc.switch(true) } else Txt("This works on Windows.", c = tone(3)) }
        if (pc.any || pc.on) { val by = x.apps.entries.sortedByDescending { it.value }; val sum = max(1, by.sumOf { it.value }); val good = by.filter { pc.kind(it.key) == 1 }.sumOf { it.value }; val bad = by.filter { pc.kind(it.key) == -1 }.sumOf { it.value }
            val cs = listOf(t.cats[6], t.cats[4], t.cats[2], t.cats[3], t.cats[0], t.cats[1], t.levels[3]); val ring = by.take(7).mapIndexed { i, e -> Slice(e.key, e.value / 60.0, cs[i]) } + by.drop(7).sumOf { it.value }.let { if (it > 60) listOf(Slice("Everything else", it / 60.0, t.dim)) else emptyList() }
            Pair2(Modifier.fillMaxWidth(), room < 1200, { w -> Column(w, Arrangement.spacedBy(16.dp)) { Card(if (d == st.today) "So far today" else "That day", Modifier.fillMaxWidth(), if (x.total == 0) "Nothing measured" else "${Fmt.pct(good.toDouble() / sum)} on things that help, ${Fmt.pct(bad.toDouble() / sum)} on things that distract") { Txt(dur(x.total), ty.big.copy(fontSize = ty.big.fontSize * 1.4f, lineHeight = ty.big.lineHeight * 1.35f), max = 1); var hot by remember { mutableStateOf<Offset?>(null) }
                    Canvas(Modifier.fillMaxWidth().height((190 * t.tall).dp).point({ hot = it })) { val cw = size.width / 24; val b = size.height - 22 * density; for (h in 0..23) { val v = x.hours[h] / 3600f; val r = CornerRadius(cw * .28f); drawRoundRect(t.ink.copy(alpha = .045f), Offset(h * cw + cw * .12f, 0f), Size(cw * .76f, b), r); if (v > .01f) drawRoundRect(Brush.verticalGradient(listOf(t.accent2, t.accent), b - v * b, b), Offset(h * cw + cw * .12f, b - v * b), Size(cw * .76f, v * b), CornerRadius(min(cw * .28f, v * b / 2))); if (h % 3 == 0) word(tm, "$h", ty.small, t.dim, (h + .5f) * cw, b + 4 * density, .5f) }; hot?.let { p -> val h = (p.x / cw).toInt().coerceIn(0, 23); tip(tm, "$h:00 to ${h + 1}:00: ${dur(x.hours[h])}", ty, t, p) } } }
                Card("Programs", Modifier.fillMaxWidth(), "Say what helps you and what distracts, and the numbers follow") { if (by.isEmpty()) Txt("Fills in while you use the PC.", c = t.dim); by.take(9).forEachIndexed { i, (n, v) -> Column(Modifier.fillMaxWidth().padding(vertical = 3.dp), Arrangement.spacedBy(6.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Txt(n, ty.label, m = Modifier.weight(1f), max = 1); Tabs(KIND.map { it.first }, pc.kind(n), { k -> KIND.first { it.first == k }.second }) { pc.sort(n, it) }; Box(Modifier.width((70 * t.tall).dp), Alignment.CenterEnd) { Txt(dur(v), ty.num, max = 1) } }; Canvas(Modifier.fillMaxWidth().height(7.dp)) { val r = CornerRadius(size.height / 2); drawRoundRect(t.sunk, cornerRadius = r); drawRoundRect(shade(pc.kind(n)), size = Size(max(size.height, size.width * v / by[0].value), size.height), cornerRadius = r) } } } } } }) { w -> Column(w, Arrangement.spacedBy(16.dp)) { FocusCard(focus, Modifier.fillMaxWidth())
                    Card("The last two weeks", Modifier.fillMaxWidth(), "What helped, what distracted, and the rest") { var hot by remember { mutableStateOf<Offset?>(null) }; val l = (st.today - 13..st.today).map { it to (pc.day(it) ?: PcDay()) }; val top = max(3600, l.maxOf { it.second.total }); Canvas(Modifier.fillMaxWidth().height((200 * t.tall).dp).point({ hot = it }) { p -> d = st.today - 13 + (p.x / (size.width / 14f)).toInt().coerceIn(0, 13) }) { val cw = size.width / 14; val b = size.height - 22 * density; l.forEachIndexed { i, (q, y) -> var at = b; val all = max(1, y.apps.values.sum()); if (q == d) drawRoundRect(t.ink.copy(alpha = .07f), Offset(i * cw, 0f), Size(cw, b), CornerRadius(8 * density)); listOf(1, 0, -1).forEach { k -> val v = y.apps.filterKeys { pc.kind(it) == k }.values.sum(); val h = b * y.total / top * v / all; if (h > 1) { val hh = max(1.5f, h - 2 * density); drawRoundRect(shade(k), Offset(i * cw + cw * .2f, at - hh), Size(cw * .6f, hh), CornerRadius(min(5 * density, hh / 2))); at -= h } }; word(tm, Fmt.WD[Fmt.wd(q) - 1].take(2), ty.small, if (q == st.today) t.ink else t.dim, (i + .5f) * cw, b + 4 * density, .5f) }; hot?.let { p -> val (q, y) = l[(p.x / cw).toInt().coerceIn(0, 13)]; tip(tm, "${Fmt.wdm(q)}: ${dur(y.total)}", ty, t, p) } }; Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { KIND.forEach { (k, n) -> Key(n, shade(k)) } } }
                    if (ring.isNotEmpty()) Card("Share of the day", Modifier.fillMaxWidth()) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) { Donut(ring, 200.dp, "on this PC", say = { Fmt.dur(it / 60) }); Legend(ring, Modifier.weight(1f), say = { Fmt.dur(it / 60) }) } }
                    if (pc.on && !st.demo) Card("Your data", Modifier.fillMaxWidth(), "Program names are only in one file on this PC") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TextBtn("Switch off", Icons.Rounded.PowerSettingsNew) { pc.switch(false) }; TextBtn("Delete what was measured", Icons.Rounded.DeleteOutline) { pc.forget() } } } } } } } }
