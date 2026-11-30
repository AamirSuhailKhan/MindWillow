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

    @Test
    fun recoveryBackupPolicyRequiresExplicitAckAndMatchingLast4WhenProvided() {
        val code = "AB34-CD56-EF78-GH9K"
        assertEquals("AB34CD56EF78GH9K", RecoveryBackupPolicy.normalizeCode(code))
        assertEquals("GH9K", RecoveryBackupPolicy.lastFourCharacters(code))

        // Checkbox required
        assertFalse(RecoveryBackupPolicy.isBackupAcknowledged(code, acknowledgedCheckbox = false, optionalLastFourEntry = "gh9k"))
        // Wrong last-4 rejected
        assertFalse(RecoveryBackupPolicy.isBackupAcknowledged(code, acknowledgedCheckbox = true, optionalLastFourEntry = "XXXX"))
        // Lowercase / valid last-4 + checkbox accepted
        assertTrue(RecoveryBackupPolicy.isBackupAcknowledged(code, acknowledgedCheckbox = true, optionalLastFourEntry = "gh9k"))
        // Checkbox alone accepted when last-4 prompt omitted
        assertTrue(RecoveryBackupPolicy.isBackupAcknowledged(code, acknowledgedCheckbox = true))

        // Biometric enrollment requires hardware support AND caregiver opt-in
        assertFalse(RecoveryBackupPolicy.canEnrollBiometricOnPinSetup(strongBiometricAvailable = false, biometricOptInSelected = true))
        assertFalse(RecoveryBackupPolicy.canEnrollBiometricOnPinSetup(strongBiometricAvailable = true, biometricOptInSelected = false))
        assertTrue(RecoveryBackupPolicy.canEnrollBiometricOnPinSetup(strongBiometricAvailable = true, biometricOptInSelected = true))
    }

    @Test
    fun kidsBedtimeAndSchoolSchedulesOverrideAdultEmergencyAndDisallowAdAccess() {
        val kids = KidsPolicyConfig(
            kidsModeActive = false,
            approvedApps = setOf(YOUTUBE_KIDS_PKG),
            schoolSchedule = Schedule(8 * 60, 14 * 60, setOf(java.time.DayOfWeek.MONDAY)),
            bedtimeSchedule = Schedule(21 * 60, 7 * 60, java.time.DayOfWeek.entries.toSet()),
            restrictBrowser = true,
            safeBrowsing = true,
            allowYouTubeKids = true
        )
        // Monday 10:00 (School Schedule) -> unapproved social blocked with enforceWithoutEmergency=true even when active adult emergency bypass exists
        val schoolDecision = ModePolicyEngine.evaluate(
            PolicyContext(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                protectedPackages = setOf("com.android.phone"),
                nowWallMs = 1_000_000L,
                nowElapsedMs = 10_000L,
                nowLocal = java.time.LocalDateTime.of(2026, 11, 30, 10, 0),
                currentBoot = 1,
                kidsPolicy = kids,
                emergencyBypassUntilElapsed = 99_999L
            )
        )
        assertEquals(BlockAction.BLOCK_FULL, schoolDecision.action)
        assertTrue(schoolDecision.enforceWithoutEmergency)

        // Monday 22:30 (Bedtime Lock) overrides Dialer exception rules except protected system emergency calling
        val bedtimeGame = ModePolicyEngine.evaluate(
            PolicyContext(
                pkg = "com.dts.freefiremax",
                ownPkg = "com.stillfocus.app",
                protectedPackages = setOf("com.android.phone"),
                nowWallMs = 1_000_000L,
                nowElapsedMs = 10_000L,
                nowLocal = java.time.LocalDateTime.of(2026, 11, 30, 22, 30),
                currentBoot = 1,
                kidsPolicy = kids
            )
        )
        assertEquals(BlockAction.BLOCK_FULL, bedtimeGame.action)
        assertTrue(bedtimeGame.enforceWithoutEmergency)

        val emergencyDialer = ModePolicyEngine.evaluate(
            PolicyContext(
                pkg = "com.android.phone",
                ownPkg = "com.stillfocus.app",
                protectedPackages = setOf("com.android.phone"),
                nowWallMs = 1_000_000L,
                nowElapsedMs = 10_000L,
                nowLocal = java.time.LocalDateTime.of(2026, 11, 30, 22, 30),
                currentBoot = 1,
                kidsPolicy = kids
            )
        )
        assertEquals(BlockAction.ALLOW, emergencyDialer.action)
    }
}
