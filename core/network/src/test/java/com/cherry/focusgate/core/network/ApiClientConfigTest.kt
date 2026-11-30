package com.cherry.focusgate.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class ApiClientConfigTest {
    @Test
    fun `client only accepts HTTPS endpoints`() {
        assertThrows(IllegalArgumentException::class.java) {
            FocusGateApiClient.install(
                config(apiBaseUrl = "http://focusgate.invalid")
            )
        }
    }

    @Test
    fun `client rejects an empty mobile key`() {
        assertThrows(IllegalArgumentException::class.java) {
            FocusGateApiClient.install(
                config(mobileKey = "")
            )
        }
    }

    @Test
    fun `config normalizes a trailing URL separator`() {
        val config = config(apiBaseUrl = "https://focusgate.invalid/")

        FocusGateApiClient.install(config)

        assertEquals("https://focusgate.invalid", config.apiBaseUrl)
    }

    @Test
    fun `config string representation never contains credentials`() {
        val secret = "sensitive-mobile-key"
        val config = config(mobileKey = secret)

        assertFalse(config.toString().contains(secret))
    }

    private fun config(
        apiBaseUrl: String = "https://focusgate.invalid",
        mobileKey: String = "test-mobile-key"
    ): ApiClientConfig {
        return ApiClientConfig(
            apiBaseUrl = apiBaseUrl,
            mobileKey = mobileKey,
            accessToken = { null }
        )
    }
}
