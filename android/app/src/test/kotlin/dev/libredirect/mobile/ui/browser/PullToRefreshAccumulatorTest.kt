package dev.libredirect.mobile.ui.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PullToRefreshAccumulatorTest {
    private val pull = PullToRefreshAccumulator(thresholdPx = 100f, touchSlopPx = 8f)

    @Test
    fun `pull ignores jitter and refreshes only once on release`() {
        pull.start(20f, 50f)
        pull.move(15f, 54f)
        assertEquals(0f, pull.progress, 0.001f)
        pull.move(24f, 108f)
        assertEquals(0.5f, pull.progress, 0.001f)
        pull.move(24f, 158f)
        assertEquals(1f, pull.progress, 0.001f)
        assertTrue(pull.release())
        assertEquals(0f, pull.progress, 0.001f)
        assertFalse(pull.release())
    }

    @Test
    fun `pulling back below threshold disarms a full pull`() {
        pull.start(0f, 0f)
        pull.move(0f, 300f)
        assertEquals(1f, pull.progress, 0.001f)
        pull.move(0f, 107f)
        assertFalse(pull.release())
    }

    @Test
    fun `horizontal and upward swipes cannot turn into pulls`() {
        pull.start(0f, 0f)
        pull.move(-60f, 40f)
        pull.move(0f, 200f)
        assertFalse(pull.release())
        pull.start(0f, 0f)
        pull.move(0f, -20f)
        pull.move(0f, 200f)
        assertFalse(pull.release())
    }

    @Test
    fun `cancelled or unstarted gestures stay inactive until a fresh touch`() {
        pull.move(0f, 200f)
        assertFalse(pull.release())
        pull.start(0f, 0f)
        pull.move(0f, 200f)
        pull.cancel()
        assertEquals(0f, pull.progress, 0.001f)
        pull.move(0f, 300f)
        assertFalse(pull.release())
        pull.start(0f, 0f)
        pull.move(10f, 120f)
        assertTrue(pull.release())
    }
}
