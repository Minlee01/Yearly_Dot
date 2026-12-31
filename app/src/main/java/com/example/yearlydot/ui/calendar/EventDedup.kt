package com.example.yearlydot.ui.calendar

import com.example.yearlydot.data.calendar.DeviceEvent
import com.example.yearlydot.data.model.SpecialDay
import java.time.LocalDate

/**
 * 같은 날 앱의 특별한 날과 이름이 같은 휴대폰 일정은 뺀다(예: 공휴일 캘린더의 "크리스마스" == 앱의 "크리스마스").
 * 같은 일이 두 번 보이지 않게 하고, 앱에서 정한 색·표시를 우선한다.
 * 이름은 앞뒤 공백·연속 공백·대소문자를 무시하고 비교한다. 날짜가 다르면 이름이 같아도 그대로 둔다.
 */
internal fun Map<LocalDate, List<DeviceEvent>>.withoutSpecialDayDuplicates(
    specialDays: Map<LocalDate, List<SpecialDay>>
): Map<LocalDate, List<DeviceEvent>> =
    mapValues { (date, events) ->
        val titles = specialDays[date].orEmpty().mapTo(HashSet()) { normalizeTitle(it.title) }
        if (titles.isEmpty()) events else events.filterNot { normalizeTitle(it.title) in titles }
    }.filterValues { it.isNotEmpty() }

private val WHITESPACE = Regex("\\s+")

internal fun normalizeTitle(title: String): String = title.trim().replace(WHITESPACE, " ").lowercase()
