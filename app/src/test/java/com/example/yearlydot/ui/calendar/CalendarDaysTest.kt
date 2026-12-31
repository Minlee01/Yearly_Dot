package com.example.yearlydot.ui.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarDaysTest {

    @Test
    fun alwaysSixWeeks_startingOnFirstDayOfWeek() {
        for (month in 1..12) {
            val days = calendarDays(YearMonth.of(2026, month), DayOfWeek.SUNDAY)
            assertEquals(42, days.size)
            assertEquals(DayOfWeek.SUNDAY, days.first().dayOfWeek)
            assertTrue(days.contains(LocalDate.of(2026, month, 1)))
            assertTrue(days.contains(YearMonth.of(2026, month).atEndOfMonth()))
        }
    }

    @Test
    fun monthStartingOnFirstDayOfWeek_hasNoLeadingDays() {
        // 2026-02-01은 일요일
        val days = calendarDays(YearMonth.of(2026, 2), DayOfWeek.SUNDAY)
        assertEquals(LocalDate.of(2026, 2, 1), days.first())
        assertEquals(LocalDate.of(2026, 3, 14), days.last())
    }

    @Test
    fun leapFebruary_includesFebruary29() {
        val days = calendarDays(YearMonth.of(2028, 2), DayOfWeek.MONDAY)
        assertEquals(DayOfWeek.MONDAY, days.first().dayOfWeek)
        assertTrue(days.contains(LocalDate.of(2028, 2, 29)))
    }

    @Test
    fun spansYearBoundary() {
        // 2026-01-01은 목요일 → 2025-12-28(일)부터
        val days = calendarDays(YearMonth.of(2026, 1), DayOfWeek.SUNDAY)
        assertEquals(LocalDate.of(2025, 12, 28), days.first())
    }
}
