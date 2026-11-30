package com.cherry.focusgate.core.enforcement

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectedAppsTest {
    @Test
    fun `FocusGate and essential access apps remain protected`() {
        listOf(
            "com.cherry.focusgate",
            "com.android.settings",
            "com.samsung.accessibility",
            "com.android.systemui",
            "com.android.phone",
            "com.tailscale.ipn",
            "com.x8bit.bitwarden"
        ).forEach { packageName ->
            assertTrue(ProtectedApps.isProtected(packageName))
        }
    }

    @Test
    fun `ordinary selectable apps are not protected`() {
        listOf(
            "com.instagram.android",
            "com.netflix.mediaclient",
            "com.spotify.music"
        ).forEach { packageName ->
            assertFalse(ProtectedApps.isProtected(packageName))
        }
    }

    @Test
    fun `defense surfaces include settings installers and system dialogs`() {
        assertTrue(AccessibilityRouteGuard.isDefenseSurfacePackage("com.android.settings"))
        assertTrue(AccessibilityRouteGuard.isDefenseSurfacePackage("com.google.android.packageinstaller"))
        assertTrue(AccessibilityRouteGuard.isDefenseSurfacePackage("com.android.systemui"))
        assertFalse(AccessibilityRouteGuard.isDefenseSurfacePackage("com.nu.production"))
        assertFalse(AccessibilityRouteGuard.isDefenseSurfacePackage("com.reddit.frontpage"))
    }
}
