package com.cherry.focusgate.core.enforcement

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleEditPolicyTest {
    @Test
    fun `shortening or deleting a window is allowed without a pass`() {
        val current = schedule(
            window(start = 7 * 60, end = 15 * 60, categories = setOf(FocusCategory.STREAMING))
        )
        val shorter = current.copy(
            windows = listOf(current.windows.single().copy(endMinuteOfDay = 14 * 60))
        )

        assertTrue(ScheduleEditPolicy.evaluate(current, shorter, lockedState()).allowed)
        assertTrue(
            ScheduleEditPolicy.evaluate(current, WeeklySchedule.Disabled, lockedState()).allowed
        )
    }

    @Test
    fun `adding a window requires a pass for its categories`() {
        val current = schedule(
            window(start = 7 * 60, end = 15 * 60, categories = setOf(FocusCategory.STREAMING))
        )
        val expanded = current.copy(
            windows = current.windows + window(
                id = "second",
                day = 2,
                start = 16 * 60,
                end = 18 * 60,
                categories = setOf(FocusCategory.STREAMING)
            )
        )

        val denied = ScheduleEditPolicy.evaluate(current, expanded, lockedState())
        assertFalse(denied.allowed)
        assertEquals(setOf(FocusCategory.STREAMING.id), denied.relaxedCategoryIds)
        assertEquals(ScheduleEditDenial.PASS_REQUIRED, denied.denial)

        val allowed = ScheduleEditPolicy.evaluate(
            current,
            expanded,
            openState(setOf(FocusCategory.STREAMING.id))
        )
        assertTrue(allowed.allowed)
    }

    @Test
    fun `expanding a window requires a pass for every affected category`() {
        val current = schedule(
            window(
                start = 7 * 60,
                end = 15 * 60,
                categories = setOf(FocusCategory.STREAMING, FocusCategory.SOCIAL)
            )
        )
        val expanded = current.copy(
            windows = listOf(current.windows.single().copy(endMinuteOfDay = 17 * 60))
        )

        val onlyStreaming = ScheduleEditPolicy.evaluate(
            current,
            expanded,
            openState(setOf(FocusCategory.STREAMING.id))
        )
        assertFalse(onlyStreaming.allowed)
        assertEquals(
            setOf(FocusCategory.STREAMING.id, FocusCategory.SOCIAL.id),
            onlyStreaming.relaxedCategoryIds
        )

        val both = ScheduleEditPolicy.evaluate(
            current,
            expanded,
            openState(setOf(FocusCategory.STREAMING.id, FocusCategory.SOCIAL.id))
        )
        assertTrue(both.allowed)
    }

    @Test
    fun `total pass covers OTHER because it has no network category`() {
        val current = schedule(
            window(start = 7 * 60, end = 15 * 60, categories = setOf(FocusCategory.STREAMING))
        )
        val proposed = current.copy(
            windows = listOf(
                current.windows.single().copy(
                    allowedCategoryIds = setOf(
                        FocusCategory.STREAMING.id,
                        FocusCategory.OTHER.id
                    )
                )
            )
        )

        val totalPass = openState(GatePolicy.ALL_PASS_CATEGORY_IDS)
        val decision = ScheduleEditPolicy.evaluate(current, proposed, totalPass)

        assertTrue(decision.allowed)
        assertTrue(decision.relaxedCategoryIds.contains(FocusCategory.OTHER.id))
    }

    @Test
    fun `drafting while disabled is free but enabling it requires a pass`() {
        val draft = WeeklySchedule(
            enabled = false,
            windows = listOf(
                window(start = 7 * 60, end = 15 * 60, categories = setOf(FocusCategory.STREAMING))
            )
        )
        val moreDraft = draft.copy(
            windows = draft.windows + window(
                id = "second",
                day = 2,
                start = 16 * 60,
                end = 18 * 60,
                categories = setOf(FocusCategory.STREAMING)
            )
        )

        assertTrue(ScheduleEditPolicy.evaluate(draft, moreDraft, lockedState()).allowed)

        val enabling = moreDraft.copy(enabled = true)
        assertFalse(ScheduleEditPolicy.evaluate(draft, enabling, lockedState()).allowed)
        assertTrue(
            ScheduleEditPolicy.evaluate(
                draft,
                enabling,
                openState(setOf(FocusCategory.STREAMING.id))
            ).allowed
        )
    }

    @Test
    fun `stale remote state cannot authorize a relaxation`() {
        val current = schedule(
            window(start = 7 * 60, end = 15 * 60, categories = setOf(FocusCategory.STREAMING))
        )
        val expanded = current.copy(
            windows = listOf(current.windows.single().copy(endMinuteOfDay = 17 * 60))
        )
        val state = openState(setOf(FocusCategory.STREAMING.id)).copy(
            freshness = GateStateFreshness.STALE
        )

        val decision = ScheduleEditPolicy.evaluate(current, expanded, state)

        assertFalse(decision.allowed)
        assertEquals(ScheduleEditDenial.STATE_NOT_FRESH, decision.denial)
    }

    @Test
    fun `developer mode bypasses the pass requirement`() {
        val current = schedule(
            window(start = 7 * 60, end = 15 * 60, categories = setOf(FocusCategory.STREAMING))
        )
        val expanded = current.copy(
            windows = listOf(current.windows.single().copy(endMinuteOfDay = 17 * 60))
        )

        assertTrue(
            ScheduleEditPolicy.evaluate(
                current,
                expanded,
                lockedState().copy(devModeEnabled = true)
            ).allowed
        )
    }

    @Test
    fun `overnight windows equal their split representation on every weekday`() {
        for (day in 1..7) {
            val overnight = schedule(window(day = day, start = 22 * 60, end = 2 * 60,
                categories = setOf(FocusCategory.STREAMING)))
            val split = schedule(
                window(id = "late", day = day, start = 22 * 60, end = 1440,
                    categories = setOf(FocusCategory.STREAMING)),
                window(id = "early", day = day % 7 + 1, start = 0, end = 2 * 60,
                    categories = setOf(FocusCategory.STREAMING))
            )
            assertTrue(ScheduleEditPolicy.evaluate(overnight, split, lockedState()).allowed)
            assertTrue(ScheduleEditPolicy.evaluate(split, overnight, lockedState()).allowed)
        }
    }

    @Test
    fun `monday allowance cannot authorize a wednesday overnight expansion`() {
        val current = schedule(
            window(id = "monday", day = 1, start = 0, end = 120,
                categories = setOf(FocusCategory.STREAMING)),
            window(id = "tuesday", day = 2, start = 1320, end = 1440,
                categories = setOf(FocusCategory.STREAMING))
        )
        val expanded = schedule(window(day = 2, start = 1320, end = 120,
            categories = setOf(FocusCategory.STREAMING)))
        assertFalse(ScheduleEditPolicy.evaluate(current, expanded, lockedState()).allowed)
    }

    @Test
    fun `an expired pass cannot authorize a schedule expansion`() {
        val proposed = schedule(window(start = 420, end = 900,
            categories = setOf(FocusCategory.STREAMING)))
        val expired = openState(setOf(FocusCategory.STREAMING.id)).copy(
            passExpiresAtEpochSeconds = 1000L
        )
        assertFalse(ScheduleEditPolicy.evaluate(WeeklySchedule.Disabled, proposed, expired).allowed)
    }

    private fun schedule(vararg windows: ScheduleWindow) =
        WeeklySchedule(enabled = true, windows = windows.toList())

    private fun window(
        id: String = "window",
        day: Int = 1,
        start: Int,
        end: Int,
        categories: Set<FocusCategory>
    ) = ScheduleWindow(
        id = id,
        dayOfWeek = day,
        startMinuteOfDay = start,
        endMinuteOfDay = end,
        allowedCategoryIds = categories.map { it.id }.toSet()
    )

    private fun lockedState() = GatePolicyState(
        serverStateOk = true,
        mode = GateMode.LOCKED,
        openCategoryIds = emptySet(),
        freshness = GateStateFreshness.FRESH
    )

    private fun openState(categoryIds: Set<String>) = GatePolicyState(
        serverStateOk = true,
        mode = GateMode.OPEN,
        openCategoryIds = categoryIds,
        nowEpochSeconds = 1000L,
        passExpiresAtEpochSeconds = 2000L,
        freshness = GateStateFreshness.FRESH
    )
}
