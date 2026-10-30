package com.example.yearlydot.ui.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yearlydot.YearDotsApp
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.data.repository.DayRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class DayDetailViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val dayRepository: DayRepository,
    private val saveScope: CoroutineScope
) : ViewModel() {

    val date: LocalDate = LocalDate.parse(checkNotNull(savedStateHandle.get<String>(ARG_DATE)))

    // 미래 날짜는 달력에서 진입한 경우에만 편집할 수 있다(FR-19)
    val canEdit: Boolean = !date.isAfter(LocalDate.now()) || savedStateHandle.get<Boolean>(ARG_ALLOW_FUTURE) == true

    val specialDays: StateFlow<List<SpecialDay>> = dayRepository.observeSpecialDaysInRange(date, date)
        .map { it[date].orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var memo by mutableStateOf("")
        private set

    // 불러오기 전에 저장하면 빈 메모로 기존 메모를 지워 버리므로 막는다
    var isLoaded by mutableStateOf(false)
        private set

    private var savedMemo = ""

    init {
        viewModelScope.launch {
            savedMemo = dayRepository.observeEntry(date).first()?.memo.orEmpty()
            // 프로세스가 종료됐다 복원되면 저장하지 않은 입력을 이어서 보여 준다
            memo = savedStateHandle.get<String>(KEY_DRAFT) ?: savedMemo
            isLoaded = true
        }
    }

    fun onMemoChange(value: String) {
        if (!canEdit || !isLoaded) return
        memo = value
        savedStateHandle[KEY_DRAFT] = value
    }

    // 자동 저장하지 않고 "저장" 버튼에서만 저장한다. 빈 메모는 Repository에서 행 삭제로 처리된다.
    // 화면이 바로 닫혀도 저장이 끝나도록 앱 범위 스코프에서 실행한다.
    fun save() {
        if (!canEdit || !isLoaded || memo == savedMemo) return
        val toSave = memo
        savedMemo = toSave
        saveScope.launch { dayRepository.saveMemo(date, toSave) }
    }

    companion object {
        const val ARG_DATE = "date"
        const val ARG_ALLOW_FUTURE = "allowFuture"
        private const val KEY_DRAFT = "draft"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as YearDotsApp).container
                DayDetailViewModel(createSavedStateHandle(), container.dayRepository, container.applicationScope)
            }
        }
    }
}
