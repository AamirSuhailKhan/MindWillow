package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UiAndAppearanceTest {
    @Test
    fun appearanceModeDefaultsNewInstallToSystemAndPreservesLegacyPreference() {
        // Brand new install -> defaults cleanly to SYSTEM
        assertEquals(
            AppearanceMode.SYSTEM,
            AppearanceMode.resolveInitial(persistedMode = null, hasLegacyDarkKey = false, legacyDarkValue = false)
        )
        // Upgraded user who explicitly turned Dark ON keeps DARK
        assertEquals(
            AppearanceMode.DARK,
            AppearanceMode.resolveInitial(persistedMode = null, hasLegacyDarkKey = true, legacyDarkValue = true)
        )
        // Upgraded user who explicitly had Light keeps LIGHT
        assertEquals(
            AppearanceMode.LIGHT,
            AppearanceMode.resolveInitial(persistedMode = null, hasLegacyDarkKey = true, legacyDarkValue = false)
        )
        // Explicit new storage key overrides legacy flag
        assertEquals(
            AppearanceMode.SYSTEM,
            AppearanceMode.resolveInitial(persistedMode = "system", hasLegacyDarkKey = true, legacyDarkValue = false)
        )

        // Effective dark resolution reacts to Android system uiMode only under SYSTEM
        assertTrue(AppearanceMode.resolveEffectiveDark(AppearanceMode.SYSTEM, systemInDarkMode = true))
        assertFalse(AppearanceMode.resolveEffectiveDark(AppearanceMode.SYSTEM, systemInDarkMode = false))
        assertFalse(AppearanceMode.resolveEffectiveDark(AppearanceMode.LIGHT, systemInDarkMode = true))
        assertTrue(AppearanceMode.resolveEffectiveDark(AppearanceMode.DARK, systemInDarkMode = false))
    }

    @Test
    fun responsiveLayoutPolicyAdaptsAcross320DpThrough600DpAnd2xFontScale() {
        val widths = listOf(320, 360, 393, 412, 430)
        // Standard 1.0x portrait keeps 3-col controls and standard 5-item bottom nav
        for (w in widths) {
            val spec1x = ResponsiveLayoutPolicy.evaluate(widthDp = w, fontScale = 1.0f)
            assertFalse(spec1x.useNavigationRail)
            if (w >= 360) {
                assertFalse(spec1x.stackedTimerKinds)
                assertEquals(3, spec1x.presetColumns)
                assertEquals(3, spec1x.favouriteColumns)
                assertFalse(spec1x.useAdaptiveNavMenu)
            } else {
                // Ultra-compact 320dp portrait wraps proactively to prevent clipping
                assertTrue(spec1x.stackedTimerKinds)
                assertEquals(2, spec1x.presetColumns)
                assertTrue(spec1x.useAdaptiveNavMenu)
            }
        }

        // At 1.5x..2.0x across 320..430dp portrait: stack timer kinds, 2-col presets, adaptive nav menu, metadata outside ring
        for (scale in listOf(1.5f, 2.0f)) {
            for (w in widths) {
                val specLarge = ResponsiveLayoutPolicy.evaluate(widthDp = w, fontScale = scale)
                assertTrue(specLarge.stackedTimerKinds, "width=$w scale=$scale")
                assertEquals(2, specLarge.presetColumns)
                assertTrue(specLarge.useAdaptiveNavMenu)
                assertTrue(specLarge.showMetadataOutsideRing)
                assertTrue(specLarge.ringDiameterDp in 196..248)
            }
        }

        // Landscape / wide (>= 600dp) switches to NavigationRail without adaptive nav menu
        val land2x = ResponsiveLayoutPolicy.evaluate(widthDp = 800, fontScale = 2.0f)
        assertTrue(land2x.useNavigationRail)
        assertFalse(land2x.useAdaptiveNavMenu)
    }
}
