package io.github.ekansh116.uec.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollActionMatcherTest {

    @Test
    fun `vertical scroll rejects horizontal container exposing generic forward and backward`() {
        val horizontalPagerActions = setOf(
            ScrollActionMatcher.ID_SCROLL_FORWARD,
            ScrollActionMatcher.ID_SCROLL_BACKWARD,
            ScrollActionMatcher.ID_SCROLL_LEFT,
            ScrollActionMatcher.ID_SCROLL_RIGHT,
        )

        assertNull(ScrollActionMatcher.match(horizontalPagerActions, Direction.DOWN))
        assertNull(ScrollActionMatcher.match(horizontalPagerActions, Direction.UP))

        val rightMatch = ScrollActionMatcher.match(horizontalPagerActions, Direction.RIGHT)
        val leftMatch = ScrollActionMatcher.match(horizontalPagerActions, Direction.LEFT)
        assertNotNull(rightMatch)
        assertNotNull(leftMatch)
        assertEquals(ScrollActionMatcher.ID_SCROLL_RIGHT, rightMatch?.actionId)
        assertEquals(ScrollActionMatcher.ID_SCROLL_LEFT, leftMatch?.actionId)
    }

    @Test
    fun `vertical scroll rejects single-row horizontal collection even without left-right actions`() {
        val rowActions = setOf(
            ScrollActionMatcher.ID_SCROLL_FORWARD,
            ScrollActionMatcher.ID_SCROLL_BACKWARD,
        )

        assertNull(
            ScrollActionMatcher.match(
                actionIds = rowActions,
                direction = Direction.DOWN,
                isSingleRowHorizontalCollection = true,
            )
        )
        assertNull(
            ScrollActionMatcher.match(
                actionIds = rowActions,
                direction = Direction.UP,
                isSingleRowHorizontalCollection = true,
            )
        )
        assertNotNull(
            ScrollActionMatcher.match(
                actionIds = rowActions,
                direction = Direction.RIGHT,
                isSingleRowHorizontalCollection = true,
            )
        )
    }

    @Test
    fun `horizontal scroll rejects vertical container exposing generic forward and backward`() {
        val verticalListActions = setOf(
            ScrollActionMatcher.ID_SCROLL_FORWARD,
            ScrollActionMatcher.ID_SCROLL_BACKWARD,
            ScrollActionMatcher.ID_SCROLL_UP,
            ScrollActionMatcher.ID_SCROLL_DOWN,
        )

        assertNull(ScrollActionMatcher.match(verticalListActions, Direction.RIGHT))
        assertNull(ScrollActionMatcher.match(verticalListActions, Direction.LEFT))
        assertEquals(
            ScrollActionMatcher.ID_SCROLL_DOWN,
            ScrollActionMatcher.match(verticalListActions, Direction.DOWN)?.actionId,
        )
        assertEquals(
            ScrollActionMatcher.ID_SCROLL_UP,
            ScrollActionMatcher.match(verticalListActions, Direction.UP)?.actionId,
        )
    }

    @Test
    fun `horizontal scroll rejects single-column vertical collection even without up-down actions`() {
        val columnActions = setOf(
            ScrollActionMatcher.ID_SCROLL_FORWARD,
            ScrollActionMatcher.ID_SCROLL_BACKWARD,
        )

        assertNull(
            ScrollActionMatcher.match(
                actionIds = columnActions,
                direction = Direction.RIGHT,
                isSingleColumnVerticalCollection = true,
            )
        )
        assertNull(
            ScrollActionMatcher.match(
                actionIds = columnActions,
                direction = Direction.LEFT,
                isSingleColumnVerticalCollection = true,
            )
        )
        assertNotNull(
            ScrollActionMatcher.match(
                actionIds = columnActions,
                direction = Direction.DOWN,
                isSingleColumnVerticalCollection = true,
            )
        )
    }

    @Test
    fun `specificity outranks larger bounding-box area and falls back to area on ties`() {
        assertTrue(
            ScrollActionMatcher.isBetterCandidate(
                candidateSpecificity = ScrollActionSpecificity.EXACT_DIRECTIONAL,
                candidateAreaPx = 400_000L,
                currentBestSpecificity = ScrollActionSpecificity.GENERIC_FALLBACK,
                currentBestAreaPx = 2_400_000L,
            )
        )
        assertFalse(
            ScrollActionMatcher.isBetterCandidate(
                candidateSpecificity = ScrollActionSpecificity.GENERIC_FALLBACK,
                candidateAreaPx = 2_400_000L,
                currentBestSpecificity = ScrollActionSpecificity.EXACT_DIRECTIONAL,
                currentBestAreaPx = 400_000L,
            )
        )
        assertTrue(
            ScrollActionMatcher.isBetterCandidate(
                candidateSpecificity = ScrollActionSpecificity.EXACT_DIRECTIONAL,
                candidateAreaPx = 900_000L,
                currentBestSpecificity = ScrollActionSpecificity.EXACT_DIRECTIONAL,
                currentBestAreaPx = 400_000L,
            )
        )
    }

    @Test
    fun `dual-axis container resolves exact directional actions for all four directions`() {
        val canvasActions = setOf(
            ScrollActionMatcher.ID_SCROLL_UP,
            ScrollActionMatcher.ID_SCROLL_DOWN,
            ScrollActionMatcher.ID_SCROLL_LEFT,
            ScrollActionMatcher.ID_SCROLL_RIGHT,
        )

        assertEquals(ScrollActionMatcher.ID_SCROLL_DOWN, ScrollActionMatcher.match(canvasActions, Direction.DOWN)?.actionId)
        assertEquals(ScrollActionMatcher.ID_SCROLL_UP, ScrollActionMatcher.match(canvasActions, Direction.UP)?.actionId)
        assertEquals(ScrollActionMatcher.ID_SCROLL_LEFT, ScrollActionMatcher.match(canvasActions, Direction.LEFT)?.actionId)
        assertEquals(ScrollActionMatcher.ID_SCROLL_RIGHT, ScrollActionMatcher.match(canvasActions, Direction.RIGHT)?.actionId)
    }
}
