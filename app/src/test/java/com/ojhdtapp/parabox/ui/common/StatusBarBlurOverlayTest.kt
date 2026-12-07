package com.ojhdtapp.parabox.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusBarBlurOverlayTest {

    @Test
    fun smootherstepEndpointsAndMidpointAreExact() {
        assertEquals(0f, smootherstep(-0.2f), 1e-5f)
        assertEquals(0f, smootherstep(0f), 1e-5f)
        assertEquals(0.5f, smootherstep(0.5f), 1e-5f)
        assertEquals(1f, smootherstep(1f), 1e-5f)
        assertEquals(1f, smootherstep(1.2f), 1e-5f)
    }

    @Test
    fun statusBarEasingHoldsBeforeHoldFractionAndIsMonotonicAfter() {
        val hold = 0.15f
        assertEquals(0f, statusBarSmoothstepEasing(0f, hold), 1e-5f)
        assertEquals(0f, statusBarSmoothstepEasing(0.15f, hold), 1e-5f)
        assertEquals(1f, statusBarSmoothstepEasing(1f, hold), 1e-5f)

        var prev = 0f
        for (i in 0..20) {
            val v = statusBarSmoothstepEasing(i / 20f, hold)
            assertTrue("Expected monotonic non-decreasing at step $i", v >= prev)
            prev = v
        }
    }
}
