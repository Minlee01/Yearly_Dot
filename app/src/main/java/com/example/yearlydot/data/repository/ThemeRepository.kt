package com.example.yearlydot.data.repository

import com.example.yearlydot.data.model.ThemeColors
import com.example.yearlydot.data.prefs.ThemePrefs
import com.example.yearlydot.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow

class ThemeRepository(
    private val themePrefs: ThemePrefs,
    private val widgetUpdater: WidgetUpdater
) {
    val themeColors: Flow<ThemeColors> = themePrefs.themeColors

    val recentThemes: Flow<List<ThemeColors>> = themePrefs.recentThemes

    suspend fun setThemeColors(colors: ThemeColors) = updateThemeColors { colors }

    suspend fun updateThemeColors(transform: (ThemeColors) -> ThemeColors) {
        themePrefs.update(transform)
        widgetUpdater.updateAll()
    }

    // 이력은 위젯에 보이지 않으므로 위젯 갱신을 요청하지 않는다
    suspend fun addRecentTheme(colors: ThemeColors) = themePrefs.addRecentTheme(colors)
}
