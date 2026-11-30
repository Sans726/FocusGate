package com.cherry.focusgate.core.network

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class PassRequestContractTest {
    @Test
    fun `all selections send exact categories using a single contract`() {
        for (categories in listOf(
            listOf("streaming"),
            listOf("social", "gaming"),
            listOf("social", "nsfw", "streaming", "gaming", "shopping")
        )) {
            val body = categoryPassRequestBody(categories, "Una intención", 15, false, "stable-retry-id")
            assertFalse(body.has("kind"))
            assertEquals(categories, (0 until body.getJSONArray("categories").length()).map {
                body.getJSONArray("categories").getString(it)
            })
            assertEquals(15, body.getInt("duration_minutes"))
            assertEquals("stable-retry-id", body.getString("request_id"))
        }
    }

    @Test
    fun `until cutoff never sends conflicting minutes`() {
        val body = categoryPassRequestBody(listOf("social"), "test", 15, true, "id")
        assertTrue(body.getBoolean("until_cutoff"))
        assertFalse(body.has("duration_minutes"))
    }

    @Test
    fun `invalid selection cannot be promoted to total access`() {
        for (categories in listOf(emptyList(), listOf("social", "social"), listOf("total"),
            listOf("social", "nsfw", "streaming", "gaming", "unknown"))) {
            assertThrows(IllegalArgumentException::class.java) {
                categoryPassRequestBody(categories, "test", 15, false, "id")
            }
        }
    }

    @Test
    fun `policy rejection retains code and HTTP status without granting an open lease`() {
        val root = gateHttpResponse(JSONObject().put("error", "Categoría de pass inválida.")
            .put("error_code", "invalid_pass_kind")
            .put("state", JSONObject().put("status", JSONObject().put("mode", "open"))), 400)
        val state = FocusGateApiClient.parseStateEnvelope(root)
        assertFalse(state.ok)
        assertEquals("invalid_pass_kind", state.errorCode)
        assertEquals(400, state.httpStatus)
        assertEquals("offline", state.mode)
        assertTrue(state.categories.isEmpty())
    }

    @Test
    fun `expired bearer asks for login rather than blaming the password`() {
        val result = gateHttpResponse(JSONObject().put("error", "unauthorized"), 401)
        assertTrue(result.getString("error").contains("sesión expiró"))
    }

    @Test
    fun `mismatched server contract fails explicitly before using its gate state`() {
        for (version in listOf(0, 1, 3)) {
            val state = FocusGateApiClient.parseStateEnvelope(JSONObject().put("ok", true)
                .put("api_contract_version", version)
                .put("status", JSONObject().put("mode", "open")))
            assertFalse(state.ok)
            assertEquals("incompatible_api_contract", state.errorCode)
            assertTrue(state.categories.isEmpty())
        }
    }
}
