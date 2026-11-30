package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

class PresetAndShieldTest {
    @Test
    fun freshInstallHasZeroPendingPresetUpdatesAndIgnoresCustomModes() {
        val defaults = ModeCatalog.defaultModes()
        val states = defaults
            .filter { !it.futureScoped && !it.id.startsWith("custom_") }
            .associate {
                it.id to ModePresetState(
                    modeId = it.id,
                    appliedVersion = CURRENT_MODE_PRESET_VERSION,
                    customized = false
                )
            }
        val customMode = ModeConfig(
            id = "custom_1234abcd",
            templateKey = "custom",
            name = "My Prep",
            iconKey = "tune",
            colorHex = "#204A39",
            category = ModeCategory.CUSTOM,
            durationMin = 40,
            apps = setOf("com.instagram.android")
        )
        val pending = PresetSyncEngine.findAvailableUpdates(
            storedModes = defaults + customMode,
            states = states,
            installedUserPackages = setOf("com.dts.freefiremax", "com.ludo.king")
        )
        assertTrue(pending.isEmpty())
    }

    @Test
    fun upgradedLegacyDbSurfacesGamingDetoxAndPreservesCustomizationsAndExclusions() {
        val latestGaming = ModeCatalog.defaultModes().first { it.id == "gaming_detox" }
        val legacyGaming = latestGaming.copy(
            durationMin = 95,
            strictMode = true,
            apps = setOf("com.pubg.imobile", "com.custom. distraction"),
            appLimitsMin = mapOf("com.pubg.imobile" to 30)
        )
        val migratedState = PresetSyncEngine.deriveStateForLegacyMigration(legacyGaming, latestGaming)
        assertEquals(1, migratedState.appliedVersion)
        assertTrue(migratedState.customized)

        val candidates = PresetSyncEngine.findAvailableUpdates(
            storedModes = listOf(legacyGaming),
            states = mapOf("gaming_detox" to migratedState),
            installedUserPackages = setOf("com.dts.freefiremax", "com.ludo.king", "com.JindoBlu.FourPlayers")
        )
        assertEquals(1, candidates.size)
        val gd = candidates.first()
        assertEquals(setOf("com.dts.freefiremax", "com.ludo.king", "com.JindoBlu.FourPlayers"), gd.installedAddedApps)
        assertTrue(gd.customized)

        // Accepting preset update adds new packages/limits while keeping custom 95m strict settings
        val (updatedGaming, updatedState) = PresetSyncEngine.applyPresetUpdate(legacyGaming, latestGaming, migratedState)
        assertEquals(95, updatedGaming.durationMin)
        assertTrue(updatedGaming.strictMode)
        assertTrue("com.custom. distraction" in updatedGaming.apps)
        assertTrue("com.dts.freefiremax" in updatedGaming.apps)
        assertTrue("com.ludo.king" in updatedGaming.apps)
        assertTrue("com.JindoBlu.FourPlayers" in updatedGaming.apps)
        assertEquals(30, updatedGaming.appLimitsMin["com.dts.freefiremax"])
        assertEquals(CURRENT_MODE_PRESET_VERSION, updatedState.appliedVersion)

        // Repeated update check returns empty
        val secondPass = PresetSyncEngine.findAvailableUpdates(
            storedModes = listOf(updatedGaming),
            states = mapOf("gaming_detox" to updatedState)
        )
        assertTrue(secondPass.isEmpty())

        // Manual removal adds removed app to excludedApps and next version update respects it
        val editedGaming = updatedGaming.copy(apps = updatedGaming.apps - "com.dts.freefiremax")
        val editedState = PresetSyncEngine.trackManualEdit(updatedGaming, editedGaming, latestGaming, updatedState)
        assertTrue("com.dts.freefiremax" in editedState.excludedApps)
        assertTrue(editedState.customized)

        val futureUpdates = PresetSyncEngine.findAvailableUpdates(
            storedModes = listOf(editedGaming),
            states = mapOf("gaming_detox" to editedState),
            targetVersion = CURRENT_MODE_PRESET_VERSION + 1
        )
        assertTrue(futureUpdates.none { "com.dts.freefiremax" in it.addedApps })

        // User-declined update suppresses prompt until a newer version arrives
        val declined = migratedState.copy(dismissedVersion = CURRENT_MODE_PRESET_VERSION)
        assertTrue(
            PresetSyncEngine.findAvailableUpdates(
                storedModes = listOf(legacyGaming),
                states = mapOf("gaming_detox" to declined)
            ).isEmpty()
        )
    }

    @Test
    fun shieldStatusSeparatesAllSixStatesAndIdleRuleDoesNotClaimActiveBlocking() {
        val mondayMorning = LocalDateTime.of(2026, 11, 30, 8, 30)
        val healthy = ShieldHealthSnapshot(
            accessibilitySettingEnabled = true,
            serviceBound = true,
            serviceInterrupted = false,
            usageStatsGranted = true,
            notificationsGranted = true,
            exactAlarmsGranted = true,
            batteryOptimizationIgnored = true,
            likelySideloadRestricted = false,
            temporarilyPaused = false
        )

        // 1. Idle configured rule (`Blocking 1 app` bug fixed): MUST be READY_ARMED, active count = 0!
        val readyStatus = ShieldStatusEvaluator.evaluate(
            health = healthy,
            nowLocal = mondayMorning,
            configuredBlockedApps = 1,
            configuredLimitsCount = 0,
            configuredPauseCount = 0,
            configuredShortsEnabled = false,
            configuredAllowlistMode = false,
            shieldSchedules = listOf(Schedule(9 * 60, 12 * 60, setOf(DayOfWeek.MONDAY)))
        )
        assertEquals(ShieldProtectionStage.READY_ARMED, readyStatus.stage)
        assertEquals(0, readyStatus.activeRestrictedAppsCount)
        assertEquals(1, readyStatus.configuredBlockedApps)
        assertNotNull(readyStatus.nextScheduled)
        assertEquals(0, readyStatus.nextScheduled?.daysAhead)
        assertEquals(9 * 60, readyStatus.nextScheduled?.startMin)
        assertFalse(readyStatus.limitedByUsageAccess)

        // 2. Active session -> ACTIVE_ENFORCING with restricted count
        val study = ModeCatalog.defaultModes().first { it.id == "study" }
        val activeStatus = ShieldStatusEvaluator.evaluate(
            health = healthy,
            nowLocal = mondayMorning,
            configuredBlockedApps = 1,
            configuredLimitsCount = 0,
            configuredPauseCount = 0,
            configuredShortsEnabled = false,
            configuredAllowlistMode = false,
            activeSessionOrModeLabel = "Study Mode",
            activeModeConfig = study
        )
        assertEquals(ShieldProtectionStage.ACTIVE_ENFORCING, activeStatus.stage)
        assertTrue(activeStatus.activeRestrictedAppsCount >= 1)
        assertTrue(activeStatus.enforcingSessionOrMode)

        // 3. Usage Access denied while limits configured -> Limited protection flagged honestly
        val limitedStatus = ShieldStatusEvaluator.evaluate(
            health = healthy.copy(usageStatsGranted = false),
            nowLocal = mondayMorning,
            configuredBlockedApps = 0,
            configuredLimitsCount = 2,
            configuredPauseCount = 0,
            configuredShortsEnabled = false,
            configuredAllowlistMode = false
        )
        assertTrue(limitedStatus.limitedByUsageAccess)
        assertEquals(ShieldProtectionStage.READY_ARMED, limitedStatus.stage)

        // 4. Interrupted service (enabled in settings but unbound/interrupted)
        val interruptedStatus = ShieldStatusEvaluator.evaluate(
            health = healthy.copy(serviceBound = false, serviceInterrupted = true),
            nowLocal = mondayMorning,
            configuredBlockedApps = 1,
            configuredLimitsCount = 0,
            configuredPauseCount = 0,
            configuredShortsEnabled = false,
            configuredAllowlistMode = false
        )
        assertEquals(ShieldProtectionStage.INTERRUPTED, interruptedStatus.stage)

        // 5. Paused (non-strict)
        val pausedStatus = ShieldStatusEvaluator.evaluate(
            health = healthy.copy(temporarilyPaused = true),
            nowLocal = mondayMorning,
            configuredBlockedApps = 1,
            configuredLimitsCount = 0,
            configuredPauseCount = 0,
            configuredShortsEnabled = false,
            configuredAllowlistMode = false
        )
        assertEquals(ShieldProtectionStage.PAUSED, pausedStatus.stage)

        // 6. Turned off
        val offStatus = ShieldStatusEvaluator.evaluate(
            health = healthy.copy(accessibilitySettingEnabled = false, serviceBound = false),
            nowLocal = mondayMorning,
            configuredBlockedApps = 1,
            configuredLimitsCount = 0,
            configuredPauseCount = 0,
            configuredShortsEnabled = false,
            configuredAllowlistMode = false
        )
        assertEquals(ShieldProtectionStage.TURNED_OFF, offStatus.stage)
        assertNull(offStatus.activeLabel)
    }
}
