package com.cherry.focusgate.presentation.main

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PassRitualLifecycleTest {
    @Test
    fun exitDelayOutlivesTheLongestCardAnimation() {
        assertTrue(PASS_RITUAL_EXIT_MILLIS > 1_040L)
    }

    @Test
    fun calibratedWaitReservesTimeForServerLocks() {
        assertEquals(109, PASS_STANDARD_ARTIFICIAL_DELAY_SECONDS)
        assertEquals(120, PASS_STANDARD_ARTIFICIAL_DELAY_SECONDS + 11)
    }
}
