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

    suspend fun setThemeColors(colors: ThemeColors) = updateThemeColors { colors }

    suspend fun updateThemeColors(transform: (ThemeColors) -> ThemeColors) {
        themePrefs.update(transform)
        widgetUpdater.updateAll()
    }
}
