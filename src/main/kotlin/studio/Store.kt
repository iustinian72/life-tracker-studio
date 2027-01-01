package com.lifetracker.studio

import androidx.compose.runtime.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.util.Base64
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.min

val HOME: File by lazy { (System.getProperty("lt.home") ?: System.getenv("LT_HOME"))?.let(::File) ?: Host.home() }
/** Windows keeps what a Store app writes to AppData in a private place and deletes it with the app. So the Store version keeps its data in the user's own folder, and starts with a copy of what the other version had. */
/** Writes a file so that it is either the old one or the new one, never half of it: first next to it, then swapped. A power cut in between leaves the old file. */
fun File.swapIn(text: String) { absoluteFile.parentFile?.mkdirs(); val part = File("$path.part"); try { java.io.FileOutputStream(part).use { it.write(text.toByteArray()); it.fd.sync() }; val o = java.nio.file.StandardCopyOption.REPLACE_EXISTING; try { java.nio.file.Files.move(part.toPath(), toPath(), o, java.nio.file.StandardCopyOption.ATOMIC_MOVE) } catch (_: java.nio.file.AtomicMoveNotSupportedException) { java.nio.file.Files.move(part.toPath(), toPath(), o) } } finally { part.delete() } }
fun moveIn(old: File, new: File): File { if (!new.exists() && old.isDirectory) { val part = File(new.path + ".part"); part.deleteRecursively(); if (runCatching { old.copyRecursively(part) { f, _ -> if (f.name in setOf("lock", "show", "quit")) OnErrorAction.SKIP else OnErrorAction.TERMINATE } }.getOrDefault(false)) part.renameTo(new) else part.deleteRecursively() }; return new }

/** How often each kind of use still counts for an achievement. */
private val MARKS: Map<String, Int> by lazy { FEATS.filter { it.id.startsWith("m") && it.group in setOf("Exploring", "Secrets", "Company") }.groupBy { it.id.drop(1).substringBefore("x" + it.need) }.mapValues { (_, l) -> l.maxOf { it.need } } }

/** Everything the windows show. Data is never changed in place, so undo is just the version before. */
class Store(val home: File = HOME, private val scope: CoroutineScope, /** Which day it is. Tests play through midnight with it. */ private val clock: () -> LocalDate = LocalDate::now) {
    private var mended: String? = null
    private val db = open()
    /** On its way to the disk. Read from here until it is there, or a slow disk would answer with what was before. */ private class Noted(val v: String); private val noted = java.util.concurrent.ConcurrentHashMap<String, Noted>()
    /** A new version may bring a theme with a name somebody already used for one of their own. Theirs is renamed once and stays chosen, so neither covers the other. */
    init { val taken = (PRESETS + PHONE_THEMES).map { it.name }.toSet(); val own = db.themes(); own.filter { it.name in taken }.forEach { t -> val n = generateSequence(1) { it + 1 }.map { if (it == 1) "My ${t.name}" else "My ${t.name} $it" }.first { x -> x !in taken && own.none { it.name == x } }; db.keep(t.copy(name = n)); db.dropTheme(t.name); listOf("theme", "day", "night").forEach { k -> if (db.flag(k) == t.name) db.flag(k, n) } } }
    /** A damaged file is put aside, never deleted, and the newest backup takes its place. */
    private fun open(): Db { val f = File(home, "studio.db"); for (n in 1..4) try { return Db(f).also { d -> val v = d.flag("version"); if (newer(v)) { d.close(); throw NewerData(v!!) } } } catch (x: NewerData) { throw x } catch (x: Exception) { if (!broken(x)) { if (n == 4) throw java.io.IOException("Another program is using the data file. Close it and try again.", x); Thread.sleep(700L * n); continue }; val t = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")); listOf("", "-wal", "-shm").forEach { e -> File(f.path + e).let { if (it.exists()) it.renameTo(File(home, "damaged-$t.db$e")) } }; val d = Db(f); val b = copies().firstOrNull { runCatching { d.save(AppData(), AppData.restore(it.readText())) }.isSuccess }; mended = "The data file was damaged and has been put aside. " + if (b != null) "Your data is back from ${b.nameWithoutExtension}." else "There was no backup to go back to."; return d }; error("not reached") }
    /** Really damaged, not only in use by a backup or an antivirus. Only then may a copy take its place. */ private fun broken(x: Throwable) = generateSequence(x) { it.cause }.any { val m = it.message.orEmpty(); m == "damaged" || "SQLITE_CORRUPT" in m || "SQLITE_NOTADB" in m || "malformed" in m || "not a database" in m }
    /** Entries that make no sense are kept as they were, for whoever can still read them. */
    private fun aside(l: List<BadRow>) { runCatching { File(home, "damaged-entries.json").appendText(l.joinToString("") { it.json().toString() + "\n" }) } }
    private val disk = Dispatchers.IO.limitedParallelism(1)
    private var own = db.read().let { r -> if (r.bad.isNotEmpty()) { aside(r.bad); mended = "${r.bad.size} damaged entries were put aside, in a file next to your data. Everything else is here." }; r.data }
    var today by mutableStateOf(clock().toEpochDay().toInt()); private set
    init { Eyes.on = db.flag("eyes") == "1"; OurMoon.on = db.flag("ourmoon") == "1" }
    var demo by mutableStateOf(db.flag("demo") == "1"); private set
    var data by mutableStateOf(if (demo) sample() else own); private set
    var snap by mutableStateOf<Snap?>(null); private set
    /** Milliseconds the last full calculation took. */ var took by mutableStateOf(0L); private set
    var error by mutableStateOf<String?>(null)
    var theme by mutableStateOf((PRESETS + db.themes() + PHONE_THEMES).let { l -> l.firstOrNull { it.name == db.flag("theme") } ?: l[0] }); private set
    /** Undo and redo keep only the pieces that changed, so they never take back what arrived from the phone. */
    private val back = ArrayDeque<Map<String, String?>>(); private val fore = ArrayDeque<Map<String, String?>>()
    /** The synced side. Only touched on [disk], one thing after another. */ private val side = db.stamps().let { s -> Side2(own, s, s.values.maxOfOrNull { it.seq } ?: 0L, "pc") } // made at once: later, it would take the first edit for the saved state
/** What is really on disk, and the edit times still to be written. A save that fails is tried again with everything since. */
    private var onDisk = own; private val unsaved = HashMap<String, Stamp>(); private var behind = false
    private fun commit(): Boolean = try { db.save(onDisk, side.data, unsaved); onDisk = side.data; unsaved.clear(); if (behind) { behind = false; error = null }; true } catch (x: Exception) { error = "Saving doesn't work right now: ${x.message}. Your changes are kept and saved again in a moment."; if (!behind) { behind = true; scope.launch { while (behind) { delay(3000); withContext(disk) { if (behind) commit() } } } }; false }
    private fun store(old: AppData, new: AppData) { scope.launch(disk) { unsaved += side.edited(new, System.currentTimeMillis(), old); commit() } }
    /** Small things to write down. When that fails, it is said, and nothing else stops. */
    private fun later(f: () -> Unit) = scope.launch(disk) { try { f() } catch (x: Exception) { error = "Saving failed: ${x.message}" } }
    var canUndo by mutableStateOf(false); private set
    var canRedo by mutableStateOf(false); private set
    private var job: Job? = null
    /** One at a time: when somebody clicks quickly, the numbers of an older click stop halfway instead of slowing down the newest. */
    @OptIn(ExperimentalCoroutinesApi::class) private val sums = Dispatchers.Default.limitedParallelism(1)
    /** Pixels per dp of the window, for dragging. */ var density = 1f

    private fun sample() = Demo.make(today, 400)
    /** Achievements just earned, waiting to be shown. */ val fresh = mutableStateListOf<Feat>()
    fun seen(f: Feat) { fresh.remove(f) }
    /** Changes that undo doesn't touch. */
    @Synchronized private fun quiet(f: (AppData) -> AppData) { val old = data; val new = f(old); if (new == old) return; data = new; recompute(); if (!demo) { own = new; store(old, new) } }
    /** Hands out what was earned, at the phone's pace. In sample data everything earned is spread over the year. */
    private fun award(s: Snap, earned: List<Feat>) { if (s.data !== data || !s.data.featsOn) return; if (demo) { if (s.data.feats.isEmpty() && earned.isNotEmpty()) quiet { a -> a.copy(feats = earned.withIndex().associate { (i, f) -> f.id to today - (i * 37) % 380 }) }; return }; val l = s.wins.let { it.waiting.take(it.today) }; if (l.isEmpty()) return; fresh.addAll(l); quiet { a -> a.copy(feats = a.feats + l.associate { it.id to today }) } }

    private fun recompute() { job?.cancel(); val a = data; val t = today; com.lifetracker.app.engine.Lang.mine(a); Speech.pay((if (demo) own else a).prefs["coin"]); Livery.now = Livery.of(a.prefs)
        job = scope.launch { val s = withContext(sums) { ensureActive(); val at = System.nanoTime(); Snap(a, t).also { ensureActive(); it.w.open; ensureActive(); it.ins.topLaws } to (System.nanoTime() - at) / 1_000_000 }; snap = s.first; took = s.second; val l = withContext(Dispatchers.Default) { if (!a.featsOn) emptyList() else if (demo) (if (a.feats.isEmpty()) earned(Deeds(s.first)) else emptyList()) else { s.first.wins; emptyList() } }; award(s.first, l) } }
    private fun set(new: AppData) { val old = data; data = new; recompute(); if (demo) return; own = new; store(old, new) }
    private fun marks() { canUndo = back.isNotEmpty(); canRedo = fore.isNotEmpty() }

    /** What takes [new] back to [old]. Achievements are never taken back. */
    private fun undoOf(old: AppData, new: AppData) = changes(new, old).filterKeys { !it.startsWith("feat/") && !it.startsWith("mark/") }
    private fun step(a: ArrayDeque<Map<String, String?>>, z: ArrayDeque<Map<String, String?>>) { val c = a.removeLastOrNull() ?: return; val old = data; val new = patch(old, c); z.addLast(undoOf(old, new)); set(new); marks() }
    /** One change at a time, so none is built on data that another one just replaced. */
    @Synchronized fun edit(f: (AppData) -> AppData) { val new = f(data); if (new == data) return; back.addLast(undoOf(data, new)); if (back.size > 200) back.removeFirst(); fore.clear(); set(new); marks() }
    /** Counts something for the achievements, the way the phone does. Undo doesn't take it back. */
    fun mark(k: String) { if (demo || !data.featsOn) return; val top = MARKS[k] ?: 0; if ((data.marks[k] ?: 0) < top) quiet { it.copy(marks = it.marks + (k to min(top, (it.marks[k] ?: 0) + 1))) } }
    /** Writes down regular payments that fell due. With a phone connected the phone does it, so only one side keeps count. */
    fun renew(day: Int = today) { if (demo || linked || day < LOCK) return; val last = db.flag("seen")?.toIntOrNull(); if (last != null && day - last > 60 && own.subs.any { it.active && it.auto }) { jump = last; return }; jump = null; if (last != day) flag("seen", "$day"); val (t, s) = data.renew(day); if (t.isNotEmpty() || s != data.subs) quiet { it.copy(subs = s, txs = it.txs + t) }; val f = data.flex(day); if (f.isNotEmpty()) quiet { a -> a.copy(goals = a.goals + f.map { (k, v) -> k to ((a.goals[k] ?: emptyList()).filter { it.date != day } + Change(day, v)).sortedBy { it.date } }) } }
    /** The last day the app was used, when so much time went by that the PC's clock may be wrong. Payments wait for an answer. */ var jump by mutableStateOf<Int?>(null); private set
    fun rightDate() { flag("seen", "$today"); jump = null; scope.launch { withContext(disk) { }; renew() } }
    fun wrongDate() { jump = null }
    /** Habits with a rule that had to wait for the end of the day. */
    fun selfTick() { if (demo) return; val new = data.selfDue(today); if (new.isNotEmpty()) quiet { it.copy(days = it.days + new) } }
    /** What another app knew. Only blanks are filled, a copy is made first, and undo takes it back. */
    fun bring(p: Past): Boolean = try { if (!demo) keepCopy(why = "before-import"); edit { it.bring(p, today) }; mark("past"); true } catch (x: Exception) { error = "Nothing was brought in, because the backup before it failed: ${x.message}"; false }
    fun day(d: Int) = data.days[d] ?: DayLog()
    /** Days that can be filled in: from the first day until today. Sample data has no limits. */
    fun canLog(d: Int) = d <= today && (demo || d >= data.start)
    /** Changes to settings that wait for a yes. */ val draft = Draft(this); val shown: AppData get() = draft.over(data)
    /** The day whose sports are being chosen, or null. */ var sporting by mutableStateOf<Int?>(null)
    fun setDay(d: Int, f: (DayLog) -> DayLog) = edit { a -> val old = a.days[d] ?: DayLog(); val l = a.selfTicked(d, f(old).owned(old), today); if (l == old) a else a.copy(days = if (l.blank) a.days - d else a.days + (d to l)) }
    /** A value that comes in by itself, such as measured PC time. Undo leaves it alone. */
    fun fill(d: Int, f: (DayLog) -> DayLog) { if (canLog(d)) quiet { a -> val l = f(a.days[d] ?: DayLog()); a.copy(days = if (l.blank) a.days - d else a.days + (d to l)) } }
    fun undo() = step(back, fore)
    fun redo() = step(fore, back)

    var themes by mutableStateOf(db.themes()); private set
    fun branches(): List<Branch> = if (demo) emptyList() else db.branches()
    fun keepBranch(b: Branch) { if (!demo) later { db.keep(b) } }
    fun dropBranch(id: String) { if (!demo) later { db.dropBranch(id) } }
    fun flag(k: String): String? = noted[k]?.v ?: db.flag(k)
    /** Whether the pet walks over the taskbar while the window is closed. */ var petOutside by mutableStateOf(db.flag("petout") == "1"); private set
    fun petOut(on: Boolean) { petOutside = on; flag("petout", if (on) "1" else "0"); if (on) stayInTray(true) }
    private var petPick by mutableStateOf(db.flag("pet"))
    /** The one who keeps you company. Chosen once, it is the same one on the phone. */
    val pet: Pet get() = petOf(if (demo) petPick else data.prefs["pet"] ?: petPick)
    private var petTried: Pet? = null
    /** Sums stay the numbers they are: nothing is converted. Only a click sets it, never a guess, because it reaches the phone. */ fun setCoin(code: String) { val f = { a: AppData -> a.copy(prefs = a.prefs + ("coin" to code)) }; if (demo) { val old = own; own = f(own); store(old, own); recompute() } else edit(f) }
    fun choosePet(p: Pet) { if (petPick != null && petPick != p.key) mark("bothpets"); petPick = p.key; flag("pet", p.key); if (demo) petTried = p else edit { it.copy(prefs = it.prefs + ("pet" to p.key)) } }
    fun flag(k: String, v: String) { val n = Noted(v); noted[k] = n; later { db.flag(k, v); noted.remove(k, n) } }
    /** What is there only for the eye. */ var fx by mutableStateOf(Fx.read(db.flag("fx"))); private set
    /** Whether the effects were chosen, or are still as they came. */ var fxOwn by mutableStateOf(db.flag("fx") != null); private set
    fun fx(l: Set<Fx>) { if ((l - fx).isNotEmpty()) mark("effects"); fx = l; fxOwn = true; flag("fx", l.joinToString(",") { it.name }) }
    /** Sound, from 0, silent, to 1. */ var loud by mutableStateOf(db.flag("loud")?.toFloatOrNull()?.coerceIn(0f, 1f) ?: .6f); private set
    init { Sound.loud = loud }
    fun loud(v: Float) { loud = v; Sound.loud = v; flag("loud", "$v") }
    /** How large the pet is, 1 as usual. */ var petSize by mutableStateOf(db.flag("petsize")?.toFloatOrNull()?.coerceIn(.5f, 2.5f) ?: 1f); private set
    fun petSize(v: Float) { petSize = v; flag("petsize", "$v") }
    /** The best throw of a pet. */ var toss by mutableStateOf(db.flag("toss")?.toIntOrNull() ?: 0); private set
    fun toss(n: Int) { toss = n; flag("toss", "$n") }
    /** The code friends know this account by. The same on the phone, once both are connected. */
    fun account(): String = data.prefs["id"] ?: if (demo) "0".repeat(16) else newAccount().also { id -> quiet { it.copy(prefs = it.prefs + ("id" to id)) } }
    /** Your card as others see it. */ fun me(): Side? = snap?.let { sideOf(it, account(), VERSION) }
    val shelf: Shelf? by derivedStateOf { snap?.let(::Shelf) }
    // ---------- themes ----------
    var follow by mutableStateOf(Follow.entries.firstOrNull { it.name == db.flag("follow") } ?: Follow.ONE); private set
    var dayTheme by mutableStateOf(db.flag("day") ?: "Paper"); private set
    var nightTheme by mutableStateOf(db.flag("night") ?: "Graphite"); private set
    private fun named(n: String) = (PRESETS + themes + PHONE_THEMES).firstOrNull { it.name == n }
    fun pickNamed(n: String) { named(n)?.let(::pick) }
    /** The theme that is due now, when it changes by itself. */
    private fun due() { val n = when (follow) { Follow.ONE -> return; Follow.DAY -> if (LocalTime.now().hour in 7..19) dayTheme else nightTheme; Follow.SEASON -> seasonOf(today).let { if (LocalTime.now().hour in 7..19) it else "$it, dark" } }; named(n)?.let { if (it != theme) theme = it } }
    fun followWith(f: Follow) { follow = f; flag("follow", f.name); due() }
    fun pair(day: String, night: String) { dayTheme = day; nightTheme = night; flag("day", day); flag("night", night); due() }
    fun pick(t: Theme) { theme = t; follow = Follow.ONE; flag("follow", "ONE"); flag("theme", t.name) }
    /** A change to the theme in use. Built-in ones are copied first. */
    fun shape(t: Theme) { val n = if (themes.any { it.name == t.name }) t else t.copy(name = generateSequence(1) { it + 1 }.map { if (it == 1) "My ${t.name}" else "My ${t.name} $it" }.first { x -> named(x) == null }); themes = (themes.filter { it.name != n.name } + n).sortedBy { it.name }; pick(n); keeping?.cancel(); keeping = scope.launch { delay(300); withContext(disk) { db.keep(n) } } }
    private var keeping: Job? = null
    fun renameTheme(t: Theme, n: String) { keeping?.cancel(); val x = t.copy(name = n); themes = (themes.filter { it.name != t.name } + x).sortedBy { it.name }; pick(x); later { db.dropTheme(t.name); db.keep(x) } }
    fun dropTheme(t: Theme) { keeping?.cancel(); themes = themes.filter { it.name != t.name }; pick(PRESETS[0]); later { db.dropTheme(t.name) } }
    /** Pictures are copied here, so the theme survives when the original is moved. */
    fun picture(f: File): String? = try { require(f.length() < 40_000_000) { "it is over 40 MB" }; org.jetbrains.skia.Image.makeFromEncoded(f.readBytes()).close(); val to = File(home, "pictures").apply { mkdirs() }.let { File(it, "${newId()}.${f.extension}") }; f.copyTo(to); to.path } catch (x: Exception) { error = "This picture could not be used: ${x.message}"; null }
    fun saveTheme(t: Theme, f: File) { try { val o = t.json(); if (t.picture.isNotEmpty() && File(t.picture).exists()) o.put("image", Base64.getEncoder().encodeToString(File(t.picture).readBytes())).put("imageType", File(t.picture).extension); (if (f.name.endsWith(".json")) f else File(f.path + ".theme.json")).swapIn(o.toString(1)) } catch (x: Exception) { error = "The theme could not be saved: ${x.message}" } }
    fun openTheme(f: File) { try { val o = JSONObject(f.readText()); var t = Theme.of(o); if (o.has("image")) { val p = File(home, "pictures").apply { mkdirs() }.let { File(it, "${newId()}.${o.optString("imageType", "png").filter(Char::isLetterOrDigit).take(5)}") }; val b = Base64.getDecoder().decode(o.getString("image")); org.jetbrains.skia.Image.makeFromEncoded(b).close(); p.writeBytes(b); t = t.copy(picture = p.path) } else t = t.copy(picture = "", backdrop = if (t.backdrop == Backdrop.PICTURE) Backdrop.PLAIN else t.backdrop)
        val n = generateSequence(1) { it + 1 }.map { if (it == 1) t.name else "${t.name} $it" }.first { x -> named(x) == null }; t = t.copy(name = n); themes = (themes + t).sortedBy { it.name }; pick(t); val k = t; later { db.keep(k) } } catch (x: Exception) { error = "This is not a theme file: ${x.message}" } }
    fun showSample(on: Boolean) { if (on == demo) return; demo = on; back.clear(); fore.clear(); marks(); data = if (on) sample() else own; snap = null; recompute(); later { db.flag("demo", if (on) "1" else "0") }; if (!on) petTried?.let { petTried = null; if (it !== pet) choosePet(it) } }
    fun tick() { due(); daily(); val t = clock().toEpochDay().toInt(); if (t != today) { today = t; if (demo) data = sample(); recompute(); renew(); selfTick() } }

    /** A backup made by the phone app. What was here before is kept as a file first, and undo brings it back. */
    fun bringIn(f: File, password: String? = null, /** Asks first when there is something to lose. */ ask: Boolean = false) { try { val raw = f.readText(); if (com.lifetracker.app.sync.Vault.locked(raw) && password == null) { locked = f; return }; val got = openBackup(if (password != null) com.lifetracker.app.sync.Vault.unlock(raw, password) else raw); val a = got.data; locked = null; if (ask && hasOwn) { coming = Coming(f, password, a); return }; coming = null; if (got.bad.isNotEmpty()) error = "${got.bad.size} things in this backup could not be read and were left out."; showSample(false); keepCopy(); edit { a }; renew() } catch (x: Exception) { error = "This backup could not be read: ${x.message}" } }
    /** A backup that waits for your yes, because it would replace what is here. */
    class Coming(val file: File, val password: String?, val data: AppData); var coming by mutableStateOf<Coming?>(null)
    /** A backup that waits for its password. */ var locked by mutableStateOf<File?>(null)
    // ---------- the phone ----------
    /** Your own data, also while sample data is shown. */ val own0 get() = own
    val hasOwn get() = own.days.isNotEmpty() || own.txs.isNotEmpty()
    var lost by mutableStateOf(db.lost().map { it.second }); private set
    /** One meeting with the phone: takes its changes, returns what to send back and how much changed here. Called from the network's thread. */
    fun meet(ask: JSONObject, phone: String, last: Long): Pair<JSONObject, Int> = runBlocking { val gone = ArrayList<Lost>(); var written = true; val (answer, c) = withContext(disk) { if (ask.optBoolean("first") || ask.getJSONArray("ch").length() > 300) keepCopy(side.data, "before-sync"); val was = side.data; val r = side.merge(ask, phone, System.currentTimeMillis(), last, { unsaved += it }, gone::add); written = commit(); if (written && gone.isNotEmpty()) db.lost(gone); Triple(r, was, side.data) }.let { (r, was, now) -> r to Triple(was, now, changes(was, now)) }
        withContext(scope.coroutineContext.minusKey(Job)) { arrive(c.first, c.second, c.third); if (gone.isNotEmpty()) lost = db.lost().map { it.second } }; if (!written) throw java.io.IOException("not saved yet"); answer to c.third.size }
    /** Adds what came in to what's on screen, which may already be a step further. */
    @Synchronized private fun arrive(was: AppData, now: AppData, c: Map<String, String?>) { if (c.isEmpty()) return; own = if (own === was) now else patch(own, c); if (!demo) { data = own; recompute() } }
    fun bringBack(x: Lost) { edit { patch(it, mapOf(x.key to x.value)) }; lost = lost.filter { it !== x }; later { db.found(x.key, x.at) } }
    fun syncForget() { lost = emptyList(); later { db.forget() } }

    private fun keepCopy(own: AppData = this.own, why: String = "before-import") { if (own.days.isEmpty() && own.txs.isEmpty()) return
        val dir = File(home, "backups").apply { mkdirs() }; File(dir, "$why-${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss"))}.json").swapIn(AppData.backup(own))
        dir.listFiles { x -> x.name.startsWith("before-") }.orEmpty().sortedByDescending { it.lastModified() }.drop(20).forEach { it.delete() } }

    // ---------- backups and leaving ----------
    /** Grows when a file was written, so lists of files know. */ var saved by mutableStateOf(0); private set
    fun copies(): List<File> = File(home, "backups").listFiles { x -> x.name.endsWith(".json") }?.sortedByDescending { it.lastModified() } ?: emptyList()
    var backupFolder by mutableStateOf(db.flag("folder") ?: ""); private set
    /** The last daily copy that was read back and found complete. */ val proof get() = GoodCopy.of(db.flag("proof"))
    fun backupTo(p: String) { backupFolder = p; flag("folder", p); if (p.isNotEmpty()) daily(true) }
    private var dailyDone = 0
    /** Today's copy. Written once when the app opens and again when it closes. */
    private fun daily(again: Boolean = false) { val a = own; if (a.days.isEmpty() && a.txs.isEmpty() || dailyDone == today && !again) return; dailyDone = today; val name = "auto-${clock()}.json"; scope.launch { try { withContext(disk) { val t = AppData.backup(a); fun put(d: File) { d.mkdirs(); val f = File(d, name); f.swapIn(t); GoodCopy.read(f.readText(), a, System.currentTimeMillis()).let { p -> flag("proof", p.text()) }; d.listFiles { q -> Regex("auto-\\d{4}-\\d\\d-\\d\\d\\.json").matches(q.name) }.orEmpty().sortedByDescending { it.name }.drop(20).forEach { it.delete() } }; put(File(home, "backups")); if (backupFolder.isNotEmpty()) put(File(backupFolder)) }; cloud.send(); saved++ } catch (x: Exception) { error = "The daily backup failed: ${x.message}" } } }
    fun write(f: File, text: String) { scope.launch { try { withContext(disk) { f.swapIn("\uFEFF".takeIf { f.name.endsWith(".csv") }.orEmpty() + text) }; saved++ } catch (x: Exception) { error = "The file could not be written: ${x.message}" } } }
    fun saveBackup(f: File) = write(if (f.name.contains('.')) f else File(f.path + ".json"), AppData.backup(own))
    /** A backup only the password opens, here and on the phone. The password is not kept anywhere. */
    fun saveLocked(f: File, password: String) { val text = AppData.backup(own); scope.launch { try { withContext(disk) { (if (f.name.contains('.')) f else File(f.path + ".json")).swapIn(com.lifetracker.app.sync.Vault.of(password).lock(text)) }; saved++ } catch (x: Exception) { error = "The file could not be written: ${x.message}" } } }
    /** The page for a doctor. */ fun keepPdf(f: File, b: ByteArray) { scope.launch { try { withContext(disk) { f.writeBytes(b) }; saved++ } catch (x: Exception) { error = "The file could not be written: ${x.message}" } } }
    var tray by mutableStateOf(db.flag("tray") == "1"); private set
    fun stayInTray(on: Boolean) { tray = on; flag("tray", if (on) "1" else "0") }
    /** Set by the link, so a reset can let go of the phone first. */ var unlink: () -> Unit = {}; var linked by mutableStateOf(!db.flag("phone").isNullOrEmpty())
    /** The copy in Google Drive, when it is connected. */ val cloud by lazy { Cloud(this, scope) }
    // ---------- starting over ----------
    /** Achievements from zero. What you logged counts again, so many come back over the next weeks. */
    fun resetFeats() { if (!guarded()) return; fresh.clear(); quiet { it.copy(feats = emptyMap(), marks = emptyMap(), prefs = it.prefs - setOf("pf.pins", "pf.title")) }; mark("anew") }
    /** Goals, weights and target scores as they were on the first day. */
    fun resetGoals() { if (!guarded()) return; edit { a -> a.copy(goals = emptyMap(), nums = a.nums.filterKeys { k -> !k.startsWith("l_") && !k.startsWith("w_") && !k.startsWith("t_") && !k.startsWith("flex_") && k !in setOf("shareAvg", "shareMin", "easy") }) }; mark("anew") }
    /** The colours of the season, every effect as at the start. Themes you made stay in the list. */
    fun resetLook() { pick(PRESETS[0]); fx(Fx.USUAL); loud(.6f); mark("anew") }
    private fun guarded(always: Boolean = false): Boolean = try { if (!demo || always) keepCopy(why = "before-reset"); true } catch (x: Exception) { error = "Nothing was cleared, because the backup before it failed: ${x.message}"; false }
    /** Counts up when the app was put back to its first day, so windows can let go of what they remember. */ var born by mutableStateOf(0); private set
    /** As on the day it was installed: no data, no plans, no themes of your own, no settings. Backups stay. The welcome comes next. */
    fun factory() { if (!guarded(true)) return; /* a theme that is just being saved must not come back */ keeping?.cancel(); unlink(); cloud.disconnect(); showSample(false); edit { AppData() }; back.clear(); fore.clear(); marks(); fresh.clear(); themes = emptyList(); /* the theme everybody starts with. The one of the season is light by day */ follow = Follow.ONE; theme = PRESETS[0]; dayTheme = "Paper"; nightTheme = "Graphite"; fx = Fx.USUAL; loud(.6f); toss = 0; petSize = 1f; petPick = null; petOutside = false; backupFolder = ""; tray = false; jump = null; runCatching { File(home, "pc-time.json").delete() }; runCatching { File(home, "pictures").deleteRecursively() }; welcomed = false; born++; later { db.blank() } }
    fun reset() { try { keepCopy(why = "before-reset") } catch (x: Exception) { error = "Nothing was cleared, because the backup before it failed: ${x.message}"; return }; unlink(); showSample(false); edit { AppData() } }
    /** Waits until everything is on disk, with a last copy of the day. */
    suspend fun settle() { daily(true); keeping?.join(); yield(); withContext(disk) { }; yield(); withContext(disk) { if (behind) commit() }; if (cloud.on) withTimeoutOrNull(3000) { while (cloud.busy) delay(50) } }
    /** The welcome page shows until it was answered once, unless there is data already. */ var welcomed by mutableStateOf(db.flag("welcomed") != null || own.days.isNotEmpty() || demo); private set
    /** True once after an update. */ var updated by mutableStateOf(db.flag("version").let { it != null && it != VERSION })
    fun welcome() { welcomed = true; flag("welcomed", "1") }
    /** Someone new without a phone: the first day is today, or 1 January 2027 for those who are early. */
    fun fresh() { if (own.days.isEmpty() && today > own.start) edit { it.copy(start = today, balanceDate = today) } }
    /** After [settle]. Nothing works on this store any more. */
    fun close() { runCatching { db.close() } }
    private val waiting = HashMap<String, Job>()
    /** Runs [f] once things have been quiet for a moment, for sliders. */
    fun later(k: String, f: () -> Unit) { waiting[k]?.cancel(); waiting[k] = scope.launch { delay(250); f() } }

    init { flag("version", VERSION); recompute(); due(); daily(); renew(); selfTick(); mended?.let { error = it } } // last, once everything above exists
}

/** The data was last used by a later version, which may keep things this one would drop. */
class NewerData(v: String) : java.io.IOException("Your data was last used by version $v, and this is $VERSION. Install the newer one again, so that nothing gets lost.")
/** Whether [v] is a later version. The last number only stands for repairs. */
fun newer(v: String?, than: String = VERSION): Boolean { fun n(s: String): Int? = s.split('.').map { it.toIntOrNull() ?: return null }.let { it.getOrElse(0) { 0 } * 1000 + it.getOrElse(1) { 0 } }
    return (n(v ?: return false) ?: return false) > (n(than) ?: return false) }
