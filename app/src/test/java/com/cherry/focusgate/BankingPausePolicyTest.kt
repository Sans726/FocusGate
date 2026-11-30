package com.cherry.focusgate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BankingPausePolicyTest {
    private val pausedAt = 1_000_000L

    @Test
    fun `inactive marker is never authorized or penalized`() {
        val decision = resolveBankingPause(
            BankingPauseState(false, pausedAt, false),
            accessibilityArmed = false,
            nowMillis = pausedAt + BankingModeStore.REARM_GRACE_MILLIS
        )

        assertFalse(decision.authorizedPause)
        assertFalse(decision.rearmRequired)
        assertFalse(decision.shouldRecordPenalty)
    }

    @Test
    fun `disabled shield remains neutral just before ten minutes`() {
        val decision = decisionAt(BankingModeStore.REARM_GRACE_MILLIS - 1L, armed = false)

        assertTrue(decision.authorizedPause)
        assertTrue(decision.rearmRequired)
        assertFalse(decision.shouldRecordPenalty)
        assertEquals(1L, decision.remainingGraceMillis)
    }

    @Test
    fun `disabled shield is penalized exactly at ten minutes`() {
        val decision = decisionAt(BankingModeStore.REARM_GRACE_MILLIS, armed = false)

        assertTrue(decision.shouldRecordPenalty)
        assertTrue(decision.rearmRequired)
        assertEquals(0L, decision.remainingGraceMillis)
    }

    @Test
    fun `rearming within grace clears pause without penalty`() {
        val decision = decisionAt(BankingModeStore.REARM_GRACE_MILLIS - 1L, armed = true)

        assertTrue(decision.shouldClear)
        assertFalse(decision.rearmRequired)
        assertFalse(decision.shouldRecordPenalty)
    }

    @Test
    fun `late rearm records penalty before clearing pause`() {
        val decision = decisionAt(BankingModeStore.REARM_GRACE_MILLIS, armed = true)

        assertTrue(decision.shouldClear)
        assertTrue(decision.shouldRecordPenalty)
    }

    @Test
    fun `recorded expiry cannot penalize twice`() {
        val decision = resolveBankingPause(
            BankingPauseState(true, pausedAt, true),
            accessibilityArmed = false,
            nowMillis = pausedAt + BankingModeStore.REARM_GRACE_MILLIS * 2L
        )

        assertTrue(decision.rearmRequired)
        assertFalse(decision.shouldRecordPenalty)
    }

    @Test
    fun `missing or future timestamp fails closed`() {
        val missing = resolveBankingPause(
            BankingPauseState(true, 0L, false),
            accessibilityArmed = false,
            nowMillis = pausedAt
        )
        val future = resolveBankingPause(
            BankingPauseState(true, pausedAt + 1L, false),
            accessibilityArmed = false,
            nowMillis = pausedAt
        )

        assertTrue(missing.shouldRecordPenalty)
        assertTrue(future.shouldRecordPenalty)
    }

    private fun decisionAt(elapsedMillis: Long, armed: Boolean) = resolveBankingPause(
        BankingPauseState(true, pausedAt, false),
        accessibilityArmed = armed,
        nowMillis = pausedAt + elapsedMillis
    )
}
