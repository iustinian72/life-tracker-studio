import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import org.json.*
import java.io.File
import kotlin.test.*

/** Writes the sample data and what the pages show for it to build/numbers.json. tools/recount.py works the same numbers out again without any of our code. */
class NumbersTest {
    /** Sample data with one of everything the money pages know. */
    private fun rich(a: AppData, t: Int): AppData { val b = a.copy(txs = a.txs + Tx("w1", t - 20, "Withdraw", 120.0, "Card", pot = a.pots[0].name) + Tx("w2", t - 5, "Transfer", 200.0, "Card") + Tx("w3", t - 4, "Transfer", 35.0, "Cash") + Tx("w4", t - 16, "Adjust", -42.5, "Cash"), subs = a.subs.map { if (it.id in listOf("s1", "s4", "s6")) it.copy(auto = true, paid = t - 45) else it } + Sub("s8", "Bus pass", 12.0, "Weekly", t - 30, "Cash", type = "Bill", cat = "Transport") + Sub("s9", "Insurance", 210.0, "Every 3 months", day(2027, 12, 31), type = "Bill", cat = "Health & sport"),
            owes = a.owes + Owe("o2", "Ana", 80.0, true, t - 9, "Cash") + Owe("o3", "Dan", 55.0, false, t - 30, "Card", settled = t - 3), nums = a.nums + mapOf("roll:Eating out" to day(2028, 1, 1).toDouble(), "round" to 5.0, "round_from" to t - 25.0)).moveBudget("Clothes", "Eating out", 20.0, day(2028, 3, 1)); val (x, s) = b.renew(t); check(x.isNotEmpty()); return b.copy(txs = b.txs + x, subs = s) }
    @Test fun writeWhatIsShown() { val t = day(2028, 3, 17); val a = rich(Demo.make(t, 300), t); val sn = Snap(a, t); val sh = Shelf(sn); val e = sn.e; val m = sn.money; val o = JSONObject(); val r = t - 60..t - 11; fun put(k: String, v: Double) { o.put(k, if (v.isNaN()) JSONObject.NULL else v) }
        for (s in listOf(S.STEPS, S.SLEEP, S.SPENT, S.MOOD, S.SCREEN, S.STUDY)) { val p = Part(sh.of(s), r); put("mean ${s.name}", p.mean); put("sd ${s.name}", p.sd); put("tuesday ${s.name}", p.week[1]); put("before ${s.name}", Part(sh.of(s), r.before()).mean); put("drift ${s.name}", p.drift) }
        put("met STEPS", Part(sh.of(S.STEPS), r).met); put("met SLEEP", Part(sh.of(S.SLEEP), r).met); put("met SCREEN", Part(sh.of(S.SCREEN), r).met)
        a.habitSlots(t).forEach { h -> val f = HabitFacts(e, h); put("habit $h month", f.month); put("habit $h streak", f.streak.toDouble()); put("habit $h best", f.best.toDouble()); put("habit $h strength", f.strength); put("habit $h monday", f.week[0]) }
        put("money spent", m.now.spent); put("money income", m.now.income); put("money saved", m.now.saved); put("money impulse", m.now.impulseShare); put("money rate", m.now.savingsRate); put("money safe", m.safeToSpend); put("money end", m.monthEnd); put("money cash", m.cash); put("money card", m.card); m.budgets.forEach { put("budget ${it.cat}", it.spent) }; put("money subs", m.subsMonthly); put("money pots", m.inPots); put("money net", m.net); put("money pool", m.pool); put("money bills", m.billsLeft); val pl = sn.plan; put("plan given", pl.given); put("plan left", pl.left); put("plan daily", pl.daily); pl.flow.forEachIndexed { i, v -> put("ahead $i", v) }; m.budgets.filter { it.budget.ok }.forEach { put("limit ${it.cat}", it.budget); put("room ${it.cat}", pl.perDay(it)) }; put("money change", a.change(t) ?: NA)
        val (i, x) = flows(a, r); put("flow in", i.sumOf { it.second }); x.forEach { put("flow ${it.first}", it.second) }
        ties(e, 30).filter { it.lag == 0 }.take(12).forEach { put("tie ${it.a.name} ${it.b.name}", it.r); put("worth ${it.a.name} ${it.b.name}", it.eff); put("luck ${it.a.name} ${it.b.name}", it.p) }; ties(e, 30).filter { it.lag == 1 }.take(6).forEach { put("next ${it.a.name} ${it.b.name}", it.r) }
        val sp = Part(sh.of(S.STEPS), r).v.map { it.second }; put("median STEPS", median(sp)); listOf(G.STEPS, G.WATER, G.MOOD).forEach { put("goal $it", goalMet(sh, it).first.toDouble()) }
        File("build/numbers.json").writeText(JSONObject().put("today", t).put("from", r.first).put("to", r.last).put("data", JSONObject(AppData.backup(a))).put("shown", o).toString()); assertTrue(o.length() > 90) }
}
