package com.example.yearlydot.ui.special

import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.data.repository.occurrenceIn
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** 목록 한 줄. [date]는 화면에 보여 줄 날짜(반복 항목은 다음에 돌아오는 날). */
data class SpecialDayRow(val day: SpecialDay, val date: LocalDate, val daysUntil: Long)

/**
 * 저장한 날이 많아져도 목록이 길게만 늘어지지 않도록 나눈다.
 * - [upcoming]: 오늘 이후(오늘 포함) 돌아오는 날을 가까운 순으로, 월별로 묶는다. 매년 반복은 다음 회차로 들어간다.
 * - [past]: 한 번뿐인 지난 날을 최근 순으로, 연도별로 묶는다. 화면에서는 기본으로 접어 둔다.
 */
data class SpecialDayGroups(
    val upcoming: Map<YearMonth, List<SpecialDayRow>>,
    val past: Map<Int, List<SpecialDayRow>>
) {
    val pastCount: Int get() = past.values.sumOf { it.size }
    val isEmpty: Boolean get() = upcoming.isEmpty() && past.isEmpty()
}

fun groupSpecialDays(days: List<SpecialDay>, today: LocalDate, query: String = ""): SpecialDayGroups {
    val keyword = query.trim()
    val rows = days
        .filter { keyword.isEmpty() || it.title.contains(keyword, ignoreCase = true) }
        .map { day ->
            val date = day.nextOccurrence(today)
            SpecialDayRow(day, date, ChronoUnit.DAYS.between(today, date))
        }
    val (upcoming, past) = rows.partition { it.daysUntil >= 0 }
    return SpecialDayGroups(
        upcoming = upcoming
            .sortedWith(compareBy({ it.date }, { it.day.title }))
            .groupBy { YearMonth.from(it.date) },
        past = past
            .sortedWith(compareByDescending<SpecialDayRow> { it.date }.thenBy { it.day.title })
            .groupBy { it.date.year }
    )
}

/** 오늘 이후 처음 돌아오는 날. 한 번뿐인 날은 원래 날짜(지났으면 과거 날짜 그대로). */
internal fun SpecialDay.nextOccurrence(today: LocalDate): LocalDate {
    if (!repeatYearly) return date
    // 등록 연도보다 이전 해에는 표시하지 않으므로, 미래 연도에 등록한 반복 날은 그 날짜가 첫 회차다
    val thisYear = occurrenceIn(today.year) ?: return date
    return if (thisYear < today) occurrenceIn(today.year + 1) ?: date else thisYear
}
