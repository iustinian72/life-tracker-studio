package com.lifetracker.studio

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*

/** One change that waits: what it is about, what it was, what it becomes, and how to make it. */
class Wait(val key: String, val label: String, val was: String, val now: String, /** What was typed, for showing it again. */ val typed: String, val f: (AppData) -> AppData)
/**
 * Changes to goals, limits, weights and lists. They gather here, one or many, and nothing counts until you confirm. Fields show what waits, not what is.
 * What you log stays instant, because Undo is enough there.
 */
class Draft(private val st: Store) { var l by mutableStateOf(emptyList<Wait>()); private set
    /** Goes up when typed text has to be put back. */ var turn by mutableStateOf(0); private set
    /** Your data as it would be. */ fun over(a: AppData): AppData = l.fold(a) { x, w -> w.f(x) }
    /** A second change to the same thing takes the place of the first. One that changes nothing is dropped. */
    fun put(key: String, label: String, was: String = "", now: String = "", typed: String = now, f: (AppData) -> AppData) { val rest = l.filter { it.key != key }; val before = rest.fold(st.data) { x, w -> w.f(x) }; val old = l.firstOrNull { it.key == key }; val w = Wait(key, label, old?.was ?: was, now, typed, f); l = if (f(before) == before) rest else if (old == null) rest + w else l.map { if (it.key == key) w else it }; if (l.size == rest.size) turn++ }
    /** Several steps on the same thing, one after the other, like moving something up twice. */
    fun add(key: String, label: String, now: String = "", f: (AppData) -> AppData) { val old = l.firstOrNull { it.key == key }; put(key, label, "", now) { a -> f(old?.f?.invoke(a) ?: a) } }
    operator fun get(key: String): String? = l.firstOrNull { it.key == key }?.typed
    fun drop(key: String) { l = l.filter { it.key != key }; turn++ }
    /** All of it at once, as one step for Undo. */ fun keep() { val all = l; if (all.isEmpty()) return; l = emptyList(); st.edit { a -> all.fold(a) { x, w -> w.f(x) } }; turn++ }
    fun cancel() { l = emptyList(); turn++ } }

/** At the bottom of the window while something waits. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun BoxScope.DraftBar(st: Store, desk: Desk) { val t = th; val d = st.draft; val n = d.l.size; var all by remember { mutableStateOf(false) }; val last = remember { mutableStateOf(d.l) }; if (n > 0) last.value = d.l else all = false; LaunchedEffect(st.demo) { if (d.l.isNotEmpty()) d.cancel() }
    fun ok() { d.keep(); Sound.of(Snd.WIN); desk.mouse?.let { desk.motes.burst(it, listOf(t.accent, t.accent2), 1f, 14, 220f) } }
    AnimatedVisibility(n > 0, Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp), enter = slideInVertically(spring(.7f, 380f)) { it * 2 } + fadeIn(), exit = slideOutVertically { it * 2 } + fadeOut()) { val l = last.value
        Column(Modifier.widthIn(max = 780.dp).padding(horizontal = 16.dp).shadow(26.dp, corner()).background(t.panel, corner()).border(1.6.dp, t.accent, corner()).padding(18.dp, 14.dp), Arrangement.spacedBy(10.dp)) {
            if (all) Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(3.dp)) { l.forEach { w -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(w.label, ty.label, m = Modifier.weight(1f), max = 1); if (w.was.isNotEmpty()) { Txt(w.was, ty.small, t.dim, max = 1); Ico(Icons.Rounded.ArrowForward, t.dim, 14.dp) }; if (w.now.isNotEmpty()) Txt(w.now, ty.label, t.accent, max = 1); IconBtn(Icons.Rounded.Close, "Leave this one as it was", size = 26.dp, tint = t.dim) { d.drop(w.key) } } } }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { Ico(Icons.Rounded.EditNotifications, t.accent, 26.dp); Column(Modifier.weight(1f, false).widthIn(min = 180.dp)) { Txt(if (l.size == 1) "1 change waits for you" else "${l.size} changes wait for you", ty.title, max = 1); Txt(l.take(3).joinToString(", ") { Speech.say(it.label) } + if (l.size > 3) "…" else "", ty.small, t.dim, max = 1, raw = true) }
                TextBtn(if (all) "Less" else "Show them", if (all) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess) { all = !all }; TextBtn("Cancel", Icons.Rounded.Close) { d.cancel() }; MainBtn("Confirm", Icons.Rounded.Check) { ok() } } } } }
