package com.cherry.focusgate.core.network

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountIdentityParsingTest {
    @Test
    fun `initial login and totp retry explicitly identify focusgate`() {
        for (code in listOf("", "123 456")) {
            val body = loginRequestBody("DemoUser", "fixture-password", code)
            assertEquals("focusgate", body.getString("client_app"))
            assertEquals("DemoUser", body.getString("username"))
            assertEquals("fixture-password", body.getString("password"))
            assertEquals(code.isNotEmpty(), body.has("totp_code"))
            if (code.isNotEmpty()) assertEquals("123456", body.getString("totp_code"))
        }
    }

    @Test
    fun `login parses canonical account identity without id fallback`() {
        val result = parseLoginResult(
            JSONObject()
                .put("ok", true)
                .put("token", "token")
                .put("user", JSONObject()
                    .put("account_id", "f0e8bf51-7d7d-47db-b128-efc25f0f6c69")
                    .put("username", "DemoUser")
                    .put("display_name", "Demo Profile")
                    .put("role", "user"))
        )

        assertEquals("f0e8bf51-7d7d-47db-b128-efc25f0f6c69", result.accountId)
        assertEquals("DemoUser", result.username)
        assertEquals("Demo Profile", result.displayName)
    }

    @Test
    fun `legacy id is never interpreted as username`() {
        val result = parseLoginResult(
            JSONObject().put("ok", true).put("token", "token")
                .put("user", JSONObject().put("id", "legacy"))
        )
        assertNull(result.username)
        assertNull(result.accountId)
    }

    @Test
    fun `client metadata is additive during backend rollout`() {
        for (metadata in listOf(null, JSONObject.NULL, "focusgate")) {
            val body = JSONObject().put("ok", true).put("token", "fixture-token")
                .put("user", JSONObject()
                    .put("account_id", "f0e8bf51-7d7d-47db-b128-efc25f0f6c69")
                    .put("username", "DemoUser"))
            if (metadata != null) body.put("client_app", metadata)
            val result = parseLoginResult(body)
            assertEquals(true, result.ok)
            assertEquals("f0e8bf51-7d7d-47db-b128-efc25f0f6c69", result.accountId)
            assertEquals("fixture-token", result.token)
        }
    }
}
