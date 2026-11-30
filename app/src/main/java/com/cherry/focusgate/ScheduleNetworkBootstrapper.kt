package com.cherry.focusgate

import android.content.Context
import android.util.Log
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.network.FocusGateApiClient
import com.cherry.focusgate.core.storage.SchedulePreferences
import com.cherry.focusgate.core.storage.GateStateStore
import java.util.concurrent.atomic.AtomicBoolean

/** Create-only migration of the saved local draft. It never enables network access. */
object ScheduleNetworkBootstrapper {
    private val running = AtomicBoolean(false)

    fun synchronizeIfMissing(context: Context, state: RemoteFocusState) {
        if (!state.weeklyScheduleSupported || state.weeklySchedule != null ||
            !running.compareAndSet(false, true)) return
        val app = context.applicationContext
        Thread({
            try {
                val draft = SchedulePreferences.load(app).copy(enabled = false)
                val receipt = FocusGateApiClient.saveSchedule(draft, bootstrap = true)
                GateStateStore.saveRemoteState(app, receipt)
                ScheduleBoundaryScheduler.scheduleNext(app)
            } catch (_: Exception) {
                Log.w("FocusGateSchedule", "schedule_bootstrap_pending")
            } finally {
                running.set(false)
            }
        }, "focusgate-schedule-bootstrap").start()
    }
}
