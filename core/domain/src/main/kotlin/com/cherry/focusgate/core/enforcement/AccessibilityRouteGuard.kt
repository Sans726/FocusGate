package com.cherry.focusgate.core.enforcement

data class AccessibilityWindow(
    val packageName: String,
    val className: String,
    val text: String,
    val eventText: String = text
)

sealed interface AccessibilityRouteDecision {
    data object Ignore : AccessibilityRouteDecision
    data class Observe(val step: String) : AccessibilityRouteDecision
    data class Block(val routeText: String) : AccessibilityRouteDecision
}

class AccessibilityRouteGuard {
    private var lastAccessibilityRouteAt = Long.MIN_VALUE
    private var lastInstalledAppsRouteAt = Long.MIN_VALUE
    private var lastFocusGateAppInfoAt = Long.MIN_VALUE

    fun evaluate(
        window: AccessibilityWindow,
        nowMillis: Long,
        allowFocusGateNotificationSettings: Boolean = false
    ): AccessibilityRouteDecision {
        if (!isDefenseSurfacePackage(window.packageName)) {
            return AccessibilityRouteDecision.Ignore
        }

        val normalized = window.text.lowercase()
        val normalizedEventText = window.eventText.lowercase()
        val isSubSettings = window.className.contains("SubSettings")
        val isAppInfoClass = APP_INFO_CLASS_MARKERS.any(window.className::contains)
        val isUninstallClass = UNINSTALL_CLASS_MARKERS.any(window.className::contains)
        val namesFocusGate = FOCUSGATE_LABELS.any(normalized::contains)
        val eventNamesFocusGate = FOCUSGATE_LABELS.any(normalizedEventText::contains)
        val isSettingsPackage = window.packageName in SETTINGS_PACKAGES
        val isInstallerPackage = window.packageName in INSTALLER_PACKAGES
        val isLauncherPackage = window.packageName in LAUNCHER_PACKAGES
        val isSystemUiPackage = window.packageName in SYSTEM_UI_PACKAGES
        val isAdminDetails = window.className.contains("DeviceAdminAdd")
        val isExplicitTurnOffDialog =
            window.className == "android.app.AlertDialog" &&
                namesFocusGate &&
                TURN_OFF_LABELS.any(normalized::contains)

        // SystemUI exposes notifications, quick settings and transient overlays
        // from every foreground app. Those broad surfaces must never inherit the
        // generic Settings/installer rules. Only its explicit FocusGate turn-off
        // confirmation is a protected route.
        if (isSystemUiPackage) {
            return if (isExplicitTurnOffDialog) {
                AccessibilityRouteDecision.Block(
                    window.text.ifBlank { "Desactivar FocusGate" }
                )
            } else {
                AccessibilityRouteDecision.Ignore
            }
        }

        // Ordinary device administration protects Force stop in Settings. Its
        // dedicated removal page must receive the same immediate route defense.
        // Lists of administrators and other apps' details remain usable.
        if (isSettingsPackage && isAdminDetails && namesFocusGate &&
            ADMIN_DEACTIVATION_LABELS.any(normalized::contains)) {
            return AccessibilityRouteDecision.Block(window.text.ifBlank { "Desactivar administrador de FocusGate" })
        }

        val isNotificationSettingsSurface =
            isSettingsPackage && isSubSettings && namesFocusGate &&
                NOTIFICATION_LABELS.any(normalized::contains) &&
                FORCE_STOP_LABELS.none(normalized::contains) &&
                UNINSTALL_LABELS.none(normalized::contains) &&
                TURN_OFF_LABELS.none(normalized::contains)
        if (allowFocusGateNotificationSettings && isNotificationSettingsSurface) {
            return AccessibilityRouteDecision.Ignore
        }

        // Android exposes Force stop from the app-info surface. Accessibility
        // cannot cancel that privileged action after the OS executes it, so the
        // safe boundary is the FocusGate app-info surface itself.
        val isDedicatedFocusGateSurface =
            namesFocusGate && (isAppInfoClass || (isSubSettings && eventNamesFocusGate))
        if (isSettingsPackage && isDedicatedFocusGateSurface) {
            lastFocusGateAppInfoAt = nowMillis
            return AccessibilityRouteDecision.Block(
                window.text.ifBlank { "Información de FocusGate" }
            )
        }

        if (isSettingsPackage && isAppInfoClass && !namesFocusGate) {
            // Visiting another app ends the correlation with FocusGate's
            // confirmation dialog. Its ordinary Force stop button is unrelated.
            lastFocusGateAppInfoAt = Long.MIN_VALUE
            return AccessibilityRouteDecision.Ignore
        }

        val isForceStopSurface =
            isSettingsPackage &&
                window.className.contains("Dialog") &&
                FORCE_STOP_LABELS.any(normalized::contains) &&
                (eventNamesFocusGate ||
                    isInsideWindow(nowMillis, lastFocusGateAppInfoAt, FORCE_STOP_DIALOG_WINDOW_MS))
        if (isForceStopSurface) {
            return AccessibilityRouteDecision.Block(
                window.text.ifBlank { "Forzar detención" }
            )
        }

        val isUninstallSurface =
            (isInstallerPackage || isLauncherPackage || isSettingsPackage) &&
                // Launcher drag targets and shortcut menus also expose Uninstall
                // beside every home icon. Only a confirmation targets this app.
                (!isLauncherPackage || window.className == "android.app.AlertDialog" || isUninstallClass) &&
                (isUninstallClass || UNINSTALL_LABELS.any(normalized::contains)) &&
                namesFocusGate
        if (isUninstallSurface) {
            return AccessibilityRouteDecision.Block(
                window.text.ifBlank { "Desinstalar FocusGate" }
            )
        }

        if (isSubSettings && normalizedEventText in ACCESSIBILITY_LABELS) {
            lastAccessibilityRouteAt = nowMillis
            return AccessibilityRouteDecision.Observe("accessibility")
        }

        if (
            isSubSettings &&
            normalizedEventText in INSTALLED_APPS_LABELS &&
            isInsideWindow(nowMillis, lastAccessibilityRouteAt, INSTALLED_APPS_WINDOW_MS)
        ) {
            lastInstalledAppsRouteAt = nowMillis
            return AccessibilityRouteDecision.Observe("installed_apps")
        }

        val cameFromAccessibilityRoute =
            isInsideWindow(nowMillis, lastAccessibilityRouteAt, PANEL_WINDOW_MS) ||
                isInsideWindow(nowMillis, lastInstalledAppsRouteAt, PANEL_WINDOW_MS)
        val isFocusGatePanel =
            isSubSettings && eventNamesFocusGate && cameFromAccessibilityRoute
        val isTurnOffDialog = isSettingsPackage && isExplicitTurnOffDialog

        return if (isFocusGatePanel || isTurnOffDialog) {
            AccessibilityRouteDecision.Block(
                window.text.ifBlank { "FocusGate Accessibility" }
            )
        } else {
            AccessibilityRouteDecision.Ignore
        }
    }

    companion object {
        const val INSTALLED_APPS_WINDOW_MS = 45_000L
        const val PANEL_WINDOW_MS = 75_000L
        const val FORCE_STOP_DIALOG_WINDOW_MS = 30_000L

        private val SETTINGS_PACKAGES = setOf(
            "com.android.settings",
            "com.android.settings.intelligence",
            "com.samsung.android.settings",
            "com.samsung.accessibility",
            "com.miui.securitycenter",
            "com.coloros.safecenter",
            "com.oplus.safecenter",
            "com.huawei.systemmanager"
        )
        private val INSTALLER_PACKAGES = setOf(
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.samsung.android.packageinstaller",
            "com.miui.packageinstaller",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller"
        )
        private val SYSTEM_UI_PACKAGES = setOf(
            "com.android.systemui"
        )
        private val LAUNCHER_PACKAGES = setOf(
            "com.sec.android.app.launcher",
            "com.google.android.apps.nexuslauncher"
        )
        val ACCESSIBILITY_LABELS = setOf("accessibility", "accesibilidad")
        val INSTALLED_APPS_LABELS = setOf(
            "installed apps",
            "apps instaladas",
            "aplicaciones instaladas",
            "servicios instalados"
        )
        val TURN_OFF_LABELS = setOf("turn off", "desactivar", "apagar", "inhabilitar")
        private val ADMIN_DEACTIVATION_LABELS = setOf("deactivate", "desactivar", "inhabilitar")
        val FORCE_STOP_LABELS = setOf(
            "force stop",
            "forzar detención",
            "forzar detencion",
            "forzar cierre",
            "detener aplicación",
            "detener aplicacion"
        )
        val UNINSTALL_LABELS = setOf(
            "uninstall",
            "desinstalar",
            "remove app",
            "eliminar aplicación",
            "eliminar aplicacion"
        )
        val NOTIFICATION_LABELS = setOf(
            "notifications",
            "notification categories",
            "app notifications",
            "notificaciones",
            "categorías de notificación",
            "categorias de notificacion"
        )
        val FOCUSGATE_LABELS = setOf("focusgate", "focus gate")
        val APP_INFO_CLASS_MARKERS = setOf(
            "InstalledAppDetails",
            "AppInfoDashboard",
            "AppDetails"
        )
        val UNINSTALL_CLASS_MARKERS = setOf(
            "UninstallerActivity",
            "UninstallActivity",
            "PackageInstallerActivity",
            "UninstallAlertDialogFragment"
        )

        fun isDefenseSurfacePackage(packageName: String): Boolean =
            packageName in SETTINGS_PACKAGES ||
                packageName in INSTALLER_PACKAGES ||
                packageName in SYSTEM_UI_PACKAGES ||
                packageName in LAUNCHER_PACKAGES

        private fun isInsideWindow(nowMillis: Long, sinceMillis: Long, windowMillis: Long): Boolean =
            sinceMillis != Long.MIN_VALUE &&
                nowMillis >= sinceMillis &&
                nowMillis - sinceMillis < windowMillis
    }
}

class EventThrottle(
    private val cooldownMillis: Long
) {
    private var lastKey: String? = null
    private var lastAcceptedAt: Long = Long.MIN_VALUE

    fun accept(key: String, nowMillis: Long): Boolean {
        val isDuplicateInsideWindow =
            lastKey == key && nowMillis - lastAcceptedAt < cooldownMillis
        if (isDuplicateInsideWindow) return false

        lastKey = key
        lastAcceptedAt = nowMillis
        return true
    }
}
