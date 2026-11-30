package com.cherry.focusgate.core.model

import org.junit.Assert.*
import org.junit.Test

class PassBudgetTest {
    private val budget = PassBudget(normalMaxMinutes = 180, minimumMinutes = 5, stepMinutes = 5,
        cutoffAt = 10_000L, requestAllowedUntil = 8_200L, openingDelaySeconds = 109, available = true)

    @Test
    fun `dial deducts opening delay and rounds down before cutoff`() {
        assertEquals(25, budget.atTime(8_140L).normalMaxMinutes)
        assertTrue(budget.atTime(8_140L).available)
    }

    @Test
    fun `request deadline disables dial while existing passes can still run`() {
        val projected = budget.atTime(8_200L)
        assertEquals(0, projected.normalMaxMinutes)
        assertFalse(projected.available)
        assertEquals("night_restriction", projected.unavailableReason)
    }

    @Test
    fun `projection cannot increase server allowance or clear its denial`() {
        assertEquals(15, budget.copy(normalMaxMinutes = 15).atTime(1_000L).normalMaxMinutes)
        val denied = budget.copy(available = false, unavailableReason = "credits_exhausted").atTime(8_300L)
        assertFalse(denied.available)
        assertEquals("credits_exhausted", denied.unavailableReason)
    }

    @Test
    fun `legacy budget without deadlines and dev budget without request seal remain compatible`() {
        assertTrue(budget.copy(cutoffAt = 0, requestAllowedUntil = 0).atTime(20_000L).available)
        assertTrue(budget.copy(cutoffAt = 100_000, requestAllowedUntil = 0).atTime(9_000L).available)
    }

    @Test
    fun `weekend dial can select more than six hours without exceeding the server grant`() {
        val weekend = PassBudget(earnedMaxMinutes = 960, normalMaxMinutes = 955,
            minimumMinutes = 5, unlimited = true, available = true,
            cutoffAt = 60_000L, requestAllowedUntil = 60_000L, openingDelaySeconds = 109)
        assertEquals(960, weekend.dialMaximumMinutes)
        assertEquals(955, weekend.atTime(1_000L).normalMaxMinutes)
        assertEquals(10, weekend.atTime(59_200L).normalMaxMinutes)
        assertFalse(weekend.atTime(60_000L).available)
    }

    @Test
    fun `missing earned allowance still fits the full server maximum in the dial`() {
        assertEquals(720, PassBudget(unlimited = true, normalMaxMinutes = 720).dialMaximumMinutes)
        assertEquals(180, budget.dialMaximumMinutes)
    }
}
