package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import com.lifetracker.app.engine.*
import kotlinx.coroutines.delay
import java.awt.GraphicsEnvironment
import java.awt.MouseInfo
import java.awt.Rectangle
import java.awt.Toolkit
import java.time.LocalTime
import kotlin.math.*

/** The room on the main screen that the taskbar leaves free, in the units windows are placed with. */
private fun room(): Rectangle { val g = GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration; val b = g.bounds; val i = Toolkit.getDefaultToolkit().getScreenInsets(g); return Rectangle(b.x + i.left, b.y + i.top, b.width - i.left - i.right, b.height - i.top - i.bottom) }

/**
 * The pet on top of the taskbar, for the hours in which the window is closed. Only when it was asked for. The window is just as large as he is,
 * so it covers nothing else, and it goes away while a game, a film or a presentation fills the screen.
 */
@Composable fun PetOut(c: Corner, night: () -> Boolean = { LocalTime.now().hour in 0..5 }, open: () -> Unit) { val st = c.st; val sn = st.snap ?: return; val said = rememberUpdatedState(sn); val p = remember { Pup({ barks(st.pet, said.value, true, LocalTime.now().hour) }, { st.pet }, { "home" }, { emptyMap() }, note = { k -> st.mark(k); if (k == "toss") Sound.of(Snd.THROW) }, best = { st.toss }, keep = { st.toss(it) }) }; var away by remember { mutableStateOf(false) }; p.u = 2.9f * st.petSize; /* square, so that it has room to turn over in the air. What is transparent lets clicks through */ val w = ceil(p.w).toInt(); val h = w
    LaunchedEffect(Unit) { while (true) { away = Watch.busy(); delay(5000) } }; if (away) return
    DialogWindow({}, rememberDialogState(width = w.dp, height = h.dp, position = WindowPosition(-400.dp, -400.dp)), undecorated = true, transparent = true, alwaysOnTop = true, resizable = false, focusable = false, title = st.pet.name) {
        LaunchedEffect(Unit) { var last = System.nanoTime(); var r = room(); var n = 0; while (true) { val now = System.nanoTime(); val dt = ((now - last) / 1e9f).coerceAtMost(.1f); last = now; if (n++ % 40 == 0) r = room(); p.live(dt, r.width.toFloat(), r.height + 3f, false, night(), null); window.setLocation(r.x + p.x.roundToInt(), r.y + (p.y - h).roundToInt()); delay(if (p.moving) 20 else 110) } }
        Themed(st.theme) { val t = th; Canvas(Modifier.fillMaxSize().semantics { contentDescription = st.pet.name }.pointerHoverIcon(PointerIcon.Hand).pointerInput(Unit) { awaitPointerEventScope { var at: java.awt.Point? = null; var held = false; var way = 0f; var since = 0L; var clicked = 0L; val path = ArrayDeque<Pair<Long, java.awt.Point>>(); while (true) { val e = awaitPointerEvent(); val m = MouseInfo.getPointerInfo()?.location ?: continue; when (e.type) { PointerEventType.Enter -> p.hover = true; PointerEventType.Exit -> p.hover = false
                PointerEventType.Press -> if (e.buttons.isSecondaryPressed) { st.petOut(false) } else { at = m; held = false; path.clear(); if (p.flying) { held = true; p.lift() } }
                PointerEventType.Move -> { val a = at; if (a == null) { val n = System.nanoTime(); if (n - since > 1_400_000_000L) { way = 0f; since = n }; way += (e.changes.first().position - e.changes.first().previousPosition).getDistance(); if (way > 170) { way = 0f; p.pet() } } else if (held || a.distance(m) > 7) { if (!held) { held = true; p.lift() }; p.x += m.x - a.x; p.y += m.y - a.y; at = m; path.addLast(System.nanoTime() / 1_000_000 to m); while (path.size > 2 && path.last().first - path.first().first > 95) path.removeFirst() } }
                PointerEventType.Release -> { if (at != null) { if (held) { val z = path.lastOrNull(); val o = path.firstOrNull(); val ms = if (z == null || o == null) 0 else z.first - o.first; if (z != null && o != null && ms >= 12 && System.nanoTime() / 1_000_000 - z.first < 130) p.fling(androidx.compose.ui.geometry.Offset((z.second.x - o.second.x) * 1000f / ms, (z.second.y - o.second.y) * 1000f / ms)) else p.drop() } else { val n = System.nanoTime(); if (n - clicked < 400_000_000L) { p.speak(null); open() } else p.click(); clicked = n } }; at = null; held = false } } } } }) { val tall = size.width * (Pet.H + 1) / (Pet.W + 2); translate(0f, size.height - tall) { rotate(p.angle, androidx.compose.ui.geometry.Offset(size.width / 2, tall / 2)) { scale(p.face.toFloat(), 1f, androidx.compose.ui.geometry.Offset(size.width / 2, tall / 2)) { drawImage(petImage(st.pet, p.pose, true), dstSize = IntSize(size.width.roundToInt(), tall.roundToInt()), filterQuality = androidx.compose.ui.graphics.FilterQuality.None) } } } } } }
    p.words?.let { b -> key(b) { DialogWindow({ p.speak(null) }, rememberDialogState(width = 330.dp, height = Dp.Unspecified, position = WindowPosition(-900.dp, -900.dp)), undecorated = true, transparent = true, alwaysOnTop = true, resizable = false, focusable = false, title = st.pet.name) { LaunchedEffect(Unit) { while (true) { val r = room(); val x = r.x + (p.x + p.w / 2 - window.width / 2).roundToInt(); window.setLocation(x.coerceIn(r.x + 4, max(r.x + 4, r.x + r.width - window.width - 4)), max(r.y + 4, r.y + (p.y - p.h).roundToInt() - window.height)); delay(60) } }
                Themed(st.theme) { val t = th; Column(Modifier.fillMaxWidth().padding(8.dp).background(t.ink, corner()).press(b.title.ifEmpty { b.text }) { if (b.place.isNotEmpty() && b.place != "phone") c.goPlace(b.place) else p.tell() }.padding(14.dp, 10.dp), Arrangement.spacedBy(4.dp)) { if (b.title.isNotEmpty()) Txt(b.title, ty.title, t.bg); Txt(b.text, ty.body, t.bg.copy(alpha = .9f)); if (b.more.isNotEmpty()) Txt(b.more, ty.label, t.bg); if (b.source.isNotEmpty()) Txt(b.source, ty.small, t.bg.copy(alpha = .6f), raw = true) } } } } } }
