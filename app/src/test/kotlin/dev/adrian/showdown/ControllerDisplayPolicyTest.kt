package dev.adrian.showdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ControllerDisplayPolicyTest {
    private fun display(id: Int, width: Int, height: Int, presentation: Boolean) =
        ControllerDisplayCandidate(id, width, height, presentation)

    @Test
    fun keepsTheThorLowerPanelAsTheControllerDisplay() {
        val chosen = ControllerDisplayPolicy.choose(
            hostDisplayId = 0,
            displays = listOf(display(0, 1920, 1080, false), display(4, 1240, 1080, true))
        )
        assertEquals(4, chosen?.displayId)
    }

    @Test
    fun usesTheOtherScreenOfAnEqualSizedDualScreenHandheld() {
        val chosen = ControllerDisplayPolicy.choose(
            hostDisplayId = 1,
            displays = listOf(display(0, 640, 480, false), display(1, 640, 480, true))
        )
        assertEquals(0, chosen?.displayId)
        assertFalse(ControllerDisplayPolicy.canUsePresentation(chosen!!))
    }

    @Test
    fun usesAPresentationDisplayWhenTheHostIsOnTheDefaultScreen() {
        val chosen = ControllerDisplayPolicy.choose(
            hostDisplayId = 0,
            displays = listOf(display(0, 640, 480, false), display(1, 640, 480, true))
        )
        assertEquals(1, chosen?.displayId)
        assertTrue(ControllerDisplayPolicy.canUsePresentation(chosen!!))
    }

    @Test
    fun returnsNothingOnASingleScreenDevice() {
        assertNull(ControllerDisplayPolicy.choose(0, listOf(display(0, 1080, 2400, false))))
    }

    @Test
    fun compactPanelsGetASmallTextFloorSoTheDeckFitsSixHundredFortyByFourEighty() {
        assertTrue(ThorDisplayProfile.isCompactDisplay(640, 480))
        assertFalse(ThorDisplayProfile.isCompactDisplay(1240, 1080))
        assertEquals(ThorDisplayProfile.COMPACT_MINIMUM_TEXT_PIXELS, ThorDisplayProfile.minimumReadablePixels(640, 480, 2f), 0.001f)
    }
}
