package com.cherry.focusgate.core.enforcement

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.WeeklySchedule
import com.cherry.focusgate.core.model.ScheduleAccessLease

enum class GateMode(
    val wireValue: String
) {
    LOCKED("locked"),
    PENDING("pending"),
    OPEN("open"),
    UNKNOWN("unknown");

    companion object {
        fun fromWire(value: String?): GateMode {
            return entries.firstOrNull { it.wireValue == value } ?: UNKNOWN
        }
    }
}

enum class GateStateFreshness {
    FRESH,
    STALE,
    MISSING;

    companion object {
        fun fromTimestamps(
            updatedAtMillis: Long,
            nowMillis: Long,
            maxAgeMillis: Long
        ): GateStateFreshness {
            if (updatedAtMillis <= 0L) return MISSING
            if (maxAgeMillis <= 0L) return STALE

            val ageMillis = nowMillis - updatedAtMillis

            // Un reloj que retrocede no debe convertir un estado dudoso en válido.
            if (ageMillis < 0L) return STALE

            return if (ageMillis <= maxAgeMillis) {
                FRESH
            } else {
                STALE
            }
        }
    }
}

data class GatePolicyState(
    val serverStateOk: Boolean,
    val mode: GateMode,
    val openCategoryIds: Set<String>,
    val devModeEnabled: Boolean = false,
    val freshness: GateStateFreshness = GateStateFreshness.FRESH,
    val passExpiresAtEpochSeconds: Long = 0L,
    val nowEpochSeconds: Long = 0L,
    val schedule: WeeklySchedule = WeeklySchedule.Disabled,
    val scheduleZoneId: String = "UTC",
    val scheduleRevision: Long = 0L,
    val scheduleAccessLease: ScheduleAccessLease = ScheduleAccessLease()
)

object GatePolicy {
    fun shouldBlockPackage(
        packageName: String,
        category: FocusCategory?,
        state: GatePolicyState
    ): Boolean {
        if (ProtectedApps.isProtected(packageName)) return false
        return shouldBlockPackage(category, state)
    }

    fun rulesAreLocked(state: GatePolicyState): Boolean {
        return state.mode == GateMode.LOCKED ||
            state.mode == GateMode.PENDING
    }

    fun canChangeAppRule(
        state: GatePolicyState,
        savedCategory: FocusCategory?,
        targetCategory: FocusCategory?
    ): Boolean {
        if (state.devModeEnabled) return true

        // Adding to the perimeter is always safe. Removing or moving an app
        // needs a fresh, unexpired pass for every affected category.
        if (savedCategory == targetCategory) return true
        if (savedCategory == null && targetCategory != null) return true
        if (!state.serverStateOk || state.freshness != GateStateFreshness.FRESH) return false

        if (
            state.mode == GateMode.LOCKED ||
            state.mode == GateMode.PENDING
        ) {
            return savedCategory == null && targetCategory != null
        }

        if (state.mode == GateMode.OPEN) {
            val affectedCategories = listOfNotNull(
                savedCategory,
                targetCategory
            ).distinct()

            if (affectedCategories.isEmpty()) return true

            return affectedCategories.all { isCategoryOpen(state, it) }
        }

        return false
    }

    /**
     * A pass for all five network categories acts as a total pass for local
     * categories such as OTHER, which has no Pi-hole list. This keeps "Otros"
     * reachable for rule and schedule changes without inventing a sixth
     * network category.
     */
    fun isCategoryOpen(
        state: GatePolicyState,
        category: FocusCategory
    ): Boolean {
        if (!state.serverStateOk || state.mode != GateMode.OPEN) return false
        if (state.nowEpochSeconds <= 0L ||
            state.passExpiresAtEpochSeconds <= state.nowEpochSeconds
        ) return false

        if (state.openCategoryIds.contains(TOTAL_CATEGORY_ID)) return true
        if (state.openCategoryIds.containsAll(ALL_PASS_CATEGORY_IDS)) return true

        return state.openCategoryIds.contains(category.id)
    }

    fun shouldBlockPackage(
        category: FocusCategory?,
        state: GatePolicyState
    ): Boolean {
        if (category == null) return false

        // Fail closed: un estado inválido nunca abre una app seleccionada.
        if (!state.serverStateOk || state.mode == GateMode.UNKNOWN) return true

        // Un pass abierto lleva una concesión autoritativa hasta la expiración
        // indicada por el servidor. Así no se vuelve a bloquear una app apenas
        // FocusGate pasa a segundo plano, pero nunca extendemos el pass localmente.
        val hasUnexpiredOpenLease =
            state.mode == GateMode.OPEN &&
                state.passExpiresAtEpochSeconds > 0L &&
                state.nowEpochSeconds > 0L &&
                state.nowEpochSeconds < state.passExpiresAtEpochSeconds

        if (state.freshness != GateStateFreshness.FRESH) {
            // An explicit server grant remains authoritative until its deadline.
            // A local schedule alone never overrides stale or missing state.
            if (hasUnexpiredOpenLease && isCategoryOpen(state, category)) return false
            return !hasScheduleAccessLease(state, category)
        }

        if (state.schedule.enabled) {
            if (state.nowEpochSeconds <= 0L) return true

            // Passes are above the schedule: an active pass for this category
            // opens it even outside every allowed window.
            if (isCategoryOpen(state, category)) return false

            return !SchedulePolicy.allowsCategory(
                schedule = state.schedule,
                category = category,
                nowEpochSeconds = state.nowEpochSeconds,
                zoneId = state.scheduleZoneId
            )
        }

        return when (state.mode) {
            GateMode.LOCKED,
            GateMode.PENDING,
            GateMode.UNKNOWN -> true

            GateMode.OPEN -> !isCategoryOpen(state, category)
        }
    }

    private fun hasScheduleAccessLease(state: GatePolicyState, category: FocusCategory): Boolean {
        val lease = state.scheduleAccessLease
        return state.freshness != GateStateFreshness.MISSING &&
            state.schedule.enabled && state.scheduleRevision > 0L &&
            lease.revision == state.scheduleRevision &&
            state.nowEpochSeconds > 0L && state.nowEpochSeconds < lease.expiresAtEpochSeconds &&
            category.id in lease.categoryIds &&
            SchedulePolicy.allowsCategory(state.schedule, category, state.nowEpochSeconds, state.scheduleZoneId)
    }

    private const val TOTAL_CATEGORY_ID = "total"
    val ALL_PASS_CATEGORY_IDS = setOf(
        FocusCategory.SOCIAL.id,
        FocusCategory.NSFW.id,
        FocusCategory.STREAMING.id,
        FocusCategory.GAMING.id,
        FocusCategory.SHOPPING.id
    )
}
