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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 설정할 수 있는 칸 색 4가지(FR-09) */
enum class ColorSlot(@param:StringRes val label: Int) {
    Filled(R.string.color_filled),
    Empty(R.string.color_empty),
    Today(R.string.color_today);

    fun get(colors: ThemeColors): Int = when (this) {
        Filled -> colors.filled
        Empty -> colors.empty
        Today -> colors.today
    }

    fun set(colors: ThemeColors, color: Int): ThemeColors = when (this) {
        Filled -> colors.copy(filled = color)
        Empty -> colors.copy(empty = color)
        Today -> colors.copy(today = color)
    }
}

/**
 * @param colors 화면에 보여 줄 색. 편집 중이면 draft, 아니면 저장된 테마
 * @param hasChanges 저장된 테마와 다른 draft가 있으면 true(적용/취소 버튼 표시)
 */
data class SettingsUiState(
    val colors: ThemeColors,
    val hasChanges: Boolean,
    val recentThemes: List<ThemeColors>
)

class SettingsViewModel(private val themeRepository: ThemeRepository) : ViewModel() {

    private val saved: StateFlow<ThemeColors?> = themeRepository.themeColors
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // 적용 전까지 색 변경은 여기에만 쌓인다. null이면 편집 중이 아님
    private val draft = MutableStateFlow<ThemeColors?>(null)

    val uiState: StateFlow<SettingsUiState?> = combine(
        saved.filterNotNull(),
        draft,
        themeRepository.recentThemes
    ) { saved, draft, recent ->
        SettingsUiState(
            colors = draft ?: saved,
            hasChanges = draft != null && draft != saved,
            recentThemes = recent
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectPreset(preset: ThemePreset) {
        draft.value = preset.colors
    }

    fun selectRecent(colors: ThemeColors) {
        draft.value = colors.copy(presetId = null)
    }

    // 색을 하나라도 직접 바꾸면 프리셋 선택은 해제된다
    fun setColor(slot: ColorSlot, color: Int) {
        draft.update { current ->
            val base = current ?: saved.value ?: return
            slot.set(base, color).copy(presetId = null)
        }
    }

    fun cancel() {
        draft.value = null
    }

    // 저장하면 Repository가 위젯 갱신까지 요청한다(FR-11). 직접 만든 조합만 최근 조합에 남긴다
    fun apply() {
        val colors = draft.value ?: return
        viewModelScope.launch {
            themeRepository.setThemeColors(colors)
            if (colors.presetId == null && ThemePresets.none { it.colors.copy(presetId = null) == colors }) {
                themeRepository.addRecentTheme(colors)
            }
            // 저장하는 사이 사용자가 또 바꿨다면 그 draft는 남겨 둔다
            draft.compareAndSet(colors, null)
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
