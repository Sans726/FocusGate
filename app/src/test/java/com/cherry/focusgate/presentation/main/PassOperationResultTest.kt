package com.cherry.focusgate.presentation.main

import com.cherry.focusgate.core.model.RemoteFocusState
import org.junit.Assert.*
import org.junit.Test

class PassOperationResultTest {
    @Test
    fun `old receipt or unrelated operation cannot finish the negotiation`() {
        val old = receipt(4, PassOperation.REQUEST, state("pending"))
        assertNull(completedPassOperation(old, 4, PassOperation.REQUEST))
        assertNull(completedPassOperation(null, 4, PassOperation.REQUEST))
        assertNull(completedPassOperation(old.copy(revision = 5, operation = PassOperation.CANCEL), 4, PassOperation.REQUEST))
        assertEquals(old.copy(revision = 5), completedPassOperation(old.copy(revision = 5), 4, PassOperation.REQUEST))
    }

    @Test
    fun `accepted request is pending or open regardless of periodic observations`() {
        assertEquals(PassRitualModeV29.PENDING, passOperationMode(receipt(state = state("pending"))))
        assertEquals(PassRitualModeV29.OPEN, passOperationMode(receipt(state = state("open"))))
        assertEquals(PassRitualModeV29.VERIFYING, passOperationMode(receipt(state = state("locked"))))
    }

    @Test
    fun `missing acknowledgement is not an explicit denial`() {
        for (httpCode in listOf(0, 408, 429, 500, 503)) {
            assertEquals(PassRitualModeV29.VERIFYING,
                passOperationMode(receipt(state = state("offline").copy(ok = false, httpStatus = httpCode))))
        }
        for (httpCode in listOf(400, 401, 403, 409, 422)) {
            assertEquals(PassRitualModeV29.DENIED,
                passOperationMode(receipt(state = state("offline").copy(ok = false, httpStatus = httpCode))))
        }
    }

    @Test
    fun `fresh authoritative lease recovers a lost acknowledgement but old lease never does`() {
        val oldLease = state("open").copy(passOpensAtEpochSeconds = 100)
        assertEquals(PassRitualModeV29.VERIFYING,
            reconciledPassMode(PassRitualModeV29.VERIFYING, PassOperation.REQUEST, oldLease, 100))
        val newLease = state("pending").copy(passOpensAtEpochSeconds = 200)
        assertEquals(PassRitualModeV29.PENDING,
            reconciledPassMode(PassRitualModeV29.VERIFYING, PassOperation.REQUEST, newLease, 100))
        assertEquals(PassRitualModeV29.OPEN,
            reconciledPassMode(PassRitualModeV29.PENDING, PassOperation.REQUEST, newLease.copy(mode = "open"), 100))
        assertEquals(PassRitualModeV29.VERIFYING,
            reconciledPassMode(PassRitualModeV29.VERIFYING, PassOperation.REQUEST, newLease.copy(ok = false), 100))
    }

    @Test
    fun `cancellation requires its own response and is never shown as access denial`() {
        assertEquals(PassRitualModeV29.CANCELLED,
            passOperationMode(receipt(operation = PassOperation.CANCEL, state = state("locked"))))
        assertEquals(PassRitualModeV29.VERIFYING,
            passOperationMode(receipt(operation = PassOperation.CANCEL, state = state("pending"))))
        assertEquals(PassRitualModeV29.CANCELLED,
            reconciledPassMode(PassRitualModeV29.VERIFYING, PassOperation.CANCEL, state("locked"), 100))
    }

    private fun receipt(revision: Long = 1, operation: PassOperation = PassOperation.REQUEST, state: RemoteFocusState) =
        PassOperationResult(revision, operation, state)

    private fun state(mode: String) = RemoteFocusState(ok = true, mode = mode, score = 0, title = "test", profile = "test")
}
