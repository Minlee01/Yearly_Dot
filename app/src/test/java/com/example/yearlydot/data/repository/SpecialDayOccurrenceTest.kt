package com.example.yearlydot.data.repository

import com.example.yearlydot.data.model.SpecialDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SpecialDayOccurrenceTest {

    private fun day(date: LocalDate, repeat: Boolean) =
        SpecialDay(date = date, title = "test", repeatYearly = repeat)

    @Test
    fun nonRepeating_onlyInItsYear() {
        val d = day(LocalDate.of(2026, 5, 5), repeat = false)
        assertEquals(LocalDate.of(2026, 5, 5), d.occurrenceIn(2026))
        assertNull(d.occurrenceIn(2027))
    }

    @Test
    fun repeating_fromRegisteredYear() {
        val d = day(LocalDate.of(2026, 5, 5), repeat = true)
        assertNull(d.occurrenceIn(2025))
        assertEquals(LocalDate.of(2030, 5, 5), d.occurrenceIn(2030))
    }

    @Test
    fun repeatingFebruary29_fallsOnFebruary28InCommonYears() {
        val d = day(LocalDate.of(2028, 2, 29), repeat = true)
        assertEquals(LocalDate.of(2029, 2, 28), d.occurrenceIn(2029))
        assertEquals(LocalDate.of(2032, 2, 29), d.occurrenceIn(2032))
    }
}
