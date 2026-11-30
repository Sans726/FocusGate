package com.cherry.focusgate

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

/**
 * Arms an exact local alarm for the next schedule transition. The
 * accessibility ticker remains the fallback if the OEM delays exact alarms.
 */
object ScheduleBoundaryScheduler {
    private const val TAG = "FocusGateSchedule"
    private const val REQUEST_CODE = 3310

    fun scheduleNext(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val repository = appContext.focusGateContainer.scheduleRepository
        val schedule = repository.loadSchedule()
        val evaluation = repository.evaluation(schedule)
        val nextEpoch = evaluation.nextBoundaryEpochSeconds

        val alarms = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingIntent(appContext)

        if (!schedule.enabled || nextEpoch <= 0L) {
            alarms.cancel(pending)
            return
        }

        val delayMillis = ((nextEpoch - evaluation.nowEpochSeconds).coerceAtLeast(1L)) * 1000L
        val triggerAt = nowMillis + delayMillis

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            try {
                alarms.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pending
                )
                return
            } catch (error: SecurityException) {
                Log.w(TAG, "exact_schedule_alarm_denied", error)
            }
        }

        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    fun cancel(context: Context) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarms.cancel(pendingIntent(context.applicationContext))
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ScheduleBoundaryReceiver::class.java)
            .setAction(ScheduleBoundaryReceiver.ACTION_BOUNDARY)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
