package com.lifetracker.studio

import kotlin.math.roundToInt

/** What someone types on a keyboard, read generously. null: left blank. NaN: can't be read. */
object Parse {
    /** 8500, 8,500, 8.5k, 62,5 and 62.5. A comma or point before exactly three digits separates thousands. */
    fun number(s: String): Double? { var t = s.trim().lowercase().replace(" ", ""); if (t.isEmpty()) return null; val k = if (t.endsWith("k")) 1000.0 else 1.0; t = t.removeSuffix("k")
        if (k == 1.0 && Regex("""\d{1,3}([.,]\d{3})+""").matches(t) && !t.startsWith("0")) t = t.replace(",", "").replace(".", "")
        return (t.replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 && it.isFinite() } ?: return Double.NaN) * k }

    /** 23:30, 23.30, 2330 and 7 are times of day. Minutes after midnight. */
    fun clock(s: String): Double? { val t = s.trim().replace('.', ':'); if (t.isEmpty()) return null; val (h, m) = when {
            Regex("""\d{1,2}:\d{2}""").matches(t) -> t.split(":").map { it.toInt() }; Regex("""\d{3,4}""").matches(t) -> listOf(t.dropLast(2).toInt(), t.takeLast(2).toInt()); Regex("""\d{1,2}""").matches(t) -> listOf(t.toInt(), 0); else -> return Double.NaN }
        return if (h == 24 && m == 0) 0.0 else if (h > 23 || m > 59) Double.NaN else h * 60.0 + m }

    /** 1:30, 1h30, 1h, 1.5h, 45m and 90 are lengths. A bare number is minutes. */
    fun length(s: String): Double? { val t = s.trim().lowercase().replace(" ", "").replace("min", "m"); if (t.isEmpty()) return null
        Regex("""(\d{1,2}):(\d{2})""").matchEntire(t)?.let { return it.groupValues[1].toDouble() * 60 + it.groupValues[2].toInt() }
        Regex("""(\d+(?:[.,]\d+)?)h(?:(\d{1,2})m?)?""").matchEntire(t)?.let { return (it.groupValues[1].replace(',', '.').toDouble() * 60 + (it.groupValues[2].toIntOrNull() ?: 0)).roundToInt().toDouble() }
        return t.removeSuffix("m").toIntOrNull()?.takeIf { it >= 0 }?.toDouble() ?: Double.NaN }
}
