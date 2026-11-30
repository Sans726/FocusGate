package com.cherry.focusgate.core.storage

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.provider.Settings
import com.cherry.focusgate.core.enforcement.GateMode
import com.cherry.focusgate.core.enforcement.GatePolicy
import com.cherry.focusgate.core.enforcement.GatePolicyState
import com.cherry.focusgate.core.enforcement.GateStateFreshness
import com.cherry.focusgate.core.enforcement.ProtectedApps
import com.cherry.focusgate.core.enforcement.ScheduleEditDecision
import com.cherry.focusgate.core.enforcement.ScheduleEditPolicy
import com.cherry.focusgate.core.enforcement.SchedulePolicy
import com.cherry.focusgate.core.enforcement.ServerClock
import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.model.WeeklySchedule
import com.cherry.focusgate.core.model.ScheduleAccessLease

interface GateStatePersistence {
    fun saveRemoteState(state: RemoteFocusState)
    fun isStale(maxAgeMs: Long = 12_000L): Boolean
}

class SharedPreferencesGateStatePersistence(
    context: Context,
    private val onSaved: (RemoteFocusState) -> Unit = {}
) : GateStatePersistence {
    private val appContext = context.applicationContext

    override fun saveRemoteState(state: RemoteFocusState) {
        GateStateStore.saveRemoteState(appContext, state)
        onSaved(state)
    }

    override fun isStale(maxAgeMs: Long): Boolean {
        return GateStateStore.isStale(appContext, maxAgeMs)
    }
}

object GateStateStore {
    private const val PREFS = "focusgate_state"
    private const val KEY_PREFIX = "blocked_packages_"
    private const val DEFAULT_MAX_AGE_MS = 12_000L

    private val defaultCategoryPackages = mapOf(
        FocusCategory.SHOPPING to setOf(
            "com.alibaba.aliexpresshd",
            "com.amazon.mShop.android.shopping",
            "com.mercadolibre",
            "com.mercadolibre.android",
            "com.android.vending"
        ),
        FocusCategory.STREAMING to setOf(
            "com.google.android.youtube",
            "com.netflix.mediaclient",
            "com.spotify.music"
        ),
        FocusCategory.SOCIAL to setOf(
            "com.instagram.android",
            "com.zhiliaoapp.musically",
            "com.twitter.android",
            "com.facebook.katana"
        ),
        FocusCategory.GAMING to emptySet(),
        FocusCategory.NSFW to emptySet(),
        FocusCategory.OTHER to emptySet()
    )

    @Synchronized
    fun saveRemoteState(context: Context, state: RemoteFocusState) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // A poll that began before a schedule save cannot replace its newer
        // authorization, clock anchor or grant while its response is in flight.
        if (state.weeklySchedule != null &&
            state.weeklyScheduleRevision < SchedulePreferences.loadVersioned(context).second) return
        val receivedElapsed = SystemClock.elapsedRealtime()
        // Anchoring at request start is conservative: transport latency cannot
        // extend a server deadline. Synthetic/legacy states use receipt time.
        val observedElapsed = state.requestStartedElapsedMillis
            .takeIf { it in 0..receivedElapsed } ?: receivedElapsed

        prefs.edit()
            .putBoolean("ok", state.ok)
            .putString("mode", state.mode)
            .putStringSet("categories", state.categories.toSet())
            .putInt("remaining_seconds", state.remainingSeconds)
            .putInt("opens_in_seconds", state.opensInSeconds)
            .putLong("server_now_epoch_seconds", state.serverNowEpochSeconds)
            .putLong("server_saved_elapsed_millis", observedElapsed)
            .putInt("server_saved_boot_count", bootCount(context))
            .putLong("pass_opens_at_epoch_seconds", state.passOpensAtEpochSeconds)
            .putLong("pass_expires_at_epoch_seconds", state.passExpiresAtEpochSeconds)
            .putBoolean("dev_enabled", state.devEnabled)
            .putInt("dev_delay_seconds", state.devDelaySeconds)
            .putInt("dev_duration_minutes", state.devDurationMinutes)
            .putInt("score", state.score.coerceIn(0, 100))
            .putStringSet("schedule_access_categories", state.scheduleAccessLease.categoryIds)
            .putLong("schedule_access_expires_at", state.scheduleAccessLease.expiresAtEpochSeconds)
            .putLong("schedule_access_revision", state.scheduleAccessLease.revision)
            .putLong("updated_at", System.currentTimeMillis())
            .apply()
        state.weeklySchedule?.let {
            SchedulePreferences.saveRemote(context, it, state.weeklyScheduleRevision)
        }
    }

    fun stateFreshness(
        context: Context,
        maxAgeMs: Long = DEFAULT_MAX_AGE_MS,
        elapsedMillis: Long = SystemClock.elapsedRealtime()
    ): GateStateFreshness {
        return serverClock(context).freshness(elapsedMillis, bootCount(context), maxAgeMs)
    }

    fun isStale(
        context: Context,
        maxAgeMs: Long = DEFAULT_MAX_AGE_MS
    ): Boolean {
        return stateFreshness(
            context = context,
            maxAgeMs = maxAgeMs
        ) != GateStateFreshness.FRESH
    }

    fun currentMode(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString("mode", "locked") ?: "locked"
    }

    fun currentScore(context: Context): Int {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt("score", 100)
            .coerceIn(0, 100)
    }

    fun rulesAreLocked(context: Context): Boolean {
        return GatePolicy.rulesAreLocked(readPolicyState(context))
    }

    fun isDevMode(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getBoolean("dev_enabled", false)
    }

    fun openCategories(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        return prefs.getStringSet("categories", emptySet())
            ?.toSet()
            ?: emptySet()
    }

    fun canChangeAppRule(
        context: Context,
        savedCategory: FocusCategory?,
        targetCategory: FocusCategory?
    ): Boolean {
        return GatePolicy.canChangeAppRule(
            state = readPolicyState(context),
            savedCategory = savedCategory,
            targetCategory = targetCategory
        )
    }

    fun scheduleEditDecision(
        context: Context,
        current: WeeklySchedule,
        proposed: WeeklySchedule
    ): ScheduleEditDecision =
        ScheduleEditPolicy.evaluate(
            current = current,
            proposed = proposed,
            state = readPolicyState(context)
        )

    fun currentSchedule(context: Context): WeeklySchedule =
        SchedulePreferences.load(context)

    fun currentPolicyState(context: Context): GatePolicyState =
        readPolicyState(context)

    /**
     * Wall-clock edits cannot move this clock. A reboot or a legacy snapshot
     * without a monotonic anchor requires synchronization before opening apps.
     */
    fun authoritativeNowEpochSeconds(
        context: Context,
        elapsedMillis: Long = SystemClock.elapsedRealtime()
    ): Long {
        return serverClock(context).nowEpochSeconds(elapsedMillis, bootCount(context))
    }

    private fun bootCount(context: Context): Int =
        runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
        }.getOrDefault(-1)

    private fun serverClock(context: Context): ServerClock {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return ServerClock(
            serverEpochSeconds = prefs.getLong("server_now_epoch_seconds", 0L),
            savedElapsedMillis = prefs.getLong("server_saved_elapsed_millis", -1L),
            savedBootCount = prefs.getInt("server_saved_boot_count", -1)
        )
    }

    fun shouldBlockPackage(
        context: Context,
        packageName: String
    ): Boolean {
        val category = categoryForPackage(context, packageName)

        return GatePolicy.shouldBlockPackage(
            packageName = packageName,
            category = category,
            state = readPolicyState(context)
        )
    }

    /**
     * True when the schedule is the reason a categorized app is closed. Used
     * only to make the block screen explain the current perimeter.
     */
    fun isBlockedBySchedule(
        context: Context,
        packageName: String,
        nowEpochSeconds: Long = authoritativeNowEpochSeconds(context)
    ): Boolean {
        val category = categoryForPackage(context, packageName) ?: return false
        val state = readPolicyState(context).copy(nowEpochSeconds = nowEpochSeconds)
        if (!state.schedule.enabled) return false
        if (state.freshness != GateStateFreshness.FRESH) return false
        if (!state.serverStateOk) return false
        if (GatePolicy.isCategoryOpen(state, category)) return false

        return !SchedulePolicy.allowsCategory(
            schedule = state.schedule,
            category = category,
            nowEpochSeconds = nowEpochSeconds,
            zoneId = state.scheduleZoneId
        )
    }

    fun appNameForPackage(
        context: Context,
        packageName: String
    ): String {
        return try {
            val packageManager = context.packageManager
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName
        }
    }

    fun categoryForPackage(
        context: Context,
        packageName: String
    ): FocusCategory? {
        return FocusCategory.entries.firstOrNull { category ->
            getPackages(context, category).contains(packageName)
        }
    }

    fun getPackages(
        context: Context,
        category: FocusCategory
    ): Set<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = KEY_PREFIX + category.id
        val defaults = defaultCategoryPackages[category] ?: emptySet()

        if (!prefs.contains(key)) {
            prefs.edit()
                .putStringSet(key, defaults)
                .apply()
        }

        return prefs.getStringSet(key, defaults)
            ?.toSet()
            ?: emptySet()
    }

    fun setPackageEnabled(
        context: Context,
        category: FocusCategory,
        packageName: String,
        enabled: Boolean
    ) {
        if (enabled && ProtectedApps.isProtected(packageName)) {
            return
        }

        val current = getPackages(context, category).toMutableSet()

        if (enabled) {
            current.add(packageName)
        } else {
            current.remove(packageName)
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_PREFIX + category.id, current)
            .apply()
    }

    fun isPackageEnabled(
        context: Context,
        category: FocusCategory,
        packageName: String
    ): Boolean {
        return getPackages(context, category).contains(packageName)
    }

    fun registerPackageRulesListener(
        context: Context,
        onRulesChanged: () -> Unit
    ): SharedPreferences.OnSharedPreferenceChangeListener {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key?.startsWith(KEY_PREFIX) == true) {
                onRulesChanged()
            }
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(listener)
        return listener
    }

    fun unregisterPackageRulesListener(
        context: Context,
        listener: SharedPreferences.OnSharedPreferenceChangeListener
    ) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(listener)
    }

    @Synchronized
    private fun readPolicyState(context: Context): GatePolicyState {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val (schedule, scheduleRevision) = SchedulePreferences.loadVersioned(context)

        return GatePolicyState(
            serverStateOk = prefs.getBoolean("ok", false),
            mode = GateMode.fromWire(
                prefs.getString("mode", "locked")
            ),
            openCategoryIds = prefs
                .getStringSet("categories", emptySet())
                ?.toSet()
                ?: emptySet(),
            devModeEnabled = prefs.getBoolean("dev_enabled", false),
            freshness = stateFreshness(context),
            passExpiresAtEpochSeconds = prefs.getLong(
                "pass_expires_at_epoch_seconds",
                0L
            ),
            nowEpochSeconds = authoritativeNowEpochSeconds(context),
            schedule = schedule,
            scheduleZoneId = SchedulePolicy.TIME_ZONE,
            scheduleRevision = scheduleRevision,
            scheduleAccessLease = ScheduleAccessLease(
                prefs.getStringSet("schedule_access_categories", emptySet()).orEmpty().toSet(),
                prefs.getLong("schedule_access_expires_at", 0L),
                prefs.getLong("schedule_access_revision", 0L)
            )
        )
    }
}
