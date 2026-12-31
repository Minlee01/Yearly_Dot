package com.example.yearlydot.ui.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/** 저장 버튼 없이 자동 저장한다. 화면에는 저장 상태만 작게 보여 준다. */
enum class SaveStatus { Idle, Pending, Saved }

@OptIn(FlowPreview::class)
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

    var saveStatus by mutableStateOf(SaveStatus.Idle)
        private set

    // saveMutex 안에서만 읽고 쓴다
    private var savedMemo = ""
    private val saveMutex = Mutex()

    init {
        viewModelScope.launch {
            savedMemo = dayRepository.observeEntry(date).first()?.memo.orEmpty()
            // 프로세스가 종료됐다 복원되면 저장하지 않은 입력을 이어서 보여 준다
            memo = savedStateHandle.get<String>(KEY_DRAFT) ?: savedMemo
            isLoaded = true
            // 입력이 잠시 멈추면 저장한다. 화면을 벗어날 때는 flush()가 바로 저장한다
            snapshotFlow { memo }
                .drop(1)
                .debounce(AUTOSAVE_DELAY_MS)
                .collect { save() }
        }
    }

    fun onMemoChange(value: String) {
        if (!canEdit || !isLoaded) return
        memo = value
        savedStateHandle[KEY_DRAFT] = value
        saveStatus = SaveStatus.Pending
    }

    fun clearMemo() = onMemoChange("")

    /** 뒤로가기·화면 이탈(ON_STOP) 시 호출. 입력 중이던 내용까지 바로 저장한다. */
    fun flush() = save()

    // 화면이 바로 닫혀도 저장이 끝나도록 앱 범위 스코프에서 실행한다.
    // 항상 최신 memo를 Mutex 안에서 쓰므로 여러 번 불려도 오래된 내용이 나중에 덮어쓰지 않는다.
    // 빈 메모는 Repository에서 행 삭제로 처리된다.
    private fun save() {
        if (!canEdit || !isLoaded) return
        saveScope.launch {
            saveMutex.withLock {
                val latest = memo
                if (latest != savedMemo) {
                    dayRepository.saveMemo(date, latest)
                    savedMemo = latest
                }
                if (memo == latest) saveStatus = SaveStatus.Saved
            }
        }
    }

    // 백스택에서 빠질 때의 마지막 안전망
    override fun onCleared() {
        save()
    }

    companion object {
        const val ARG_DATE = "date"
        const val ARG_ALLOW_FUTURE = "allowFuture"
        private const val KEY_DRAFT = "draft"
        private const val AUTOSAVE_DELAY_MS = 800L

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as YearDotsApp).container
                DayDetailViewModel(createSavedStateHandle(), container.dayRepository, container.applicationScope)
            }
        }
    }
}
