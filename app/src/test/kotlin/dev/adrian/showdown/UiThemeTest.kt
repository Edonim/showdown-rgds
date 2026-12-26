package dev.adrian.showdown

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiThemeTest {
    @After
    fun restoreTheme() {
        UiTheme.mode = UiThemeMode.BLACK_WHITE
    }

    private fun isGrey(color: Int) = (color shr 16 and 0xFF) == (color shr 8 and 0xFF) && (color shr 8 and 0xFF) == (color and 0xFF)

    @Test
    fun blueChromeBecomesNeutralGreyAndKeepsItsAlpha() {
        UiTheme.mode = UiThemeMode.BLACK_WHITE

        assertTrue(isGrey(UiTheme.map(0xFF071329.toInt())))
        assertTrue(isGrey(UiTheme.map(0xFF4AE7FF.toInt())))
        assertTrue(isGrey(UiTheme.map(0xFFFF49B0.toInt())))
        assertEquals(0x80, UiTheme.map(0x8097B1D1.toInt()) ushr 24)
        assertTrue((UiTheme.map(0xFF071329.toInt()) and 0xFF) < 16)
        assertTrue((UiTheme.map(0xFFEFF8FF.toInt()) and 0xFF) > 240)
    }

    @Test
    fun meaningfulColoursAreLeftAlone() {
        UiTheme.mode = UiThemeMode.BLACK_WHITE

        listOf(0xFFFF0000, 0xFF58C860, 0xFFF0C030, 0xFFE07020, 0xFF808080, 0xFFFFFFFF).forEach {
            assertEquals(it.toInt(), UiTheme.map(it.toInt()))
        }
    }

    @Test
    fun mappingIsIdempotentAndTheClassicThemeIsUntouched() {
        UiTheme.mode = UiThemeMode.BLACK_WHITE
        val once = UiTheme.map(0xFF3EE5FF.toInt())
        assertEquals(once, UiTheme.map(once))

        UiTheme.mode = UiThemeMode.CLASSIC
        assertEquals(0xFF3EE5FF.toInt(), UiTheme.map(0xFF3EE5FF.toInt()))
    }

    @Test
    fun savedThemeNamesFallBackToBlackAndWhite() {
        assertEquals(UiThemeMode.CLASSIC, UiTheme.fromName("CLASSIC"))
        assertEquals(UiThemeMode.BLACK_WHITE, UiTheme.fromName(null))
        assertEquals(UiThemeMode.BLACK_WHITE, UiTheme.fromName("nonsense"))
    }
}