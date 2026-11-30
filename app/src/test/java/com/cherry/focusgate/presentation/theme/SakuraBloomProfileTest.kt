package com.cherry.focusgate.presentation.theme

import com.cherry.focusgate.narrative.NarrativeMode
import com.cherry.focusgate.narrative.NarrativeSnapshot
import com.cherry.focusgate.narrative.NarrativeStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SakuraBloomProfileTest {
    @Test
    fun `raw mode follows all six narrative stages`() {
        NarrativeStage.entries.forEach { stage ->
            val profile = SakuraBloomProfile.from(snapshot(stage = stage), NarrativeMode.RAW)
            assertEquals(stage.index, profile.stage)
        }
    }

    @Test
    fun `veiled mode remains exactly one stage behind`() {
        NarrativeStage.entries.forEach { stage ->
            val profile = SakuraBloomProfile.from(snapshot(stage = stage), NarrativeMode.VEILED)
            assertEquals((stage.index - 1).coerceAtLeast(0), profile.stage)
        }
    }

    @Test
    fun `off mode suppresses active bloom and persistent scars`() {
        val profile = SakuraBloomProfile.from(
            snapshot(stage = NarrativeStage.ASSIMILATION, scars = 8, shieldDrops = 6),
            NarrativeMode.OFF
        )
        assertEquals(SakuraBloomProfile.Clear, profile)
        assertFalse(profile.active)
    }

    @Test
    fun `strongest damaged system selects a distinct visual strain`() {
        val attention = SakuraBloomProfile.from(
            snapshot(attention = 12, will = 80, rhythm = 76, presence = 84),
            NarrativeMode.RAW
        )
        val will = SakuraBloomProfile.from(
            snapshot(attention = 82, will = 10, rhythm = 78, presence = 76),
            NarrativeMode.RAW
        )
        val rhythm = SakuraBloomProfile.from(
            snapshot(attention = 75, will = 82, rhythm = 8, presence = 79),
            NarrativeMode.RAW
        )
        val presence = SakuraBloomProfile.from(
            snapshot(attention = 80, will = 74, rhythm = 78, presence = 6),
            NarrativeMode.RAW
        )

        assertEquals(SakuraBloomStrain.ATTENTION, attention.dominantStrain)
        assertEquals(SakuraBloomStrain.WILL, will.dominantStrain)
        assertEquals(SakuraBloomStrain.RHYTHM, rhythm.dominantStrain)
        assertEquals(SakuraBloomStrain.PRESENCE, presence.dominantStrain)
    }

    @Test
    fun `recovery quiets active state but preserves repaired scar memory`() {
        val profile = SakuraBloomProfile.from(
            snapshot(
                stage = NarrativeStage.INTACT,
                integrity = 94,
                attention = 96,
                will = 98,
                rhythm = 97,
                presence = 95,
                scars = 4,
                recovering = true
            ),
            NarrativeMode.RAW
        )

        assertEquals(0, profile.stage)
        assertEquals(.5f, profile.scarMemory)
        assertTrue(profile.recovering)
        assertTrue(profile.active)
    }

    @Test
    fun `shield drops leave a will wound without changing health`() {
        val base = snapshot(stage = NarrativeStage.COLONIZATION, shieldDrops = 3)
        val profile = SakuraBloomProfile.from(base, NarrativeMode.RAW)

        assertTrue(profile.shieldWounds > 0f)
        assertEquals(48, base.integrity)
    }

    private fun snapshot(
        stage: NarrativeStage = NarrativeStage.COLONIZATION,
        integrity: Int = 48,
        attention: Int = 60,
        will: Int = 60,
        rhythm: Int = 60,
        presence: Int = 60,
        shieldDrops: Int = 0,
        scars: Int = 0,
        recovering: Boolean = false
    ): NarrativeSnapshot = NarrativeSnapshot.Empty.copy(
        stage = stage,
        integrity = integrity,
        attention = attention,
        will = will,
        rhythm = rhythm,
        presence = presence,
        shieldDrops = shieldDrops,
        scars = scars,
        recovering = recovering
    )
}
