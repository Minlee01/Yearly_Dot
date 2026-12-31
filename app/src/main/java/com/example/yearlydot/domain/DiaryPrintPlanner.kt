package com.example.yearlydot.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** 출력 범위 단위 */
enum class PrintScope { Year, Month, Week }

/** 출력물 한 쪽. 가로 용지 기준이다. */
sealed interface PrintPage {
    /** 한 달 전체(30~31일)를 달력 표 한 쪽에 */
    data class MonthOverview(val month: YearMonth) : PrintPage

    /** 다이어리처럼 가로 2단, 1단에 1주일. [right]가 없으면 오른쪽 단은 비운다 */
    data class WeekSpread(val left: LocalDate, val right: LocalDate?) : PrintPage
}

/** 사용자가 고른 범위. [start]..[end]에 속한 날만 내용이 찍히고, 주의 나머지 날은 날짜만 흐리게 나온다 */
data class PrintRange(val scope: PrintScope, val start: LocalDate, val end: LocalDate) {
    // 한 달 이상 출력할 때만 월간 전체 쪽을 함께 넣는다
    val includesMonthOverview: Boolean get() = scope != PrintScope.Week

    operator fun contains(date: LocalDate): Boolean = date in start..end

    companion object {
        fun year(year: Int) =
            PrintRange(PrintScope.Year, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))

        fun month(month: YearMonth) =
            PrintRange(PrintScope.Month, month.atDay(1), month.atEndOfMonth())

        fun week(anyDay: LocalDate, firstDayOfWeek: DayOfWeek): PrintRange {
            val start = weekStart(anyDay, firstDayOfWeek)
            return PrintRange(PrintScope.Week, start, start.plusDays(6))
        }
    }
}

object DiaryPrintPlanner {

    /**
     * 월마다 [월간 전체 쪽] → [그 달 주간 쪽들] 순서로 놓는다.
     * 주가 두 달에 걸치면 범위 안의 첫날이 속한 달에 넣고, 주간 쪽은 같은 달 안에서 두 주씩 짝짓는다.
     */
    fun plan(range: PrintRange, firstDayOfWeek: DayOfWeek): List<PrintPage> {
        val weeksByMonth = generateSequence(weekStart(range.start, firstDayOfWeek)) { it.plusWeeks(1) }
            .takeWhile { !it.isAfter(range.end) }
            .groupBy { YearMonth.from(maxOf(it, range.start)) }

        val months = generateSequence(YearMonth.from(range.start)) { it.plusMonths(1) }
            .takeWhile { !it.isAfter(YearMonth.from(range.end)) }

        return months.flatMap { month ->
            val overview = listOfNotNull(PrintPage.MonthOverview(month).takeIf { range.includesMonthOverview })
            val spreads = weeksByMonth[month].orEmpty()
                .chunked(2)
                .map { PrintPage.WeekSpread(it[0], it.getOrNull(1)) }
            overview + spreads
        }.toList()
    }

    /** 월간 달력 표에 들어갈 날짜들(앞뒤 달 포함, 주 단위로 꽉 채움) */
    fun monthGrid(month: YearMonth, firstDayOfWeek: DayOfWeek): List<LocalDate> {
        val start = weekStart(month.atDay(1), firstDayOfWeek)
        val end = month.atEndOfMonth().with(TemporalAdjusters.nextOrSame(firstDayOfWeek.minus(1)))
        return generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.toList()
    }
}

fun weekStart(date: LocalDate, firstDayOfWeek: DayOfWeek): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
