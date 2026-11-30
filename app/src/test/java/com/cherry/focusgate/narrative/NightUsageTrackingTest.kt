package com.cherry.focusgate.narrative

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class NightUsageTrackingTest {
    private val zone = ZoneId.of("America/Mexico_City")

    @Test
    fun `rhythm counts an unconfigured app used after 22`() {
        val summary = summarizeUsageTransitions(
            transitions = listOf(
                transition("com.example.reader", 22, 15, foreground = true),
                transition("com.example.reader", 22, 45, foreground = false)
            ),
            selectedPackages = emptySet(),
            excludedNightPackages = emptySet(),
            startMillis = at(0, 0),
            endMillis = at(23, 0),
            zone = zone
        )

        assertEquals(30 * 60_000L, summary.nightMillis)
        assertEquals(0, summary.openings)
    }

    @Test
    fun `foreground change closes previous app and excludes launcher time`() {
        val summary = summarizeUsageTransitions(
            transitions = listOf(
                transition("com.example.video", 1, 0, foreground = true),
                transition("com.example.launcher", 1, 20, foreground = true),
                transition("com.example.reader", 1, 50, foreground = true),
                transition("com.example.reader", 2, 0, foreground = false)
            ),
            selectedPackages = setOf("com.example.video"),
            excludedNightPackages = setOf("com.example.launcher"),
            startMillis = at(0, 0),
            endMillis = at(2, 15),
            zone = zone
        )

        assertEquals(30 * 60_000L, summary.nightMillis)
        assertEquals(1, summary.openings)
        assertEquals(0, summary.switches)
    }

    @Test
    fun `daytime use does not damage rhythm`() {
        val summary = summarizeUsageTransitions(
            transitions = listOf(
                transition("com.example.reader", 12, 0, foreground = true),
                transition("com.example.reader", 13, 0, foreground = false)
            ),
            selectedPackages = emptySet(),
            excludedNightPackages = emptySet(),
            startMillis = at(0, 0),
            endMillis = at(14, 0),
            zone = zone
        )

        assertEquals(0L, summary.nightMillis)
    }

    private fun transition(
        packageName: String,
        hour: Int,
        minute: Int,
        foreground: Boolean
    ) = UsageTransition(packageName, at(hour, minute), foreground)

    private fun at(hour: Int, minute: Int): Long = LocalDateTime
        .of(2026, 8, 27, hour, minute)
        .atZone(zone)
        .toInstant()
        .toEpochMilli()
}
