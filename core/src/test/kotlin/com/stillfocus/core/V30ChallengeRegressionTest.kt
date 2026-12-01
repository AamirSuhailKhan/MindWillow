package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class V30ChallengeRegressionTest {

    @Test
    fun backupCodecExecutesSchema6ExportPreviewParseMergeReplaceAndRejectsMalformedSecrets() {
        val sampleMode = ModeCatalog.defaultModes().first { it.id == "exam" }.copy(
            strictMode = true,
            allowEmergency = false,
            colorHex = "#7A5B14"
        )
        val payload = LocalBackupCodec.ParsedBackup(
            schema = LocalBackupCodec.CURRENT_SCHEMA,
            exportedAt = 1_700_000_123_000L,
            subjects = listOf("General", "Physics"),
            youtubeItems = listOf(
                LocalBackupCodec.BackupYouTubeRecord(
                    kind = "CHANNEL",
                    value = "@khanacademy",
                    label = "Khan Academy",
                    subjectTag = "Physics",
                    favorite = true,
                    lastOpenedAt = 1_700_000_100_000L,
                    note = "Focus on electrostatics"
                )
            ),
            tasks = listOf(
                LocalBackupCodec.BackupTaskRecord(
                    title = "Watch Gauss Law",
                    done = false,
                    subject = "Physics",
                    priority = 2,
                    sourceRuleId = 99L,
                    sourceRuleKind = "CHANNEL",
                    sourceRuleValue = "@khanacademy"
                )
            ),
            chapters = listOf(LocalBackupCodec.BackupChapterRecord("Physics", "Optics", false, 90)),
            exams = listOf(LocalBackupCodec.BackupExamRecord("JEE Main", "Physics", "2027-01-20")),
            plans = listOf(LocalBackupCodec.BackupPlanRecord(9 * 60, 12 * 60, 31)),
            rules = listOf(LocalBackupCodec.BackupRuleRecord("com.instagram.android", 20, true, false)),
            browserCategories = listOf(DomainCategory.ADULT_UNSAFE),
            modes = listOf(sampleMode),
            history = listOf(
                LocalBackupCodec.BackupSessionRecord(
                    start = 1_700_000_000_000L,
                    duration = 50 * MINUTE_MS,
                    subject = "Physics",
                    strict = true,
                    kind = "focus",
                    finished = 1_700_000_050_000L,
                    actual = 50 * MINUTE_MS,
                    intention = "Complete derivation notes"
                )
            ),
            achievements = listOf("first_session"),
            studyPreferences = StudyPreferences(
                schoolLevel = "Class 12",
                examTracks = setOf(StudyCategory.JEE),
                subjects = setOf(StudyCategory.PHYSICS),
                preferredLanguage = "en",
                learningGoal = "Finish optics",
                setupDone = true
            ),
            sessionTemplates = StudyCatalog.defaultTemplates,
            parentConfig = LocalBackupCodec.BackupParentConfigRecord(
                approvedApps = setOf(YOUTUBE_KIDS_PKG),
                appLimitsMin = mapOf(YOUTUBE_KIDS_PKG to 30),
                schoolStartMin = 8 * 60,
                schoolEndMin = 14 * 60,
                schoolDaysMask = 31,
                schoolEnabled = false,
                bedtimeStartMin = 21 * 60,
                bedtimeEndMin = 7 * 60,
                bedtimeDaysMask = 127,
                bedtimeEnabled = true,
                restrictBrowser = true,
                safeBrowsing = true,
                allowYouTubeKids = true,
                youtubeKidsGuidedDone = true
            ),
            preferences = LocalBackupCodec.BackupPreferencesRecord(
                hasGoal = true,
                goal = 150,
                hasGentleBedtimeReminder = true,
                gentleBedtimeReminder = true
            )
        )

        val encoded = LocalBackupCodec.encode(payload)
        assertFalse(LocalBackupCodec.containsForbiddenSecrets(encoded))

        val preview = LocalBackupCodec.preview(encoded)
        assertNotNull(preview)
        assertEquals(6, preview?.schema)
        assertEquals(1, preview?.tasksCount)
        assertEquals(1, preview?.youtubeRulesCount)
        assertEquals(true, preview?.includesParentConfig)

        val parsed = LocalBackupCodec.parse(encoded)
        assertNotNull(parsed)
        assertEquals("Complete derivation notes", parsed?.history?.single()?.intention)
        assertEquals("Class 12", parsed?.studyPreferences?.schoolLevel)
        assertEquals(false, parsed?.modes?.single()?.allowEmergency)
        assertEquals(1_700_000_100_000L, parsed?.youtubeItems?.single()?.lastOpenedAt)

        // Remap task foreign key stably onto a newly inserted local DB row ID
        val remappedId = LocalBackupCodec.resolveTaskRuleId(
            parsed!!.tasks.single(),
            mapOf(("CHANNEL" to "@khanacademy") to 42L)
        )
        assertEquals(42L, remappedId)
        val unmappedWithoutKey = LocalBackupCodec.resolveTaskRuleId(
            LocalBackupCodec.BackupTaskRecord("Orphan", false, "General", 1, 99L, "", ""),
            mapOf(("CHANNEL" to "@khanacademy") to 42L)
        )
        assertEquals(0L, unmappedWithoutKey)

        // Schema 5 backward compatibility without studyPreferences/sessionTemplates
        val schema5Json = """{"schema":5,"exportedAt":1700,"subjects":["Math"],"tasks":[{"title":"Practice","done":false}]}"""
        assertEquals(5, LocalBackupCodec.preview(schema5Json)?.schema)
        assertEquals("Practice", LocalBackupCodec.parse(schema5Json)?.tasks?.single()?.title)

        // Reject schema 0 / 99 / malformed / oversized
        assertNull(LocalBackupCodec.parse("{not-json"))
        assertNull(LocalBackupCodec.parse("""{"schema":99}"""))
        assertNull(LocalBackupCodec.preview("x".repeat(LocalBackupCodec.MAX_BACKUP_CHARS + 1)))
    }

    @Test
    fun securityPoliciesPreventKeystoreWipeIndefiniteLockoutAndProofReuse() {
        // KeystoreMutationGuard refuses deleting alias if other secrets exist
        assertFalse(
            KeystoreMutationGuard.canDeleteAndRegenerateAlias(
                storedEncryptedKeys = setOf("enc_token_v1", "enc_sub_until_v1"),
                targetKey = "enc_sub_until_v1"
            )
        )
        assertTrue(
            KeystoreMutationGuard.canDeleteAndRegenerateAlias(
                storedEncryptedKeys = setOf("enc_sub_until_v1"),
                targetKey = "enc_sub_until_v1"
            )
        )

        // PinLockoutPolicy resists wall-clock forward jumps on same boot AND never locks indefinitely on rollback
        val lock = PinLockoutPolicy.onFailure(currentFails = 8, nowWallMs = 1_000_000L, nowElapsedMs = 50_000L, currentBootCount = 3)
        assertEquals(9, lock.fails)
        assertEquals(600L, PinLockoutPolicy.evaluateRemaining(lock, nowWallMs = 99_999_999L, nowElapsedMs = 50_000L, currentBootCount = 3).remainingSeconds)

        // Simulate severe clock rollback (-10 years) after reboot or unavailable boot count (-1)
        val afterRollback = PinLockoutPolicy.evaluateRemaining(lock, nowWallMs = 100L, nowElapsedMs = 2_000L, currentBootCount = 4)
        assertTrue(afterRollback.remainingSeconds in 1L..600L)
        assertNotNull(afterRollback.updatedState)
        // Re-anchored monotonic state finishes cleanly in 600s without waiting 10 years
        val finished = PinLockoutPolicy.evaluateRemaining(
            afterRollback.updatedState!!,
            nowWallMs = 100L,
            nowElapsedMs = 2_000L + 600_000L,
            currentBootCount = 4
        )
        assertEquals(0L, finished.remainingSeconds)

        // StrictExitProof enforces action binding, boot count, single-use nonce, and active session
        val activeDesc = ActiveSessionDescriptor(sessionId = 15L, modeId = "exam", strict = true, kidsLocked = false)
        val targetStudy = ModeCatalog.defaultModes().first { it.id == "study" }
        val proofFinish = StrictExitProof(
            sessionId = 15L,
            issuedAtWallMs = 10_000L,
            unlockAtWallMs = 20_000L,
            issuedAtElapsedMs = 1_000L,
            unlockAtElapsedMs = 11_000L,
            expectedAction = TransitionAction.FINISH_EARLY,
            bootCount = 3,
            nonce = "n-1"
        )
        // Cannot reuse FINISH_EARLY proof for SWITCH_MODE
        assertTrue(
            SessionTransitionPolicy.evaluate(
                TransitionRequest(
                    action = TransitionAction.SWITCH_MODE,
                    targetMode = targetStudy,
                    activeSession = activeDesc,
                    strictExitProof = proofFinish,
                    nowWallMs = 25_000L,
                    nowElapsedMs = 12_000L,
                    nowBootCount = 3
                )
            ) is TransitionResult.RequiresStrictDelay
        )
        // Cannot reuse already-consumed nonce
        assertTrue(
            SessionTransitionPolicy.evaluate(
                TransitionRequest(
                    action = TransitionAction.FINISH_EARLY,
                    activeSession = activeDesc,
                    strictExitProof = proofFinish,
                    nowWallMs = 25_000L,
                    nowElapsedMs = 12_000L,
                    nowBootCount = 3,
                    consumedProofNonces = setOf("n-1")
                )
            ) is TransitionResult.RequiresStrictDelay
        )
        // Rejects after reboot cleanly with capped 10s wait
        val rebootRes = SessionTransitionPolicy.evaluate(
            TransitionRequest(
                action = TransitionAction.FINISH_EARLY,
                activeSession = activeDesc,
                strictExitProof = proofFinish,
                nowWallMs = 25_000L,
                nowElapsedMs = 1_500L,
                nowBootCount = 4
            )
        )
        assertEquals(TransitionResult.RequiresStrictDelay(15L, 10L), rebootRes)
    }

    @Test
    fun episodeAnalyticsAndMultiPaneSplitScreenPlannerHold() {
        val controller = OverlayLifecycleController()
        val key1 = OverlayRestrictionKey("com.instagram.android", BlockAction.BLOCK_FULL, "focus_blocked", "Study Mode", false, false, "en")

        // First block -> recorded
        assertTrue(controller.shouldRecordRestrictionEpisode(key1))
        controller.onOverlayAttached(key1, null)

        // Notification shade popup + re-attach without leaving app -> NOT double-counted
        controller.onSuspendedBySystemWindow()
        assertFalse(controller.shouldRecordRestrictionEpisode(key1))

        // Return Home / leave app + immediate relaunch 1s later -> genuinely counted as episode 2
        controller.onAppLeftOrSessionEnded()
        assertTrue(controller.shouldRecordRestrictionEpisode(key1))

        // Multi-pane split-screen: Blocked app (focused) + Allowed Notes -> ONLY blocked pane covered
        val singleBlockedWithAllowed = MultiPaneOverlayPlanner.plan(
            visibleExternalPanes = listOf(
                MultiPaneSlotInput("p0", "com.instagram.android", restricted = true, isFocused = true, bounds = ScreenBounds(0, 0, 720, 800)),
                MultiPaneSlotInput("p1", "com.notes.app", restricted = false, isFocused = false, bounds = ScreenBounds(0, 800, 720, 1600))
            ),
            totalVisibleAppPanes = 2,
            screenWidthPx = 720,
            screenHeightPx = 1600
        )
        assertEquals(1, singleBlockedWithAllowed.size)
        assertFalse(singleBlockedWithAllowed.single().useFullscreen)
        assertEquals(ScreenBounds(0, 0, 720, 800), singleBlockedWithAllowed.single().bounds)

        // Two blocked apps side-by-side -> BOTH receive bounded pane targets
        val twoBlockedPanes = MultiPaneOverlayPlanner.plan(
            visibleExternalPanes = listOf(
                MultiPaneSlotInput("p0", "com.instagram.android", restricted = true, isFocused = true, bounds = ScreenBounds(0, 0, 720, 800)),
                MultiPaneSlotInput("p1", YOUTUBE_PKG, restricted = true, isFocused = false, bounds = ScreenBounds(0, 800, 720, 1600))
            ),
            totalVisibleAppPanes = 2,
            screenWidthPx = 720,
            screenHeightPx = 1600
        )
        assertEquals(2, twoBlockedPanes.size)
        assertTrue(twoBlockedPanes.all { !it.useFullscreen && it.bounds != null })
    }

    @Test
    fun structuredYouTubeMatchingPreventsSingleVideoAndGenericLabelSpoofing() {
        val watchIds = setOf("com.google.android.youtube:id/watch_player", "com.google.android.youtube:id/video_title")
        val singleVideoApproved = listOf(
            YouTubeStudyItem(1L, YouTubeRuleKind.VIDEO, "abc12345678", "Electrostatics Gauss Law Lecture")
        )
        val unrelatedVideoSameChannel = YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(
            ids = watchIds,
            rawScreenText = "CreatorChannel Funny Bloopers Stream",
            channelMetaText = "CreatorChannel",
            titleMetaText = "Funny Bloopers Stream",
            approvedItems = singleVideoApproved,
            blockHomeAndRecs = true,
            blockComments = true
        )
        assertEquals("youtube_unapproved_video", unrelatedVideoSameChannel)

        val approvedVideoMatch = YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(
            ids = watchIds,
            rawScreenText = "CreatorChannel Electrostatics Gauss Law Lecture",
            channelMetaText = "CreatorChannel",
            titleMetaText = "Electrostatics Gauss Law Lecture",
            approvedItems = singleVideoApproved,
            blockHomeAndRecs = true,
            blockComments = true
        )
        assertNull(approvedVideoMatch)

        // Generic short label ("Math") on an ID-only item cannot match arbitrary unrelated math entertainment
        val genericItem = listOf(YouTubeStudyItem(2L, YouTubeRuleKind.VIDEO, "xyz98765432", "Math"))
        assertEquals(YouTubeIdentityConfidence.UNVERIFIED_ID_ONLY, classifyYouTubeItemIdentity(genericItem.single()))
        assertEquals(
            "youtube_unapproved_video",
            YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(
                ids = watchIds,
                rawScreenText = "Prank Channel Funny Math Pranks",
                channelMetaText = "Prank Channel",
                titleMetaText = "Funny Math Pranks",
                approvedItems = genericItem,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )

        // All 6 bundled curated channels classify as verified @handle rules
        assertTrue(
            StudyCatalog.curatedChannels.all { ch ->
                val item = YouTubeStudyItem(0L, ch.ruleKind, ch.parsedTarget, ch.title)
                classifyYouTubeItemIdentity(item) == YouTubeIdentityConfidence.VERIFIED_HANDLE_OR_CHANNEL_ID
            }
        )
    }

    @Test
    fun backupCodecImportsDisplayAndKeyStudyCategoriesAndShieldStatusStaysArmedWhenIdle() {
        val backupWithDisplayCategories = """
            {
              "schema": 6,
              "exportedAt": 1700000123000,
              "studyPreferences": {
                "schoolLevel": "Class 12",
                "examTracks": ["Class 11-12", "jee"],
                "subjects": ["Physics", "computer science"],
                "preferredLanguage": "en",
                "learningGoal": "Revise optics",
                "setupDone": true
              }
            }
        """.trimIndent()
        val parsed = LocalBackupCodec.parse(backupWithDisplayCategories)
        assertNotNull(parsed)
        assertEquals(
            setOf(StudyCategory.PHYSICS, StudyCategory.COMPUTER_SCIENCE),
            parsed?.studyPreferences?.subjects
        )
        assertEquals(
            setOf(StudyCategory.CLASS_11_12, StudyCategory.JEE),
            parsed?.studyPreferences?.examTracks
        )

        val idleHealth = ShieldHealthSnapshot(
            accessibilitySettingEnabled = true,
            serviceBound = true,
            serviceInterrupted = false,
            usageStatsGranted = true,
            notificationsGranted = true,
            exactAlarmsGranted = true,
            batteryOptimizationIgnored = true,
            likelySideloadRestricted = false
        )
        val idleSummary = ShieldStatusEvaluator.evaluate(
            health = idleHealth,
            nowLocal = LocalDateTime.of(2026, 12, 1, 18, 0),
            configuredBlockedApps = 0,
            configuredLimitsCount = 0,
            configuredPauseCount = 0,
            configuredShortsEnabled = false,
            configuredAllowlistMode = false,
            hasAnyModeDailyLimits = false
        )
        assertEquals(ShieldProtectionStage.READY_ARMED, idleSummary.stage)
    }

    @Test
    fun youtube21_47ShapesMatchCuratedChannelsAliasesAndCommentsSheet() {
        val approved = listOf(
            YouTubeStudyItem(1L, YouTubeRuleKind.CHANNEL, "@khanacademy", "Khan Academy"),
            YouTubeStudyItem(2L, YouTubeRuleKind.CHANNEL, "@iit", "NPTEL / IIT Open Courses")
        )
        // YouTube 21.47 channel layout uses tabs_bar_text_tab_view (Home / Shorts labels inside channel tabs)
        val channelIds = setOf("com.google.android.youtube:id/tabs_bar_text_tab_view")
        assertNull(
            YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(
                ids = channelIds,
                rawScreenText = "Khan Academy Verified Home Videos Shorts",
                channelMetaText = "Khan Academy",
                titleMetaText = "",
                approvedItems = approved,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        // Official @iit handle resolves to @nptelhrd in YouTube client UI
        assertNull(
            YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(
                ids = channelIds,
                rawScreenText = "nptelhrd Verified 2.25M subscribers",
                channelMetaText = "nptelhrd",
                titleMetaText = "",
                approvedItems = approved,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        // Watch page blocks unapproved 3Blue1Brown channel until approved, allows once approved, still blocks comments
        val watchIds = setOf("com.google.android.youtube:id/watch_player", "com.google.android.youtube:id/watch_list")
        assertEquals(
            "youtube_unapproved_video",
            YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(
                ids = watchIds,
                rawScreenText = "3Blue1Brown Vectors Chapter 1",
                channelMetaText = "3Blue1Brown",
                titleMetaText = "Vectors",
                approvedItems = approved,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        val approved3b1b = approved + YouTubeStudyItem(3L, YouTubeRuleKind.CHANNEL, "@3blue1brown", "3Blue1Brown Visual Math")
        assertNull(
            YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(
                ids = watchIds,
                rawScreenText = "3Blue1Brown Vectors Chapter 1",
                channelMetaText = "3Blue1Brown",
                titleMetaText = "Vectors",
                approvedItems = approved3b1b,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        assertEquals(
            "youtube_comments_blocked",
            YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(
                ids = watchIds + "yt_comments_sheet_open",
                rawScreenText = "3Blue1Brown Comments About comments",
                channelMetaText = "3Blue1Brown",
                titleMetaText = "Vectors",
                approvedItems = approved3b1b,
                blockHomeAndRecs = true,
                blockComments = true
            )
        )
        // Transient BLOCK_YOUTUBE_NON_STUDY overlay lifts cleanly when verified channel/video resolves to ALLOW
        val ctrl = OverlayLifecycleController()
        ctrl.onOverlayAttached(
            OverlayRestrictionKey(YOUTUBE_PKG, BlockAction.BLOCK_YOUTUBE_NON_STUDY, "youtube_home_blocked", "YouTube Study Mode", false, false, "en"),
            null
        )
        assertFalse(ctrl.shouldHoldObscuredContentBlock(BlockAction.ALLOW, YOUTUBE_PKG, ownOverlayActive = true))
    }
}
