package com.cherry.focusgate.core.enforcement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityRouteGuardTest {
    @Test
    fun `another app info and its force stop dialog do not inherit FocusGate correlation`() {
        val guard = AccessibilityRouteGuard()
        assertTrue(guard.evaluate(AccessibilityWindow("com.android.settings", "InstalledAppDetails",
            "FocusGate · Force stop · Uninstall"), 1000) is AccessibilityRouteDecision.Block)
        assertEquals(AccessibilityRouteDecision.Ignore, guard.evaluate(AccessibilityWindow(
            "com.android.settings", "android.widget.FrameLayout", "Settings · Force stop · Disable"), 1001))
        assertEquals(AccessibilityRouteDecision.Ignore, guard.evaluate(AccessibilityWindow(
            "com.android.settings", "InstalledAppDetails", "Settings · Force stop · Disable"), 1002))
        assertEquals(AccessibilityRouteDecision.Ignore, guard.evaluate(AccessibilityWindow(
            "com.android.settings", "android.app.AlertDialog", "Force stop?"), 1003))
    }

    @Test
    fun `only the dedicated FocusGate administrator deactivation page is blocked`() {
        val guard = AccessibilityRouteGuard()
        val detail = AccessibilityWindow("com.android.settings", "com.android.settings.DeviceAdminAdd",
            "FocusGate · Desactivar esta aplicación de administrador del dispositivo")
        assertTrue(guard.evaluate(detail, 1000) is AccessibilityRouteDecision.Block)
        assertEquals(AccessibilityRouteDecision.Ignore, guard.evaluate(detail.copy(text =
            "Otra app · Desactivar esta aplicación de administrador del dispositivo"), 1001))
        assertEquals(AccessibilityRouteDecision.Ignore, guard.evaluate(detail.copy(text =
            "FocusGate · Activar esta aplicación de administrador del dispositivo"), 1002))
        assertEquals(AccessibilityRouteDecision.Ignore, guard.evaluate(AccessibilityWindow(
            "com.android.settings", "com.android.settings.SubSettings",
            "Apps de administración del dispositivo · FocusGate · Otra app", "Apps de administración del dispositivo"), 1003))
    }

    private val guard = AccessibilityRouteGuard()

    @Test
    fun `moving home icons or opening shortcut menu does not imply uninstall`() {
        for (launcher in listOf("com.sec.android.app.launcher", "com.google.android.apps.nexuslauncher")) {
            for (surface in listOf("android.widget.FrameLayout", "android.widget.PopupWindow", "com.android.launcher3.Launcher")) {
                assertEquals(
                    AccessibilityRouteDecision.Ignore,
                    guard.evaluate(
                        AccessibilityWindow(launcher, surface, "FocusGate | Reddit | Desinstalar | Eliminar aplicación", "Reddit"),
                        2_000L
                    )
                )
            }
            assertTrue(
                guard.evaluate(
                    AccessibilityWindow(launcher, "android.app.AlertDialog", "¿Desinstalar FocusGate?"),
                    3_000L
                ) is AccessibilityRouteDecision.Block
            )
            assertEquals(
                AccessibilityRouteDecision.Ignore,
                guard.evaluate(
                    AccessibilityWindow(launcher, "android.app.AlertDialog", "¿Desinstalar Reddit?"),
                    4_000L
                )
            )
        }
    }

    @Test
    fun `authorized corridor permits only FocusGate notification settings`() {
        val notificationSettings = AccessibilityWindow(
            packageName = "com.samsung.android.settings",
            className = "com.android.settings.SubSettings",
            text = "Notificaciones de aplicaciones · FocusGate"
        )
        assertEquals(
            AccessibilityRouteDecision.Ignore,
            guard.evaluate(notificationSettings, 1_000L, allowFocusGateNotificationSettings = true)
        )
        assertTrue(
            guard.evaluate(
                notificationSettings.copy(text = "Información de la aplicación · FocusGate · Forzar detención"),
                1_001L,
                allowFocusGateNotificationSettings = true
            ) is AccessibilityRouteDecision.Block
        )
    }

    @Test
    fun `focusgate settings panel is blocked with or without route prelude`() {
        assertEquals(
            AccessibilityRouteDecision.Block("FocusGate"),
            guard.evaluate(focusGatePanel(), nowMillis = 100_000L)
        )
        assertEquals(
            AccessibilityRouteDecision.Observe("accessibility"),
            guard.evaluate(accessibilityEntry(), nowMillis = 200_000L)
        )
        assertEquals(
            AccessibilityRouteDecision.Block("FocusGate"),
            guard.evaluate(focusGatePanel(), nowMillis = 201_000L)
        )
    }

    @Test
    fun `route observation expires without blocking unrelated settings`() {
        guard.evaluate(accessibilityEntry(), nowMillis = 100_000L)

        assertEquals(
            AccessibilityRouteDecision.Ignore,
            guard.evaluate(
                AccessibilityWindow(
                    packageName = "com.android.settings",
                    className = "SubSettings",
                    text = "Display"
                ),
                nowMillis = 101_000L
            )
        )
    }

    @Test
    fun `accessibility services list containing FocusGate remains available`() {
        assertEquals(
            AccessibilityRouteDecision.Observe("accessibility"),
            guard.evaluate(
                AccessibilityWindow(
                    packageName = "com.android.settings",
                    className = "com.android.settings.SubSettings",
                    text = "Accesibilidad · TalkBack · FocusGate · Bitwarden",
                    eventText = "Accesibilidad"
                ),
                nowMillis = 100_000L
            )
        )

        assertEquals(
            AccessibilityRouteDecision.Observe("installed_apps"),
            guard.evaluate(
                AccessibilityWindow(
                    packageName = "com.android.settings",
                    className = "com.android.settings.SubSettings",
                    text = "Servicios instalados · TalkBack · FocusGate · Bitwarden",
                    eventText = "Servicios instalados"
                ),
                nowMillis = 101_000L
            )
        )
    }

    @Test
    fun `another accessibility service panel remains editable`() {
        guard.evaluate(accessibilityEntry(), nowMillis = 100_000L)

        assertEquals(
            AccessibilityRouteDecision.Ignore,
            guard.evaluate(
                AccessibilityWindow(
                    packageName = "com.android.settings",
                    className = "com.android.settings.SubSettings",
                    text = "TalkBack · Usar servicio · FocusGate aparece en la navegación anterior",
                    eventText = "TalkBack"
                ),
                nowMillis = 101_000L
            )
        )
    }

    @Test
    fun `application list containing FocusGate is not app info`() {
        assertEquals(
            AccessibilityRouteDecision.Ignore,
            guard.evaluate(
                AccessibilityWindow(
                    packageName = "com.android.settings",
                    className = "com.android.settings.applications.ManageApplications",
                    text = "Aplicaciones · Firefox · FocusGate · Signal",
                    eventText = "Aplicaciones"
                ),
                nowMillis = 100_000L
            )
        )
    }

    @Test
    fun `turn off dialog is blocked in supported languages`() {
        val decision = guard.evaluate(
            AccessibilityWindow(
                packageName = "com.android.settings",
                className = "android.app.AlertDialog",
                text = "¿Desactivar FocusGate?"
            ),
            nowMillis = 1_000L
        )

        assertEquals(
            AccessibilityRouteDecision.Block("¿Desactivar FocusGate?"),
            decision
        )
    }

    @Test
    fun `focusgate app info is blocked without accessibility route prelude`() {
        val decision = guard.evaluate(
            AccessibilityWindow(
                packageName = "com.android.settings",
                className = "com.android.settings.applications.InstalledAppDetails",
                text = "FocusGate"
            ),
            nowMillis = 1_000L
        )

        assertEquals(AccessibilityRouteDecision.Block("FocusGate"), decision)
    }

    @Test
    fun `samsung app info subsettings is blocked for focusgate`() {
        val decision = guard.evaluate(
            AccessibilityWindow(
                packageName = "com.samsung.android.settings",
                className = "com.android.settings.SubSettings",
                text = "Información de la aplicación · FocusGate"
            ),
            nowMillis = 1_000L
        )

        assertEquals(
            AccessibilityRouteDecision.Block("Información de la aplicación · FocusGate"),
            decision
        )
    }

    @Test
    fun `unrelated app info remains available`() {
        assertEquals(
            AccessibilityRouteDecision.Ignore,
            guard.evaluate(
                AccessibilityWindow(
                    packageName = "com.android.settings",
                    className = "com.android.settings.applications.InstalledAppDetails",
                    text = "Reddit"
                ),
                nowMillis = 1_000L
            )
        )
    }

    @Test
    fun `force stop dialog after focusgate app info is blocked`() {
        guard.evaluate(
            AccessibilityWindow(
                packageName = "com.android.settings",
                className = "com.android.settings.applications.InstalledAppDetails",
                text = "FocusGate"
            ),
            nowMillis = 1_000L
        )

        val decision = guard.evaluate(
            AccessibilityWindow(
                packageName = "com.android.settings",
                className = "android.app.AlertDialog",
                text = "¿Forzar detención?"
            ),
            nowMillis = 1_500L
        )

        assertEquals(AccessibilityRouteDecision.Block("¿Forzar detención?"), decision)
    }

    @Test
    fun `dynamic app info content containing FocusGate and force stop is blocked`() {
        val decision = guard.evaluate(
            AccessibilityWindow(
                packageName = "com.android.settings",
                className = "android.widget.FrameLayout",
                text = "FocusGate · Forzar detención · Desinstalar"
            ),
            nowMillis = 1_000L
        )

        assertTrue(decision is AccessibilityRouteDecision.Block)
    }

    @Test
    fun `package installer uninstall confirmation for FocusGate is blocked`() {
        val decision = guard.evaluate(
            AccessibilityWindow(
                packageName = "com.google.android.packageinstaller",
                className = "com.android.packageinstaller.UninstallerActivity",
                text = "¿Quieres desinstalar FocusGate?"
            ),
            nowMillis = 2_000L
        )

        assertEquals(
            AccessibilityRouteDecision.Block("¿Quieres desinstalar FocusGate?"),
            decision
        )
    }

    @Test
    fun `launcher uninstall dialog for FocusGate is blocked`() {
        val decision = guard.evaluate(
            AccessibilityWindow(
                packageName = "com.sec.android.app.launcher",
                className = "android.app.AlertDialog",
                text = "Eliminar aplicación FocusGate"
            ),
            nowMillis = 2_000L
        )

        assertTrue(decision is AccessibilityRouteDecision.Block)
    }

    @Test
    fun `system ui notification surface never inherits generic route labels`() {
        val decision = guard.evaluate(
            AccessibilityWindow(
                packageName = "com.android.systemui",
                className = "com.android.systemui.shade.NotificationShadeWindowView",
                text = "Firefox · FocusGate · Desactivar notificaciones · Forzar detención · Desinstalar"
            ),
            nowMillis = 2_000L
        )

        assertEquals(AccessibilityRouteDecision.Ignore, decision)
    }

    @Test
    fun `explicit system ui turn off dialog remains protected`() {
        val decision = guard.evaluate(
            AccessibilityWindow(
                packageName = "com.android.systemui",
                className = "android.app.AlertDialog",
                text = "¿Desactivar FocusGate?"
            ),
            nowMillis = 2_000L
        )

        assertEquals(
            AccessibilityRouteDecision.Block("¿Desactivar FocusGate?"),
            decision
        )
    }

    @Test
    fun `uninstall confirmation for another app remains available`() {
        val decision = guard.evaluate(
            AccessibilityWindow(
                packageName = "com.google.android.packageinstaller",
                className = "com.android.packageinstaller.UninstallerActivity",
                text = "¿Quieres desinstalar Reddit?"
            ),
            nowMillis = 2_000L
        )

        assertEquals(AccessibilityRouteDecision.Ignore, decision)
    }

    @Test
    fun `throttle rejects only duplicate keys during cooldown`() {
        val throttle = EventThrottle(cooldownMillis = 400L)

        assertTrue(throttle.accept("one", 1_000L))
        assertFalse(throttle.accept("one", 1_399L))
        assertTrue(throttle.accept("two", 1_100L))
        assertTrue(throttle.accept("one", 1_500L))
    }

    private fun accessibilityEntry() = AccessibilityWindow(
        packageName = "com.android.settings",
        className = "SubSettings",
        text = "Accessibility",
        eventText = "Accessibility"
    )

    private fun focusGatePanel() = AccessibilityWindow(
        packageName = "com.android.settings",
        className = "SubSettings",
        text = "FocusGate",
        eventText = "FocusGate"
    )
}
