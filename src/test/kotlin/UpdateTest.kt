@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)

import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.lang.reflect.Modifier
import java.security.MessageDigest
import java.sql.DriverManager
import java.time.LocalDate
import java.util.zip.ZipInputStream
import kotlin.test.*

/** Everything a folder holds and everything the app works out from it, one thing per line, so that two versions can be compared. */
object Ledger {
    val DAY: LocalDate = LocalDate.of(2027, 1, 1)
    private fun sha(s: String) = MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).take(6).joinToString("") { "%02x".format(it) }
    /** The clocks of Romania, where the folder was made: two nights a year are an hour longer or shorter. */ fun store(home: File, scope: CoroutineScope): Store { Night.zone = java.time.ZoneId.of("Europe/Bucharest"); Sound.play = { _, _, _ -> }; return Store(home, scope) { DAY } }
    fun settled(st: Store) { val end = System.nanoTime() + 60_000_000_000; while (st.snap?.data !== st.data) { check(System.nanoTime() < end) { "no numbers after a minute" }; Thread.sleep(20) }; Thread.sleep(300); while (st.snap?.data !== st.data) Thread.sleep(20) }

    /** What is on the disk, entry by entry, read past the app. */
    fun disk(home: File): Map<String, String> = java.util.TreeMap<String, String>().also { out ->
        DriverManager.getConnection("jdbc:sqlite:" + File(home, "studio.db").path).use { c ->
            fun table(q: String, name: String, json: Boolean) = c.createStatement().use { s -> s.executeQuery(q).use { r -> while (r.next()) { val v = r.getString(2); out["$name|${r.getString(1)}"] = if (json) sha(canon(JSONObject(v))) else if (v.length > 80) sha(v) else v } } }
            table("SELECT date,json FROM days", "day", true); table("SELECT id,json FROM tx", "tx", true); table("SELECT name,json FROM themes", "theme", true); table("SELECT id,json FROM branches", "plan", true); table("SELECT k,v FROM flags", "flag", false)
            c.createStatement().use { s -> s.executeQuery("SELECT k,json FROM docs").use { r -> while (r.next()) { val k = r.getString(1); val o = JSONObject(r.getString(2)); o.keys().forEach { x -> out["doc|$k|$x"] = sha(canon(o.get(x))) } } } } }
        File(home, "pictures").listFiles()?.forEach { out["picture|${it.name}"] = "${it.length()}" }
        File(home, "pc-time.json").let { if (it.exists()) out["pctime"] = sha(canon(JSONObject(it.readText()))) } }
    private fun canon(o: Any?): String = when (o) { is JSONObject -> o.keys().asSequence().sorted().joinToString(",", "{", "}") { "$it:" + canon(o.get(it)) }; is org.json.JSONArray -> (0 until o.length()).joinToString(",", "[", "]") { canon(o.get(it)) }; is Number -> "%.9f".format(java.util.Locale.ROOT, o.toDouble()); else -> o.toString() }

    /** What the app shows: settings, scores of each day, money, flights, experiments, levels. Lines with "text|" are sentences. */
    fun seen(st: Store): Map<String, String> = java.util.TreeMap<String, String>().also { out -> val sn = st.snap!!; val e = sn.e
        out["set|theme"] = st.theme.name; out["set|theme all"] = sha(canon(st.theme.json())); out["set|themes"] = st.themes.joinToString { it.name + " " + sha(canon(it.json())) }; out["set|follow"] = "${st.follow} ${st.dayTheme} ${st.nightTheme}"
        out["set|effects"] = st.fx.map { it.name }.sorted().toString(); out["set|loud"] = "${st.loud}"; out["set|pet"] = "${st.flag("pet")} ${st.petSize} ${st.petOutside} ${st.toss}"; out["set|tray"] = "${st.tray}"; out["set|backup"] = st.backupFolder; out["set|welcomed"] = "${st.welcomed}"; out["set|plans"] = st.branches().joinToString { it.name }; out["set|linked"] = "${st.linked}"
        out["n|days"] = "${st.data.days.size}"; out["n|purchases"] = "${st.data.txs.size}"; out["n|amount"] = "%.2f".format(java.util.Locale.ROOT, st.data.txs.sumOf { it.amount }); out["n|achievements"] = "${st.data.feats.size}"
        for (s in S.entries) for (i in 0 until e.n) if (s == S.LIFE || s in e.cats.map { S.of(it) }) out["score|${s.name}|${e.date(i)}"] = num(e[s][i])
        for (s in S.entries) out["stat|${s.name}"] = sha(e[s].joinToString { num(it) }); for (m in M.entries) out["met|${m.name}"] = sha(e[m].joinToString { num(it) }); for (s in com.lifetracker.app.engine.Streak.entries) out["streak|${s.name}"] = "${e.streakNow(s)} ${e.streakBest(s)} " + sha(e[s].joinToString())
        for (h in 0 until HABIT_SLOTS) out["habit|$h"] = "${e.habitNames[h].last()} ${e.habitNow(h)} ${e.habitBest(h)}"
        for (c in sn.conquests) { val g = sn.flight(c); out["flight|${c.id}"] = "${c.name} ${g.fate} day ${g.day} held ${g.wins} best ${g.best} ground ${num(g.ground)} goal ${g.goal?.id} open ${g.open.map { it.idea.id }}" }
        for (x in st.data.trials) out["experiment|${x.id}"] = "${x.what} ${x.running(sn.today)} ${x.done(sn.today)} " + (e.answer(x)?.let { "${num(it.on)} ${num(it.off)} ${it.daysOn} ${it.daysOff} ${it.real} ${it.better} ${num(it.least)}" } ?: "-")
        deep("money", sn.money, out); deep("plan", sn.plan, out); deep("level", sn.levels, out); sn.conquests.forEach { deep("fly|${it.id}", sn.flight(it), out) }; deep("forecast", sn.fc, out) }
    fun num(v: Double) = if (v.isNaN()) "-" else "%.6f".format(java.util.Locale.ROOT, v)

    /** Follows everything an object can tell, as far as it consists of numbers, words and lists. */
    private fun deep(at: String, x: Any?, out: MutableMap<String, String>, depth: Int = 0, over: List<Any> = emptyList()) { when (x) {
        null -> out[at] = "null"; is Double -> out[at] = num(x); is Float -> out[at] = num(x.toDouble()); is Number, is Boolean, is Enum<*>, is Char -> out[at] = "$x"; is String -> out["text|$at"] = x
        is DoubleArray -> out[at] = "${x.size} " + sha(x.joinToString { num(it) }); is IntArray -> out[at] = "${x.size} " + sha(x.joinToString()); is BooleanArray -> out[at] = "${x.size} " + sha(x.joinToString())
        is Array<*> -> deep(at, x.toList(), out, depth, over)
        is Map<*, *> -> { out["$at|size"] = "${x.size}"; if (depth < 5) x.entries.sortedBy { "${it.key}" }.take(80).forEach { (k, v) -> deep("$at|${k.toString().take(60)}", v, out, depth + 1, over) } }
        is Set<*> -> { out["$at|size"] = "${x.size}"; if (x.all { it is Number || it is String || it is Enum<*> }) out[at] = sha(x.map { "$it" }.sorted().toString()) }
        is Iterable<*> -> { val l = x.toList(); out["$at|size"] = "${l.size}"; if (depth < 5) l.takeLast(40).forEachIndexed { i, v -> deep("$at|$i", v, out, depth + 1, over) } }
        is Snap, is Engine, is AppData, is Function<*> -> {}
        else -> if (x.javaClass.name.startsWith("com.lifetracker") && depth < 5 && over.none { it === x }) for (m in x.javaClass.methods.sortedBy { it.name }) { if (m.parameterCount > 0 || Modifier.isStatic(m.modifiers) || !m.name.startsWith("get") || m.name == "getClass" || '$' in m.name || '-' in m.name) continue; m.isAccessible = true
            deep("$at.${m.name.drop(3)}", runCatching { m.invoke(x) }.getOrElse { "broken: ${it.cause}" }, out, depth + 1, over + x) } } }

    /** The home somebody had with an older version: a year of days, purchases, budgets, flights, experiments, a theme of their own and every switch moved. Run by that older version. */
    fun fill(home: File, at: File) { val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob()); val st = store(home, scope); st.welcome(); val t = st.today; val a = Demo.make(t, 400)
        st.edit { a.copy(feats = FEATS.take(40).withIndex().associate { (i, f) -> f.id to t - i * 9 }, marks = mapOf("effects" to 1), prefs = a.prefs + mapOf("coin" to "EUR"), categories = a.categories + "Aquarium", txs = a.txs + Tx("own1", t - 3, "Expense", 12.34, category = "Aquarium", note = "Snails, größte Auswahl ăâîșț")) }; settled(st)
        st.setDay(t - 1) { it.copy(note = "Written in the old version. ăâîșț \uD83D\uDE80") }; st.undo(); st.redo(); settled(st)
        val own = PRESETS[1].copy(name = "My evening", text = 1.15f, corner = 9f, glow = .2f); st.shape(own); st.fx(Fx.entries.take(3).toSet()); st.loud(.35f); st.petSize(1.5f); st.toss(7); st.stayInTray(true); st.choosePet(PETS.last())
        st.keepBranch(Branch("b1", "More sleep", t - 5, 2, mapOf(t + 1 to mapOf(S.SLEEP to 8.5), t + 9 to mapOf(S.STEPS to 9000.0)))); val desk = Desk(st, scope).also { it.roam = Roam.OFF }; desk.page = Page.MONEY; desk.keep()
        st.flag("bits", "{}"); st.flag("lang", "EN"); st.flag("remind", "21:30"); st.flag("pomo", "50"); runBlocking { st.settle() }; settled(st)
        val s = Stage(1440, 900) { Themed(st.theme) { Studio(st, desk) { null } } }; var n = 0L; for (p in Page.entries) { desk.page = p; repeat(6) { n += 200_000_000; s.render(n) } }; s.close(); settled(st); runBlocking { st.settle() }
        st.saveBackup(File(at, "backup.json")); st.saveLocked(File(at, "backup-locked.json"), "test"); val end = System.nanoTime() + 20_000_000_000; while (st.saved < 2 && System.nanoTime() < end) Thread.sleep(50); check(st.saved >= 2) { "no backup: ${st.error}" }
        st.close(); scope.cancel()
        // written down after a restart, as the newer version will see it too
        val again = CoroutineScope(Dispatchers.Unconfined + SupervisorJob()); val z = store(home, again); settled(z); write(File(at, "seen.txt"), seen(z)); runBlocking { z.settle() }; z.close(); again.cancel(); write(File(at, "disk.txt"), disk(home)) }
    fun write(f: File, m: Map<String, String>) = f.writeText(m.entries.joinToString("\n") { "${it.key}\t${it.value.replace("\n", " ")}" })
    fun read(s: String): Map<String, String> = s.lines().filter { '\t' in it }.associate { it.substringBefore('\t') to it.substringAfter('\t') }
}

/** An update must not lose a day. The folder in from-6.1.0.zip was made by the released 6.1.0 itself (Ledger.fill), with a list of everything that stood in it and everything 6.1.0 worked out from it. */
class UpdateTest {
    @AfterTest fun back() { Night.zone = null }
    private val files: Map<String, ByteArray> = UpdateTest::class.java.getResourceAsStream("/from-6.1.0.zip")!!.use { s -> val z = ZipInputStream(s); generateSequence { z.nextEntry }.associate { it.name to z.readBytes() } }
    private val wasDisk = Ledger.read(files.getValue("disk.txt").decodeToString()); private val wasSeen = Ledger.read(files.getValue("seen.txt").decodeToString())
    private fun folder() = Swept.later(File.createTempFile("update", "").apply { delete(); mkdirs() })
    private fun home() = folder().also { File(it, "studio.db").writeBytes(files.getValue("home/studio.db")) }
    private fun <T> open(home: File, f: (Store, CoroutineScope) -> T): T { val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob()); val st = Ledger.store(home, scope); try { Ledger.settled(st); return f(st, scope).also { Ledger.settled(st); runBlocking { st.settle() }; assertNull(st.error) } } finally { st.close(); scope.cancel() } }
    /** What is gone or different. New lines are fine, a new version may know more. */
    private fun same(was: Map<String, String>, now: Map<String, String>, what: String, free: (String) -> Boolean = { false }) { val l = was.filter { (k, v) -> !free(k) && now[k] != v }.map { (k, v) -> "$k: $v -> ${now[k]}" }; if (l.isNotEmpty()) File("build/update-$what.txt").apply { parentFile.mkdirs() }.writeText(l.joinToString("\n")); assertTrue(l.isEmpty(), "$what, ${l.size} of ${was.size} changed:\n" + l.take(25).joinToString("\n")) }
    /** Opens every page once, as somebody does who looks around after the update. */
    private fun browse(st: Store, scope: CoroutineScope) { val desk = Desk(st, scope).also { it.roam = Roam.OFF }; val s = Stage(1440, 900) { Themed(st.theme) { Studio(st, desk) { null } } }; var t = 0L; try { for (p in Page.entries) { desk.page = p; repeat(5) { t += 200_000_000; s.render(t) } } } finally { s.close() } }
    /** Small notes of the app to itself: which version, which day, which page was open, what was already shown. */
    private val own = setOf("flag|version", "flag|proof", "flag|seen", "flag|desk", "flag|finished", "flag|ship.shown")
    /** Sentences may be written better, and a list of ready ideas may grow. Numbers stay. */ private fun words(k: String) = k.startsWith("text|")

    @Test fun nothingIsLost() { val home = home(); assertEquals(wasDisk, Ledger.disk(home).filterKeys { it in wasDisk }); assertTrue(wasDisk.size > 1000 && wasSeen.size > 10_000)
        open(home) { st, scope -> assertEquals(VERSION != "6.1.0", st.updated); assertTrue(st.welcomed); same(wasSeen, Ledger.seen(st), "numbers", ::words); browse(st, scope) }
        same(wasDisk, Ledger.disk(home), "entries") { it in own || it.startsWith("flag|patches:") }
        // and the day after, when it is opened again
        open(home) { st, _ -> same(wasSeen, Ledger.seen(st), "numbers-again", ::words) } }
    @Test fun backupsComeIn() { for ((n, password) in listOf("backup.json" to null, "backup-locked.json" to "test")) { val at = folder(); val f = File(at, n).apply { writeBytes(files.getValue(n)) }; val home = File(at, "home")
            open(home) { st, _ -> st.bringIn(f); if (password != null) { assertEquals(f, st.locked); st.bringIn(f, "wrong"); assertNotNull(st.error); assertTrue(st.data.days.isEmpty()); st.error = null; st.bringIn(f, password) } }
            open(home) { st, _ -> same(wasSeen.filterKeys { !it.startsWith("set|") }, Ledger.seen(st), "numbers-$n", ::words) }
            same(wasDisk.filterKeys { it.substringBefore('|') in setOf("day", "tx", "doc") }, Ledger.disk(home), "entries-$n") } }
    @Test fun emptyFolder() { val home = File(folder(), "new"); open(home) { st, scope -> assertFalse(st.welcomed); assertFalse(st.updated); assertEquals(PRESETS[0].name, st.theme.name); assertTrue(st.data.days.isEmpty() && st.data.txs.isEmpty()); browse(st, scope); st.welcome(); st.fresh(); Ledger.settled(st); browse(st, scope); st.setDay(st.today) { it.copy(note = "First day") } }
        open(home) { st, _ -> assertTrue(st.welcomed); assertEquals("First day", st.data.days[st.today]?.note); assertEquals(1, st.data.days.size) } }
}
