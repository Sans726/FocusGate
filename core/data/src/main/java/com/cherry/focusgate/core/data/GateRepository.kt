package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.network.GateControlRemoteDataSource
import com.cherry.focusgate.core.storage.GateStatePersistence

interface GateRepository {
    fun isLocalStateStale(maxAgeMs: Long = 12_000L): Boolean
    fun refreshStatus(): RemoteFocusState
    fun seal(): RemoteFocusState
    fun cancel(): RemoteFocusState
    fun requestPass(
        categories: List<String>,
        reason: String,
        durationMinutes: Int? = null,
        untilCutoff: Boolean = false,
        requestId: String = ""
    ): RemoteFocusState
}

class DefaultGateRepository(
    private val remote: GateControlRemoteDataSource,
    private val persistence: GateStatePersistence
) : GateRepository {
    override fun isLocalStateStale(maxAgeMs: Long): Boolean {
        return persistence.isStale(maxAgeMs)
    }

    // Accessibility's proactive refresh shares this repository with pass actions.
    // Serialize fetch + persistence so an older poll cannot overwrite a new lease.
    @Synchronized
    override fun refreshStatus(): RemoteFocusState {
        return persist(remote.fetchStatus())
    }

    @Synchronized
    override fun seal(): RemoteFocusState = persist(remote.seal())

    @Synchronized
    override fun cancel(): RemoteFocusState = persist(remote.cancel())

    @Synchronized
    override fun requestPass(
        categories: List<String>,
        reason: String,
        durationMinutes: Int?,
        untilCutoff: Boolean,
        requestId: String
    ): RemoteFocusState {
        return persist(remote.requestPass(categories, reason, durationMinutes, untilCutoff, requestId))
    }

    private fun persist(state: RemoteFocusState): RemoteFocusState {
        // Transport/auth/server failures are observations about connectivity,
        // not authoritative gate transitions. Replacing a valid open lease
        // with the synthetic offline state would create false blocks while a
        // pass is still active.
        if (state.ok) {
            persistence.saveRemoteState(state)
        }
        return state
    }
}
