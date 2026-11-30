package com.cherry.focusgate

import android.annotation.SuppressLint
import com.cherry.focusgate.core.formatting.humanOpening
import com.cherry.focusgate.core.formatting.humanRemaining
import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.storage.GateStateStore
import android.Manifest
import android.app.NotificationChannel
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object FocusGateNotifications {
    private const val CHANNEL_ID = "focusgate_status"
    private const val STATUS_ID = 1001
    private const val NU_REARM_ID = 1004

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "FocusGate status",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Estado de FocusGate y passes activos"
        }

        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    fun canNotify(context: Context): Boolean {
        return Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    fun notifyState(context: Context, state: RemoteFocusState) {
        ensureChannel(context)
        if (!canNotify(context)) return

        val title = when (state.mode) {
            "locked" -> "FocusGate locked"
            "pending" -> "Pass pending"
            "open" -> "Pass open"
            else -> "FocusGate"
        }

        val text = when (state.mode) {
            "locked" -> "Apps sensibles bloqueadas."
            "pending" -> humanOpening(state.opensInSeconds)
            "open" -> "${state.categories.joinToString()} · ${humanRemaining(state.remainingSeconds)}"
            else -> state.error ?: "Estado desconocido."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(state.mode == "pending" || state.mode == "open")
            .setOnlyAlertOnce(true)
            .build()

        postNotification(context, STATUS_ID, notification)
    }

    fun notifyNuRearmRequired(context: Context) {
        ensureChannel(context)
        if (!canNotify(context)) return

        val rearmIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val rearmPendingIntent = PendingIntent.getActivity(
            context,
            NU_REARM_ID,
            rearmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = "Accessibility sigue desactivado. Toca aquí para rearmar el Gate."
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("Gate desarmado por Modo Nu")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(rearmPendingIntent)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .build()

        postNotification(context, NU_REARM_ID, notification)
    }

    fun cancelNuRearmRequired(context: Context) {
        NotificationManagerCompat.from(context).cancel(NU_REARM_ID)
    }

    fun notifyQuietSummary(context: Context, packageName: String) {
        ensureChannel(context)
        if (!canNotify(context)) return

        val category = GateStateStore.categoryForPackage(context, packageName)?.id ?: "other"
        val prefs = context.getSharedPreferences("focusgate_quiet_notifications", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()

        val globalCount = prefs.getInt("blocked_count", 0) + 1
        val categoryKey = "blocked_count_$category"
        val categoryCount = prefs.getInt(categoryKey, 0) + 1
        val last = prefs.getLong("last_summary_at", 0L)

        prefs.edit()
            .putInt("blocked_count", globalCount)
            .putInt(categoryKey, categoryCount)
            .putLong("last_summary_at", if (now - last > 60_000L) now else last)
            .apply()

        // Evita spamear el resumen. Máximo una vez por minuto.
        if (now - last < 60_000L) return

        val text = "$globalCount notificaciones pendientes. Relájate, este tiempo es para ti."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode)
            .setContentTitle("Notificaciones pendientes")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOnlyAlertOnce(true)
            .build()

        postNotification(context, 2002, notification)
    }

    fun notifyQuietReleased(context: Context, state: RemoteFocusState) {
        ensureChannel(context)
        if (!canNotify(context)) return
        if (state.mode != "open") return

        val prefs = context.getSharedPreferences("focusgate_quiet_notifications", Context.MODE_PRIVATE)
        val alreadyReleasedKey = "released_for_${state.categories.joinToString("_")}_${state.remainingSeconds / 60}"
        if (prefs.getBoolean(alreadyReleasedKey, false)) return

        val total = prefs.getInt("blocked_count", 0)
        if (total <= 0) return

        val categoryCounts = state.categories.mapNotNull { category ->
            val count = prefs.getInt("blocked_count_$category", 0)
            if (count > 0) "$category: $count" else null
        }

        val categoryText = if (categoryCounts.isNotEmpty()) {
            categoryCounts.joinToString(" · ")
        } else {
            "${state.categories.joinToString()} abierto"
        }

        val text = "Se abrió ${state.categories.joinToString()}. Tenías $total notificaciones pendientes. $categoryText."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Compuerta abierta")
            .setContentText("Tenías $total notificaciones pendientes.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOnlyAlertOnce(true)
            .build()

        postNotification(context, 2003, notification)

        val edit = prefs.edit()
            .putBoolean(alreadyReleasedKey, true)
            .putInt("blocked_count", 0)
            .putLong("last_summary_at", 0L)

        FocusCategory.entries.forEach { category ->
            edit.putInt("blocked_count_${category.id}", 0)
        }

        edit.apply()
    }

    @SuppressLint("MissingPermission")
    private fun postNotification(
        context: Context,
        id: Int,
        notification: Notification
    ) {
        if (!canNotify(context)) return

        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // El permiso puede revocarse entre la comprobación y el envío.
        }
    }

}
