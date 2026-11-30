package com.cherry.focusgate.core.enforcement

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Result of evaluating the weekly schedule at one instant.
 *
 * The gate requires fresh state or an explicit unexpired server grant for the
 * current window; [SchedulePolicy] itself is unaware of passes or remote state.
 */
data class ScheduleEvaluation(
    val enabled: Boolean = false,
    val nowEpochSeconds: Long = 0L,
    val zoneId: String = "UTC",
    val activeWindows: List<ScheduleWindow> = emptyList(),
    val allowedCategoryIds: Set<String> = emptySet(),
    val nextBoundaryEpochSeconds: Long = 0L,
    val nextWindowStartEpochSeconds: Long = 0L
) {
    val insideAllowedWindow: Boolean
        get() = enabled && activeWindows.isNotEmpty()

    fun allows(category: FocusCategory?): Boolean =
        enabled && category != null && allowedCategoryIds.contains(category.id)

    fun allowsCategoryId(categoryId: String?): Boolean =
        enabled && categoryId != null && allowedCategoryIds.contains(categoryId)
}

object SchedulePolicy {
    const val TIME_ZONE = "America/Mexico_City"
    /**
     * Evaluates the weekly schedule using the provided zone.
     *
     * The schedule repeats every seven days. To catch windows that started
     * yesterday and cross midnight, occurrences from the previous day are
     * included. Only local wall-clock time matters; the caller is responsible
     * for supplying an authoritative (server-derived) instant when possible.
     */
    fun evaluate(
        schedule: WeeklySchedule,
        nowEpochSeconds: Long,
        zoneId: String
    ): ScheduleEvaluation {
        val zone = runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneOffset.UTC)

        if (!schedule.enabled) {
            return ScheduleEvaluation(
                enabled = false,
                nowEpochSeconds = nowEpochSeconds,
                zoneId = zone.id,
                nextBoundaryEpochSeconds = 0L,
                nextWindowStartEpochSeconds = 0L
            )
        }

        if (nowEpochSeconds <= 0L) {
            return ScheduleEvaluation(
                enabled = true,
                nowEpochSeconds = 0L,
                zoneId = zone.id,
                nextBoundaryEpochSeconds = 0L,
                nextWindowStartEpochSeconds = 0L
            )
        }

        val now = Instant.ofEpochSecond(nowEpochSeconds).atZone(zone)
        val activeWindows = mutableListOf<ScheduleWindow>()
        val allowedCategoryIds = linkedSetOf<String>()
        var nextBoundary = Long.MAX_VALUE
        var nextWindowStart = Long.MAX_VALUE

        // -1 covers an overnight window that began yesterday. The extra days
        // make next-boundary discovery independent of the current weekday.
        for (offset in -1L..8L) {
            val date = now.toLocalDate().plusDays(offset)
            val dayWindows = schedule.windowsForDay(date.dayOfWeek.value)

            for (window in dayWindows) {
                val start = date.atTime(window.startMinuteOfDay / 60, window.startMinuteOfDay % 60)
                    .atZone(zone)
                val endDate = if (window.crossesMidnight || window.endMinuteOfDay == 1440) {
                    date.plusDays(1)
                } else date
                val endMinute = window.endMinuteOfDay % 1440
                val end = endDate.atTime(endMinute / 60, endMinute % 60).atZone(zone)

                val active = !now.isBefore(start) && now.isBefore(end)
                if (active) {
                    activeWindows += window
                    allowedCategoryIds += window.allowedCategoryIds
                }

                if (start.isAfter(now)) {
                    val startEpoch = start.toEpochSecond()
                    if (startEpoch < nextWindowStart) nextWindowStart = startEpoch
                    if (startEpoch < nextBoundary) nextBoundary = startEpoch
                }

                if (end.isAfter(now)) {
                    val endEpoch = end.toEpochSecond()
                    if (endEpoch < nextBoundary) nextBoundary = endEpoch
                }
            }
        }

        return ScheduleEvaluation(
            enabled = true,
            nowEpochSeconds = nowEpochSeconds,
            zoneId = zone.id,
            activeWindows = activeWindows.sortedWith(
                compareBy<ScheduleWindow> { it.dayOfWeek }
                    .thenBy { it.startMinuteOfDay }
            ),
            allowedCategoryIds = allowedCategoryIds,
            nextBoundaryEpochSeconds = nextBoundary.takeUnless { it == Long.MAX_VALUE } ?: 0L,
            nextWindowStartEpochSeconds = nextWindowStart.takeUnless { it == Long.MAX_VALUE } ?: 0L
        )
    }

    fun allowsCategory(
        schedule: WeeklySchedule,
        category: FocusCategory?,
        nowEpochSeconds: Long,
        zoneId: String
    ): Boolean = evaluate(schedule, nowEpochSeconds, zoneId).allows(category)

    fun nextBoundaryEpochSeconds(
        schedule: WeeklySchedule,
        nowEpochSeconds: Long,
        zoneId: String
    ): Long = evaluate(schedule, nowEpochSeconds, zoneId).nextBoundaryEpochSeconds
}
