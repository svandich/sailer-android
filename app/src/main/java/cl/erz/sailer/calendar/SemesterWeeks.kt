package cl.erz.sailer.calendar

import java.time.LocalDate

/**
 * The university's own week numbers: from 1 when a semester's classes start,
 * up to 15, without counting breaks. The site doesn't say them, so they are
 * worked out from the [events]: a week counts if any course has its usual
 * classes in it. Breaks have none, and neither do the weeks of exams, which
 * go without a number.
 */
class SemesterWeeks(events: List<CalendarEvent>) {

    private val numbers = mutableMapOf<LocalDate, Int>()

    init {
        val semesters = sortedMapOf<String, MutableSet<LocalDate>>()
        for ((course, blocks) in events.filter { it.isSchedule }.groupBy { it.courseUrl }) {
            val semester = course?.let { SEMESTER.find(it) }?.groupValues?.get(1) ?: continue
            val all = blocks.map { CalendarPeriods.monday(it.startDate) }.toSet()
            for (ofKind in blocks.groupBy { it.kind }.values) {
                // Usual classes are there most weeks; a control, a reclamo or an exam now and then.
                val weeks = ofKind.map { CalendarPeriods.monday(it.startDate) }.toSet()
                if (weeks.size >= MIN_WEEKS && weeks.size * 2 > all.size) semesters.getOrPut(semester) { mutableSetOf() } += weeks
            }
        }
        for (weeks in semesters.values) weeks.sorted().take(MAX_WEEKS).forEachIndexed { i, monday -> numbers[monday] = i + 1 }
    }

    /** The number of the week with [day], or null in breaks, exams and between semesters. */
    fun numberOf(day: LocalDate): Int? = numbers[CalendarPeriods.monday(day)]

    private companion object {
        const val MIN_WEEKS = 3
        const val MAX_WEEKS = 15
        val SEMESTER = Regex("^https://[^/]+/[^/]+/(\\d{4}/\\d+)/")
    }
}
