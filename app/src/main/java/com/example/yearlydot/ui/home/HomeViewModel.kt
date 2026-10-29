package com.example.yearlydot.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yearlydot.YearDotsApp
import com.example.yearlydot.data.model.ThemeColors
import com.example.yearlydot.data.repository.DayRepository
import com.example.yearlydot.data.repository.ThemeRepository
import com.example.yearlydot.data.repository.specialBorderColors
import com.example.yearlydot.domain.YearGridCalculator
import com.example.yearlydot.domain.YearProgress
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class HomeUiState(
    val today: LocalDate,
    val progress: YearProgress,
    val colors: ThemeColors,
    val specialBorders: Map<LocalDate, Int>
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    dayRepository: DayRepository,
    themeRepository: ThemeRepository
) : ViewModel() {

    private val today = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<HomeUiState?> = today
        .flatMapLatest { date ->
            combine(
                themeRepository.themeColors,
                dayRepository.observeSpecialDaysInYear(date.year)
            ) { colors, specialDays ->
                HomeUiState(
                    today = date,
                    progress = YearGridCalculator.progress(date),
                    colors = colors,
                    specialBorders = specialBorderColors(specialDays, colors.specialBorder)
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // 자정이 지나거나 기기 날짜가 바뀐 뒤 화면으로 돌아오면 다시 계산한다
    fun refreshToday() {
        today.value = LocalDate.now()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as YearDotsApp).container
                HomeViewModel(container.dayRepository, container.themeRepository)
            }
        }
    }
}
