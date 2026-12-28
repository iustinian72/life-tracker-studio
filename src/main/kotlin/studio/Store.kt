package com.lifetracker.studio

import androidx.compose.runtime.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.*
import java.io.File
import java.time.*
import java.time.format.DateTimeFormatter

val HOME: File = File(System.getProperty("lt.home") ?: "${System.getenv("APPDATA")}/Life Tracker Studio")

/** Everything the windows show. Data is never changed in place, so undo is just the version before. */
class Store(private val home: File = HOME, private val scope: CoroutineScope) {
    private val db = Db(File(home, "studio.db"))
    private val disk = Dispatchers.IO.limitedParallelism(1)
    private var own = db.read()
    var today by mutableStateOf(LocalDate.now().toEpochDay().toInt()); private set
    var demo by mutableStateOf(db.flag("demo") == "1"); private set
    var data by mutableStateOf(if (demo) sample() else own); private set
    var snap by mutableStateOf<Snap?>(null); private set
    /** Milliseconds the last full calculation took. */ var took by mutableStateOf(0L); private set
    var error by mutableStateOf<String?>(null)
    var theme by mutableStateOf((PRESETS + db.themes()).let { l -> l.firstOrNull { it.name == db.flag("theme") } ?: l[0] }); private set
    private val back = ArrayDeque<AppData>(); private val fore = ArrayDeque<AppData>()
    var canUndo by mutableStateOf(false); private set
    var canRedo by mutableStateOf(false); private set
    private var job: Job? = null
    /** Pixels per dp of the window, for dragging. */ var density = 1f

    init { recompute() }
    private fun sample() = Demo.make(today, 400)
    /** Achievements just earned, waiting to be shown. */ val fresh = mutableStateListOf<Feat>()
    fun seen(f: Feat) { fresh.remove(f) }
    /** Changes that undo doesn't touch. */
    private fun quiet(f: (AppData) -> AppData) { val old = data; val new = f(old); if (new == old) return; data = new; recompute(); if (!demo) { own = new; scope.launch { try { withContext(disk) { db.save(old, new) } } catch (x: Exception) { error = "Saving failed: ${x.message}" } } } }
    /** Hands out what was earned, at the phone's pace. In sample data everything earned is spread over the year. */
    private fun award(s: Snap, earned: List<Feat>) { if (s.data !== data || !s.data.featsOn) return; if (demo) { if (s.data.feats.isEmpty() && earned.isNotEmpty()) quiet { a -> a.copy(feats = earned.withIndex().associate { (i, f) -> f.id to today - (i * 37) % 380 }) }; return }; val l = s.wins.let { it.waiting.take(it.today) }; if (l.isEmpty()) return; fresh.addAll(l); quiet { a -> a.copy(feats = a.feats + l.associate { it.id to today }) } }

    private fun recompute() { job?.cancel(); val a = data; val t = today
        job = scope.launch { val s = withContext(Dispatchers.Default) { val at = System.nanoTime(); Snap(a, t).also { it.w.open; it.ins.topLaws } to (System.nanoTime() - at) / 1_000_000 }; snap = s.first; took = s.second; val l = withContext(Dispatchers.Default) { if (!a.featsOn) emptyList() else if (demo) (if (a.feats.isEmpty()) earned(Deeds(s.first)) else emptyList()) else { s.first.wins; emptyList() } }; award(s.first, l) } }
    private fun set(new: AppData) { val old = data; data = new; recompute(); if (demo) return; own = new
        scope.launch { try { withContext(disk) { db.save(old, new) } } catch (x: Exception) { error = "Saving failed: ${x.message}" } } }
    private fun marks() { canUndo = back.isNotEmpty(); canRedo = fore.isNotEmpty() }

    fun edit(f: (AppData) -> AppData) { val new = f(data); if (new == data) return; back.addLast(data); if (back.size > 200) back.removeFirst(); fore.clear(); set(new); marks() }
    fun day(d: Int) = data.days[d] ?: DayLog()
    /** Days that can be filled in: from the first day until today. Sample data has no limits. */
    fun canLog(d: Int) = d <= today && (demo || d >= data.start)
    fun setDay(d: Int, f: (DayLog) -> DayLog) = edit { a -> val old = a.days[d] ?: DayLog(); val l = f(old).owned(old); if (l == old) a else a.copy(days = if (l.blank) a.days - d else a.days + (d to l)) }
    fun undo() { back.removeLastOrNull()?.let { fore.addLast(data); set(it.copy(feats = data.feats, marks = data.marks)); marks() } }
    fun redo() { fore.removeLastOrNull()?.let { back.addLast(data); set(it.copy(feats = data.feats, marks = data.marks)); marks() } }

    var themes by mutableStateOf(db.themes()); private set
    fun branches(): List<Branch> = if (demo) emptyList() else db.branches()
    fun keepBranch(b: Branch) { if (!demo) scope.launch(disk) { db.keep(b) } }
    fun dropBranch(id: String) { if (!demo) scope.launch(disk) { db.dropBranch(id) } }
    fun flag(k: String): String? = db.flag(k)
    fun flag(k: String, v: String) { scope.launch(disk) { db.flag(k, v) } }
    val shelf: Shelf? by derivedStateOf { snap?.let(::Shelf) }
    fun pick(t: Theme) { theme = t; scope.launch(disk) { db.flag("theme", t.name) } }
    fun showSample(on: Boolean) { if (on == demo) return; demo = on; back.clear(); fore.clear(); marks(); data = if (on) sample() else own; snap = null; recompute(); scope.launch(disk) { db.flag("demo", if (on) "1" else "0") } }
    fun tick() { val t = LocalDate.now().toEpochDay().toInt(); if (t != today) { today = t; if (demo) data = sample(); recompute() } }

    /** A backup made by the phone app. What was here before is kept as a file first, and undo brings it back. */
    fun bringIn(f: File) { try { val a = AppData.restore(f.readText()); showSample(false); keepCopy(); edit { a } } catch (x: Exception) { error = "This backup could not be read: ${x.message}" } }
    private fun keepCopy() { if (own.days.isEmpty() && own.txs.isEmpty()) return
        val dir = File(home, "backups").apply { mkdirs() }; File(dir, "before-import-${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss"))}.json").writeText(AppData.backup(own))
        dir.listFiles().orEmpty().sortedByDescending { it.name }.drop(20).forEach { it.delete() } }
}
