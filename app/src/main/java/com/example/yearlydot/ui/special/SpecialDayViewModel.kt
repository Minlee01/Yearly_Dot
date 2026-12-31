package com.example.yearlydot.ui.special

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yearlydot.YearDotsApp
import com.example.yearlydot.data.model.DEFAULT_SPECIAL_BORDER_COLOR
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.data.repository.DayRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** BottomSheet에서 편집 중인 특별한 날. id가 0이면 새로 추가한다. */
data class SpecialDayDraft(
    val id: Long = 0,
    val date: LocalDate,
    val title: String = "",
    val colorArgb: Int = DEFAULT_SPECIAL_BORDER_COLOR,
    val repeatYearly: Boolean = false
) {
    val isNew: Boolean get() = id == 0L
    val canSave: Boolean get() = title.isNotBlank()

    fun toSpecialDay() = SpecialDay(id, date, title.trim(), colorArgb, repeatYearly)
}

class SpecialDayViewModel(private val dayRepository: DayRepository) : ViewModel() {

    // 날짜순(FR-14). null은 아직 불러오는 중
    val specialDays: StateFlow<List<SpecialDay>?> = dayRepository.observeSpecialDays()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var draft by mutableStateOf<SpecialDayDraft?>(null)
        private set

    fun startAdd() {
        draft = SpecialDayDraft(date = LocalDate.now())
    }

    fun startEdit(day: SpecialDay) {
        draft = SpecialDayDraft(day.id, day.date, day.title, day.colorArgb ?: DEFAULT_SPECIAL_BORDER_COLOR, day.repeatYearly)
    }

    fun updateDraft(transform: (SpecialDayDraft) -> SpecialDayDraft) {
        draft = draft?.let(transform)
    }

    fun dismissEditor() {
        draft = null
    }

    fun saveDraft() {
        val current = draft?.takeIf { it.canSave } ?: return
        draft = null
        viewModelScope.launch {
            if (current.isNew) {
                dayRepository.addSpecialDay(current.toSpecialDay())
            } else {
                dayRepository.updateSpecialDay(current.toSpecialDay())
            }
        }
    }

    fun deleteDraft() {
        val current = draft?.takeUnless { it.isNew } ?: return
        draft = null
        viewModelScope.launch { dayRepository.deleteSpecialDay(current.toSpecialDay()) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as YearDotsApp).container
                SpecialDayViewModel(container.dayRepository)
            }
        }
    }
}
