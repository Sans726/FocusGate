package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.storage.AppRulesStorage

data class AppRule(
    val label: String,
    val packageName: String,
    val savedCategory: FocusCategory?,
    val draftCategory: FocusCategory?,
    val isSystem: Boolean,
    val isProtected: Boolean
)

data class AppRuleSelection(
    val packageName: String,
    val category: FocusCategory?
)

interface AppRulesRepository {
    fun loadRules(): List<AppRule>
    fun applySelections(selections: List<AppRuleSelection>)
    fun rulesAreLocked(): Boolean
    fun canChangeRule(savedCategory: FocusCategory?, targetCategory: FocusCategory?): Boolean
}

class DefaultAppRulesRepository(
    private val storage: AppRulesStorage
) : AppRulesRepository {
    override fun loadRules(): List<AppRule> = storage.loadCatalog()
        .map { entry ->
            val savedCategory = storage.categoryForPackage(entry.packageName)
            AppRule(
                label = entry.label,
                packageName = entry.packageName,
                savedCategory = savedCategory,
                draftCategory = savedCategory,
                isSystem = entry.isSystem,
                isProtected = entry.isProtected
            )
        }
        .sortedWith(
            compareByDescending<AppRule> { it.savedCategory != null }
                .thenBy { it.isProtected }
                .thenBy { it.isSystem }
                .thenBy { it.label.lowercase() }
        )

    override fun applySelections(selections: List<AppRuleSelection>) {
        selections.forEach { selection ->
            storage.replaceCategory(selection.packageName, selection.category)
        }
    }

    override fun rulesAreLocked(): Boolean = storage.rulesAreLocked()

    override fun canChangeRule(
        savedCategory: FocusCategory?,
        targetCategory: FocusCategory?
    ): Boolean = storage.canChangeRule(savedCategory, targetCategory)
}
