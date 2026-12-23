package com.example.util

import com.example.data.model.RepeatRule
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

val LIMA_TIMEZONE: TimeZone = TimeZone.getTimeZone("America/Lima")

private val threadLimaCalendar: ThreadLocal<Calendar> = object : ThreadLocal<Calendar>() {
    override fun initialValue(): Calendar = Calendar.getInstance(LIMA_TIMEZONE)
}

private fun sharedLimaCalendar(millis: Long = System.currentTimeMillis()): Calendar =
    (threadLimaCalendar.get() ?: Calendar.getInstance(LIMA_TIMEZONE)).apply {
        timeZone = LIMA_TIMEZONE
        timeInMillis = millis
    }

data class AgendaDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<AgendaDate> {
    override fun compareTo(other: AgendaDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun plusDays(days: Int): AgendaDate {
        val cal = toCalendar(0, 0).apply { add(Calendar.DAY_OF_MONTH, days) }
        return fromCalendar(cal)
    }

    fun plusMonths(months: Int): AgendaDate {
        val cal = toCalendar(0, 0).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, months)
        }
        return fromCalendar(cal)
    }

    fun toCalendar(hour: Int = 9, minute: Int = 0): Calendar =
        Calendar.getInstance(LIMA_TIMEZONE).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

    fun toMillis(hour: Int = 9, minute: Int = 0): Long {
        val cal = sharedLimaCalendar().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun startOfDayMillis(): Long = toMillis(0, 0)

    fun endOfDayMillis(): Long {
        val cal = sharedLimaCalendar().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    companion object {
        fun today(): AgendaDate = fromCalendar(sharedLimaCalendar())

        fun fromMillis(millis: Long): AgendaDate = fromCalendar(sharedLimaCalendar(millis))

        fun fromCalendar(cal: Calendar): AgendaDate = AgendaDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}

data class AgendaTime(
    val hour: Int,
    val minute: Int
) {
    fun format24h(): String = String.format(Locale.US, "%02d:%02d", hour, minute)

    fun format12h(): String {
        val isPm = hour >= 12
        val hour12 = when (val h = hour % 12) {
            0 -> 12
            else -> h
        }
        val period = if (isPm) "p. m." else "a. m."
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, period)
    }

    companion object {
        fun fromMillis(millis: Long): AgendaTime {
            val cal = sharedLimaCalendar(millis)
            return AgendaTime(
                hour = cal.get(Calendar.HOUR_OF_DAY),
                minute = cal.get(Calendar.MINUTE)
            )
        }
    }
}

object DateTimeUtils {
    private val spanishMonths = listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
    )

    private val spanishMonthsCapitalized = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    private val spanishDaysFull = mapOf(
        Calendar.MONDAY to "Lunes",
        Calendar.TUESDAY to "Martes",
        Calendar.WEDNESDAY to "Miércoles",
        Calendar.THURSDAY to "Jueves",
        Calendar.FRIDAY to "Viernes",
        Calendar.SATURDAY to "Sábado",
        Calendar.SUNDAY to "Domingo"
    )

    val weekHeaderLabels = listOf("L", "M", "X", "J", "V", "S", "D")

    fun monthTitle(year: Int, month: Int): String =
        "${spanishMonthsCapitalized[(month - 1).coerceIn(0, 11)]} $year"

    fun dayHeadline(date: AgendaDate): String {
        val today = AgendaDate.today()
        return when (date) {
            today -> "Hoy · ${formatShortDate(date)}"
            today.plusDays(1) -> "Mañana · ${formatShortDate(date)}"
            today.plusDays(-1) -> "Ayer · ${formatShortDate(date)}"
            else -> {
                val cal = date.toCalendar()
                val dayName = spanishDaysFull[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
                "$dayName, ${date.day} de ${spanishMonths[(date.month - 1).coerceIn(0, 11)]}"
            }
        }
    }

    fun formatDateDdMmYyyy(date: AgendaDate): String =
        String.format(Locale.US, "%02d-%02d-%04d", date.day, date.month, date.year)

    fun formatDateDdMmYyyy(millis: Long): String =
        formatDateDdMmYyyy(AgendaDate.fromMillis(millis))

    fun formatShortDate(date: AgendaDate): String =
        "${date.day} ${spanishMonths[(date.month - 1).coerceIn(0, 11)].take(3)}"

    fun formatDateTime(millis: Long): String {
        val date = AgendaDate.fromMillis(millis)
        val time = AgendaTime.fromMillis(millis)
        val today = AgendaDate.today()
        val datePart = when (date) {
            today -> "Hoy"
            today.plusDays(1) -> "Mañana"
            else -> formatDateDdMmYyyy(date)
        }
        return "$datePart · ${time.format12h()}"
    }

    fun formatTaskDueLima(millis: Long): String {
        val date = AgendaDate.fromMillis(millis)
        val time = AgendaTime.fromMillis(millis)
        return "${formatDateDdMmYyyy(date)} · ${time.format12h()}"
    }

    fun formatTime(millis: Long): String = AgendaTime.fromMillis(millis).format12h()

    fun currentLimaTimeLabel(nowMillis: Long = System.currentTimeMillis()): String {
        val date = AgendaDate.fromMillis(nowMillis)
        val time = AgendaTime.fromMillis(nowMillis)
        return "Lima (UTC-5) · ${formatDateDdMmYyyy(date)} · ${time.format12h()}"
    }

    fun limaClockReadout(nowMillis: Long = System.currentTimeMillis()): Triple<String, String, String> {
        val cal = sharedLimaCalendar(nowMillis)
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)
        val isPm = hour24 >= 12
        val hour12 = when (val h = hour24 % 12) {
            0 -> 12
            else -> h
        }
        val period = if (isPm) "p. m." else "a. m."
        val mainTime = String.format(Locale.US, "%d:%02d:%02d", hour12, minute, second)
        val dayName = spanishDaysFull[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = spanishMonths[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        val year = cal.get(Calendar.YEAR)
        val fullDate = "$dayName, $day de $month de $year"
        return Triple(mainTime, period, fullDate)
    }

    fun limaCalendar(nowMillis: Long = System.currentTimeMillis()): Calendar =
        Calendar.getInstance(LIMA_TIMEZONE).apply { timeInMillis = nowMillis }

    fun buildMonthGrid(year: Int, month: Int): List<AgendaDate?> {
        val firstOfMonth = AgendaDate(year, month, 1).toCalendar()
        val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOffset = when (firstOfMonth.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        val cells = mutableListOf<AgendaDate?>()
        repeat(firstDayOffset) { cells.add(null) }
        for (d in 1..daysInMonth) {
            cells.add(AgendaDate(year, month, d))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    fun nextOccurrenceMillis(currentTriggerMillis: Long, rule: RepeatRule): Long? {
        if (rule == RepeatRule.NONE) return null
        val cal = Calendar.getInstance(LIMA_TIMEZONE).apply { timeInMillis = currentTriggerMillis }
        val now = System.currentTimeMillis()
        do {
            when (rule) {
                RepeatRule.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
                RepeatRule.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                RepeatRule.MONTHLY -> cal.add(Calendar.MONTH, 1)
                RepeatRule.NONE -> return null
            }
        } while (cal.timeInMillis <= now)
        return cal.timeInMillis
    }

    fun greetingForCurrentHour(): String {
        val hour = sharedLimaCalendar().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Buenos días"
            in 12..19 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }

    enum class DueUrgency { DONE, NORMAL, SOON, OVERDUE }

    data class DueStatus(
        val label: String,
        val urgency: DueUrgency
    )

    fun evaluateDueStatus(
        dueAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        isCompleted: Boolean = false
    ): DueStatus {
        if (isCompleted) {
            return DueStatus("Hecha", DueUrgency.DONE)
        }
        val diffMillis = dueAtMillis - nowMillis
        val diffMinutes = diffMillis / 60_000L
        return when {
            diffMillis <= 0L -> {
                val elapsedMinutes = (-diffMillis) / 60_000L
                val suffix = when {
                    elapsedMinutes < 1L -> "recién vencida"
                    elapsedMinutes < 60L -> "hace $elapsedMinutes min"
                    elapsedMinutes < 24L * 60L -> "hace ${elapsedMinutes / 60L} h"
                    else -> "hace ${elapsedMinutes / (24L * 60L)} d"
                }
                DueStatus("Vencida · $suffix", DueUrgency.OVERDUE)
            }
            diffMinutes <= 180L -> {
                val remainText = when {
                    diffMinutes < 60L -> "en ${diffMinutes.coerceAtLeast(1)} min"
                    else -> "en ${diffMinutes / 60L} h ${diffMinutes % 60L} min"
                }
                DueStatus("Urgente · $remainText", DueUrgency.SOON)
            }
            else -> DueStatus("Con tiempo", DueUrgency.NORMAL)
        }
    }
}
