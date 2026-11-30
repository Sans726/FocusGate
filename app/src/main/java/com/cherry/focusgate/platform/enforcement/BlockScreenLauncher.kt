package com.cherry.focusgate.platform.enforcement

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.cherry.focusgate.BlockActivity
import com.cherry.focusgate.core.storage.BlockedAppDescription

class BlockScreenLauncher(
    private val service: AccessibilityService,
    private val handler: Handler = Handler(Looper.getMainLooper())
) {
    private val coordinator = BlockLaunchCoordinator { delayMillis, action ->
        handler.postDelayed(action, delayMillis)
    }
    private val defenseCoordinator = DefenseLaunchCoordinator { delayMillis, action ->
        handler.postDelayed(action, delayMillis)
    }

    fun launchWrongRoute(packageName: String) {
        val intent = blockIntent(BlockedAppDescription(
                appName = "FocusGate Accessibility",
                categoryName = "Ruta incorrecta",
                packageName = packageName
            ))
        defenseCoordinator.launch(
            presentationDelayMillis = HOME_TO_BLOCK_SCREEN_DELAY_MS,
            leaveDangerousRoute = {
                if (!service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)) {
                    service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                }
            },
            showBlockScreen = { service.startActivity(intent) }
        )
    }

    fun launchBlockedApp(
        description: BlockedAppDescription,
        shouldStillBlock: () -> Boolean,
        onConfirmed: () -> Unit
    ) {
        launch(
            description = description,
            delayMillis = BLOCKED_APP_DELAY_MS,
            shouldLaunch = shouldStillBlock,
            targetIsForeground = { service.rootInActiveWindow?.packageName?.toString() == description.packageName },
            onConfirmed = onConfirmed
        )
    }

    private fun launch(
        description: BlockedAppDescription,
        delayMillis: Long,
        shouldLaunch: () -> Boolean = { true },
        targetIsForeground: () -> Boolean = { true },
        onConfirmed: () -> Unit = {}
    ) {
        val intent = blockIntent(description)

        coordinator.launch(
            validationDelayMillis = delayMillis,
            presentationDelayMillis = HOME_TO_BLOCK_SCREEN_DELAY_MS,
            shouldLaunch = shouldLaunch,
            targetIsForeground = targetIsForeground,
            leaveBlockedApp = {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            },
            showBlockScreen = {
                service.startActivity(intent)
            },
            onConfirmed = onConfirmed
        )
    }

    private fun blockIntent(description: BlockedAppDescription): Intent =
        Intent(service, BlockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
            putExtra(BlockActivity.BLOCKED_APP_EXTRA, description.appName)
            putExtra(BlockActivity.BLOCKED_CATEGORY_EXTRA, description.categoryName)
            putExtra(BlockActivity.BLOCKED_PACKAGE_EXTRA, description.packageName)
        }

    private companion object {
        const val BLOCKED_APP_DELAY_MS = 75L
        const val HOME_TO_BLOCK_SCREEN_DELAY_MS = 75L
    }
}

/** Every dangerous re-entry is evicted immediately. Only presentation coalesces. */
internal class DefenseLaunchCoordinator(private val schedule: (Long, () -> Unit) -> Unit) {
    private var presentationPending = false

    fun launch(presentationDelayMillis: Long, leaveDangerousRoute: () -> Unit, showBlockScreen: () -> Unit) {
        leaveDangerousRoute()
        if (presentationPending) return
        presentationPending = true
        schedule(presentationDelayMillis) {
            presentationPending = false
            showBlockScreen()
        }
    }
}

/**
 * Keeps HOME and BlockActivity on separate main-loop turns. Launching both in
 * the same callback lets some Android builds keep BlockActivity pending until
 * the user opens FocusGate manually.
 */
internal class BlockLaunchCoordinator(
    private val schedule: (Long, () -> Unit) -> Unit
) {
    fun launch(
        validationDelayMillis: Long,
        presentationDelayMillis: Long,
        shouldLaunch: () -> Boolean,
        leaveBlockedApp: () -> Unit,
        showBlockScreen: () -> Unit,
        onConfirmed: () -> Unit,
        targetIsForeground: () -> Boolean = { true }
    ) {
        schedule(validationDelayMillis) validation@{
            if (!targetIsForeground() || !shouldLaunch()) return@validation

            leaveBlockedApp()
            schedule(presentationDelayMillis) presentation@{
                if (!shouldLaunch()) return@presentation

                onConfirmed()
                showBlockScreen()
            }
        }
    }
}
