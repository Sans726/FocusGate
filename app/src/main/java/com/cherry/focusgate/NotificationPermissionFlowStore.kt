package com.cherry.focusgate

import android.content.Context

object NotificationPermissionFlowStore {
    private const val PREFS = "focusgate_notification_permission_flow"
    private const val KEY_REQUESTED = "runtime_permission_requested"
    private const val KEY_SETTINGS_UNTIL = "settings_corridor_until"
    const val SETTINGS_CORRIDOR_MS = 60_000L

    fun wasRequested(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_REQUESTED, false)

    fun markRequested(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_REQUESTED, true).apply()
    }

    fun openSettingsCorridor(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_SETTINGS_UNTIL, nowMillis + SETTINGS_CORRIDOR_MS).apply()
    }

    fun isSettingsCorridorOpen(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_SETTINGS_UNTIL, 0L) > nowMillis

    fun closeSettingsCorridor(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_SETTINGS_UNTIL).apply()
    }
}
