import androidx.compose.ui.*
import androidx.compose.ui.unit.Density
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlinx.coroutines.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.*

/** Pictures of the real window without opening one: gradle test -Ponly=ShotTest, then look in build/shots. */
class ShotTest {
    @Test fun shots() { val dir = File("build/shots").apply { deleteRecursively(); mkdirs() }; val home = File(dir, "home"); val scope = CoroutineScope(Dispatchers.Unconfined)
        val st = Store(home, scope); fun wait() { val end = System.nanoTime() + 10_000_000_000; while (st.snap == null && System.nanoTime() < end) Thread.sleep(20); assertNotNull(st.snap) }
        wait(); val desk = Desk(st, scope)
        fun shot(name: String, w: Int = 1440, h: Int = 900, before: (ImageComposeScene) -> Unit = {}) { val s = ImageComposeScene(w, h, Density(1f)) { Themed(st.theme) { Studio(st, desk) { null } } }; try { s.render(0); s.render(50_000_000); s.render(100_000_000); before(s); s.render(500_000_000); Thread.sleep(700); s.render(800_000_000); File(dir, "$name.png").writeBytes(s.render(1_000_000_000).encodeToData(EncodedImageFormat.PNG)!!.bytes) } finally { s.close() } }
        fun theme(n: String) = st.pick(PRESETS.first { it.name == n })
        shot("welcome"); st.welcome(); shot("empty"); st.showSample(true); wait(); val d = st.today
        shot("timeline-120"); shot("stretch") { desk.pick = d - 75..d - 20; desk.sideOpen = true }
        shot("fog") { desk.look(Win(d - 40.0, d + 30.0)) }; desk.plans.new().let { b -> var x = b; for (k in 1..25) x = x.put(d + k, S.SLEEP, 8.0 + k % 3 * .25).put(d + k, S.STEPS, 11000.0 + k * 60); desk.plans.put(x) }; shot("plan") { desk.pick = null; Thread.sleep(2500) }; desk.openPlan(null)
        shot("command") { desk.sheet = Sheet.COMMAND }; desk.sheet = null
        desk.page = Page.SHEET; shot("sheet"); desk.page = Page.HABITS; desk.recent(60); shot("habits"); desk.page = Page.GOALS; shot("goals"); desk.page = Page.MONEY; shot("money"); desk.money = MoneyTab.LOG; desk.tx = st.data.txs.last(); shot("money-log"); desk.money = MoneyTab.BUDGETS; shot("money-budgets"); desk.money = MoneyTab.POTS; shot("money-pots"); desk.money = MoneyTab.NET; shot("money-net"); desk.page = Page.JOURNAL; desk.pick = d - 1..d - 1; st.setDay(d - 1) { it.copy(note = "Long walk after school with #friends. The exam went better than I thought, and I slept early for once.") }; st.setDay(d - 6) { it.copy(note = "Quiet day. Read for two hours. #books") }; shot("journal"); desk.page = Page.PATTERNS; shot("patterns"); theme("Observatory"); shot("patterns-tie") { it.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, androidx.compose.ui.geometry.Offset(1250f, 155f), button = androidx.compose.ui.input.pointer.PointerButton.Primary); it.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, androidx.compose.ui.geometry.Offset(1250f, 155f), button = androidx.compose.ui.input.pointer.PointerButton.Primary) }; theme("Graphite"); desk.page = Page.ALERTS; shot("alerts"); desk.page = Page.AWARDS; shot("awards"); desk.page = Page.SETTINGS; desk.settings = SetTab.SCORE; shot("set-score"); desk.settings = SetTab.DATA; shot("set-data"); desk.settings = SetTab.APP; shot("set-app"); desk.link = PhoneLink(st, scope, 0, java.net.InetAddress.getLoopbackAddress()); desk.settings = SetTab.PHONE; shot("set-phone"); desk.sheet = Sheet.NEWS; shot("news"); desk.sheet = null; desk.settings = SetTab.LOOK; shot("look"); st.pick(PHONE_THEMES.first { it.name == "Winter" }); shot("look-phone"); theme("Graphite"); desk.page = Page.CHARTS; desk.span = Span.ALL; ChartTab.entries.forEach { desk.chart = it; shot("chart-${it.name.lowercase()}") }; desk.pick = null; desk.page = Page.TIMELINE
        shot("event") { desk.recent(366); desk.openEvent(st.data.events[2]); desk.pick = null }; desk.event = null
        shot("timeline-10") { desk.recent(10); desk.pick = d - 3..d - 3 }
        theme("Paper"); shot("timeline-all") { desk.all(); desk.pick = d - 200..d - 150 }
        theme("Oscilloscope"); shot("timeline-small", 900, 600) { desk.recent(31) }
        theme("Graphite"); shot("keys") { desk.sheet = Sheet.KEYS }; desk.sheet = null
    }

    /** Several pages on one picture, to look at a lot at once. */
    private fun board(file: String, w: Int, h: Int, cols: Int, st: Store, desk: Desk, l: List<Pair<String, () -> Unit>>, scale: Float = .5f) { val cw = (w * scale).toInt(); val ch = (h * scale).toInt(); val out = org.jetbrains.skia.Surface.makeRasterN32Premul(cw * cols + 8 * (cols - 1), (ch + 8) * ((l.size + cols - 1) / cols)); out.canvas.clear(0xFFFF00FF.toInt())
        l.forEachIndexed { i, (_, f) -> val s = ImageComposeScene(w, h, Density(1f)) { Themed(st.theme) { Studio(st, desk) { null } } }; try { repeat(3) { s.render(it * 50_000_000L) }; f(); s.render(500_000_000); Thread.sleep(500); s.render(900_000_000); val im = s.render(1_300_000_000); val x = (i % cols) * (cw + 8f); val y = (i / cols) * (ch + 8f); out.canvas.drawImageRect(im, org.jetbrains.skia.Rect.makeXYWH(0f, 0f, w.toFloat(), h.toFloat()), org.jetbrains.skia.Rect.makeXYWH(x, y, cw.toFloat(), ch.toFloat()), org.jetbrains.skia.SamplingMode.MITCHELL, null, true) } finally { s.close() } }
        File("build/boards").mkdirs(); File("build/boards/$file.png").writeBytes(out.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes) }
    @Test fun newcomer() { val scope = CoroutineScope(Dispatchers.Unconfined); val st = Store(File.createTempFile("shot", "").apply { delete() }, scope); st.welcome(); Thread.sleep(400); val desk = Desk(st, scope); board("newcomer", 1280, 800, 3, st, desk, Page.entries.filter { it != Page.SETTINGS }.map { p -> p.label to { desk.page = p } } + ("day" to { desk.page = Page.TIMELINE; desk.pick = st.today..st.today }))
        st.edit { it.copy(start = st.today) }; Thread.sleep(500); board("newcomer-day-one", 1280, 800, 2, st, desk, listOf(Page.TIMELINE, Page.SHEET, Page.HABITS, Page.MONEY).map { p -> p.label to { desk.page = p } }, .75f) }
    @Test fun fiveYears() { val r = Smooth.run(); File("build/boards").mkdirs(); File("build/boards/speed.txt").writeText(r); println(r) }
}
