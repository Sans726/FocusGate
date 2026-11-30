package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.network.GateControlRemoteDataSource
import com.cherry.focusgate.core.storage.GateStatePersistence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class DefaultGateRepositoryTest {
    @Test
    fun `refresh persists and returns the remote state`() {
        val expected = state(mode = "open")
        val persistence = FakePersistence()
        val repository = DefaultGateRepository(
            remote = FakeRemote(status = expected),
            persistence = persistence
        )

        val actual = repository.refreshStatus()

        assertSame(expected, actual)
        assertSame(expected, persistence.savedState)
    }

    @Test
    fun `remote failure never overwrites persisted state`() {
        val previous = state(mode = "locked")
        val persistence = FakePersistence(savedState = previous)
        val repository = DefaultGateRepository(
            remote = FakeRemote(status = previous, failure = IllegalStateException("offline")),
            persistence = persistence
        )

        assertThrows(IllegalStateException::class.java) {
            repository.refreshStatus()
        }
        assertEquals("locked", persistence.savedState?.mode)
    }

    @Test
    fun `failed response never erases an active persisted pass`() {
        val activePass = state(mode = "open")
        val rejectedRefresh = state(mode = "offline", ok = false)
        val persistence = FakePersistence(savedState = activePass)
        val repository = DefaultGateRepository(
            remote = FakeRemote(status = rejectedRefresh),
            persistence = persistence
        )

        val result = repository.refreshStatus()

        assertSame(rejectedRefresh, result)
        assertSame(activePass, persistence.savedState)
        assertTrue(persistence.savedStates.isEmpty())
    }

    @Test
    fun `staleness comes from persistence`() {
        val persistence = FakePersistence(stale = true)
        val repository = DefaultGateRepository(
            remote = FakeRemote(status = state()),
            persistence = persistence
        )

        assertTrue(repository.isLocalStateStale())
        persistence.stale = false
        assertFalse(repository.isLocalStateStale())
    }

    @Test
    fun `gate actions persist every successful response`() {
        val sealed = state(mode = "locked")
        val cancelled = state(mode = "locked")
        val requested = state(mode = "pending")
        val remote = FakeRemote(
            status = sealed,
            sealed = sealed,
            cancelled = cancelled,
            requested = requested
        )
        val persistence = FakePersistence()
        val repository = DefaultGateRepository(remote, persistence)

        assertSame(sealed, repository.seal())
        assertSame(cancelled, repository.cancel())
        assertSame(requested, repository.requestPass(listOf("gaming", "social"), "one match", 45, false, "request-45"))

        assertEquals(listOf(sealed, cancelled, requested), persistence.savedStates)
        assertEquals(listOf("gaming", "social"), remote.requestedCategories)
        assertEquals("one match", remote.requestedReason)
        assertEquals(45, remote.requestedDuration)
        assertEquals("request-45", remote.requestId)
    }

    @Test
    fun `failed action does not overwrite persisted state`() {
        val previous = state(mode = "open")
        val persistence = FakePersistence(savedState = previous)
        val repository = DefaultGateRepository(
            FakeRemote(status = previous, failure = IllegalStateException("offline")),
            persistence
        )

        assertThrows(IllegalStateException::class.java) { repository.cancel() }

        assertSame(previous, persistence.savedState)
    }

    @Test
    fun `an older accessibility poll cannot overwrite a newly requested lease`() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val requesting = CountDownLatch(1)
        val requested = CountDownLatch(1)
        val locked = state("locked")
        val pending = state("pending")
        val remote = object : GateControlRemoteDataSource by FakeRemote(locked) {
            override fun fetchStatus(): RemoteFocusState {
                entered.countDown()
                check(release.await(3, TimeUnit.SECONDS))
                return locked
            }
            override fun requestPass(categories: List<String>, reason: String,
                durationMinutes: Int?, untilCutoff: Boolean, requestId: String): RemoteFocusState {
                requested.countDown()
                return pending
            }
        }
        val persistence = FakePersistence()
        val repository = DefaultGateRepository(remote, persistence)
        val executor = Executors.newFixedThreadPool(2)
        try {
            val poll = executor.submit<RemoteFocusState> { repository.refreshStatus() }
            assertTrue(entered.await(2, TimeUnit.SECONDS))
            val pass = executor.submit<RemoteFocusState> {
                requesting.countDown()
                repository.requestPass(listOf("social"), "planned", 15)
            }
            assertTrue(requesting.await(2, TimeUnit.SECONDS))
            assertFalse(requested.await(200, TimeUnit.MILLISECONDS))
            release.countDown()
            poll.get(3, TimeUnit.SECONDS)
            pass.get(3, TimeUnit.SECONDS)
            assertEquals(listOf(locked, pending), persistence.savedStates)
            assertSame(pending, persistence.savedState)
        } finally {
            release.countDown()
            executor.shutdownNow()
        }
    }

    private fun state(mode: String = "locked", ok: Boolean = true): RemoteFocusState {
        return RemoteFocusState(
            ok = ok,
            mode = mode,
            score = 0,
            title = "FocusGate",
            profile = "test"
        )
    }

    private class FakePersistence(
        var savedState: RemoteFocusState? = null,
        var stale: Boolean = false
    ) : GateStatePersistence {
        val savedStates = mutableListOf<RemoteFocusState>()

        override fun saveRemoteState(state: RemoteFocusState) {
            savedState = state
            savedStates += state
        }

        override fun isStale(maxAgeMs: Long): Boolean = stale
    }

    private class FakeRemote(
        private val status: RemoteFocusState,
        private val sealed: RemoteFocusState = status,
        private val cancelled: RemoteFocusState = status,
        private val requested: RemoteFocusState = status,
        private val failure: RuntimeException? = null
    ) : GateControlRemoteDataSource {
        var requestedCategories: List<String>? = null
        var requestedReason: String? = null
        var requestedDuration: Int? = null
        var requestId: String? = null

        override fun fetchStatus(): RemoteFocusState = result(status)
        override fun seal(): RemoteFocusState = result(sealed)
        override fun cancel(): RemoteFocusState = result(cancelled)
        override fun requestPass(
            categories: List<String>,
            reason: String,
            durationMinutes: Int?,
            untilCutoff: Boolean,
            requestId: String
        ): RemoteFocusState {
            requestedCategories = categories
            requestedReason = reason
            requestedDuration = durationMinutes
            this.requestId = requestId
            return result(requested)
        }

        private fun result(state: RemoteFocusState): RemoteFocusState {
            failure?.let { throw it }
            return state
        }
    }
}
