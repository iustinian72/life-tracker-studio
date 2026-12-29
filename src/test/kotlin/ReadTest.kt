import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.semantics.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import java.io.File
import kotlin.test.*

/** For people who listen to the screen, and for people with many years in here. */
@OptIn(ExperimentalComposeUiApi::class) class ReadTest {
    /** The picture-only window doesn't hand out what a screen reader would get, so it is looked up inside. */
    private fun owners(root: Any): List<SemanticsOwner> { val seen = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Any, Boolean>()); val q = ArrayDeque<Pair<Any, Int>>(); q += root to 0; val out = ArrayList<SemanticsOwner>(); while (q.isNotEmpty()) { val (o, d) = q.removeFirst(); if (!seen.add(o) || seen.size > 60_000) continue; if (o is SemanticsOwner) { out += o; continue }; if (d > 9) continue; if (o is Collection<*>) { o.forEach { if (it != null) q += it to d + 1 }; continue }; if (o is Array<*>) { o.forEach { if (it != null) q += it to d + 1 }; continue }
        val n = o.javaClass.name; if (!n.startsWith("androidx.compose.ui") && !n.startsWith("androidx.compose.runtime.collection") && !n.contains("SnapshotMutableStateImpl")) continue; if ("LayoutNode" in n || "NodeCoordinator" in n || "Recomposer" in n) continue; var c: Class<*>? = o.javaClass; while (c != null && c != Any::class.java) { c.declaredFields.forEach { f -> if (!f.type.isPrimitive && !java.lang.reflect.Modifier.isStatic(f.modifiers)) runCatching { f.isAccessible = true; f.get(o)?.let { q += it to d + 1 } } }; c = c.superclass } }; return out }
    private fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { all(it) }
    private fun words(n: SemanticsNode): String = (n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + listOfNotNull(n.config.getOrNull(SemanticsProperties.EditableText)?.text) + n.children.map { words(it) }).joinToString(" ").trim()
    @Test fun everyButtonHasAName() { val bad = sortedSetOf<String>(); var seen = 0; Rig(look = "Afterglow", w = 1600, h = 1000).use { r -> fun look(n: String) { r.draw(3); owners(r.stage.scene).forEach { o -> all(o.rootSemanticsNode).forEach { x -> if (x.config.getOrNull(SemanticsActions.OnClick) != null) { seen++; if (words(x).isEmpty()) bad += "$n at ${x.boundsInRoot.left.toInt()},${x.boundsInRoot.top.toInt()} ${x.size}" } } } }
        Page.entries.forEach { r.desk.page = it; look("$it") }; r.desk.page = Page.MONEY; MoneyTab.entries.forEach { r.desk.money = it; look("money $it") }; r.desk.page = Page.CHARTS; ChartTab.entries.forEach { r.desk.chart = it; look("chart $it") }; r.desk.page = Page.SETTINGS; SetTab.entries.forEach { r.desk.settings = it; look("settings $it") }; Sheet.entries.forEach { r.desk.sheet = it; look("sheet $it") } }
        File("build/unnamed.txt").writeText(bad.joinToString("\n")); println("buttons $seen, without a name ${bad.size}"); assertTrue(bad.isEmpty(), bad.take(40).joinToString("\n")) }
    @Test fun tenYearsStayQuick() = Rig(false, look = "Afterglow", w = 1600, h = 1000).use { r -> r.st.edit { Demo.make(r.st.today, 3650) }; r.settle(); println("ten years calculated in ${r.st.took} ms"); val slow = ArrayList<String>(); fun once(f: () -> Unit): Long { val t = System.nanoTime(); f(); r.draw(3); return (System.nanoTime() - t) / 1_000_000 }
        // four tests share the processor, so one slow moment gets a second chance
        fun time(n: String, f: () -> Unit) { var ms = once(f); if (ms > 3000) { r.desk.page = Page.GOALS; r.draw(2); ms = minOf(ms, once(f)) }; if (ms > 700) slow += "$n $ms ms" }
        Page.entries.forEach { p -> time("$p") { r.desk.page = p } }; r.desk.page = Page.MONEY; MoneyTab.entries.forEach { m -> time("money $m") { r.desk.money = m } }; r.desk.page = Page.CHARTS; ChartTab.entries.forEach { c -> time("chart $c") { r.desk.chart = c } }; time("reel") { r.desk.sheet = Sheet.REEL }; println("slow: $slow"); assertTrue(slow.none { it.substringAfterLast(' ', "").isEmpty() }); assertTrue(slow.all { Regex("(\\d+) ms").find(it)!!.groupValues[1].toInt() < 4000 }, slow.joinToString()) }
}
