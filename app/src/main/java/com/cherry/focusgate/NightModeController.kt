package com.cherry.focusgate

import android.content.Context
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.pm.PackageManager
import android.os.Build
import android.media.AudioManager
import android.provider.Settings
import java.time.Instant
import java.time.ZoneId

/** Applies the fixed 22:00–06:00 low-stimulation schedule while enforcement is armed. */
object NightModeController {
    private const val PREFS = "focusgate_night_mode"
    private const val DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled"
    private const val DALTONIZER_MODE = "accessibility_display_daltonizer"
    private const val MONOCHROMACY_MODE = 0
    private const val MEDIA_VOLUME_FRACTION = 0.15f

    @Synchronized
    fun refresh(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        val appContext = context.applicationContext
        val localTime = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault())
        val isNight = localTime.hour >= 22 || localTime.hour < 6
        if (isNight) enterNight(appContext) else leaveNight(appContext)
    }

    fun canControlGrayscale(context: Context): Boolean =
        context.checkSelfPermission(SettingsPermission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun canScheduleExactBoundaries(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarms.canScheduleExactAlarms()
    }

    fun scheduleNextBoundary(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        val zone = ZoneId.systemDefault()
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val next = when {
            now.hour < 6 -> now.withHour(6).withMinute(0).withSecond(0).withNano(0)
            now.hour < 22 -> now.withHour(22).withMinute(0).withSecond(0).withNano(0)
            else -> now.plusDays(1).withHour(6).withMinute(0).withSecond(0).withNano(0)
        }
        val intent = android.content.Intent(context, NightModeBoundaryReceiver::class.java)
            .setAction(NightModeBoundaryReceiver.ACTION_BOUNDARY)
        val pending = PendingIntent.getBroadcast(
            context,
            NIGHT_BOUNDARY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = next.toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } catch (_: SecurityException) {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    private fun enterNight(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("media_captured", false)) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            val maximum = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = if (current == 0 || maximum <= 0) 0 else {
                minOf(current, (maximum * MEDIA_VOLUME_FRACTION).toInt().coerceIn(1, maximum))
            }
            prefs.edit()
                .putInt("media_previous", current)
                .putInt("media_target", target)
                .putBoolean("media_captured", true)
                .apply()
        }
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val mediaTarget = prefs.getInt("media_target", 0)
        if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) != mediaTarget) {
            runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, mediaTarget, 0) }
        }

        if (!canControlGrayscale(context)) return
        val resolver = context.contentResolver
        if (!prefs.getBoolean("grayscale_captured", false)) {
            val previousEnabled = Settings.Secure.getInt(resolver, DALTONIZER_ENABLED, 0)
            val previousMode = Settings.Secure.getInt(resolver, DALTONIZER_MODE, MONOCHROMACY_MODE)
            prefs.edit()
                .putInt("grayscale_previous_enabled", previousEnabled)
                .putInt("grayscale_previous_mode", previousMode)
                .putBoolean("grayscale_captured", true)
                .apply()
        }
        runCatching {
            Settings.Secure.putInt(resolver, DALTONIZER_MODE, MONOCHROMACY_MODE)
            Settings.Secure.putInt(resolver, DALTONIZER_ENABLED, 1)
        }
    }

    private fun leaveNight(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean("media_captured", false)) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val forced = prefs.getInt("media_target", -1)
            if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) == forced) {
                val previous = prefs.getInt("media_previous", forced)
                runCatching {
                    audio.setStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        previous.coerceIn(0, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)),
                        0
                    )
                }
            }
            prefs.edit().putBoolean("media_captured", false).apply()
        }

        if (!prefs.getBoolean("grayscale_captured", false) || !canControlGrayscale(context)) return
        val resolver = context.contentResolver
        runCatching {
            val stillOurSettings =
                Settings.Secure.getInt(resolver, DALTONIZER_ENABLED, 0) == 1 &&
                    Settings.Secure.getInt(resolver, DALTONIZER_MODE, -1) == MONOCHROMACY_MODE
            if (stillOurSettings) {
                Settings.Secure.putInt(
                    resolver,
                    DALTONIZER_MODE,
                    prefs.getInt("grayscale_previous_mode", MONOCHROMACY_MODE)
                )
                Settings.Secure.putInt(
                    resolver,
                    DALTONIZER_ENABLED,
                    prefs.getInt("grayscale_previous_enabled", 0)
                )
            }
            prefs.edit().putBoolean("grayscale_captured", false).apply()
        }
    }

    private object SettingsPermission {
        const val WRITE_SECURE_SETTINGS = "android.permission.WRITE_SECURE_SETTINGS"
    }

    private const val NIGHT_BOUNDARY_REQUEST_CODE = 2210
}
