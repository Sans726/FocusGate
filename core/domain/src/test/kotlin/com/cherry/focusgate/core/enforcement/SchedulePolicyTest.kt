package com.cherry.focusgate.core.enforcement

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class SchedulePolicyTest {
    private val zone = ZoneOffset.UTC.id

    @Test
    fun `disabled schedule allows nothing and has no boundary`() {
        val evaluation = SchedulePolicy.evaluate(
            schedule = WeeklySchedule.Disabled,
            nowEpochSeconds = epoch(2026, 11, 2, 10, 0),
            zoneId = zone
        )

        assertFalse(evaluation.enabled)
        assertFalse(evaluation.insideAllowedWindow)
        assertFalse(evaluation.allows(FocusCategory.STREAMING))
        assertEquals(0L, evaluation.nextBoundaryEpochSeconds)
    }

    @Test
    fun `active window allows only its selected categories`() {
        val date = LocalDate.of(2026, 11, 2)
        val evaluation = SchedulePolicy.evaluate(
            schedule = WeeklySchedule(
                enabled = true,
                windows = listOf(
                    window(
                        day = date.dayOfWeek.value,
                        start = 7 * 60,
                        end = 15 * 60,
                        categories = setOf(FocusCategory.STREAMING.id)
                    )
                )
            ),
            nowEpochSeconds = epoch(2026, 11, 2, 10, 0),
            zoneId = zone
        )

        assertTrue(evaluation.insideAllowedWindow)
        assertTrue(evaluation.allows(FocusCategory.STREAMING))
        assertFalse(evaluation.allows(FocusCategory.SOCIAL))
        assertEquals(epoch(2026, 11, 2, 15, 0), evaluation.nextBoundaryEpochSeconds)
    }

    @Test
    fun `outside window is closed and next start is tomorrow`() {
        val date = LocalDate.of(2026, 11, 2)
        val evaluation = SchedulePolicy.evaluate(
            schedule = WeeklySchedule(
                enabled = true,
                windows = listOf(
                    window(
                        day = date.dayOfWeek.value,
                        start = 7 * 60,
                        end = 15 * 60,
                        categories = setOf(FocusCategory.STREAMING.id)
                    )
                )
            ),
            nowEpochSeconds = epoch(2026, 11, 2, 18, 0),
            zoneId = zone
        )

        assertFalse(evaluation.insideAllowedWindow)
        assertFalse(evaluation.allows(FocusCategory.STREAMING))
        assertEquals(epoch(2026, 11, 9, 7, 0), evaluation.nextWindowStartEpochSeconds)
        assertEquals(epoch(2026, 11, 9, 7, 0), evaluation.nextBoundaryEpochSeconds)
    }

    @Test
    fun `overnight window from the previous day stays active`() {
        val monday = LocalDate.of(2026, 11, 2)
        val evaluation = SchedulePolicy.evaluate(
            schedule = WeeklySchedule(
                enabled = true,
                windows = listOf(
                    window(
                        day = monday.dayOfWeek.value,
                        start = 22 * 60,
                        end = 2 * 60,
                        categories = setOf(FocusCategory.GAMING.id)
                    )
                )
            ),
            nowEpochSeconds = epoch(2026, 11, 3, 1, 0),
            zoneId = zone
        )

        assertTrue(evaluation.insideAllowedWindow)
        assertTrue(evaluation.allows(FocusCategory.GAMING))
        assertEquals(epoch(2026, 11, 3, 2, 0), evaluation.nextBoundaryEpochSeconds)
    }

    @Test
    fun `overlapping windows union their allowed categories`() {
        val date = LocalDate.of(2026, 11, 2)
        val evaluation = SchedulePolicy.evaluate(
            schedule = WeeklySchedule(
                enabled = true,
                windows = listOf(
                    window(
                        id = "a",
                        day = date.dayOfWeek.value,
                        start = 7 * 60,
                        end = 12 * 60,
                        categories = setOf(FocusCategory.STREAMING.id)
                    ),
                    window(
                        id = "b",
                        day = date.dayOfWeek.value,
                        start = 11 * 60,
                        end = 15 * 60,
                        categories = setOf(FocusCategory.OTHER.id)
                    )
                )
            ),
            nowEpochSeconds = epoch(2026, 11, 2, 11, 30),
            zoneId = zone
        )

        assertEquals(2, evaluation.activeWindows.size)
        assertTrue(evaluation.allows(FocusCategory.STREAMING))
        assertTrue(evaluation.allows(FocusCategory.OTHER))
        assertFalse(evaluation.allows(FocusCategory.SOCIAL))
    }

    @Test
    fun `window ending at midnight has a boundary at midnight`() {
        val date = LocalDate.of(2026, 11, 2)
        val evaluation = SchedulePolicy.evaluate(
            schedule = WeeklySchedule(
                enabled = true,
                windows = listOf(
                    window(
                        day = date.dayOfWeek.value,
                        start = 20 * 60,
                        end = 24 * 60,
                        categories = setOf(FocusCategory.STREAMING.id)
                    )
                )
            ),
            nowEpochSeconds = epoch(2026, 11, 2, 23, 30),
            zoneId = zone
        )

        assertTrue(evaluation.allows(FocusCategory.STREAMING))
        assertEquals(epoch(2026, 11, 3, 0, 0), evaluation.nextBoundaryEpochSeconds)
    }

    @Test
    fun `enabled schedule without windows is permanently closed`() {
        val evaluation = SchedulePolicy.evaluate(
            schedule = WeeklySchedule.EnabledButClosed,
            nowEpochSeconds = epoch(2026, 11, 2, 10, 0),
            zoneId = zone
        )

        assertTrue(evaluation.enabled)
        assertFalse(evaluation.insideAllowedWindow)
        assertFalse(evaluation.allows(FocusCategory.STREAMING))
        assertEquals(0L, evaluation.nextBoundaryEpochSeconds)
    }

    @Test
    fun `spring clock transition preserves local opening and closing hours`() {
        val schedule = WeeklySchedule(true, listOf(window(day = 7, start = 7 * 60,
            end = 15 * 60, categories = setOf(FocusCategory.STREAMING.id))))
        val zone = java.time.ZoneId.of("America/New_York")
        val at = java.time.ZonedDateTime.of(2026, 3, 8, 7, 0, 0, 0, zone)
        val evaluation = SchedulePolicy.evaluate(schedule, at.toEpochSecond(), zone.id)
        assertTrue(evaluation.allows(FocusCategory.STREAMING))
        assertEquals(at.withHour(15).toEpochSecond(), evaluation.nextBoundaryEpochSeconds)
    }

    private fun window(
        id: String = "window",
        day: Int,
        start: Int,
        end: Int,
        categories: Set<String>
    ) = ScheduleWindow(
        id = id,
        dayOfWeek = day,
        startMinuteOfDay = start,
        endMinuteOfDay = end,
        allowedCategoryIds = categories
    )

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
