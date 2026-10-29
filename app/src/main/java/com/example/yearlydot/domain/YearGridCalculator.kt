package com.example.yearlydot.domain

import java.time.LocalDate
import java.time.Year

data class YearProgress(
    val year: Int,
    val elapsedDays: Int,
    val totalDays: Int
) {
    val fraction: Float get() = elapsedDays.toFloat() / totalDays
    val percent: Float get() = fraction * 100f
}

object YearGridCalculator {

    fun daysInYear(year: Int): Int = Year.of(year).length()

    // 1월 1일 = 0
    fun indexOf(date: LocalDate): Int = date.dayOfYear - 1

    fun dateAt(year: Int, index: Int): LocalDate = LocalDate.ofYearDay(year, index + 1)

    // 오늘 칸까지 채운 것으로 센다
    fun progress(today: LocalDate): YearProgress =
        YearProgress(year = today.year, elapsedDays = today.dayOfYear, totalDays = daysInYear(today.year))
}
