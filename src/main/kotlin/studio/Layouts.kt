package com.lifetracker.studio

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.json.*

/** A saved way of looking at the timeline: which tracks, how tall, how much time, and the theme if you want it. */
data class Layout(val name: String, val lanes: List<Lane>, val days: Double, val side: Boolean = true, val theme: String = "") {
    fun json() = JSONObject().put("n", name).put("l", JSONArray(lanes.map { it.json() })).put("d", days).put("s", side).put("t", theme)
    companion object { fun of(o: JSONObject) = Layout(o.getString("n"), o.getJSONArray("l").let { a -> (0 until a.length()).map { Lane.of(a.getJSONObject(it)) } }, o.getDouble("d"), o.optBoolean("s", true), o.optString("t")) } }
private fun set(name: String, days: Int, vararg k: String) = Layout(name, k.mapIndexed { i, s -> Lane("S:$s", if (i == 0) 96f else 60f, pin = i == 0) }, days.toDouble())
val READY = listOf(Layout("Overview", LANES, 120.0), set("Sleep", 60, "SLEEP", "BED", "WAKE", "MOOD", "PROD", "SCREEN"), set("School", 60, "STUDY", "SCHOOL", "OUTSIDE", "FOCUS", "PROD", "SLEEP", "PHONE"), set("Body", 90, "HEALTH", "WORKOUT", "STEPS", "EXER", "RUN", "WEIGHT", "KCAL", "PROTEIN", "WATER"), set("Money", 90, "FIN", "SPENT", "IMPULSE", "INCOME", "SAVED", "MOOD"), Layout("Scores", listOf("LIFE", "HEALTH", "NUTR", "PRODC", "MOODC", "SCREENC", "HABITC", "FIN").map { Lane("S:$it", if (it == "LIFE") 96f else 60f, pin = it == "LIFE") }, 180.0))

@Composable fun LayoutMenu(st: Store, desk: Desk, close: () -> Unit) = Pop(close) { var name by remember { mutableStateOf("") }; var look by remember { mutableStateOf(false) }; val t = th
    fun keep() { val n = name.trim().take(30); if (n.isNotEmpty()) { desk.saveLayout(Layout(n, desk.lanes, desk.win.days, desk.sideOpen, if (look) t.name else "")); close() } }
    Column(Modifier.width(280.dp)) { READY.forEach { l -> Pick(l.name, Icons.Rounded.ViewAgenda, desk.lanes.map { it.key } == l.lanes.map { it.key }) { desk.use(l); close() } }
        if (desk.layouts.isNotEmpty()) { Rule(); Txt("Yours", ty.small, t.dim, Modifier.padding(10.dp, 3.dp)); desk.layouts.forEach { l -> Row(Modifier.fillMaxWidth().press("Layout ${l.name}") { desk.use(l); close() }.padding(10.dp, 3.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico(Icons.Rounded.Bookmark); Column(Modifier.weight(1f)) { Txt(l.name, max = 1); if (l.theme.isNotEmpty()) Txt("with ${l.theme}", ty.tiny, t.dim) }; IconBtn(Icons.Rounded.Close, "Delete ${l.name}", size = 24.dp) { desk.dropLayout(l.name) } } } }
        Rule(); Column(Modifier.padding(8.dp, 4.dp), Arrangement.spacedBy(6.dp)) { Txt("Keep what you see now", ty.small, t.dim); Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Field(name, "Name", Modifier.weight(1f), done = ::keep) { name = it }; MainBtn("Save", on = name.isNotBlank(), f = ::keep) }; Row(Modifier.press { look = !look }.padding(2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Tickbox(look); Txt("With this theme", ty.small) } } } }
