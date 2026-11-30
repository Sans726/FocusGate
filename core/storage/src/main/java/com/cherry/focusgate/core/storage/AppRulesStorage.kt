package com.cherry.focusgate.core.storage

import android.content.Context
import com.cherry.focusgate.core.model.FocusCategory

interface AppRulesStorage {
    fun loadCatalog(): List<AppCatalogEntry>
    fun categoryForPackage(packageName: String): FocusCategory?
    fun replaceCategory(packageName: String, category: FocusCategory?)
    fun rulesAreLocked(): Boolean
    fun canChangeRule(savedCategory: FocusCategory?, targetCategory: FocusCategory?): Boolean
}

class AndroidAppRulesStorage(context: Context) : AppRulesStorage {
    private val appContext = context.applicationContext

    override fun loadCatalog(): List<AppCatalogEntry> = AppCatalogStore.load(appContext)

    override fun categoryForPackage(packageName: String): FocusCategory? =
        GateStateStore.categoryForPackage(appContext, packageName)

    override fun replaceCategory(packageName: String, category: FocusCategory?) {
        FocusCategory.entries.forEach { existingCategory ->
            GateStateStore.setPackageEnabled(
                appContext,
                existingCategory,
                packageName,
                false
            )
        }
        category?.let { targetCategory ->
            GateStateStore.setPackageEnabled(
                appContext,
                targetCategory,
                packageName,
                true
            )
        }
    }

    override fun rulesAreLocked(): Boolean = GateStateStore.rulesAreLocked(appContext)

    override fun canChangeRule(
        savedCategory: FocusCategory?,
        targetCategory: FocusCategory?
    ): Boolean = GateStateStore.canChangeAppRule(appContext, savedCategory, targetCategory)
}
