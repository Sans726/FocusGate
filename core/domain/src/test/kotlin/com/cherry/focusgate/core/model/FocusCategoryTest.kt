package com.cherry.focusgate.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FocusCategoryTest {
    @Test
    fun `fromId returns every known category`() {
        FocusCategory.entries.forEach { category ->
            assertEquals(category, FocusCategory.fromId(category.id))
        }
    }

    @Test
    fun `fromId returns null for unknown and differently cased ids`() {
        assertNull(FocusCategory.fromId("unknown"))
        assertNull(FocusCategory.fromId("SOCIAL"))
        assertNull(FocusCategory.fromId(""))
    }

    @Test
    fun `legacy ids remain stable`() {
        assertEquals(
            listOf("shopping", "social", "streaming", "gaming", "nsfw", "other"),
            FocusCategory.entries.map(FocusCategory::id)
        )
    }
}
