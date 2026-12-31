package com.example.yearlydot.ui.calendar

import com.example.yearlydot.data.calendar.DeviceEvent
import com.example.yearlydot.data.model.SpecialDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EventDedupTest {

    private val xmas = LocalDate.of(2026, 12, 25)

    private fun event(id: Long, title: String) = DeviceEvent(id, title, 0, 0, true, 0, "공휴일")
    private fun special(title: String, date: LocalDate = xmas) = SpecialDay(id = 1, date = date, title = title)

    @Test
    fun sameTitleSameDay_isHidden_ignoringSpacesAndCase() {
        val events = mapOf(xmas to listOf(event(1, " 크리스마스 "), event(2, "Merry  Christmas"), event(3, "가족 모임")))
        val specials = mapOf(xmas to listOf(special("크리스마스"), special("merry christmas")))
        assertEquals(listOf(3L), events.withoutSpecialDayDuplicates(specials).getValue(xmas).map { it.eventId })
    }

    @Test
    fun sameTitleDifferentDay_isKept() {
        val other = xmas.minusDays(1)
        val events = mapOf(other to listOf(event(1, "크리스마스")))
        val specials = mapOf(xmas to listOf(special("크리스마스")))
        assertEquals(events, events.withoutSpecialDayDuplicates(specials))
    }

    @Test
    fun dayWithOnlyDuplicates_disappears() {
        val events = mapOf(xmas to listOf(event(1, "크리스마스")))
        assertTrue(events.withoutSpecialDayDuplicates(mapOf(xmas to listOf(special("크리스마스")))).isEmpty())
    }
}
