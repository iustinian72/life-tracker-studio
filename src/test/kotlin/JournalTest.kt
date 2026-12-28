import androidx.compose.ui.input.key.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlin.test.*

class JournalTest {
    @Test fun writingIsSaved() = Rig().use { r -> r.desk.page = Page.JOURNAL; r.desk.pick = r.st.today..r.st.today; r.draw(4); r.click(700f, 500f); r.type("Hello #sun"); r.draw(20); r.desk.pick = r.st.today - 1..r.st.today - 1; r.draw(4); assertTrue("Hello #sun" in r.st.data.days[r.st.today]!!.note, r.st.data.days[r.st.today]!!.note); assertNotEquals("Hello #sun", r.st.data.days[r.st.today - 1]?.note) }
    @Test fun lettersDraw() = Rig().use { r -> r.st.edit { it.send(r.st.today, r.st.today + 9, "later").send(r.st.today - 40, r.st.today - 2, "now") }; r.desk.page = Page.JOURNAL; r.draw(4); assertEquals(2, r.st.data.letters().size) }
}
