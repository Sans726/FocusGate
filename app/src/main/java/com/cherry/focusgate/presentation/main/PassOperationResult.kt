package com.cherry.focusgate.presentation.main

import com.cherry.focusgate.core.model.RemoteFocusState

enum class PassOperation { REQUEST, CANCEL }

/** A completed operation, kept independently of periodic status observations. */
data class PassOperationResult(
    val revision: Long,
    val operation: PassOperation,
    val state: RemoteFocusState
)

internal enum class PassRitualModeV29 {
    NEGOTIATING, PENDING, OPEN, DENIED, VERIFYING, CANCELLING, CANCELLED
}

internal fun completedPassOperation(
    result: PassOperationResult?,
    afterRevision: Long,
    expected: PassOperation
): PassOperationResult? = result?.takeIf {
    it.revision > afterRevision && it.operation == expected
}

internal fun passOperationMode(result: PassOperationResult): PassRitualModeV29 {
    val state = result.state
    return when {
        result.operation == PassOperation.CANCEL && state.ok && state.mode == "locked" -> PassRitualModeV29.CANCELLED
        result.operation == PassOperation.REQUEST && state.ok && state.mode == "pending" -> PassRitualModeV29.PENDING
        result.operation == PassOperation.REQUEST && state.ok && state.mode == "open" -> PassRitualModeV29.OPEN
        !state.ok && state.httpStatus in 400..499 && state.httpStatus !in setOf(408, 429) -> PassRitualModeV29.DENIED
        else -> PassRitualModeV29.VERIFYING
    }
}

internal fun reconciledPassMode(
    mode: PassRitualModeV29,
    operation: PassOperation,
    remote: RemoteFocusState,
    previousOpensAt: Long
): PassRitualModeV29 {
    if (!remote.ok || mode !in setOf(PassRitualModeV29.PENDING, PassRitualModeV29.VERIFYING)) return mode
    if (operation == PassOperation.CANCEL && remote.mode == "locked") return PassRitualModeV29.CANCELLED
    if (operation == PassOperation.REQUEST && remote.passOpensAtEpochSeconds > previousOpensAt) {
        if (remote.mode == "open") return PassRitualModeV29.OPEN
        if (remote.mode == "pending") return PassRitualModeV29.PENDING
    }
    return mode
}
