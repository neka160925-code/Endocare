package com.example.model

import java.util.Calendar
import java.util.Locale

data class EndoDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<EndoDate> {

    val isoString: String
        get() = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun toCalendar(): Calendar {
        return Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun plusDays(days: Int): EndoDate {
        val cal = toCalendar()
        cal.add(Calendar.DAY_OF_MONTH, days)
        return fromCalendar(cal)
    }

    fun minusDays(days: Int): EndoDate = plusDays(-days)

    fun plusMonths(months: Int): EndoDate {
        val cal = toCalendar()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, months)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, day.coerceAtMost(maxDay))
        return fromCalendar(cal)
    }

    fun daysUntil(other: EndoDate): Int {
        val diffMillis = other.toEpochDays() - this.toEpochDays()
        return diffMillis.toInt()
    }

    private fun toEpochDays(): Long {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }
        return cal.timeInMillis / 86_400_000L
    }

    /**
     * 1 = Lunes, 7 = Domingo
     */
    fun dayOfWeekMondayFirst(): Int {
        val dow = toCalendar().get(Calendar.DAY_OF_WEEK)
        return when (dow) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun daysInMonth(): Int {
        val cal = toCalendar()
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun firstDayOfMonth(): EndoDate = EndoDate(year, month, 1)

    fun yearMonthKey(): String = String.format(Locale.US, "%04d-%02d", year, month)

    fun spanishMonthName(): String = when (month) {
        1 -> "Enero"
        2 -> "Febrero"
        3 -> "Marzo"
        4 -> "Abril"
        5 -> "Mayo"
        6 -> "Junio"
        7 -> "Julio"
        8 -> "Agosto"
        9 -> "Septiembre"
        10 -> "Octubre"
        11 -> "Noviembre"
        12 -> "Diciembre"
        else -> ""
    }

    fun spanishShortMonthName(): String = when (month) {
        1 -> "Ene"
        2 -> "Feb"
        3 -> "Mar"
        4 -> "Abr"
        5 -> "May"
        6 -> "Jun"
        7 -> "Jul"
        8 -> "Ago"
        9 -> "Sep"
        10 -> "Oct"
        11 -> "Nov"
        12 -> "Dic"
        else -> ""
    }

    fun spanishWeekdayName(): String = when (dayOfWeekMondayFirst()) {
        1 -> "Lunes"
        2 -> "Martes"
        3 -> "Miércoles"
        4 -> "Jueves"
        5 -> "Viernes"
        6 -> "Sábado"
        7 -> "Domingo"
        else -> ""
    }

    fun formattedSpanish(): String =
        "${spanishWeekdayName()}, $day de ${spanishMonthName().lowercase()} de $year"

    fun formattedShortSpanish(): String =
        "$day ${spanishShortMonthName()}"

    override fun compareTo(other: EndoDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    companion object {
        fun today(): EndoDate = fromCalendar(Calendar.getInstance())

        fun fromCalendar(cal: Calendar): EndoDate = EndoDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )

        fun parse(iso: String): EndoDate? {
            val parts = iso.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..31) return null
            return EndoDate(y, m, d)
        }
    }
}
