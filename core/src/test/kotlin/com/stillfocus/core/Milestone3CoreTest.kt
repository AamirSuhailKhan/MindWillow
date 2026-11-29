package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class Milestone3CoreTest {

    @Test
    fun adfree_flavor_never_initializes_ads_and_child_context_blocks_both_ads_and_billing() {
        assertFalse(AdSafetyPolicy.canInitializeAdsSdk(adsBuildEnabled = false, UserAgeContext.ADULT_18_PLUS, kidsModeActive = false))
        assertFalse(AdSafetyPolicy.canInitializeAdsSdk(adsBuildEnabled = true, UserAgeContext.UNKNOWN, kidsModeActive = false))
        assertFalse(AdSafetyPolicy.canInitializeAdsSdk(adsBuildEnabled = true, UserAgeContext.UNDER_18, kidsModeActive = false))
        assertFalse(AdSafetyPolicy.canInitializeAdsSdk(adsBuildEnabled = true, UserAgeContext.ADULT_18_PLUS, kidsModeActive = true))
        assertTrue(AdSafetyPolicy.canInitializeAdsSdk(adsBuildEnabled = true, UserAgeContext.ADULT_18_PLUS, kidsModeActive = false))

        assertFalse(AdSafetyPolicy.canInitializeBilling(UserAgeContext.UNKNOWN, kidsModeActive = false))
        assertFalse(AdSafetyPolicy.canInitializeBilling(UserAgeContext.UNDER_18, kidsModeActive = false))
        assertFalse(AdSafetyPolicy.canInitializeBilling(UserAgeContext.ADULT_18_PLUS, kidsModeActive = true))
        assertTrue(AdSafetyPolicy.canInitializeBilling(UserAgeContext.ADULT_18_PLUS, kidsModeActive = false))

        assertTrue(AdSafetyPolicy.shouldResetAdsSession(wasAdultEligible = true, nowAdultEligible = false))
        assertFalse(AdSafetyPolicy.shouldResetAdsSession(wasAdultEligible = false, nowAdultEligible = true))
    }

    @Test
    fun parent_session_expires_after_window_revokes_in_kids_mode_and_requires_fresh_reauth_for_sensitive_actions() {
        val t0 = 1_000_000L
        assertTrue(ParentSessionPolicy.hasValidUnlock(pinSet = true, unlockedAtElapsedMs = t0, nowElapsedMs = t0 + 299_999L, kidsModeActive = false))
        assertFalse(ParentSessionPolicy.hasValidUnlock(pinSet = true, unlockedAtElapsedMs = t0, nowElapsedMs = t0 + 300_000L, kidsModeActive = false))
        assertFalse(ParentSessionPolicy.hasValidUnlock(pinSet = true, unlockedAtElapsedMs = t0, nowElapsedMs = t0 - 1L, kidsModeActive = false))
        assertFalse(ParentSessionPolicy.hasValidUnlock(pinSet = true, unlockedAtElapsedMs = t0, nowElapsedMs = t0 + 1_000L, kidsModeActive = true))
        assertFalse(ParentSessionPolicy.hasValidUnlock(pinSet = true, unlockedAtElapsedMs = null, nowElapsedMs = t0, kidsModeActive = false))

        assertFalse(ParentSessionPolicy.requiresFreshReauth(pinSet = true, ParentSensitiveAction.VIEW_PARENT_AREA))
        assertTrue(ParentSessionPolicy.requiresFreshReauth(pinSet = true, ParentSensitiveAction.CHANGE_PIN))
        assertTrue(ParentSessionPolicy.requiresFreshReauth(pinSet = true, ParentSensitiveAction.REMOVE_PIN))
        assertTrue(ParentSessionPolicy.requiresFreshReauth(pinSet = true, ParentSensitiveAction.DELETE_ALL_DATA))
        assertTrue(ParentSessionPolicy.requiresFreshReauth(pinSet = true, ParentSensitiveAction.RESTORE_PARENT_CONFIG))
        assertFalse(ParentSessionPolicy.requiresFreshReauth(pinSet = false, ParentSensitiveAction.DELETE_ALL_DATA))
    }

    @Test
    fun parseDomainRuleInput_matches_canonical_browser_normalization_and_reports_invalid_tokens() {
        val res = parseDomainRuleInput("https://www.Instagram.com/reels/, m.youtube.com; bad host, reddit.com/")
        assertEquals(setOf("instagram.com", "m.youtube.com", "reddit.com"), res.normalized)
        assertEquals(listOf("bad host"), res.rejected)
    }
}
