package com.cherry.focusgate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.presentation.schedule.WeeklyScheduleScreen
import com.cherry.focusgate.presentation.schedule.WeeklyScheduleViewModel
import com.cherry.focusgate.presentation.schedule.ScheduleDraft
import com.cherry.focusgate.presentation.schedule.WindowEditorState
import com.cherry.focusgate.core.storage.ScheduleJsonCodec

class WeeklyScheduleActivity : ComponentActivity() {
    private lateinit var viewModel: WeeklyScheduleViewModel
    private fun finishScheduleScene() {
        finish()
        overridePendingTransition(R.anim.profile_studio_return, R.anim.avatar_studio_exit)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        runCatching { requestWindowFeature(android.view.Window.FEATURE_NO_TITLE) }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        title = ""
        actionBar?.hide()

        viewModel = ViewModelProvider(
            this,
            WeeklyScheduleViewModel.factory(
                focusGateContainer.scheduleRepository,
                restoredDraft = savedInstanceState?.restoreScheduleDraft()
            )
        )[WeeklyScheduleViewModel::class.java]

        setFocusGateContent {
            WeeklyScheduleScreen(
                viewModel = viewModel,
                onClose = ::finishScheduleScene
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (::viewModel.isInitialized) {
            viewModel.draftForRestoration()?.let { draft ->
                outState.putString("schedule_draft", ScheduleJsonCodec.encode(draft.schedule))
                outState.putInt("schedule_day", draft.selectedDay)
                draft.editor?.let { editor ->
                    outState.putBundle("schedule_editor", Bundle().apply {
                        putString("id", editor.id)
                        putInt("day", editor.dayOfWeek)
                        putString("start", editor.startText)
                        putString("end", editor.endText)
                        putStringArrayList("categories", ArrayList(editor.selectedCategoryIds))
                        putString("error", editor.error)
                    })
                }
            }
        }
        super.onSaveInstanceState(outState)
    }

    private fun Bundle.restoreScheduleDraft(): ScheduleDraft? {
        val schedule = getString("schedule_draft")?.let(ScheduleJsonCodec::decode) ?: return null
        val editor = getBundle("schedule_editor")?.let {
            WindowEditorState(
                id = it.getString("id"),
                dayOfWeek = it.getInt("day", 1).coerceIn(1, 7),
                startText = it.getString("start", "07:00"),
                endText = it.getString("end", "15:00"),
                selectedCategoryIds = it.getStringArrayList("categories")?.toSet() ?: emptySet(),
                error = it.getString("error")
            )
        }
        return ScheduleDraft(schedule, getInt("schedule_day", 1).coerceIn(1, 7), editor)
    }
}
