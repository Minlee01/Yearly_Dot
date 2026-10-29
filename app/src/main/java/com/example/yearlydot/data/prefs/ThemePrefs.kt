package com.example.yearlydot.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.yearlydot.data.model.ThemeColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "theme")

class ThemePrefs(private val dataStore: DataStore<Preferences>) {

    val themeColors: Flow<ThemeColors> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it.toThemeColors() }
        .distinctUntilChanged()

    suspend fun update(transform: (ThemeColors) -> ThemeColors) {
        dataStore.edit { prefs -> prefs.write(transform(prefs.toThemeColors())) }
    }

    private fun Preferences.toThemeColors() = ThemeColors(
        filled = this[FILLED] ?: ThemeColors.Default.filled,
        empty = this[EMPTY] ?: ThemeColors.Default.empty,
        today = this[TODAY] ?: ThemeColors.Default.today,
        specialBorder = this[SPECIAL_BORDER] ?: ThemeColors.Default.specialBorder,
        presetId = when (val id = this[PRESET_ID]) {
            null -> ThemeColors.Default.presetId
            CUSTOM_PRESET -> null
            else -> id
        }
    )

    private fun MutablePreferences.write(colors: ThemeColors) {
        this[FILLED] = colors.filled
        this[EMPTY] = colors.empty
        this[TODAY] = colors.today
        this[SPECIAL_BORDER] = colors.specialBorder
        // 키를 지우면 "저장된 적 없음"(기본 프리셋)과 구분할 수 없어서 직접 선택은 빈 문자열로 저장한다
        this[PRESET_ID] = colors.presetId ?: CUSTOM_PRESET
    }

    private companion object {
        const val CUSTOM_PRESET = ""

        val FILLED = intPreferencesKey("filled")
        val EMPTY = intPreferencesKey("empty")
        val TODAY = intPreferencesKey("today")
        val SPECIAL_BORDER = intPreferencesKey("special_border")
        val PRESET_ID = stringPreferencesKey("preset_id")
    }
}
