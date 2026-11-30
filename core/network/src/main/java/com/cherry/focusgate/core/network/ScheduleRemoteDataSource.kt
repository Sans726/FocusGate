package com.cherry.focusgate.core.network

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import com.cherry.focusgate.core.model.ScheduleAccessLease
import com.cherry.focusgate.core.enforcement.SchedulePolicy
import org.json.JSONArray
import org.json.JSONObject

class ScheduleSyncException(message: String) : IllegalStateException(message)

fun interface ScheduleRemoteDataSource {
    fun saveSchedule(schedule: WeeklySchedule, bootstrap: Boolean): RemoteFocusState
}

internal fun scheduleJson(schedule: WeeklySchedule): JSONObject = JSONObject()
    .put("version", 1).put("enabled", schedule.enabled).put("windows", JSONArray().apply {
        schedule.windows.forEach { window -> put(JSONObject().put("id", window.id)
            .put("day", window.dayOfWeek).put("start", window.startMinuteOfDay)
            .put("end", window.endMinuteOfDay).put("categories", JSONArray(window.allowedCategoryIds.sorted()))) }
    })

internal fun parseWeeklySchedule(json: JSONObject): WeeklySchedule {
    require(json.getInt("version") == 1 && json.get("enabled") is Boolean)
    val windows = json.getJSONArray("windows")
    require(windows.length() <= 256)
    return WeeklySchedule(json.getBoolean("enabled"), (0 until windows.length()).map { index ->
        val window = windows.getJSONObject(index)
        val categories = window.getJSONArray("categories")
        val ids = (0 until categories.length()).map { categories.getString(it) }
        require(ids.toSet().size == ids.size && ids.all { FocusCategory.fromId(it) != null })
        ScheduleWindow(window.getString("id"), window.getInt("day"), window.getInt("start"),
            window.getInt("end"), ids.toSet())
    }.sortedWith(compareBy<ScheduleWindow> { it.dayOfWeek }.thenBy { it.startMinuteOfDay }.thenBy { it.id }))
}

internal fun parseScheduleAccessLease(
    json: JSONObject?, schedule: WeeklySchedule?, revision: Long, serverNow: Long
): ScheduleAccessLease = runCatching {
    require(json != null && schedule?.enabled == true && revision > 0 && serverNow > 0)
    fun strictLong(key: String): Long {
        val value = json.get(key)
        require(value is Int || value is Long)
        return (value as Number).toLong()
    }
    require(strictLong("revision") == revision)
    val expiry = strictLong("expires_at")
    val array = json.getJSONArray("categories")
    require(array.length() in 1..FocusCategory.entries.size)
    val categories = (0 until array.length()).map { array.get(it).also { id -> require(id is String) } as String }
    require(categories.toSet().size == categories.size && categories.all { FocusCategory.fromId(it) != null })
    val evaluation = SchedulePolicy.evaluate(requireNotNull(schedule), serverNow, SchedulePolicy.TIME_ZONE)
    require(evaluation.allowedCategoryIds.containsAll(categories))
    require(expiry > serverNow && expiry <= evaluation.nextBoundaryEpochSeconds)
    ScheduleAccessLease(categories.toSet(), expiry, revision)
}.getOrDefault(ScheduleAccessLease())
