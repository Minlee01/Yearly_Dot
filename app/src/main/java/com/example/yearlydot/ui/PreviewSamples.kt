package com.example.yearlydot.ui

import com.example.yearlydot.data.model.DEFAULT_SPECIAL_BORDER_COLOR
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.data.model.ThemeColors
import java.time.LocalDate

/** @Preview 전용 예시 데이터 */
internal object PreviewSamples {
    val today: LocalDate = LocalDate.of(2026, 10, 29)

    val colors = ThemeColors.Default

    val specialDays = listOf(
        SpecialDay(id = 1, date = LocalDate.of(2026, 1, 1), title = "새해", repeatYearly = true),
        SpecialDay(id = 2, date = LocalDate.of(2026, 5, 5), title = "어린이날", colorArgb = 0xFF1E88E5.toInt(), repeatYearly = true),
        SpecialDay(id = 3, date = LocalDate.of(2026, 10, 9), title = "한글날", colorArgb = 0xFF8E24AA.toInt()),
        SpecialDay(id = 4, date = LocalDate.of(2026, 11, 14), title = "여행", colorArgb = 0xFFE53935.toInt())
    )

    val specialBorders: Map<LocalDate, Int> =
        specialDays.associate { it.date to (it.colorArgb ?: DEFAULT_SPECIAL_BORDER_COLOR) }

    val memoDates: Set<LocalDate> = setOf(
        today.minusDays(1),
        today.minusDays(3),
        today.minusDays(8),
        today.plusDays(5)
    )
}
