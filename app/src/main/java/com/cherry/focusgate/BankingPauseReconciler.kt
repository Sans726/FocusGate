package com.cherry.focusgate

import android.content.Context
import com.cherry.focusgate.narrative.NarrativeTelemetryStore

/**
 * Resolves the persisted Nu pause against the real Accessibility state.
 *
 * The synchronization makes the expiry a one-shot event when the Activity's
 * grace timer and AccessibilityService reconnect at nearly the same time.
 */
object BankingPauseReconciler {
    @Synchronized
    internal fun reconcile(
        context: Context,
        accessibilityArmed: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): BankingPauseDecision {
        val decision = resolveBankingPause(
            state = BankingModeStore.readState(context),
            accessibilityArmed = accessibilityArmed,
            nowMillis = nowMillis
        )

        if (decision.shouldRecordPenalty) {
            NarrativeTelemetryStore.recordShieldDrop(context, nowMillis)
            BankingModeStore.markPenaltyRecorded(context)
        }
        if (decision.shouldClear) {
            BankingModeStore.clearAfterRearm(context)
            FocusGateNotifications.cancelNuRearmRequired(context)
        } else if (decision.rearmRequired) {
            FocusGateNotifications.notifyNuRearmRequired(context)
        }

        return decision
    }
}
