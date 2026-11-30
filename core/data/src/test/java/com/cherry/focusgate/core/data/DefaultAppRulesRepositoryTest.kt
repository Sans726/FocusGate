package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.storage.AppCatalogEntry
import com.cherry.focusgate.core.storage.AppRulesStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultAppRulesRepositoryTest {
    @Test
    fun `catalog is mapped with saved category and stable presentation order`() {
        val storage = FakeStorage(
            catalog = listOf(
                entry("Zulu", "zulu", isSystem = true),
                entry("Alpha", "alpha", isProtected = true),
                entry("Beta", "beta")
            ),
            categories = mutableMapOf("beta" to FocusCategory.SOCIAL)
        )

        val rules = DefaultAppRulesRepository(storage).loadRules()

        assertEquals(listOf("beta", "zulu", "alpha"), rules.map(AppRule::packageName))
        assertEquals(FocusCategory.SOCIAL, rules.first().savedCategory)
        assertEquals(rules.first().savedCategory, rules.first().draftCategory)
    }

    @Test
    fun `selections replace category once per changed package`() {
        val storage = FakeStorage()
        val repository = DefaultAppRulesRepository(storage)

        repository.applySelections(
            listOf(
                AppRuleSelection("one", FocusCategory.GAMING),
                AppRuleSelection("two", null)
            )
        )

        assertEquals(
            listOf("one" to FocusCategory.GAMING, "two" to null),
            storage.replacements
        )
    }

    @Test
    fun `policy decisions remain owned by storage boundary`() {
        val storage = FakeStorage(locked = true, changeAllowed = false)
        val repository = DefaultAppRulesRepository(storage)

        assertTrue(repository.rulesAreLocked())
        assertFalse(repository.canChangeRule(FocusCategory.SOCIAL, null))
    }

    private fun entry(
        label: String,
        packageName: String,
        isSystem: Boolean = false,
        isProtected: Boolean = false
    ) = AppCatalogEntry(label, packageName, isSystem, isProtected)

    private class FakeStorage(
        private val catalog: List<AppCatalogEntry> = emptyList(),
        private val categories: MutableMap<String, FocusCategory> = mutableMapOf(),
        private val locked: Boolean = false,
        private val changeAllowed: Boolean = true
    ) : AppRulesStorage {
        val replacements = mutableListOf<Pair<String, FocusCategory?>>()

        override fun loadCatalog(): List<AppCatalogEntry> = catalog
        override fun categoryForPackage(packageName: String): FocusCategory? = categories[packageName]
        override fun replaceCategory(packageName: String, category: FocusCategory?) {
            replacements += packageName to category
        }
        override fun rulesAreLocked(): Boolean = locked
        override fun canChangeRule(
            savedCategory: FocusCategory?,
            targetCategory: FocusCategory?
        ): Boolean = changeAllowed
    }
}
