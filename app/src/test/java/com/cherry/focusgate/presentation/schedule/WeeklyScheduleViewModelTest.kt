package com.cherry.focusgate.presentation.schedule

import com.cherry.focusgate.core.data.ScheduleRepository
import com.cherry.focusgate.core.data.ScheduleSnapshot
import com.cherry.focusgate.core.data.ScheduleSummary
import com.cherry.focusgate.core.enforcement.ScheduleEditDecision
import com.cherry.focusgate.core.enforcement.ScheduleEditDenial
import com.cherry.focusgate.core.enforcement.ScheduleEvaluation
import com.cherry.focusgate.core.enforcement.SchedulePolicy
import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class WeeklyScheduleViewModelTest {
    @Test
    fun `refresh displays administrative activation and preserves an unfinished edit`() = runBlocking {
        val initial = WeeklySchedule(false, listOf(window("saved")))
        val repository = FakeScheduleRepository(initial)
        val model = viewModel(repository)
        model.load()
        repository.schedule = initial.copy(enabled = true)
        model.refresh()
        assertTrue(model.state.value.saved.enabled)
        assertTrue(model.state.value.draft.enabled)
        assertFalse(model.state.value.hasChanges)
        model.deleteWindow("saved")
        repository.schedule = initial
        model.refresh()
        assertEquals(initial, model.state.value.saved)
        assertEquals(0, model.state.value.draft.windowCount)
        assertTrue(model.state.value.hasChanges)
    }

    private val now = LocalDateTime.of(2026, 11, 2, 10, 0)
        .toInstant(ZoneOffset.UTC)
        .epochSecond

    @Test
    fun `load exposes the saved schedule and today`() = runBlocking {
        val repository = FakeScheduleRepository(
            schedule = WeeklySchedule(
                enabled = true,
                windows = listOf(window(id = "school"))
            )
        )
        val viewModel = viewModel(repository)

        viewModel.load()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(1, viewModel.state.value.selectedDay)
        assertEquals(1, viewModel.state.value.draft.windowCount)
        assertTrue(viewModel.state.value.isActiveNow)
        assertFalse(viewModel.state.value.hasChanges)
    }

    @Test
    fun `adding a window keeps a draft and blocks save without a pass`() = runBlocking {
        val repository = FakeScheduleRepository(
            schedule = WeeklySchedule(
                enabled = true,
                windows = listOf(window(id = "school"))
            )
        )
        val viewModel = viewModel(repository)
        viewModel.load()
        repository.decision = ScheduleEditDecision(
            allowed = false,
            relaxedCategoryIds = setOf(FocusCategory.STREAMING.id),
            denial = ScheduleEditDenial.PASS_REQUIRED
        )

        viewModel.openNewWindow()
        viewModel.updateEditorStart("16:00")
        viewModel.updateEditorEnd("18:00")
        viewModel.commitEditor()

        val state = viewModel.state.value
        assertEquals(2, state.draft.windowCount)
        assertTrue(state.hasChanges)
        assertFalse(state.canSave)
        assertTrue(state.needsPassForDraft)

        viewModel.save()

        assertTrue(viewModel.state.value.notice.orEmpty().contains("pase activo"))
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun `removing a window is allowed and saves`() = runBlocking {
        val repository = FakeScheduleRepository(
            schedule = WeeklySchedule(
                enabled = true,
                windows = listOf(window(id = "school"))
            )
        )
        val viewModel = viewModel(repository)
        viewModel.load()
        repository.decision = ScheduleEditDecision(allowed = true)

        viewModel.deleteWindow("school")
        viewModel.save()

        assertEquals(0, viewModel.state.value.saved.windowCount)
        assertEquals(ScheduleSaveStatus.SUCCESS, viewModel.state.value.saveStatus)
        assertEquals(1, repository.saveCount)
    }

    @Test
    fun `enabling an empty schedule is rejected before saving`() = runBlocking {
        val repository = FakeScheduleRepository(schedule = WeeklySchedule.Disabled)
        val viewModel = viewModel(repository)
        viewModel.load()

        viewModel.toggleEnabled()

        assertFalse(viewModel.state.value.draft.enabled)
        assertTrue(viewModel.state.value.notice.orEmpty().contains("franja"))
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun `invalid editor times stay in the editor with an error`() = runBlocking {
        val repository = FakeScheduleRepository(schedule = WeeklySchedule.Disabled)
        val viewModel = viewModel(repository)
        viewModel.load()

        viewModel.openNewWindow()
        viewModel.updateEditorStart("25:00")
        viewModel.commitEditor()

        assertTrue(viewModel.state.value.editor?.error.orEmpty().contains("HH:mm"))
        assertEquals(0, viewModel.state.value.draft.windowCount)
    }

    @Test
    fun `time parser accepts midnight as the end of a window`() {
        assertEquals(24 * 60, WeeklyScheduleViewModel.parseEndMinute("00:00"))
        assertEquals(24 * 60, WeeklyScheduleViewModel.parseEndMinute("24:00"))
        assertEquals(7 * 60, WeeklyScheduleViewModel.parseStartMinute("07:00"))
        assertEquals(null, WeeklyScheduleViewModel.parseStartMinute("7"))
    }

    @Test
    fun `reentering the composition preserves the draft and unfinished editor`() = runBlocking {
        val repository = FakeScheduleRepository(WeeklySchedule.Disabled)
        val viewModel = viewModel(repository)
        viewModel.load()
        viewModel.selectDay(4)
        viewModel.openNewWindow()
        viewModel.updateEditorStart("09:30")
        val before = viewModel.state.value
        viewModel.load()
        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun `process restoration keeps the draft while reevaluating authorization`() = runBlocking {
        val repository = FakeScheduleRepository(WeeklySchedule.Disabled)
        val first = viewModel(repository)
        first.load()
        first.openNewWindow()
        first.commitEditor()
        first.selectDay(3)
        first.openNewWindow()
        first.updateEditorEnd("18:00")
        repository.decision = ScheduleEditDecision(false,
            setOf(FocusCategory.STREAMING.id), ScheduleEditDenial.PASS_REQUIRED)
        val restored = WeeklyScheduleViewModel(repository, Dispatchers.Unconfined,
            testScope = CoroutineScope(Dispatchers.Unconfined),
            restoredDraft = first.draftForRestoration())
        restored.load()
        assertEquals(first.state.value.draft, restored.state.value.draft)
        assertEquals(first.state.value.editor, restored.state.value.editor)
        assertEquals(3, restored.state.value.selectedDay)
        assertFalse(restored.state.value.canSave)
        assertEquals(WeeklySchedule.Disabled, repository.schedule)
    }

    @Test
    fun `a pass revoked at save time keeps the draft and explains the denial`() = runBlocking {
        val repository = FakeScheduleRepository(WeeklySchedule.Disabled)
        val viewModel = viewModel(repository)
        viewModel.load()
        viewModel.openNewWindow()
        viewModel.commitEditor()
        repository.saveError = com.cherry.focusgate.core.storage.ScheduleEditDeniedException(
            ScheduleEditDecision(false, setOf(FocusCategory.STREAMING.id), ScheduleEditDenial.PASS_REQUIRED))
        viewModel.save()
        assertEquals(1, viewModel.state.value.draft.windowCount)
        assertEquals(0, viewModel.state.value.saved.windowCount)
        assertEquals(ScheduleSaveStatus.ERROR, viewModel.state.value.saveStatus)
        assertTrue(viewModel.state.value.notice.orEmpty().contains("pase activo"))
        assertFalse(viewModel.state.value.canSave)
    }

    private fun viewModel(repository: FakeScheduleRepository) = WeeklyScheduleViewModel(
        repository = repository,
        ioDispatcher = Dispatchers.Unconfined,
        todayProvider = { 1 },
        testScope = CoroutineScope(Dispatchers.Unconfined)
    )

    private fun window(id: String) = ScheduleWindow(
        id = id,
        dayOfWeek = 1,
        startMinuteOfDay = 7 * 60,
        endMinuteOfDay = 15 * 60,
        allowedCategoryIds = setOf(FocusCategory.STREAMING.id)
    )

    private inner class FakeScheduleRepository(
        var schedule: WeeklySchedule
    ) : ScheduleRepository {
        var decision: ScheduleEditDecision = ScheduleEditDecision(allowed = true)
        var saveCount: Int = 0
        var saveError: Exception? = null

        override fun loadSchedule(): WeeklySchedule = schedule

        override fun loadSnapshot(): ScheduleSnapshot = ScheduleSnapshot(
            schedule = schedule,
            evaluation = evaluation(schedule),
            editDecision = decision,
            stateIsFresh = true
        )

        override fun loadSummary(): ScheduleSummary = loadSnapshot().summary

        override fun canChange(
            current: WeeklySchedule,
            proposed: WeeklySchedule
        ): ScheduleEditDecision = decision

        override fun save(schedule: WeeklySchedule) {
            saveCount += 1
            saveError?.let { throw it }
            if (!decision.allowed) throw IllegalStateException("denied")
            this.schedule = schedule
        }

        override fun evaluation(schedule: WeeklySchedule): ScheduleEvaluation =
            SchedulePolicy.evaluate(schedule, now, ZoneOffset.UTC.id)

        override fun nowEpochSeconds(): Long = now
    }
}
