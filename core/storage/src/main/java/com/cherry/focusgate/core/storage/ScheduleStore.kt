package com.cherry.focusgate.core.storage

import android.content.Context
import com.cherry.focusgate.core.enforcement.ScheduleEditDecision
import com.cherry.focusgate.core.enforcement.ScheduleEvaluation
import com.cherry.focusgate.core.enforcement.SchedulePolicy
import com.cherry.focusgate.core.enforcement.GateStateFreshness
import com.cherry.focusgate.core.enforcement.GateMode
import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.ScheduleWindow
import com.cherry.focusgate.core.model.WeeklySchedule
import org.json.JSONArray
import org.json.JSONObject

interface ScheduleStorage {
    fun load(): WeeklySchedule
    fun save(schedule: WeeklySchedule)
    fun canChange(current: WeeklySchedule, proposed: WeeklySchedule): ScheduleEditDecision
    fun evaluation(schedule: WeeklySchedule = load()): ScheduleEvaluation
    fun nowEpochSeconds(): Long
    fun zoneId(): String
    fun stateIsFresh(): Boolean
    fun saveRemote(schedule: WeeklySchedule, revision: Long) = save(schedule)
}

class ScheduleEditDeniedException(
    val decision: ScheduleEditDecision
) : IllegalStateException(
    "Schedule edit requires an active pass for: ${decision.relaxedCategoryIds.joinToString()}"
)

class AndroidScheduleStorage(context: Context) : ScheduleStorage {
    private val appContext = context.applicationContext

    override fun load(): WeeklySchedule = SchedulePreferences.load(appContext)

    override fun saveRemote(schedule: WeeklySchedule, revision: Long) =
        SchedulePreferences.saveRemote(appContext, schedule, revision)

    @Synchronized
    override fun save(schedule: WeeklySchedule) {
        val current = load()
        val decision = canChange(current, schedule)
        if (!decision.allowed) throw ScheduleEditDeniedException(decision)

        SchedulePreferences.save(appContext, schedule)
    }

    override fun canChange(
        current: WeeklySchedule,
        proposed: WeeklySchedule
    ): ScheduleEditDecision =
        GateStateStore.scheduleEditDecision(appContext, current, proposed)

    override fun evaluation(schedule: WeeklySchedule): ScheduleEvaluation =
        SchedulePolicy.evaluate(
            schedule = schedule,
            nowEpochSeconds = nowEpochSeconds(),
            zoneId = zoneId()
        )

    override fun nowEpochSeconds(): Long =
        GateStateStore.authoritativeNowEpochSeconds(appContext)

    override fun zoneId(): String = SchedulePolicy.TIME_ZONE

    override fun stateIsFresh(): Boolean {
        val state = GateStateStore.currentPolicyState(appContext)
        return state.serverStateOk && state.freshness == GateStateFreshness.FRESH &&
            state.mode != GateMode.UNKNOWN
    }
}

object SchedulePreferences {
    private const val PREFS = "focusgate_schedule"
    private const val KEY = "weekly_schedule_v1"

    @Synchronized
    fun saveRemote(context: Context, schedule: WeeklySchedule, revision: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (revision < prefs.getLong("remote_revision", -1L)) return
        check(prefs.edit().putString(KEY, ScheduleJsonCodec.encode(schedule))
            .putLong("remote_revision", revision).commit()) { "Could not persist synchronized schedule" }
    }

    fun load(context: Context): WeeklySchedule = loadVersioned(context).first

    @Synchronized
    fun loadVersioned(context: Context): Pair<WeeklySchedule, Long> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY, null)
        val schedule = if (raw == null) WeeklySchedule.Disabled else
            ScheduleJsonCodec.decode(raw) ?: WeeklySchedule.EnabledButClosed
        return schedule to prefs.getLong("remote_revision", 0L)
    }

    @Synchronized
    fun save(context: Context, schedule: WeeklySchedule) {
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, ScheduleJsonCodec.encode(schedule))
            .commit()) { "Could not persist weekly schedule" }
    }
}

/**
 * JSON codec kept free of Android classes so it can be tested on the JVM.
 * Any malformed payload fails closed as an enabled schedule with no windows.
 */
object ScheduleJsonCodec {
    private const val VERSION = 1

    fun encode(schedule: WeeklySchedule): String {
        val windows = JSONArray()
        schedule.windows.sortedWith(
            compareBy<ScheduleWindow> { it.dayOfWeek }
                .thenBy { it.startMinuteOfDay }
                .thenBy { it.id }
        ).forEach { window ->
            windows.put(
                JSONObject()
                    .put("id", window.id)
                    .put("day", window.dayOfWeek)
                    .put("start", window.startMinuteOfDay)
                    .put("end", window.endMinuteOfDay)
                    .put(
                        "categories",
                        JSONArray(window.allowedCategoryIds.sorted())
                    )
            )
        }

        return JSONObject()
            .put("version", VERSION)
            .put("enabled", schedule.enabled)
            .put("windows", windows)
            .toString()
    }

    fun decode(raw: String): WeeklySchedule? {
        if (raw.isBlank()) return null

        return runCatching {
            val root = JSONObject(raw)
            if (root.optInt("version", -1) != VERSION) return null

            val seenIds = mutableSetOf<String>()
            val windows = mutableListOf<ScheduleWindow>()
            val array = root.optJSONArray("windows") ?: JSONArray()

            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id", "").trim()
                if (id.isBlank() || !seenIds.add(id)) continue

                val day = item.optInt("day", 0)
                val start = item.optInt("start", -1)
                val end = item.optInt("end", -1)
                val categories = linkedSetOf<String>()
                item.optJSONArray("categories")?.let { categoryArray ->
                    for (categoryIndex in 0 until categoryArray.length()) {
                        val categoryId = categoryArray.optString(categoryIndex, "")
                        if (FocusCategory.fromId(categoryId) != null) {
                            categories += categoryId
                        }
                    }
                }

                if (categories.isEmpty()) continue

                runCatching {
                    ScheduleWindow(
                        id = id,
                        dayOfWeek = day,
                        startMinuteOfDay = start,
                        endMinuteOfDay = end,
                        allowedCategoryIds = categories
                    )
                }.getOrNull()?.let(windows::add)
            }

            WeeklySchedule(
                enabled = root.optBoolean("enabled", true),
                windows = windows.sortedWith(
                    compareBy<ScheduleWindow> { it.dayOfWeek }
                        .thenBy { it.startMinuteOfDay }
                        .thenBy { it.id }
                )
            )
        }.getOrNull()
    }
}
