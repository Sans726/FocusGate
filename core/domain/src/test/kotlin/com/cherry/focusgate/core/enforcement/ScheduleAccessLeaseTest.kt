package com.cherry.focusgate.core.enforcement

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.ScheduleAccessLease
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ScheduleAccessLeaseTest {
    private val now = Instant.parse("2026-11-02T10:00:00Z").epochSecond
    private val schedule = WeeklySchedule(true, listOf(
        ScheduleWindow("morning", 1, 420, 900, setOf("social")),
        ScheduleWindow("later", 1, 960, 1020, setOf("social"))))
    private val state = GatePolicyState(true, GateMode.LOCKED, emptySet(),
        freshness = GateStateFreshness.STALE, nowEpochSeconds = now,
        schedule = schedule, scheduleZoneId = "UTC", scheduleRevision = 4,
        scheduleAccessLease = ScheduleAccessLease(setOf("social"), now + 5 * 3600, 4))

    @Test
    fun `confirmed current social access survives slow refresh and does not open other categories`() {
        assertFalse(GatePolicy.shouldBlockPackage(FocusCategory.SOCIAL, state))
        assertTrue(GatePolicy.shouldBlockPackage(FocusCategory.GAMING, state))
    }

    @Test
    fun `grant expires exactly at its boundary and never opens a future weekly occurrence`() {
        val expiry = state.scheduleAccessLease.expiresAtEpochSeconds
        assertFalse(GatePolicy.shouldBlockPackage(FocusCategory.SOCIAL, state.copy(nowEpochSeconds = expiry - 1)))
        assertTrue(GatePolicy.shouldBlockPackage(FocusCategory.SOCIAL, state.copy(nowEpochSeconds = expiry)))
        assertTrue(GatePolicy.shouldBlockPackage(FocusCategory.SOCIAL, state.copy(nowEpochSeconds = now + 6 * 3600)))
        assertTrue(GatePolicy.shouldBlockPackage(FocusCategory.SOCIAL, state.copy(nowEpochSeconds = now + 7 * 86400)))
    }

    @Test
    fun `revision changes disabled schedule missing clock and invalid status all fail closed`() {
        for (changed in listOf(state.copy(scheduleRevision = 5),
            state.copy(schedule = schedule.copy(enabled = false)),
            state.copy(nowEpochSeconds = 0), state.copy(freshness = GateStateFreshness.MISSING),
            state.copy(serverStateOk = false), state.copy(mode = GateMode.UNKNOWN))) {
            assertTrue(GatePolicy.shouldBlockPackage(FocusCategory.SOCIAL, changed))
        }
    }

    @Test
    fun `a current schedule grant never authorizes removing an app rule or widening the schedule`() {
        assertFalse(GatePolicy.canChangeAppRule(state, FocusCategory.SOCIAL, null))
        assertFalse(ScheduleEditPolicy.evaluate(schedule,
            schedule.copy(windows = schedule.windows.map { it.copy(allowedCategoryIds = setOf("social", "gaming")) }), state).allowed)
    }

    @Test
    fun `pass and current window grants combine categories without leaking either expired scope`() {
        val both = state.copy(mode = GateMode.OPEN, openCategoryIds = setOf("gaming"),
            passExpiresAtEpochSeconds = now + 60)
        assertFalse(GatePolicy.shouldBlockPackage(FocusCategory.SOCIAL, both))
        assertFalse(GatePolicy.shouldBlockPackage(FocusCategory.GAMING, both))
        assertTrue(GatePolicy.shouldBlockPackage(FocusCategory.GAMING, both.copy(nowEpochSeconds = now + 60)))
        assertFalse(GatePolicy.shouldBlockPackage(FocusCategory.SOCIAL, both.copy(nowEpochSeconds = now + 60)))
    }
}
