package com.cherry.focusgate.core.model

/**
 * One allowed-use window in the weekly schedule.
 *
 * The day is ISO-8601: Monday = 1 … Sunday = 7. Minutes are local wall-clock
 * minutes since midnight. An end before the start means the window crosses
 * midnight; endMinute == 1440 means it ends exactly at midnight.
 */
data class ScheduleWindow(
    val id: String,
    val dayOfWeek: Int,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val allowedCategoryIds: Set<String>
) {
    init {
        require(id.isNotBlank()) { "Schedule window id must not be blank" }
        require(dayOfWeek in 1..7) { "Day of week must be between 1 and 7" }
        require(startMinuteOfDay in 0..1439) { "Start minute must be inside the day" }
        require(endMinuteOfDay in 1..1440) { "End minute must be inside the day or 1440" }
        require(startMinuteOfDay != endMinuteOfDay) { "A window must have a duration" }
        require(allowedCategoryIds.isNotEmpty()) { "A window must allow at least one category" }
    }

    val crossesMidnight: Boolean
        get() = endMinuteOfDay < startMinuteOfDay

    val durationMinutes: Int
        get() = if (crossesMidnight) {
            (1440 - startMinuteOfDay) + endMinuteOfDay
        } else {
            endMinuteOfDay - startMinuteOfDay
        }

    fun allows(category: FocusCategory): Boolean =
        allowedCategoryIds.contains(category.id)

    fun allowsCategoryId(categoryId: String): Boolean =
        allowedCategoryIds.contains(categoryId)
}

data class WeeklySchedule(
    val enabled: Boolean = false,
    val windows: List<ScheduleWindow> = emptyList()
) {
    init {
        require(windows.map { it.id }.distinct().size == windows.size) {
            "Schedule window ids must be unique"
        }
    }

    val windowCount: Int
        get() = windows.size

    fun windowsForDay(dayOfWeek: Int): List<ScheduleWindow> =
        windows.filter { it.dayOfWeek == dayOfWeek }
            .sortedBy { it.startMinuteOfDay }

    companion object {
        val Disabled = WeeklySchedule()
        val EnabledButClosed = WeeklySchedule(enabled = true)
    }
}
