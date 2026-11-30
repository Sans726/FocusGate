package com.cherry.focusgate.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.core.data.GateRepository
import com.cherry.focusgate.core.model.RemoteFocusState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class MainGateState(
    val remoteState: RemoteFocusState = loadingGateState(),
    val busy: Boolean = false,
    val operationLabel: String = "",
    val revision: Long = 0,
    val passOperationResult: PassOperationResult? = null
)

class MainGateViewModel(
    private val repository: GateRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val mutableState = MutableStateFlow(MainGateState())
    private val actionMutex = Mutex()
    private var actionGeneration = 0L
    val state: StateFlow<MainGateState> = mutableState.asStateFlow()

    suspend fun initialRefresh() {
        runOperation("Sincronizando estado…") { repository.refreshStatus() }
    }

    suspend fun pollRefresh() {
        if (mutableState.value.busy) return
        val generation = actionGeneration
        val remote = safeRemote { repository.refreshStatus() }
        // A poll started before a mutation cannot complete that mutation or
        // replace its result with the gate state observed before acceptance.
        if (generation != actionGeneration || mutableState.value.busy) return
        publish(remote, busy = false, label = "")
    }

    suspend fun seal() {
        runOperation("Sellando FocusGate…") { repository.seal() }
    }

    suspend fun cancelPass() {
        runOperation("Cancelando pass pendiente…", PassOperation.CANCEL) { repository.cancel() }
    }

    suspend fun requestPass(
        categories: List<String>,
        reason: String,
        label: String,
        durationMinutes: Int? = null,
        untilCutoff: Boolean = false,
        requestId: String = ""
    ) {
        runOperation("Solicitando pass $label…", PassOperation.REQUEST) {
            repository.requestPass(categories, reason, durationMinutes, untilCutoff, requestId)
        }
    }

    private suspend fun runOperation(
        label: String,
        passOperation: PassOperation? = null,
        action: () -> RemoteFocusState
    ) = actionMutex.withLock {
        actionGeneration += 1
        mutableState.value = mutableState.value.copy(busy = true, operationLabel = label)
        try {
            publish(safeRemote(action), busy = false, label = "", passOperation = passOperation)
        } catch (cancelled: CancellationException) {
            mutableState.value = mutableState.value.copy(busy = false, operationLabel = "")
            throw cancelled
        }
    }

    private suspend fun safeRemote(action: () -> RemoteFocusState): RemoteFocusState {
        return runCatching { withContext(ioDispatcher) { action() } }
            .getOrElse { error ->
                if (error is CancellationException) throw error
                offlineGateState(error)
            }
    }

    private fun publish(remote: RemoteFocusState, busy: Boolean, label: String, passOperation: PassOperation? = null) {
        mutableState.value = mutableState.value.copy(
            remoteState = remote,
            busy = busy,
            operationLabel = label,
            revision = mutableState.value.revision + 1,
            passOperationResult = if (passOperation != null) PassOperationResult(
                revision = (mutableState.value.passOperationResult?.revision ?: 0L) + 1,
                operation = passOperation,
                state = remote
            ) else mutableState.value.passOperationResult
        )
    }

    companion object {
        fun factory(repository: GateRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(MainGateViewModel::class.java))
                    return MainGateViewModel(repository) as T
                }
            }
    }
}

fun gatePollDelayMs(mode: String): Long = when (mode) {
    "pending" -> 1_500L
    "open" -> 5_000L
    "locked" -> 20_000L
    else -> 8_000L
}

private fun loadingGateState() = RemoteFocusState(
    ok = false,
    mode = "loading",
    categories = emptyList(),
    score = 0,
    title = "Loading FocusGate",
    profile = "—"
)

private fun offlineGateState(error: Throwable) = RemoteFocusState(
    ok = false,
    mode = "offline",
    categories = emptyList(),
    remainingSeconds = 0,
    opensInSeconds = 0,
    score = 0,
    title = "FocusGate unavailable",
    profile = "—",
    error = error.message ?: error::class.java.simpleName
)
