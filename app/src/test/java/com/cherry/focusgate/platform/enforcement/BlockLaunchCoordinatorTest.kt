package com.cherry.focusgate.platform.enforcement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockLaunchCoordinatorTest {
    @Test
    fun `a queued block cannot eject another app after foreground changes`() {
        val scheduler = RecordingScheduler()
        val events = mutableListOf<String>()
        var targetIsForeground = true
        BlockLaunchCoordinator(scheduler::schedule).launch(75, 75,
            shouldLaunch = { true }, leaveBlockedApp = { events += "home" },
            showBlockScreen = { events += "screen" }, onConfirmed = { events += "confirmed" },
            targetIsForeground = { targetIsForeground })
        targetIsForeground = false
        scheduler.runNext()
        assertTrue(events.isEmpty())
        assertTrue(scheduler.isEmpty())
    }

    @Test
    fun `home and block screen run on separate scheduled turns`() {
        val scheduler = RecordingScheduler()
        val events = mutableListOf<String>()
        val coordinator = BlockLaunchCoordinator(scheduler::schedule)

        coordinator.launch(
            validationDelayMillis = 75L,
            presentationDelayMillis = 75L,
            shouldLaunch = { true },
            leaveBlockedApp = { events += "home" },
            showBlockScreen = { events += "screen" },
            onConfirmed = { events += "confirmed" }
        )

        assertTrue(events.isEmpty())
        assertEquals(listOf(75L), scheduler.delays)

        scheduler.runNext()
        assertEquals(listOf("home"), events)
        assertEquals(listOf(75L, 75L), scheduler.delays)

        scheduler.runNext()
        assertEquals(listOf("home", "confirmed", "screen"), events)
    }

    @Test
    fun `pass active before leaving cancels the complete launch`() {
        val scheduler = RecordingScheduler()
        val events = mutableListOf<String>()
        val coordinator = BlockLaunchCoordinator(scheduler::schedule)

        coordinator.launch(
            validationDelayMillis = 75L,
            presentationDelayMillis = 75L,
            shouldLaunch = { false },
            leaveBlockedApp = { events += "home" },
            showBlockScreen = { events += "screen" },
            onConfirmed = { events += "confirmed" }
        )

        scheduler.runNext()

        assertTrue(events.isEmpty())
        assertTrue(scheduler.isEmpty())
    }

    @Test
    fun `pass activated after home cancels screen and narrative damage`() {
        val scheduler = RecordingScheduler()
        val events = mutableListOf<String>()
        var shouldBlock = true
        val coordinator = BlockLaunchCoordinator(scheduler::schedule)

        coordinator.launch(
            validationDelayMillis = 75L,
            presentationDelayMillis = 75L,
            shouldLaunch = { shouldBlock },
            leaveBlockedApp = { events += "home" },
            showBlockScreen = { events += "screen" },
            onConfirmed = { events += "confirmed" }
        )

        scheduler.runNext()
        shouldBlock = false
        scheduler.runNext()

        assertEquals(listOf("home"), events)
    }

    private class RecordingScheduler {
        val delays = mutableListOf<Long>()
        private val tasks = ArrayDeque<() -> Unit>()

        fun schedule(delayMillis: Long, task: () -> Unit) {
            delays += delayMillis
            tasks += task
        }

        fun runNext() = tasks.removeFirst().invoke()

        fun isEmpty(): Boolean = tasks.isEmpty()
    }
}
