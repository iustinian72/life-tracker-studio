package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import com.lifetracker.app.sync.*
import kotlinx.coroutines.*
import org.json.*
import java.net.*
import java.util.Base64
import java.util.concurrent.*

/** The phone this PC knows. [how] settles the first meeting when both have data. */
data class Paired(val id: String, val name: String, val key: ByteArray, val last: Long = 0, val how: String = "merge", val app: String = "") {
    fun json() = JSONObject().put("id", id).put("n", name).put("k", Base64.getEncoder().encodeToString(key)).put("l", last).put("h", how).put("a", app)
    companion object { fun of(o: JSONObject) = Paired(o.getString("id"), o.getString("n"), Base64.getDecoder().decode(o.getString("k")), o.optLong("l"), o.optString("h", "merge"), o.optString("a")) } }

/** Waits for the phone on the home network. The port is only open while a phone is known or being added. */
class PhoneLink(private val st: Store, private val scope: CoroutineScope, private val port: Int = LAN_PORT, private val at: InetAddress? = null) : AutoCloseable {
    val id = st.flag("pcid") ?: newId().also { st.flag("pcid", it) }
    var phone by mutableStateOf(st.flag("phone")?.let { runCatching { Paired.of(JSONObject(it)) }.getOrNull() }); private set
    var adding by mutableStateOf(false); private set
    /** The six digits to compare, while a phone waits for a yes. */ var digits by mutableStateOf<String?>(null); private set
    var trouble by mutableStateOf<String?>(null); private set
    var busy by mutableStateOf(false); private set
    var count by mutableStateOf(0); private set
    var how by mutableStateOf("merge")
    private var host: LanHost? = null; private val answer = LinkedBlockingQueue<Boolean>()
    val openPort get() = host?.port
    init { st.linked = phone != null; st.unlink = { if (phone != null) forget() }; if (phone != null) listen() }
    private fun keep(p: Paired?) { phone = p; st.linked = p != null; st.flag("phone", p?.json()?.toString() ?: "") }
    private fun listen(): Boolean { if (host != null) return true; return try { host = LanHost(id, { who -> phone?.takeIf { it.id == who }?.key }, port, at) { w -> if (w.pairing) pair(w) else talk(w) }; trouble = null; true } catch (x: Exception) { trouble = "Another program is using the port this needs ($port). Close it, or restart the PC."; false } }
    fun add() { if (listen()) { host!!.pairing = true; adding = true; answer.clear(); trouble = null } }
    fun stopAdding() { host?.pairing = false; adding = false; digits = null; answer.offer(false); if (phone == null) close() }
    fun say(yes: Boolean) { digits = null; answer.offer(yes) }
    fun forget() { keep(null); st.syncForget(); close() }
    override fun close() { host?.close(); host = null }

    private fun pair(w: Wire) { if (digits != null) return; answer.clear(); digits = w.digits; try { if (answer.poll(120, TimeUnit.SECONDS) != true) { trouble = "Not connected."; return }; val key = w.confirm(); val name = w.read(20_000).let { JSONObject(it).optString("name", "Phone") }.take(40); w.send(JSONObject().put("name", pcName()).toString()); st.syncForget(); keep(Paired(w.peer, name, key, how = how)); host?.pairing = false; adding = false; trouble = null } catch (x: Exception) { trouble = "The phone didn't accept, or the connection dropped. Try again." } finally { digits = null } }
    private fun talk(w: Wire) { val p = phone ?: return; busy = true; try { val ask = JSONObject(w.read(60_000)); if (ask.optInt("v") != SYNC) { w.send(JSONObject().put("v", SYNC).put("error", "version").toString()); trouble = if (ask.optInt("v") > SYNC) "Your phone has a newer version. Update this app." else "Update the app on your phone."; return }
            if (ask.optBoolean("first")) ask.put("how", p.how); /* noted before, so that a change made right after still counts as made since */ val met = System.currentTimeMillis(); val back = st.meet(ask, p.id, p.last); w.send(back.first.toString()); count = back.second; trouble = null; keep(p.copy(name = ask.optString("name", p.name).ifBlank { p.name }.take(40), last = met, how = "merge", app = ask.optString("app"))) } catch (x: LinkRefused) { } catch (x: Exception) { trouble = "The last sync stopped halfway: ${x.message}. It continues next time." } finally { busy = false } } }
fun pcName(): String = (if (Host.linux) Linux.name() else null) ?: System.getenv("COMPUTERNAME")?.lowercase()?.replaceFirstChar(Char::uppercase) ?: "PC"
/** This PC's addresses on home networks. */
/** Networks inside the computer, which no phone can reach. */ private val TUNNELS = listOf("docker", "br-", "virbr", "veth", "lxc", "lxd", "podman", "cni", "tun", "wg")
fun addresses(): List<String> = runCatching { NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback && !it.isVirtual && listOf("virtual", "vethernet", "hyper-v", "vmware", "zerotier", "tap", "loopback").none { v -> v in it.displayName.lowercase() } && (!Host.linux || TUNNELS.none { v -> it.name.startsWith(v) }) }.flatMap { n -> n.inetAddresses.toList().filterIsInstance<Inet4Address>().filter { it.isSiteLocalAddress }.map { it.hostAddress } } }.getOrDefault(emptyList())
fun ago(ms: Long, now: Long = System.currentTimeMillis()): String { val s = (now - ms) / 1000; return when { s < 60 -> "just now"; s < 3600 -> "${s / 60} min ago"; s < 86400 -> "${s / 3600} h ago"; else -> days((s / 86400).toInt()) + " ago" } }

private val PIECE = mapOf("bed" to "Bedtime", "wake" to "Wake time", "steps" to "Steps", "weight" to "Weight", "wo" to "Workout done", "wt" to "Workout type", "wm" to "Workout time", "run" to "Run", "rm" to "Run time", "rk" to "Run distance", "rs" to "Run speed", "kcal" to "Calories", "carb" to "Carbs", "fat" to "Fats", "prot" to "Protein", "water" to "Water", "ss" to "School study", "os" to "Outside study", "focus" to "Focus", "prod" to "Productivity", "mood" to "Mood", "soc" to "Sociability", "partner" to "Partner time", "pc" to "PC time", "phone" to "Phone time", "cnt" to "Counter", "note" to "Note")
/** A synced piece in words. */
fun named(key: String, a: AppData): String { val p = key.split("/", limit = 3); fun d(s: String) = s.toIntOrNull()?.let { if (it <= BASE) "from the start" else "on ${Fmt.date(it)}" } ?: ""
    return when (p[0]) { "day" -> (if (p[2].startsWith("hab/")) a.habitName(p[2].drop(4).toInt(), p[1].toInt()).ifBlank { "Habit" } else PIECE[p[2]] ?: "A value") + " " + d(p[1]); "tx" -> "A row in the money log"; "goal" -> "Goal ${GOALS.firstOrNull { it.key == p[2] }?.label ?: p[2]} ${d(p[1])}"; "budget" -> when { p[2] == INCOME -> "Planned income"; p[2] == SAVE -> "Planned saving"; p[2].startsWith("+") -> "Money moved to ${p[2].drop(1)}"; else -> "Budget for ${p[2]}" } + " ${d(p[1])}"; "habit" -> "Habit name ${d(p[1])}"; "event" -> "An event"; "pot" -> "A savings pot"; "sub" -> "A subscription, bill or income"; "wish" -> "A wish"; "owe" -> "A loan"; "snap" -> "Balances you counted"; "list" -> "A list"; "num" -> "A setting"; else -> "A setting" } }
fun shown(key: String, v: String?): String = if (v == null) "nothing" else { val f = key.substringAfterLast('/'); val x = v.toDoubleOrNull(); when { key.contains("/hab/") -> "ticked"; f in listOf("bed", "wake") && x != null -> Fmt.clock(x / 60); f in listOf("wm", "ss", "os", "pc", "phone") && x != null && key.startsWith("day/") -> Fmt.dur(x / 60); key.startsWith("tx/") -> runCatching { Tx.of(JSONObject(v)).let { "${lei(it.amount)} ${it.note.ifBlank { it.category }}" } }.getOrDefault("a row"); v.startsWith("{") || v.startsWith("[") -> "another version"; else -> v.trim('"').take(60) } }

@Composable fun PhonePage(st: Store, link: PhoneLink) { val t = th; val s = rememberScrollState(); val p = link.phone; var tick by remember { mutableStateOf(0) }; LaunchedEffect(Unit) { while (true) { delay(20_000); tick++ } }
    Pair2(Modifier.fillMaxSize().verticalScroll(s).padding(20.dp, 0.dp), narrow, { w -> Column(w.widthIn(max = (560 * t.tall).dp), Arrangement.spacedBy(14.dp)) {
            if (p != null) Card(p.name, Modifier.fillMaxWidth(), if (link.busy) "Syncing now…" else if (p.last == 0L) "Connected. Waiting for the first sync." else key(tick) { "Last synced ${ago(p.last)}" }) { Txt("Your phone sends changes when you open the app, after an edit and when you leave it. Both need to be on the same Wi-Fi. Away from home, both keep working and catch up later.", ty.small, t.dim); Row { TextBtn("Disconnect this phone", Icons.Rounded.LinkOff) { link.forget() }; if (!link.adding) TextBtn("Connect another instead", Icons.Rounded.PhonelinkSetup) { link.add() } } }
            val d = link.digits
            if (d != null) Card("Is this number on your phone too?", Modifier.fillMaxWidth(), "If it is, nobody else is in between.") { Txt("${d.take(3)} ${d.drop(3)}", ty.big.copy(fontSize = ty.big.fontSize * 1.5f, lineHeight = ty.big.lineHeight * 1.5f), t.accent); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { MainBtn("Yes, connect", Icons.Rounded.Check) { link.say(true) }; TextBtn("No") { link.say(false) } } }
            else if (link.adding) Card("Connect a phone", Modifier.fillMaxWidth(), "Waiting for your phone…") { listOf("Connect the phone to the same Wi-Fi as this PC.", "In Life Tracker on the phone, open You, then Settings, then Connect a computer.", "Tap Find my computer. If Windows asks about the network, allow it.").forEachIndexed { i, x -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Txt("${i + 1}", ty.num, t.accent); Txt(x) } }
                val ip = remember { addresses() }; if (ip.isNotEmpty()) Txt("If it can't find this PC, type this address on the phone: ${ip.joinToString(" or ")}", ty.small, t.dim)
                if (st.hasOwn) { Txt("When both have data", ty.label, m = Modifier.padding(top = 4.dp)); listOf("merge" to "Keep everything from both. Where they differ, the phone's value stays.", "phone" to "Take the phone's data, replace what's here.", "pc" to "Send this PC's data, replace what's on the phone.").forEach { (k, x) -> Row(Modifier.fillMaxWidth().press { link.how = k }.padding(4.dp), Arrangement.spacedBy(9.dp)) { Tickbox(link.how == k); Txt(x) } }; Txt("A backup is made on both sides first.", ty.small, t.dim) }
                TextBtn("Cancel") { link.stopAdding() } }
            else if (p == null) Card("Your phone and this PC, always the same", Modifier.fillMaxWidth()) { Txt("Connect once over your home Wi-Fi. After that every change on one shows up on the other, with no files and no account. Everything is encrypted and stays between the two.", c = t.dim); Txt("Needs Life Tracker 1.14 or newer on the phone.", ty.small, t.dim); MainBtn("Connect a phone", Icons.Rounded.PhonelinkSetup) { link.add() } }
            link.trouble?.let { Row(Modifier.fillMaxWidth().background(t.levels[1].copy(alpha = .16f), corner()).padding(12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.Warning, tone(1)); Txt(it, ty.small) } } } }) { w -> if (p != null) Card("Changed on both", w, "When the same thing was changed on both before they met, the newest stayed. The other is kept here.") { val l = st.lost; if (l.isEmpty()) Txt("Nothing so far.", ty.small, t.dim); l.take(60).forEach { x -> Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(named(x.key, st.data), max = 1); Txt("${if (x.phone) "Phone" else "PC"}: ${shown(x.key, x.value)}. Kept: ${shown(x.key, x.kept)}.", ty.small, t.dim, max = 2) }; TextBtn("Use this one") { st.bringBack(x) } } } } } }
