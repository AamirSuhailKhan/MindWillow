package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class Milestone2CoreTest {
    @Test
    fun overlayControllerDoesNotSelfDestructWhenOverlayWindowOwnsFocus() {
        val controller = OverlayLifecycleController()
        val key = OverlayRestrictionKey(
            pkg = "com.JindoBlu.FourPlayers",
            action = BlockAction.BLOCK_FULL,
            reasonCode = "mode_app_blocked",
            modeName = "Study Mode",
            strict = false,
            enforceWithoutEmergency = false,
            langTag = "en"
        )
        // Initial evaluation attaches overlay for blocked game
        assertEquals(
            OverlayActionDirective.ShowNew(key, "49 min"),
            controller.nextOverlayDirective(key, "49 min")
        )
        controller.onOverlayAttached(key, "49 min")

        // Next tick/event: rootInActiveWindow reports ownPkg because overlay took focus,
        // while ownActivityResumed is false and top TYPE_APPLICATION is still FourPlayers.
        val resolution = controller.resolveObservation(
            OverlayObservation(
                screenInteractive = true,
                hasActiveWork = true,
                ownPkg = "com.stillfocus.app",
                ownActivityResumed = false,
                activeWindowPkg = "com.stillfocus.app",
                topApplicationPkg = "com.JindoBlu.FourPlayers",
                focusedWindowType = ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY
            )
        )
        assertEquals(OverlayResolution.EvaluateApp("com.JindoBlu.FourPlayers"), resolution)

        // Same key -> idempotent keep/update remaining without teardown!
        val directive = controller.nextOverlayDirective(key, "48 min")
        assertEquals(OverlayActionDirective.KeepOrUpdateRemaining("48 min"), directive)

        // Navigating to genuine MainActivity hides overlay
        val ownRes = controller.resolveObservation(
            OverlayObservation(
                screenInteractive = true,
                hasActiveWork = true,
                ownPkg = "com.stillfocus.app",
                ownActivityResumed = true,
                activeWindowPkg = "com.stillfocus.app",
                topApplicationPkg = "com.stillfocus.app",
                focusedWindowType = ObservedWindowType.APPLICATION
            )
        )
        assertEquals(OverlayResolution.HideOwnActivity, ownRes)

        // System notification shade / lockscreen dismisses overlay safely
        val shadeRes = controller.resolveObservation(
            OverlayObservation(
                screenInteractive = true,
                hasActiveWork = true,
                ownPkg = "com.stillfocus.app",
                ownActivityResumed = false,
                activeWindowPkg = "com.android.systemui",
                topApplicationPkg = "com.JindoBlu.FourPlayers",
                focusedWindowType = ObservedWindowType.SYSTEM_SHADE_OR_LOCKSCREEN,
                systemShadeExpanded = true
            )
        )
        assertEquals(OverlayResolution.HideSystemWindow, shadeRes)

        // Keyboard (IME) focus inside Chrome continues evaluating Chrome cleanly
        val imeRes = controller.resolveObservation(
            OverlayObservation(
                screenInteractive = true,
                hasActiveWork = true,
                ownPkg = "com.stillfocus.app",
                ownActivityResumed = false,
                activeWindowPkg = "com.google.android.inputmethod.latin",
                topApplicationPkg = "com.android.chrome",
                focusedWindowType = ObservedWindowType.INPUT_METHOD
            )
        )
        assertEquals(OverlayResolution.EvaluateApp("com.android.chrome"), imeRes)

        // Missing metadata cannot authorize exposure; hold until a known transition.
        assertEquals(
            OverlayResolution.HoldTransient("com.JindoBlu.FourPlayers"),
            controller.resolveObservation(
                OverlayObservation(
                    screenInteractive = true,
                    hasActiveWork = true,
                    ownPkg = "com.stillfocus.app",
                    ownActivityResumed = false,
                    activeWindowPkg = "com.stillfocus.app",
                    topApplicationPkg = null,
                    focusedWindowType = ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY
                )
            )
        )
        assertEquals(
            OverlayResolution.HoldTransient("com.JindoBlu.FourPlayers"),
            controller.resolveObservation(
                OverlayObservation(
                    screenInteractive = true,
                    hasActiveWork = true,
                    ownPkg = "com.stillfocus.app",
                    ownActivityResumed = false,
                    activeWindowPkg = "com.stillfocus.app",
                    topApplicationPkg = null,
                    focusedWindowType = ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY
                )
            )
        )
        assertEquals(
            OverlayResolution.HoldTransient("com.JindoBlu.FourPlayers"),
            controller.resolveObservation(
                OverlayObservation(
                    screenInteractive = true,
                    hasActiveWork = true,
                    ownPkg = "com.stillfocus.app",
                    ownActivityResumed = false,
                    activeWindowPkg = "com.stillfocus.app",
                    topApplicationPkg = null,
                    focusedWindowType = ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY
                )
            )
        )
    }

    @Test
    fun mindfulPauseDeadlineIsStableAcrossEventsAndDecisionUpdatesInPlace() {
        val controller = OverlayLifecycleController()
        val firstDeadline = controller.getOrInitMindfulDeadline("com.instagram.android", nowElapsedMs = 10_000L, durationMs = 5_000L)
        assertEquals(15_000L, firstDeadline)
        // Repeated events for same package preserve exact deadline without restarting 5s countdown
        assertEquals(15_000L, controller.getOrInitMindfulDeadline("com.instagram.android", nowElapsedMs = 12_500L, durationMs = 5_000L))

        val keyA = OverlayRestrictionKey("com.android.chrome", BlockAction.BLOCK_BROWSER_DOMAIN, "website_blocked", "Study", false, false, "en")
        controller.onOverlayAttached(keyA, "10 min")
        val keyB = OverlayRestrictionKey("com.android.chrome", BlockAction.BLOCK_FULL, "daily_limit_reached", "Study", false, false, "en")
        assertTrue(controller.nextOverlayDirective(keyB, "10 min") is OverlayActionDirective.UpdateContentInPlace)
    }

    @Test
    fun strictAndKidsTransitionPolicyBlocksAllBypassPathsAndValidatesAllowlist() {
        val study = ModeCatalog.defaultModes().first { it.id == "study" }
        val reading = ModeCatalog.defaultModes().first { it.id == "reading" }
        val kids = ModeCatalog.defaultModes().first { it.id == "kids" }
        val groupStudy = ModeCatalog.defaultModes().first { it.id == "group_study" }

        // Switching mode while Strict active without strict exit proof is denied with remaining countdown
        val activeStrict = ActiveSessionDescriptor(sessionId = 42L, modeId = "deep_focus", strict = true, kidsLocked = false)
        val blockedSwitch = SessionTransitionPolicy.evaluate(
            TransitionRequest(
                action = TransitionAction.SWITCH_MODE,
                targetMode = study,
                activeSession = activeStrict,
                replaceActiveConfirmed = true,
                strictExitProof = null,
                nowWallMs = 100_000L
            )
        )
        assertTrue(blockedSwitch is TransitionResult.RequiresStrictDelay)
        assertEquals(42L, (blockedSwitch as TransitionResult.RequiresStrictDelay).sessionId)

        // Proof bound to wrong session ID must fail!
        val staleProof = StrictExitProof(sessionId = 99L, issuedAtWallMs = 80_000L, unlockAtWallMs = 90_000L)
        assertTrue(
            SessionTransitionPolicy.evaluate(
                TransitionRequest(
                    action = TransitionAction.SWITCH_MODE,
                    targetMode = study,
                    activeSession = activeStrict,
                    replaceActiveConfirmed = true,
                    strictExitProof = staleProof,
                    nowWallMs = 100_000L
                )
            ) is TransitionResult.RequiresStrictDelay
        )

        // Proof issued with >= 10s delay for sessionId 42 succeeds cleanly
        val validProof = StrictExitProof(sessionId = 42L, issuedAtWallMs = 80_000L, unlockAtWallMs = 90_000L)
        assertEquals(
            TransitionResult.Allowed,
            SessionTransitionPolicy.evaluate(
                TransitionRequest(
                    action = TransitionAction.SWITCH_MODE,
                    targetMode = study,
                    activeSession = activeStrict,
                    replaceActiveConfirmed = true,
                    strictExitProof = validProof,
                    nowWallMs = 95_000L
                )
            )
        )

        // Kids Mode blocks switching even with strictExitProof unless caregiverAuthenticated == true
        val kidsActive = ActiveSessionDescriptor(sessionId = -1L, modeId = "kids", strict = true, kidsLocked = true, allowPauseResume = false)
        assertEquals(
            TransitionResult.RequiresCaregiverPin,
            SessionTransitionPolicy.evaluate(
                TransitionRequest(
                    action = TransitionAction.SWITCH_MODE,
                    targetMode = study,
                    activeSession = kidsActive,
                    caregiverAuthenticated = false,
                    strictExitProof = StrictExitProof(-1L, 80_000L, 90_000L),
                    nowWallMs = 95_000L
                )
            )
        )
        assertEquals(TransitionResult.FutureScopedDenied, SessionTransitionPolicy.evaluate(TransitionRequest(TransitionAction.START_MODE, targetMode = groupStudy)))
        assertEquals(TransitionResult.ModeNotFound, SessionTransitionPolicy.evaluate(TransitionRequest(TransitionAction.START_MODE, targetMode = null)))
        assertEquals(
            TransitionResult.PauseNotAllowed,
            SessionTransitionPolicy.evaluate(TransitionRequest(TransitionAction.PAUSE_RESUME, activeSession = kidsActive, caregiverAuthenticated = true))
        )

        // Safe Reading mode validation prevents device lockout when Kindle/Books/Adobe are missing
        val installedWithoutReading = setOf("com.whatsapp", "com.android.chrome")
        val readingDecision = SessionTransitionPolicy.evaluate(
            TransitionRequest(
                action = TransitionAction.START_MODE,
                targetMode = reading,
                installedUserPackages = installedWithoutReading
            )
        )
        assertTrue(readingDecision is TransitionResult.InvalidAllowlist)
        val report = (readingDecision as TransitionResult.InvalidAllowlist).report
        assertTrue(report.installedApprovedApps.isEmpty())
        assertEquals(reading.apps, report.unavailableApprovedApps)

        // Also PolicyEngine skips allowlist lockout when scheduled reading mode has zero installed approved apps
        val scheduledReadingCtx = PolicyContext(
            pkg = "com.whatsapp",
            ownPkg = "com.stillfocus.app",
            protectedPackages = setOf("com.android.settings"),
            nowWallMs = 1_000_000L,
            nowElapsedMs = 50_000L,
            nowLocal = LocalDateTime.of(2026, 11, 29, 10, 0),
            currentBoot = 1,
            activeScheduleModes = listOf(reading),
            installedUserPackages = installedWithoutReading
        )
        assertEquals(BlockAction.ALLOW, ModePolicyEngine.evaluate(scheduledReadingCtx).action)
        assertFalse(kids.validateAllowlist(setOf(YOUTUBE_KIDS_PKG)).installedApprovedApps.isEmpty())
    }

    @Test
    fun shieldHealthSeparatesSettingsEnabledFromBoundAndSideloadRestricted() {
        val interrupted = ShieldHealthSnapshot(
            accessibilitySettingEnabled = true,
            serviceBound = false,
            serviceInterrupted = true,
            usageStatsGranted = true,
            notificationsGranted = true,
            exactAlarmsGranted = true,
            batteryOptimizationIgnored = false,
            likelySideloadRestricted = true
        )
        assertEquals(ShieldOverallStatus.SERVICE_INTERRUPTED, interrupted.overallStatus)
        assertFalse(interrupted.canEnforceBlocking)

        val restricted = interrupted.copy(accessibilitySettingEnabled = false, serviceInterrupted = false)
        assertEquals(ShieldOverallStatus.OFF_RESTRICTED_SETTINGS_LIKELY, restricted.overallStatus)

        val ready = interrupted.copy(serviceBound = true, serviceInterrupted = false)
        assertEquals(ShieldOverallStatus.ACTIVE_READY, ready.overallStatus)
        assertTrue(ready.canEnforceBlocking)
    }
}
