package com.example.yearlydot.ui.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorContrastTest {

    private val white = Color.White
    private val black = Color.Black

    @Test
    fun defaultSpecialGrey_isTooFaintOnWhite_andGetsDarkened() {
        val grey = Color(0xFFC2C2C2)
        assertTrue(contrastRatio(grey, white) < 3f)
        assertTrue(contrastRatio(grey.readableOn(white, black), white) >= 3f)
    }

    @Test
    fun alreadyReadableColor_isUnchanged() {
        val blue = Color(0xFF1E88E5)
        assertEquals(blue, blue.readableOn(white, black))
    }

    @Test
    fun darkMode_darkColorGetsLightened() {
        val surface = Color(0xFF141218)
        val navy = Color(0xFF1A237E)
        assertTrue(contrastRatio(navy.readableOn(surface, white), surface) >= 3f)
    }
}
