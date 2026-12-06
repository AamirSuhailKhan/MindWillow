package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CompletionFeatureTest {
    @Test
    fun allTenBotanicalSpeciesResolveCleanlyAndRoundTripIntentions() {
        assertEquals(10, PlantSpecies.entries.size)
        val expectedKeys = setOf(
            "sunflower",
            "daisy",
            "lavender",
            "tulip",
            "fern",
            "bonsai",
            "succulent",
            "cherry_blossom",
            "small_oak",
            "peace_lily"
        )
        assertEquals(expectedKeys, PlantSpecies.entries.map { it.key }.toSet())
        PlantSpecies.entries.forEach { sp ->
            assertTrue(sp.displayNameEn.isNotBlank())
            assertTrue(sp.displayNameHi.isNotBlank())
            assertEquals(sp, PlantSpecies.fromKey(sp.key))
            val tagged = LivingPlantGrowth.attachPlantTag("Organic Chemistry Ch 3", sp)
            assertEquals(sp, LivingPlantGrowth.speciesForSession(99L, "Chemistry", tagged))
            assertEquals("Organic Chemistry Ch 3", LivingPlantGrowth.stripPlantTag(tagged))
        }
    }

    @Test
    fun shoppingAppsClassifySeparatelyWithoutMisclassifyingKindleStudyApp() {
        assertEquals(AppPickCategory.SHOPPING, ModeCatalog.classifyAppCategory("in.amazon.mShop.android.shopping"))
        assertEquals(AppPickCategory.SHOPPING, ModeCatalog.classifyAppCategory("com.flipkart.android"))
        assertEquals(AppPickCategory.SHOPPING, ModeCatalog.classifyAppCategory("com.meesho.supply"))
        assertEquals(AppPickCategory.STUDY_READ, ModeCatalog.classifyAppCategory("com.amazon.kindle"))
    }

    @Test
    fun notificationFilterPolicySilencesRestrictedAlertsWithoutTouchingCallsAlarmsOrOngoing() {
        val restricted = setOf("com.instagram.android", "com.JindoBlu.FourPlayers")

        // Opt-in or permission missing -> never dismisses
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                category = "social",
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = false,
                restrictedPackagesNow = restricted
            )
        )

        // Restricted non-ongoing alert with permission + user opt-in -> dismisses
        assertTrue(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                category = "social",
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = true,
                restrictedPackagesNow = restricted
            )
        )

        // Ongoing notifications, calls, alarms, own package, and unrelated apps stay untouched
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                category = "call",
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = true,
                restrictedPackagesNow = restricted
            )
        )
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                category = "msg",
                isOngoing = true,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = true,
                restrictedPackagesNow = restricted
            )
        )
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.android.deskclock",
                ownPkg = "com.stillfocus.app",
                category = "alarm",
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = true,
                restrictedPackagesNow = restricted
            )
        )
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.stillfocus.app",
                ownPkg = "com.stillfocus.app",
                category = null,
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = true,
                restrictedPackagesNow = restricted
            )
        )
    }

    @Test
    fun notificationFilterRespectsExpiredPausedModesAndEssentialExceptions() {
        val studyMode = ModeCatalog.defaultModes().first { it.id == "study" }
        val activeClock = ActiveModeClock(
            startWall = 1_000L,
            startElapsed = 1_000L,
            durationMs = 60_000L,
            bootCount = 1,
            paused = false
        )
        val nowLocal = java.time.LocalDateTime.of(2026, 12, 5, 14, 0)

        val whileRunning = NotificationFilterPolicy.resolveRestrictedPackages(
            blockedRulePackages = setOf("com.reddit.frontpage"),
            legacyAllowlistMode = false,
            legacySessionActive = true,
            legacyScheduleActive = false,
            shieldTemporarilyPaused = false,
            strictActive = false,
            timedAppBlock = TimedAppBlock(
                packages = setOf("com.zhiliaoapp.musically"),
                clock = FocusClock(
                    startWall = 1_000L,
                    startElapsed = 1_000L,
                    durationMs = 30_000L,
                    bootCount = 1
                )
            ),
            activeModeId = studyMode.id,
            activeModeClock = activeClock,
            modes = listOf(studyMode),
            nowWall = 10_000L,
            nowElapsed = 10_000L,
            bootCount = 1,
            nowLocal = nowLocal
        )
        assertTrue("com.reddit.frontpage" in whileRunning)
        assertTrue("com.zhiliaoapp.musically" in whileRunning)
        assertTrue(studyMode.apps.first() in whileRunning)

        // Outside active session/schedule, legacy Block Apps list must NOT cancel notifications.
        val whileIdleWithSavedRule = NotificationFilterPolicy.resolveRestrictedPackages(
            blockedRulePackages = setOf("com.reddit.frontpage"),
            legacyAllowlistMode = false,
            legacySessionActive = false,
            legacyScheduleActive = false,
            timedAppBlock = null,
            activeModeId = null,
            activeModeClock = null,
            modes = listOf(studyMode),
            nowWall = 10_000L,
            nowElapsed = 10_000L,
            bootCount = 1,
            nowLocal = nowLocal
        )
        assertTrue(whileIdleWithSavedRule.isEmpty())

        // Allowlist mode selects ALLOWED apps, so they must never be treated as blocked notifications.
        val whileAllowlistActive = NotificationFilterPolicy.resolveRestrictedPackages(
            blockedRulePackages = setOf("com.notes.allowed"),
            legacyAllowlistMode = true,
            legacySessionActive = true,
            legacyScheduleActive = false,
            timedAppBlock = null,
            activeModeId = null,
            activeModeClock = null,
            modes = emptyList(),
            nowWall = 10_000L,
            nowElapsed = 10_000L,
            bootCount = 1,
            nowLocal = nowLocal
        )
        assertFalse("com.notes.allowed" in whileAllowlistActive)

        // Shield temporary pause stops non-strict mode/rules but keeps independent TimedAppBlock and Strict modes enforced.
        val timedPkg = "com.zhiliaoapp.musically"
        val shieldPausedNonStrict = NotificationFilterPolicy.resolveRestrictedPackages(
            blockedRulePackages = setOf("com.reddit.frontpage"),
            legacyAllowlistMode = false,
            legacySessionActive = true,
            legacyScheduleActive = false,
            shieldTemporarilyPaused = true,
            strictActive = false,
            timedAppBlock = TimedAppBlock(
                packages = setOf(timedPkg),
                clock = FocusClock(1_000L, 1_000L, 30_000L, 1)
            ),
            activeModeId = studyMode.id,
            activeModeClock = activeClock,
            modes = listOf(studyMode),
            nowWall = 10_000L,
            nowElapsed = 10_000L,
            bootCount = 1,
            nowLocal = nowLocal
        )
        assertEquals(setOf(timedPkg), shieldPausedNonStrict)

        val strictMode = ModeCatalog.defaultModes().first { it.id == "deep_focus" }
        val shieldPausedStrict = NotificationFilterPolicy.resolveRestrictedPackages(
            blockedRulePackages = setOf("com.reddit.frontpage"),
            legacyAllowlistMode = false,
            legacySessionActive = true,
            legacyScheduleActive = false,
            shieldTemporarilyPaused = true,
            strictActive = true,
            timedAppBlock = null,
            activeModeId = strictMode.id,
            activeModeClock = activeClock,
            modes = listOf(strictMode),
            nowWall = 10_000L,
            nowElapsed = 10_000L,
            bootCount = 1,
            nowLocal = nowLocal
        )
        assertTrue(strictMode.apps.first() in shieldPausedStrict)
        assertTrue("com.reddit.frontpage" in shieldPausedStrict)

        val whilePaused = NotificationFilterPolicy.resolveRestrictedPackages(
            blockedRulePackages = setOf("com.reddit.frontpage"),
            legacyAllowlistMode = false,
            legacySessionActive = true,
            legacyScheduleActive = false,
            timedAppBlock = null,
            activeModeId = studyMode.id,
            activeModeClock = activeClock.copy(paused = true),
            modes = listOf(studyMode),
            nowWall = 10_000L,
            nowElapsed = 10_000L,
            bootCount = 1,
            nowLocal = nowLocal
        )
        assertTrue(whilePaused.isEmpty())

        val afterExpiry = NotificationFilterPolicy.resolveRestrictedPackages(
            blockedRulePackages = emptySet(),
            timedAppBlock = TimedAppBlock(
                packages = setOf("com.zhiliaoapp.musically"),
                clock = FocusClock(
                    startWall = 1_000L,
                    startElapsed = 1_000L,
                    durationMs = 30_000L,
                    bootCount = 1
                )
            ),
            activeModeId = studyMode.id,
            activeModeClock = activeClock,
            modes = listOf(studyMode),
            nowWall = 120_000L,
            nowElapsed = 120_000L,
            bootCount = 1,
            nowLocal = nowLocal
        )
        assertTrue(afterExpiry.isEmpty())

        val essentialPkgs = listOf(
            "android",
            "com.android.systemui",
            "com.google.android.dialer",
            "com.android.deskclock",
            "com.android.emergency",
            "com.android.settings"
        )
        essentialPkgs.forEach { pkg ->
            assertFalse(
                NotificationFilterPolicy.shouldDismiss(
                    pkg = pkg,
                    ownPkg = "com.stillfocus.app",
                    category = "social",
                    isOngoing = false,
                    protectedPackages = emptySet(),
                    listenerEnabled = true,
                    userOptedIn = true,
                    restrictedPackagesNow = essentialPkgs.toSet()
                ),
                "Essential pkg $pkg must never be dismissed"
            )
        }
        listOf("call", " Call ", "alarm", "sys", "err", "transport", "progress").forEach { cat ->
            assertFalse(
                NotificationFilterPolicy.shouldDismiss(
                    pkg = "com.instagram.android",
                    ownPkg = "com.stillfocus.app",
                    category = cat,
                    isOngoing = false,
                    protectedPackages = emptySet(),
                    listenerEnabled = true,
                    userOptedIn = true,
                    restrictedPackagesNow = setOf("com.instagram.android")
                ),
                "Essential category $cat must never be dismissed"
            )
        }
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                category = "social",
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = false,
                userOptedIn = true,
                restrictedPackagesNow = setOf("com.instagram.android")
            )
        )
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                category = "social",
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = false,
                restrictedPackagesNow = setOf("com.instagram.android")
            )
        )
    }

    @Test
    fun backupDepthDoSKidsZeroSessionIdAndSmallGoalTimetableBehaveSafely() {
        // Kids Mode natural finish without open session passes id=0 and must never poison future sessions
        val kidsOut = PomodoroCompletionPolicy.evaluate(
            sessionId = 0L,
            wasFocusWorkSession = false,
            pomodoroEnabled = true,
            lastHandledSessionId = 4L
        )
        assertEquals(4L, kidsOut.nextHandledSessionId)
        assertFalse(kidsOut.shouldNotify)
        val nextFocus = PomodoroCompletionPolicy.evaluate(
            sessionId = 5L,
            wasFocusWorkSession = true,
            pomodoroEnabled = false,
            lastHandledSessionId = kidsOut.nextHandledSessionId
        )
        assertTrue(nextFocus.shouldNotify)
        assertEquals(5L, nextFocus.nextHandledSessionId)

        // Deeply nested backup JSON exceeds MAX_JSON_DEPTH cleanly without StackOverflowError
        val deep = "{\"schema\":6,\"a\":" + "[".repeat(45) + "1" + "]".repeat(45) + "}"
        assertEquals(null, LocalBackupCodec.parse(deep))
        assertFalse(LocalBackupCodec.containsForbiddenSecrets(deep))

        // 15m goal with 4 subjects allocates >=5m blocks summing exactly to 15m
        val today = java.time.LocalDate.of(2026, 12, 6)
        val blocks = generateStudyTimetable(
            subjects = listOf("A", "B", "C", "D").map { TimetableInputSubject(it, 1, 1, null, 30) },
            dailyGoalMinutes = 15,
            today = today
        )
        assertEquals(3, blocks.size)
        assertEquals(15, blocks.sumOf { it.allocatedMinutes })
        assertTrue(blocks.all { it.allocatedMinutes >= 5 })
    }
}
