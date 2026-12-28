import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import org.json.*
import java.io.File
import kotlin.test.*

/** Writes the sample data and what the pages show for it to build/numbers.json. tools/recount.py works the same numbers out again without any of our code. */
class NumbersTest {
    @Test fun writeWhatIsShown() { val t = day(2028, 3, 17); val a = Demo.make(t, 300); val sn = Snap(a, t); val sh = Shelf(sn); val e = sn.e; val m = sn.money; val o = JSONObject(); val r = t - 60..t - 11; fun put(k: String, v: Double) { o.put(k, if (v.isNaN()) JSONObject.NULL else v) }
        for (s in listOf(S.STEPS, S.SLEEP, S.SPENT, S.MOOD, S.SCREEN, S.STUDY)) { val p = Part(sh.of(s), r); put("mean ${s.name}", p.mean); put("sd ${s.name}", p.sd); put("tuesday ${s.name}", p.week[1]); put("before ${s.name}", Part(sh.of(s), r.before()).mean); put("drift ${s.name}", p.drift) }
        put("met STEPS", Part(sh.of(S.STEPS), r).met); put("met SLEEP", Part(sh.of(S.SLEEP), r).met); put("met SCREEN", Part(sh.of(S.SCREEN), r).met)
        a.habitSlots(t).forEach { h -> val f = HabitFacts(e, h); put("habit $h month", f.month); put("habit $h streak", f.streak.toDouble()); put("habit $h best", f.best.toDouble()); put("habit $h strength", f.strength); put("habit $h monday", f.week[0]) }
        put("money spent", m.now.spent); put("money income", m.now.income); put("money saved", m.now.saved); put("money impulse", m.now.impulseShare); put("money rate", m.now.savingsRate); put("money safe", m.safeToSpend); put("money end", m.monthEnd); put("money cash", m.cash); put("money card", m.card); m.budgets.forEach { put("budget ${it.cat}", it.spent) }; put("money subs", m.subsMonthly)
        val (i, x) = flows(a, r); put("flow in", i.sumOf { it.second }); x.forEach { put("flow ${it.first}", it.second) }
        ties(e, 30).filter { it.lag == 0 }.take(12).forEach { put("tie ${it.a.name} ${it.b.name}", it.r) }; ties(e, 30).filter { it.lag == 1 }.take(6).forEach { put("next ${it.a.name} ${it.b.name}", it.r) }
        val sp = Part(sh.of(S.STEPS), r).v.map { it.second }; put("median STEPS", median(sp)); listOf(G.STEPS, G.WATER, G.MOOD).forEach { put("goal $it", goalMet(sh, it).first.toDouble()) }
        File("build/numbers.json").writeText(JSONObject().put("today", t).put("from", r.first).put("to", r.last).put("data", JSONObject(AppData.backup(a))).put("shown", o).toString()); assertTrue(o.length() > 90) }
}
