package io.github.ekansh116.uec.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionModelsTest {

    @Test
    fun `computeSwipeCoordinates produces screen-relative paths in safe bounds for all directions`() {
        val config = SwipeConfig(distanceFraction = 0.50f, durationMs = 250L)
        val width = 1080
        val height = 2400

        val up = config.computeSwipeCoordinates(width, height, Direction.UP)
        assertEquals(540f, up.startX, 0.5f)
        assertEquals(540f, up.endX, 0.5f)
        assertTrue(up.startY > up.endY)
        assertTrue(up.endY >= height * SwipeConfig.SAFE_MIN_FRACTION)
        assertTrue(up.startY <= height * SwipeConfig.SAFE_MAX_FRACTION)

        val down = config.computeSwipeCoordinates(width, height, Direction.DOWN)
        assertTrue(down.startY < down.endY)

        val left = config.computeSwipeCoordinates(width, height, Direction.LEFT)
        assertEquals(1200f, left.startY, 0.5f)
        assertEquals(1200f, left.endY, 0.5f)
        assertTrue(left.startX > left.endX)
        assertTrue(left.endX >= width * SwipeConfig.SAFE_MIN_FRACTION)

        val right = config.computeSwipeCoordinates(width, height, Direction.RIGHT)
        assertTrue(right.startX < right.endX)
    }

    @Test
    fun `computeSwipeCoordinates clamps extreme distance and anchor fractions safely`() {
        val extreme = SwipeConfig(
            distanceFraction = 2.5f,
            anchorXFraction = 0.0f,
            anchorYFraction = 1.0f,
        )
        val coords = extreme.computeSwipeCoordinates(1000, 2000, Direction.LEFT)
        assertTrue(coords.startX <= 1000f * SwipeConfig.SAFE_MAX_FRACTION)
        assertTrue(coords.endX >= 1000f * SwipeConfig.SAFE_MIN_FRACTION)
        assertEquals(2000f * SwipeConfig.SAFE_MAX_FRACTION, coords.startY, 0.5f)
    }

    @Test
    fun `scroll direction maps to opposite finger swipe direction`() {
        assertEquals(Direction.UP, Direction.DOWN.toSwipeDirectionForScroll())
        assertEquals(Direction.DOWN, Direction.UP.toSwipeDirectionForScroll())
        assertEquals(Direction.LEFT, Direction.RIGHT.toSwipeDirectionForScroll())
        assertEquals(Direction.RIGHT, Direction.LEFT.toSwipeDirectionForScroll())
    }
}
