package com.cherry.focusgate

import android.app.Instrumentation
import android.app.UiAutomation
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.os.Build
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import android.provider.Settings
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowInsets
import android.graphics.Rect
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.presentation.schedule.WeeklyScheduleViewModel
import android.view.accessibility.AccessibilityNodeInfo
import java.io.File
import com.cherry.focusgate.core.enforcement.GatePolicy
import com.cherry.focusgate.core.enforcement.SchedulePolicy
import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import com.cherry.focusgate.core.model.ScheduleAccessLease
import com.cherry.focusgate.core.enforcement.GateStateFreshness
import com.cherry.focusgate.core.storage.AndroidScheduleStorage
import com.cherry.focusgate.core.storage.GateStateStore
import com.cherry.focusgate.core.storage.SchedulePreferences
import java.time.Instant
import java.time.ZoneId

/** Runs only in the isolated validation application, with entirely synthetic leases. */
class ScheduleDeviceChecks : Instrumentation() {
    private var uiOnly = false
    private var passOnly = false
    private var syncOnly = false
    private var leaseOnly = false
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        uiOnly = arguments?.getString("checks") == "ui"
        passOnly = arguments?.getString("checks") == "pass"
        syncOnly = arguments?.getString("checks") == "sync"
        leaseOnly = arguments?.getString("checks") == "lease"
        start()
    }

    override fun onStart() {
        val report = Bundle()
        try {
            check(targetContext.packageName == "com.cherry.focusgate.validation") {
                "Refusing to inject test state into a production installation"
            }
            if (leaseOnly) runLeaseChecks() else if (syncOnly) runSyncChecks() else if (passOnly) runPassChecks() else runChecks()
            report.putString("stream", "\nAll isolated schedule device checks passed.\n")
            finish(RESULT_OK, report)
        } catch (error: Throwable) {
            val diagnostic = runCatching {
                val automation = getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
                val root = automation.rootInActiveWindow
                if (targetContext.packageName == "com.cherry.focusgate.validation" &&
                    root?.packageName == targetContext.packageName) {
                    automation.takeScreenshot()?.let { bitmap ->
                        File(targetContext.filesDir, "failure-screen.png").outputStream().use {
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                        }
                        bitmap.recycle()
                    }
                    val nodes = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
                    buildString {
                        var count = 0
                        while (nodes.isNotEmpty() && count++ < 150) {
                            val node = nodes.removeFirst()
                            appendLine("${node.className}: ${node.text} | ${node.contentDescription}")
                            for (index in 0 until node.childCount) node.getChild(index)?.let(nodes::addLast)
                        }
                    }
                } else ""
            }.getOrDefault("")
            report.putString("stream", "\nFAILED: ${error.stackTraceToString()}\n$diagnostic")
            finish(RESULT_CANCELED, report)
        }
    }

    private fun runSyncChecks() {
        val day = Instant.ofEpochSecond(now()).atZone(ZoneId.of(SchedulePolicy.TIME_ZONE)).dayOfWeek.value
        val schedule = WeeklySchedule(true, listOf(ScheduleWindow("remote", day, 0, 1440, setOf("streaming"))))
        fun remote(value: WeeklySchedule, revision: Long) = GateStateStore.saveRemoteState(targetContext,
            RemoteFocusState(ok = true, mode = "locked", serverNowEpochSeconds = now(),
                score = 100, title = "fixture", profile = "fixture", weeklyScheduleSupported = true,
                weeklySchedule = value, weeklyScheduleRevision = revision))
        GateStateStore.setPackageEnabled(targetContext, FocusCategory.STREAMING, PROBE, true)
        remote(schedule.copy(enabled = false), 1)
        check(GateStateStore.shouldBlockPackage(targetContext, PROBE))
        remote(schedule, 2)
        check(SchedulePreferences.load(targetContext) == schedule)
        check(!GateStateStore.shouldBlockPackage(targetContext, PROBE))
        // An old poll cannot undo a newer administrative receipt.
        remote(schedule.copy(enabled = false), 1)
        check(SchedulePreferences.load(targetContext) == schedule)
        check(!GateStateStore.shouldBlockPackage(targetContext, PROBE))
        check(!AndroidScheduleStorage(targetContext).canChange(schedule, schedule.copy(windows =
            schedule.windows.map { it.copy(allowedCategoryIds = setOf("streaming", "gaming")) })).allowed)
        remote(WeeklySchedule.EnabledButClosed, 3)
        check(GateStateStore.shouldBlockPackage(targetContext, PROBE))
        ScheduleBoundaryScheduler.cancel(targetContext)
    }

    private fun connectIsolatedService(): UiAutomation {
        // Keep the real FocusGate Accessibility service running alongside this one.
        val automation = getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        // am instrument restarts the target process. Rebind only our test service
        // after that restart, preserving every service already enabled by the user.
        val testService = "${targetContext.packageName}/com.cherry.focusgate.FocusGateAccessibilityService"
        val services = Settings.Secure.getString(targetContext.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val others = services.split(':').filter { it.isNotBlank() && it != testService }.joinToString(":")
        fun shell(command: String) {
            ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command)).use {
                it.readBytes()
            }
        }
        // UiAutomation passes argv directly; shell quote characters would become
        // part of the component name. Android component IDs contain no spaces.
        if (others.isBlank()) shell("settings delete secure enabled_accessibility_services")
        else shell("settings put secure enabled_accessibility_services $others")
        SystemClock.sleep(1500)
        shell("appops set ${targetContext.packageName} ACCESS_RESTRICTED_SETTINGS allow")
        shell("settings put secure enabled_accessibility_services ${(others + ":" + testService).trim(':')}")
        shell("settings put secure accessibility_enabled 1")
        val activeField = FocusGateAccessibilityService::class.java.getDeclaredField("activeService")
            .apply { isAccessible = true }
        val bindDeadline = SystemClock.elapsedRealtime() + 10_000L
        fun serviceConnected() = (activeField.get(null) as? java.lang.ref.WeakReference<*>)?.get() != null
        while (!serviceConnected() && SystemClock.elapsedRealtime() < bindDeadline) SystemClock.sleep(100)
        check(serviceConnected()) { "The isolated Accessibility service did not bind" }
        return automation
    }

    private fun runLeaseChecks() {
        val automation = connectIsolatedService()
        val current = now()
        val day = Instant.ofEpochSecond(current).atZone(ZoneId.of(SchedulePolicy.TIME_ZONE)).dayOfWeek.value
        val schedule = WeeklySchedule(true, listOf(ScheduleWindow("social", day, 0, 1440, setOf("social"))))
        val expiry = current + 24
        GateStateStore.setPackageEnabled(targetContext, FocusCategory.SOCIAL, PROBE, true)
        val confirmed = RemoteFocusState(ok = true, mode = "locked",
            serverNowEpochSeconds = current - 16, score = 100, title = "fixture", profile = "fixture",
            weeklyScheduleSupported = true, weeklySchedule = schedule, weeklyScheduleRevision = 10,
            scheduleAccessLease = ScheduleAccessLease(setOf("social"), expiry, 10),
            requestStartedElapsedMillis = SystemClock.elapsedRealtime() - 16_000)
        GateStateStore.saveRemoteState(targetContext, confirmed)
        GateStateStore.saveRemoteState(targetContext, confirmed.copy(weeklyScheduleRevision = 9,
            scheduleAccessLease = ScheduleAccessLease(), serverNowEpochSeconds = 0))
        check(GateStateStore.currentPolicyState(targetContext).scheduleAccessLease == confirmed.scheduleAccessLease)
        check(GateStateStore.currentPolicyState(targetContext).freshness == GateStateFreshness.STALE)
        check(GateStateStore.authoritativeNowEpochSeconds(targetContext) >= current)
        check(!GateStateStore.shouldBlockPackage(targetContext, PROBE))
        targetContext.startActivity(Intent().setClassName(PROBE, "$PROBE.ProbeActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        val launchDeadline = SystemClock.elapsedRealtime() + 5000
        while (automation.rootInActiveWindow?.packageName?.toString() != PROBE &&
            SystemClock.elapsedRealtime() < launchDeadline) SystemClock.sleep(100)
        val stableUntil = SystemClock.elapsedRealtime() + 16_000
        while (SystemClock.elapsedRealtime() < stableUntil) {
            val foreground = automation.rootInActiveWindow?.packageName?.toString()
            // Android may briefly expose no root or a transient SystemUI surface
            // without moving the app task. Neither is a block screen.
            check(foreground == null || foreground == PROBE || foreground == "com.android.systemui") {
                "Social probe left foreground: actual=$foreground blocked=${GateStateStore.shouldBlockPackage(targetContext, PROBE)}"
            }
            check(!GateStateStore.shouldBlockPackage(targetContext, PROBE))
            SystemClock.sleep(300)
        }
        // No network refresh or transition: the authoritative expiry must evict
        // an already-open Social app despite the full-day local window.
        while (now() <= expiry + 4 && automation.rootInActiveWindow?.packageName?.toString() == PROBE) {
            SystemClock.sleep(200)
        }
        check(GateStateStore.shouldBlockPackage(targetContext, PROBE))
        check(automation.rootInActiveWindow?.packageName?.toString() == targetContext.packageName) {
            "The foreground app was not blocked at the server grant deadline"
        }
        ScheduleBoundaryScheduler.cancel(targetContext)
    }

    private fun runChecks() {
        val automation = connectIsolatedService()
        val storage = AndroidScheduleStorage(targetContext)
        GateStateStore.setPackageEnabled(targetContext, FocusCategory.STREAMING, PROBE, true)

        fun remote(open: Boolean = false, expires: Long = now() + 120) {
            GateStateStore.saveRemoteState(targetContext, RemoteFocusState(
                ok = true, mode = if (open) "open" else "locked",
                categories = if (open) GatePolicy.ALL_PASS_CATEGORY_IDS.toList() else emptyList(),
                serverNowEpochSeconds = now(), passExpiresAtEpochSeconds = if (open) expires else 0,
                score = 100, title = "Local validation", profile = "fixture"
            ))
        }

        fun save(schedule: WeeklySchedule) {
            remote(open = true)
            storage.save(schedule)
            remote()
            ScheduleBoundaryScheduler.scheduleNext(targetContext)
        }

        fun foreground() = automation.rootInActiveWindow?.packageName?.toString()
        fun waitFor(packageName: String, milliseconds: Long = 5000) {
            val end = SystemClock.elapsedRealtime() + milliseconds
            while (SystemClock.elapsedRealtime() < end && foreground() != packageName) {
                SystemClock.sleep(100)
            }
            check(foreground() == packageName) { "Expected $packageName, got ${foreground()}" }
        }
        fun probe() {
            val intent = targetContext.packageManager.getLaunchIntentForPackage(PROBE)
                ?: error("Install the inert schedule probe first")
            targetContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            waitFor(PROBE)
        }
        fun passed(message: String) {
            sendStatus(0, Bundle().apply { putString("stream", "\nPASS: $message\n") })
        }

        if (!uiOnly) {
        val zone = ZoneId.of(SchedulePolicy.TIME_ZONE)
        val current = Instant.ofEpochSecond(now()).atZone(zone)
        val startMinute = current.hour * 60 + current.minute
        val endMinute = startMinute + 1
        val schedule = WeeklySchedule(true, listOf(ScheduleWindow(
            "boundary", current.dayOfWeek.value, startMinute, endMinute,
            setOf(FocusCategory.STREAMING.id)
        )))
        save(schedule)
        SystemClock.sleep(1500)
        check(!GateStateStore.shouldBlockPackage(targetContext, PROBE))
        check(!GateStateStore.canChangeAppRule(targetContext, FocusCategory.STREAMING, null))
        probe()
        passed("allowed window opens probe; it does not authorize removing its app rule")

        // Hold the same Activity across the boundary, without window transitions.
        val boundary = storage.evaluation().nextBoundaryEpochSeconds
        while (now() <= boundary + 3) {
            remote()
            SystemClock.sleep(1000)
        }
        waitFor(targetContext.packageName)
        check(GateStateStore.shouldBlockPackage(targetContext, PROBE))
        passed("an already-open app is blocked at its real minute boundary")

        remote(open = true, expires = now() + 6)
        probe()
        SystemClock.sleep(2000)
        check(foreground() == PROBE)
        passed("a synthetic pass opens the probe outside every window")
        SystemClock.sleep(6500)
        waitFor(targetContext.packageName)
        passed("the pass expires and the app is blocked without reopening it")

        val day = Instant.ofEpochSecond(now()).atZone(zone).dayOfWeek.value
        save(WeeklySchedule(true, listOf(ScheduleWindow(
            "full-day", day, 0, 1440, setOf(FocusCategory.STREAMING.id)
        ))))
        probe()
        // No synthetic refresh: prove the local schedule cannot outlive freshness.
        SystemClock.sleep(14_000)
        waitFor(targetContext.packageName)
        passed("a stale snapshot closes a scheduled foreground app")
        }
        storage.save(WeeklySchedule.Disabled)
        ScheduleBoundaryScheduler.cancel(targetContext)

        fun screenshot(name: String) {
            val bitmap = automation.takeScreenshot() ?: error("Could not capture the schedule scene")
            File(targetContext.filesDir, name).outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            bitmap.recycle()
        }
        fun find(text: String): AccessibilityNodeInfo? {
            val root = automation.rootInActiveWindow ?: return null
            check(root.packageName == targetContext.packageName)
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            queue.add(root)
            while (queue.isNotEmpty()) {
                val node = queue.removeFirst()
                if (node.text?.contains(text) == true || node.contentDescription?.contains(text) == true) return node
                for (index in 0 until node.childCount) node.getChild(index)?.let(queue::addLast)
            }
            return null
        }
        fun click(text: String) {
            var node = find(text) ?: error("Missing schedule control: $text")
            while (!node.isClickable) node = node.parent ?: error("Control is not clickable: $text")
            check(node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            SystemClock.sleep(800)
        }
        val scheduleActivity = startActivitySync(Intent(targetContext, WeeklyScheduleActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as WeeklyScheduleActivity
        SystemClock.sleep(1500)
        waitFor(targetContext.packageName)
        check(find("CÓMO SE ABRE") == null)
        click("Añadir franja a")
        check(find("NUEVA FRANJA") != null)
        lateinit var scheduleModel: WeeklyScheduleViewModel
        runOnMainSync {
            scheduleModel = ViewModelProvider(scheduleActivity)[WeeklyScheduleViewModel::class.java]
        }
        val initialStart = scheduleModel.state.value.editor!!.startText
        check(find("DESDE: horas")!!.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))
        SystemClock.sleep(500)
        check(scheduleModel.state.value.editor!!.startText != initialStart)
        val hourChanged = scheduleModel.state.value.editor!!.startText
        check(find("DESDE: minutos")!!.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))
        SystemClock.sleep(500)
        check(scheduleModel.state.value.editor!!.startText != hourChanged)

        val hourBounds = Rect()
        find("DESDE: horas")!!.getBoundsInScreen(hourBounds)
        val tapAt = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(tapAt, SystemClock.uptimeMillis(), action,
                hourBounds.centerX().toFloat(), hourBounds.centerY().toFloat(), 0)
            sendPointerSync(event)
            event.recycle()
        }
        SystemClock.sleep(300)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            check(!scheduleActivity.window.decorView.rootWindowInsets.isVisible(WindowInsets.Type.ime()))
        }

        // Exercise the actual touch wheel inside its vertically scrolling sheet.
        val minuteBounds = Rect()
        find("HASTA: minutos")!!.getBoundsInScreen(minuteBounds)
        val initialEnd = scheduleModel.state.value.editor!!.endText
        val downAt = SystemClock.uptimeMillis()
        val fromY = minuteBounds.centerY() + minuteBounds.height() / 4f
        for (step in 0..6) {
            val action = when (step) {
                0 -> MotionEvent.ACTION_DOWN
                6 -> MotionEvent.ACTION_UP
                else -> MotionEvent.ACTION_MOVE
            }
            val event = MotionEvent.obtain(downAt, SystemClock.uptimeMillis(), action,
                minuteBounds.centerX().toFloat(), fromY - step * minuteBounds.height() / 12f, 0)
            sendPointerSync(event)
            event.recycle()
            SystemClock.sleep(35)
        }
        SystemClock.sleep(1000)
        check(scheduleModel.state.value.editor!!.endText != initialEnd)
        val chosen = scheduleModel.state.value.editor!!
        screenshot("schedule-editor.png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            check(!scheduleActivity.window.decorView.rootWindowInsets.isVisible(WindowInsets.Type.ime()))
        }
        try {
            automation.setRotation(UiAutomation.ROTATION_FREEZE_90)
            SystemClock.sleep(2000)
            check(scheduleModel.state.value.editor == chosen)
            screenshot("schedule-editor-landscape.png")
            automation.setRotation(UiAutomation.ROTATION_FREEZE_0)
            SystemClock.sleep(2000)
            check(scheduleModel.state.value.editor == chosen)
        } finally {
            automation.setRotation(UiAutomation.ROTATION_UNFREEZE)
        }
        passed("native time wheels scroll without typing or an IME and retain selection on rotation")
        click("Guardar franja")
        check(find("BORRADOR") != null)
        screenshot("schedule-validation.png")
        try {
            check(automation.setRotation(UiAutomation.ROTATION_FREEZE_90))
            SystemClock.sleep(2000)
            check(find("BORRADOR") != null)
            screenshot("schedule-landscape.png")
            check(automation.setRotation(UiAutomation.ROTATION_FREEZE_0))
            SystemClock.sleep(2000)
            check(find("BORRADOR") != null)
        } finally {
            automation.setRotation(UiAutomation.ROTATION_UNFREEZE)
        }
        passed("the weekly draft survives device rotation in both directions")
        sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        SystemClock.sleep(800)
        check(find("¿Salir sin guardar?") != null)
        click("Seguir editando")
        check(find("BORRADOR") != null)
        click("Descartar")
        check(find("¿Descartar el borrador?") != null)
        click("Descartar cambios")
        check(find("BORRADOR") == null)
        check(storage.load() == WeeklySchedule.Disabled)
        passed("Back confirms unsaved changes; discard never saves the draft")

        for (theme in FocusGateThemeId.entries) {
            FocusGateThemeStore.writeCurrent(targetContext, theme)
            val activity = startActivitySync(Intent(targetContext, WeeklyScheduleActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            SystemClock.sleep(1000)
            check(find("Franjas de uso permitido") != null)
            screenshot("schedule-${theme.name.lowercase()}.png")
            click("Añadir franja a")
            check(find("DESDE: horas") != null && find("HASTA: minutos") != null)
            screenshot("schedule-editor-${theme.name.lowercase()}.png")
            runOnMainSync { activity.finish() }
        }
        passed("the schedule scene renders in all five product themes")
    }

    private fun runPassChecks() {
        val automation = getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        val activity = startActivitySync(Intent().setClassName(targetContext.packageName,
            "com.cherry.focusgate.PassChronographTestActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        SystemClock.sleep(1800)
        fun find(text: String): AccessibilityNodeInfo? {
            val root = automation.rootInActiveWindow ?: return null
            check(root.packageName == targetContext.packageName)
            val queue = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
            while (queue.isNotEmpty()) {
                val node = queue.removeFirst()
                if (node.text?.contains(text) == true || node.contentDescription?.contains(text) == true) return node
                for (i in 0 until node.childCount) node.getChild(i)?.let(queue::addLast)
            }
            return null
        }
        fun dial() = find("Duración del pass") ?: error("Missing long pass dial")
        fun selectedMinutes(): Int {
            val state = activity.javaClass.getMethod("getMinutes").invoke(activity)
                as androidx.compose.runtime.MutableIntState
            return state.intValue
        }
        check(dial().rangeInfo.max > 900)
        val progress = Bundle().apply {
            putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, 900f)
        }
        check(dial().performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id, progress))
        SystemClock.sleep(500)
        check(selectedMinutes() == 900)
        val bounds = Rect().also { dial().getBoundsInScreen(it) }
        val at = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(at, SystemClock.uptimeMillis(), action,
                bounds.left + bounds.width() * 0.12f, bounds.exactCenterY(), 0)
            sendPointerSync(event)
            event.recycle()
        }
        SystemClock.sleep(600)
        check(selectedMinutes() in 715..725) { "Dial still capped at six hours: ${selectedMinutes()}" }
        fun click(text: String) {
            var node = find(text) ?: error("Missing $text")
            while (!node.isClickable) node = node.parent ?: error("Not clickable: $text")
            check(node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            SystemClock.sleep(700)
        }
        click("Hasta las 22:00 de hoy")
        click("Confirmar sello largo")
        val until = activity.javaClass.getMethod("getUntilCutoff").invoke(activity)
            as androidx.compose.runtime.MutableState<*>
        check(until.value == true)
        val bitmap = automation.takeScreenshot() ?: error("Missing pass screenshot")
        File(targetContext.filesDir, "pass-weekend-long.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
        sendStatus(0, Bundle().apply { putString("stream",
            "\nPASS: weekend dial selects 12 and 15 hours and confirms only until tonight; no real pass requested\n") })
        runOnMainSync { activity.finish() }
    }

    private fun now() = System.currentTimeMillis() / 1000L

    companion object {
        private const val RESULT_OK = -1
        private const val RESULT_CANCELED = 0
        private const val PROBE = "com.cherry.focusgate.scheduleprobe"
    }
}
