package com.example.yearlydot.ui.settings

import androidx.annotation.StringRes
import com.example.yearlydot.R
import com.example.yearlydot.data.model.ThemeColors

data class ThemePreset(
    val id: String,
    @param:StringRes val name: Int,
    val colors: ThemeColors
)

val ThemePresets: List<ThemePreset> = listOf(
    ThemePreset(ThemeColors.Default.presetId!!, R.string.preset_default, ThemeColors.Default),
    preset("ocean", R.string.preset_ocean, filled = 0xFF1E88E5, empty = 0xFFBBDEFB, today = 0xFFFDD835, special = 0xFFF4511E),
    preset("sunset", R.string.preset_sunset, filled = 0xFFF4511E, empty = 0xFFFFCDD2, today = 0xFF8E24AA, special = 0xFF3949AB),
    preset("forest", R.string.preset_forest, filled = 0xFF00897B, empty = 0xFFC8E6C9, today = 0xFFFFB300, special = 0xFF5E35B1),
    preset("mono", R.string.preset_mono, filled = 0xFF424242, empty = 0xFFE0E0E0, today = 0xFFE53935, special = 0xFFFFB300)
)

private fun preset(id: String, @StringRes name: Int, filled: Long, empty: Long, today: Long, special: Long) =
    ThemePreset(
        id = id,
        name = name,
        colors = ThemeColors(filled.toInt(), empty.toInt(), today.toInt(), special.toInt(), presetId = id)
    )
