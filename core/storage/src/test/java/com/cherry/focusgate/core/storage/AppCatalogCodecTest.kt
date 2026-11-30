package com.cherry.focusgate.core.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppCatalogCodecTest {
    @Test
    fun `catalog cache round trip preserves every enforcement field`() {
        val expected = listOf(
            AppCatalogEntry(
                label = "Firefox",
                packageName = "org.mozilla.firefox",
                isSystem = false,
                isProtected = false
            ),
            AppCatalogEntry(
                label = "Ajustes",
                packageName = "com.android.settings",
                isSystem = true,
                isProtected = true
            )
        )

        assertEquals(expected, AppCatalogCodec.decode(AppCatalogCodec.encode(expected)))
    }

    @Test
    fun `legacy cache without boolean flags remains readable`() {
        val decoded = AppCatalogCodec.decode(
            """[{"label":"Legacy","packageName":"legacy.package"}]"""
        )

        assertEquals(1, decoded.size)
        assertFalse(decoded.single().isSystem)
        assertFalse(decoded.single().isProtected)
    }

    @Test(expected = org.json.JSONException::class)
    fun `malformed cache is rejected so caller can refresh it`() {
        AppCatalogCodec.decode("not-json")
    }
}
