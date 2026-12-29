package com.lifetracker.studio

import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import org.json.JSONObject
import java.io.File
import java.sql.*

/** The phone's three tables, plus what only the desktop keeps. */
class Db(file: File) : AutoCloseable {
    private val c: Connection = DriverManager.getConnection("jdbc:sqlite:" + file.apply { parentFile?.mkdirs() }.path)
    init { try {
        c.createStatement().use { s ->
            s.execute("PRAGMA busy_timeout=6000")
            s.executeQuery("PRAGMA quick_check(1)").use { check(it.next() && it.getString(1) == "ok") { "damaged" } }
            s.execute("PRAGMA journal_mode=WAL"); s.execute("PRAGMA synchronous=FULL")
            listOf("days(date INTEGER PRIMARY KEY, json TEXT NOT NULL)", "tx(id TEXT PRIMARY KEY, date INTEGER NOT NULL, json TEXT NOT NULL)", "docs(k TEXT PRIMARY KEY, json TEXT NOT NULL)",
                "sync(k TEXT PRIMARY KEY, at INTEGER NOT NULL, dev TEXT NOT NULL, seq INTEGER NOT NULL)", "lost(id INTEGER PRIMARY KEY AUTOINCREMENT, json TEXT NOT NULL)", "branches(id TEXT PRIMARY KEY, json TEXT NOT NULL)", "themes(name TEXT PRIMARY KEY, json TEXT NOT NULL)", "flags(k TEXT PRIMARY KEY, v TEXT NOT NULL)")
                .forEach { s.execute("CREATE TABLE IF NOT EXISTS $it") }
        }
        c.autoCommit = false; c.commit()
    } catch (x: Throwable) { c.close(); throw x } } // a file that can't be opened must not stay locked
    private fun <T> rows(q: String, f: (ResultSet) -> T): List<T> = c.createStatement().use { s -> s.executeQuery(q).use { r -> buildList { while (r.next()) add(f(r)) } } }
    private fun run(q: String, vararg p: Any) = c.prepareStatement(q).use { s -> p.forEachIndexed { i, v -> s.setObject(i + 1, v) }; s.executeUpdate() }
    @Synchronized private fun <T> tx(f: () -> T): T = try { f().also { c.commit() } } catch (x: Throwable) { c.rollback(); throw x }

    /** Everything that can be read, and what can't. One bad entry must not keep the rest from opening. */
    fun read(): Loaded = tx { load(rows("SELECT date,json FROM days") { it.getString(1) to it.getString(2) }, rows("SELECT id,json FROM tx ORDER BY date, rowid") { it.getString(1) to it.getString(2) }, rows("SELECT k,json FROM docs") { it.getString(1) to it.getString(2) }) }

    /** Writes only what changed, all of it or nothing. */
    fun save(old: AppData, new: AppData, stamps: Map<String, Stamp> = emptyMap()) = tx { stamps.forEach { (k, s) -> run("INSERT OR REPLACE INTO sync VALUES(?,?,?,?)", k, s.at, s.dev, s.seq) }
        if (old.days !== new.days) { (old.days.keys - new.days.keys).forEach { run("DELETE FROM days WHERE date=?", it) }
            new.days.forEach { (d, l) -> if (old.days[d] != l) run("INSERT OR REPLACE INTO days VALUES(?,?)", d, l.json().toString()) } }
        if (old.txs !== new.txs) { val was = old.txs.associateBy { it.id }; (was.keys - new.txs.map { it.id }.toSet()).forEach { run("DELETE FROM tx WHERE id=?", it) }
            new.txs.forEach { if (was[it.id] != it) run("INSERT INTO tx VALUES(?,?,?) ON CONFLICT(id) DO UPDATE SET date=excluded.date, json=excluded.json", it.id, it.date, it.json().toString()) } }
        val a = old.docs(); new.docs().forEach { (k, v) -> val s = v.toString(); if (s != a[k].toString()) run("INSERT OR REPLACE INTO docs VALUES(?,?)", k, s) }
    }
    fun stamps(): HashMap<String, Stamp> = tx { HashMap(rows("SELECT k,at,dev,seq FROM sync") { it.getString(1) to Stamp(it.getLong(2), it.getString(3), it.getLong(4)) }.toMap()) }
    fun lost(): List<Pair<Long, Lost>> = tx { rows("SELECT id,json FROM lost ORDER BY id DESC LIMIT 200") { r -> val o = JSONObject(r.getString(2)); fun s(k: String) = if (o.isNull(k)) null else o.getString(k)
        r.getLong(1) to Lost(o.getString("k"), s("v"), s("w"), o.getLong("t"), o.getBoolean("p")) } }
    fun lost(l: List<Lost>) { tx { l.forEach { x -> run("INSERT INTO lost(json) VALUES(?)", JSONObject().put("k", x.key).put("v", x.value ?: JSONObject.NULL).put("w", x.kept ?: JSONObject.NULL).put("t", x.at).put("p", x.phone).toString()) } } }
    fun found(key: String, at: Long) { tx { rows("SELECT id,json FROM lost") { it.getLong(1) to JSONObject(it.getString(2)) }.filter { it.second.getString("k") == key && it.second.getLong("t") == at }.forEach { run("DELETE FROM lost WHERE id=?", it.first) } } }
    /** After disconnecting: the next phone starts from nothing. Our own edit times are kept. */
    /** Only the versions stay: they protect newer data from older programs. */ fun blank() { tx { run("DELETE FROM flags WHERE k<>'version'"); run("DELETE FROM themes"); run("DELETE FROM branches"); run("DELETE FROM lost") } }
    fun forget() { tx { run("DELETE FROM lost") } }
    fun flag(k: String): String? = tx { c.prepareStatement("SELECT v FROM flags WHERE k=?").use { s -> s.setString(1, k); s.executeQuery().use { if (it.next()) it.getString(1) else null } } }
    fun flag(k: String, v: String) { tx { run("INSERT OR REPLACE INTO flags VALUES(?,?)", k, v) } }
    fun themes(): List<Theme> = tx { rows("SELECT json FROM themes ORDER BY name") { it.getString(1) } }.mapNotNull { runCatching { Theme.of(JSONObject(it)) }.getOrNull() }
    fun branches(): List<Branch> = tx { rows("SELECT json FROM branches") { it.getString(1) } }.mapNotNull { runCatching { Branch.of(JSONObject(it)) }.getOrNull() }.sortedBy { it.made }
    fun keep(b: Branch) { tx { run("INSERT OR REPLACE INTO branches VALUES(?,?)", b.id, b.json().toString()) } }
    fun dropBranch(id: String) { tx { run("DELETE FROM branches WHERE id=?", id) } }
    fun dropTheme(n: String) { tx { run("DELETE FROM themes WHERE name=?", n) } }
    fun keep(t: Theme) { tx { run("INSERT OR REPLACE INTO themes VALUES(?,?)", t.name, t.json().toString()) } }
    override fun close() = c.close()
}
