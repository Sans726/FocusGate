package com.cherry.focusgate.core.enforcement

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class GatePolicyTest {
    @Test
    fun `protected package never blocks even with legacy category and closed state`() {
        val state = GatePolicyState(
            serverStateOk = false,
            mode = GateMode.LOCKED,
            openCategoryIds = emptySet(),
            freshness = GateStateFreshness.MISSING
        )

        assertFalse(
            GatePolicy.shouldBlockPackage(
                packageName = "com.x8bit.bitwarden",
                category = FocusCategory.OTHER,
                state = state
            )
        )
    }

    @Test
    fun `package without category is never blocked`() {
        assertFalse(
            GatePolicy.shouldBlockPackage(
                category = null,
                state = state(
                    ok = false,
                    mode = GateMode.UNKNOWN
                )
            )
        )
    }

    @Test
    fun `invalid server state fails closed for selected packages`() {
        assertTrue(
            GatePolicy.shouldBlockPackage(
                category = FocusCategory.SOCIAL,
                state = state(
                    ok = false,
                    mode = GateMode.OPEN,
                    open = setOf("total")
                )
            )
        )
    }

    @Test
    fun `stale and missing states fail closed even if total is open`() {
        listOf(
            GateStateFreshness.STALE,
            GateStateFreshness.MISSING
        ).forEach { freshness ->
            assertTrue(
                GatePolicy.shouldBlockPackage(
                    category = FocusCategory.SOCIAL,
                    state = state(
                        ok = true,
                        mode = GateMode.OPEN,
                        open = setOf("total"),
                        freshness = freshness,
                        expiresAt = 0L,
                        now = 0L
                    )
                )
            )
        }
    }

    @Test
    fun `stale open state remains valid until authoritative expiry`() {
        assertFalse(
            GatePolicy.shouldBlockPackage(
                category = FocusCategory.SOCIAL,
                state = state(
                    ok = true,
                    mode = GateMode.OPEN,
                    open = setOf("total"),
                    freshness = GateStateFreshness.STALE,
                    expiresAt = 2_000L,
                    now = 1_000L
                )
            )
        )
    }

    @Test
    fun `expired stale open state fails closed`() {
        assertTrue(
            GatePolicy.shouldBlockPackage(
                category = FocusCategory.SOCIAL,
                state = state(
                    ok = true,
                    mode = GateMode.OPEN,
                    open = setOf("total"),
                    freshness = GateStateFreshness.STALE,
                    expiresAt = 1_000L,
                    now = 1_001L
                )
            )
        )
    }

    @Test
    fun `locked pending and unknown modes block selected packages`() {
        listOf(
            GateMode.LOCKED,
            GateMode.PENDING,
            GateMode.UNKNOWN
        ).forEach { mode ->
            assertTrue(
                GatePolicy.shouldBlockPackage(
                    category = FocusCategory.STREAMING,
                    state = state(ok = true, mode = mode)
                )
            )
        }
    }

    @Test
    fun `open total allows every selected category when fresh`() {
        FocusCategory.entries.forEach { category ->
            assertFalse(
                GatePolicy.shouldBlockPackage(
                    category = category,
                    state = state(
                        ok = true,
                        mode = GateMode.OPEN,
                        open = setOf("total")
                    )
                )
            )
        }
    }

    @Test
    fun `open category only allows its own selected packages`() {
        val state = state(
            ok = true,
            mode = GateMode.OPEN,
            open = setOf(FocusCategory.SOCIAL.id)
        )

        assertFalse(
            GatePolicy.shouldBlockPackage(
                category = FocusCategory.SOCIAL,
                state = state
            )
        )

        assertTrue(
            GatePolicy.shouldBlockPackage(
                category = FocusCategory.STREAMING,
                state = state
            )
        )
    }

    @Test
    fun `rules are locked only in locked and pending modes`() {
        assertTrue(
            GatePolicy.rulesAreLocked(
                state(ok = true, mode = GateMode.LOCKED)
            )
        )
        assertTrue(
            GatePolicy.rulesAreLocked(
                state(ok = true, mode = GateMode.PENDING)
            )
        )
        assertFalse(
            GatePolicy.rulesAreLocked(
                state(ok = true, mode = GateMode.OPEN)
            )
        )
        assertFalse(
            GatePolicy.rulesAreLocked(
                state(ok = true, mode = GateMode.UNKNOWN)
            )
        )
    }

    @Test
    fun `developer mode allows every rule change`() {
        assertTrue(
            GatePolicy.canChangeAppRule(
                state = state(
                    ok = true,
                    mode = GateMode.LOCKED,
                    dev = true
                ),
                savedCategory = FocusCategory.SOCIAL,
                targetCategory = null
            )
        )
    }

    @Test
    fun `locked mode only allows assigning an uncategorized app`() {
        val locked = state(ok = true, mode = GateMode.LOCKED)

        assertTrue(
            GatePolicy.canChangeAppRule(
                state = locked,
                savedCategory = null,
                targetCategory = FocusCategory.SOCIAL
            )
        )

        assertFalse(
            GatePolicy.canChangeAppRule(
                state = locked,
                savedCategory = FocusCategory.SOCIAL,
                targetCategory = null
            )
        )

        assertFalse(
            GatePolicy.canChangeAppRule(
                state = locked,
                savedCategory = FocusCategory.SOCIAL,
                targetCategory = FocusCategory.STREAMING
            )
        )
    }

    @Test
    fun `open mode requires every affected category to be open`() {
        val socialOpen = state(
            ok = true,
            mode = GateMode.OPEN,
            open = setOf(FocusCategory.SOCIAL.id)
        )

        assertTrue(
            GatePolicy.canChangeAppRule(
                state = socialOpen,
                savedCategory = FocusCategory.SOCIAL,
                targetCategory = null
            )
        )

        assertFalse(
            GatePolicy.canChangeAppRule(
                state = socialOpen,
                savedCategory = FocusCategory.SOCIAL,
                targetCategory = FocusCategory.STREAMING
            )
        )
    }

    @Test
    fun `active schedule opens only its categories while the gate is locked`() {
        val schedule = schedule(
            start = 7 * 60,
            end = 15 * 60,
            categories = setOf(FocusCategory.STREAMING)
        )
        val state = state(
            ok = true,
            mode = GateMode.LOCKED,
            schedule = schedule,
            now = epoch(2026, 11, 2, 10, 0)
        )

        assertFalse(
            GatePolicy.shouldBlockPackage(
                category = FocusCategory.STREAMING,
                state = state
            )
        )
        assertTrue(
            GatePolicy.shouldBlockPackage(
                category = FocusCategory.SOCIAL,
                state = state
            )
        )
    }

    @Test
    fun `pass overrides a closed schedule`() {
        val schedule = schedule(
            start = 7 * 60,
            end = 15 * 60,
            categories = setOf(FocusCategory.STREAMING)
        )
        val state = state(
            ok = true,
            mode = GateMode.OPEN,
            open = setOf(FocusCategory.STREAMING.id),
            schedule = schedule,
            expiresAt = epoch(2026, 11, 2, 22, 0),
            now = epoch(2026, 11, 2, 21, 0)
        )

        assertFalse(
            GatePolicy.shouldBlockPackage(
                category = FocusCategory.STREAMING,
                state = state
            )
        )
    }

    @Test
    fun `stale state blocks schedule access`() {
        val schedule = schedule(
            start = 7 * 60,
            end = 15 * 60,
            categories = setOf(FocusCategory.STREAMING)
        )
        val state = state(
            ok = true,
            mode = GateMode.LOCKED,
            freshness = GateStateFreshness.STALE,
            schedule = schedule,
            now = epoch(2026, 11, 2, 10, 0)
        )

        assertTrue(
            GatePolicy.shouldBlockPackage(
                category = FocusCategory.STREAMING,
                state = state
            )
        )
    }

    @Test
    fun `schedule supports OTHER outside the five network pass categories`() {
        val schedule = schedule(
            start = 7 * 60,
            end = 15 * 60,
            categories = setOf(FocusCategory.OTHER)
        )
        val state = state(
            ok = true,
            mode = GateMode.LOCKED,
            schedule = schedule,
            now = epoch(2026, 11, 2, 10, 0)
        )

        assertFalse(
            GatePolicy.shouldBlockPackage(
                category = FocusCategory.OTHER,
                state = state
            )
        )
    }

    @Test
    fun `a total pass can change an OTHER app rule`() {
        val state = state(
            ok = true,
            mode = GateMode.OPEN,
            open = GatePolicy.ALL_PASS_CATEGORY_IDS
        )

        assertTrue(
            GatePolicy.canChangeAppRule(
                state = state,
                savedCategory = FocusCategory.OTHER,
                targetCategory = null
            )
        )
    }

    @Test
    fun `wire modes preserve legacy values and reject unknown values`() {
        assertTrue(GateMode.fromWire("locked") == GateMode.LOCKED)
        assertTrue(GateMode.fromWire("pending") == GateMode.PENDING)
        assertTrue(GateMode.fromWire("open") == GateMode.OPEN)
        assertTrue(GateMode.fromWire("OPEN") == GateMode.UNKNOWN)
        assertTrue(GateMode.fromWire(null) == GateMode.UNKNOWN)
    }

    @Test
    fun `expired or incomplete fresh pass cannot open apps or authorize rule removal`() {
        val open = state(ok = true, mode = GateMode.OPEN, open = setOf("total"))
        listOf(
            open.copy(passExpiresAtEpochSeconds = open.nowEpochSeconds),
            open.copy(passExpiresAtEpochSeconds = 0L),
            open.copy(nowEpochSeconds = 0L),
            open.copy(serverStateOk = false)
        ).forEach { invalid ->
            assertTrue(GatePolicy.shouldBlockPackage(FocusCategory.SOCIAL, invalid))
            assertFalse(GatePolicy.canChangeAppRule(invalid, FocusCategory.SOCIAL, null))
        }
        assertFalse(GatePolicy.canChangeAppRule(
            open.copy(freshness = GateStateFreshness.STALE), FocusCategory.SOCIAL, null
        ))
    }

    @Test
    fun `unknown remote mode cannot be opened by an allowed schedule window`() {
        val schedule = schedule(420, 900, setOf(FocusCategory.STREAMING))
        val ambiguous = state(true, GateMode.UNKNOWN, schedule = schedule,
            now = epoch(2026, 11, 2, 10, 0))
        assertTrue(GatePolicy.shouldBlockPackage(FocusCategory.STREAMING, ambiguous))
    }

    @Test
    fun `a stale total lease covers OTHER only until its expiry`() {
        val lease = state(true, GateMode.OPEN, open = GatePolicy.ALL_PASS_CATEGORY_IDS,
            freshness = GateStateFreshness.STALE)
        assertFalse(GatePolicy.shouldBlockPackage(FocusCategory.OTHER, lease))
        assertTrue(GatePolicy.shouldBlockPackage(FocusCategory.OTHER,
            lease.copy(nowEpochSeconds = lease.passExpiresAtEpochSeconds)))
    }

    private fun state(
        ok: Boolean,
        mode: GateMode,
        open: Set<String> = emptySet(),
        dev: Boolean = false,
        freshness: GateStateFreshness = GateStateFreshness.FRESH,
        expiresAt: Long = 2_000L,
        now: Long = 1_000L,
        schedule: WeeklySchedule = WeeklySchedule.Disabled
    ): GatePolicyState {
        return GatePolicyState(
            serverStateOk = ok,
            mode = mode,
            openCategoryIds = open,
            devModeEnabled = dev,
            freshness = freshness,
            passExpiresAtEpochSeconds = expiresAt,
            nowEpochSeconds = now,
            schedule = schedule,
            scheduleZoneId = "UTC"
        )
    }

    private fun schedule(
        start: Int,
        end: Int,
        categories: Set<FocusCategory>
    ): WeeklySchedule {
        val day = LocalDateTime.of(2026, 11, 2, 10, 0).dayOfWeek.value
        return WeeklySchedule(
            enabled = true,
            windows = listOf(
                ScheduleWindow(
                    id = "window",
                    dayOfWeek = day,
                    startMinuteOfDay = start,
                    endMinuteOfDay = end,
                    allowedCategoryIds = categories.map { it.id }.toSet()
                )
            )
        )
    }

    private fun epoch(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int
    ): Long = LocalDateTime.of(year, month, day, hour, minute)
        .toInstant(ZoneOffset.UTC)
        .epochSecond
}
