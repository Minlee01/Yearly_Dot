package com.example.yearlydot.data.model

data class ThemeColors(
    val filled: Int,
    val empty: Int,
    val today: Int,
    val specialBorder: Int,
    val presetId: String? = null
) {
    companion object {
        val Default = ThemeColors(
            filled = 0xFF2E7D32.toInt(),
            empty = 0xFFE0E0E0.toInt(),
            today = 0xFFFF7043.toInt(),
            specialBorder = 0xFFFFB300.toInt(),
            presetId = "default"
        )
    }
}
