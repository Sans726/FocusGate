package com.cherry.focusgate.presentation.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cherry.focusgate.core.data.ScheduleRepository
import com.cherry.focusgate.core.enforcement.ScheduleEditDecision
import com.cherry.focusgate.core.enforcement.ScheduleEditDenial
import com.cherry.focusgate.core.enforcement.ScheduleEvaluation
import com.cherry.focusgate.core.enforcement.SchedulePolicy
import com.cherry.focusgate.core.storage.ScheduleEditDeniedException
import com.cherry.focusgate.core.network.ScheduleSyncException
import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

enum class ScheduleSaveStatus { IDLE, SAVING, SUCCESS, ERROR }

data class WindowEditorState(
    val id: String?,
    val dayOfWeek: Int,
    val startText: String,
    val endText: String,
    val selectedCategoryIds: Set<String>,
    val error: String? = null
)

data class ScheduleDraft(
    val schedule: WeeklySchedule,
    val selectedDay: Int,
    val editor: WindowEditorState?
)

data class WeeklyScheduleUiState(
    val saved: WeeklySchedule = WeeklySchedule.Disabled,
    val draft: WeeklySchedule = WeeklySchedule.Disabled,
    val selectedDay: Int = 1,
    val evaluation: ScheduleEvaluation = ScheduleEvaluation(),
    val editDecision: ScheduleEditDecision = ScheduleEditDecision(allowed = true),
    val editor: WindowEditorState? = null,
    val isLoading: Boolean = true,
    val notice: String? = null,
    val saveStatus: ScheduleSaveStatus = ScheduleSaveStatus.IDLE,
    val saveRevision: Int = 0,
    val stateIsFresh: Boolean = false
) {
    val hasChanges: Boolean
        get() = saved != draft

    val canSave: Boolean
        get() = !isLoading && hasChanges && editDecision.allowed && saveStatus != ScheduleSaveStatus.SAVING

    val dayWindows: List<ScheduleWindow>
        get() = draft.windowsForDay(selectedDay)

    val isActiveNow: Boolean
        get() = stateIsFresh && evaluation.enabled && evaluation.insideAllowedWindow

    val needsPassForDraft: Boolean
        get() = hasChanges && !editDecision.allowed &&
            editDecision.denial == ScheduleEditDenial.PASS_REQUIRED
}

class WeeklyScheduleViewModel(
    private val repository: ScheduleRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val todayProvider: () -> Int = {
        val now = repository.nowEpochSeconds()
        if (now > 0) Instant.ofEpochSecond(now).atZone(ZoneId.of(SchedulePolicy.TIME_ZONE)).dayOfWeek.value
        else 1
    },
    private val testScope: CoroutineScope? = null,
    private val restoredDraft: ScheduleDraft? = null
) : ViewModel() {
    private var loaded = false
    private val workScope: CoroutineScope
        get() = testScope ?: viewModelScope

    private val mutableState = MutableStateFlow(WeeklyScheduleUiState())
    val state: StateFlow<WeeklyScheduleUiState> = mutableState.asStateFlow()

    fun draftForRestoration(): ScheduleDraft? = if (state.value.isLoading) null else {
        ScheduleDraft(state.value.draft, state.value.selectedDay, state.value.editor)
    }

    fun selectDay(dayOfWeek: Int) {
        if (dayOfWeek !in 1..7) return
        mutableState.value = mutableState.value.copy(selectedDay = dayOfWeek)
    }

    fun toggleEnabled() {
        if (!canEdit()) return
        val current = mutableState.value
        if (!current.draft.enabled && current.draft.windows.isEmpty()) {
            mutableState.value = current.copy(
                notice = "Añade al menos una franja antes de activar el horario."
            )
            return
        }

        setDraft(
            current.draft.copy(enabled = !current.draft.enabled),
            notice = null
        )
    }

    fun openNewWindow() {
        if (!canEdit()) return
        val current = mutableState.value
        mutableState.value = current.copy(
            editor = WindowEditorState(
                id = null,
                dayOfWeek = current.selectedDay,
                startText = "07:00",
                endText = "15:00",
                selectedCategoryIds = FocusCategory.entries.map { it.id }.toSet()
            ),
            notice = null,
            saveStatus = ScheduleSaveStatus.IDLE
        )
    }

    fun openEditWindow(window: ScheduleWindow) {
        if (!canEdit()) return
        mutableState.value = mutableState.value.copy(
            editor = WindowEditorState(
                id = window.id,
                dayOfWeek = window.dayOfWeek,
                startText = formatMinutes(window.startMinuteOfDay),
                endText = formatMinutes(window.endMinuteOfDay),
                selectedCategoryIds = window.allowedCategoryIds
            ),
            notice = null,
            saveStatus = ScheduleSaveStatus.IDLE
        )
    }

    fun closeEditor() {
        mutableState.value = mutableState.value.copy(editor = null)
    }

    fun updateEditorStart(value: String) {
        if (!canEdit()) return
        val editor = mutableState.value.editor ?: return
        mutableState.value = mutableState.value.copy(
            editor = editor.copy(startText = value.take(5), error = null)
        )
    }

    fun updateEditorEnd(value: String) {
        if (!canEdit()) return
        val editor = mutableState.value.editor ?: return
        mutableState.value = mutableState.value.copy(
            editor = editor.copy(endText = value.take(5), error = null)
        )
    }

    fun toggleEditorCategory(category: FocusCategory) {
        if (!canEdit()) return
        val editor = mutableState.value.editor ?: return
        val next = if (editor.selectedCategoryIds.contains(category.id)) {
            editor.selectedCategoryIds - category.id
        } else {
            editor.selectedCategoryIds + category.id
        }
        mutableState.value = mutableState.value.copy(
            editor = editor.copy(selectedCategoryIds = next, error = null)
        )
    }

    fun commitEditor() {
        if (!canEdit()) return
        val current = mutableState.value
        val editor = current.editor ?: return
        val start = parseStartMinute(editor.startText)
        val end = parseEndMinute(editor.endText)

        val error = when {
            start == null || end == null -> "Usa horas válidas en formato HH:mm."
            start == end -> "La franja necesita una hora de inicio y una de fin distintas."
            editor.selectedCategoryIds.isEmpty() -> "Selecciona al menos una categoría."
            else -> null
        }
        if (error != null) {
            mutableState.value = current.copy(editor = editor.copy(error = error))
            return
        }

        val window = ScheduleWindow(
            id = editor.id ?: UUID.randomUUID().toString(),
            dayOfWeek = editor.dayOfWeek,
            startMinuteOfDay = requireNotNull(start),
            endMinuteOfDay = requireNotNull(end),
            allowedCategoryIds = editor.selectedCategoryIds
        )
        val windows = current.draft.windows
            .filterNot { it.id == window.id }
            .plus(window)
            .sortedWith(
                compareBy<ScheduleWindow> { it.dayOfWeek }
                    .thenBy { it.startMinuteOfDay }
                    .thenBy { it.id }
            )

        setDraft(current.draft.copy(windows = windows))
        mutableState.value = mutableState.value.copy(editor = null)
    }

    fun deleteWindow(id: String) {
        if (!canEdit()) return
        val current = mutableState.value
        setDraft(
            current.draft.copy(windows = current.draft.windows.filterNot { it.id == id }),
            notice = null
        )
    }

    fun discardChanges() {
        if (!canEdit()) return
        val current = mutableState.value
        val decision = repository.canChange(current.saved, current.saved)
        mutableState.value = current.copy(
            draft = current.saved,
            editDecision = decision,
            editor = null,
            notice = "Cambios descartados.",
            saveStatus = ScheduleSaveStatus.IDLE
        )
    }

    fun save() {
        if (!canEdit()) return
        val current = mutableState.value
        if (!current.hasChanges || current.saveStatus == ScheduleSaveStatus.SAVING) return

        if (!current.editDecision.allowed) {
            mutableState.value = current.copy(notice = denialMessage(current.editDecision))
            return
        }

        mutableState.value = current.copy(
            saveStatus = ScheduleSaveStatus.SAVING,
            notice = null
        )

        workScope.launch {
            runCatching {
                withContext(ioDispatcher) {
                    repository.save(current.draft)
                    repository.evaluation(current.draft) to
                        repository.canChange(current.draft, current.draft)
                }
            }.onSuccess { (evaluation, decision) ->
                mutableState.value = mutableState.value.copy(
                    saved = current.draft,
                    draft = current.draft,
                    evaluation = evaluation,
                    editDecision = decision,
                    notice = "Horario guardado.",
                    saveStatus = ScheduleSaveStatus.SUCCESS,
                    saveRevision = mutableState.value.saveRevision + 1,
                    editor = null
                )
            }.onFailure { error ->
                val decision = (error as? ScheduleEditDeniedException)?.decision
                mutableState.value = mutableState.value.copy(
                    notice = decision?.let(::denialMessage) ?: (error as? ScheduleSyncException)?.message
                        ?: "No se pudo guardar el horario. Intenta de nuevo.",
                    editDecision = decision ?: mutableState.value.editDecision,
                    saveStatus = ScheduleSaveStatus.ERROR
                )
            }
        }
    }

    suspend fun load() {
        // A retained ViewModel must not reload over a draft after rotation.
        if (loaded) return
        loaded = true
        runCatching {
            withContext(ioDispatcher) {
                repository.loadSnapshot()
            }
        }.onSuccess { snapshot ->
            val draft = restoredDraft?.schedule ?: snapshot.schedule
            mutableState.value = WeeklyScheduleUiState(
                saved = snapshot.schedule,
                draft = draft,
                selectedDay = restoredDraft?.selectedDay ?: todayProvider(),
                editor = restoredDraft?.editor,
                evaluation = snapshot.evaluation,
                stateIsFresh = snapshot.stateIsFresh,
                editDecision = repository.canChange(snapshot.schedule, draft),
                isLoading = false
            )
        }.onFailure {
            loaded = false
            mutableState.value = mutableState.value.copy(
                isLoading = false,
                notice = "No se pudo cargar el horario semanal."
            )
        }
    }

    fun refresh() {
        val current = mutableState.value
        if (current.isLoading) return
        runCatching {
            repository.loadSnapshot()
        }.onSuccess { snapshot ->
            val draft = if (current.hasChanges) current.draft else snapshot.schedule
            mutableState.value = mutableState.value.copy(
                saved = snapshot.schedule,
                draft = draft,
                evaluation = snapshot.evaluation,
                stateIsFresh = snapshot.stateIsFresh,
                editDecision = repository.canChange(snapshot.schedule, draft)
            )
        }
    }

    private fun canEdit(): Boolean = !state.value.isLoading && state.value.saveStatus != ScheduleSaveStatus.SAVING

    private fun setDraft(draft: WeeklySchedule, notice: String? = null) {
        val current = mutableState.value
        val decision = repository.canChange(current.saved, draft)
        mutableState.value = current.copy(
            draft = draft,
            editDecision = decision,
            notice = notice,
            saveStatus = ScheduleSaveStatus.IDLE
        )
    }

    private fun denialMessage(decision: ScheduleEditDecision): String {
        return when (decision.denial) {
            ScheduleEditDenial.STATE_NOT_FRESH ->
                "El estado del servidor está vencido. Sincroniza y vuelve a intentar."

            ScheduleEditDenial.PASS_REQUIRED -> {
                val labels = decision.relaxedCategoryIds.mapNotNull { categoryId ->
                    FocusCategory.fromId(categoryId)?.label
                }.ifEmpty { listOf("las categorías afectadas") }
                "Para ampliar el horario necesitas un pase activo de: " +
                    labels.joinToString(", ") +
                    ". Para Otros, usa un Free Pass (las cinco categorías)."
            }

            ScheduleEditDenial.NONE -> "Este cambio no está permitido con el candado actual."
        }
    }

    companion object {
        fun factory(
            repository: ScheduleRepository,
            restoredDraft: ScheduleDraft? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(WeeklyScheduleViewModel::class.java))
                    return WeeklyScheduleViewModel(repository, restoredDraft = restoredDraft) as T
                }
            }

        fun formatMinutes(minutes: Int): String {
            val safe = minutes.coerceIn(0, 24 * 60)
            if (safe == 24 * 60) return "24:00"
            return "%02d:%02d".format(safe / 60, safe % 60)
        }

        fun parseStartMinute(text: String): Int? = parseMinute(text, end = false)

        fun parseEndMinute(text: String): Int? = parseMinute(text, end = true)

        private fun parseMinute(text: String, end: Boolean): Int? {
            val normalized = text.trim()
            if (end && (normalized == "24:00" || normalized == "0:00" || normalized == "00:00")) {
                return 24 * 60
            }
            val match = Regex("""^(\d{1,2}):(\d{2})$""").matchEntire(normalized) ?: return null
            val hour = match.groupValues[1].toIntOrNull() ?: return null
            val minute = match.groupValues[2].toIntOrNull() ?: return null
            if (hour !in 0..23 || minute !in 0..59) return null
            return hour * 60 + minute
        }
    }
}
