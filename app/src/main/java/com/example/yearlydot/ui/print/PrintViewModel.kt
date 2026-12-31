package com.example.yearlydot.ui.print

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yearlydot.R
import com.example.yearlydot.YearDotsApp
import com.example.yearlydot.data.repository.DayRepository
import com.example.yearlydot.domain.DiaryPrintPlanner
import com.example.yearlydot.domain.PrintRange
import com.example.yearlydot.print.DiaryPageRenderer
import com.example.yearlydot.print.DiaryPrintAdapter
import com.example.yearlydot.print.DiaryPrintData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.temporal.WeekFields
import java.util.Locale

class PrintViewModel(private val dayRepository: DayRepository) : ViewModel() {

    // 달력 탭과 같은 주 시작 요일
    val firstDayOfWeek: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek

    var isPreparing by mutableStateOf(false)
        private set

    /** 범위의 기록을 읽어 시스템 인쇄 화면을 연다. [context]는 Activity여야 한다(PrintManager 제약). */
    fun print(context: Context, range: PrintRange, rangeLabel: String) {
        if (isPreparing) return
        isPreparing = true
        viewModelScope.launch {
            try {
                val data = DiaryPrintData(
                    range = range,
                    firstDayOfWeek = firstDayOfWeek,
                    memos = dayRepository.getMemos(range.start, range.end),
                    specialDays = dayRepository.observeSpecialDaysInRange(range.start, range.end).first()
                )
                val renderer = DiaryPageRenderer(
                    data = data,
                    monthTitle = { context.getString(R.string.calendar_title, it.year, it.monthValue) }
                )
                val jobName = context.getString(R.string.print_job_name, context.getString(R.string.app_name), rangeLabel)
                DiaryPrintAdapter.print(context, jobName, DiaryPrintPlanner.plan(range, firstDayOfWeek), renderer)
            } finally {
                isPreparing = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as YearDotsApp).container
                PrintViewModel(container.dayRepository)
            }
        }
    }
}
