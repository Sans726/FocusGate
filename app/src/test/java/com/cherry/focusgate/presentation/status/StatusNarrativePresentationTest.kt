package com.cherry.focusgate.presentation.status

import androidx.compose.ui.graphics.Color
import com.cherry.focusgate.narrative.NarrativeEvidence
import com.cherry.focusgate.narrative.NarrativeStage
import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusNarrativePresentationTest {

    @Test
    fun `silent stage keeps the body relaxed even with stale severity`() {
        val pose = figureMotion(integrity = 0, stage = 0)

        assertEquals(0f, pose.distress)
        assertEquals(0f, pose.tremor)
        assertEquals(0f, pose.neckBreak)
    }

    @Test
    fun `body symptoms increase continuously instead of jumping by stage`() {
        val early = figureMotion(integrity = 76, stage = 1)
        val middle = figureMotion(integrity = 47, stage = 3)
        val late = figureMotion(integrity = 9, stage = 5)

        assertTrue(early.tremor < middle.tremor)
        assertTrue(middle.tremor < late.tremor)
        assertTrue(early.spasm < middle.spasm)
        assertTrue(middle.neckBreak < late.neckBreak)
        assertTrue(late.neckBreak > .80f)
    }

    @Test
    fun `veiled stage caps physical deterioration before explicit assimilation`() {
        val veiled = figureMotion(integrity = 0, stage = 3)
        val raw = figureMotion(integrity = 0, stage = 5)

        assertEquals(.64f, veiled.distress)
        assertEquals(1f, raw.distress)
        assertTrue(veiled.neckBreak < raw.neckBreak)
    }

    @Test
    fun `critical motion has violent irregular peaks separated by rest`() {
        val calm = figureMotion(integrity = 100, stage = 0)
        val critical = figureMotion(integrity = 4, stage = 5)
        val phases = (0..360).map { it / 360f * (PI * 2f).toFloat() }
        val calmFrames = phases.map { figureMotionFrame(it, calm) }
        val criticalFrames = phases.map { figureMotionFrame(it, critical) }
        val calmRange = calmFrames.maxOf { it.headRotation } - calmFrames.minOf { it.headRotation }
        val criticalRange = criticalFrames.maxOf { it.headRotation } - criticalFrames.minOf { it.headRotation }

        assertTrue(criticalRange > calmRange * 8f)
        assertTrue(criticalFrames.maxOf { it.impulse } > .80f)
        assertTrue(criticalFrames.count { it.impulse < .05f } > criticalFrames.size / 3)
    }

    @Test
    fun `xray delays recognizable parasites until the final reveal`() {
        val intact = xrayProfile(integrity = 96, stage = 0)
        val ambiguous = xrayProfile(integrity = 43, stage = 3)
        val critical = xrayProfile(integrity = 5, stage = 5)

        assertEquals(0f, intact.anomaly)
        assertTrue(ambiguous.anomaly > 0f)
        assertEquals(0f, ambiguous.parasites)
        assertTrue(critical.colonies > .90f)
        assertTrue(critical.parasites > .90f)
    }

    @Test
    fun `xray makes the whole outer body translucent`() {
        assertEquals(1f, figureBodyAlpha(examination = 0f))
        assertEquals(.28f, figureBodyAlpha(examination = 1f), .0001f)
    }

    @Test
    fun `earrings counter rotate with head inertia`() {
        val motion = figureMotion(integrity = 30, stage = 4)
        val neutralFrame = figureMotionFrame(1.2f, motion).copy(headRotation = 0f)
        val snappedFrame = neutralFrame.copy(headRotation = 20f)
        val neutral = earringAngle(1f, phase = 1.2f, motion = motion, frame = neutralFrame)
        val snapped = earringAngle(1f, phase = 1.2f, motion = motion, frame = snappedFrame)

        assertTrue(snapped < neutral - 21f)
    }

    @Test
    fun `critical earrings inherit the erratic energy of the body`() {
        val calm = figureMotion(integrity = 100, stage = 0)
        val critical = figureMotion(integrity = 3, stage = 5)
        val phases = (0..360).map { it / 360f * (PI * 2f).toFloat() }
        fun range(motion: FigureMotion): Float {
            val angles = phases.map { phase ->
                earringAngle(1f, phase, motion, figureMotionFrame(phase, motion))
            }
            return angles.max() - angles.min()
        }

        assertTrue(range(critical) > range(calm) * 12f)
    }

    @Test
    fun `skin remains neutral independently from the active theme`() {
        assertEquals(Color(0xFFD8DEE9), FigureSkinColor)
        assertEquals(Color(0xFF91A7C0), FigureSkinEdgeColor)
    }

    @Test
    fun `earring impulse loses energy instead of looping at constant amplitude`() {
        val firstPeak = dampedOscillation(phase = .37f + PI.toFloat() / 22f, center = .37f)
        val laterPeak = dampedOscillation(
            phase = .37f + PI.toFloat() / 22f + PI.toFloat() * 4f / 11f,
            center = .37f
        )

        assertTrue(firstPeak > 0f)
        assertTrue(kotlin.math.abs(laterPeak) < kotlin.math.abs(firstPeak) * .40f)
    }

    @Test
    fun `system language reads high as healthy and low as failing`() {
        assertEquals("nominal", statusCondition(100, truthRevealed = false))
        assertEquals("variable", statusCondition(62, truthRevealed = false))
        assertEquals("respuesta mínima", statusCondition(4, truthRevealed = false))
        assertEquals("ocupado", statusCondition(4, truthRevealed = true))
    }

    @Test
    fun `parasite vocabulary is reserved for assimilation`() {
        NarrativeStage.entries.dropLast(1).forEach { stage ->
            val language = statusLanguage(stage)
            assertFalse(language.system.contains("PARASITE"))
            assertFalse(language.appsSection.contains("PARÁSITOS"))
        }

        val assimilated = statusLanguage(NarrativeStage.ASSIMILATION)
        assertTrue(assimilated.system.contains("PARASITE"))
        assertTrue(assimilated.appsSection.contains("PARÁSITOS"))
        assertFalse(statusInterpretation("attention", 40, truthRevealed = false).contains("organismo"))
        assertTrue(statusInterpretation("attention", 40, truthRevealed = true).contains("organismos"))
    }

    @Test
    fun `evidence keeps its euphemism until the truth is revealed`() {
        val evidence = NarrativeEvidence(
            title = "Colonia de interrupción",
            detail = "detalle",
            value = "9",
            kind = "attention",
            severity = 40
        )

        assertEquals("Interrupciones observadas", statusEvidenceTitle(evidence, NarrativeStage.COLONIZATION))
        assertEquals("Colonia de interrupción", statusEvidenceTitle(evidence, NarrativeStage.ASSIMILATION))
    }
}
