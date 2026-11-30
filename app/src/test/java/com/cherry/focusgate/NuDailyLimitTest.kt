package com.cherry.focusgate

import org.junit.Assert.assertEquals
import org.junit.Test

class NuDailyLimitTest {
    @Test fun `only three openings fit in one day`() {
        for (used in 0..3) {
            assertEquals(3 - used, nuRemainingOpenings(100, used, 100))
        }
        assertEquals(0, nuRemainingOpenings(100, 4, 100))
    }

    @Test fun `next local date restores quota even across month or year boundary`() {
        assertEquals(3, nuRemainingOpenings(100, 3, 101))
        assertEquals(3, nuRemainingOpenings(Long.MIN_VALUE, 0, 100))
    }

    @Test fun `clock rollback does not restore quota`() {
        assertEquals(0, nuRemainingOpenings(100, 3, 99))
        assertEquals(1, nuRemainingOpenings(100, 2, 99))
    }
}
