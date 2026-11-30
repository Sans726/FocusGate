package com.cherry.focusgate.presentation.rules

import com.cherry.focusgate.core.data.AppRule
import com.cherry.focusgate.core.data.AppRuleSelection
import com.cherry.focusgate.core.data.AppRulesRepository
import com.cherry.focusgate.core.model.FocusCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppRulesViewModelTest {
    @Test
    fun `query filters by label and package`() = runBlocking {
        val viewModel = viewModel(
            rules = listOf(
                rule("YouTube", "com.google.android.youtube"),
                rule("Instagram", "com.instagram.android")
            )
        )

        viewModel.updateQuery("google")

        assertEquals(listOf("com.google.android.youtube"), viewModel.state.value.filteredApps.map { it.packageName })
    }

    @Test
    fun `category filter combines with draft state and query`() = runBlocking {
        val viewModel = viewModel(
            rules = listOf(
                rule("YouTube", "youtube", FocusCategory.STREAMING),
                rule("Gallery", "gallery"),
                rule("Game", "game", FocusCategory.GAMING)
            )
        )

        viewModel.updateCategoryFilter(FocusCategory.STREAMING.id)
        assertEquals(listOf("youtube"), viewModel.state.value.filteredApps.map { it.packageName })

        viewModel.selectCategory("gallery", FocusCategory.STREAMING)
        viewModel.updateQuery("gallery")
        assertEquals(listOf("gallery"), viewModel.state.value.filteredApps.map { it.packageName })

        viewModel.updateCategoryFilter(AppRulesUiState.FREE_FILTER)
        assertTrue(viewModel.state.value.filteredApps.isEmpty())
    }

    @Test
    fun `protected apps cannot receive a category`() = runBlocking {
        val viewModel = viewModel(rules = listOf(rule("Settings", "settings", isProtected = true)))

        viewModel.selectCategory("settings", FocusCategory.OTHER)

        assertNull(viewModel.state.value.apps.single().draftCategory)
        assertEquals("Esta app es esencial y no se puede bloquear.", viewModel.state.value.notice)
    }

    @Test
    fun `locked removal is drafted but cannot be applied`() = runBlocking {
        val saved = rule("Social", "social", category = FocusCategory.SOCIAL)
        val viewModel = viewModel(rules = listOf(saved), locked = true)

        viewModel.selectCategory("social", null)

        assertTrue(viewModel.state.value.hasChanges)
        assertFalse(viewModel.state.value.canApply)
    }

    @Test
    fun `apply persists only changes and promotes drafts to saved state`() = runBlocking {
        val repository = FakeRepository(
            rules = listOf(rule("Game", "game"), rule("Static", "static"))
        )
        val viewModel = AppRulesViewModel(repository, Dispatchers.Unconfined)
        viewModel.load()
        viewModel.selectCategory("game", FocusCategory.GAMING)

        viewModel.applyChanges()

        assertEquals(listOf(AppRuleSelection("game", FocusCategory.GAMING)), repository.applied)
        assertEquals(FocusCategory.GAMING, viewModel.state.value.apps.first().savedCategory)
        assertEquals("Cambios aplicados.", viewModel.state.value.notice)
        assertFalse(viewModel.state.value.hasChanges)
    }

    @Test
    fun `discard restores every saved category`() = runBlocking {
        val viewModel = viewModel(rules = listOf(rule("Game", "game")))
        viewModel.selectCategory("game", FocusCategory.GAMING)

        viewModel.discardChanges()

        assertNull(viewModel.state.value.apps.single().draftCategory)
        assertFalse(viewModel.state.value.hasChanges)
        assertEquals("Cambios descartados.", viewModel.state.value.notice)
    }

    @Test
    fun `free selection cancels an unconfirmed category`() = runBlocking {
        val viewModel = viewModel(rules = listOf(rule("Game", "game")))
        viewModel.selectCategory("game", FocusCategory.GAMING)

        viewModel.selectCategory("game", null)

        assertNull(viewModel.state.value.apps.single().draftCategory)
        assertFalse(viewModel.state.value.hasChanges)
    }

    @Test
    fun `reload after configuration change keeps draft selections`() = runBlocking {
        val viewModel = viewModel(rules = listOf(rule("Game", "game")))
        viewModel.selectCategory("game", FocusCategory.GAMING)

        viewModel.load()

        assertEquals(FocusCategory.GAMING, viewModel.state.value.apps.single().draftCategory)
        assertTrue(viewModel.state.value.hasChanges)
    }

    private suspend fun viewModel(
        rules: List<AppRule>,
        locked: Boolean = false
    ) = AppRulesViewModel(FakeRepository(rules, locked), Dispatchers.Unconfined).also {
        it.load()
    }

    private fun rule(
        label: String,
        packageName: String,
        category: FocusCategory? = null,
        isProtected: Boolean = false
    ) = AppRule(label, packageName, category, category, false, isProtected)

    private class FakeRepository(
        private val rules: List<AppRule>,
        private val locked: Boolean = false,
        private val allowChanges: Boolean = true
    ) : AppRulesRepository {
        var applied: List<AppRuleSelection> = emptyList()

        override fun loadRules(): List<AppRule> = rules
        override fun applySelections(selections: List<AppRuleSelection>) {
            applied = selections
        }
        override fun rulesAreLocked(): Boolean = locked
        override fun canChangeRule(
            savedCategory: FocusCategory?,
            targetCategory: FocusCategory?
        ): Boolean = allowChanges
    }
}
