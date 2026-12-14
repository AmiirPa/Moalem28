package ir.moalem28.app.data

import java.time.LocalDate

/** Jalali (Solar Hijri) <-> Gregorian conversion. */
object Jalali {
    val monthNames = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
    )
    val dayNames = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")

    fun fromGregorian(gy: Int, gm: Int, gd: Int): IntArray {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + 365 * gy + (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 + gd + gdm[gm - 1]
        var jy = -1595 + 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + days / 31; jd = 1 + days % 31
        } else {
            jm = 7 + (days - 186) / 30; jd = 1 + (days - 186) % 30
        }
        return intArrayOf(jy, jm, jd)
    }

    fun toGregorian(jy0: Int, jm: Int, jd: Int): IntArray {
        val jy = jy0 + 1595
        var days = -355668 + 365 * jy + (jy / 33) * 8 + ((jy % 33) + 3) / 4 + jd +
            if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days -= 1
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val leap = (gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0
        val sal = intArrayOf(0, 31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 13 && gd > sal[gm]) {
            gd -= sal[gm]; gm++
        }
        return intArrayOf(gy, gm, gd)
    }

    fun of(date: LocalDate): IntArray = fromGregorian(date.year, date.monthValue, date.dayOfMonth)

    fun toLocalDate(jy: Int, jm: Int, jd: Int): LocalDate {
        val g = toGregorian(jy, jm, jd)
        return LocalDate.of(g[0], g[1], g[2])
    }

    /** Days in a Jalali month (Esfand has 30 days only in leap years). */
    fun monthLength(jy: Int, jm: Int): Int = when {
        jm in 1..6 -> 31
        jm in 7..11 -> 30
        else -> if (of(toLocalDate(jy + 1, 1, 1).minusDays(1))[2] == 30) 30 else 29
    }

    /**
     * "1406/05/02" (also 1406-5-2, ۱۴۰۶/۰۵/۰۲ or 14060502) -> LocalDate, or null.
     * Out-of-range months/days are rejected instead of silently rolling over (e.g. 1404/12/30 → 1405/01/01).
     */
    fun parse(text: String): LocalDate? = runCatching {
        val t = text.latinDigits().trim()
        val p = if (t.length == 8 && t.all { it.isDigit() }) listOf(t.substring(0, 4), t.substring(4, 6), t.substring(6, 8)).map { it.toInt() }
        else t.split("/", "-", ".", "\u066B", "\u060C", " ").filter { it.isNotBlank() }.map { it.trim().toInt() }
        if (p.size != 3) return@runCatching null
        val (y, m, d) = p
        if (y !in 1300..1500 || m !in 1..12 || d < 1 || d > monthLength(y, m)) return@runCatching null
        toLocalDate(y, m, d)
    }.getOrNull()

    /** Saturday = 0 … Friday = 6 */
    fun weekIndex(date: LocalDate): Int = (date.dayOfWeek.value + 1) % 7

    fun format(date: LocalDate): String {
        val j = of(date)
        return "${dayNames[weekIndex(date)]} ${j[2]} ${monthNames[j[1] - 1]} ${j[0]}"
    }
}

/** Converts Persian (۰-۹) and Arabic-Indic (٠-٩) digits to Latin. */
fun String.latinDigits(): String = buildString {
    for (c in this@latinDigits) append(
        when (c) { in '۰'..'۹' -> '0' + (c - '۰'); in '٠'..'٩' -> '0' + (c - '٠'); else -> c }
    )
}
