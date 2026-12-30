package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import kotlin.math.min

@Composable fun Txt(s: String, st: TextStyle = ty.body, c: Color = th.ink, m: Modifier = Modifier, max: Int = Int.MAX_VALUE, /** Written by you, so never translated. */ raw: Boolean = false) = Text(if (raw) s else Speech.say(s), m, color = c, style = st, maxLines = max, overflow = TextOverflow.Ellipsis)

/** Clickable with a hand, a hover shade and a visible ring for people who use Tab. In round themes it gives way a little under the finger. */
@Composable fun Modifier.press(name: String? = null, on: Boolean = true, shape: Shape = RoundedCornerShape(th.corner.dp), f: () -> Unit): Modifier {
    val i = remember { MutableInteractionSource() }; val hot by i.collectIsHoveredAsState(); val foc by i.collectIsFocusedAsState(); val t = th
    val give = if (t.soft && t.motion > 0) { val down by i.collectIsPressedAsState(); val k = androidx.compose.animation.core.animateFloatAsState(if (down) 1f else 0f, androidx.compose.animation.core.spring(.42f, 700f)); Modifier.graphicsLayer { val q = 1 - k.value * 5.dp.toPx() / maxOf(size.width, 60f); scaleX = q; scaleY = q } } else Modifier
    return then(give).clip(shape).background(if (hot && on) t.ink.copy(alpha = .08f) else Color.Transparent).then(if (foc) Modifier.border(2.dp, t.accent, shape) else Modifier).alpha(if (on) 1f else .38f)
        .pointerHoverIcon(if (on) PointerIcon.Hand else PointerIcon.Default).then(if (name != null) Modifier.semantics { contentDescription = Speech.say(name) } else Modifier).clickable(i, null, on, role = Role.Button, onClick = f) }
/** What panels and cards are made of. Round themes catch some light at the top edge. */
@Composable fun Modifier.pane(shape: Shape = corner()): Modifier { val t = th; if (!t.soft) return background(t.panel, shape).border(1.dp, t.line, shape)
    val fill = remember(t) { Brush.verticalGradient(listOf(lerp(t.panel, if (t.dark) Color.White else t.panel, .05f).copy(alpha = if (t.dark) .92f else .96f), t.panel.copy(alpha = if (t.dark) .86f else .92f))) }; val rim = remember(t) { Brush.verticalGradient(if (t.dark) listOf(Color.White.copy(alpha = .16f), Color.White.copy(alpha = .04f)) else listOf(t.line.copy(alpha = .7f), t.line)) }
    return background(fill, shape).border(1.dp, rim, shape) }
/** Round enough for buttons whatever the theme's cards look like. */
val PILL = RoundedCornerShape(50)
@Composable fun Ico(i: ImageVector, c: Color = th.dim, size: Dp = 18.dp) = Icon(i, null, Modifier.size(size), tint = c)
/** Width of the window in units of text: 1000 is a small window with normal letters, or a large one with huge letters. */
val LocalRoom = compositionLocalOf { 1400f }
val narrow: Boolean @Composable get() = LocalRoom.current < 940f
/** Extra size for things that hold text, when text is larger than usual. */
val Theme.tall get() = text.coerceAtLeast(1f)
/** The top of a page. What doesn't fit next to the title goes on the next line. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun Head(title: String, m: Modifier = Modifier, f: @Composable () -> Unit) = FlowRow(m.fillMaxWidth(), Arrangement.spacedBy(14.dp), Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) { Txt(title, ty.big, max = 1, m = Modifier.padding(end = 10.dp)); f() }
/** Side by side when there is room, under each other when not. */
@Composable fun Pair2(m: Modifier = Modifier, stack: Boolean = narrow, a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) = if (stack) Column(m, Arrangement.spacedBy(14.dp)) { a(Modifier.fillMaxWidth()); b(Modifier.fillMaxWidth()) } else Row(m, Arrangement.spacedBy(14.dp)) { a(Modifier.weight(1f)); b(Modifier.weight(1f)) }
/** Whether somebody is looking at this window. LT_FRONT makes it always so, for measuring. */
val inFront: Boolean @Composable get() = FRONT || androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
private val FRONT = System.getenv("LT_FRONT") != null
/** Slow movement for pictures, in seconds. It rests after half a minute and while another window is in front, so a page left open costs nothing. */
@Composable fun drift(on: Boolean): State<Float> { val state = remember { mutableStateOf(0f) }; var clock by state; val front = inFront; if (on && th.motion > 0) LaunchedEffect(front) { if (front) { val from = clock; var first = 0L; while (clock - from < 30f) { withFrameMillis { if (first == 0L) first = it; clock = from + (it - first) / 1000f }; kotlinx.coroutines.delay(45) } } }; return state } // read it only while drawing: then nothing but the picture is done again
@Composable fun corner() = RoundedCornerShape(th.corner.dp)
@Composable fun IconBtn(i: ImageVector, name: String, on: Boolean = true, size: Dp = 32.dp, tint: Color = th.ink, f: () -> Unit) = Tip(name) { Box(Modifier.size(size).press(name, on, f = f), Alignment.Center) { Ico(i, tint) } }
/** The one button that matters on a page. */
@Composable fun MainBtn(s: String, i: ImageVector? = null, on: Boolean = true, f: () -> Unit) { val t = th
    if (t.soft) { val g = remember { MutableInteractionSource() }; val hot by g.collectIsHoveredAsState(); val lift by androidx.compose.animation.core.animateDpAsState(if (hot && on) 16.dp else 7.dp); Row(Modifier.alpha(if (on) 1f else .4f).hoverable(g).then(if (on && t.glow > 0) Modifier.shadow(lift, PILL, ambientColor = t.accent, spotColor = t.accent) else Modifier).sheen(PILL).background(t.shine, PILL).keepFree().press(on = on, shape = PILL, f = f).padding(horizontal = 18.dp, vertical = 9.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { if (i != null) Ico(i, t.onShine); Txt(s, ty.label, t.onShine, max = 1) }; return }
    val c = if (contrast(t.accent, Color.Black) > contrast(t.accent, Color.White)) Color.Black else Color.White; Row(Modifier.alpha(if (on) 1f else .4f).background(t.accent, corner()).keepFree().press(on = on, f = f).padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) { if (i != null) Ico(i, c); Txt(s, ty.label, c, max = 1) } }
@OptIn(ExperimentalFoundationApi::class) @Composable fun Tip(s: String, f: @Composable () -> Unit) { val t = th; TooltipArea({ Box(Modifier.background(t.ink, corner()).padding(8.dp, 4.dp)) { Txt(s, ty.small, t.bg) } }, delayMillis = 450) { f() } }
@Composable fun Rule() = Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(th.line))
@Composable fun bar() = ScrollbarStyle(24.dp, 8.dp, RoundedCornerShape(4.dp), 200, th.ink.copy(alpha = .16f), th.ink.copy(alpha = .4f))
/** A small panel over the page. Closes with Escape or a click outside. */
@Composable fun Pop(close: () -> Unit, end: Boolean = false, f: @Composable ColumnScope.() -> Unit) { val t = th; Popup(if (end) Alignment.TopEnd else Alignment.TopStart, IntOffset(0, 34), close, PopupProperties(focusable = true), onKeyEvent = { if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) { close(); true } else false }) {
    Column(Modifier.shadow(18.dp, corner()).background(t.panel, corner()).pane().padding(4.dp), content = f) } }
@Composable fun Pick(s: String, i: ImageVector? = null, on: Boolean = false, f: () -> Unit) = Row(Modifier.fillMaxWidth().press(f = f).padding(10.dp, 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { if (i != null) Ico(i, if (on) th.accent else th.dim); Txt(s, if (on) ty.label else ty.body, m = Modifier.weight(1f), max = 1); if (on) Ico(Icons.Rounded.Check, th.accent, 16.dp) }
@Composable fun Tickbox(on: Boolean, c: Color = th.accent) { val t = th; if (t.soft) { val k by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, androidx.compose.animation.core.spring(.4f, 500f)); Box(Modifier.size(19.dp).border(1.6.dp, if (on) c else t.dim, CircleShape), Alignment.Center) { Box(Modifier.size(19.dp).graphicsLayer { scaleX = k; scaleY = k }.background(c, CircleShape), Alignment.Center) { if (on) Ico(Icons.Rounded.Check, if (contrast(c, Color.White) > 2.4f) Color.White else t.bg, 14.dp) } }; return }
    Box(Modifier.size(16.dp).background(if (on) c else Color.Transparent, RoundedCornerShape(min(4f, th.corner).dp)).border(1.5.dp, if (on) c else th.dim, RoundedCornerShape(min(4f, th.corner).dp)), Alignment.Center) { if (on) Ico(Icons.Rounded.Check, th.panel, 13.dp) } }
/** A line to type in. Enter calls [done]. */
@Composable fun Field(v: String, hint: String, m: Modifier = Modifier, icon: ImageVector? = null, st: TextStyle = ty.body, focus: Boolean = false, bad: Boolean = false, lines: Boolean = false, pad: Dp = 9.dp, /** Without a ground of its own, for writing on a page. */ bare: Boolean = false, done: (() -> Unit)? = null, f: (String) -> Unit) { val t = th; val fr = remember { FocusRequester() }; var hot by remember { mutableStateOf(false) }; if (focus) LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }; DisposableEffect(Unit) { onDispose { Typing.stop(fr) } }
    BasicTextField(v, { f(it.take(200_000)) }, m.focusRequester(fr).onFocusChanged { hot = it.isFocused; if (hot) Typing.start(fr) else Typing.stop(fr) }.onPreviewKeyEvent { if (!lines && done != null && (it.key == Key.Enter || it.key == Key.NumPadEnter) && it.type == KeyEventType.KeyDown) { done(); true } else false }, textStyle = st.copy(color = t.ink), singleLine = !lines, cursorBrush = SolidColor(t.accent)) { inner ->
        Row((if (bare) Modifier else Modifier.background(t.sunk, corner()).border(1.dp, if (bad) t.levels[1] else if (hot) t.accent else t.line, corner())).padding(pad, pad * .8f), Arrangement.spacedBy(8.dp), if (lines) Alignment.Top else Alignment.CenterVertically) { if (icon != null) Ico(icon, size = 16.dp); Box(Modifier.weight(1f)) { if (v.isEmpty()) Txt(hint, st, t.dim, max = if (lines) 3 else 1); inner() } } } }
@Composable fun Search(v: String, hint: String, m: Modifier = Modifier, f: (String) -> Unit) = Field(v, hint, m, Icons.Rounded.Search, focus = true, f = f)
@Composable fun TextBtn(s: String, i: ImageVector? = null, f: () -> Unit) = Row((if (th.soft) Modifier.background(th.ink.copy(alpha = .07f), PILL) else Modifier).keepFree().press(shape = if (th.soft) PILL else corner(), f = f).padding(horizontal = if (th.soft) 13.dp else 10.dp, vertical = 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { if (i != null) Ico(i, th.ink); Txt(s, ty.label) }

/** A picture from disk, or null when it is gone. */
fun picture(p: String): ImageBitmap? = runCatching { org.jetbrains.skia.Image.makeFromEncoded(java.io.File(p).readBytes()).toComposeImageBitmap() }.getOrNull()
/** Soft lights in the theme's own colours. */
private fun DrawScope.lights(t: Theme) { val w = size.width; val h = size.height; drawRect(Brush.verticalGradient(listOf(t.bg, t.bg2))); val k = if (t.dark) 1f else .75f; fun light(c: Color, x: Float, y: Float, r: Float, a: Float) = Offset(x * w, y * h).let { o -> drawRect(Brush.radialGradient(listOf(c.copy(alpha = a * k), c.copy(alpha = a * k * .35f), Color.Transparent), o, r * maxOf(w, h))) }
    light(t.accent, .06f, -.05f, .46f, .26f); light(t.cats[0], .62f, -.12f, .5f, .30f); light(t.accent2, 1.02f, .72f, .42f, .20f); light(t.cats[6], .3f, 1.12f, .5f, .22f) }
/** The lights as a small picture. Stretched over the window they look the same and cost next to nothing. */
private fun aurora(t: Theme, w: Float, h: Float): ImageBitmap { val k = 160f / maxOf(w, h, 1f); val a = maxOf(2, (w * k).toInt()); val b = maxOf(2, (h * k).toInt()); return ImageBitmap(a, b).also { CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(it), Size(a.toFloat(), b.toFloat())) { lights(t) } } }
/** The ground everything stands on. */
@Composable fun Modifier.ground(): Modifier { val t = th
    val pic = remember(t.picture, t.backdrop) { if (t.backdrop == Backdrop.PICTURE) picture(t.picture) else null }
    if (t.backdrop == Backdrop.AURORA) { val move = fx(Fx.SKY); val clock = drift(move); return drawWithCache { val sky = aurora(t, size.width, size.height); onDrawBehind { drawImage(sky, IntOffset.Zero, IntSize(sky.width, sky.height), IntOffset.Zero, IntSize(size.width.toInt() + 1, size.height.toInt() + 1), filterQuality = FilterQuality.Medium); if (move) { val c = clock.value; val w = size.width * 1.24f; val h = size.height * 1.24f; val fade = (c / 4f).coerceAtMost(1f); drawImage(sky, IntOffset.Zero, IntSize(sky.width, sky.height), IntOffset((-size.width * (.12f + .11f * kotlin.math.sin(c * .21f))).toInt(), (-size.height * (.12f + .11f * kotlin.math.cos(c * .17f))).toInt()), IntSize(w.toInt(), h.toInt()), alpha = .6f * fade, filterQuality = FilterQuality.Medium) } } } }
    return drawBehind { if (pic != null) { val k = maxOf(size.width / pic.width, size.height / pic.height); val w = size.width / k; val h = size.height / k; drawImage(pic, IntOffset(((pic.width - w) / 2).toInt(), ((pic.height - h) / 2).toInt()), IntSize(w.toInt(), h.toInt()), IntOffset.Zero, IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Medium); drawRect(t.bg.copy(alpha = .72f)) } else if (t.backdrop == Backdrop.GRADIENT) drawRect(Brush.verticalGradient(listOf(t.bg, t.bg2))) else drawRect(t.bg)
        val g = 24.dp.toPx(); val c = t.line.copy(alpha = .35f); if (t.backdrop == Backdrop.STARS) nightStars(System.currentTimeMillis(), .55f)
        if (t.backdrop == Backdrop.GRID) { var x = 0f; while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height)); x += g }; var y = 0f; while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y)); y += g } }
        if (t.backdrop == Backdrop.DOTS) { var x = 0f; while (x < size.width) { var y = 0f; while (y < size.height) { drawCircle(c, 1.2f, Offset(x, y)); y += g }; x += g } } } }
