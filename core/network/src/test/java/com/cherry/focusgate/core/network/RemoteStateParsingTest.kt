package com.cherry.focusgate.core.network

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteStateParsingTest {
    @Test
    fun `global current pass restores open scope and authoritative expiry`() {
        val state = FocusGateApiClient.parseStateEnvelope(
            successfulEnvelope(
                status = JSONObject()
                    .put("mode", "open")
                    .put("categories", JSONArray())
                    .put("now", 1_000L)
                    .put("current_pass", JSONObject()
                        .put("kind", "total")
                        .put("opens_at", 900L)
                        .put("expires_at", 1_500L)
                        .put("granted_minutes", 10))
            )
        )

        assertTrue(state.ok)
        assertEquals(listOf("total"), state.categories)
        assertEquals(900L, state.passOpensAtEpochSeconds)
        assertEquals(1_500L, state.passExpiresAtEpochSeconds)
        assertEquals(10, state.currentPassGrantedMinutes)
    }

    @Test
    fun `category pass combines every supported server representation`() {
        val state = FocusGateApiClient.parseStateEnvelope(
            successfulEnvelope(
                status = JSONObject()
                    .put("mode", "open")
                    .put("categories", JSONArray().put("social"))
                    .put("current_pass", JSONObject()
                        .put("kind", "streaming")
                        .put("category", "gaming")
                        .put("categories", JSONArray().put("other")))
            )
        )

        assertEquals(listOf("social", "streaming", "gaming", "other"), state.categories)
    }

    @Test
    fun `open pass derives bounded expiry from server time and remaining duration`() {
        val state = FocusGateApiClient.parseStateEnvelope(
            successfulEnvelope(
                status = JSONObject()
                    .put("mode", "open")
                    .put("categories", JSONArray().put("total"))
                    .put("now", 10_000L)
                    .put("remaining_seconds", 321)
            )
        )

        assertEquals(10_321L, state.passExpiresAtEpochSeconds)
    }

    @Test
    fun `explicit pass expiry wins over derived fallback`() {
        val state = FocusGateApiClient.parseStateEnvelope(
            successfulEnvelope(
                status = JSONObject()
                    .put("mode", "open")
                    .put("categories", JSONArray().put("total"))
                    .put("now", 10_000L)
                    .put("remaining_seconds", 321)
                    .put("pass_expires_at", 20_000L)
            )
        )

        assertEquals(20_000L, state.passExpiresAtEpochSeconds)
    }

    @Test
    fun `closed state never derives an open lease from stray remaining duration`() {
        assertEquals(
            0L,
            effectivePassExpiryEpochSeconds(
                mode = "locked",
                explicitExpiryEpochSeconds = 0L,
                serverNowEpochSeconds = 10_000L,
                remainingSeconds = 321
            )
        )
    }

    @Test
    fun `missing status becomes an explicit closed failure state`() {
        val state = FocusGateApiClient.parseStateEnvelope(
            JSONObject().put("ok", true).put("state", JSONObject().put("ok", true).put("api_contract_version", 2))
        )

        assertFalse(state.ok)
        assertEquals("offline", state.mode)
        assertTrue(state.categories.isEmpty())
        assertTrue(state.error.orEmpty().contains("falta status"))
    }

    @Test
    fun `server rejection never carries an apparently open scope`() {
        val state = FocusGateApiClient.parseStateEnvelope(
            JSONObject().put("ok", false).put("error", "unauthorized")
        )

        assertFalse(state.ok)
        assertEquals("offline", state.mode)
        assertTrue(state.categories.isEmpty())
        assertEquals("unauthorized", state.error)
    }

    private fun successfulEnvelope(status: JSONObject): JSONObject =
        JSONObject()
            .put("ok", true)
            .put("state", JSONObject()
                .put("ok", true)
                .put("api_contract_version", 2)
                .put("status", status)
                .put("score", JSONObject().put("score", 91)))
}
