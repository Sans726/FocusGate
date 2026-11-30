package com.cherry.focusgate.core.network

import org.junit.Assert.assertEquals
import org.junit.Test

class EffectiveOpenCategoriesTest {
    @Test
    fun `open global pass recovers total scope from current pass`() {
        assertEquals(
            listOf("total"),
            effectiveOpenCategories(
                statusCategories = emptyList(),
                mode = "open",
                currentPassKind = "total",
                currentPassCategory = null,
                currentPassCategories = emptyList()
            )
        )
    }

    @Test
    fun `open category pass merges all supported server representations`() {
        assertEquals(
            listOf("social", "streaming", "gaming"),
            effectiveOpenCategories(
                statusCategories = listOf("social"),
                mode = "open",
                currentPassKind = "streaming",
                currentPassCategory = null,
                currentPassCategories = listOf("gaming")
            )
        )
    }

    @Test
    fun `non open state never inherits stale current pass scope`() {
        assertEquals(
            emptyList<String>(),
            effectiveOpenCategories(
                statusCategories = emptyList(),
                mode = "locked",
                currentPassKind = "total",
                currentPassCategory = null,
                currentPassCategories = emptyList()
            )
        )
    }
}
