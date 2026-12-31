package com.example.yearlydot.data.repository

import com.example.yearlydot.data.calendar.CalendarEventText
import com.example.yearlydot.data.calendar.DeviceCalendar
import com.example.yearlydot.data.db.DayEntryDao
import com.example.yearlydot.data.db.SpecialDayDao
import com.example.yearlydot.data.model.DEFAULT_SPECIAL_BORDER_COLOR
import com.example.yearlydot.data.model.DayEntry
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class DayRepository(
    private val dayEntryDao: DayEntryDao,
    private val specialDayDao: SpecialDayDao,
    private val widgetUpdater: WidgetUpdater,
    // 휴대폰 캘린더로 내보낸 항목은 앱에서 고치거나 지울 때 캘린더에도 반영한다
    private val deviceCalendar: DeviceCalendar
) {
    fun observeEntry(date: LocalDate): Flow<DayEntry?> = dayEntryDao.observe(date)

    fun observeMemoDates(start: LocalDate, end: LocalDate): Flow<Set<LocalDate>> =
        dayEntryDao.observeDatesInRange(start, end).map { it.toSet() }

    // 출력용: 범위 안 메모를 날짜별로
    suspend fun getMemos(start: LocalDate, end: LocalDate): Map<LocalDate, String> =
        dayEntryDao.getInRange(start, end).associate { it.date to it.memo }

    fun observeMemos(start: LocalDate, end: LocalDate): Flow<Map<LocalDate, String>> =
        dayEntryDao.observeInRange(start, end).map { entries -> entries.associate { it.date to it.memo } }

    // 메모를 비우면 행을 삭제한다. 내보낸 일정 ID 같은 다른 컬럼은 유지한다
    suspend fun saveMemo(date: LocalDate, memo: String) {
        val existing = dayEntryDao.get(date)
        val eventId = existing?.calendarEventId
        if (memo.isBlank()) {
            dayEntryDao.delete(date)
            eventId?.let { deviceCalendar.deleteEvent(it) }
        } else {
            dayEntryDao.upsert(existing?.copy(memo = memo, updatedAt = System.currentTimeMillis()) ?: DayEntry(date, memo))
            eventId?.let { deviceCalendar.updateAllDayEvent(it, date, CalendarEventText.memoTitle(memo), memo, yearly = false) }
        }
    }

    fun observeSpecialDays(): Flow<List<SpecialDay>> = specialDayDao.observeAll()

    // 매년 반복 항목을 실제 날짜로 펼쳐서 날짜별로 묶는다
    fun observeSpecialDaysInRange(start: LocalDate, end: LocalDate): Flow<Map<LocalDate, List<SpecialDay>>> =
        specialDayDao.observeInRangeOrRepeating(start, end).map { days ->
            (start.year..end.year)
                .flatMap { year -> days.mapNotNull { day -> day.occurrenceIn(year)?.let { it to day } } }
                .filter { (date, _) -> date in start..end }
                .groupBy({ it.first }, { it.second })
        }

    fun observeSpecialDaysInYear(year: Int): Flow<Map<LocalDate, List<SpecialDay>>> =
        observeSpecialDaysInRange(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))

    suspend fun getSpecialDay(id: Long): SpecialDay? = specialDayDao.get(id)

    suspend fun addSpecialDay(day: SpecialDay): Long =
        specialDayDao.insert(day).also { widgetUpdater.updateAll() }

    // 편집 화면은 내보낸 일정 ID를 모르므로 저장된 값을 이어받는다
    suspend fun updateSpecialDay(day: SpecialDay) {
        val eventId = specialDayDao.get(day.id)?.calendarEventId
        specialDayDao.update(day.copy(calendarEventId = eventId))
        eventId?.let { deviceCalendar.updateAllDayEvent(it, day.date, day.title, "", day.repeatYearly) }
        widgetUpdater.updateAll()
    }

    suspend fun deleteSpecialDay(day: SpecialDay) {
        val eventId = specialDayDao.get(day.id)?.calendarEventId
        specialDayDao.delete(day)
        eventId?.let { deviceCalendar.deleteEvent(it) }
        widgetUpdater.updateAll()
    }
}

/** 특별한 날 → 칸 테두리 색. 색을 지정하지 않은 날은 [DEFAULT_SPECIAL_BORDER_COLOR]를 쓴다. */
fun specialBorderColors(specialDays: Map<LocalDate, List<SpecialDay>>): Map<LocalDate, Int> =
    specialDays.mapValues { (_, days) -> days.firstNotNullOfOrNull { it.colorArgb } ?: DEFAULT_SPECIAL_BORDER_COLOR }

/**
 * [year]에 이 특별한 날이 표시될 날짜. 반복 항목은 등록 연도부터 표시하고,
 * 2/29 반복은 평년에 2/28로 표시한다([LocalDate.withYear] 동작).
 */
internal fun SpecialDay.occurrenceIn(year: Int): LocalDate? = when {
    !repeatYearly -> date.takeIf { it.year == year }
    year < date.year -> null
    else -> date.withYear(year)
}
