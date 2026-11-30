package com.cherry.focusgate.core.storage

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleJsonCodecTest {
    @Test
    fun `enabled schedule round trips`() {
        val schedule = WeeklySchedule(
            enabled = true,
            windows = listOf(
                ScheduleWindow(
                    id = "school",
                    dayOfWeek = 1,
                    startMinuteOfDay = 7 * 60,
                    endMinuteOfDay = 15 * 60,
                    allowedCategoryIds = setOf(
                        FocusCategory.STREAMING.id,
                        FocusCategory.OTHER.id
                    )
                )
            )
        )

        val decoded = ScheduleJsonCodec.decode(ScheduleJsonCodec.encode(schedule))

        assertEquals(schedule, decoded)
    }

    @Test
    fun `disabled draft keeps its windows`() {
        val schedule = WeeklySchedule(
            enabled = false,
            windows = listOf(
                ScheduleWindow(
                    id = "draft",
                    dayOfWeek = 6,
                    startMinuteOfDay = 9 * 60,
                    endMinuteOfDay = 12 * 60,
                    allowedCategoryIds = setOf(FocusCategory.SOCIAL.id)
                )
            )
        )

        val decoded = ScheduleJsonCodec.decode(ScheduleJsonCodec.encode(schedule))

        assertEquals(schedule, decoded)
        assertFalse(decoded!!.enabled)
    }

    @Test
    fun `malformed payload fails closed with no windows`() {
        assertNull(ScheduleJsonCodec.decode(""))
        assertNull(ScheduleJsonCodec.decode("{not-json"))
        assertNull(ScheduleJsonCodec.decode("""{"version":99,"enabled":false,"windows":[]}"""))
    }

    @Test
    fun `unknown categories and duplicate ids are discarded`() {
        val decoded = ScheduleJsonCodec.decode(
            """
            {
              "version": 1,
              "enabled": true,
              "windows": [
                {"id":"a","day":1,"start":420,"end":900,"categories":["streaming","unknown"]},
                {"id":"a","day":2,"start":420,"end":900,"categories":["social"]},
                {"id":"b","day":3,"start":420,"end":900,"categories":["unknown"]}
              ]
            }
            """.trimIndent()
        )

        assertEquals(1, decoded!!.windows.size)
        assertEquals(setOf(FocusCategory.STREAMING.id), decoded.windows.single().allowedCategoryIds)
        assertTrue(decoded.enabled)
    }

    @Test
    fun `missing enabled fails closed`() {
        val decoded = ScheduleJsonCodec.decode(
            """{"version":1,"windows":[]}"""
        )

        assertTrue(decoded!!.enabled)
        assertTrue(decoded.windows.isEmpty())
    }
}
