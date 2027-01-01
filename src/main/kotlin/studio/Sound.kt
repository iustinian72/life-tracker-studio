package com.lifetracker.studio

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.*
import java.util.concurrent.*
import javax.sound.sampled.*
import kotlin.math.*

/** Plays the few sounds of the app. Everything happens on a thread of its own: a PC without speakers must never hold up a click. */
object Sound { /** Tests listen here instead of making noise. */ var play: (Snd, Int, Float) -> Unit = ::real
    /** From 0 to 1, as chosen under Settings. */ @Volatile var loud = .6f
    fun of(s: Snd, step: Int = 0) { if (loud > .01f) play(s, step, loud) }
    private val kept = ConcurrentHashMap<Pair<Snd, Int>, ByteArray>()
    /** Every sound gets a thread and a line of its own, and Windows mixes them. They must never wait for each other: with one line for all, the sound at the end of a day came 1.7 seconds late. More than ten at once would only be noise, so those are left out. */
    private val line = ThreadPoolExecutor(0, 10, 20, TimeUnit.SECONDS, SynchronousQueue(), { r -> Thread(r, "sound").apply { isDaemon = true; priority = Thread.MAX_PRIORITY } }, ThreadPoolExecutor.DiscardPolicy())
    /** Sends finished samples to the speakers. Tests put something here that only takes the time. */ var speaker: (ByteArray, Float) -> Unit = ::speak
    /** The samples of one sound. Working out the longest takes a moment, so [warm] does it before anybody clicks. */
    private fun samples(s: Snd, step: Int) = kept.getOrPut(s to step) { val a = Tones.make(s, step); ByteArray(a.size * 2) { i -> (if (i % 2 == 0) a[i / 2].toInt() else a[i / 2].toInt() shr 8).toByte() } }
    /** Works out every sound the app plays, quietly in the background. About five megabytes. */
    fun warm(): Thread = Thread({ runCatching { AudioSystem.getSourceDataLine(FORMAT).let { it.open(FORMAT, 8192); it.close() } }; for (s in Snd.entries) for (n in 0..when (s) { Snd.STEP -> 14; Snd.CARD, Snd.HIT -> 8; Snd.MEDAL -> 4; Snd.BEEP -> 3; Snd.WOOF -> 1; else -> 0 }) runCatching { samples(s, n) } }, "sounds").apply { isDaemon = true; priority = Thread.MIN_PRIORITY; start() }
    /** Plays now, next to whatever is playing already. */
    fun real(s: Snd, step: Int, v: Float) { runCatching { line.execute { runCatching { speaker(samples(s, step), v) } } } }
    private val FORMAT = AudioFormat(Tones.RATE.toFloat(), 16, 1, true, false)
    private fun speak(b: ByteArray, v: Float) { val out = AudioSystem.getSourceDataLine(FORMAT); try { out.open(FORMAT, 8192); runCatching { (out.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl).let { g -> g.value = (20 * log10(v.coerceIn(.01f, 1f))).coerceIn(g.minimum, g.maximum) } }; out.start(); out.write(b, 0, b.size); out.drain() } finally { out.close() } }
    /** Values logged one after the other climb the scale. After a pause it starts at the bottom again. */
    fun step() { val n = System.nanoTime(); steps = if (n - at > 45_000_000_000) 0 else steps + 1; at = n; of(Snd.STEP, min(steps, 14)) }; private var steps = 0; private var at = 0L }

@Composable fun SoundRow(st: Store) { var v by remember { mutableStateOf(st.loud) }; Switch("Sounds", st.loud > 0, note = "Only for moments that deserve one: a finished day, an achievement, an opened answer.") { on -> st.loud(if (on) .6f else 0f); v = st.loud; if (on) Sound.of(Snd.WIN) }
    if (st.loud > 0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Txt("Loudness", ty.small, th.dim); Slide(v, .05f..1f, Modifier.width(240.dp), "Loudness", .05f) { v = it; st.later("loud") { st.loud(it); Sound.of(Snd.WIN) } } } }
