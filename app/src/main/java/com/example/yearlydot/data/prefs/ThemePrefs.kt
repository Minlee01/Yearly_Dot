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

    /** 최근에 적용한 직접 만든 색 조합. 최신순, 최대 [MAX_RECENT]개 */
    val recentThemes: Flow<List<ThemeColors>> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it.readRecentThemes() }
        .distinctUntilChanged()

    /** 같은 조합이 있으면 맨 앞으로 올리고, 오래된 조합은 [MAX_RECENT]개를 넘으면 버린다 */
    suspend fun addRecentTheme(colors: ThemeColors) {
        val entry = colors.copy(presetId = null)
        dataStore.edit { prefs ->
            val updated = (listOf(entry) + (prefs.readRecentThemes() - entry)).take(MAX_RECENT)
            prefs[RECENT_THEMES] = updated.joinToString(THEME_SEPARATOR) {
                listOf(it.filled, it.empty, it.today).joinToString(COLOR_SEPARATOR)
            }
        }
    }

    // "filled,empty,today;filled,empty,today;..." 형식. 깨진 항목은 건너뛴다.
    // 예전 형식(뒤에 특별한 날 테두리 색까지 4개)도 앞의 3색만 읽는다
    private fun Preferences.readRecentThemes(): List<ThemeColors> =
        this[RECENT_THEMES].orEmpty()
            .split(THEME_SEPARATOR)
            .mapNotNull { entry ->
                val c = entry.split(COLOR_SEPARATOR).mapNotNull(String::toIntOrNull)
                if (c.size == 3 || c.size == 4) ThemeColors(c[0], c[1], c[2], presetId = null) else null
            }
            .distinct()

    private fun Preferences.toThemeColors() = ThemeColors(
        filled = this[FILLED] ?: ThemeColors.Default.filled,
        empty = this[EMPTY] ?: ThemeColors.Default.empty,
        today = this[TODAY] ?: ThemeColors.Default.today,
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
        // 특별한 날 테두리 색은 더 이상 테마에 속하지 않는다. 예전 버전이 남긴 값은 지운다
        remove(LEGACY_SPECIAL_BORDER)
        // 키를 지우면 "저장된 적 없음"(기본 프리셋)과 구분할 수 없어서 직접 선택은 빈 문자열로 저장한다
        this[PRESET_ID] = colors.presetId ?: CUSTOM_PRESET
    }

    private companion object {
        const val CUSTOM_PRESET = ""
        const val MAX_RECENT = 5
        const val THEME_SEPARATOR = ";"
        const val COLOR_SEPARATOR = ","

        val FILLED = intPreferencesKey("filled")
        val EMPTY = intPreferencesKey("empty")
        val TODAY = intPreferencesKey("today")
        val LEGACY_SPECIAL_BORDER = intPreferencesKey("special_border")
        val PRESET_ID = stringPreferencesKey("preset_id")
        val RECENT_THEMES = stringPreferencesKey("recent_themes")
    }
}
