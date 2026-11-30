package com.cherry.focusgate

import androidx.compose.ui.graphics.Color
import com.cherry.focusgate.presentation.profile.editProfileSaveGradientV68
import com.cherry.focusgate.presentation.profile.profileTabSelectionColorsV66
import com.cherry.focusgate.presentation.main.sealActionGradientV67
import com.cherry.focusgate.presentation.main.passIntentInputSurfaceV69
import com.cherry.focusgate.presentation.main.passIntentInputTextColorV69
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

class SakuraWashiThemeTest {
    private val palette = focusGatePalette(FocusGateThemeId.SAKURA_WASHI)

    @Test
    fun `theme identity is stable for persisted preferences`() {
        assertEquals("SAKURA_WASHI", FocusGateThemeId.SAKURA_WASHI.name)
        assertEquals("Sakura Washi", FocusGateThemeId.SAKURA_WASHI.label)
        assertEquals("Sakura", FocusGateThemeId.SAKURA_WASHI.shortLabel)
    }

    @Test
    fun `washi palette is warm light paper with readable sumi text`() {
        assertTrue(palette.isLight)
        assertTrue(palette.bg1.red > palette.bg1.blue + .08f)
        assertTrue(contrast(palette.text, palette.surfaceHigh) >= 7.0)
        assertTrue(contrast(palette.textMuted, palette.surfaceHigh) >= 4.5)
    }

    @Test
    fun `sakura semantics are not a nord light recolor mapping`() {
        val nord = focusGatePalette(FocusGateThemeId.NORD_LIGHT)
        val sakuraColors = listOf(palette.bg0, palette.bg1, palette.bg2, palette.gate, palette.pass, palette.security, palette.profile)
        val nordColors = listOf(nord.bg0, nord.bg1, nord.bg2, nord.gate, nord.pass, nord.security, nord.profile)

        val averageDistance = sakuraColors.zip(nordColors).map { (sakura, polar) -> distance(sakura, polar) }.average()
        assertTrue("palette must remain materially distinct from Nord Mist", averageDistance >= .18)
        assertTrue("the seal needs a vermilion identity", palette.profile.red > palette.profile.blue * 1.8f)
        assertTrue("the security tone needs a muted sakura identity", palette.security.red > palette.security.green)
    }

    @Test
    fun `profile tabs stay within sumi vermilion and sakura instead of nord blue`() {
        val colors = profileTabSelectionColorsV66(palette)

        assertEquals(3, colors.size)
        colors.forEach { color ->
            assertTrue("selected Sakura tabs must remain warm", color.red > color.blue * 1.35f)
        }
        assertTrue(colors.none { distance(it, palette.info) < .10 })
    }

    @Test
    fun `primary gate action stays light and warm in Sakura`() {
        val colors = sealActionGradientV67(palette, palette.warning)

        assertEquals(3, colors.size)
        colors.forEach { color ->
            assertTrue("Sakura gate action must stay warm", color.red > color.blue * 1.08f)
            assertTrue("Sakura gate action must not become muddy", luminance(color) > .30)
        }
        assertTrue(colors.none { distance(it, palette.info) < .10 })
    }

    @Test
    fun `edit profile save action stays light and warm in Sakura`() {
        val colors = editProfileSaveGradientV68(palette, palette.profile)

        assertEquals(3, colors.size)
        colors.forEach { color ->
            assertTrue("Sakura profile save action must stay warm", color.red > color.blue * 1.08f)
            assertTrue("Sakura profile save action must not become muddy", luminance(color) > .30)
            assertTrue("Sumi text must remain readable on Sakura save action", contrast(palette.text, color) >= 4.5)
        }
        assertTrue(colors.none { distance(it, palette.info) < .10 })
    }

    @Test
    fun `pass intent input uses readable ink on every light theme`() {
        FocusGateThemeId.entries
            .map(::focusGatePalette)
            .filter { it.isLight }
            .forEach { lightPalette ->
                val surface = passIntentInputSurfaceV69(lightPalette)
                val ink = passIntentInputTextColorV69(lightPalette)

                assertTrue(
                    "Pass input text must remain readable in ${lightPalette.id}",
                    contrast(ink, surface) >= 4.5
                )
                assertTrue("Pass input surface must be opaque in light themes", surface.alpha == 1f)
            }
    }

    private fun contrast(a: Color, b: Color): Double {
        val light = max(luminance(a), luminance(b))
        val dark = min(luminance(a), luminance(b))
        return (light + .05) / (dark + .05)
    }

    private fun luminance(color: Color): Double {
        fun channel(value: Float): Double {
            val component = value.toDouble()
            return if (component <= .04045) component / 12.92 else ((component + .055) / 1.055).pow(2.4)
        }
        return .2126 * channel(color.red) + .7152 * channel(color.green) + .0722 * channel(color.blue)
    }

    private fun distance(a: Color, b: Color): Double = sqrt(
        (a.red - b.red).toDouble().pow(2) +
            (a.green - b.green).toDouble().pow(2) +
            (a.blue - b.blue).toDouble().pow(2)
    )
}
