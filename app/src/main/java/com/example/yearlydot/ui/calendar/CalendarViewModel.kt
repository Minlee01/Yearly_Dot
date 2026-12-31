package com.example.yearlydot.ui.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yearlydot.YearDotsApp
import com.example.yearlydot.data.calendar.DeviceCalendarInfo
import com.example.yearlydot.data.calendar.DeviceEvent
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.data.model.ThemeColors
import com.example.yearlydot.data.repository.CalendarRepository
import com.example.yearlydot.data.repository.DayRepository
import com.example.yearlydot.data.repository.ExportResult
import com.example.yearlydot.data.repository.ThemeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

data class CalendarUiState(
    val month: YearMonth,
    val today: LocalDate,
    val firstDayOfWeek: DayOfWeek,
    val days: List<LocalDate>,
    val memos: Map<LocalDate, String>,
    val specialDays: Map<LocalDate, List<SpecialDay>>,
    val deviceEvents: Map<LocalDate, List<DeviceEvent>>,
    val colors: ThemeColors,
    val showDeviceEvents: Boolean
)

/** 달력에서 고른 날의 일정·기록. 기록 편집은 상세 화면에서만 한다. */
data class SelectedDayState(
    val date: LocalDate,
    val memo: String,
    val specialDays: List<SpecialDay>,
    val events: List<DeviceEvent> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val savedStateHandle: SavedStateHandle,
    dayRepository: DayRepository,
    themeRepository: ThemeRepository,
    private val calendarRepository: CalendarRepository
) : ViewModel() {

    private val firstDayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    private val today = MutableStateFlow(LocalDate.now())

    // 화면에 돌아올 때마다 올려서 휴대폰 일정을 다시 읽는다(권한이 바뀌었을 수 있음)
    private val refresh = MutableStateFlow(0)

    // 프로세스가 종료됐다 복원돼도 보던 달을 유지한다
    private val month: StateFlow<YearMonth> = savedStateHandle
        .getStateFlow(KEY_MONTH, YearMonth.now().toString())
        .map(YearMonth::parse)
        .stateIn(viewModelScope, SharingStarted.Eagerly, YearMonth.now())

    // 처음에는 오늘을 고른 상태로 시작한다
    private val selectedDate: StateFlow<LocalDate> = savedStateHandle
        .getStateFlow(KEY_SELECTED, LocalDate.now().toString())
        .map(LocalDate::parse)
        .stateIn(viewModelScope, SharingStarted.Eagerly, LocalDate.now())

    val selectedDay: StateFlow<SelectedDayState?> = selectedDate
        .flatMapLatest { date ->
            combine(
                dayRepository.observeEntry(date),
                dayRepository.observeSpecialDaysInRange(date, date),
                calendarRepository.observeDeviceEvents(date, date, refresh)
            ) { entry, specialDays, events ->
                val visibleEvents = events.withoutSpecialDayDuplicates(specialDays)
                SelectedDayState(date, entry?.memo.orEmpty(), specialDays[date].orEmpty(), visibleEvents[date].orEmpty())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val uiState: StateFlow<CalendarUiState?> = combine(month, today, ::Pair)
        .flatMapLatest { (month, today) ->
            val days = calendarDays(month, firstDayOfWeek)
            combine(
                dayRepository.observeMemos(days.first(), days.last()),
                dayRepository.observeSpecialDaysInRange(days.first(), days.last()),
                calendarRepository.observeDeviceEvents(days.first(), days.last(), refresh),
                themeRepository.themeColors,
                calendarRepository.showDeviceEvents
            ) { memos, specialDays, events, colors, showEvents ->
                CalendarUiState(
                    month = month,
                    today = today,
                    firstDayOfWeek = firstDayOfWeek,
                    days = days,
                    memos = memos,
                    specialDays = specialDays,
                    // 앱 특별한 날과 이름이 같은 휴대폰 일정은 숨긴다
                    deviceEvents = events.withoutSpecialDayDuplicates(specialDays),
                    colors = colors,
                    showDeviceEvents = showEvents && calendarRepository.canRead()
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun showPreviousMonth() = moveMonth(-1)

    fun showNextMonth() = moveMonth(1)

    fun showToday() {
        val now = LocalDate.now()
        savedStateHandle[KEY_MONTH] = YearMonth.from(now).toString()
        selectDate(now)
    }

    fun selectDate(date: LocalDate) {
        savedStateHandle[KEY_SELECTED] = date.toString()
    }

    fun refreshToday() {
        today.value = LocalDate.now()
        refresh.value++
    }

    // ── 휴대폰 캘린더 ─────────────────────────────────────────

    fun setShowDeviceEvents(show: Boolean) {
        viewModelScope.launch { calendarRepository.setShowDeviceEvents(show) }
        refresh.value++
    }

    suspend fun writableCalendars(): List<DeviceCalendarInfo> = calendarRepository.writableCalendars()

    suspend fun lastExportCalendarId(): Long? = calendarRepository.lastExportCalendarId()

    suspend fun export(calendarId: Long, includeSpecialDays: Boolean, includeMemos: Boolean): ExportResult =
        calendarRepository.export(calendarId, includeSpecialDays, includeMemos)

    private fun moveMonth(offset: Long) {
        savedStateHandle[KEY_MONTH] = month.value.plusMonths(offset).toString()
    }

    companion object {
        private const val KEY_MONTH = "month"
        private const val KEY_SELECTED = "selected"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as YearDotsApp).container
                CalendarViewModel(
                    createSavedStateHandle(),
                    container.dayRepository,
                    container.themeRepository,
                    container.calendarRepository
                )
            }
        }
    }
}

/** [month]를 덮는 6주×7일(42칸). 앞뒤는 이전·다음 달 날짜로 채운다. */
internal fun calendarDays(month: YearMonth, firstDayOfWeek: DayOfWeek): List<LocalDate> {
    val start = month.atDay(1).with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    return List(CALENDAR_CELLS) { start.plusDays(it.toLong()) }
}

internal const val CALENDAR_CELLS = 6 * 7
