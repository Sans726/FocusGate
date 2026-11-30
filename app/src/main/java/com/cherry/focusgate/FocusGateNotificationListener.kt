package com.cherry.focusgate

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.cherry.focusgate.core.enforcement.ProtectedApps
import com.cherry.focusgate.data.state.GateStateRefresher

class FocusGateNotificationListener : NotificationListenerService() {
    private val stateReader by lazy { focusGateContainer.enforcementStateReader }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        val packageName = sbn.packageName ?: return

        // Nunca tocar apps esenciales/protegidas.
        if (ProtectedApps.isProtected(packageName)) return

        // La decisión se toma de inmediato. Un estado viejo falla cerrado
        // mientras el refresco ocurre en segundo plano.
        GateStateRefresher.refreshIfStale(this)

        val reinforcedLockout = HighRiskAppLockouts.evaluatePackage(this, packageName)
        if (reinforcedLockout || stateReader.shouldBlock(packageName)) {
            cancelNotification(sbn.key)
            FocusGateNotifications.notifyQuietSummary(this, packageName)
        }
    }
}
