package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.enforcement.ScheduleEditDecision
import com.cherry.focusgate.core.enforcement.ScheduleEditDenial
import com.cherry.focusgate.core.enforcement.ScheduleEvaluation
import com.cherry.focusgate.core.model.WeeklySchedule
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.network.ScheduleRemoteDataSource
import com.cherry.focusgate.core.network.ScheduleSyncException
import com.cherry.focusgate.core.storage.ScheduleEditDeniedException
import com.cherry.focusgate.core.storage.ScheduleStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DefaultScheduleRepositoryTest {
    @Test
    fun `network failure cannot commit a local schedule or rearm its boundaries`() {
        val storage = FakeStorage()
        var rearms = 0
        val repository = DefaultScheduleRepository(storage, ScheduleRemoteDataSource { _, _ ->
            throw ScheduleSyncException("Pi-hole unavailable")
        }) { rearms++ }
        assertThrows(ScheduleSyncException::class.java) { repository.save(WeeklySchedule.EnabledButClosed) }
        assertEquals(WeeklySchedule.Disabled, storage.schedule)
        assertEquals(0, rearms)
    }

    @Test
    fun `save commits the server receipt and never bootstraps an ordinary edit`() {
        val storage = FakeStorage()
        var calls = 0
        var savedReceipt: RemoteFocusState? = null
        val repository = DefaultScheduleRepository(storage, ScheduleRemoteDataSource { proposed, bootstrap ->
            assertEquals(false, bootstrap)
            assertEquals(WeeklySchedule.EnabledButClosed, proposed)
            calls++
            RemoteFocusState(ok = true, mode = "locked", score = 100, title = "test", profile = "test",
                weeklySchedule = proposed, weeklyScheduleRevision = 4)
        }, onRemoteSaved = { savedReceipt = it })
        repository.save(WeeklySchedule.EnabledButClosed)
        assertEquals(WeeklySchedule.EnabledButClosed, storage.schedule)
        assertEquals(1, calls)
        assertEquals(4L, savedReceipt?.weeklyScheduleRevision)
        storage.deny = true
        assertThrows(ScheduleEditDeniedException::class.java) { repository.save(WeeklySchedule.Disabled) }
        assertEquals(1, calls)
    }

    @Test
    fun `boundaries are rearmed only after an authorized save succeeds`() {
        var rearms = 0
        val storage = FakeStorage()
        val repository = DefaultScheduleRepository(storage) { rearms++ }
        repository.save(WeeklySchedule.EnabledButClosed)
        assertEquals(WeeklySchedule.EnabledButClosed, repository.loadSchedule())
        assertEquals(1, rearms)

        storage.deny = true
        assertThrows(ScheduleEditDeniedException::class.java) {
            repository.save(WeeklySchedule.Disabled)
        }
        assertEquals(WeeklySchedule.EnabledButClosed, repository.loadSchedule())
        assertEquals(1, rearms)
    }

    private class FakeStorage : ScheduleStorage {
        var schedule = WeeklySchedule.Disabled
        var deny = false
        override fun load() = schedule
        override fun save(schedule: WeeklySchedule) {
            if (deny) throw ScheduleEditDeniedException(
                ScheduleEditDecision(false, denial = ScheduleEditDenial.STATE_NOT_FRESH))
            this.schedule = schedule
        }
        override fun canChange(current: WeeklySchedule, proposed: WeeklySchedule) =
            ScheduleEditDecision(!deny)
        override fun evaluation(schedule: WeeklySchedule) = ScheduleEvaluation(enabled = schedule.enabled)
        override fun nowEpochSeconds() = 1000L
        override fun zoneId() = "America/Mexico_City"
        override fun stateIsFresh() = true
    }
}
