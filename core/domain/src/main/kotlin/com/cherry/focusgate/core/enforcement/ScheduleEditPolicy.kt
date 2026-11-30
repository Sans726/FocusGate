package com.cherry.focusgate.core.enforcement

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.WeeklySchedule

enum class ScheduleEditDenial {
    NONE,
    PASS_REQUIRED,
    STATE_NOT_FRESH
}

data class ScheduleEditDecision(
    val allowed: Boolean,
    val relaxedCategoryIds: Set<String> = emptySet(),
    val denial: ScheduleEditDenial = ScheduleEditDenial.NONE
) {
    val requiresPass: Boolean
        get() = !allowed && denial == ScheduleEditDenial.PASS_REQUIRED
}

/**
 * The schedule is an additional opening layer: it can only make selected
 * categories available during configured windows. Therefore:
 *
 * - shortening or deleting a window is always allowed;
 * - adding a window, extending one, or adding an allowed category is a
 *   relaxation and requires an active pass covering every affected category;
 * - a total pass (all five network categories) covers OTHER as well.
 */
object ScheduleEditPolicy {
    fun evaluate(
        current: WeeklySchedule,
        proposed: WeeklySchedule,
        state: GatePolicyState
    ): ScheduleEditDecision {
        if (current == proposed) {
            return ScheduleEditDecision(allowed = true)
        }

        val relaxedCategoryIds = relaxedCategoryIds(current, proposed)
        if (relaxedCategoryIds.isEmpty()) {
            return ScheduleEditDecision(allowed = true)
        }

        if (state.devModeEnabled) {
            return ScheduleEditDecision(
                allowed = true,
                relaxedCategoryIds = relaxedCategoryIds
            )
        }

        if (!state.serverStateOk || state.freshness != GateStateFreshness.FRESH) {
            return ScheduleEditDecision(
                allowed = false,
                relaxedCategoryIds = relaxedCategoryIds,
                denial = ScheduleEditDenial.STATE_NOT_FRESH
            )
        }

        val allCovered = relaxedCategoryIds.all { categoryId ->
            val category = FocusCategory.fromId(categoryId) ?: return@all false
            GatePolicy.isCategoryOpen(state, category)
        }

        return if (allCovered) {
            ScheduleEditDecision(
                allowed = true,
                relaxedCategoryIds = relaxedCategoryIds
            )
        } else {
            ScheduleEditDecision(
                allowed = false,
                relaxedCategoryIds = relaxedCategoryIds,
                denial = ScheduleEditDenial.PASS_REQUIRED
            )
        }
    }

    /**
     * Returns the categories that gain at least one allowed minute when moving
     * from [current] to [proposed]. Disabling the schedule never relaxes it.
     */
    fun relaxedCategoryIds(
        current: WeeklySchedule,
        proposed: WeeklySchedule
    ): Set<String> {
        if (!proposed.enabled) return emptySet()

        val currentSlots = if (current.enabled) allowedSlots(current) else emptyMap()
        val proposedSlots = allowedSlots(proposed)
        val relaxed = linkedSetOf<String>()

        FocusCategory.entries.forEach { category ->
            val before = currentSlots[category.id] ?: BooleanArray(WEEK_MINUTES)
            val after = proposedSlots[category.id] ?: BooleanArray(WEEK_MINUTES)
            if (after.indices.any { index -> after[index] && !before[index] }) {
                relaxed += category.id
            }
        }

        return relaxed
    }

    private fun allowedSlots(schedule: WeeklySchedule): Map<String, BooleanArray> {
        val slots = FocusCategory.entries.associate { category ->
            category.id to BooleanArray(WEEK_MINUTES)
        }

        schedule.windows.forEach { window ->
            window.allowedCategoryIds.forEach { categoryId ->
                val categorySlots = slots[categoryId] ?: return@forEach
                markWindow(categorySlots, window)
            }
        }

        return slots
    }

    private fun markWindow(slots: BooleanArray, window: com.cherry.focusgate.core.model.ScheduleWindow) {
        val dayStart = (window.dayOfWeek - 1) * MINUTES_PER_DAY
        val start = dayStart + window.startMinuteOfDay
        // markRange wraps at the end of the week, including Sunday -> Monday.
        markRange(slots, start, start + window.durationMinutes)
    }

    private fun markRange(slots: BooleanArray, start: Int, endExclusive: Int) {
        val normalizedStart = ((start % WEEK_MINUTES) + WEEK_MINUTES) % WEEK_MINUTES
        var cursor = normalizedStart
        var remaining = (endExclusive - start).coerceAtLeast(0)

        while (remaining > 0) {
            slots[cursor] = true
            cursor = (cursor + 1) % WEEK_MINUTES
            remaining--
        }
    }

    private const val MINUTES_PER_DAY = 24 * 60
    private const val WEEK_MINUTES = 7 * MINUTES_PER_DAY
}
