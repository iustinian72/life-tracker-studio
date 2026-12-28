package com.lifetracker.studio

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.lifetracker.app.engine.*

enum class Kind { CLOCK, LENGTH, NUMBER, RATING, RUN }

/** One thing you can type for a day. The sheet, the day panel and the small window all use this list. */
class DayField(val label: String, val icon: ImageVector, val cat: Cat, val kind: Kind, val stat: S, val goal: String?, val top: Double, val get: (DayLog) -> Double?, val set: (DayLog, Double?) -> DayLog) {
    fun raw(l: DayLog): String { val v = get(l) ?: return ""; val m = v.toInt(); return when (kind) { Kind.CLOCK -> "%02d:%02d".format(m / 60, m % 60); Kind.LENGTH -> "%d:%02d".format(m / 60, m % 60); Kind.RUN -> hms(v); else -> if (v == Math.floor(v)) "%d".format(v.toLong()) else "$v" } }
    fun show(l: DayLog) = get(l)?.let(::say) ?: ""
    fun say(v: Double) = when (kind) { Kind.CLOCK -> Fmt.clock(v / 60); Kind.LENGTH -> Fmt.dur(v / 60); Kind.RUN -> hms(v); else -> Fmt.trim(v) }
    /** null: left blank. NaN: not possible. */
    fun read(s: String): Double? { val v = when (kind) { Kind.CLOCK -> Parse.clock(s); Kind.LENGTH -> Parse.length(s); Kind.RUN -> Parse.run(s); else -> Parse.number(s) } ?: return null; return if (v > top || kind == Kind.RATING && v < 1) Double.NaN else v }
    val ask get() = when (kind) { Kind.CLOCK -> "A time, like 23:30 or 2330"; Kind.LENGTH -> "A length, like 1:30, 1h30 or 90"; Kind.RATING -> "From 1 to 10"; Kind.RUN -> "Minutes and seconds, like 25:30"; else -> "A number up to ${Fmt.n0(top)}" }
}

private const val DAY = 1439.0
val FIELDS = listOf(
    DayField("Went to bed", Icons.Rounded.Bedtime, Cat.HEALTH, Kind.CLOCK, S.BED, G.BED, DAY, { it.bed?.toDouble() }) { l, v -> l.copy(bed = v?.toInt()) },
    DayField("Woke up", Icons.Rounded.WbSunny, Cat.HEALTH, Kind.CLOCK, S.WAKE, G.WAKE, DAY, { it.wake?.toDouble() }) { l, v -> l.copy(wake = v?.toInt()) },
    DayField("Steps", Icons.AutoMirrored.Rounded.DirectionsWalk, Cat.HEALTH, Kind.NUMBER, S.STEPS, G.STEPS, 100000.0, { it.steps }) { l, v -> l.copy(steps = v) },
    DayField("Workout", Icons.Rounded.FitnessCenter, Cat.HEALTH, Kind.LENGTH, S.EXER, G.EXER, DAY, { it.workoutMin?.toDouble() }) { l, v -> l.copy(workoutMin = v?.toInt(), workout = v != null && v > 0) },
    DayField("Run distance, km", Icons.AutoMirrored.Rounded.DirectionsRun, Cat.HEALTH, Kind.NUMBER, S.RUN, null, 300.0, { it.distance }) { l, v -> l.runDistance(v).let { if (v == null && it.runMin == null) it.copy(run = false) else it } },
    DayField("Run time", Icons.Rounded.Timer, Cat.HEALTH, Kind.RUN, S.EXER, null, DAY, { it.runMinutes }) { l, v -> l.runTime(v).let { if (v == null && it.runKm == null) it.copy(run = false) else it } },
    DayField("Weight, kg", Icons.Rounded.MonitorWeight, Cat.HEALTH, Kind.NUMBER, S.WEIGHT, G.WEIGHT, 400.0, { it.weight }) { l, v -> l.copy(weight = v) },
    DayField("Calories", Icons.Rounded.LocalFireDepartment, Cat.NUTR, Kind.NUMBER, S.KCAL, G.KCAL, 15000.0, { it.kcal }) { l, v -> l.copy(kcal = v) },
    DayField("Protein, g", Icons.Rounded.Egg, Cat.NUTR, Kind.NUMBER, S.PROTEIN, G.PROTEIN, 600.0, { it.protein }) { l, v -> l.copy(protein = v) },
    DayField("Carbs, g", Icons.Rounded.BakeryDining, Cat.NUTR, Kind.NUMBER, S.CARBS, G.CARBS, 2000.0, { it.carbs }) { l, v -> l.copy(carbs = v) },
    DayField("Fats, g", Icons.Rounded.WaterDrop, Cat.NUTR, Kind.NUMBER, S.FATS, G.FATS, 1000.0, { it.fats }) { l, v -> l.copy(fats = v) },
    DayField("Water, ml", Icons.Rounded.WaterDrop, Cat.NUTR, Kind.NUMBER, S.WATER, G.WATER, 10000.0, { it.water }) { l, v -> l.copy(water = v) },
    DayField("School study", Icons.Rounded.School, Cat.PROD, Kind.LENGTH, S.SCHOOL, G.SCHOOL, DAY, { it.school?.toDouble() }) { l, v -> l.copy(school = v?.toInt()) },
    DayField("Other study", Icons.AutoMirrored.Rounded.MenuBook, Cat.PROD, Kind.LENGTH, S.OUTSIDE, G.OUTSIDE, DAY, { it.outside?.toDouble() }) { l, v -> l.copy(outside = v?.toInt()) },
    DayField("Focus, %", Icons.Rounded.CenterFocusStrong, Cat.PROD, Kind.NUMBER, S.FOCUS, G.FOCUS, 100.0, { it.focus }) { l, v -> l.copy(focus = v) },
    DayField("Productivity", Icons.Rounded.TaskAlt, Cat.PROD, Kind.RATING, S.PROD, G.PROD, 10.0, { it.prod }) { l, v -> l.copy(prod = v) },
    DayField("Mood", Icons.Rounded.Mood, Cat.MOOD, Kind.RATING, S.MOOD, G.MOOD, 10.0, { it.mood }) { l, v -> l.copy(mood = v) },
    DayField("Sociability", Icons.Rounded.Groups, Cat.MOOD, Kind.RATING, S.SOCIAL, G.SOCIAL, 10.0, { it.social }) { l, v -> l.copy(social = v) },
    DayField("PC", Icons.Rounded.Computer, Cat.SCREEN, Kind.LENGTH, S.PC, G.PC, DAY, { it.pc?.toDouble() }) { l, v -> l.copy(pc = v?.toInt()) },
    DayField("Phone", Icons.Rounded.PhoneAndroid, Cat.SCREEN, Kind.LENGTH, S.PHONE, G.PHONE, DAY, { it.phone?.toDouble() }) { l, v -> l.copy(phone = v?.toInt()) },
    DayField("Counter", Icons.Rounded.Tag, Cat.SCREEN, Kind.NUMBER, S.COUNTER, null, 999.0, { it.counter?.toDouble() }) { l, v -> l.copy(counter = v?.toInt()) },
)
fun DayField.goalText(e: Engine): String { val v = goal?.let { e.goal(it)[e.ti] } ?: Double.NaN; if (v.isNaN()) return ""; return when (kind) { Kind.CLOCK -> Fmt.clock(v / 60); Kind.LENGTH -> Fmt.dur(v); else -> Fmt.trim(v) } }
/** The fields of the categories you follow. */
fun fields(a: AppData) = FIELDS.filter { a.on(it.cat) && a.shows(it.stat) }
/** null when [s] can be kept. */
fun DayField.wrong(s: String): String? = read(s).let { if (it != null && it.isNaN()) ask else null }
