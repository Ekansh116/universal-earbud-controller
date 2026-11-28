package io.github.ekansh116.uec.mapping

import android.accessibilityservice.AccessibilityService
import io.github.ekansh116.uec.action.Direction
import io.github.ekansh116.uec.action.ScrollExecutionStrategy
import io.github.ekansh116.uec.action.SwipeConfig
import io.github.ekansh116.uec.action.UecAction

/**
 * Normalized earbud media triggers independent of raw Android [android.view.KeyEvent] fields.
 *
 * Notice that `KEYCODE_MEDIA_PLAY` and `KEYCODE_MEDIA_PAUSE` are intentionally grouped into
 * [PLAY_OR_PAUSE] because Android/earbud firmware commonly alternates PLAY/PAUSE based on
 * playback state rather than representing two distinct physical gestures.
 */
enum class NormalizedTrigger(val title: String, val subtitle: String) {
    NEXT("Next Track", "KEYCODE_MEDIA_NEXT"),
    PREVIOUS("Previous Track", "KEYCODE_MEDIA_PREVIOUS"),
    PLAY_PAUSE("Play / Pause Toggle", "KEYCODE_MEDIA_PLAY_PAUSE"),
    PLAY_OR_PAUSE("Play or Pause", "KEYCODE_MEDIA_PLAY / KEYCODE_MEDIA_PAUSE"),
}

/**
 * Actions assignable to normalized earbud triggers.
 */
enum class MappedActionType(val label: String) {
    NONE("Disabled"),
    SCROLL_DOWN("Scroll Down"),
    SCROLL_UP("Scroll Up"),
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right"),
    GLOBAL_BACK("Back"),
    ;

    fun toUecAction(swipeConfig: SwipeConfig = SwipeConfig()): UecAction? = when (this) {
        NONE -> null
        SCROLL_DOWN -> UecAction.Scroll(
            direction = Direction.DOWN,
            strategy = ScrollExecutionStrategy.SEMANTIC_THEN_GESTURE,
            swipeFallback = swipeConfig,
        )
        SCROLL_UP -> UecAction.Scroll(
            direction = Direction.UP,
            strategy = ScrollExecutionStrategy.SEMANTIC_THEN_GESTURE,
            swipeFallback = swipeConfig,
        )
        SWIPE_LEFT -> UecAction.Swipe(
            fingerDirection = Direction.LEFT,
            config = swipeConfig,
        )
        SWIPE_RIGHT -> UecAction.Swipe(
            fingerDirection = Direction.RIGHT,
            config = swipeConfig,
        )
        GLOBAL_BACK -> UecAction.GlobalNavigation(
            globalActionId = AccessibilityService.GLOBAL_ACTION_BACK,
            label = "Back",
        )
    }
}

data class MappingConfiguration(
    val isEnabled: Boolean = true,
    val mappings: Map<NormalizedTrigger, MappedActionType> = defaultMappings(),
) {
    fun actionFor(trigger: NormalizedTrigger): MappedActionType =
        mappings[trigger] ?: MappedActionType.NONE

    companion object {
        fun defaultMappings(): Map<NormalizedTrigger, MappedActionType> = mapOf(
            NormalizedTrigger.NEXT to MappedActionType.SCROLL_DOWN,
            NormalizedTrigger.PREVIOUS to MappedActionType.SCROLL_UP,
            NormalizedTrigger.PLAY_PAUSE to MappedActionType.NONE,
            NormalizedTrigger.PLAY_OR_PAUSE to MappedActionType.NONE,
        )
    }
}
