package com.cherry.focusgate.narrative

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.os.Build
import com.cherry.focusgate.core.model.FocusCategory
import com.cherry.focusgate.core.storage.GateStateStore
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.roundToInt

enum class NarrativeStage(
    val index: Int,
    val label: String,
    val systemLabel: String,
    val description: String
) {
    INTACT(0, "Íntegra", "STATUS", "La Figura conserva su ritmo. No hay interferencias activas."),
    FATIGUE(1, "Fatiga", "FIGURE STATUS", "La señal pierde continuidad. Algo espera entre los impulsos."),
    INOCULATION(2, "Inoculación", "SIGNAL CONDITION", "Se detectaron cuerpos adheridos a la red de atención."),
    COLONIZATION(3, "Colonización", "INTEGRITY STATUS", "Las colonias ya comparten alimento y rutas internas."),
    NECROSIS(4, "Necrosis narrativa", "ASSIMILATION STATUS", "Fragmentos del día dejaron de responder a la intención."),
    ASSIMILATION(5, "Asimilación", "WE ARE STABLE", "La estructura invasora ya se reconoce como parte del recipiente.")
}

enum class NarrativeMode(val label: String) {
    OFF("Silencio"),
    VEILED("Velado"),
    RAW("Crudo")
}

data class NarrativeAppTrace(
    val packageName: String,
    val label: String,
    val category: String,
    val minutes: Int,
    val openings: Int,
    val blockedAttempts: Int
)

data class NarrativeEvidence(
    val title: String,
    val detail: String,
    val value: String,
    val kind: String,
    val severity: Int
)

data class NarrativeSnapshot(
    val generatedAtMillis: Long,
    val usageAccessGranted: Boolean,
    val stage: NarrativeStage,
    /** 100 is fully intact; 0 is complete assimilation. */
    val integrity: Int,
    /** System readings use the same direction as integrity: 100 healthy, 0 depleted. */
    val attention: Int,
    val will: Int,
    val rhythm: Int,
    val presence: Int,
    val totalMinutes: Int,
    val openings: Int,
    val contextSwitches: Int,
    val nightMinutes: Int,
    val blockedAttempts: Int,
    val passesRequested: Int,
    val shieldDrops: Int,
    val recovering: Boolean,
    val scars: Int,
    val historicalMinimum: Int,
    val apps: List<NarrativeAppTrace>,
    val evidence: List<NarrativeEvidence>
) {
    companion object {
        val Empty = NarrativeSnapshot(
            generatedAtMillis = 0L,
            usageAccessGranted = false,
            stage = NarrativeStage.INTACT,
            integrity = 100,
            attention = 100,
            will = 100,
            rhythm = 100,
            presence = 100,
            totalMinutes = 0,
            openings = 0,
            contextSwitches = 0,
            nightMinutes = 0,
            blockedAttempts = 0,
            passesRequested = 0,
            shieldDrops = 0,
            recovering = true,
            scars = 0,
            historicalMinimum = 100,
            apps = emptyList(),
            evidence = emptyList()
        )
    }
}

object NarrativeSettingsStore {
    private const val PREFS = "focusgate_narrative"
    private const val KEY_MODE = "mode"

    fun readMode(context: Context): NarrativeMode {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MODE, NarrativeMode.RAW.name)
        return NarrativeMode.entries.firstOrNull { it.name == raw } ?: NarrativeMode.RAW
    }

    fun writeMode(context: Context, mode: NarrativeMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_MODE, mode.name).apply()
    }
}

/**
 * Local-only behavioral ledger. It deliberately stores daily aggregates rather
 * than event timelines: enough to explain the narrative without creating a
 * second surveillance product inside FocusGate.
 */
object NarrativeTelemetryStore {
    private const val PREFS = "focusgate_narrative"
    private const val KEY_DAY = "ledger_day"
    private const val KEY_OPENINGS = "observed_openings"
    private const val KEY_SWITCHES = "observed_switches"
    private const val KEY_BLOCKS = "blocked_attempts"
    private const val KEY_PASSES = "passes_requested"
    private const val KEY_SHIELD_DROPS = "shield_drops"
    private const val KEY_SHIELD_INITIALIZED = "shield_initialized"
    private const val KEY_SHIELD_ARMED = "shield_armed"
    private const val KEY_LAST_PACKAGE = "last_package"
    private const val KEY_LAST_AT = "last_at"
    private const val KEY_BLOCK_PREFIX = "block_"
    private const val KEY_OPEN_PREFIX = "open_"

    @Synchronized
    fun recordObservedWindow(context: Context, packageName: String, atMillis: Long = System.currentTimeMillis()) {
        val prefs = preparedPrefs(context, atMillis)
        val last = prefs.getString(KEY_LAST_PACKAGE, null)
        val lastAt = prefs.getLong(KEY_LAST_AT, 0L)
        val isNewOpening = last != packageName || atMillis - lastAt > 45_000L
        val edit = prefs.edit().putString(KEY_LAST_PACKAGE, packageName).putLong(KEY_LAST_AT, atMillis)
        if (isNewOpening) {
            edit.putInt(KEY_OPENINGS, prefs.getInt(KEY_OPENINGS, 0) + 1)
            edit.putInt(KEY_OPEN_PREFIX + packageName, prefs.getInt(KEY_OPEN_PREFIX + packageName, 0) + 1)
            if (last != null && last != packageName && atMillis - lastAt < 90_000L) {
                edit.putInt(KEY_SWITCHES, prefs.getInt(KEY_SWITCHES, 0) + 1)
            }
        }
        edit.apply()
    }

    @Synchronized
    fun recordBlockedAttempt(context: Context, packageName: String, atMillis: Long = System.currentTimeMillis()) {
        val prefs = preparedPrefs(context, atMillis)
        prefs.edit()
            .putInt(KEY_BLOCKS, prefs.getInt(KEY_BLOCKS, 0) + 1)
            .putInt(KEY_BLOCK_PREFIX + packageName, prefs.getInt(KEY_BLOCK_PREFIX + packageName, 0) + 1)
            .apply()
    }

    @Synchronized
    fun recordPassRequest(context: Context, atMillis: Long = System.currentTimeMillis()) {
        val prefs = preparedPrefs(context, atMillis)
        prefs.edit().putInt(KEY_PASSES, prefs.getInt(KEY_PASSES, 0) + 1).apply()
    }

    @Synchronized
    fun recordShieldDrop(context: Context, atMillis: Long = System.currentTimeMillis()) {
        val prefs = preparedPrefs(context, atMillis)
        prefs.edit().putInt(KEY_SHIELD_DROPS, prefs.getInt(KEY_SHIELD_DROPS, 0) + 1).apply()
    }

    @Synchronized
    fun recordShieldState(
        context: Context,
        armed: Boolean,
        authorizedPause: Boolean = false,
        atMillis: Long = System.currentTimeMillis()
    ) {
        val prefs = preparedPrefs(context, atMillis)
        val initialized = prefs.getBoolean(KEY_SHIELD_INITIALIZED, false)
        val wasArmed = prefs.getBoolean(KEY_SHIELD_ARMED, armed)
        val edit = prefs.edit()
            .putBoolean(KEY_SHIELD_INITIALIZED, true)
            .putBoolean(KEY_SHIELD_ARMED, armed)
        if (shouldCountShieldDrop(initialized, wasArmed, armed, authorizedPause)) {
            edit.putInt(KEY_SHIELD_DROPS, prefs.getInt(KEY_SHIELD_DROPS, 0) + 1)
        }
        edit.apply()
    }

    internal fun shouldCountShieldDrop(
        initialized: Boolean,
        wasArmed: Boolean,
        armed: Boolean,
        authorizedPause: Boolean
    ): Boolean = initialized && wasArmed && !armed && !authorizedPause

    private fun preparedPrefs(context: Context, now: Long) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).also { prefs ->
            val today = dayKey(now)
            if (prefs.getString(KEY_DAY, null) != today) {
                prefs.edit().clear().putString(KEY_DAY, today)
                    .putString("mode", NarrativeSettingsStore.readMode(context).name).apply()
            }
        }

    internal fun ledger(context: Context, now: Long): LocalLedger {
        val prefs = preparedPrefs(context, now)
        return LocalLedger(
            openings = prefs.getInt(KEY_OPENINGS, 0),
            switches = prefs.getInt(KEY_SWITCHES, 0),
            blocks = prefs.getInt(KEY_BLOCKS, 0),
            passes = prefs.getInt(KEY_PASSES, 0),
            shieldDrops = prefs.getInt(KEY_SHIELD_DROPS, 0),
            appOpenings = prefs.all.filterKeys { it.startsWith(KEY_OPEN_PREFIX) }
                .mapKeys { it.key.removePrefix(KEY_OPEN_PREFIX) }.mapValues { it.value as? Int ?: 0 },
            appBlocks = prefs.all.filterKeys { it.startsWith(KEY_BLOCK_PREFIX) }
                .mapKeys { it.key.removePrefix(KEY_BLOCK_PREFIX) }.mapValues { it.value as? Int ?: 0 }
        )
    }

    private fun dayKey(now: Long): String = Instant.ofEpochMilli(now)
        .atZone(ZoneId.systemDefault()).toLocalDate().toString()
}

internal data class LocalLedger(
    val openings: Int,
    val switches: Int,
    val blocks: Int,
    val passes: Int,
    val shieldDrops: Int,
    val appOpenings: Map<String, Int>,
    val appBlocks: Map<String, Int>
)

object NarrativeSnapshotReader {
    fun read(context: Context, remoteScore: Int? = null, now: Long = System.currentTimeMillis()): NarrativeSnapshot {
        val appContext = context.applicationContext
        val ledger = NarrativeTelemetryStore.ledger(appContext, now)
        val usageGranted = hasUsageAccess(appContext)
        val selected = FocusCategory.entries.flatMap { category ->
            GateStateStore.getPackages(appContext, category).map { it to category }
        }.toMap()
        val usage = if (usageGranted) readUsage(appContext, selected, now) else UsageLedger.Empty

        val openings = if (usageGranted) usage.openings else ledger.openings
        val switches = if (usageGranted) usage.switches else ledger.switches
        val totalMinutes = usage.totalMillis.div(60_000L).toInt()
        val nightMinutes = usage.nightMillis.div(60_000L).toInt()
        val attentionDamage = (openings * 1.35f + switches * 1.15f).roundToInt().coerceIn(0, 100)
        val willDamage = (ledger.blocks * 9 + ledger.passes * 11 + ledger.shieldDrops * 26).coerceIn(0, 100)
        val rhythmDamage = (nightMinutes * 1.8f).roundToInt().coerceIn(0, 100)
        val presenceDamage = (totalMinutes / 2.8f).roundToInt().coerceIn(0, 100)
        val assessment = NarrativeSeverityEvaluator.evaluate(
            attention = attentionDamage,
            will = willDamage,
            rhythm = rhythmDamage,
            presence = presenceDamage,
            remoteScore = remoteScore ?: GateStateStore.currentScore(appContext)
        )
        val attention = systemIntegrityFromDamage(attentionDamage)
        val will = systemIntegrityFromDamage(willDamage)
        val rhythm = systemIntegrityFromDamage(rhythmDamage)
        val presence = systemIntegrityFromDamage(presenceDamage)
        val integrity = assessment.integrity
        val stage = assessment.stage
        val memory = NarrativeMemoryStore.update(appContext, integrity, now)

        val packages = (selected.keys + ledger.appBlocks.keys + ledger.appOpenings.keys).distinct()
        val apps = packages.mapNotNull { packageName ->
            val minutes = usage.byPackageMillis[packageName]?.div(60_000L)?.toInt() ?: 0
            val appOpenings = if (usageGranted) usage.byPackageOpenings[packageName] ?: 0
                else ledger.appOpenings[packageName] ?: 0
            val blocks = ledger.appBlocks[packageName] ?: 0
            if (minutes == 0 && appOpenings == 0 && blocks == 0) return@mapNotNull null
            NarrativeAppTrace(
                packageName = packageName,
                label = GateStateStore.appNameForPackage(appContext, packageName),
                category = selected[packageName]?.label ?: "Perímetro",
                minutes = minutes,
                openings = appOpenings,
                blockedAttempts = blocks
            )
        }.sortedByDescending { it.minutes * 2 + it.openings + it.blockedAttempts * 5 }.take(8)

        val evidence = buildList {
            add(NarrativeEvidence("Colonia de interrupción", "$openings aperturas y $switches cambios de contexto observados hoy.", "$openings", "attention", attentionDamage))
            add(NarrativeEvidence("Extracción de presencia", "$totalMinutes minutos entregados a aplicaciones dentro del perímetro.", "${totalMinutes}m", "presence", presenceDamage))
            add(NarrativeEvidence("Actividad nocturna", "$nightMinutes minutos ocurrieron durante el periodo nocturno narrativo.", "${nightMinutes}m", "rhythm", rhythmDamage))
            add(NarrativeEvidence("Presión sobre la compuerta", "${ledger.blocks} bloqueos, ${ledger.passes} passes y ${ledger.shieldDrops} caídas del escudo.", "${ledger.blocks + ledger.passes + ledger.shieldDrops}", "will", willDamage))
            if (memory.scars > 0) add(NarrativeEvidence("Tejido cicatrizado", "${memory.scars} ciclos intensos fueron contenidos y dejaron memoria orgánica.", "${memory.scars}", "recovery", 18))
        }.sortedByDescending { it.severity }

        return NarrativeSnapshot(
            generatedAtMillis = now,
            usageAccessGranted = usageGranted,
            stage = stage,
            integrity = integrity,
            attention = attention,
            will = will,
            rhythm = rhythm,
            presence = presence,
            totalMinutes = totalMinutes,
            openings = openings,
            contextSwitches = switches,
            nightMinutes = nightMinutes,
            blockedAttempts = ledger.blocks,
            passesRequested = ledger.passes,
            shieldDrops = ledger.shieldDrops,
            recovering = memory.recovering,
            scars = memory.scars,
            historicalMinimum = memory.lowestIntegrity,
            apps = apps,
            evidence = evidence
        )
    }

    fun hasUsageAccess(context: Context): Boolean {
        val manager = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            manager.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            manager.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    @Suppress("DEPRECATION")
    private fun readUsage(context: Context, selected: Map<String, FocusCategory>, now: Long): UsageLedger {
        val zone = ZoneId.systemDefault()
        val start = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val byPackageMillis = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, now)
            .filter { it.packageName in selected }
            .associate { it.packageName to it.totalTimeInForeground.coerceAtLeast(0L) }
        val transitions = mutableListOf<UsageTransition>()
        val events = manager.queryEvents(start, now)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
            ) {
                transitions += UsageTransition(
                    packageName = event.packageName.orEmpty(),
                    atMillis = event.timeStamp,
                    foreground = event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                )
            }
        }
        val eventSummary = summarizeUsageTransitions(
            transitions = transitions,
            selectedPackages = selected.keys,
            excludedNightPackages = nightUsageExclusions(context),
            startMillis = start,
            endMillis = now,
            zone = zone
        )
        return UsageLedger(
            totalMillis = byPackageMillis.values.sum(),
            nightMillis = eventSummary.nightMillis,
            openings = eventSummary.openings,
            switches = eventSummary.switches,
            byPackageMillis = byPackageMillis,
            byPackageOpenings = eventSummary.byPackageOpenings
        )
    }

    private fun nightUsageExclusions(context: Context): Set<String> {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        @Suppress("DEPRECATION")
        val launchers = context.packageManager.queryIntentActivities(homeIntent, 0)
            .mapNotNullTo(mutableSetOf()) { it.activityInfo?.packageName }
        return launchers + context.packageName + "com.android.systemui"
    }

    internal fun nightOverlap(start: Long, end: Long, zone: ZoneId): Long {
        if (end <= start) return 0L
        val date = Instant.ofEpochMilli(start).atZone(zone).toLocalDate()
        val dayStart = date.atStartOfDay(zone)
        val earlyEnd = dayStart.plusHours(6)
        val lateStart = dayStart.plusHours(22)
        val dayEnd = dayStart.plusDays(1)
        return overlap(start, end, dayStart, earlyEnd) + overlap(start, end, lateStart, dayEnd)
    }

    private fun overlap(start: Long, end: Long, rangeStart: ZonedDateTime, rangeEnd: ZonedDateTime): Long {
        val left = maxOf(start, rangeStart.toInstant().toEpochMilli())
        val right = minOf(end, rangeEnd.toInstant().toEpochMilli())
        return (right - left).coerceAtLeast(0L)
    }
}

internal data class UsageTransition(
    val packageName: String,
    val atMillis: Long,
    val foreground: Boolean
)

internal data class UsageEventSummary(
    val nightMillis: Long,
    val openings: Int,
    val switches: Int,
    val byPackageOpenings: Map<String, Int>
)

/**
 * Attention/presence remain scoped to configured apps. Rhythm is different:
 * it measures time spent in any foreground app during 22:00–06:00, excluding
 * FocusGate itself, System UI and launchers so an idle home screen is not
 * mistaken for intentional late-night use.
 */
internal fun summarizeUsageTransitions(
    transitions: List<UsageTransition>,
    selectedPackages: Set<String>,
    excludedNightPackages: Set<String>,
    startMillis: Long,
    endMillis: Long,
    zone: ZoneId
): UsageEventSummary {
    var nightMillis = 0L
    var activeNightPackage: String? = null
    var activeNightSince = startMillis
    var lastSelectedPackage: String? = null
    var openings = 0
    var switches = 0
    val byPackageOpenings = mutableMapOf<String, Int>()

    transitions.asSequence()
        .filter { it.atMillis in startMillis..endMillis && it.packageName.isNotBlank() }
        .sortedBy(UsageTransition::atMillis)
        .forEach { transition ->
            if (transition.foreground) {
                activeNightPackage?.let {
                    nightMillis += NarrativeSnapshotReader.nightOverlap(
                        activeNightSince,
                        transition.atMillis,
                        zone
                    )
                }
                activeNightPackage = transition.packageName
                    .takeUnless(excludedNightPackages::contains)
                activeNightSince = transition.atMillis

                if (transition.packageName in selectedPackages) {
                    if (
                        lastSelectedPackage != null &&
                        lastSelectedPackage != transition.packageName
                    ) switches++
                    lastSelectedPackage = transition.packageName
                    openings++
                    byPackageOpenings[transition.packageName] =
                        (byPackageOpenings[transition.packageName] ?: 0) + 1
                }
            } else if (transition.packageName == activeNightPackage) {
                nightMillis += NarrativeSnapshotReader.nightOverlap(
                    activeNightSince,
                    transition.atMillis,
                    zone
                )
                activeNightPackage = null
            }
        }

    activeNightPackage?.let {
        nightMillis += NarrativeSnapshotReader.nightOverlap(activeNightSince, endMillis, zone)
    }
    return UsageEventSummary(
        nightMillis = nightMillis,
        openings = openings,
        switches = switches,
        byPackageOpenings = byPackageOpenings
    )
}

internal fun systemIntegrityFromDamage(damage: Int): Int = 100 - damage.coerceIn(0, 100)

private data class NarrativeMemory(val recovering: Boolean, val scars: Int, val lowestIntegrity: Int)

private object NarrativeMemoryStore {
    private const val PREFS = "focusgate_narrative_memory"

    @Synchronized
    fun update(context: Context, currentIntegrity: Int, now: Long): NarrativeMemory {
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        val today=Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        val previousDay=prefs.getString("day",today) ?: today
        val previousIntegrity=prefs.getInt("last_integrity",currentIntegrity)
        val previousLow=prefs.getInt("lowest_integrity",currentIntegrity)
        var scars=prefs.getInt("scars",0)
        var recoveryDay=prefs.getString("recovery_day","")
        if(previousDay!=today && previousIntegrity<=53 && currentIntegrity>=71){
            scars=(scars+1).coerceAtMost(7)
            recoveryDay=today
        }
        val recovering=recoveryDay==today || (previousDay==today && currentIntegrity>previousIntegrity+12)
        val lowestIntegrity=minOf(previousLow,currentIntegrity)
        prefs.edit().putString("day",today).putInt("last_integrity",currentIntegrity)
            .putInt("lowest_integrity",lowestIntegrity)
            .putInt("scars",scars).putString("recovery_day",recoveryDay).apply()
        return NarrativeMemory(recovering,scars,lowestIntegrity)
    }
}

data class NarrativeAssessment(val integrity: Int, val stage: NarrativeStage)

object NarrativeSeverityEvaluator {
    fun evaluate(attention: Int, will: Int, rhythm: Int, presence: Int, remoteScore: Int): NarrativeAssessment {
        val remoteFriction = ((100 - remoteScore.coerceIn(0, 100)) * .16f).roundToInt()
        val damage = (
            attention.coerceIn(0, 100) * .29f +
                will.coerceIn(0, 100) * .25f +
                rhythm.coerceIn(0, 100) * .21f +
                presence.coerceIn(0, 100) * .25f +
                remoteFriction
            ).roundToInt().coerceIn(0, 100)
        val integrity = 100 - damage
        val stage = when (integrity) {
            in 86..100 -> NarrativeStage.INTACT
            in 71..85 -> NarrativeStage.FATIGUE
            in 54..70 -> NarrativeStage.INOCULATION
            in 36..53 -> NarrativeStage.COLONIZATION
            in 18..35 -> NarrativeStage.NECROSIS
            else -> NarrativeStage.ASSIMILATION
        }
        return NarrativeAssessment(integrity, stage)
    }
}

private data class UsageLedger(
    val totalMillis: Long,
    val nightMillis: Long,
    val openings: Int,
    val switches: Int,
    val byPackageMillis: Map<String, Long>,
    val byPackageOpenings: Map<String, Int>
) {
    companion object {
        val Empty = UsageLedger(0L, 0L, 0, 0, emptyMap(), emptyMap())
    }
}
