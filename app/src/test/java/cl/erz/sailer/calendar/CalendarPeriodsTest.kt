package cl.erz.sailer.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CalendarPeriodsTest {
    private val wednesday = LocalDate.of(2026, 12, 30)

    @Test
    fun `the next page is the next period`() {
        fun next(mode: String) = CalendarPeriods(mode, wednesday, 100).dateAt(101)
        assertEquals(LocalDate.of(2026, 12, 31), next("dia"))
        assertEquals(LocalDate.of(2027, 1, 2), next("tres_dias"))
        assertEquals(LocalDate.of(2027, 1, 6), next("semana"))
        assertEquals(LocalDate.of(2027, 1, 6), next("agenda"))
        assertEquals(LocalDate.of(2027, 1, 30), next("mes"))
        assertEquals(wednesday, next("resumen"))
    }

    @Test
    fun `a short month doesn't change the day of the ones after it`() {
        val periods = CalendarPeriods("mes", LocalDate.of(2027, 1, 31), 100)
        assertEquals(LocalDate.of(2027, 2, 28), periods.dateAt(101))
        assertEquals(LocalDate.of(2027, 3, 31), periods.dateAt(102))
    }

    @Test
    fun `finds the page of a day`() {
        val weeks = CalendarPeriods("semana", wednesday, 100)
        assertEquals(100, weeks.pageOf(LocalDate.of(2026, 12, 28)))
        assertEquals(101, weeks.pageOf(LocalDate.of(2027, 1, 4)))
        assertEquals(99, weeks.pageOf(LocalDate.of(2026, 12, 27)))
        assertEquals(101, CalendarPeriods("mes", wednesday, 100).pageOf(LocalDate.of(2027, 1, 1)))
        val threeDays = CalendarPeriods("tres_dias", wednesday, 100)
        assertEquals(99, threeDays.pageOf(LocalDate.of(2026, 12, 27)))
        assertNull(threeDays.pageOf(LocalDate.of(2026, 12, 31)))
    }
}
