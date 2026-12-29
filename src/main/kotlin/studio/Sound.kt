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
    private val kept = ConcurrentHashMap<Pair<Snd, Int>, ByteArray>(); private val line = ThreadPoolExecutor(0, 2, 20, TimeUnit.SECONDS, ArrayBlockingQueue(6), { r -> Thread(r, "sound").apply { isDaemon = true } }, ThreadPoolExecutor.DiscardPolicy())
    private fun real(s: Snd, step: Int, v: Float) { runCatching { line.execute { runCatching { val b = kept.getOrPut(s to step) { val a = Tones.make(s, step); ByteArray(a.size * 2) { i -> (if (i % 2 == 0) a[i / 2].toInt() else a[i / 2].toInt() shr 8).toByte() } }; val f = AudioFormat(Tones.RATE.toFloat(), 16, 1, true, false)
        val out = AudioSystem.getSourceDataLine(f); try { out.open(f, 8192); runCatching { (out.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl).let { g -> g.value = (20 * log10(v.coerceIn(.01f, 1f))).coerceIn(g.minimum, g.maximum) } }; out.start(); out.write(b, 0, b.size); out.drain() } finally { out.close() } } } } }
    /** Values logged one after the other climb the scale. After a pause it starts at the bottom again. */
    fun step() { val n = System.nanoTime(); steps = if (n - at > 45_000_000_000) 0 else steps + 1; at = n; of(Snd.STEP, min(steps, 14)) }; private var steps = 0; private var at = 0L }

@Composable fun SoundRow(st: Store) { var v by remember { mutableStateOf(st.loud) }; Switch("Sounds", st.loud > 0, note = "Only for moments that deserve one: a finished day, an achievement, an opened answer.") { on -> st.loud(if (on) .6f else 0f); v = st.loud; if (on) Sound.of(Snd.WIN) }
    if (st.loud > 0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Txt("Loudness", ty.small, th.dim); Slide(v, .05f..1f, Modifier.width(240.dp), "Loudness", .05f) { v = it; st.later("loud") { st.loud(it); Sound.of(Snd.WIN) } } } }
