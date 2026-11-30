package com.cherry.focusgate.core.network

import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import com.cherry.focusgate.core.model.ScheduleAccessLease
import java.time.Instant

class WeeklyScheduleContractTest {
    @Test
    fun `server grant retains scope deadline revision and local request clock anchor`() {
        val now = Instant.parse("2026-11-02T16:00:00Z").epochSecond
        val schedule = WeeklySchedule(true, listOf(ScheduleWindow("saved", 1, 600, 660, setOf("social"))))
        val grant = JSONObject().put("categories", org.json.JSONArray().put("social"))
            .put("expires_at", now + 3600).put("revision", 12)
        val state = FocusGateApiClient.parseStateEnvelope(JSONObject().put("ok", true)
            .put("_request_started_elapsed_millis", 1234L).put("api_contract_version", 2)
            .put("status", JSONObject().put("mode", "locked").put("now", now)
                .put("weekly_schedule_revision", 12).put("weekly_schedule", scheduleJson(schedule))
                .put("weekly_schedule_access", grant)))
        assertEquals(ScheduleAccessLease(setOf("social"), now + 3600, 12), state.scheduleAccessLease)
        assertEquals(1234L, state.requestStartedElapsedMillis)
    }

    @Test
    fun `malformed unbounded or mismatched grants fail closed without inventing scope`() {
        val now = Instant.parse("2026-11-02T16:00:00Z").epochSecond
        val schedule = WeeklySchedule(true, listOf(ScheduleWindow("saved", 1, 600, 660, setOf("social"))))
        val grant = JSONObject().put("categories", org.json.JSONArray().put("social"))
            .put("expires_at", now + 3600).put("revision", 12)
        for (invalid in listOf(JSONObject(grant.toString()).put("revision", 11),
            JSONObject(grant.toString()).put("expires_at", now + 3601),
            JSONObject(grant.toString()).put("expires_at", now),
            JSONObject(grant.toString()).put("expires_at", "tomorrow"),
            JSONObject(grant.toString()).put("revision", 12.5),
            JSONObject(grant.toString()).put("categories", org.json.JSONArray().put("gaming")),
            JSONObject(grant.toString()).put("categories", org.json.JSONArray().put("social").put("social")))) {
            assertEquals(ScheduleAccessLease(), parseScheduleAccessLease(invalid, schedule, 12, now))
        }
        assertEquals(ScheduleAccessLease(), parseScheduleAccessLease(grant, schedule.copy(enabled = false), 12, now))
        assertEquals(ScheduleAccessLease(), parseScheduleAccessLease(null, schedule, 12, now))
    }

    @Test
    fun `schedule wire format preserves overnight windows and category scope`() {
        val schedule = WeeklySchedule(true, listOf(ScheduleWindow("night", 7, 1380, 60, setOf("social", "other"))))
        assertEquals(schedule, parseWeeklySchedule(scheduleJson(schedule)))
    }

    @Test
    fun `status carries authoritative schedule and revision without opening a pass`() {
        val schedule = WeeklySchedule(true, listOf(ScheduleWindow("saved", 1, 600, 660, setOf("gaming"))))
        val state = FocusGateApiClient.parseStateEnvelope(JSONObject().put("ok", true)
            .put("api_contract_version", 2).put("status", JSONObject().put("mode", "locked")
                .put("weekly_schedule_supported", true).put("weekly_schedule_revision", 12)
                .put("weekly_schedule", scheduleJson(schedule))))
        assertEquals(schedule, state.weeklySchedule)
        assertEquals(12L, state.weeklyScheduleRevision)
        assertEquals("locked", state.mode)
        assertEquals(true, state.weeklyScheduleSupported)
    }

    @Test
    fun `ambiguous duplicate or unknown categories cannot decode into permissions`() {
        val schedule = WeeklySchedule(true, listOf(ScheduleWindow("saved", 1, 600, 660, setOf("gaming"))))
        for (categories in listOf("[\"gaming\",\"gaming\"]", "[\"unknown\"]")) {
            val json = scheduleJson(schedule)
            json.getJSONArray("windows").getJSONObject(0).put("categories", org.json.JSONArray(categories))
            assertThrows(IllegalArgumentException::class.java) { parseWeeklySchedule(json) }
        }
    }
}
