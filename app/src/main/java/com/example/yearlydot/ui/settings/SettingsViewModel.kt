package com.example.yearlydot.ui.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yearlydot.R
import com.example.yearlydot.YearDotsApp
import com.example.yearlydot.data.model.ThemeColors
import com.example.yearlydot.data.repository.ThemeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 설정할 수 있는 칸 색 4가지(FR-09) */
enum class ColorSlot(@param:StringRes val label: Int) {
    Filled(R.string.color_filled),
    Empty(R.string.color_empty),
    Today(R.string.color_today),
    SpecialBorder(R.string.color_special);

    fun get(colors: ThemeColors): Int = when (this) {
        Filled -> colors.filled
        Empty -> colors.empty
        Today -> colors.today
        SpecialBorder -> colors.specialBorder
    }

    fun set(colors: ThemeColors, color: Int): ThemeColors = when (this) {
        Filled -> colors.copy(filled = color)
        Empty -> colors.copy(empty = color)
        Today -> colors.copy(today = color)
        SpecialBorder -> colors.copy(specialBorder = color)
    }
}

class SettingsViewModel(private val themeRepository: ThemeRepository) : ViewModel() {

    val themeColors: StateFlow<ThemeColors?> = themeRepository.themeColors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // 저장하면 Repository가 위젯 갱신까지 요청한다(FR-11)
    fun applyPreset(preset: ThemePreset) {
        viewModelScope.launch { themeRepository.setThemeColors(preset.colors) }
    }

    // 색을 하나라도 직접 바꾸면 프리셋 선택은 해제된다
    fun setColor(slot: ColorSlot, color: Int) {
        viewModelScope.launch {
            themeRepository.updateThemeColors { slot.set(it, color).copy(presetId = null) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as YearDotsApp).container
                SettingsViewModel(container.themeRepository)
            }
        }
    }
}
