package com.cherry.focusgate

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.PowerManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.lang.ref.WeakReference
import com.cherry.focusgate.core.enforcement.AccessibilityRouteDecision
import com.cherry.focusgate.core.enforcement.AccessibilityRouteGuard
import com.cherry.focusgate.core.enforcement.AccessibilityWindow
import com.cherry.focusgate.core.enforcement.EventThrottle
import com.cherry.focusgate.core.storage.AuthStore
import com.cherry.focusgate.core.storage.GateStateStore
import com.cherry.focusgate.data.state.GateStateRefresher
import com.cherry.focusgate.platform.enforcement.BlockScreenLauncher
import com.cherry.focusgate.platform.enforcement.ForegroundMaintenance
import com.cherry.focusgate.narrative.NarrativeTelemetryStore
import com.cherry.focusgate.core.storage.BlockedAppDescription

class FocusGateAccessibilityService : AccessibilityService() {
    private val routeGuard = AccessibilityRouteGuard()
    private val wrongRouteLogThrottle = EventThrottle(WRONG_ROUTE_LOG_COOLDOWN_MS)
    private val blockedAppThrottle = EventThrottle(BLOCKED_APP_COOLDOWN_MS)
    private val stateReader by lazy { focusGateContainer.enforcementStateReader }
    private val blockScreenLauncher by lazy { BlockScreenLauncher(this) }
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastForegroundPackage: String? = null
    private var nextNightRefreshElapsed = 0L
    private val foregroundMaintenance by lazy {
        ForegroundMaintenance(
            refreshIfOlderThan = { maxAge ->
                if (GateStateStore.currentSchedule(this).enabled) {
                    GateStateRefresher.refreshIfStale(this, maxAge)
                }
            },
            enforce = ::enforceCurrentForeground
        )
    }
    private val maintenanceTicker = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            if (now >= nextNightRefreshElapsed) {
                NightModeController.refresh(this@FocusGateAccessibilityService)
                nextNightRefreshElapsed = now + NIGHT_MODE_REFRESH_MS
            }
            val power = getSystemService(POWER_SERVICE) as PowerManager
            if (power.isInteractive) foregroundMaintenance.tick()
            mainHandler.postDelayed(this, ForegroundMaintenance.INTERVAL_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeService = WeakReference(this)
        AuthStore.init(this)
        BankingPauseReconciler.reconcile(this, accessibilityArmed = true)
        updateObservationScope()
        NightModeController.refresh(this)
        NightModeController.scheduleNextBoundary(this)
        ScheduleBoundaryScheduler.scheduleNext(this)
        mainHandler.removeCallbacks(maintenanceTicker)
        mainHandler.postDelayed(maintenanceTicker, ForegroundMaintenance.INTERVAL_MS)
    }

    private fun updateObservationScope() {
        val currentInfo = serviceInfo ?: return

        // A null package filter is Android's supported global observation mode.
        // Content is traversed only for the narrow system surfaces protected by
        // AccessibilityRouteGuard; normal apps expose only their package name.
        currentInfo.packageNames = null
        currentInfo.eventTypes =
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                AccessibilityEvent.TYPE_WINDOWS_CHANGED
        currentInfo.flags = currentInfo.flags or
            AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
            AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        currentInfo.notificationTimeout = 0L
        serviceInfo = currentInfo
        Log.i(TAG, "observation_scope_updated mode=global content=defense_surfaces_only")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (event.eventType !in OBSERVED_EVENT_TYPES) return

        val packageName = event.packageName?.toString() ?: return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            lastForegroundPackage = packageName
        }

        if (
            AccessibilityRouteGuard.isDefenseSurfacePackage(packageName) &&
            guardWrongAccessibilityRoute(event, packageName)
        ) return

        // Content changes are needed to catch dialogs that reuse an existing
        // Settings/installer window. App enforcement itself remains transition-only.
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        AuthStore.init(this)
        val now = System.currentTimeMillis()
        HighRiskAppLockouts.recordForegroundWindow(this, packageName, now)
        NightModeController.refresh(this, now)
        enforcePackage(packageName, now, recordTelemetry = true)
    }

    private fun enforceCurrentForeground() {
        val packageName = rootInActiveWindow?.packageName?.toString()
            ?: lastForegroundPackage
            ?: return
        if (packageName == this.packageName) return

        lastForegroundPackage = packageName
        enforcePackage(packageName, System.currentTimeMillis(), recordTelemetry = false)
    }

    private fun enforcePackage(
        packageName: String,
        now: Long,
        recordTelemetry: Boolean
    ) {
        if (packageName == this.packageName) return

        if (
            recordTelemetry &&
            GateStateStore.categoryForPackage(this, packageName) != null
        ) {
            NarrativeTelemetryStore.recordObservedWindow(this, packageName, now)
        }

        // La política local decide de inmediato y falla cerrada si el estado
        // está viejo; el refresco nunca retrasa la decisión de seguridad.
        GateStateRefresher.refreshIfStale(this)
        val reinforcedLockout = HighRiskAppLockouts.evaluatePackage(this, packageName, now)
        if (!reinforcedLockout && !stateReader.shouldBlock(packageName)) return

        if (!blockedAppThrottle.accept(packageName, now)) return
        blockScreenLauncher.launchBlockedApp(
            description = if (reinforcedLockout || HighRiskAppLockouts.isBlocked(this, packageName, now)) {
                BlockedAppDescription(
                    appName = GateStateStore.appNameForPackage(this, packageName),
                    categoryName = "Bloqueo reforzado",
                    packageName = packageName
                )
            } else stateReader.describeBlockedApp(packageName),
            shouldStillBlock = {
                HighRiskAppLockouts.isBlocked(this, packageName) || stateReader.shouldBlock(packageName)
            },
            onConfirmed = {
                val policy = GateStateStore.currentPolicyState(this)
                Log.i(TAG, "app_block_confirmed package=$packageName mode=${policy.mode.wireValue} " +
                    "freshness=${policy.freshness} schedule=${policy.schedule.enabled} " +
                    "revision=${policy.scheduleRevision} grant_revision=${policy.scheduleAccessLease.revision} " +
                    "grant_remaining=${(policy.scheduleAccessLease.expiresAtEpochSeconds - policy.nowEpochSeconds).coerceAtLeast(0)} " +
                    "reinforced=${HighRiskAppLockouts.isBlocked(this, packageName)}")
                NarrativeTelemetryStore.recordBlockedAttempt(this, packageName, now)
            }
        )
        // The block surface will report its own window transition. Clearing
        // this prevents the maintenance ticker from relaunching it repeatedly.
        lastForegroundPackage = null
    }

    private fun guardWrongAccessibilityRoute(
        event: AccessibilityEvent,
        packageName: String
    ): Boolean {
        val eventText = collectEventText(event)
        val surfaceText = collectDefenseSurfaceText(event, packageName)
        val decision = routeGuard.evaluate(
            window = AccessibilityWindow(
                packageName = packageName,
                className = event.className?.toString().orEmpty(),
                text = surfaceText,
                eventText = eventText
            ),
            nowMillis = System.currentTimeMillis(),
            allowFocusGateNotificationSettings =
                NotificationPermissionFlowStore.isSettingsCorridorOpen(this)
        )

        return when (decision) {
            AccessibilityRouteDecision.Ignore -> false
            is AccessibilityRouteDecision.Observe -> {
                Log.w(TAG, "wrong_route_seen step=${decision.step}")
                false
            }
            is AccessibilityRouteDecision.Block -> {
                val now = System.currentTimeMillis()
                if (wrongRouteLogThrottle.accept(WRONG_ROUTE_KEY, now)) {
                    Log.w(
                        TAG,
                        "wrong_route_blocked package=$packageName"
                    )
                }
                blockScreenLauncher.launchWrongRoute(packageName)
                true
            }
        }
    }

    private fun collectDefenseSurfaceText(
        event: AccessibilityEvent,
        eventPackageName: String
    ): String {
        val fragments = linkedSetOf<String>()
        fun add(value: CharSequence?) {
            value?.toString()?.trim()?.takeIf(String::isNotBlank)?.let(fragments::add)
        }

        event.text?.forEach(::add)
        add(event.contentDescription)

        val queue = ArrayDeque<AccessibilityNodeInfo>()
        fun enqueueIfSamePackage(node: AccessibilityNodeInfo?) {
            node?.takeIf { it.packageName?.toString() == eventPackageName }
                ?.let(queue::addLast)
        }
        enqueueIfSamePackage(event.source)
        enqueueIfSamePackage(rootInActiveWindow)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_DEFENSE_NODES) {
            val node = queue.removeFirst()
            visited++
            add(node.text)
            add(node.contentDescription)
            for (index in 0 until node.childCount) {
                enqueueIfSamePackage(node.getChild(index))
            }
        }
        return fragments.joinToString(" | ").take(MAX_DEFENSE_TEXT_LENGTH)
    }

    private fun collectEventText(event: AccessibilityEvent): String =
        buildList {
            event.text.map(CharSequence::toString)
                .map(String::trim)
                .filter(String::isNotBlank)
                .let(::addAll)
            event.contentDescription?.toString()?.trim()
                ?.takeIf(String::isNotBlank)
                ?.let(::add)
        }.distinct().joinToString(" | ").take(MAX_DEFENSE_TEXT_LENGTH)

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        if (activeService?.get() === this) activeService = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var activeService: WeakReference<FocusGateAccessibilityService>? = null

        /** Uses Android's supported self-disable path; rearming remains user-controlled. */
        fun requestAuthorizedPause(): Boolean {
            val service = activeService?.get() ?: return false
            service.mainHandler.post {
                Log.i(TAG, "authorized_banking_pause_requested")
                service.disableSelf()
            }
            return true
        }

        /**
         * Called by the schedule boundary alarm and by maintenance ticks. If the
         * user kept a now-forbidden app open, it is blocked without waiting for
         * another window transition.
         */
        fun enforceForegroundNow() {
            val service = activeService?.get() ?: return
            service.mainHandler.post { service.enforceCurrentForeground() }
        }

        const val TAG = "FocusGateEyes"
        const val WRONG_ROUTE_KEY = "accessibility-route"
        const val WRONG_ROUTE_LOG_COOLDOWN_MS = 1_200L
        const val BLOCKED_APP_COOLDOWN_MS = 400L
        const val NIGHT_MODE_REFRESH_MS = 30_000L
        const val MAX_DEFENSE_NODES = 120
        const val MAX_DEFENSE_TEXT_LENGTH = 12_000
        val OBSERVED_EVENT_TYPES = setOf(
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_WINDOWS_CHANGED
        )
    }
}
