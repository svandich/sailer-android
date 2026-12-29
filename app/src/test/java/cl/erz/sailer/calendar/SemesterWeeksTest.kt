package cl.erz.sailer.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SemesterWeeksTest {
    private val start = LocalDate.of(2026, 8, 3)

    private fun block(day: LocalDate, kind: String, course: String = "2026/2/AB1000/1") = CalendarEvent(
        "$day$kind$course", day.atTime(10, 0), day.atTime(12, 0), false, kind, "Curso", null, null, "https://www.u-cursos.cl/ingenieria/$course/",
    )

    // 17 weeks, two of them breaks, then two of exams.
    private val spring = (0L..16L).filter { it != 6L && it != 12L }.map { block(start.plusWeeks(it).plusDays(1), "Cátedra") } +
        listOf(block(start.plusWeeks(5), "Control"), block(start.plusWeeks(17), "Examen"), block(start.plusWeeks(18), "Examen"))

    @Test
    fun `counts from the start of classes, without breaks or exams`() {
        val weeks = SemesterWeeks(spring)
        assertNull(weeks.numberOf(start.minusDays(1)))
        assertEquals(1, weeks.numberOf(start))
        assertEquals(6, weeks.numberOf(start.plusWeeks(5).plusDays(6)))
        assertNull(weeks.numberOf(start.plusWeeks(6)))
        assertEquals(7, weeks.numberOf(start.plusWeeks(7)))
        assertEquals(15, weeks.numberOf(start.plusWeeks(16)))
        assertNull(weeks.numberOf(start.plusWeeks(17)))
    }

    @Test
    fun `each semester starts again, even during the exams of the one before`() {
        val summer = start.plusWeeks(18)
        val weeks = SemesterWeeks(spring + (0L..5L).map { block(summer.plusWeeks(it), "Cátedra", "2026/3/CD2000/1") })
        assertEquals(15, weeks.numberOf(start.plusWeeks(16)))
        assertEquals(1, weeks.numberOf(summer))
        assertEquals(6, weeks.numberOf(summer.plusWeeks(5)))
        assertNull(weeks.numberOf(summer.plusWeeks(6)))
    }

    @Test
    fun `a week without one course's class counts if another has it, and it never passes 15`() {
        val other = (0L..19L).map { block(start.plusWeeks(it), "Cátedra", "2026/2/EF3000/1") }
        val weeks = SemesterWeeks(spring + other)
        assertEquals(7, weeks.numberOf(start.plusWeeks(6)))
        assertNull(weeks.numberOf(start.plusWeeks(15)))
        assertNull(SemesterWeeks(listOf(block(start, "Examen"))).numberOf(start))
    }
}
