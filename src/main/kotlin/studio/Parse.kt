package com.lifetracker.studio

import com.lifetracker.app.engine.*
import java.time.LocalDate
import kotlin.math.roundToInt

/** What someone types on a keyboard, read generously. null: left blank. NaN: can't be read. */
private val RO_MONTHS = listOf("ian", "", "", "", "mai", "iun", "iul", "", "", "", "noi", "")
object Parse {
    /** 8500, 8,500, 8.5k, 62,5 and 62.5. A comma or point before exactly three digits separates thousands. */
    fun number(s: String): Double? { var t = plainDigits(s).trim().lowercase().replace(" ", ""); if (t.isEmpty()) return null; val k = if (t.endsWith("k")) 1000.0 else 1.0; t = t.removeSuffix("k")
        if (k == 1.0 && Regex("""\d{1,3}([.,]\d{3})+""").matches(t) && !t.startsWith("0")) t = t.replace(",", "").replace(".", "")
        return (t.replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 && it.isFinite() } ?: return Double.NaN) * k }

    /** today, yesterday, +7, -3, 12, 12/3, 12/3/27, 12 Mar, 12 March 2027 and 2027-03-12. Without a year, the nearest one. Days come before months. */
    fun date(s: String, today: Int): Int? { val t = Speech.plain(plainDigits(s).trim()).replace(",", ""); when (t) { "today", "azi" -> return today; "yesterday", "ieri" -> return today - 1; "tomorrow", "maine" -> return today + 1 }
        Regex("""([+-])(\d{1,4})""").matchEntire(t)?.let { return today + it.groupValues[2].toInt() * if (it.groupValues[1] == "-") -1 else 1 }
        fun make(d: Int, m: Int, y: Int?): Int? { fun on(y: Int) = runCatching { LocalDate.of(y, m, d).ep() }.getOrNull()
            if (y != null) return on(if (y < 100) 2000 + y else y).takeIf { y < 100 || y in 1970..2199 }; val now = today.date().year; return (now - 1..now + 1).mapNotNull(::on).minByOrNull { kotlin.math.abs(it - today) } }
        Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""").matchEntire(t)?.let { val (y, m, d) = it.destructured; return make(d.toInt(), m.toInt(), y.toInt()) }
        Regex("""(\d{1,2})[/.-](\d{1,2})(?:[/.-](\d{4}|\d{2}))?""").matchEntire(t)?.let { val (d, m, y) = it.destructured; return make(d.toInt(), m.toInt(), y.toIntOrNull()) }
        Regex("""(\d{1,2}) ?([a-z]{3,9})(?: (\d{4}))?""").matchEntire(t)?.let { val (d, m, y) = it.destructured; val i = Fmt.MON.indexOfFirst { n -> m.startsWith(n.lowercase()) }.let { if (it >= 0) it else RO_MONTHS.indexOfFirst { n -> n != "" && m.startsWith(n) } }; return if (i < 0) null else make(d.toInt(), i + 1, y.toIntOrNull()) }
        Regex("""\d{1,2}""").matchEntire(t)?.let { val n = today.date(); return make(t.toInt(), n.monthValue, n.year) }; return null }

    /** 23:30, 23.30, 2330 and 7 are times of day. Minutes after midnight. */
    fun clock(s: String): Double? { val t = plainDigits(s).trim().replace('.', ':'); if (t.isEmpty()) return null; val (h, m) = when {
            Regex("""\d{1,2}:\d{2}""").matches(t) -> t.split(":").map { it.toInt() }; Regex("""\d{3,4}""").matches(t) -> listOf(t.dropLast(2).toInt(), t.takeLast(2).toInt()); Regex("""\d{1,2}""").matches(t) -> listOf(t.toInt(), 0); else -> return Double.NaN }
        return if (h == 24 && m == 0) 0.0 else if (h > 23 || m > 59) Double.NaN else h * 60.0 + m }

    /** 25:30 is minutes and seconds, 1:02:30 has hours in front, 25 is minutes. */
    fun run(s: String): Double? { val t = plainDigits(s).trim().removeSuffix("min").trim(); if (t.isEmpty()) return null; Regex("""(?:(\d{1,2}):)?(\d{1,2}):(\d{2})""").matchEntire(t)?.let { val (h, m, x) = it.destructured; return (h.toIntOrNull() ?: 0) * 60 + m.toInt() + x.toInt() / 60.0 }; return number(t) }

    /** 1:30, 1h30, 1h, 1.5h, 45m and 90 are lengths. A bare number is minutes. */
    fun length(s: String): Double? { val t = plainDigits(s).trim().lowercase().replace(" ", "").replace("min", "m"); if (t.isEmpty()) return null
        Regex("""(\d{1,2}):(\d{2})""").matchEntire(t)?.let { return it.groupValues[1].toDouble() * 60 + it.groupValues[2].toInt() }
        Regex("""(\d+(?:[.,]\d+)?)h(?:(\d{1,2})m?)?""").matchEntire(t)?.let { return (it.groupValues[1].replace(',', '.').toDouble() * 60 + (it.groupValues[2].toIntOrNull() ?: 0)).roundToInt().toDouble() }
        return t.removeSuffix("m").toIntOrNull()?.takeIf { it >= 0 }?.toDouble() ?: Double.NaN }
}
