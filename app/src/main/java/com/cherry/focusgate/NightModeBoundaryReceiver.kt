package com.cherry.focusgate

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class NightModeBoundaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_BOUNDARY,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            ACTION_EXACT_ALARM_PERMISSION_CHANGED -> {
                NightModeController.refresh(context)
                NightModeController.scheduleNextBoundary(context)
            }
        }
    }

    companion object {
        const val ACTION_BOUNDARY = "com.cherry.focusgate.action.NIGHT_MODE_BOUNDARY"
        const val ACTION_EXACT_ALARM_PERMISSION_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    }
}
