package com.cherry.focusgate.core.enforcement

import org.junit.Assert.assertEquals
import org.junit.Test

class AccessibilityRouteFixtureTest {
    @Test
    fun `ordinary Firefox and SystemUI sequence never becomes a protected route`() {
        val guard = AccessibilityRouteGuard()
        val sequence = listOf(
            AccessibilityWindow(
                packageName = "org.mozilla.firefox",
                className = "org.mozilla.gecko.BrowserApp",
                text = "Firefox"
            ),
            AccessibilityWindow(
                packageName = "com.android.systemui",
                className = "com.android.systemui.shade.NotificationShadeWindowView",
                text = "Firefox · FocusGate · Notificaciones"
            ),
            AccessibilityWindow(
                packageName = "org.mozilla.firefox",
                className = "org.mozilla.gecko.BrowserApp",
                text = "Firefox"
            )
        )

        sequence.forEachIndexed { index, window ->
            assertEquals(
                "event $index must remain available",
                AccessibilityRouteDecision.Ignore,
                guard.evaluate(window, 1_000L + index)
            )
        }
    }

    @Test
    fun `accessibility list permits another service but blocks FocusGate detail`() {
        val guard = AccessibilityRouteGuard()

        assertEquals(
            AccessibilityRouteDecision.Observe("accessibility"),
            guard.evaluate(
                settingsWindow("Accesibilidad · FocusGate · TalkBack", "Accesibilidad"),
                1_000L
            )
        )
        assertEquals(
            AccessibilityRouteDecision.Ignore,
            guard.evaluate(
                settingsWindow("TalkBack · Usar servicio · FocusGate", "TalkBack"),
                1_100L
            )
        )
        assertEquals(
            AccessibilityRouteDecision.Block("FocusGate · Usar servicio"),
            guard.evaluate(
                settingsWindow("FocusGate · Usar servicio", "FocusGate"),
                1_200L
            )
        )
    }

    @Test
    fun `applications list and unrelated app detail remain available`() {
        val guard = AccessibilityRouteGuard()

        assertEquals(
            AccessibilityRouteDecision.Ignore,
            guard.evaluate(
                AccessibilityWindow(
                    packageName = "com.android.settings",
                    className = "com.android.settings.applications.ManageApplications",
                    text = "Aplicaciones · FocusGate · Firefox",
                    eventText = "Aplicaciones"
                ),
                2_000L
            )
        )
        assertEquals(
            AccessibilityRouteDecision.Ignore,
            guard.evaluate(
                AccessibilityWindow(
                    packageName = "com.android.settings",
                    className = "com.android.settings.applications.InstalledAppDetails",
                    text = "Firefox · Forzar detención · Desinstalar",
                    eventText = "Firefox"
                ),
                2_100L
            )
        )
    }

    private fun settingsWindow(text: String, eventText: String) = AccessibilityWindow(
        packageName = "com.android.settings",
        className = "com.android.settings.SubSettings",
        text = text,
        eventText = eventText
    )
}
