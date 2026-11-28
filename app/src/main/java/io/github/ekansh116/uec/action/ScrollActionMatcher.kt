package io.github.ekansh116.uec.action

/**
 * Priority rank for matching an accessibility scroll action to a requested [Direction].
 */
enum class ScrollActionSpecificity(val rank: Int) {
    GENERIC_FALLBACK(1),
    PAGE(2),
    EXACT_DIRECTIONAL(3),
}

data class ScrollActionMatch(
    val actionId: Int,
    val actionLabel: String,
    val specificity: ScrollActionSpecificity,
)

/**
 * Pure Kotlin selector that matches [Direction] against Android `AccessibilityNodeInfo`
 * action IDs while preventing horizontal containers from being scrolled vertically (and vice versa).
 */
object ScrollActionMatcher {

    // Exact Android SDK AccessibilityNodeInfo action IDs (safe in pure JVM tests).
    const val ID_SCROLL_FORWARD = 0x00001000
    const val ID_SCROLL_BACKWARD = 0x00002000
    const val ID_SCROLL_UP = 0x01020038
    const val ID_SCROLL_LEFT = 0x01020039
    const val ID_SCROLL_DOWN = 0x0102003a
    const val ID_SCROLL_RIGHT = 0x0102003b
    const val ID_PAGE_UP = 0x01020046
    const val ID_PAGE_DOWN = 0x01020047
    const val ID_PAGE_LEFT = 0x01020048
    const val ID_PAGE_RIGHT = 0x01020049

    fun match(
        actionIds: Set<Int>,
        direction: Direction,
        isSingleRowHorizontalCollection: Boolean = false,
        isSingleColumnVerticalCollection: Boolean = false,
        includePageActions: Boolean = true,
    ): ScrollActionMatch? {
        val hasVerticalAction =
            ID_SCROLL_UP in actionIds ||
                ID_SCROLL_DOWN in actionIds ||
                ID_PAGE_UP in actionIds ||
                ID_PAGE_DOWN in actionIds

        val hasHorizontalAction =
            ID_SCROLL_LEFT in actionIds ||
                ID_SCROLL_RIGHT in actionIds ||
                ID_PAGE_LEFT in actionIds ||
                ID_PAGE_RIGHT in actionIds

        return when (direction) {
            Direction.DOWN -> when {
                ID_SCROLL_DOWN in actionIds -> ScrollActionMatch(
                    ID_SCROLL_DOWN,
                    "ACTION_SCROLL_DOWN",
                    ScrollActionSpecificity.EXACT_DIRECTIONAL,
                )
                includePageActions && ID_PAGE_DOWN in actionIds -> ScrollActionMatch(
                    ID_PAGE_DOWN,
                    "ACTION_PAGE_DOWN",
                    ScrollActionSpecificity.PAGE,
                )
                ID_SCROLL_FORWARD in actionIds && !hasHorizontalAction && !isSingleRowHorizontalCollection ->
                    ScrollActionMatch(
                        ID_SCROLL_FORWARD,
                        "ACTION_SCROLL_FORWARD",
                        ScrollActionSpecificity.GENERIC_FALLBACK,
                    )
                else -> null
            }

            Direction.UP -> when {
                ID_SCROLL_UP in actionIds -> ScrollActionMatch(
                    ID_SCROLL_UP,
                    "ACTION_SCROLL_UP",
                    ScrollActionSpecificity.EXACT_DIRECTIONAL,
                )
                includePageActions && ID_PAGE_UP in actionIds -> ScrollActionMatch(
                    ID_PAGE_UP,
                    "ACTION_PAGE_UP",
                    ScrollActionSpecificity.PAGE,
                )
                ID_SCROLL_BACKWARD in actionIds && !hasHorizontalAction && !isSingleRowHorizontalCollection ->
                    ScrollActionMatch(
                        ID_SCROLL_BACKWARD,
                        "ACTION_SCROLL_BACKWARD",
                        ScrollActionSpecificity.GENERIC_FALLBACK,
                    )
                else -> null
            }

            Direction.RIGHT -> when {
                ID_SCROLL_RIGHT in actionIds -> ScrollActionMatch(
                    ID_SCROLL_RIGHT,
                    "ACTION_SCROLL_RIGHT",
                    ScrollActionSpecificity.EXACT_DIRECTIONAL,
                )
                includePageActions && ID_PAGE_RIGHT in actionIds -> ScrollActionMatch(
                    ID_PAGE_RIGHT,
                    "ACTION_PAGE_RIGHT",
                    ScrollActionSpecificity.PAGE,
                )
                ID_SCROLL_FORWARD in actionIds && !hasVerticalAction && !isSingleColumnVerticalCollection ->
                    ScrollActionMatch(
                        ID_SCROLL_FORWARD,
                        "ACTION_SCROLL_FORWARD",
                        ScrollActionSpecificity.GENERIC_FALLBACK,
                    )
                else -> null
            }

            Direction.LEFT -> when {
                ID_SCROLL_LEFT in actionIds -> ScrollActionMatch(
                    ID_SCROLL_LEFT,
                    "ACTION_SCROLL_LEFT",
                    ScrollActionSpecificity.EXACT_DIRECTIONAL,
                )
                includePageActions && ID_PAGE_LEFT in actionIds -> ScrollActionMatch(
                    ID_PAGE_LEFT,
                    "ACTION_PAGE_LEFT",
                    ScrollActionSpecificity.PAGE,
                )
                ID_SCROLL_BACKWARD in actionIds && !hasVerticalAction && !isSingleColumnVerticalCollection ->
                    ScrollActionMatch(
                        ID_SCROLL_BACKWARD,
                        "ACTION_SCROLL_BACKWARD",
                        ScrollActionSpecificity.GENERIC_FALLBACK,
                    )
                else -> null
            }
        }
    }

    fun isBetterCandidate(
        candidateSpecificity: ScrollActionSpecificity,
        candidateAreaPx: Long,
        currentBestSpecificity: ScrollActionSpecificity?,
        currentBestAreaPx: Long,
    ): Boolean {
        if (currentBestSpecificity == null) return candidateAreaPx > 0L
        if (candidateAreaPx <= 0L) return false
        return if (candidateSpecificity.rank != currentBestSpecificity.rank) {
            candidateSpecificity.rank > currentBestSpecificity.rank
        } else {
            candidateAreaPx > currentBestAreaPx
        }
    }
}
