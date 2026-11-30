package com.cherry.focusgate.data.state

import android.content.Context
import android.util.Log
import com.cherry.focusgate.focusGateContainer
import java.util.concurrent.atomic.AtomicBoolean

object GateStateRefresher {
    private const val TAG = "FocusGateState"

    private val refreshInProgress = AtomicBoolean(false)

    fun refreshIfStale(context: Context, maxAgeMs: Long = 12_000L): Boolean {
        val appContext = context.applicationContext
        val gateRepository = appContext.focusGateContainer.gateRepository

        if (!gateRepository.isLocalStateStale(maxAgeMs)) return false
        if (!refreshInProgress.compareAndSet(false, true)) return false

        Thread(
            {
                try {
                    gateRepository.refreshStatus()
                } catch (error: Exception) {
                    Log.w(TAG, "state_refresh_failed", error)
                } finally {
                    refreshInProgress.set(false)
                }
            },
            "focusgate-state-refresh"
        ).start()

        return true
    }
}
