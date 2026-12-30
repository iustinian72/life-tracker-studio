package com.lifetracker.studio

import androidx.compose.runtime.*
import com.lifetracker.app.engine.*
import org.json.JSONObject

/** The language everything is shown in. English is written in the code; Romanian comes from the phone's dictionary and the desktop's own. What you write yourself is never changed. */
enum class Tongue(val label: String) { AUTO("Same as Windows"), EN("English"), RO("Română") }
object Speech { /** Every window draws itself again when this changes. */ var ro by mutableStateOf(false); private set
    /** The currency. Kept with the data, so phone and PC use the same one. */ var coin by mutableStateOf(Coins.LEU); private set
    fun pay(code: String?) { Coins.use(code); coin = Coins.now }
    private fun text(n: String) = Speech::class.java.getResourceAsStream(n)!!.readBytes().toString(Charsets.UTF_8)
    /** Both dictionaries as one. The desktop's own wins where both know a text. */
    fun book(): JSONObject { val o = JSONObject(text("/ro.json")); text("/ro-desk.txt").lineSequence().forEach { l -> val i = l.indexOf(" => "); if (i > 0) o.put(l.substring(0, i), l.substring(i + 4).trim()) }; return o }
    fun use(t: Tongue, windows: String = java.util.Locale.getDefault(java.util.Locale.Category.DISPLAY).language) { val want = t == Tongue.RO || t == Tongue.AUTO && windows == "ro"; if (want && !Lang.on) runCatching { Lang.load(book().toString()) }.onFailure { Lang.off() }; if (!want) Lang.off(); ro = Lang.on }
    /** A copy that was in English stays in English until somebody chooses; a new one follows Windows. */
    fun of(st: Store): Tongue = Tongue.entries.firstOrNull { it.name == st.flag("lang") } ?: if (st.welcomed) Tongue.EN else Tongue.AUTO
    private val COUNT = Regex("""(\d[\d.]*) (maratoane|antrenamente|imagini|cumpărături|cuvinte|pagini|valori|celule|lucruri|plăți|facturi|schimbări|legături|piste|cheltuiți|rămași)\b""")
    /** What [s] is called in the language in use. Lines are looked up one by one. */
    fun say(s: String): String = Host.words(said(s)).also { heard?.put(s, it) }
    /** What was shown, for reading it through. Only filled when a test asks. */ var heard: MutableMap<String, String>? = null
    private fun said(s: String): String { if (s.isEmpty()) return s; if (!ro) return if (coin === Coins.LEU) s else Coins.show(s, romanian = false); if ("  " in s) return s.split("  ").joinToString("  ") { said(it) }; if ('\n' in s) return s.split('\n').joinToString("\n") { said(it) }; val r = months(tr(s)); return if (r === s) s else COUNT.replace(r) { m -> val n = m.groupValues[1].replace(".", "").toLongOrNull() ?: 0; if (m.groupValues[2] in setOf("cheltuiți", "rămași") || n < 20 || n % 100 in 1..19) m.value else "${m.groupValues[1]} de ${m.groupValues[2]}" } }
    private val SMALL = Regex("""(\d{1,2}) (Feb|Mar|Apr|Aug|Sep|Oct|Dec)\b"""); private val HEAD = Regex("""^(ian|mai|iun|iul|noi) \d{4}\b""")
    private val INNER = Regex("""(?<=[\p{Ll},:\d] )(Ian|Feb|Mar|Apr|Mai|Iun|Iul|Aug|Sep|Oct|Noi|Dec)(?= \d{4})""")
    /** Romanian writes months small, except at the start. */
    private fun months(s: String) = SMALL.replace(s) { "${it.groupValues[1]} ${it.groupValues[2].lowercase()}" }.let { x -> if (HEAD.containsMatchIn(x)) x.replaceFirstChar(Char::uppercase) else x }.let { INNER.replace(it) { m -> m.value.lowercase() } }.let { if (it == s) s else it }
    private val MARKS = Regex("\\p{Mn}+")
    /** Without capitals and accents, so "prânz", "pranz" and "Prânz" are the same. */
    fun plain(s: String) = MARKS.replace(java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD), "").lowercase()
    /** Whether [q] is part of one of the texts, as written or as shown. */
    fun has(q: String, vararg s: String?): Boolean { val a = plain(q.trim()); return a.isEmpty() || s.any { it != null && (a in plain(it) || ro && a in plain(say(it))) } } }
