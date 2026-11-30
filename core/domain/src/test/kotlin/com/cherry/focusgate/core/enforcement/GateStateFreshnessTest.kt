package com.cherry.focusgate.core.enforcement

import org.junit.Assert.assertEquals
import org.junit.Test

class GateStateFreshnessTest {
    @Test
    fun `missing timestamp is missing`() {
        assertEquals(
            GateStateFreshness.MISSING,
            GateStateFreshness.fromTimestamps(
                updatedAtMillis = 0L,
                nowMillis = 50_000L,
                maxAgeMillis = 12_000L
            )
        )
    }

    @Test
    fun `state remains fresh through the exact age boundary`() {
        assertEquals(
            GateStateFreshness.FRESH,
            GateStateFreshness.fromTimestamps(
                updatedAtMillis = 10_000L,
                nowMillis = 22_000L,
                maxAgeMillis = 12_000L
            )
        )
    }

    @Test
    fun `state becomes stale immediately after the boundary`() {
        assertEquals(
            GateStateFreshness.STALE,
            GateStateFreshness.fromTimestamps(
                updatedAtMillis = 10_000L,
                nowMillis = 22_001L,
                maxAgeMillis = 12_000L
            )
        )
    }

    @Test
    fun `clock rollback fails closed as stale`() {
        assertEquals(
            GateStateFreshness.STALE,
            GateStateFreshness.fromTimestamps(
                updatedAtMillis = 20_000L,
                nowMillis = 19_999L,
                maxAgeMillis = 12_000L
            )
        )
    }

    @Test
    fun `non positive max age fails closed as stale`() {
        assertEquals(
            GateStateFreshness.STALE,
            GateStateFreshness.fromTimestamps(
                updatedAtMillis = 20_000L,
                nowMillis = 20_000L,
                maxAgeMillis = 0L
            )
        )
    }
}
