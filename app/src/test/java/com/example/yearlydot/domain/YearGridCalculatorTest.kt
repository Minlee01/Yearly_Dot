package com.example.yearlydot.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class YearGridCalculatorTest {

    @Test
    fun daysInYear_leapAndCommonYears() {
        assertEquals(365, YearGridCalculator.daysInYear(2026))
        assertEquals(366, YearGridCalculator.daysInYear(2028))
        assertEquals(366, YearGridCalculator.daysInYear(2000)) // 400의 배수
        assertEquals(365, YearGridCalculator.daysInYear(2100)) // 100의 배수
    }

    @Test
    fun indexOf_firstAndLastDay() {
        assertEquals(0, YearGridCalculator.indexOf(LocalDate.of(2026, 1, 1)))
        assertEquals(364, YearGridCalculator.indexOf(LocalDate.of(2026, 12, 31)))
        assertEquals(365, YearGridCalculator.indexOf(LocalDate.of(2028, 12, 31)))
    }

    @Test
    fun indexOf_aroundFebruary29() {
        assertEquals(59, YearGridCalculator.indexOf(LocalDate.of(2028, 2, 29)))
        assertEquals(60, YearGridCalculator.indexOf(LocalDate.of(2028, 3, 1)))
        assertEquals(59, YearGridCalculator.indexOf(LocalDate.of(2026, 3, 1)))
    }

    @Test
    fun dateAt_isInverseOfIndexOf() {
        for (year in listOf(2026, 2028)) {
            for (index in 0 until YearGridCalculator.daysInYear(year)) {
                assertEquals(index, YearGridCalculator.indexOf(YearGridCalculator.dateAt(year, index)))
            }
        }
        assertEquals(LocalDate.of(2028, 2, 29), YearGridCalculator.dateAt(2028, 59))
    }

    @Test
    fun progress_specExample() {
        val progress = YearGridCalculator.progress(LocalDate.of(2026, 10, 29))
        assertEquals(302, progress.elapsedDays)
        assertEquals(365, progress.totalDays)
        assertEquals(82.7f, progress.percent, 0.05f)
    }

    @Test
    fun progress_firstAndLastDay() {
        assertEquals(1, YearGridCalculator.progress(LocalDate.of(2026, 1, 1)).elapsedDays)

        val lastDay = YearGridCalculator.progress(LocalDate.of(2028, 12, 31))
        assertEquals(366, lastDay.elapsedDays)
        assertEquals(366, lastDay.totalDays)
        assertEquals(1f, lastDay.fraction, 0f)
    }
}
