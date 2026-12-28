package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

@Composable fun Txt(s: String, st: TextStyle = ty.body, c: Color = th.ink, m: Modifier = Modifier, max: Int = Int.MAX_VALUE) = Text(s, m, color = c, style = st, maxLines = max, overflow = TextOverflow.Ellipsis)

/** Clickable with a hand, a hover shade and a visible ring for people who use Tab. */
@Composable fun Modifier.press(name: String? = null, on: Boolean = true, shape: Shape = RoundedCornerShape(th.corner.dp), f: () -> Unit): Modifier {
    val i = remember { MutableInteractionSource() }; val hot by i.collectIsHoveredAsState(); val foc by i.collectIsFocusedAsState(); val t = th
    return clip(shape).background(if (hot && on) t.ink.copy(alpha = .08f) else Color.Transparent).then(if (foc) Modifier.border(2.dp, t.accent, shape) else Modifier).alpha(if (on) 1f else .38f)
        .pointerHoverIcon(if (on) PointerIcon.Hand else PointerIcon.Default).then(if (name != null) Modifier.semantics { contentDescription = name } else Modifier).clickable(i, null, on, role = Role.Button, onClick = f) }
@Composable fun Ico(i: ImageVector, c: Color = th.dim, size: Dp = 18.dp) = Icon(i, null, Modifier.size(size), tint = c)
@Composable fun IconBtn(i: ImageVector, name: String, on: Boolean = true, f: () -> Unit) = Box(Modifier.size(32.dp).press(name, on, f = f), Alignment.Center) { Ico(i, th.ink) }
@Composable fun TextBtn(s: String, i: ImageVector? = null, f: () -> Unit) = Row(Modifier.press(f = f).padding(horizontal = 10.dp, vertical = 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { if (i != null) Ico(i, th.ink); Txt(s, ty.label) }

/** The ground everything stands on. */
@Composable fun Modifier.ground(): Modifier { val t = th
    return drawBehind { if (t.backdrop == Backdrop.GRADIENT) drawRect(Brush.verticalGradient(listOf(t.bg, t.bg2))) else drawRect(t.bg)
        val g = 24.dp.toPx(); val c = t.line.copy(alpha = .35f)
        if (t.backdrop == Backdrop.GRID) { var x = 0f; while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height)); x += g }; var y = 0f; while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y)); y += g } }
        if (t.backdrop == Backdrop.DOTS) { var x = 0f; while (x < size.width) { var y = 0f; while (y < size.height) { drawCircle(c, 1.2f, Offset(x, y)); y += g }; x += g } } } }
