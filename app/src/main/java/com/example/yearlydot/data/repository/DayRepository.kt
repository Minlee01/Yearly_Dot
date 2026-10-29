package com.example.yearlydot.data.repository

import com.example.yearlydot.data.db.DayEntryDao
import com.example.yearlydot.data.db.SpecialDayDao
import com.example.yearlydot.data.model.DayEntry
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class DayRepository(
    private val dayEntryDao: DayEntryDao,
    private val specialDayDao: SpecialDayDao,
    private val widgetUpdater: WidgetUpdater
) {
    fun observeEntry(date: LocalDate): Flow<DayEntry?> = dayEntryDao.observe(date)

    fun observeMemoDates(start: LocalDate, end: LocalDate): Flow<Set<LocalDate>> =
        dayEntryDao.observeDatesInRange(start, end).map { it.toSet() }

    // 메모를 비우면 행을 삭제한다
    suspend fun saveMemo(date: LocalDate, memo: String) {
        if (memo.isBlank()) dayEntryDao.delete(date) else dayEntryDao.upsert(DayEntry(date, memo))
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

    suspend fun updateSpecialDay(day: SpecialDay) {
        specialDayDao.update(day)
        widgetUpdater.updateAll()
    }

    suspend fun deleteSpecialDay(day: SpecialDay) {
        specialDayDao.delete(day)
        widgetUpdater.updateAll()
    }
}

/** 특별한 날 → 칸 테두리 색. 색을 지정하지 않은 날은 [defaultColor](테마의 specialBorder)를 쓴다. */
fun specialBorderColors(specialDays: Map<LocalDate, List<SpecialDay>>, defaultColor: Int): Map<LocalDate, Int> =
    specialDays.mapValues { (_, days) -> days.firstNotNullOfOrNull { it.colorArgb } ?: defaultColor }

/**
 * [year]에 이 특별한 날이 표시될 날짜. 반복 항목은 등록 연도부터 표시하고,
 * 2/29 반복은 평년에 2/28로 표시한다([LocalDate.withYear] 동작).
 */
internal fun SpecialDay.occurrenceIn(year: Int): LocalDate? = when {
    !repeatYearly -> date.takeIf { it.year == year }
    year < date.year -> null
    else -> date.withYear(year)
}
