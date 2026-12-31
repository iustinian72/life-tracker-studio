package com.lifetracker.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import java.io.File

/** The sheet as a PDF, sharp enough for paper: 200 dots an inch. */
fun visitPdf(draw: DrawScope.() -> Unit): ByteArray { val w = 1654; val h = 2339; val b = ImageBitmap(w, h); CanvasDrawScope().draw(Density(1f, 1f), LayoutDirection.Ltr, Canvas(b), Size(w.toFloat(), h.toFloat()), draw); val im = org.jetbrains.skia.Image.makeFromBitmap(b.asSkiaBitmap()); return pdfPage(im.encodeToData(org.jetbrains.skia.EncodedImageFormat.JPEG, 92)!!.bytes, w, h, "Life Tracker").also { im.close() } }

/** One page to take to a doctor or therapist. The person picks the weeks and what goes on it. */
@OptIn(ExperimentalLayoutApi::class) @Composable fun VisitSheet(st: Store, sn: Snap, close: () -> Unit) = Over(close, Modifier.padding(16.dp).widthIn(max = 1080.dp)) { val t = th
    var span by remember { mutableStateOf(30) }; var off by remember { mutableStateOf(emptySet<String>()) }; var want by remember { mutableStateOf("") }; var named by remember { mutableStateOf(true) }; val all = remember(sn, span) { Visit(sn, span).choice }; val v = remember(sn, span, off, want) { Visit(sn, span, off, want.lines().map { it.trim() }.filter { it.isNotEmpty() }) }
    val kit = cardKit(remember(sn) { lookOf(sn) }, sn.e.target(null)); val name = if (st.demo) Speech.say("Sample data") else if (named) sn.data.name else ""
    Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("For your doctor", ty.head); Txt("One sheet with your sleep, mood and days, to take along or send ahead. You choose what's on it.", ty.small, t.dim) }; IconBtn(Icons.Rounded.Close, "Close", f = close) }
    if (all.isEmpty()) { Txt("It needs at least three days with something written down.", c = t.dim, m = Modifier.padding(top = 16.dp)); return@Over }
    Row(Modifier.padding(top = 16.dp).weight(1f, false), Arrangement.spacedBy(24.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) { Tabs(Visit.SPANS, span, { "$it days" }) { span = it }
            Labeled("What do you want to ask? One question per line.") { Field(want, "Why am I so tired after lunch?", Modifier.fillMaxWidth().heightIn(min = 84.dp), lines = true) { want = it.take(600) } }
            Labeled("What goes on it. Money and your notes are never on it.") { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { all.forEach { (k, r) -> val on = k !in off; Toggle1(r.label, on) { off = if (on) off + k else off - k } }; if (sn.data.name.isNotBlank()) Toggle1("My name", named) { named = !named } } }
            MainBtn("Save as PDF", Icons.Rounded.PictureAsPdf, v.enough) { ask("Save as PDF", java.awt.FileDialog.SAVE, "my-last-$span-days.pdf")?.let { f -> st.keepPdf(if (f.name.contains('.')) f else File(f.path + ".pdf"), visitPdf { visitPage(v, name, kit) }) } } }
        val say = Speech.say("Preview of the page"); Canvas(Modifier.weight(1f, false).aspectRatio(1 / A4, true).semantics { contentDescription = say }) { visitPage(v, name, kit) } } }
@Composable private fun Toggle1(s: String, on: Boolean, f: () -> Unit) = Row(Modifier.background(if (on) th.accent.copy(alpha = .22f) else th.sunk, PILL).press(if (on) "Leave it out" else "Put it on the page", shape = PILL, f = f).padding(12.dp, 7.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Ico(if (on) Icons.Rounded.Check else Icons.Rounded.Add, if (on) th.accent else th.dim, 15.dp); Txt(s, ty.label, if (on) th.ink else th.dim, max = 1) }
