package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.enforcement.ScheduleEditDecision
import com.cherry.focusgate.core.enforcement.ScheduleEvaluation
import com.cherry.focusgate.core.model.WeeklySchedule
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.storage.ScheduleStorage
import com.cherry.focusgate.core.storage.ScheduleEditDeniedException
import com.cherry.focusgate.core.network.ScheduleRemoteDataSource

data class ScheduleSummary(
    val enabled: Boolean,
    val windowCount: Int,
    val activeWindowCount: Int,
    val allowedCategoryIds: Set<String>,
    val nextBoundaryEpochSeconds: Long,
    val nextWindowStartEpochSeconds: Long,
    val stateIsFresh: Boolean
)

data class ScheduleSnapshot(
    val schedule: WeeklySchedule,
    val evaluation: ScheduleEvaluation,
    val editDecision: ScheduleEditDecision,
    val stateIsFresh: Boolean = false
) {
    val summary: ScheduleSummary
        get() = ScheduleSummary(
            enabled = schedule.enabled,
            windowCount = schedule.windowCount,
            activeWindowCount = evaluation.activeWindows.size,
            allowedCategoryIds = evaluation.allowedCategoryIds,
            nextBoundaryEpochSeconds = evaluation.nextBoundaryEpochSeconds,
            nextWindowStartEpochSeconds = evaluation.nextWindowStartEpochSeconds,
            stateIsFresh = stateIsFresh
        )
}

interface ScheduleRepository {
    fun loadSchedule(): WeeklySchedule
    fun loadSnapshot(): ScheduleSnapshot
    fun loadSummary(): ScheduleSummary
    fun canChange(current: WeeklySchedule, proposed: WeeklySchedule): ScheduleEditDecision
    fun save(schedule: WeeklySchedule)
    fun evaluation(schedule: WeeklySchedule): ScheduleEvaluation
    fun nowEpochSeconds(): Long
}

class DefaultScheduleRepository(
    private val storage: ScheduleStorage,
    private val remote: ScheduleRemoteDataSource? = null,
    private val onRemoteSaved: (RemoteFocusState) -> Unit = {},
    private val onSaved: () -> Unit = {}
) : ScheduleRepository {
    override fun loadSchedule(): WeeklySchedule = storage.load()

    override fun loadSnapshot(): ScheduleSnapshot {
        val schedule = loadSchedule()
        return ScheduleSnapshot(
            schedule = schedule,
            evaluation = storage.evaluation(schedule),
            editDecision = storage.canChange(schedule, schedule),
            stateIsFresh = storage.stateIsFresh()
        )
    }

    override fun loadSummary(): ScheduleSummary = loadSnapshot().summary

    override fun canChange(
        current: WeeklySchedule,
        proposed: WeeklySchedule
    ): ScheduleEditDecision = storage.canChange(current, proposed)

    override fun save(schedule: WeeklySchedule) {
        val decision = storage.canChange(storage.load(), schedule)
        if (!decision.allowed) throw ScheduleEditDeniedException(decision)
        if (remote == null) storage.save(schedule) else {
            val receipt = remote.saveSchedule(schedule, false)
            check(receipt.ok && receipt.weeklySchedule != null) { "Schedule was not confirmed" }
            storage.saveRemote(requireNotNull(receipt.weeklySchedule), receipt.weeklyScheduleRevision)
            onRemoteSaved(receipt)
        }
        onSaved()
    }

    override fun evaluation(schedule: WeeklySchedule): ScheduleEvaluation =
        storage.evaluation(schedule)

    override fun nowEpochSeconds(): Long = storage.nowEpochSeconds()
}
