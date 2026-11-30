package com.cherry.focusgate

import android.content.Context
import java.time.Instant
import java.time.ZoneId

/**
 * Records an intentional, authenticated pause of the Accessibility shield.
 *
 * Android deliberately requires the user to re-enable an AccessibilityService
 * from Settings. This marker lets FocusGate distinguish that recovery journey
 * from an unexplained disabled shield without pretending it can silently rearm.
 */
object BankingModeStore {
    internal const val REARM_GRACE_MILLIS = 10 * 60 * 1000L

    private const val PREFS = "focusgate_banking_mode"
    private const val KEY_REARM_REQUIRED = "rearm_required"
    private const val KEY_PAUSED_AT = "paused_at"
    private const val KEY_PENALTY_RECORDED = "penalty_recorded"
    private const val KEY_USAGE_DAY = "usage_day"
    private const val KEY_USAGE_COUNT = "usage_count"
    const val DAILY_LIMIT = 3

    @Synchronized
    fun remainingOpenings(context: Context, nowMillis: Long = System.currentTimeMillis()): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return nuRemainingOpenings(
            prefs.getLong(KEY_USAGE_DAY, Long.MIN_VALUE),
            prefs.getInt(KEY_USAGE_COUNT, 0),
            localDay(nowMillis)
        )
    }

    @Synchronized
    fun markAuthorizedPause(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val remaining = remainingOpenings(context, nowMillis)
        if (remaining == 0) return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs
            .edit()
            .putLong(KEY_USAGE_DAY, maxOf(localDay(nowMillis), prefs.getLong(KEY_USAGE_DAY, Long.MIN_VALUE)))
            .putInt(KEY_USAGE_COUNT, DAILY_LIMIT - remaining + 1)
            .putBoolean(KEY_REARM_REQUIRED, true)
            .putLong(KEY_PAUSED_AT, nowMillis)
            .putBoolean(KEY_PENALTY_RECORDED, false)
            .commit()
    }

    /** Refund only a pause that failed to disable the shield, never a normal rearm. */
    @Synchronized
    fun cancelFailedPause(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_USAGE_COUNT, (prefs.getInt(KEY_USAGE_COUNT, 0) - 1).coerceAtLeast(0))
            .remove(KEY_REARM_REQUIRED)
            .remove(KEY_PAUSED_AT)
            .remove(KEY_PENALTY_RECORDED)
            .commit()
    }

    private fun localDay(nowMillis: Long): Long =
        Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

    fun requiresRearm(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_REARM_REQUIRED, false)

    internal fun readState(context: Context): BankingPauseState {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return BankingPauseState(
            rearmRequired = prefs.getBoolean(KEY_REARM_REQUIRED, false),
            pausedAtMillis = prefs.getLong(KEY_PAUSED_AT, 0L),
            penaltyRecorded = prefs.getBoolean(KEY_PENALTY_RECORDED, false)
        )
    }

    internal fun markPenaltyRecorded(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PENALTY_RECORDED, true)
            .apply()
    }

    fun clearAfterRearm(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_REARM_REQUIRED)
            .remove(KEY_PAUSED_AT)
            .remove(KEY_PENALTY_RECORDED)
            .apply()
    }
}

internal fun nuRemainingOpenings(storedDay: Long, used: Int, today: Long): Int =
    if (today > storedDay) BankingModeStore.DAILY_LIMIT
    else (BankingModeStore.DAILY_LIMIT - used.coerceAtLeast(0)).coerceAtLeast(0)

internal data class BankingPauseState(
    val rearmRequired: Boolean,
    val pausedAtMillis: Long,
    val penaltyRecorded: Boolean
)

internal data class BankingPauseDecision(
    val authorizedPause: Boolean,
    val rearmRequired: Boolean,
    val shouldClear: Boolean,
    val shouldRecordPenalty: Boolean,
    val remainingGraceMillis: Long
)

internal fun resolveBankingPause(
    state: BankingPauseState,
    accessibilityArmed: Boolean,
    nowMillis: Long
): BankingPauseDecision {
    if (!state.rearmRequired) {
        return BankingPauseDecision(
            authorizedPause = false,
            rearmRequired = false,
            shouldClear = false,
            shouldRecordPenalty = false,
            remainingGraceMillis = 0L
        )
    }

    val timestampIsValid = state.pausedAtMillis > 0L && nowMillis >= state.pausedAtMillis
    val elapsedMillis = if (timestampIsValid) nowMillis - state.pausedAtMillis else Long.MAX_VALUE
    val remainingMillis = (BankingModeStore.REARM_GRACE_MILLIS - elapsedMillis).coerceAtLeast(0L)
    val graceExpired = !timestampIsValid || elapsedMillis >= BankingModeStore.REARM_GRACE_MILLIS

    return BankingPauseDecision(
        authorizedPause = true,
        rearmRequired = !accessibilityArmed,
        shouldClear = accessibilityArmed,
        shouldRecordPenalty = graceExpired && !state.penaltyRecorded,
        remainingGraceMillis = remainingMillis
    )
}
