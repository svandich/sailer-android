package cl.erz.sailer.calendar

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * The periods a calendar view (one of [CalendarRepository.MODES]) is swiped
 * through, as numbered pages: page [page] is the one opened on [date], and
 * each page next to it is a day, three days, a week or a month away.
 */
class CalendarPeriods(val mode: String, private val date: LocalDate, private val page: Int) {

    /** The date a page is opened on: the same weekday, or day of the month, as [date]. */
    fun dateAt(page: Int): LocalDate {
        val away = (page - this.page).toLong()
        return when (mode) {
            "resumen" -> date
            "mes" -> date.plusMonths(away)
            else -> date.plusDays(away * days)
        }
    }

    /** The page with [day], or null if no page starts there (three days and the agenda start on any day). */
    fun pageOf(day: LocalDate): Int? {
        val away = when (mode) {
            "resumen" -> 0L
            "mes" -> ChronoUnit.MONTHS.between(YearMonth.from(date), YearMonth.from(day))
            "semana" -> ChronoUnit.WEEKS.between(monday(date), monday(day))
            else -> ChronoUnit.DAYS.between(date, day).let { if (it % days == 0L) it / days else return null }
        }
        return page + away.toInt()
    }

    private val days: Long get() = when (mode) {
        "dia" -> 1
        "tres_dias" -> 3
        else -> 7
    }

    companion object {
        fun monday(day: LocalDate): LocalDate = day.minusDays(day.dayOfWeek.value - 1L)
    }
}
