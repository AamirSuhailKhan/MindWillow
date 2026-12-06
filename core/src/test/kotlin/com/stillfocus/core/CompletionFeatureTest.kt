package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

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

    @Test
    fun strictProofReplayActionBootParentReauthAndBackupRoundtripHold() {
        // StrictExitProof rejects replay nonces, mismatched actions, and bootCount changes
        val active = ActiveSessionDescriptor(
            sessionId = 42L,
            modeId = "deep_focus",
            strict = true,
            kidsLocked = false
        )
        val validProof = StrictExitProof(
            sessionId = 42L,
            issuedAtWallMs = 1_000_000L,
            unlockAtWallMs = 1_010_000L,
            issuedAtElapsedMs = 5_000L,
            unlockAtElapsedMs = 15_000L,
            expectedAction = TransitionAction.FINISH_EARLY,
            bootCount = 7,
            nonce = "nonce-unique-1"
        )
        assertTrue(
            SessionTransitionPolicy.evaluate(
                TransitionRequest(
                    action = TransitionAction.FINISH_EARLY,
                    activeSession = active,
                    strictExitProof = validProof,
                    nowWallMs = 1_012_000L,
                    nowElapsedMs = 16_000L,
                    nowBootCount = 7,
                    consumedProofNonces = emptySet()
                )
            ) == TransitionResult.Allowed
        )
        // Reused nonce rejected
        assertTrue(
            SessionTransitionPolicy.evaluate(
                TransitionRequest(
                    action = TransitionAction.FINISH_EARLY,
                    activeSession = active,
                    strictExitProof = validProof,
                    nowWallMs = 1_012_000L,
                    nowElapsedMs = 16_000L,
                    nowBootCount = 7,
                    consumedProofNonces = setOf("nonce-unique-1")
                )
            ) is TransitionResult.RequiresStrictDelay
        )
        // Action mismatch rejected (FINISH_EARLY proof cannot authorize SWITCH_MODE)
        val targetMode = ModeCatalog.defaultModes().first { it.id == "study" }
        assertTrue(
            SessionTransitionPolicy.evaluate(
                TransitionRequest(
                    action = TransitionAction.SWITCH_MODE,
                    targetMode = targetMode,
                    activeSession = active,
                    strictExitProof = validProof,
                    replaceActiveConfirmed = true,
                    nowWallMs = 1_012_000L,
                    nowElapsedMs = 16_000L,
                    nowBootCount = 7
                )
            ) is TransitionResult.RequiresStrictDelay
        )
        // Reboot invalidates proof
        assertTrue(
            SessionTransitionPolicy.evaluate(
                TransitionRequest(
                    action = TransitionAction.FINISH_EARLY,
                    activeSession = active,
                    strictExitProof = validProof,
                    nowWallMs = 1_012_000L,
                    nowElapsedMs = 16_000L,
                    nowBootCount = 8
                )
            ) is TransitionResult.RequiresStrictDelay
        )

        // ParentSessionPolicy: Kids revocation & fresh-reauth boundaries
        assertTrue(ParentSessionPolicy.hasValidUnlock(pinSet = true, unlockedAtElapsedMs = 10_000L, nowElapsedMs = 60_000L, kidsModeActive = false))
        assertFalse(ParentSessionPolicy.hasValidUnlock(pinSet = true, unlockedAtElapsedMs = 10_000L, nowElapsedMs = 60_000L, kidsModeActive = true))
        assertFalse(ParentSessionPolicy.hasValidUnlock(pinSet = true, unlockedAtElapsedMs = 10_000L, nowElapsedMs = 10_000L + ParentSessionPolicy.DEFAULT_WINDOW_MS + 1L, kidsModeActive = false))
        assertTrue(ParentSessionPolicy.requiresFreshReauth(true, ParentSensitiveAction.CHANGE_PIN))
        assertTrue(ParentSessionPolicy.requiresFreshReauth(true, ParentSensitiveAction.REMOVE_PIN))
        assertTrue(ParentSessionPolicy.requiresFreshReauth(true, ParentSensitiveAction.DELETE_ALL_DATA))
        assertFalse(ParentSessionPolicy.requiresFreshReauth(true, ParentSensitiveAction.VIEW_PARENT_AREA))

        // LocalBackupCodec production roundtrip, secret detection, malformed/schema/oversized bounds, orphan FK resolution
        val fullBackup = LocalBackupCodec.ParsedBackup(
            schema = LocalBackupCodec.CURRENT_SCHEMA,
            exportedAt = 1_765_000_000_000L,
            subjects = listOf("General", "Physics"),
            youtubeItems = listOf(LocalBackupCodec.BackupYouTubeRecord("CHANNEL", "@khanacademy", "Khan Academy", "Physics", true, 123L, "Core lectures")),
            tasks = listOf(
                LocalBackupCodec.BackupTaskRecord("Watch Optics", false, "Physics", 2, 10L, "CHANNEL", "@khanacademy"),
                LocalBackupCodec.BackupTaskRecord("Orphan Task", true, "General", 1, 999L, "CHANNEL", "@deleted_missing")
            ),
            chapters = listOf(LocalBackupCodec.BackupChapterRecord("Physics", "Waves", true, 60)),
            exams = listOf(LocalBackupCodec.BackupExamRecord("Midterm", "Physics", "2026-12-20")),
            plans = listOf(LocalBackupCodec.BackupPlanRecord(480, 720, 31)),
            rules = listOf(LocalBackupCodec.BackupRuleRecord("com.instagram.android", 20, true, false)),
            browserCategories = listOf(DomainCategory.ADULT_UNSAFE),
            modes = listOf(ModeCatalog.defaultModes().first { it.id == "study" }),
            history = listOf(LocalBackupCodec.BackupSessionRecord(1_765_000_000_000L, 45 * MINUTE_MS, "Physics", true, "focus", 1_765_002_700_000L, 45 * MINUTE_MS, "[plant:lavender] Review")),
            achievements = listOf("first_session"),
            studyPreferences = StudyPreferences("Class 12", emptySet(), emptySet(), "en", "Board Prep", true),
            sessionTemplates = StudyCatalog.defaultTemplates,
            parentConfig = LocalBackupCodec.BackupParentConfigRecord(
                approvedApps = setOf("com.google.android.apps.youtube.kids"),
                appLimitsMin = mapOf("com.google.android.apps.youtube.kids" to 30),
                schoolStartMin = 540, schoolEndMin = 900, schoolDaysMask = 31, schoolEnabled = false,
                bedtimeStartMin = 1260, bedtimeEndMin = 420, bedtimeDaysMask = 127, bedtimeEnabled = true,
                restrictBrowser = true, safeBrowsing = true, allowYouTubeKids = true, youtubeKidsGuidedDone = false
            ),
            preferences = LocalBackupCodec.BackupPreferencesRecord(
                hasGoal = true, goal = 90, hasAppearanceMode = true, appearanceMode = "dark"
            )
        )
        val encoded = LocalBackupCodec.encode(fullBackup)
        assertFalse(LocalBackupCodec.containsForbiddenSecrets(encoded))
        val preview = LocalBackupCodec.preview(encoded)!!
        assertEquals(6, preview.schema)
        assertEquals(2, preview.tasksCount)
        assertTrue(preview.includesParentConfig)
        val parsed = LocalBackupCodec.parse(encoded)!!
        assertEquals(listOf("General", "Physics"), parsed.subjects)
        assertEquals(90, parsed.preferences?.goal)
        assertEquals("dark", parsed.preferences?.appearanceMode)
        val ytMap = mapOf(("CHANNEL" to "@khanacademy") to 55L)
        assertEquals(55L, LocalBackupCodec.resolveTaskRuleId(parsed.tasks[0], ytMap))
        assertEquals(0L, LocalBackupCodec.resolveTaskRuleId(parsed.tasks[1], ytMap))

        // Supported historical schema v1 passes; future schema 99 and secret-bearing payloads are rejected cleanly
        assertTrue(LocalBackupCodec.parse("{\"schema\":1,\"subjects\":[\"Math\"]}")?.subjects == listOf("Math"))
        assertEquals(null, LocalBackupCodec.parse("{\"schema\":99,\"subjects\":[\"Math\"]}"))
        assertEquals(null, LocalBackupCodec.parse("{not json"))
        assertTrue(LocalBackupCodec.containsForbiddenSecrets("{\"schema\":6,\"enc_parent_pin_hash_v1\":\"abc\"}"))
        assertTrue(LocalBackupCodec.containsForbiddenSecrets("{\"schema\":6,\"fallback_token_v1\":\"abc\"}"))
        assertEquals(null, LocalBackupCodec.parse("x".repeat(LocalBackupCodec.MAX_BACKUP_CHARS + 1)))
    }

    @Test
    fun browserShortVideoUrlsAreClassifiedAndEnforcedAcrossChromeAndBrave() {
        assertEquals(ShortVideoUrlKind.YOUTUBE_SHORTS, classifyShortVideoBrowserUrl("m.youtube.com/shorts/T61kLOW123"))
        assertEquals(ShortVideoUrlKind.YOUTUBE_SHORTS, classifyShortVideoBrowserUrl("https://www.youtube.com/shorts/oQkSsHejCR4?feature=share"))
        assertEquals(ShortVideoUrlKind.NONE, classifyShortVideoBrowserUrl("m.youtube.com/watch?v=aircAruvnKk"))
        assertEquals(ShortVideoUrlKind.META_REELS, classifyShortVideoBrowserUrl("https://www.instagram.com/reel/Cx12345/"))
        assertEquals(ShortVideoUrlKind.NONE, classifyShortVideoBrowserUrl("docs.google.com/document/d/shorts"))

        val tracker = BrowserSessionTracker()
        val ytShortsObs = tracker.evaluate(
            pkg = "com.android.chrome",
            samePkgWindows = listOf(
                BrowserWindowSnapshot(
                    pkg = "com.android.chrome",
                    isFocused = true,
                    visibleHost = "m.youtube.com",
                    rawUrlText = "m.youtube.com/shorts/T61kLOW"
                )
            ),
            nowElapsedMs = 1_000L
        )
        assertEquals(ShortVideoUrlKind.YOUTUBE_SHORTS, ytShortsObs.shortVideoUrlKind)

        // Scroll-hidden toolbar preserves short-video classification within TTL, then clears on non-short page.
        val cachedObs = tracker.evaluate(
            pkg = "com.android.chrome",
            samePkgWindows = listOf(BrowserWindowSnapshot(pkg = "com.android.chrome", isFocused = true)),
            nowElapsedMs = 2_000L
        )
        assertEquals(ShortVideoUrlKind.YOUTUBE_SHORTS, cachedObs.shortVideoUrlKind)

        val studyMode = ModeCatalog.defaultModes().first { it.id == "youtube_study" }
        val chromeShortDecision = ModePolicyEngine.evaluate(
            PolicyContext(
                pkg = "com.android.chrome",
                ownPkg = "com.stillfocus.app",
                protectedPackages = emptySet(),
                nowWallMs = 10_000L,
                nowElapsedMs = 1_000L,
                nowLocal = LocalDateTime.of(2026, 12, 6, 15, 0),
                currentBoot = 1,
                activeMode = studyMode,
                activeClock = ActiveModeClock(0L, 0L, 2_700_000L, 1),
                browserObservation = ytShortsObs,
                detectedBrowserHost = ytShortsObs.resolvedHost
            )
        )
        assertEquals(BlockAction.BLOCK_SHORTS, chromeShortDecision.action)

        val watchObs = tracker.evaluate(
            pkg = "com.brave.browser",
            samePkgWindows = listOf(
                BrowserWindowSnapshot(
                    pkg = "com.brave.browser",
                    isFocused = true,
                    visibleHost = "m.youtube.com",
                    rawUrlText = "m.youtube.com/watch?v=aircAruvnKk"
                )
            ),
            nowElapsedMs = 3_000L
        )
        val braveWatchDecision = ModePolicyEngine.evaluate(
            PolicyContext(
                pkg = "com.brave.browser",
                ownPkg = "com.stillfocus.app",
                protectedPackages = emptySet(),
                nowWallMs = 10_000L,
                nowElapsedMs = 3_000L,
                nowLocal = LocalDateTime.of(2026, 12, 6, 15, 0),
                currentBoot = 1,
                activeMode = studyMode,
                activeClock = ActiveModeClock(0L, 0L, 2_700_000L, 1),
                browserObservation = watchObs,
                detectedBrowserHost = watchObs.resolvedHost
            )
        )
        assertEquals(BlockAction.ALLOW, braveWatchDecision.action)
    }
}
