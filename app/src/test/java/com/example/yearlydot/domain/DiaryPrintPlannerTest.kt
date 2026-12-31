package com.example.yearlydot.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class DiaryPrintPlannerTest {

    private val monday = DayOfWeek.MONDAY

    @Test
    fun week_singleSpread_noMonthOverview() {
        val range = PrintRange.week(LocalDate.of(2026, 10, 8), monday)
        assertEquals(LocalDate.of(2026, 10, 5), range.start)
        assertEquals(LocalDate.of(2026, 10, 11), range.end)
        assertFalse(range.includesMonthOverview)

        val pages = DiaryPrintPlanner.plan(range, monday)
        assertEquals(listOf(PrintPage.WeekSpread(LocalDate.of(2026, 10, 5), null)), pages)
    }

    @Test
    fun month_overviewFirst_thenWeeksPairedTwoPerPage() {
        // 2026년 10월: 1일이 목요일 → 월요일 시작 주는 9/28, 10/5, 10/12, 10/19, 10/26 (5주)
        val pages = DiaryPrintPlanner.plan(PrintRange.month(YearMonth.of(2026, 10)), monday)
        assertEquals(
            listOf(
                PrintPage.MonthOverview(YearMonth.of(2026, 10)),
                PrintPage.WeekSpread(LocalDate.of(2026, 9, 28), LocalDate.of(2026, 10, 5)),
                PrintPage.WeekSpread(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 19)),
                PrintPage.WeekSpread(LocalDate.of(2026, 10, 26), null)
            ),
            pages
        )
    }

    @Test
    fun year_has12Overviews_andEveryWeekOnce() {
        val pages = DiaryPrintPlanner.plan(PrintRange.year(2026), monday)
        assertEquals(12, pages.count { it is PrintPage.MonthOverview })
        val weeks = pages.filterIsInstance<PrintPage.WeekSpread>().flatMap { listOfNotNull(it.left, it.right) }
        assertEquals(weeks.distinct(), weeks)
        assertEquals(LocalDate.of(2025, 12, 29), weeks.first())   // 1/1이 들어 있는 주
        assertTrue(weeks.last() <= LocalDate.of(2026, 12, 31))
        assertEquals(53, weeks.size)
        // 각 달 쪽은 그 달 월간 표로 시작한다
        assertEquals(PrintPage.MonthOverview(YearMonth.of(2026, 1)), pages.first())
    }

    @Test
    fun monthGrid_fillsWholeWeeks() {
        val grid = DiaryPrintPlanner.monthGrid(YearMonth.of(2026, 2), DayOfWeek.SUNDAY)
        assertEquals(0, grid.size % 7)
        assertEquals(DayOfWeek.SUNDAY, grid.first().dayOfWeek)
        assertTrue(LocalDate.of(2026, 2, 1) in grid && LocalDate.of(2026, 2, 28) in grid)
    }
}
