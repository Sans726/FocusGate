package com.cherry.focusgate.presentation.theme

import com.cherry.focusgate.narrative.NarrativeMode
import com.cherry.focusgate.narrative.NarrativeSnapshot

internal enum class SakuraBloomStrain {
    ATTENTION,
    WILL,
    RHYTHM,
    PRESENCE,
    BALANCED
}

/**
 * A visual projection of the existing narrative state. It never invents a second health value:
 * every bloom, tear and stain is derived from the same snapshot that drives the Figure.
 */
internal data class SakuraBloomProfile(
    val stage: Int,
    val intensity: Float,
    val attentionBloom: Float,
    val willTears: Float,
    val rhythmDamp: Float,
    val presenceVeins: Float,
    val shieldWounds: Float,
    val scarMemory: Float,
    val recovering: Boolean,
    val dominantStrain: SakuraBloomStrain
) {
    val active: Boolean get() = stage > 0 || scarMemory > 0f

    companion object {
        val Clear = SakuraBloomProfile(
            stage = 0,
            intensity = 0f,
            attentionBloom = 0f,
            willTears = 0f,
            rhythmDamp = 0f,
            presenceVeins = 0f,
            shieldWounds = 0f,
            scarMemory = 0f,
            recovering = true,
            dominantStrain = SakuraBloomStrain.BALANCED
        )

        fun from(snapshot: NarrativeSnapshot, mode: NarrativeMode): SakuraBloomProfile {
            if (mode == NarrativeMode.OFF) return Clear

            val presentedStage = when (mode) {
                NarrativeMode.OFF -> 0
                NarrativeMode.VEILED -> (snapshot.stage.index - 1).coerceAtLeast(0)
                NarrativeMode.RAW -> snapshot.stage.index
            }
            val stageCeiling = when (presentedStage) {
                0 -> .08f
                1 -> .28f
                2 -> .46f
                3 -> .64f
                4 -> .82f
                else -> 1f
            }
            val stageFloor = when (presentedStage) {
                0 -> 0f
                1 -> .12f
                2 -> .30f
                3 -> .48f
                4 -> .66f
                else -> .84f
            }
            val rawDamage = (100 - snapshot.integrity.coerceIn(0, 100)) / 100f
            val intensity = rawDamage.coerceIn(stageFloor, stageCeiling)

            fun deficit(value: Int): Float = (100 - value.coerceIn(0, 100)) / 100f

            val strains = linkedMapOf(
                SakuraBloomStrain.ATTENTION to deficit(snapshot.attention),
                SakuraBloomStrain.WILL to deficit(snapshot.will),
                SakuraBloomStrain.RHYTHM to deficit(snapshot.rhythm),
                SakuraBloomStrain.PRESENCE to deficit(snapshot.presence)
            )
            val strongest = strains.maxByOrNull { it.value }
            val weakest = strains.minByOrNull { it.value }
            val dominant = if (
                strongest == null || weakest == null || strongest.value - weakest.value < .12f
            ) SakuraBloomStrain.BALANCED else strongest.key

            return SakuraBloomProfile(
                stage = presentedStage,
                intensity = intensity,
                attentionBloom = strains.getValue(SakuraBloomStrain.ATTENTION) * intensity,
                willTears = strains.getValue(SakuraBloomStrain.WILL) * intensity,
                rhythmDamp = strains.getValue(SakuraBloomStrain.RHYTHM) * intensity,
                presenceVeins = strains.getValue(SakuraBloomStrain.PRESENCE) * intensity,
                shieldWounds = (snapshot.shieldDrops / 4f).coerceIn(0f, 1f) * intensity,
                scarMemory = (snapshot.scars / 8f).coerceIn(0f, 1f),
                recovering = snapshot.recovering,
                dominantStrain = dominant
            )
        }
    }
}
