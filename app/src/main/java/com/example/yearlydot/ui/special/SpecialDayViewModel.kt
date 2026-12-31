package com.example.yearlydot.ui.special

import androidx.annotation.StringRes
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
import com.example.yearlydot.data.calendar.DeviceCalendarInfo
import com.example.yearlydot.data.model.DEFAULT_SPECIAL_BORDER_COLOR
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.data.repository.CalendarRepository
import com.example.yearlydot.data.repository.DayRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * BottomSheet에서 편집 중인 특별한 날. id가 0이면 새로 추가한다.
 * @param addToCalendar 저장할 때 휴대폰 캘린더에도 넣을지(기본은 끔, 사용자가 고른다)
 * @param linked 이미 휴대폰 캘린더 일정과 연결돼 있는지(편집 시작 시점 기준)
 * @param calendarId 새로 연결할 때 넣을 캘린더
 */
data class SpecialDayDraft(
    val id: Long = 0,
    val date: LocalDate,
    val title: String = "",
    val colorArgb: Int = DEFAULT_SPECIAL_BORDER_COLOR,
    val repeatYearly: Boolean = false,
    val addToCalendar: Boolean = false,
    val linked: Boolean = false,
    val calendarId: Long? = null
) {
    val isNew: Boolean get() = id == 0L
    val canSave: Boolean get() = title.isNotBlank() && (!addToCalendar || linked || calendarId != null)

    fun toSpecialDay() = SpecialDay(id, date, title.trim(), colorArgb, repeatYearly)
}

class SpecialDayViewModel(
    private val dayRepository: DayRepository,
    private val calendarRepository: CalendarRepository
) : ViewModel() {

    // 날짜순(FR-14). null은 아직 불러오는 중
    val specialDays: StateFlow<List<SpecialDay>?> = dayRepository.observeSpecialDays()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var draft by mutableStateOf<SpecialDayDraft?>(null)
        private set

    /** 일정을 넣을 수 있는 휴대폰 캘린더. null은 아직 불러오지 않음 */
    var calendars by mutableStateOf<List<DeviceCalendarInfo>?>(null)
        private set

    // 저장 후 시트가 닫힌 뒤 보여 줄 짧은 안내
    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages: Flow<Int> = _messages.receiveAsFlow()

    fun startAdd() {
        draft = SpecialDayDraft(date = LocalDate.now())
    }

    fun startEdit(day: SpecialDay) {
        val linked = day.calendarEventId != null
        draft = SpecialDayDraft(
            day.id, day.date, day.title, day.colorArgb ?: DEFAULT_SPECIAL_BORDER_COLOR, day.repeatYearly,
            addToCalendar = linked,
            linked = linked
        )
    }

    fun updateDraft(transform: (SpecialDayDraft) -> SpecialDayDraft) {
        draft = draft?.let(transform)
    }

    fun canWriteCalendar(): Boolean = calendarRepository.canWrite()

    /** "휴대폰 캘린더에도 추가"를 켠다. 권한은 화면에서 먼저 받는다 */
    fun enableCalendar() {
        updateDraft { it.copy(addToCalendar = true) }
        viewModelScope.launch {
            val list = calendarRepository.writableCalendars()
            calendars = list
            val last = calendarRepository.lastExportCalendarId()
            // 지난번에 쓴 캘린더를 먼저 골라 둔다
            updateDraft { d ->
                if (d.calendarId != null) d
                else d.copy(calendarId = list.firstOrNull { it.id == last }?.id ?: list.firstOrNull()?.id)
            }
        }
    }

    fun disableCalendar() = updateDraft { it.copy(addToCalendar = false) }

    fun dismissEditor() {
        draft = null
    }

    fun saveDraft() {
        val current = draft?.takeIf { it.canSave } ?: return
        draft = null
        viewModelScope.launch {
            // 이미 연결된 일정은 updateSpecialDay가 내용을 함께 고친다
            val id = if (current.isNew) {
                dayRepository.addSpecialDay(current.toSpecialDay())
            } else {
                dayRepository.updateSpecialDay(current.toSpecialDay())
                current.id
            }
            when {
                current.addToCalendar && !current.linked -> {
                    val ok = current.calendarId?.let { calendarRepository.linkSpecialDay(id, it) } == true
                    message(if (ok) R.string.special_calendar_added else R.string.special_calendar_failed)
                }
                !current.addToCalendar && current.linked -> {
                    calendarRepository.unlinkSpecialDay(id)
                    message(R.string.special_calendar_removed)
                }
            }
        }
    }

    fun deleteDraft() {
        val current = draft?.takeUnless { it.isNew } ?: return
        draft = null
        viewModelScope.launch { dayRepository.deleteSpecialDay(current.toSpecialDay()) }
    }

    private fun message(@StringRes id: Int) {
        _messages.trySend(id)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as YearDotsApp).container
                SpecialDayViewModel(container.dayRepository, container.calendarRepository)
            }
        }
    }
}
