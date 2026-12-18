package dev.adrian.showdown

data class ControllerDisplayCandidate(
    val displayId: Int,
    val widthPixels: Int,
    val heightPixels: Int,
    val supportsPresentation: Boolean
)

/**
 * Picks the display that hosts the touch/controller deck. The battle scene lives in the activity,
 * so the deck goes on any other display. The AYN Thor lower panel is still preferred when present;
 * other dual-screen handhelds (for example the Anbernic RG DS, 2 x 640 x 480) are accepted by role.
 */
object ControllerDisplayPolicy {
    fun choose(hostDisplayId: Int, displays: List<ControllerDisplayCandidate>): ControllerDisplayCandidate? {
        val others = displays.filter { it.displayId != hostDisplayId }
        return others.firstOrNull { ThorDisplayProfile.isThorLowerDisplay(it.widthPixels, it.heightPixels) }
            ?: others.firstOrNull { it.supportsPresentation }
            ?: others.firstOrNull()
    }

    /** Android only allows Presentation windows on displays flagged for presentations. */
    fun canUsePresentation(display: ControllerDisplayCandidate): Boolean =
        display.supportsPresentation || ThorDisplayProfile.isThorLowerDisplay(display.widthPixels, display.heightPixels)
}
