package com.cherry.focusgate.platform.enforcement

import org.junit.Assert.assertEquals
import org.junit.Test

class DefenseLaunchCoordinatorTest {
    @Test
    fun `each rapid dangerous reentry immediately leaves settings while presentation coalesces`() {
        val pending = ArrayDeque<() -> Unit>()
        var homes = 0
        var screens = 0
        val coordinator = DefenseLaunchCoordinator { delay, action ->
            assertEquals(75L, delay)
            pending.add(action)
        }
        repeat(25) {
            coordinator.launch(75, { homes++ }, { screens++ })
            assertEquals(it + 1, homes)
        }
        assertEquals(0, screens)
        assertEquals(1, pending.size)
        pending.removeFirst().invoke()
        assertEquals(1, screens)
        coordinator.launch(75, { homes++ }, { screens++ })
        assertEquals(26, homes)
        pending.removeFirst().invoke()
        assertEquals(2, screens)
    }
}
