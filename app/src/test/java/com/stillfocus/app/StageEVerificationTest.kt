package com.stillfocus.app

import com.stillfocus.core.AdSafetyPolicy
import com.stillfocus.core.AppearanceMode
import com.stillfocus.core.ModeCatalog
import com.stillfocus.core.ModePresetState
import com.stillfocus.core.PresetSyncEngine
import com.stillfocus.core.RecoveryBackupPolicy
import com.stillfocus.core.ResponsiveLayoutPolicy
import com.stillfocus.core.ShieldHealthSnapshot
import com.stillfocus.core.ShieldOverallStatus
import com.stillfocus.core.ShieldProtectionStage
import com.stillfocus.core.ShieldStatusEvaluator
import com.stillfocus.core.StudyCatalog
import com.stillfocus.core.ModeRecommendationEngine
import com.stillfocus.core.OfflineKeylessYouTubeProvider
import com.stillfocus.core.YouTubeCatalogSearchQuery
import com.stillfocus.core.YouTubeCatalogResult
import com.stillfocus.core.UserAgeContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDateTime
import javax.xml.parsers.DocumentBuilderFactory

class StageEVerificationTest {

    private fun resolveAppFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val fromRoot = File("app/$relativePath")
        if (fromRoot.exists()) return fromRoot
        error("Could not locate $relativePath from ${File(".").absolutePath}")
    }

    @Test
    fun mainManifestEnforcesBackupOffReceiversServicesAndZeroAdId() {
        val manifest = resolveAppFile("src/main/AndroidManifest.xml")
        val xml = manifest.readText(Charsets.UTF_8)
        assertFalse("Base manifest must never hardcode AD_ID permission", xml.contains("AD_ID"))
        assertFalse("Base manifest must not contain AdActivity", xml.contains("AdActivity"))

        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifest)
        val appEl = doc.getElementsByTagName("application").item(0)
        val allowBackup = appEl.attributes.getNamedItem("android:allowBackup")?.nodeValue
        assertEquals("false", allowBackup)

        val componentNames = buildSet {
            for (tag in listOf("activity", "service", "receiver")) {
                val nodes = doc.getElementsByTagName(tag)
                for (i in 0 until nodes.length) {
                    val nameAttr = nodes.item(i).attributes.getNamedItem("android:name")?.nodeValue
                    if (nameAttr != null) add(nameAttr)
                }
            }
        }
        listOf(
            ".MainActivity",
            ".FocusAccessibility",
            ".FocusNotificationService",
            ".AmbientAudioService",
            ".FocusQuickTileService",
            ".FocusWidgetProvider",
            ".FocusAlarmReceiver",
            ".BootReceiver"
        ).forEach { expected ->
            assertTrue("Missing manifest component $expected", expected in componentNames)
        }
        assertTrue(
            "BootReceiver must handle MY_PACKAGE_REPLACED for alarm re-sync",
            xml.contains("android.intent.action.MY_PACKAGE_REPLACED")
        )
        assertTrue(
            "BootReceiver must handle SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
            xml.contains("android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED")
        )
        assertFalse("Common manifest must not force INTERNET onto adfree builds", xml.contains("android.permission.INTERNET"))
        assertFalse("Common manifest must not force ACCESS_NETWORK_STATE onto adfree builds", xml.contains("android.permission.ACCESS_NETWORK_STATE"))

        val adfreeManifest = resolveAppFile("src/adfree/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertTrue(adfreeManifest.contains("android.permission.INTERNET") && adfreeManifest.contains("tools:node=\"remove\""))
        assertTrue(adfreeManifest.contains("android.permission.ACCESS_NETWORK_STATE") && adfreeManifest.contains("tools:node=\"remove\""))

        val monetizedManifest = resolveAppFile("src/monetized/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertTrue(monetizedManifest.contains("android.permission.INTERNET"))
        assertTrue(monetizedManifest.contains("android.permission.ACCESS_NETWORK_STATE"))
        val realEncoded = com.stillfocus.core.LocalBackupCodec.encode(
            com.stillfocus.core.LocalBackupCodec.ParsedBackup(
                schema = 6,
                exportedAt = 1_700_000_000_000L,
                subjects = listOf("General"),
                youtubeItems = emptyList(),
                tasks = emptyList(),
                chapters = emptyList(),
                exams = emptyList(),
                plans = emptyList(),
                rules = emptyList(),
                browserCategories = emptyList(),
                modes = emptyList(),
                history = emptyList(),
                achievements = emptyList(),
                studyPreferences = null,
                sessionTemplates = null,
                parentConfig = null,
                preferences = null
            )
        )
        val realPreview = com.stillfocus.core.LocalBackupCodec.preview(realEncoded)
        assertEquals(6, realPreview?.schema)
    }

    @Test
    fun buildFlavorMonetizationAndChildSafetyMatrixHolds() {
        assertEquals("com.stillfocus.app", BuildConfig.APPLICATION_ID)
        // Child and unknown ages never see ads or Billing purchase prompts in either flavor
        assertFalse(AdSafetyPolicy.canInitializeAdsSdk(BuildConfig.ADS_ENABLED, UserAgeContext.UNKNOWN, kidsModeActive = false))
        assertFalse(AdSafetyPolicy.canInitializeAdsSdk(BuildConfig.ADS_ENABLED, UserAgeContext.UNDER_18, kidsModeActive = false))
        assertFalse(AdSafetyPolicy.canInitializeAdsSdk(BuildConfig.ADS_ENABLED, UserAgeContext.ADULT_18_PLUS, kidsModeActive = true))
        assertFalse(AdSafetyPolicy.canInitializeBilling(UserAgeContext.UNDER_18, kidsModeActive = false))
        assertFalse(AdSafetyPolicy.canInitializeBilling(UserAgeContext.ADULT_18_PLUS, kidsModeActive = true))
        assertTrue(AdSafetyPolicy.canInitializeBilling(UserAgeContext.ADULT_18_PLUS, kidsModeActive = false))
        assertTrue(AdSafetyPolicy.shouldResetAdsSession(wasAdultEligible = true, nowAdultEligible = false))

        val adultOutOfSession = AdSafetyPolicy.canInitializeAdsSdk(
            adsBuildEnabled = BuildConfig.ADS_ENABLED,
            ageContext = UserAgeContext.ADULT_18_PLUS,
            kidsModeActive = false
        )
        assertEquals(BuildConfig.ADS_ENABLED, adultOutOfSession)
    }

    @Test
    fun builtinModeCatalogMatches24LocalPlus1FutureContract() {
        val all = ModeCatalog.defaultModes()
        val activeLocal = all.filter { !it.futureScoped }
        val futureScoped = all.filter { it.futureScoped }
        assertEquals(24, activeLocal.size)
        assertEquals(1, futureScoped.size)
        assertEquals("group_study", futureScoped.single().id)
        val kids = activeLocal.first { it.id == "kids" }
        assertTrue(kids.allowlistMode)
        assertTrue(activeLocal.all { it.colorHex.startsWith("#") && it.colorHex.length == 7 })
    }

    @Test
    fun stageEPoliciesComposeCleanlyInAppLayer() {
        // Appearance migration contract
        assertEquals(AppearanceMode.SYSTEM, AppearanceMode.resolveInitial(null, hasLegacyDarkKey = false, legacyDarkValue = false))
        assertEquals(AppearanceMode.DARK, AppearanceMode.resolveInitial(null, hasLegacyDarkKey = true, legacyDarkValue = true))
        assertEquals(AppearanceMode.LIGHT, AppearanceMode.resolveInitial(null, hasLegacyDarkKey = true, legacyDarkValue = false))

        // Narrow 320dp + 2.0x font accessibility
        val compact2x = ResponsiveLayoutPolicy.evaluate(widthDp = 320, fontScale = 2.0f)
        assertTrue(compact2x.stackedTimerKinds)
        assertTrue(compact2x.useAdaptiveNavMenu)
        assertEquals(2, compact2x.presetColumns)

        // Shield armed vs active distinction
        val studyMode = ModeCatalog.defaultModes().first { it.id == "study" }
        val health = ShieldHealthSnapshot(
            accessibilitySettingEnabled = true,
            serviceBound = true,
            serviceInterrupted = false,
            usageStatsGranted = false,
            notificationsGranted = true,
            exactAlarmsGranted = true,
            batteryOptimizationIgnored = true,
            likelySideloadRestricted = false
        )
        assertEquals(ShieldOverallStatus.ACTIVE_READY, health.overallStatus)
        val idleWithRule = ShieldStatusEvaluator.evaluate(
            health = health,
            nowLocal = LocalDateTime.of(2026, 11, 30, 12, 0),
            configuredBlockedApps = 1,
            configuredLimitsCount = 2,
            configuredPauseCount = 0,
            configuredShortsEnabled = false,
            configuredAllowlistMode = false
        )
        assertEquals(ShieldProtectionStage.READY_ARMED, idleWithRule.stage)
        assertTrue(idleWithRule.limitedByUsageAccess)

        // Recovery confirmation + preset exclusion preservation
        assertTrue(RecoveryBackupPolicy.isBackupAcknowledged("ABCD-EFGH-IJKL-MNOP", true, "mnop"))
        assertFalse(RecoveryBackupPolicy.isBackupAcknowledged("ABCD-EFGH-IJKL-MNOP", false, "mnop"))
        val update = PresetSyncEngine.findAvailableUpdates(
            storedModes = listOf(studyMode.copy(apps = emptySet())),
            states = mapOf(
                studyMode.id to ModePresetState(
                    modeId = studyMode.id,
                    appliedVersion = 1,
                    customized = true,
                    excludedApps = emptySet()
                )
            )
        )
        assertEquals(1, update.size)
        assertEquals(studyMode.id, update.first().modeId)
        assertEquals(studyMode.apps, update.first().addedApps)

        // V2.4 Study Library, deterministic recommendations, and keyless YouTube API boundary
        assertTrue(StudyCatalog.curatedChannels.isNotEmpty())
        assertFalse(OfflineKeylessYouTubeProvider.isLiveApiConfigured)
        assertEquals(
            YouTubeCatalogResult.OfflineKeylessUnavailable,
            OfflineKeylessYouTubeProvider.searchLiveCatalogue(YouTubeCatalogSearchQuery("calculus"))
        )
        val rec = ModeRecommendationEngine.recommend(LocalDateTime.of(2026, 11, 30, 14, 0), true, 1, 0)
        assertEquals("exam", rec.modeId)
        assertEquals(4, StudyCatalog.defaultTemplates.size)
        assertEquals(4, StudyCatalog.kidsActivities.size)
    }
}
