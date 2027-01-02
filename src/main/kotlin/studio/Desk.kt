package com.lifetracker.studio

import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import org.json.*
import kotlin.math.max

/** One lane of the timeline. trace null follows the theme for lines and the stat's own shape for the rest. */
data class Lane(val key: String, val h: Float = 54f, val trace: Trace? = null, val pin: Boolean = false, /** A category's colour instead of its own. */ val tint: Int = -1, /** A second track drawn faintly over this one. */ val over: String = "") {
    fun color(s: Series, t: Theme) = t.cats.getOrNull(tint) ?: t.cat(s.cat)
    fun json() = JSONObject().put("k", key).put("h", h.toDouble()).put("t", trace?.name ?: "").put("p", pin).put("c", tint).put("o", over)
    companion object { fun of(o: JSONObject) = Lane(o.getString("k"), o.getDouble("h").toFloat().coerceIn(24f, 400f), Trace.entries.firstOrNull { it.name == o.optString("t") }, o.optBoolean("p"), o.optInt("c", -1), o.optString("o")) }
}
val LANES = listOf(Lane("S:LIFE", 104f, pin = true), Lane("S:SLEEP"), Lane("S:STEPS"), Lane("S:STUDY"), Lane("S:PROD"), Lane("S:MOOD"), Lane("S:SCREEN"), Lane("S:HABITN"), Lane("S:SPENT"))

enum class Wheel(val label: String) { ZOOM("Zooms"), SIDE("Moves sideways"), TRACKS("Scrolls the tracks") }
enum class Sheet { KEYS, GUIDE, COMMAND, NEWS, REVIEW, REEL, REPORT, LICENCES, LOCK, DECIDE, BREATHE, VISIT, SHIPS, PAINT }

/** What you are looking at: the page, the stretch of time, the selection. Shared by every page, kept between starts. */
class Desk(private val st: Store, private val scope: CoroutineScope) {
    var page by mutableStateOf(Page.TODAY)
    /** Counts up when there is something to celebrate. */ var party by mutableStateOf(0)
    /** How rare the thing is that is being celebrated, 0 to 4. */ var rare = 0; /** What flies over the window: sparks, stardust, fireworks. */ val motes = Motes(); /** Only the clock and the one thing. */ var lockIn by mutableStateOf(false); /** The flight whose debrief is open. */ var debrief by mutableStateOf<String?>(null); /** The part of life whose picture is being made. */ var share by mutableStateOf<Cat?>(null); /** A mission picked on the star map, to plan next. */ var go by mutableStateOf<String?>(null); /** The focus picked on the tree. */ var focal by mutableStateOf<String?>(null); /** What just happened on the flight and waits to be celebrated. */ var moments by mutableStateOf(emptyList<com.lifetracker.app.engine.Moment>()); /** A flight to take again. */ var refly by mutableStateOf<String?>(null); /** The sheet for changing a flight. */ var refit by mutableStateOf(false); /** Mission patches that wait to be shown. */ var patch by mutableStateOf(emptyList<Pair<com.lifetracker.app.engine.Patch, com.lifetracker.app.engine.Course>>()); /** A rocket on stage. */ var shot by mutableStateOf<Blast?>(null); /** The finished day on stage. */ var done by mutableStateOf<Finish?>(null); /** The icon by the clock and its panels. */ var corner by mutableStateOf<Corner?>(null); /** Counts up to save the page as a picture. */ var shoot by mutableStateOf(0)
    /** The achievement whose details are open. */ var feat by mutableStateOf<Feat?>(null)
    /** The big picture on Today draws itself once each time the app opens. */ var greeted = false
    var lanes by mutableStateOf(LANES); private set
    var win by mutableStateOf(Win(0.0, 1.0)); private set
    var pick by mutableStateOf<IntRange?>(null)
    var hover by mutableStateOf<Int?>(null)
    /** A stretch kept to compare others with. */ var held by mutableStateOf<IntRange?>(null)
    var side by mutableStateOf(320f); var sideOpen by mutableStateOf(true)
    /** The value to put the cursor in, after a double-click on the timeline. */ var typeIn by mutableStateOf<S?>(null)
    /** A stat an experiment should be about, chosen elsewhere. */ var tryStat: String? = null; var idea by mutableStateOf<Hunch?>(null); var again by mutableStateOf<Trial?>(null)
    /** Tsar, and how much he gets around. */ var pup: Pup? = null; /** Where the pointer is, for the eyes that follow it. */ @Volatile var mouse: androidx.compose.ui.geometry.Offset? = null; var roam by mutableStateOf(runCatching { Roam.valueOf(st.flag("tsar") ?: "FREE") }.getOrDefault(Roam.FREE))
    /** The two things a question is about. */ val askSeen = HashMap<String, HashSet<Int>>(); var askLast by mutableStateOf(false); var askA by mutableStateOf("S:SLEEP"); var askB by mutableStateOf("S:MOOD")
    /** The experiment whose answer is being opened. */ var reveal by mutableStateOf<String?>(null)
    var link by mutableStateOf<PhoneLink?>(null)
    /** Shared with the icon by the clock, so a timer goes on when the window closes. */ var pc by mutableStateOf<PcTime?>(null); var focus by mutableStateOf(Focus(st))
    var settings by mutableStateOf(SetTab.LOOK)
    var chart by mutableStateOf(ChartTab.MATRIX); var span by mutableStateOf(Span.ALL); var spread by mutableStateOf("S:SLEEP"); var calendars by mutableStateOf(listOf("S:LIFE", "S:SLEEP", "S:MOOD"))
    var money by mutableStateOf(MoneyTab.OVERVIEW)
    /** The purchase being added or changed. */ var tx by mutableStateOf<Tx?>(null)
    /** The month and the category the money log shows. */ var moneyMonth by mutableStateOf<Int?>(null); var moneyCat by mutableStateOf<String?>(null)
    /** The wish that purchase fulfils. */ var wish: String? = null
    /** The subscription, bill or income being added or changed. */ var sub by mutableStateOf<Sub?>(null)
    var event by mutableStateOf<Event?>(null)
    /** The panel lying over everything, if any. */ var sheet by mutableStateOf<Sheet?>(null)
    var headers by mutableStateOf(196f)
    /** The width of the track names, wider with larger letters. */ val names get() = (if (space / st.theme.tall < 940) minOf(headers, 124f) else headers) * st.theme.tall.coerceAtMost(1.35f)
    /** Width of the window. */ var space by mutableStateOf(1440f)
    /** The side panel, the same way. */ val panel get() = minOf(side * st.theme.tall.coerceAtMost(1.25f), space * .4f)
    /** Marks for unusual days and lasting changes on the tracks. */ var marks by mutableStateOf(true)
    /** The calculation whose unusual days are ready to draw. */ var found by mutableStateOf<Shelf?>(null)
    /** What the mouse wheel does over the timeline. */ var wheel by mutableStateOf(Wheel.ZOOM)
    var plans by mutableStateOf(Plans(st, scope)); private set
    private var ghosts: Pair<Shelf, HashMap<String, Ahead>>? = null
    /** Where a track is heading, worked out once per calculation. */
    fun ahead(sh: Shelf, s: Series): Ahead { val g = ghosts?.takeIf { it.first === sh } ?: (sh to HashMap<String, Ahead>()).also { ghosts = it }; return g.second.getOrPut(s.key) { ahead(s, sh.sn) } }
    fun reload() { plans = Plans(st, scope); pick = null; held = null; event = null; tx = null }
    fun openPlan(id: String?) { plans.open(id); event = null; if (id != null) { sideOpen = true; pick = null; if (win.to < st.today + 15) glide(Win(st.today - 30.0, st.today + 40.0)) } }
    fun newPlan() { page = Page.TIMELINE; openPlan(plans.new().id) }
    private var glide: Job? = null; private var aim: Win? = null

    val low get() = (st.snap?.e?.first ?: st.today).toDouble() - 14
    val high get() = st.today + 1 + 366.0

    init { runCatching { st.flag("desk")?.let { val o = JSONObject(it); o.optJSONArray("lanes")?.let { a -> lanes = (0 until a.length()).map { i -> Lane.of(a.getJSONObject(i)) }.distinctBy { l -> l.key } }; headers = o.optDouble("headers", 196.0).toFloat().coerceIn(120f, 360f); wheel = Wheel.entries.firstOrNull { it.name == o.optString("wheel") } ?: if (o.opt("wheel") == false) Wheel.TRACKS else Wheel.ZOOM; marks = o.optBoolean("marks", true); side = o.optDouble("side", 320.0).toFloat().coerceIn(260f, 560f); sideOpen = o.optBoolean("open", true); o.optJSONArray("cals")?.let { a -> calendars = (0 until a.length()).map { i -> a.getString(i) } }; page = Page.entries.firstOrNull { p -> p.name == o.optString("page") } ?: Page.TODAY } }; recent(120) }
    fun keep() { st.flag("desk", JSONObject().put("lanes", JSONArray(lanes.map { it.json() })).put("headers", headers.toDouble()).put("wheel", wheel.name).put("marks", marks).put("side", side.toDouble()).put("open", sideOpen).put("cals", JSONArray(calendars)).put("page", page.name).toString()) }

    /** Every page as on the first day. */ fun asNew() { letter.clear(); lanes = LANES; headers = 196f; side = 320f; sideOpen = true; wheel = Wheel.ZOOM; marks = true; calendars = listOf("S:LIFE", "S:SLEEP", "S:MOOD"); chart = ChartTab.MATRIX; money = MoneyTab.OVERVIEW; held = null; event = null; pick = null; roam = Roam.FREE; st.flag("tsar", roam.name); keep(); recent(120) }
    fun look(w: Win) { glide?.cancel(); aim = null; win = w.fit(low, high) }
    /** Moves there smoothly. Several quick steps add up instead of fighting each other. */
    fun glide(w: Win) { val to = w.fit(low, high); val k = st.theme.motion; aim = to; glide?.cancel(); if (k <= 0 || scope.coroutineContext[MonotonicFrameClock] == null) { win = to; aim = null; return }; val from = win
        glide = scope.launch { animate(0f, 1f, animationSpec = tween((260 * k).toInt().coerceAtLeast(1), easing = FastOutSlowInEasing)) { v, _ -> win = from.mix(to, v.toDouble()) }; aim = null } }
    private val goal get() = aim ?: win
    fun zoomBy(k: Double, at: Double = (goal.from + goal.to) / 2, smooth: Boolean = true) = goal.zoom(k, at).let { if (smooth) glide(it) else look(it) }
    fun panBy(part: Double) = glide(goal.pan(goal.days * part))
    fun recent(days: Int) = Win(st.today + 1.0 - days, st.today + 1.0 + days * .12).let { if (st.snap == null) win = it else glide(it) }
    fun all() = glide(Win(low, st.today + 8.0))
    fun show(r: IntRange) { val n = (r.last - r.first + 1).toDouble(); glide(Win(r.first - n * .15 - 1, r.last + 1 + n * .15 + 1)) }
    fun goTo(d: Int) { pick = d..d; if (d < win.from + win.days * .1 || d + 1 > win.to - win.days * .1) glide(win.pan(d + .5 - (win.from + win.to) / 2)) }

    fun newEvent(r: IntRange) { sideOpen = true; pick = r; event = Event(type = st.data.eventTypes.firstOrNull() ?: "Other", start = r.first, end = r.last) }
    /** Opens a day with the cursor on one value. Totals open on their first part. */
    fun edit(d: Int, s: S) { page = Page.LOG; sheet = null; logDay = d.coerceAtMost(st.today); typeIn = when (s) { S.SLEEP -> S.BED; S.STUDY -> S.SCHOOL; S.SCREEN -> S.PC; else -> s } }
    /** Opens a day with the cursor on its first empty value. */
    /** The part of the Moonshot page that is open. */ var deck by mutableStateOf(Deck.FLIGHT)
    /** The day on the Log page. */ var logDay by mutableStateOf(st.today)
    /** When a key or the mouse was last used in the window. */ var used = System.nanoTime()
    /** A new day began while the window was open: the Log page follows from [old] to today, unless somebody is just filling it in. False: not yet. */
    fun turn(old: Int, now: Long = System.nanoTime()): Boolean { if (page == Page.LOG && now - used < 600_000_000_000) return false; if (logDay == old && old < st.today) { typeIn = null; logAt = null; logDay = st.today }; if (st.today == LOCK && old < LOCK && !st.demo) party++; return true }
    /** Where on the Log page to go: a category by name, "plan", "own" or "note". */ var logAt by mutableStateOf<String?>(null)
    /** Words that wait in the line on top of the Log page. */ var typed by mutableStateOf("")
    /** A letter to yourself that isn't sealed yet. */ val letter = LetterDraft()
    /** Opens the Log page at one card. */
    fun logTo(at: String, d: Int = st.today) { page = Page.LOG; sheet = null; logDay = d.coerceAtMost(st.today); typeIn = null; logAt = at }
    /** Opens the Log page with the cursor on the first empty value. */
    fun log(d: Int = st.today) { page = Page.LOG; sheet = null; logDay = d.coerceAtMost(st.today); if (!st.canLog(logDay)) return; val l = st.day(logDay); typeIn = (fields(st.data).firstOrNull { it.get(l) == null && it.kind != Kind.RUN && it.stat != S.RUN && it.stat != S.WEIGHT } ?: fields(st.data).firstOrNull())?.stat }
    fun openEvent(e: Event) { sideOpen = true; event = e }
    /** Shows one stat over one stretch. */
    fun look2(k: String, r: IntRange) { page = Page.TIMELINE; sheet = null; event = null; if (lanes.none { it.key == k }) toggle(k); pick = r; show(r.first - r.size()..r.last) }
    /** Puts two linked stats on the timeline, the second laid over the first. */
    fun together(l: List<S>) { val a = l.firstOrNull() ?: return; val b = l.getOrNull(1); val k = "S:${a.name}"; if (lanes.none { it.key == k }) toggle(k); if (b != null) lane(k) { it.copy(over = "S:${b.name}", h = max(it.h, 80f)) }; page = Page.TIMELINE }

    var layouts by mutableStateOf(runCatching { JSONArray(st.flag("layouts") ?: "[]").let { a -> (0 until a.length()).map { Layout.of(a.getJSONObject(it)) } } }.getOrDefault(emptyList())); private set
    private fun keepLayouts() = st.flag("layouts", JSONArray(layouts.map { it.json() }).toString())
    fun saveLayout(l: Layout) { layouts = (layouts.filter { it.name != l.name } + l).sortedBy { it.name.lowercase() }; keepLayouts() }
    fun dropLayout(n: String) { layouts = layouts.filter { it.name != n }; keepLayouts() }
    fun use(l: Layout) { page = Page.TIMELINE; arrange(l.lanes); sideOpen = l.side; recent(l.days.toInt().coerceIn(3, 4000)); if (l.theme.isNotEmpty()) st.pickNamed(l.theme); keep() }

    fun arrange(l: List<Lane>) { lanes = l.sortedByDescending { it.pin }; keep() }
    fun lane(k: String, f: (Lane) -> Lane) = arrange(lanes.map { if (it.key == k) f(it) else it })
    fun move(k: String, by: Int) { val a = lanes.indexOfFirst { it.key == k }; val b = a + by; if (b in lanes.indices && lanes[a].pin == lanes[b].pin) arrange(lanes.toMutableList().also { val x = it[a]; it[a] = it[b]; it[b] = x }) }
    fun toggle(k: String) = arrange(if (lanes.any { it.key == k }) lanes.filter { it.key != k } else lanes + Lane(k))
}
