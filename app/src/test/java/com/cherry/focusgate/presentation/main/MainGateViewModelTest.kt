package com.cherry.focusgate.presentation.main

import com.cherry.focusgate.core.data.GateRepository
import com.cherry.focusgate.core.model.RemoteFocusState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainGateViewModelTest {
    @Test
    fun `older poll cannot finish a pass request still awaiting confirmation`() = runBlocking {
        val pollStarted = CountDownLatch(1)
        val requestStarted = CountDownLatch(1)
        val releasePoll = CountDownLatch(1)
        val releaseRequest = CountDownLatch(1)
        val repository = FakeRepository(
            onRefresh = {
                pollStarted.countDown()
                check(releasePoll.await(5, TimeUnit.SECONDS))
                gateState("locked")
            },
            onRequest = {
                requestStarted.countDown()
                check(releaseRequest.await(5, TimeUnit.SECONDS))
                gateState("pending")
            }
        )
        val viewModel = MainGateViewModel(repository, Dispatchers.IO)
        val poll = launch(start = CoroutineStart.UNDISPATCHED) { viewModel.pollRefresh() }
        assertTrue(pollStarted.await(5, TimeUnit.SECONDS))
        val request = launch(start = CoroutineStart.UNDISPATCHED) {
            viewModel.requestPass(listOf("streaming"), "test", "Streaming", 15, false, "race")
        }
        try {
            assertTrue(requestStarted.await(5, TimeUnit.SECONDS))
            releasePoll.countDown()
            poll.join()
            assertTrue("A stale poll must not mark a running request as finished", viewModel.state.value.busy)
        } finally {
            releasePoll.countDown()
            releaseRequest.countDown()
            request.join()
        }
        assertEquals("pending", viewModel.state.value.remoteState.mode)
        assertEquals(PassOperation.REQUEST, viewModel.state.value.passOperationResult?.operation)
    }

    @Test
    fun `periodic refresh cannot erase an operation receipt or its rejection reason`() = runBlocking {
        val rejected = gateState("offline").copy(ok = false, httpStatus = 409, error = "Sin llaves disponibles")
        val viewModel = MainGateViewModel(FakeRepository(requested = rejected), Dispatchers.Unconfined)
        viewModel.requestPass(listOf("social"), "test", "Social", 15, false, "denied")
        val receipt = viewModel.state.value.passOperationResult
        viewModel.pollRefresh()
        assertEquals("locked", viewModel.state.value.remoteState.mode)
        assertEquals(receipt, viewModel.state.value.passOperationResult)
        assertEquals("Sin llaves disponibles", viewModel.state.value.passOperationResult?.state?.error)
    }

    @Test
    fun `cancellation waits until the request finishes before contacting the server`() = runBlocking {
        val requestStarted = CountDownLatch(1)
        val releaseRequest = CountDownLatch(1)
        val repository = FakeRepository(onRequest = {
            requestStarted.countDown()
            check(releaseRequest.await(5, TimeUnit.SECONDS))
            gateState("pending")
        })
        val viewModel = MainGateViewModel(repository, Dispatchers.IO)
        val request = launch(start = CoroutineStart.UNDISPATCHED) {
            viewModel.requestPass(listOf("social"), "test", "Social", 15, false, "cancel-race")
        }
        assertTrue(requestStarted.await(5, TimeUnit.SECONDS))
        val cancellation = launch(start = CoroutineStart.UNDISPATCHED) { viewModel.cancelPass() }
        try {
            assertEquals(0, repository.cancelCalls)
        } finally {
            releaseRequest.countDown()
            request.join()
            cancellation.join()
        }
        assertEquals(1, repository.cancelCalls)
        assertEquals(PassOperation.CANCEL, viewModel.state.value.passOperationResult?.operation)
        assertEquals(2L, viewModel.state.value.passOperationResult?.revision)
        assertEquals("locked", viewModel.state.value.remoteState.mode)
    }

    @Test
    fun `initial refresh publishes state and releases busy flag`() = runBlocking {
        val remote = gateState("locked")
        val viewModel = MainGateViewModel(FakeRepository(refresh = remote), Dispatchers.Unconfined)

        viewModel.initialRefresh()

        assertEquals(remote, viewModel.state.value.remoteState)
        assertFalse(viewModel.state.value.busy)
        assertEquals("", viewModel.state.value.operationLabel)
        assertEquals(1L, viewModel.state.value.revision)
    }

    @Test
    fun `transport failure becomes offline state and releases busy flag`() = runBlocking {
        val viewModel = MainGateViewModel(
            FakeRepository(failure = IllegalStateException("network down")),
            Dispatchers.Unconfined
        )

        viewModel.seal()

        assertEquals("offline", viewModel.state.value.remoteState.mode)
        assertEquals("network down", viewModel.state.value.remoteState.error)
        assertFalse(viewModel.state.value.busy)
    }

    @Test
    fun `pass request forwards exact intent and publishes response`() = runBlocking {
        val pending = gateState("pending")
        val repository = FakeRepository(requested = pending)
        val viewModel = MainGateViewModel(repository, Dispatchers.Unconfined)

        viewModel.requestPass(listOf("shopping", "social"), "planned purchase", "Shopping + Social", 35, false, "request-42")

        assertEquals(listOf("shopping", "social"), repository.categories)
        assertEquals("planned purchase", repository.reason)
        assertEquals(35, repository.durationMinutes)
        assertEquals(false, repository.untilCutoff)
        assertEquals("request-42", repository.requestId)
        assertEquals(pending, viewModel.state.value.remoteState)
        assertFalse(viewModel.state.value.busy)
    }

    @Test
    fun `seal and cancel invoke their matching repository operations`() = runBlocking {
        val repository = FakeRepository(
            sealed = gateState("locked"),
            cancelled = gateState("locked")
        )
        val viewModel = MainGateViewModel(repository, Dispatchers.Unconfined)

        viewModel.seal()
        viewModel.cancelPass()

        assertEquals(1, repository.sealCalls)
        assertEquals(1, repository.cancelCalls)
        assertEquals(2L, viewModel.state.value.revision)
    }

    @Test
    fun `poll refresh does not expose operation progress`() = runBlocking {
        val viewModel = MainGateViewModel(
            FakeRepository(refresh = gateState("open")),
            Dispatchers.Unconfined
        )

        viewModel.pollRefresh()

        assertEquals("open", viewModel.state.value.remoteState.mode)
        assertFalse(viewModel.state.value.busy)
        assertEquals("", viewModel.state.value.operationLabel)
    }

    @Test
    fun `poll cadence preserves existing mode timings`() {
        assertEquals(1_500L, gatePollDelayMs("pending"))
        assertEquals(5_000L, gatePollDelayMs("open"))
        assertEquals(20_000L, gatePollDelayMs("locked"))
        assertEquals(8_000L, gatePollDelayMs("offline"))
    }

    private class FakeRepository(
        private val refresh: RemoteFocusState = gateState("locked"),
        private val sealed: RemoteFocusState = refresh,
        private val cancelled: RemoteFocusState = refresh,
        private val requested: RemoteFocusState = refresh,
        private val failure: RuntimeException? = null,
        private val onRefresh: (() -> RemoteFocusState)? = null,
        private val onRequest: (() -> RemoteFocusState)? = null
    ) : GateRepository {
        var categories: List<String>? = null
        var reason: String? = null
        var durationMinutes: Int? = null
        var untilCutoff: Boolean? = null
        var requestId: String? = null
        var sealCalls = 0
        var cancelCalls = 0

        override fun isLocalStateStale(maxAgeMs: Long): Boolean = false
        override fun refreshStatus(): RemoteFocusState = onRefresh?.invoke() ?: result(refresh)
        override fun seal(): RemoteFocusState {
            sealCalls += 1
            return result(sealed)
        }
        override fun cancel(): RemoteFocusState {
            cancelCalls += 1
            return result(cancelled)
        }
        override fun requestPass(
            categories: List<String>,
            reason: String,
            durationMinutes: Int?,
            untilCutoff: Boolean,
            requestId: String
        ): RemoteFocusState {
            this.categories = categories
            this.reason = reason
            this.durationMinutes = durationMinutes
            this.untilCutoff = untilCutoff
            this.requestId = requestId
            return onRequest?.invoke() ?: result(requested)
        }

        private fun result(state: RemoteFocusState): RemoteFocusState {
            failure?.let { throw it }
            return state
        }
    }

    companion object {
        private fun gateState(mode: String) = RemoteFocusState(
            ok = true,
            mode = mode,
            score = 10,
            title = "FocusGate",
            profile = "test"
        )
    }
}
