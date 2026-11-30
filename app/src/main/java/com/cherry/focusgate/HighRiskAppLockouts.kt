package com.cherry.focusgate

import android.app.usage.UsageStatsManager
import android.content.Context
import com.cherry.focusgate.core.enforcement.ProtectedApps
import com.cherry.focusgate.core.storage.GateStateStore
import com.cherry.focusgate.narrative.NarrativeSnapshotReader
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class HighRiskLockoutSummary(
    val packageName: String,
    val appName: String,
    val stage: Int,
    val untilMillis: Long,
    val active: Boolean
)

/**
 * Local-only classifier for apps that are already inside the blocked perimeter.
 * The thresholds are a behavioral rule, not a clinical diagnosis.
 */
object HighRiskAppLockouts {
    private const val PREFS = "focusgate_compulsion"
    private const val KEY_LAST_PACKAGE = "last_package"
    private const val KEY_LAST_AT = "last_at"
    private const val KEY_OPEN_PREFIX = "opens."
    private const val KEY_LOCK_PREFIX = "lock."
    private const val KEY_CHECK_PREFIX = "checked."
    private const val CHECK_INTERVAL_MS = 2 * 60_000L
    private const val OPENINGS_PER_DAY = 20
    private const val DAILY_MINUTES = 120
    private const val QUALIFYING_DAYS = 4
    private const val WEEKLY_MINUTES = 720

    @Synchronized
    fun recordForegroundWindow(
        context: Context,
        packageName: String,
        atMillis: Long = System.currentTimeMillis()
    ) {
        if (packageName.isBlank()) return
        val prefs = prefs(context)
        val lastPackage = prefs.getString(KEY_LAST_PACKAGE, null)
        val lastAt = prefs.getLong(KEY_LAST_AT, 0L)
        val isOpening = packageName != lastPackage || atMillis - lastAt > 45_000L
        val editor = prefs.edit()
            .putString(KEY_LAST_PACKAGE, packageName)
            .putLong(KEY_LAST_AT, atMillis)
        if (
            isOpening &&
            !ProtectedApps.isProtected(packageName) &&
            GateStateStore.categoryForPackage(context, packageName) != null
        ) {
            val date = Instant.ofEpochMilli(atMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            val key = openingKey(packageName, date)
            editor.putInt(key, prefs.getInt(key, 0) + 1)
        }
        editor.apply()
        pruneOpeningHistory(prefs, atMillis)
    }

    @Synchronized
    fun evaluatePackage(
        context: Context,
        packageName: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (ProtectedApps.isProtected(packageName)) return false
        if (isBlocked(context, packageName, nowMillis)) return true
        if (GateStateStore.categoryForPackage(context, packageName) == null) return false
        if (!NarrativeSnapshotReader.hasUsageAccess(context)) return false

        val prefs = prefs(context)
        val checkKey = KEY_CHECK_PREFIX + packageName
        if (nowMillis - prefs.getLong(checkKey, 0L) < CHECK_INTERVAL_MS) return false
        prefs.edit().putLong(checkKey, nowMillis).apply()

        val stage = prefs.getInt(lockKey(packageName, "stage"), -1)
        val previousLockoutEnd = prefs.getLong(lockKey(packageName, "until"), 0L)
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val firstEligibleDate = if (stage >= 0 && previousLockoutEnd > 0L) {
            Instant.ofEpochMilli(previousLockoutEnd).atZone(zone).toLocalDate().plusDays(1)
        } else {
            today.minusDays(6)
        }
        val firstDate = maxOf(today.minusDays(6), firstEligibleDate)
        if (firstDate.isAfter(today)) return false

        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val daily = (0..6).mapNotNull { offset ->
            val date = today.minusDays(offset.toLong())
            if (date.isBefore(firstDate)) return@mapNotNull null
            val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
            val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val records = runCatching {
                manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                    .filter { it.packageName == packageName }
            }.getOrElse { return@mapNotNull null }
            val foregroundMinutes = records.sumOf { it.totalTimeInForeground.coerceAtLeast(0L) } / 60_000L
            val localLaunches = prefs.getInt(openingKey(packageName, date), 0)
            DailyUsage(date, localLaunches, foregroundMinutes.toInt())
        }

        val dailyQualifiers = daily.count {
            it.openings >= OPENINGS_PER_DAY && it.foregroundMinutes >= DAILY_MINUTES
        }
        val weeklyMinutes = daily.sumOf { it.foregroundMinutes }
        if (dailyQualifiers < QUALIFYING_DAYS || weeklyMinutes < WEEKLY_MINUTES) return false

        val nextStage = (stage + 1).coerceAtMost(6)
        val start = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val end = when (nextStage) {
            0 -> start.plusDays(1)
            1 -> start.plusDays(3)
            2 -> start.plusDays(7)
            3 -> start.plusMonths(1)
            4 -> start.plusMonths(3)
            5 -> start.plusMonths(6)
            else -> start.plusYears(1)
        }
        prefs.edit()
            .putInt(lockKey(packageName, "stage"), nextStage)
            .putLong(lockKey(packageName, "until"), end.toInstant().toEpochMilli())
            .putLong(lockKey(packageName, "started"), nowMillis)
            .apply()
        return true
    }

    fun isBlocked(
        context: Context,
        packageName: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = prefs(context).getLong(lockKey(packageName, "until"), 0L) > nowMillis

    fun activeAndHistorical(context: Context, nowMillis: Long = System.currentTimeMillis()): List<HighRiskLockoutSummary> {
        val preferences = prefs(context)
        return preferences.all.keys.asSequence()
            .filter { it.startsWith(KEY_LOCK_PREFIX) && it.endsWith(".stage") }
            .mapNotNull { stageKey ->
                val packageName = stageKey.removePrefix(KEY_LOCK_PREFIX).removeSuffix(".stage")
                val stage = preferences.getInt(stageKey, -1)
                if (stage < 0) return@mapNotNull null
                val until = preferences.getLong(lockKey(packageName, "until"), 0L)
                val appName = runCatching {
                    val info = context.packageManager.getApplicationInfo(packageName, 0)
                    context.packageManager.getApplicationLabel(info).toString()
                }.getOrDefault(packageName)
                HighRiskLockoutSummary(
                    packageName = packageName,
                    appName = appName,
                    stage = stage,
                    untilMillis = until,
                    active = until > nowMillis
                )
            }
            .sortedWith(compareByDescending<HighRiskLockoutSummary> { it.active }.thenBy { it.appName.lowercase() })
            .toList()
    }

    fun thresholdsDescription(): String =
        "En perímetro y con Uso de apps activo: 20+ aperturas y 2+ horas en cada uno de 4 días, más 12 horas semanales."

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun openingKey(packageName: String, date: LocalDate) =
        "$KEY_OPEN_PREFIX$packageName.$date"

    private fun lockKey(packageName: String, field: String) =
        "$KEY_LOCK_PREFIX$packageName.$field"

    private fun pruneOpeningHistory(prefs: android.content.SharedPreferences, nowMillis: Long) {
        val cutoff = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate().minusDays(8)
        val obsolete = prefs.all.keys.filter { key ->
            if (!key.startsWith(KEY_OPEN_PREFIX)) return@filter false
            runCatching { LocalDate.parse(key.substringAfterLast('.')).isBefore(cutoff) }.getOrDefault(false)
        }
        if (obsolete.isNotEmpty()) {
            val editor = prefs.edit()
            obsolete.forEach { editor.remove(it) }
            editor.apply()
        }
    }

    private data class DailyUsage(
        val date: LocalDate,
        val openings: Int,
        val foregroundMinutes: Int
    )
}
