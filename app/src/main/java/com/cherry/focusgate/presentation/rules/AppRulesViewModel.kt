package com.cherry.focusgate.presentation.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cherry.focusgate.core.data.AppRule
import com.cherry.focusgate.core.data.AppRuleSelection
import com.cherry.focusgate.core.data.AppRulesRepository
import com.cherry.focusgate.core.data.ScheduleRepository
import com.cherry.focusgate.core.data.ScheduleSummary
import com.cherry.focusgate.core.model.FocusCategory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class RulesApplyStatus { IDLE, APPLYING, SUCCESS, ERROR }

data class AppRulesUiState(
    val query: String = "",
    val categoryFilter: String? = null,
    val apps: List<AppRule> = emptyList(),
    val isLoading: Boolean = true,
    val notice: String? = null,
    val expandedPackage: String? = null,
    val rulesLocked: Boolean = false,
    val applyStatus: RulesApplyStatus = RulesApplyStatus.IDLE,
    val scheduleSummary: ScheduleSummary? = null
) {
    val changedApps: List<AppRule>
        get() = apps.filter { it.savedCategory != it.draftCategory }

    val blockedRemovals: List<AppRule>
        get() = if (rulesLocked) {
            changedApps.filter { it.savedCategory != null && it.draftCategory == null }
        } else {
            emptyList()
        }

    val hasChanges: Boolean
        get() = changedApps.isNotEmpty()

    val canApply: Boolean
        get() = hasChanges && blockedRemovals.isEmpty()

    val filteredApps: List<AppRule>
        get() {
            val normalizedQuery = query.trim().lowercase()
            return apps.filter { app ->
                val matchesQuery = normalizedQuery.isBlank() ||
                    app.label.lowercase().contains(normalizedQuery) ||
                    app.packageName.lowercase().contains(normalizedQuery)
                val matchesCategory = when (categoryFilter) {
                    null -> true
                    FREE_FILTER -> app.draftCategory == null
                    else -> app.draftCategory?.id == categoryFilter
                }
                matchesQuery && matchesCategory
            }
        }

    companion object {
        const val FREE_FILTER = "__free__"
    }
}

class AppRulesViewModel(
    private val repository: AppRulesRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scheduleRepository: ScheduleRepository? = null
) : ViewModel() {
    private var catalogLoaded = false
    private val mutableState = MutableStateFlow(AppRulesUiState())
    val state: StateFlow<AppRulesUiState> = mutableState.asStateFlow()

    fun updateQuery(value: String) {
        mutableState.value = mutableState.value.copy(query = value)
    }

    fun updateCategoryFilter(value: String?) {
        mutableState.value = mutableState.value.copy(categoryFilter = value)
    }

    fun toggleExpanded(packageName: String) {
        val current = mutableState.value
        mutableState.value = current.copy(
            expandedPackage = if (current.expandedPackage == packageName) null else packageName
        )
    }

    fun selectCategory(packageName: String, selected: FocusCategory?) {
        val current = mutableState.value
        val app = current.apps.firstOrNull { it.packageName == packageName } ?: return

        // Returning to the persisted value is always a safe local undo, even
        // while an active pass forbids changing the persisted rule itself.
        if (selected == app.savedCategory) {
            mutableState.value = current.copy(
                apps = current.apps.map { candidate ->
                    if (candidate.packageName == packageName) candidate.copy(draftCategory = selected) else candidate
                },
                notice = null,
                expandedPackage = null,
                applyStatus = RulesApplyStatus.IDLE
            )
            return
        }

        if (app.isProtected && selected != null) {
            mutableState.value = current.copy(notice = "Esta app es esencial y no se puede bloquear.")
            return
        }

        if (!repository.canChangeRule(app.savedCategory, selected)) {
            val notice = when {
                app.savedCategory != null && selected == null ->
                    "No puedes quitar apps mientras esta categoría no está disponible."
                app.savedCategory != null && selected != app.savedCategory ->
                    "No puedes mover esta app a otra categoría durante este pass."
                else -> "Este cambio no está permitido con el candado actual."
            }
            mutableState.value = current.copy(notice = notice)
            return
        }

        mutableState.value = current.copy(
            apps = current.apps.map { candidate ->
                if (candidate.packageName == packageName) {
                    candidate.copy(draftCategory = selected)
                } else {
                    candidate
                }
            },
            notice = null,
            applyStatus = RulesApplyStatus.IDLE,
            expandedPackage = null
        )
    }

    fun discardChanges() {
        val current = mutableState.value
        mutableState.value = current.copy(
            apps = current.apps.map { it.copy(draftCategory = it.savedCategory) },
            expandedPackage = null,
            notice = "Cambios descartados.",
            applyStatus = RulesApplyStatus.IDLE
        )
    }

    suspend fun applyChanges() {
        val current = mutableState.value
        if (!current.canApply) return
        mutableState.value = current.copy(applyStatus = RulesApplyStatus.APPLYING, notice = null)
        val selections = current.changedApps.map {
            AppRuleSelection(it.packageName, it.draftCategory)
        }

        runCatching {
            withContext(ioDispatcher) { repository.applySelections(selections) }
        }.onSuccess {
            val latest = mutableState.value
            mutableState.value = latest.copy(
                apps = latest.apps.map { it.copy(savedCategory = it.draftCategory) },
                expandedPackage = null,
                notice = "Cambios aplicados.",
                applyStatus = RulesApplyStatus.SUCCESS,
                rulesLocked = repository.rulesAreLocked()
            )
        }.onFailure {
            mutableState.value = mutableState.value.copy(
                notice = "No se pudieron aplicar los cambios. Intenta de nuevo.",
                applyStatus = RulesApplyStatus.ERROR
            )
        }
    }

    suspend fun load() {
        if (catalogLoaded) return
        catalogLoaded = true
        runCatching {
            withContext(ioDispatcher) {
                Triple(
                    repository.loadRules(),
                    repository.rulesAreLocked(),
                    scheduleRepository?.let { schedule ->
                        runCatching { schedule.loadSummary() }.getOrNull()
                    }
                )
            }
        }.onSuccess { (apps, rulesLocked, scheduleSummary) ->
            mutableState.value = mutableState.value.copy(
                apps = apps,
                isLoading = false,
                rulesLocked = rulesLocked,
                scheduleSummary = scheduleSummary
            )
        }.onFailure {
            mutableState.value = mutableState.value.copy(
                isLoading = false,
                notice = "No se pudo cargar el catálogo de aplicaciones."
            )
        }
    }

    fun refreshScheduleSummary() {
        val schedule = scheduleRepository ?: return
        viewModelScope.launch {
            val summary = withContext(ioDispatcher) {
                runCatching { schedule.loadSummary() }.getOrNull()
            }
            mutableState.value = mutableState.value.copy(scheduleSummary = summary)
        }
    }

    companion object {
        fun factory(
            repository: AppRulesRepository,
            scheduleRepository: ScheduleRepository? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(AppRulesViewModel::class.java))
                    return AppRulesViewModel(
                        repository = repository,
                        scheduleRepository = scheduleRepository
                    ) as T
                }
            }
    }
}
