package com.example.yearlydot.data.calendar

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class DeviceEventGroupingTest {

    private val seoul = ZoneId.of("Asia/Seoul")
    private val start = LocalDate.of(2026, 10, 1)
    private val end = LocalDate.of(2026, 10, 31)

    private fun event(id: Long, begin: Long, finish: Long, allDay: Boolean) =
        DeviceEvent(id, "e$id", begin, finish, allDay, 0, "cal")

    private fun utcMidnight(date: LocalDate) = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    @Test
    fun allDayEvent_isOneDay_inUtc_evenInPositiveOffsetZone() {
        val day = LocalDate.of(2026, 10, 9)
        val grouped = groupByDay(listOf(event(1, utcMidnight(day), utcMidnight(day.plusDays(1)), true)), start, end, seoul)
        assertEquals(setOf(day), grouped.keys)
    }

    @Test
    fun timedEventOverMidnight_appearsOnBothDays_andAllDayComesFirst() {
        val begin = LocalDate.of(2026, 10, 9).atTime(23, 0).atZone(seoul).toInstant().toEpochMilli()
        val finish = LocalDate.of(2026, 10, 10).atTime(1, 0).atZone(seoul).toInstant().toEpochMilli()
        val allDay = event(2, utcMidnight(LocalDate.of(2026, 10, 10)), utcMidnight(LocalDate.of(2026, 10, 11)), true)
        val grouped = groupByDay(listOf(event(1, begin, finish, false), allDay), start, end, seoul)
        assertEquals(listOf(LocalDate.of(2026, 10, 9), LocalDate.of(2026, 10, 10)), grouped.keys.toList())
        assertEquals(listOf(2L, 1L), grouped.getValue(LocalDate.of(2026, 10, 10)).map { it.eventId })
    }

    @Test
    fun memoTitle_usesFirstNonBlankLine_truncated() {
        assertEquals("둘째 줄", CalendarEventText.memoTitle("\n  둘째 줄  \n셋째"))
        assertEquals(40, CalendarEventText.memoTitle("가".repeat(100)).length)
    }
}
