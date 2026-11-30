package com.cherry.focusgate.core.model

data class PassBudget(
    val serverNow: Long = 0L,
    val creditsTotal: Int? = 0,
    val creditsRemaining: Int? = 0,
    val rolloverCredit: Boolean = false,
    val earnedMaxMinutes: Int = 0,
    val minimumMinutes: Int = 5,
    val stepMinutes: Int = 5,
    val cutoffAt: Long = 0L,
    val requestAllowedUntil: Long = 0L,
    val openingDelaySeconds: Int = 0,
    val cutoffKind: String = "night",
    val unlimited: Boolean = false,
    val untilCutoffAllowed: Boolean = false,
    val normalMaxMinutes: Int = 0,
    val available: Boolean = false,
    val unavailableReason: String = ""
)

/** The dial follows the server allowance, including multi-hour weekend grants. */
val PassBudget.dialMaximumMinutes: Int
    get() = if (unlimited) maxOf(earnedMaxMinutes, normalMaxMinutes, minimumMinutes, 5) else 180

/** Explicit server authority for the current window, scoped to one revision. */
data class ScheduleAccessLease(
    val categoryIds: Set<String> = emptySet(),
    val expiresAtEpochSeconds: Long = 0L,
    val revision: Long = 0L
)

data class RemoteFocusState(
    val ok: Boolean,
    val mode: String,
    val categories: List<String> = emptyList(),
    val remainingSeconds: Int = 0,
    val opensInSeconds: Int = 0,
    val serverNowEpochSeconds: Long = 0L,
    val passOpensAtEpochSeconds: Long = 0L,
    val passExpiresAtEpochSeconds: Long = 0L,
    val score: Int,
    val title: String,
    val profile: String,
    val devEnabled: Boolean = false,
    val devDelaySeconds: Int = 0,
    val devDurationMinutes: Int = 0,
    val passBudget: PassBudget = PassBudget(),
    val currentPassGrantedMinutes: Int = 0,
    val weeklyScheduleSupported: Boolean = false,
    val weeklySchedule: WeeklySchedule? = null,
    val weeklyScheduleRevision: Long = 0L,
    val scheduleAccessLease: ScheduleAccessLease = ScheduleAccessLease(),
    val requestStartedElapsedMillis: Long = -1L,
    val error: String? = null,
    val errorCode: String? = null,
    val httpStatus: Int = 0
)

fun validatePassCategories(categories: List<String>) {
    val allowed = setOf("social", "nsfw", "streaming", "gaming", "shopping")
    require(categories.isNotEmpty() && categories.toSet().size == categories.size && categories.all { it in allowed }) {
        "Selecciona categorías válidas sin duplicados."
    }
}

/** Project a server budget forward without increasing its authoritative limit. */
fun PassBudget.atTime(nowEpochSeconds: Long): PassBudget {
    val requestWindowOpen = requestAllowedUntil <= 0L || nowEpochSeconds < requestAllowedUntil
    val step = stepMinutes.coerceAtLeast(1)
    val minutesToCutoff = if (cutoffAt > 0L) {
        ((cutoffAt - nowEpochSeconds - openingDelaySeconds.coerceAtLeast(0)).coerceAtLeast(0L) / 60L)
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    } else normalMaxMinutes
    val maximum = if (requestWindowOpen) minOf(normalMaxMinutes, (minutesToCutoff / step) * step).coerceAtLeast(0) else 0
    return copy(
        normalMaxMinutes = maximum,
        available = available && requestWindowOpen && maximum >= minimumMinutes.coerceAtLeast(5),
        unavailableReason = if (!requestWindowOpen && available) "night_restriction" else unavailableReason
    )
}
