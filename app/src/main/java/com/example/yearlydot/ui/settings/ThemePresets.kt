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
    preset("1", R.string.preset_1, filled = 0xFFD9AB9A, empty = 0xFFD9D0C7, today = 0xFFD98977),
    preset("sunset", R.string.preset_2, filled = 0xFFDDB4ED, empty = 0xFFB29CBA, today = 0xFF795687),
    preset("forest", R.string.preset_3, filled = 0xFFB2DFDB, empty = 0xFFE0E0E0, today = 0xFF00ACC1),
    preset("mono", R.string.preset_default, filled = 0xFF757575, empty = 0xFFE0E0E0, today = 0xFFBDBDBD)
)

private fun preset(id: String, @StringRes name: Int, filled: Long, empty: Long, today: Long) =
    ThemePreset(
        id = id,
        name = name,
        colors = ThemeColors(filled.toInt(), empty.toInt(), today.toInt(), presetId = id)
    )
