package com.cherry.focusgate.narrative

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NarrativeSeverityEvaluatorTest {
    @Test
    fun `system readings invert damage into a healthy percentage`() {
        assertEquals(100, systemIntegrityFromDamage(0))
        assertEquals(78, systemIntegrityFromDamage(22))
        assertEquals(2, systemIntegrityFromDamage(98))
        assertEquals(0, systemIntegrityFromDamage(900))
        assertEquals(100, systemIntegrityFromDamage(-20))
    }

    @Test
    fun `stable measured day remains intact`() {
        val result = NarrativeSeverityEvaluator.evaluate(
            attention = 8,
            will = 0,
            rhythm = 0,
            presence = 12,
            remoteScore = 96
        )

        assertEquals(NarrativeStage.INTACT, result.stage)
        assertTrue(result.integrity >= 86)
    }

    @Test
    fun `severe pressure reaches assimilation`() {
        val result = NarrativeSeverityEvaluator.evaluate(
            attention = 100,
            will = 100,
            rhythm = 100,
            presence = 100,
            remoteScore = 0
        )

        assertEquals(0, result.integrity)
        assertEquals(NarrativeStage.ASSIMILATION, result.stage)
    }

    @Test
    fun `inputs are clamped before assessment`() {
        val bounded = NarrativeSeverityEvaluator.evaluate(100, 100, 100, 100, 0)
        val unbounded = NarrativeSeverityEvaluator.evaluate(900, 400, 120, 300, -20)

        assertEquals(bounded, unbounded)
    }

    @Test
    fun `authorized Nu pause is neutral instead of a shield drop`() {
        assertFalse(
            NarrativeTelemetryStore.shouldCountShieldDrop(
                initialized = true,
                wasArmed = true,
                armed = false,
                authorizedPause = true
            )
        )
        assertTrue(
            NarrativeTelemetryStore.shouldCountShieldDrop(
                initialized = true,
                wasArmed = true,
                armed = false,
                authorizedPause = false
            )
        )
    }
}
