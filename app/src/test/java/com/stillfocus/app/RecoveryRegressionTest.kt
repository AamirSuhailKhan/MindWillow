package com.stillfocus.app

import com.stillfocus.core.ActiveModeClock
import com.stillfocus.core.LivingPlantGrowth
import com.stillfocus.core.LocalBackupCodec
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.ModeCatalog
import com.stillfocus.core.PlantSpecies
import com.stillfocus.core.aggregateUsageDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RecoveryRegressionTest {
    private fun resolveAppFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val fromRoot = File("app/$relativePath")
        if (fromRoot.exists()) return fromRoot
        error("Could not locate $relativePath from ${File(".").absolutePath}")
    }

    @Test
    fun templateSessionLabelPreservedAlongsideUnderlyingModeId() {
        val active = ActiveModeState(
            modeId = "study",
            clock = ActiveModeClock(1_000_000L, 10_000L, 45 * MINUTE_MS, 1),
            subject = "Physics",
            strict = false,
            intention = "[plant:cherry_blossom] Optics revision",
            sessionLabel = "Morning Study"
        )
        assertEquals("study", active.modeId)
        assertEquals("Morning Study", active.sessionLabel)
        assertEquals("Optics revision", LivingPlantGrowth.stripPlantTag(active.intention))
        assertEquals(PlantSpecies.CHERRY_BLOSSOM, LivingPlantGrowth.speciesForSession(1L, "Physics", active.intention))
    }

    @Test
    fun allTenPlantSpeciesExposeEnglishAndHindiNamesAndRoundtripTags() {
        assertEquals(10, PlantSpecies.entries.size)
        PlantSpecies.entries.forEach { species ->
            assertTrue(species.displayNameEn.isNotBlank())
            assertTrue(species.displayNameHi.isNotBlank())
            val tagged = LivingPlantGrowth.attachPlantTag("Chapter 4", species)
            assertEquals(species, LivingPlantGrowth.speciesForSession(99L, "General", tagged))
            assertEquals("Chapter 4", LivingPlantGrowth.stripPlantTag(tagged))
        }
    }

    @Test
    fun storeSchemaV9OrdersModesNonDestructivelyAndFreesMonitorLock() {
        val storeKt = resolveAppFile("src/main/java/com/stillfocus/app/Store.kt").readText(Charsets.UTF_8)
        assertTrue(storeKt.contains("\"stillfocus.db\", null, 10"))
        assertTrue(storeKt.contains("createV9Tables"))
        assertTrue(storeKt.contains("createV10Indexes"))
        assertTrue(storeKt.contains("display_order"))
        assertTrue(storeKt.contains("session_label"))
        assertTrue(storeKt.contains("upsertModePreservingOrderLocked"))
        assertTrue(storeKt.contains("syncExternalSurfacesAsync"))
        assertTrue(storeKt.contains("ORDER BY CASE WHEN id LIKE 'custom_%'"))
        val saveModeBody = storeKt.substringAfter("private fun saveModeSync").substringBefore("fun acceptPresetUpdatesAsync")
        assertTrue(saveModeBody.contains("upsertModePreservingOrderLocked"))
        assertFalse(saveModeBody.contains("insertWithOnConflict(\"modes\""))
        val upsertBody = storeKt.substringAfter("private fun upsertModePreservingOrderLocked").substringBefore("fun modePresetStates")
        assertTrue(upsertBody.contains("db.update(\"modes\""))
        assertFalse(upsertBody.contains("CONFLICT_REPLACE"))
    }

    @Test
    fun modeCatalogCanonicalOrderAndBackupRoundtripRemainStable() {
        val defaults = ModeCatalog.defaultModes()
        assertEquals(25, defaults.size)
        defaults.forEachIndexed { idx, mode ->
            assertEquals(idx, ModeCatalog.defaultOrderFor(mode.id))
        }
        assertTrue(defaults.last().futureScoped)
        assertEquals("group_study", defaults.last().id)

        val encoded = LocalBackupCodec.encode(
            LocalBackupCodec.ParsedBackup(
                schema = 6,
                exportedAt = 1_750_000_000_000L,
                subjects = listOf("General", "Maths"),
                youtubeItems = emptyList(),
                tasks = emptyList(),
                chapters = emptyList(),
                exams = emptyList(),
                plans = emptyList(),
                rules = emptyList(),
                browserCategories = emptyList(),
                modes = defaults,
                history = emptyList(),
                achievements = emptyList(),
                studyPreferences = null,
                sessionTemplates = null,
                parentConfig = null,
                preferences = null
            )
        )
        val decoded = LocalBackupCodec.parse(encoded)!!
        assertEquals(23, decoded.modes.size)
        assertEquals(listOf("General", "Maths"), decoded.subjects)
    }

    @Test
    fun buildMetadataExposesIdentityAndDebugBuildTrace() {
        assertEquals("com.stillfocus.app", BuildConfig.APPLICATION_ID)
        assertEquals(4, BuildConfig.VERSION_CODE)
        assertEquals("2.3.0", BuildConfig.VERSION_NAME)
        if (BuildConfig.DEBUG) {
            assertTrue(BuildConfig.BUILD_COMMIT.isNotBlank())
            assertTrue(BuildConfig.BUILD_TIME_UTC.isNotBlank())
        }
    }

    @Test
    fun storeQuickSelectionAndStrictModeInstrumentationFollowSafeContracts() {
        val storeKt = resolveAppFile("src/main/java/com/stillfocus/app/Store.kt").readText(Charsets.UTF_8)
        val selBody = storeKt.substringAfter("fun setFocusBlockSelectionAsync").substringBefore("fun setTimedAppBlockAsync")
        assertTrue(selBody.contains(".commit()"))
        assertTrue(selBody.contains("onResult(committed)"))
        assertFalse(selBody.contains("onResult?.invoke(true)"))

        val appKt = resolveAppFile("src/main/java/com/stillfocus/app/StillFocusApp.kt").readText(Charsets.UTF_8)
        assertTrue(appKt.contains("if (BuildConfig.DEBUG)"))
        assertTrue(appKt.contains("StrictMode.setThreadPolicy"))
        assertTrue(appKt.contains("penaltyLog()"))
        assertFalse(appKt.contains("penaltyDeath()"))

        assertTrue(storeKt.contains("private var bootCountCache: Int"))
        assertTrue(storeKt.contains("fun canEditTimedBlocks(pc: ParentConfig = parentConfig())"))
        val gqbKt = resolveAppFile("src/main/java/com/stillfocus/app/ui/screens/GardenQuickBlock.kt").readText(Charsets.UTF_8)
        assertTrue(gqbKt.contains("store.canEditTimedBlocks(snap.parentConfig)"))
        val mainKt = resolveAppFile("src/main/java/com/stillfocus/app/MainActivity.kt").readText(Charsets.UTF_8)
        assertTrue(mainKt.contains("produceState(") && mainKt.contains("hasBlocking(this@MainActivity)"))
        val blockKt = resolveAppFile("src/main/java/com/stillfocus/app/ui/screens/BlockScreen.kt").readText(Charsets.UTF_8)
        assertTrue(blockKt.contains("produceState(") && blockKt.contains("AppRuntimeState.computeShieldHealth(context)"))
    }

    @Test
    fun usageTrackerCollapsesInternalActivitySwitchesAndClosesOnScreenOff() {
        val ig = "com.instagram.android"
        val launcher = "com.android.launcher3"
        val raw = UsageTracker.buildRawUsageEvents(
            listOf(
                UsageTracker.SystemUsageEvent(ig, "MainActivity", 1_000L, UsageTracker.SystemUsageEventKind.FOREGROUND),
                UsageTracker.SystemUsageEvent(ig, "MainActivity", 2_000L, UsageTracker.SystemUsageEventKind.PAUSE),
                UsageTracker.SystemUsageEvent(ig, "ReelViewerActivity", 2_080L, UsageTracker.SystemUsageEventKind.FOREGROUND),
                UsageTracker.SystemUsageEvent(ig, "ReelViewerActivity", 5_000L, UsageTracker.SystemUsageEventKind.PAUSE),
                UsageTracker.SystemUsageEvent(launcher, "Launcher", 5_100L, UsageTracker.SystemUsageEventKind.FOREGROUND),
                UsageTracker.SystemUsageEvent(ig, "MainActivity", 10_000L, UsageTracker.SystemUsageEventKind.FOREGROUND),
                UsageTracker.SystemUsageEvent("", null, 13_000L, UsageTracker.SystemUsageEventKind.SCREEN_OFF)
            )
        )
        val agg = aggregateUsageDetails(raw, 0L, 20_000L)
        assertEquals(7_000L, agg[ig]?.ms)
        assertEquals(2, agg[ig]?.launches)
    }

    @Test
    fun coldStartReceiversTileAndAudioServiceFollowSafeContracts() {
        AppRuntimeState.isAccessibilityBound = true
        AppRuntimeState.isAccessibilityInterrupted = true
        assertTrue(AppRuntimeState.isAccessibilityBoundFlow.value)
        assertTrue(AppRuntimeState.isAccessibilityInterruptedFlow.value)
        AppRuntimeState.isAccessibilityBound = false
        AppRuntimeState.isAccessibilityInterrupted = false

        val alarmKt = resolveAppFile("src/main/java/com/stillfocus/app/FocusAlarmReceiver.kt").readText(Charsets.UTF_8)
        assertTrue(alarmKt.contains("store.ensureLoadedLocked()"))
        val tileKt = resolveAppFile("src/main/java/com/stillfocus/app/FocusQuickTileService.kt").readText(Charsets.UTF_8)
        assertTrue(tileKt.contains("ensureLoadedLocked()"))
        val audioSvcKt = resolveAppFile("src/main/java/com/stillfocus/app/AmbientAudioService.kt").readText(Charsets.UTF_8)
        val resumeBlock = audioSvcKt.substringAfter("ACTION_RESUME ->").substringBefore("else ->")
        assertTrue(resumeBlock.contains("startForegroundWithType"))
    }

    @Test
    fun strictPortraitVaultAndBackupGuardsEnforceSecurityContracts() {
        val focusKt = resolveAppFile("src/main/java/com/stillfocus/app/ui/screens/FocusScreen.kt").readText(Charsets.UTF_8)
        assertTrue(focusKt.contains("val requestStopSession ="))
        assertFalse(focusKt.substringAfter("FocusControlsSection(").contains("strictIssuedAt = now\n"))

        val storeKt = resolveAppFile("src/main/java/com/stillfocus/app/Store.kt").readText(Charsets.UTF_8)
        val importBody = storeKt.substringAfter("fun importLocalBackupJson").substringBefore("fun modeToValues")
        assertTrue(importBody.contains("studyRulesLocked()"))
        assertTrue(importBody.contains("LocalBackupCodec.containsForbiddenSecrets(jsonStr)"))
        val updateYtMetaBody = storeKt.substringAfter("fun updateYouTubeItemMetaAsync").substringBefore("fun markYouTubeItemOpenedAsync")
        assertTrue(updateYtMetaBody.contains("studyRulesLocked()"))

        val vaultKt = resolveAppFile("src/main/java/com/stillfocus/app/SecureVault.kt").readText(Charsets.UTF_8)
        assertTrue(vaultKt.contains("healthState == VaultHealthState.HEALTHY"))
        assertTrue(vaultKt.contains("encryptWithRecovery"))

        val kidsKt = resolveAppFile("src/main/java/com/stillfocus/app/ui/screens/KidsAndParentScreen.kt").readText(Charsets.UTF_8)
        assertTrue(kidsKt.contains(".setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)"))
        assertTrue(kidsKt.contains("var showUnlockDialog by rememberSaveable"))
        assertTrue(kidsKt.contains("KidsInteractiveActivityPanel"))

        val studyKt = resolveAppFile("src/main/java/com/stillfocus/app/ui/screens/StudyLibrarySection.kt").readText(Charsets.UTF_8)
        assertTrue(studyKt.contains("@ncertofficial"))
        assertFalse(studyKt.contains("@NCERTOFFICIAL"))

        val stringsXml = resolveAppFile("src/main/res/values/strings.xml").readText(Charsets.UTF_8)
        assertTrue(stringsXml.contains("<string name=\"app_name\">MindWillow</string>"))
        assertFalse(stringsXml.contains("FocusUp"))
        val planKt = resolveAppFile("src/main/java/com/stillfocus/app/ui/screens/PlanScreen.kt").readText(Charsets.UTF_8)
        assertTrue(planKt.contains("pendingDeleteSubject"))
        val blockKt = resolveAppFile("src/main/java/com/stillfocus/app/ui/screens/BlockScreen.kt").readText(Charsets.UTF_8)
        assertTrue(blockKt.contains("shield_row_allowed_apps"))
        val statsKt = resolveAppFile("src/main/java/com/stillfocus/app/ui/screens/StatsScreen.kt").readText(Charsets.UTF_8)
        assertTrue(statsKt.contains("insights_completion_title"))
        val mainKt = resolveAppFile("src/main/java/com/stillfocus/app/MainActivity.kt").readText(Charsets.UTF_8)
        assertTrue(mainKt.contains("stripPlantTag(focusIntention)"))
    }

    @Test
    fun monetizationContextSwitchAndRecoveryPreserveStopwatchAndIntentionAndAvoidPricePromises() {
        val moneyKt = resolveAppFile("src/main/java/com/stillfocus/app/Monetization.kt").readText(Charsets.UTF_8)
        assertTrue(moneyKt.contains("connect(silentRestore = true)"))
        assertTrue(moneyKt.contains("savePendingSpendMeta(requestId, stopwatchMode, intention)"))
        assertTrue(moneyKt.contains("recoverPendingSpends(autoStartRequestId = requestId)"))
        assertTrue(moneyKt.contains("stopwatchMode = swMode"))

        val enStrings = resolveAppFile("src/main/res/values/strings.xml").readText(Charsets.UTF_8)
        assertTrue(!enStrings.contains("Proposed ₹15/month"))
    }

    @Test
    fun soundscapesQaIsolationNotificationPrivacyAndBuilderContractsHold() {
        assertFalse(BuildConfig.IS_QA_BUILD)
        assertEquals(9, SoundMode.entries.size)
        assertTrue(SoundMode.entries.map { it.id }.containsAll(listOf("off", "rain", "wind", "ocean", "river", "brown", "white", "fireplace", "ambience")))

        val defaultSnap = StoreSnapshot()
        assertFalse(defaultSnap.easyViewEnabled)
        assertFalse(defaultSnap.notifFilterEnabled)

        val notifKt = resolveAppFile("src/main/java/com/stillfocus/app/FocusNotificationService.kt").readText(Charsets.UTF_8)
        assertFalse(notifKt.contains("EXTRA_TEXT"))
        assertFalse(notifKt.contains("EXTRA_TITLE"))
        assertTrue(notifKt.contains("NotificationFilterPolicy.shouldDismiss"))

        val moreKt = resolveAppFile("src/main/java/com/stillfocus/app/ui/screens/MoreScreen.kt").readText(Charsets.UTF_8)
        assertTrue(moreKt.contains("MindWillow Diagnostics (Sanitized)"))
        assertTrue(moreKt.contains("pref_easy_view"))

        val modesKt = resolveAppFile("src/main/java/com/stillfocus/app/ui/screens/ModesScreen.kt").readText(Charsets.UTF_8)
        assertTrue(modesKt.contains("modes_builder_step_fmt"))

        val storeKt = resolveAppFile("src/main/java/com/stillfocus/app/Store.kt").readText(Charsets.UTF_8)
        assertFalse(storeKt.contains("fallbackToDestructiveMigration"))
        assertTrue(storeKt.contains("if (oldVersion < 10)"))
        listOf(
            "idx_sessions_finished_start",
            "idx_block_events_ts",
            "idx_yt_rules_kind_val",
            "idx_tasks_subject",
            "idx_tasks_source_rule",
            "idx_chapters_subject",
            "idx_exams_subject_date"
        ).forEach { idxName ->
            assertTrue("Missing index $idxName in Store.kt", storeKt.contains(idxName))
        }
        assertTrue(storeKt.contains("consumedStrictProofNonces.size >= 16"))
        assertTrue(storeKt.contains(".takeLast(16)"))

        val moreKt2 = resolveAppFile("src/main/java/com/stillfocus/app/ui/screens/MoreScreen.kt").readText(Charsets.UTF_8)
        assertTrue(moreKt2.contains("(applyParentConfig || restoreMode == BackupImportMode.REPLACE) && snap.parentPinSet"))
        assertTrue(moreKt2.contains("executeRestore(currentBackupJson, restoreMode, applyParentConfig)"))

        val moneyKt = resolveAppFile("src/main/java/com/stillfocus/app/Monetization.kt").readText(Charsets.UTF_8)
        assertTrue(moneyKt.contains("restoreInFlight"))
        assertTrue(moneyKt.contains("connectInFlight"))

        assertEquals(SoundMode.FOREST_WIND, SoundMode.fromId("wind"))
        assertEquals(SoundMode.OFF, SoundMode.fromId("unknown_track"))
        val audioSvcKt = resolveAppFile("src/main/java/com/stillfocus/app/AmbientAudioService.kt").readText(Charsets.UTF_8)
        assertTrue(audioSvcKt.contains("fun restoreSavedSelection"))
        assertTrue(audioSvcKt.contains("clearSavedSelection: Boolean = true"))
        val hiStringsXml = resolveAppFile("src/main/res/values-hi/strings.xml").readText(Charsets.UTF_8)
        assertTrue(hiStringsXml.contains("<string name=\"app_name\">MindWillow</string>"))
        val qaHiStringsXml = resolveAppFile("src/qa/res/values-hi/strings.xml").readText(Charsets.UTF_8)
        assertTrue(qaHiStringsXml.contains("MindWillow QA"))

        val hasAdUnitField = BuildConfig::class.java.declaredFields.any { it.name == "AD_UNIT" }
        assertEquals(BuildConfig.ADS_ENABLED, hasAdUnitField)
        if (!BuildConfig.ADS_ENABLED) {
            assertEquals("", BuildConfig.API_URL)
        }

        val schedulerKt = resolveAppFile("src/main/java/com/stillfocus/app/FocusScheduler.kt").readText(Charsets.UTF_8)
        assertTrue(schedulerKt.contains("fun resyncCompletionAlarm"))
        assertTrue(schedulerKt.contains("fun openExactAlarmSettings"))

        val bootKt = resolveAppFile("src/main/java/com/stillfocus/app/BootReceiver.kt").readText(Charsets.UTF_8)
        assertTrue(bootKt.contains("ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"))

        val usageKt = resolveAppFile("src/main/java/com/stillfocus/app/UsageTracker.kt").readText(Charsets.UTF_8)
        assertTrue(usageKt.contains("unsafeCheckOpNoThrow"))
        assertTrue(usageKt.contains("fun openUsageAccessSettings"))

        val proguardTxt = resolveAppFile("proguard-rules.pro").readText(Charsets.UTF_8)
        assertTrue(proguardTxt.contains("-keep class com.stillfocus.app.UsageTracker"))

        // 3-layer Shield hardening: Accessibility XML, ForegroundAppWatchdog, YouTube fast scan, touch lock
        assertEquals(null, ForegroundAppWatchdog.selectMostRecentForegroundPackage(emptyList()))
        assertEquals(
            "com.instagram.android",
            ForegroundAppWatchdog.selectMostRecentForegroundPackage(
                listOf(
                    ForegroundUsageSample("com.google.android.youtube", 100L),
                    ForegroundUsageSample(" ", 500L),
                    ForegroundUsageSample("com.instagram.android", 250L)
                )
            )
        )

        val accXml = resolveAppFile("src/main/res/xml/accessibility.xml").readText(Charsets.UTF_8)
        assertTrue(accXml.contains("android:notificationTimeout=\"0\""))
        assertTrue(accXml.contains("flagIncludeNotImportantViews"))
        assertTrue(accXml.contains("typeViewClicked"))
        assertTrue(accXml.contains("typeViewFocused"))
        assertFalse(accXml.contains("typeViewTextChanged"))

        val accKt = resolveAppFile("src/main/java/com/stillfocus/app/FocusAccessibility.kt").readText(Charsets.UTF_8)
        assertTrue(accKt.contains("ForegroundAppWatchdog("))
        assertTrue(accKt.contains("triggerYouTubeFastScan()"))
        assertTrue(accKt.contains("stickyBlockedPkg"))
        assertTrue(accKt.contains("evaluateForegroundPackageFromWatchdog"))
        assertTrue(accKt.contains("shouldForceHomeForHardBlock"))
        assertTrue(accKt.contains("WINDOW_LIST_COALESCE_MS = 16L"))
        assertFalse(accKt.contains("ShieldKeeper"))

        val overlayKt = resolveAppFile("src/main/java/com/stillfocus/app/BlockingOverlay.kt").readText(Charsets.UTF_8)
        assertTrue(overlayKt.contains("if (event.actionMasked == MotionEvent.ACTION_UP)"))
    }

    @Test
    fun premiumUiAdaptersComputeRealFocusAndGardenMetrics() {
        val zone = java.time.ZoneOffset.UTC
        val nowWall = java.time.ZonedDateTime.of(2026, 12, 8, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val todayCompleted = Session(
            id = 1L,
            start = nowWall - 30 * MINUTE_MS,
            elapsed = 0L,
            duration = 25 * MINUTE_MS,
            boot = 1,
            subject = "Study",
            strict = false,
            premium = false,
            kind = "focus",
            finished = nowWall - 5 * MINUTE_MS,
            actual = 25 * MINUTE_MS
        )
        val todayIncomplete = Session(
            id = 2L,
            start = nowWall - 15 * MINUTE_MS,
            elapsed = 0L,
            duration = 25 * MINUTE_MS,
            boot = 1,
            subject = "Study",
            strict = false,
            premium = false,
            kind = "focus",
            finished = null,
            actual = 10 * MINUTE_MS
        )
        val todayBreak = Session(
            id = 3L,
            start = nowWall - 5 * MINUTE_MS,
            elapsed = 0L,
            duration = 5 * MINUTE_MS,
            boot = 1,
            subject = "Break",
            strict = false,
            premium = false,
            kind = "break",
            finished = nowWall,
            actual = 5 * MINUTE_MS
        )
        val yesterdayCompleted = Session(
            id = 4L,
            start = nowWall - 25 * 60 * MINUTE_MS,
            elapsed = 0L,
            duration = 45 * MINUTE_MS,
            boot = 1,
            subject = "Reading",
            strict = false,
            premium = false,
            kind = "focus",
            finished = nowWall - 24 * 60 * MINUTE_MS,
            actual = 45 * MINUTE_MS
        )
        val history = listOf(todayCompleted, todayIncomplete, todayBreak, yesterdayCompleted)

        assertEquals(25, com.stillfocus.app.ui.computeTodayFocusMinutes(history, nowWall, zone))
        assertEquals(2, com.stillfocus.app.ui.computeGardenCount(history))
        assertEquals(0.4f, com.stillfocus.app.ui.computeProgressFraction(25 * MINUTE_MS, 15 * MINUTE_MS, false), 0.001f)
        assertEquals(1.0f, com.stillfocus.app.ui.computeProgressFraction(0L, 0L, true), 0.001f)

        val snapWithRules = StoreSnapshot(
            rules = listOf(
                Rule(pkg = "com.example.a", limit = 0, blocked = true),
                Rule(pkg = "com.example.b", limit = 0, blocked = false)
            )
        )
        assertEquals(1, com.stillfocus.app.ui.resolveBlockedAppsCount(snapWithRules))

        val snapWithFocusSelection = snapWithRules.copy(focusBlockSelection = setOf("com.example.x", "com.example.y"))
        assertEquals(2, com.stillfocus.app.ui.resolveBlockedAppsCount(snapWithFocusSelection))
    }

    @Test
    fun premiumScreensPreserveContractsDarkThemeLocalizationAndSchedulerSync() {
        val alarmKt = resolveAppFile("src/main/java/com/stillfocus/app/FocusAlarmReceiver.kt").readText(Charsets.UTF_8)
        assertTrue(alarmKt.contains("FocusScheduler.resyncCompletionAlarm(appCtx, snap)"))

        val mainKt = resolveAppFile("src/main/java/com/stillfocus/app/MainActivity.kt").readText(Charsets.UTF_8)
        assertTrue(mainKt.contains("PremiumHomeScreen("))
        assertTrue(mainKt.contains("PremiumFocusSetupScreen("))
        assertTrue(mainKt.contains("PremiumActiveFocusScreen("))
        assertTrue(mainKt.contains("PremiumShieldScreen("))
        assertTrue(mainKt.contains("PremiumPermissionsScreen("))
        assertTrue(mainKt.contains("PremiumSettingsScreen("))
        assertTrue(mainKt.contains("PremiumOnboardingScreen("))
        assertTrue(mainKt.contains("PremiumBottomNav("))
        assertTrue(mainKt.contains("ModesScreen("))
        assertTrue(mainKt.contains("FocusScreen("))
        assertTrue(mainKt.contains("BlockScreen("))
        assertTrue(mainKt.contains("MoreScreen("))

        val premiumDir = resolveAppFile("src/main/java/com/stillfocus/app/ui/premium")
        val premiumFiles = premiumDir.listFiles()?.filter { it.extension == "kt" }.orEmpty()
        assertTrue(premiumFiles.size >= 11)
        val combined = premiumFiles.joinToString("\n") { it.readText(Charsets.UTF_8) }
        assertFalse(combined.contains("completedPlants"))
        assertFalse(combined.contains("youtubeStudyMode"))
        assertFalse(combined.contains("FocusAccessibility.isServiceEnabled"))
        assertFalse(combined.contains("UsagePermissionHelper"))
        assertFalse(combined.contains("ShieldKeeper"))
    }

    @Test
    fun regainGrowthAndUninstallGuardContractsHold() {
        val noStreak = SessionShareCard.buildText(
            SessionSharePayload(subject = "", minutes = 25, plantName = "Willow")
        )
        assertTrue(noStreak.contains("25 minutes of focus"))
        assertTrue(noStreak.contains("Willow"))
        assertTrue(noStreak.contains("MindWillow"))

        val withStreak = SessionShareCard.buildText(
            SessionSharePayload(subject = "Physics", minutes = 45, plantName = "Lotus", streakDays = 4)
        )
        assertTrue(withStreak.contains("4-day streak."))

        val now = 1_700_000_000_000L
        assertFalse(ReviewPrompter.shouldPromptForReview(4, 5, 0L, 0, now))
        assertTrue(ReviewPrompter.shouldPromptForReview(5, 5, 0L, 0, now))
        assertFalse(
            ReviewPrompter.shouldPromptForReview(
                completedFocusSessions = 8,
                minimumCompletedSessions = 5,
                lastPromptAtMs = now - 10L * 24L * 60L * 60L * 1000L,
                promptCount = 1,
                nowMs = now
            )
        )
        assertTrue(
            ReviewPrompter.shouldPromptForReview(
                completedFocusSessions = 12,
                minimumCompletedSessions = 5,
                lastPromptAtMs = now - (ReviewPrompter.SIXTY_DAYS_MS + 1_000L),
                promptCount = 1,
                nowMs = now
            )
        )
        assertFalse(
            ReviewPrompter.shouldPromptForReview(
                completedFocusSessions = 50,
                minimumCompletedSessions = 5,
                lastPromptAtMs = 0L,
                promptCount = ReviewPrompter.MAX_LIFETIME_PROMPTS,
                nowMs = now
            )
        )

        val partnerMsg = AccountabilityShare.buildMessage(
            partner = AccountabilityPartner(name = "Aarav"),
            minutes = 30,
            plantName = "Bamboo",
            subject = "Math"
        )
        assertTrue(partnerMsg.contains("Hi Aarav"))
        assertTrue(partnerMsg.contains("30 minute Math"))
        assertTrue(partnerMsg.contains("Bamboo"))

        assertTrue(
            StrictUninstallGuard.matchesUninstallSurface(
                eventPkg = "com.android.settings",
                visibleText = "App info MindWillow Force stop Uninstall",
                ownPackageName = "com.stillfocus.app"
            )
        )
        assertTrue(
            StrictUninstallGuard.matchesUninstallSurface(
                eventPkg = "com.google.android.packageinstaller",
                visibleText = "com.stillfocus.app अनइंस्टॉल करें?",
                ownPackageName = "com.stillfocus.app"
            )
        )
        assertFalse(
            StrictUninstallGuard.matchesUninstallSurface(
                eventPkg = "com.android.settings",
                visibleText = "App info Chrome Force stop",
                ownPackageName = "com.stillfocus.app"
            )
        )
        assertFalse(
            StrictUninstallGuard.matchesUninstallSurface(
                eventPkg = "com.whatsapp",
                visibleText = "MindWillow uninstall",
                ownPackageName = "com.stillfocus.app"
            )
        )

        val manifest = resolveAppFile("src/main/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertTrue(manifest.contains("androidx.core.content.FileProvider"))
        assertTrue(manifest.contains("@xml/file_paths"))
        assertTrue(resolveAppFile("src/main/res/xml/file_paths.xml").exists())

        val accKt = resolveAppFile("src/main/java/com/stillfocus/app/FocusAccessibility.kt").readText(Charsets.UTF_8)
        assertTrue(accKt.contains("StrictUninstallGuard.isUninstallOrAppInfoSurfaceForUs"))

        val themeKt = resolveAppFile("src/main/java/com/stillfocus/app/ui/theme/Theme.kt").readText(Charsets.UTF_8)
        assertTrue(themeKt.contains("useDynamicColor: Boolean = false"))

        val mainKt = resolveAppFile("src/main/java/com/stillfocus/app/MainActivity.kt").readText(Charsets.UTF_8)
        assertTrue(mainKt.contains("SessionShareCard.shareTextOnly"))
        assertTrue(mainKt.contains("ReviewPrompter.maybeAskForReview"))
        assertTrue(mainKt.contains("AccountabilityPartnerStore"))
        assertTrue(mainKt.contains("use_dynamic_color"))
    }
}
