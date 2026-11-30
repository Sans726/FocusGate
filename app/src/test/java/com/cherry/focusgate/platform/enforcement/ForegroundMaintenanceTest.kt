package com.cherry.focusgate.platform.enforcement

import com.cherry.focusgate.core.enforcement.GateMode
import com.cherry.focusgate.core.enforcement.GatePolicy
import com.cherry.focusgate.core.enforcement.GatePolicyState
import com.cherry.focusgate.core.enforcement.ServerClock
import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ForegroundMaintenanceTest {
    @Test
    fun `a foreground app remains allowed through repeated delayed refreshes`() {
        assertEquals(0, simulate(networkAvailable = true))
    }

    @Test
    fun `loss of synchronization still blocks a foreground scheduled app`() {
        assertTrue(simulate(networkAvailable = false) > 0)
    }

    @Test
    fun `a slow response must not interrupt a confirmed allowed window`() {
        assertEquals(0, simulate(networkAvailable = true, networkDelayMillis = 15_000L, confirmedGrant = true))
    }

    @Test
    fun `a confirmed current window survives loss of connectivity`() {
        assertEquals(0, simulate(networkAvailable = false, confirmedGrant = true))
    }

    private fun simulate(networkAvailable: Boolean, networkDelayMillis: Long = 3_000L, confirmedGrant: Boolean = false): Int {
        val epoch = Instant.parse("2026-11-02T10:00:00Z").epochSecond
        var elapsed = 0L
        var clock = ServerClock(epoch, 0L, 1)
        var pendingAt: Long? = null
        var blocks = 0
        val schedule = WeeklySchedule(true, listOf(ScheduleWindow(
            "school", 1, 420, 900, setOf(FocusCategory.STREAMING.id)
        )))
        val maintenance = ForegroundMaintenance(
            refreshIfOlderThan = { maxAge ->
                if (networkAvailable && pendingAt == null &&
                    clock.freshness(elapsed, 1, maxAge) != com.cherry.focusgate.core.enforcement.GateStateFreshness.FRESH
                ) pendingAt = elapsed + networkDelayMillis
            },
            enforce = {
                val state = GatePolicyState(true, GateMode.LOCKED, emptySet(),
                    freshness = clock.freshness(elapsed, 1, 12_000L),
                    nowEpochSeconds = clock.nowEpochSeconds(elapsed, 1),
                    schedule = schedule, scheduleZoneId = "UTC", scheduleRevision = 2,
                    scheduleAccessLease = if (confirmedGrant) com.cherry.focusgate.core.model.ScheduleAccessLease(
                        setOf(FocusCategory.STREAMING.id), epoch + 600, 2
                    ) else com.cherry.focusgate.core.model.ScheduleAccessLease())
                if (GatePolicy.shouldBlockPackage(FocusCategory.STREAMING, state)) blocks++
            }
        )
        while (elapsed <= 120_000L) {
            if (pendingAt?.let { elapsed >= it } == true) {
                clock = ServerClock(epoch + elapsed / 1000L, elapsed, 1)
                pendingAt = null
            }
            maintenance.tick()
            elapsed += ForegroundMaintenance.INTERVAL_MS
        }
        return blocks
    }
}
