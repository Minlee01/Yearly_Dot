package com.example.yearlydot.ui.special

import com.example.yearlydot.data.model.SpecialDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class SpecialDayGroupsTest {

    private val today = LocalDate.of(2026, 10, 29)

    private fun day(id: Long, date: LocalDate, title: String, repeat: Boolean = false) =
        SpecialDay(id = id, date = date, title = title, repeatYearly = repeat)

    @Test
    fun repeating_movesToNextYear_whenPassed() {
        val newYear = day(1, LocalDate.of(2026, 1, 1), "새해", repeat = true)
        assertEquals(LocalDate.of(2027, 1, 1), newYear.nextOccurrence(today))
    }

    @Test
    fun upcomingSortedAndGroupedByMonth_pastByYearNewestFirst() {
        val days = listOf(
            day(1, LocalDate.of(2026, 1, 1), "새해", repeat = true),
            day(2, LocalDate.of(2026, 11, 14), "여행"),
            day(3, LocalDate.of(2026, 10, 29), "오늘 일"),
            day(4, LocalDate.of(2025, 3, 1), "작년 일"),
            day(5, LocalDate.of(2026, 3, 1), "올봄 일")
        )
        val groups = groupSpecialDays(days, today)

        assertEquals(
            listOf(YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2027, 1)),
            groups.upcoming.keys.toList()
        )
        assertEquals(0L, groups.upcoming.getValue(YearMonth.of(2026, 10)).single().daysUntil)
        assertEquals(listOf(2026, 2025), groups.past.keys.toList())
        assertEquals(2, groups.pastCount)
    }

    @Test
    fun query_filtersByTitle() {
        val days = listOf(day(1, LocalDate.of(2026, 11, 14), "제주 여행"), day(2, LocalDate.of(2026, 12, 1), "생일"))
        val groups = groupSpecialDays(days, today, query = "여행")
        assertEquals(listOf("제주 여행"), groups.upcoming.values.flatten().map { it.day.title })
        assertTrue(groupSpecialDays(days, today, query = "없음").isEmpty)
    }
}
