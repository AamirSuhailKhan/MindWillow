package com.stillfocus.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

enum class EntitlementTier {
    CHILD_SAFE_ISOLATED,
    FREE_BASIC,
    REWARD_CREDITS_ACTIVE,
    SUBSCRIPTION_ACTIVE,
    EXPIRED
}

data class CapabilitySet(
    val tier: EntitlementTier,
    val basicFocusFree: Boolean = true,
    val childSafetyEnabled: Boolean = true,
    val advancedFocusAllowed: Boolean,
    val legacySelectiveFiltersAllowed: Boolean,
    val adsAllowed: Boolean,
    val billingAllowed: Boolean
)

fun evaluateCapabilities(
    ageContext: UserAgeContext,
    kidsModeActive: Boolean,
    subscriptionUntilMs: Long,
    rewardCredits: Int,
    activePremiumSession: Boolean,
    nowWallMs: Long
): CapabilitySet {
    if (kidsModeActive || ageContext != UserAgeContext.ADULT_18_PLUS) {
        return CapabilitySet(
            tier = EntitlementTier.CHILD_SAFE_ISOLATED,
            advancedFocusAllowed = false,
            legacySelectiveFiltersAllowed = false,
            adsAllowed = false,
            billingAllowed = false
        )
    }
    val subActive = subscriptionUntilMs > nowWallMs
    val tier = when {
        subActive -> EntitlementTier.SUBSCRIPTION_ACTIVE
        rewardCredits > 0 || activePremiumSession -> EntitlementTier.REWARD_CREDITS_ACTIVE
        subscriptionUntilMs > 0L -> EntitlementTier.EXPIRED
        else -> EntitlementTier.FREE_BASIC
    }
    return CapabilitySet(
        tier = tier,
        advancedFocusAllowed = subActive || rewardCredits > 0 || activePremiumSession,
        legacySelectiveFiltersAllowed = subActive || activePremiumSession || rewardCredits >= 0,
        adsAllowed = !subActive,
        billingAllowed = true
    )
}

data class SessionExitDecision(
    val allowedNow: Boolean,
    val requiresParentPin: Boolean,
    val strictDelaySeconds: Long
)

object SessionExitPolicy {
    const val STRICT_EXIT_DELAY_MS = 10_000L

    fun evaluateTermination(
        strictMode: Boolean,
        kidsLocked: Boolean,
        parentAuthenticated: Boolean,
        unlockAtWallMs: Long,
        nowWallMs: Long
    ): SessionExitDecision {
        if (kidsLocked && !parentAuthenticated) {
            return SessionExitDecision(allowedNow = false, requiresParentPin = true, strictDelaySeconds = 0L)
        }
        if (!strictMode) {
            return SessionExitDecision(allowedNow = true, requiresParentPin = false, strictDelaySeconds = 0L)
        }
        val remainingMs = (unlockAtWallMs - nowWallMs).coerceAtLeast(0L)
        val remainingSecs = (remainingMs + 999L) / 1000L
        return SessionExitDecision(
            allowedNow = remainingSecs == 0L,
            requiresParentPin = false,
            strictDelaySeconds = remainingSecs
        )
    }
}

enum class ModeCategory {
    STUDY,
    DETOX,
    WELLBEING,
    PRODUCTIVITY,
    FAMILY,
    SAFETY,
    CUSTOM
}

enum class BlockAction {
    ALLOW,
    BLOCK_FULL,
    BLOCK_SHORTS,
    BLOCK_REELS,
    BLOCK_BROWSER_DOMAIN,
    BLOCK_BROWSER_UNSAFE,
    BLOCK_BROWSER_UNSUPPORTED,
    BLOCK_YOUTUBE_NON_STUDY,
    KIDS_YOUTUBE_REDIRECT,
    MINDFUL_PAUSE
}

enum class UserAgeContext {
    UNKNOWN,
    UNDER_18,
    ADULT_18_PLUS
}

data class ActiveModeClock(
    val startWall: Long,
    val startElapsed: Long,
    val durationMs: Long,
    val bootCount: Int,
    val paused: Boolean = false,
    val pausedAtElapsed: Long = 0L,
    val accumulatedPauseMs: Long = 0L,
    val stopwatchMode: Boolean = false,
    val elapsedAtPauseMs: Long = -1L
) {
    fun elapsed(nowWall: Long, nowElapsed: Long, currentBoot: Int): Long {
        if (paused && elapsedAtPauseMs >= 0L) {
            return if (stopwatchMode) elapsedAtPauseMs.coerceAtLeast(0L)
            else elapsedAtPauseMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
        }
        val raw = if (bootCount >= 0 && bootCount == currentBoot && nowElapsed >= startElapsed) {
            val effectiveNow = if (paused && pausedAtElapsed >= startElapsed) pausedAtElapsed else nowElapsed
            (effectiveNow - startElapsed - accumulatedPauseMs).coerceAtLeast(0L)
        } else {
            (nowWall - startWall - accumulatedPauseMs).coerceAtLeast(0L)
        }
        return if (stopwatchMode) raw else raw.coerceIn(0L, durationMs.coerceAtLeast(0L))
    }

    fun remaining(nowWall: Long, nowElapsed: Long, currentBoot: Int): Long {
        if (stopwatchMode) return durationMs.coerceAtLeast(MINUTE_MS)
        return (durationMs - elapsed(nowWall, nowElapsed, currentBoot)).coerceIn(0L, durationMs.coerceAtLeast(0L))
    }

    fun pause(nowElapsed: Long, nowWall: Long = 0L, currentBoot: Int = bootCount): ActiveModeClock {
        if (paused) return this
        val capturedElapsed = elapsed(
            nowWall = if (nowWall > 0L) nowWall else startWall,
            nowElapsed = nowElapsed,
            currentBoot = currentBoot
        )
        return copy(paused = true, pausedAtElapsed = nowElapsed, elapsedAtPauseMs = capturedElapsed)
    }

    fun resume(nowElapsed: Long, nowWall: Long = 0L, currentBoot: Int = bootCount): ActiveModeClock {
        if (!paused) return this
        if (bootCount >= 0 && bootCount == currentBoot && pausedAtElapsed >= startElapsed && nowElapsed >= pausedAtElapsed) {
            val extraPause = (nowElapsed - pausedAtElapsed).coerceAtLeast(0L)
            return copy(
                paused = false,
                pausedAtElapsed = 0L,
                accumulatedPauseMs = accumulatedPauseMs + extraPause,
                elapsedAtPauseMs = -1L
            )
        }
        val preserved = if (elapsedAtPauseMs >= 0L) elapsedAtPauseMs else 0L
        val wallAnchor = if (nowWall > 0L) nowWall - preserved else startWall
        return copy(
            startWall = wallAnchor,
            startElapsed = nowElapsed - preserved,
            bootCount = currentBoot,
            paused = false,
            pausedAtElapsed = 0L,
            accumulatedPauseMs = 0L,
            elapsedAtPauseMs = -1L
        )
    }
}

data class ModeConfig(
    val id: String,
    val templateKey: String,
    val name: String,
    val iconKey: String,
    val colorHex: String,
    val category: ModeCategory,
    val durationMin: Int = 25,
    val allowlistMode: Boolean = false,
    val apps: Set<String> = emptySet(),
    val appLimitsMin: Map<String, Int> = emptyMap(),
    val appLaunchLimits: Map<String, Int> = emptyMap(),
    val blockShorts: Boolean = false,
    val blockReels: Boolean = false,
    val blockUnsafeDomains: Boolean = false,
    val youtubeStudyOnly: Boolean = false,
    val browserAllowlistMode: Boolean = false,
    val domains: Set<String> = emptySet(),
    val strictMode: Boolean = false,
    val allowEmergency: Boolean = true,
    val allowPauseResume: Boolean = true,
    val mindfulPauseApps: Set<String> = emptySet(),
    val dndSuggested: Boolean = false,
    val scheduleStartMin: Int = 0,
    val scheduleEndMin: Int = 0,
    val scheduleDays: Set<DayOfWeek> = emptySet(),
    val scheduleEnabled: Boolean = false,
    val favorite: Boolean = false,
    val enabled: Boolean = true,
    val futureScoped: Boolean = false,
    val requiresKidsPinToExit: Boolean = false,
    val displayOrder: Int = -1
) {
    fun isScheduledActive(at: LocalDateTime): Boolean {
        if (!enabled || !scheduleEnabled || futureScoped) return false
        return Schedule(scheduleStartMin, scheduleEndMin, scheduleDays).active(at)
    }

    /**
     * An allowlist mode with zero selected apps would otherwise block almost every app on the phone.
     */
    fun hasInvalidEmptyAllowlist(): Boolean = allowlistMode && apps.isEmpty()

    fun sanitizeForSave(): ModeConfig =
        if (hasInvalidEmptyAllowlist()) copy(allowlistMode = false) else this
}

data class KidsPolicyConfig(
    val kidsModeActive: Boolean = false,
    val approvedApps: Set<String> = setOf(YOUTUBE_KIDS_PKG),
    val appLimitsMin: Map<String, Int> = emptyMap(),
    val schoolSchedule: Schedule? = null,
    val bedtimeSchedule: Schedule? = null,
    val restrictBrowser: Boolean = true,
    val safeBrowsing: Boolean = true,
    val allowYouTubeKids: Boolean = true,
    val allowEmergencyCalling: Boolean = true,
    val youtubeKidsGuidedDone: Boolean = false
)

data class PolicyContext(
    val pkg: String,
    val ownPkg: String,
    val protectedPackages: Set<String>,
    val nowWallMs: Long,
    val nowElapsedMs: Long,
    val nowLocal: LocalDateTime,
    val currentBoot: Int,
    val activeMode: ModeConfig? = null,
    val activeClock: ActiveModeClock? = null,
    val activeScheduleModes: List<ModeConfig> = emptyList(),
    val legacySessionActive: Boolean = false,
    val legacyScheduleActive: Boolean = false,
    val legacyAllowlistMode: Boolean = false,
    val legacyBlockedApps: Set<String> = emptySet(),
    val legacyPauseApps: Set<String> = emptySet(),
    val legacyAppLimitMin: Int = 0,
    val legacyShortsEnabled: Boolean = false,
    val legacyDomains: Set<String> = emptySet(),
    val adultPremiumAuthorized: Boolean = false,
    val entitlementSubscribedAdult: Boolean = false,
    val kidsPolicy: KidsPolicyConfig = KidsPolicyConfig(),
    val kidsExceptionUntilElapsedByPkg: Map<String, Long> = emptyMap(),
    val emergencyBypassUntilElapsed: Long = 0L,
    val pausePassUntilElapsed: Long = 0L,
    val todayUsageMsByPkg: Map<String, Long> = emptyMap(),
    val todayLaunchesByPkg: Map<String, Int> = emptyMap(),
    val detectedViewIds: Set<String> = emptySet(),
    val detectedBrowserHost: String? = null,
    val detectedBrowserTitle: String = "",
    val browserObservation: BrowserObservationResult? = null,
    val detectedYouTubeText: String = "",
    val detectedYouTubeChannelText: String = "",
    val detectedYouTubeTitleText: String = "",
    val enabledBrowserCategories: Set<DomainCategory> = emptySet(),
    val approvedYouTubeItems: List<YouTubeStudyItem> = emptyList(),
    val blockYouTubeHomeRecommendations: Boolean = false,
    val blockYouTubeComments: Boolean = false,
    val installedUserPackages: Set<String>? = null,
    val timedAppBlock: TimedAppBlock? = null,
    val activeStrict: Boolean = false,
    val policyGeneration: Long = 0L
)

data class PolicyDecision(
    val action: BlockAction,
    val reasonCode: String,
    val modeName: String? = null,
    val remainingMs: Long? = null,
    val strict: Boolean = false,
    val enforceWithoutEmergency: Boolean = false
)

enum class AppPickCategory {
    SOCIAL,
    VIDEO,
    GAMES,
    SHOPPING,
    STUDY_READ,
    PRODUCTIVITY,
    OTHER
}

object ModeCatalog {
    val DEFAULT_SOCIAL_PACKAGES = setOf(
        "com.instagram.android",
        "com.facebook.katana",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.twitter.android",
        "com.snapchat.android",
        "com.reddit.frontpage",
        "org.telegram.messenger",
        "com.discord"
    )

    val DEFAULT_VIDEO_PACKAGES = setOf(
        "com.google.android.youtube",
        "com.netflix.mediaclient",
        "com.amazon.avod.thirdpartyclient",
        "in.startv.hotstar",
        "com.jio.media.ondemand"
    )

    val DEFAULT_GAMING_PACKAGES = setOf(
        "com.pubg.imobile",
        "com.tencent.ig",
        "com.dts.freefireth",
        "com.dts.freefiremax",
        "com.supercell.clashofclans",
        "com.mojang.minecraftpe",
        "com.ludo.king",
        "com.JindoBlu.FourPlayers",
        "com.activision.callofduty.shooter",
        "com.ea.gp.fifamobile",
        "com.chess"
    )

    val DEFAULT_READING_STUDY_PACKAGES = setOf(
        "com.amazon.kindle",
        "com.google.android.apps.books",
        "com.adobe.reader",
        "com.google.android.apps.docs",
        "cn.wps.moffice_eng",
        "org.readera",
        "com.flyersoft.moonreader"
    )

    val DEFAULT_WORK_COMMUNICATION_PACKAGES = setOf(
        "com.slack",
        "com.microsoft.teams",
        "com.google.android.gm",
        "com.microsoft.office.outlook",
        "us.zoom.videomeetings"
    )

    val DEFAULT_SHOPPING_PACKAGES = setOf(
        "com.amazon.mShop.android.shopping",
        "in.amazon.mShop.android.shopping",
        "com.flipkart.android",
        "com.meesho.supply",
        "com.myntra.android",
        "com.snapdeal.main",
        "com.ajio.retail",
        "com.nykaa.app",
        "in.swiggy.android",
        "com.application.zomato",
        "com.grofers.customerapp",
        "com.zeptonow.app",
        "com.ebay.mobile"
    )

    val DEFAULT_STUDY_SAFE_DOMAINS = setOf(
        "wikipedia.org",
        "khanacademy.org",
        "ncert.nic.in",
        "nptel.ac.in",
        "swayam.gov.in",
        "scholar.google.com"
    )

    fun classifyAppCategory(pkg: String, androidCategory: Int = -1): AppPickCategory {
        val lower = pkg.lowercase()
        return when {
            pkg in DEFAULT_SOCIAL_PACKAGES || lower.contains("whatsapp") || lower.contains("linkedin") || lower.contains("pinterest") -> AppPickCategory.SOCIAL
            pkg in DEFAULT_VIDEO_PACKAGES || pkg == YOUTUBE_KIDS_PKG || lower.contains("vlc") || lower.contains("mxtech") -> AppPickCategory.VIDEO
            pkg in DEFAULT_GAMING_PACKAGES || androidCategory == 0 || lower.contains("game") -> AppPickCategory.GAMES
            pkg in DEFAULT_READING_STUDY_PACKAGES || lower.contains("khanacademy") || lower.contains("duolingo") || lower.contains("coursera") || lower.contains("udemy") -> AppPickCategory.STUDY_READ
            pkg in DEFAULT_SHOPPING_PACKAGES || lower.contains("amazon") || lower.contains("flipkart") || lower.contains("meesho") || lower.contains("myntra") || lower.contains("shopping") -> AppPickCategory.SHOPPING
            pkg in DEFAULT_WORK_COMMUNICATION_PACKAGES || androidCategory == 7 || lower.contains("notion") || lower.contains("evernote") || lower.contains("drive") -> AppPickCategory.PRODUCTIVITY
            androidCategory == 4 -> AppPickCategory.SOCIAL
            androidCategory == 2 -> AppPickCategory.VIDEO
            else -> AppPickCategory.OTHER
        }
    }

    fun defaultModes(): List<ModeConfig> = listOf(
        ModeConfig(
            id = "study",
            templateKey = "study",
            name = "Study Mode",
            iconKey = "book",
            colorHex = "#1E5641",
            category = ModeCategory.STUDY,
            durationMin = 50,
            apps = DEFAULT_SOCIAL_PACKAGES + DEFAULT_GAMING_PACKAGES,
            blockShorts = true,
            blockReels = true,
            favorite = true
        ),
        ModeConfig(
            id = "kids",
            templateKey = "kids",
            name = "Kids Mode",
            iconKey = "child",
            colorHex = "#2A6B78",
            category = ModeCategory.FAMILY,
            durationMin = 60,
            allowlistMode = true,
            apps = setOf(YOUTUBE_KIDS_PKG),
            blockShorts = true,
            blockReels = true,
            blockUnsafeDomains = true,
            strictMode = true,
            allowEmergency = true,
            allowPauseResume = false,
            requiresKidsPinToExit = true,
            favorite = true
        ),
        ModeConfig(
            id = "youtube_study",
            templateKey = "youtube_study",
            name = "YouTube Study Mode",
            iconKey = "play_learn",
            colorHex = "#9F4332",
            category = ModeCategory.STUDY,
            durationMin = 45,
            blockShorts = true,
            youtubeStudyOnly = true,
            appLimitsMin = mapOf("com.google.android.youtube" to 90),
            favorite = true
        ),
        ModeConfig(
            id = "deep_focus",
            templateKey = "deep_focus",
            name = "Deep Focus Mode",
            iconKey = "bolt",
            colorHex = "#143A2C",
            category = ModeCategory.STUDY,
            durationMin = 90,
            apps = DEFAULT_SOCIAL_PACKAGES + DEFAULT_VIDEO_PACKAGES + DEFAULT_GAMING_PACKAGES,
            blockShorts = true,
            blockReels = true,
            strictMode = true,
            dndSuggested = true,
            favorite = true
        ),
        ModeConfig(
            id = "pomodoro",
            templateKey = "pomodoro",
            name = "Pomodoro Mode",
            iconKey = "timer",
            colorHex = "#295B47",
            category = ModeCategory.STUDY,
            durationMin = 25,
            apps = DEFAULT_SOCIAL_PACKAGES,
            blockShorts = true,
            blockReels = true,
            favorite = true
        ),
        ModeConfig(
            id = "exam",
            templateKey = "exam",
            name = "Exam Mode",
            iconKey = "school",
            colorHex = "#8C5A22",
            category = ModeCategory.STUDY,
            durationMin = 120,
            apps = DEFAULT_SOCIAL_PACKAGES + DEFAULT_VIDEO_PACKAGES + DEFAULT_GAMING_PACKAGES,
            blockShorts = true,
            blockReels = true,
            blockUnsafeDomains = true,
            strictMode = true,
            dndSuggested = true
        ),
        ModeConfig(
            id = "sleep",
            templateKey = "sleep",
            name = "Sleep Mode",
            iconKey = "bedtime",
            colorHex = "#24344D",
            category = ModeCategory.WELLBEING,
            durationMin = 480,
            apps = DEFAULT_SOCIAL_PACKAGES + DEFAULT_VIDEO_PACKAGES + DEFAULT_GAMING_PACKAGES,
            blockShorts = true,
            blockReels = true,
            dndSuggested = true,
            scheduleStartMin = 22 * 60 + 30,
            scheduleEndMin = 6 * 60 + 30,
            scheduleDays = DayOfWeek.entries.toSet()
        ),
        ModeConfig(
            id = "work",
            templateKey = "work",
            name = "Work Mode",
            iconKey = "work",
            colorHex = "#345463",
            category = ModeCategory.PRODUCTIVITY,
            durationMin = 60,
            apps = DEFAULT_SOCIAL_PACKAGES + DEFAULT_GAMING_PACKAGES,
            blockReels = true,
            blockShorts = true,
            scheduleStartMin = 9 * 60,
            scheduleEndMin = 17 * 60,
            scheduleDays = setOf(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
            )
        ),
        ModeConfig(
            id = "social_detox",
            templateKey = "social_detox",
            name = "Social Media Detox",
            iconKey = "detox",
            colorHex = "#5A426E",
            category = ModeCategory.DETOX,
            durationMin = 120,
            apps = DEFAULT_SOCIAL_PACKAGES,
            appLaunchLimits = mapOf("com.instagram.android" to 5),
            blockReels = true
        ),
        ModeConfig(
            id = "reels_free",
            templateKey = "reels_free",
            name = "Reels-Free Mode",
            iconKey = "no_reels",
            colorHex = "#7A3F5B",
            category = ModeCategory.DETOX,
            durationMin = 60,
            blockReels = true
        ),
        ModeConfig(
            id = "shorts_free",
            templateKey = "shorts_free",
            name = "Shorts-Free Mode",
            iconKey = "no_shorts",
            colorHex = "#8D4337",
            category = ModeCategory.DETOX,
            durationMin = 60,
            blockShorts = true
        ),
        ModeConfig(
            id = "browser_study",
            templateKey = "browser_study",
            name = "Browser Study Mode",
            iconKey = "web_study",
            colorHex = "#1E5E68",
            category = ModeCategory.STUDY,
            durationMin = 60,
            browserAllowlistMode = true,
            domains = DEFAULT_STUDY_SAFE_DOMAINS,
            blockUnsafeDomains = true
        ),
        ModeConfig(
            id = "custom",
            templateKey = "custom",
            name = "Custom Mode",
            iconKey = "tune",
            colorHex = "#486352",
            category = ModeCategory.CUSTOM,
            durationMin = 30
        ),
        ModeConfig(
            id = "safe_browsing",
            templateKey = "safe_browsing",
            name = "Safe Browsing Mode",
            iconKey = "shield_web",
            colorHex = "#245C4B",
            category = ModeCategory.SAFETY,
            durationMin = 120,
            blockUnsafeDomains = true
        ),
        ModeConfig(
            id = "gaming_detox",
            templateKey = "gaming_detox",
            name = "Gaming Detox",
            iconKey = "games",
            colorHex = "#69452D",
            category = ModeCategory.DETOX,
            durationMin = 120,
            apps = DEFAULT_GAMING_PACKAGES,
            appLimitsMin = DEFAULT_GAMING_PACKAGES.associateWith { 30 }
        ),
        ModeConfig(
            id = "morning_routine",
            templateKey = "morning_routine",
            name = "Morning Routine",
            iconKey = "sunny",
            colorHex = "#9B6D26",
            category = ModeCategory.WELLBEING,
            durationMin = 45,
            apps = DEFAULT_SOCIAL_PACKAGES + DEFAULT_VIDEO_PACKAGES,
            scheduleStartMin = 6 * 60 + 30,
            scheduleEndMin = 7 * 60 + 30,
            scheduleDays = DayOfWeek.entries.toSet()
        ),
        ModeConfig(
            id = "family_time",
            templateKey = "family_time",
            name = "Family Time",
            iconKey = "family",
            colorHex = "#2E6A52",
            category = ModeCategory.FAMILY,
            durationMin = 60,
            apps = DEFAULT_SOCIAL_PACKAGES + DEFAULT_GAMING_PACKAGES + DEFAULT_VIDEO_PACKAGES,
            dndSuggested = true
        ),
        ModeConfig(
            id = "reading",
            templateKey = "reading",
            name = "Reading Mode",
            iconKey = "menu_book",
            colorHex = "#4C5E39",
            category = ModeCategory.STUDY,
            durationMin = 45,
            allowlistMode = true,
            apps = DEFAULT_READING_STUDY_PACKAGES,
            dndSuggested = true
        ),
        ModeConfig(
            id = "digital_minimalist",
            templateKey = "digital_minimalist",
            name = "Digital Minimalist Mode",
            iconKey = "minimal",
            colorHex = "#3E4D45",
            category = ModeCategory.DETOX,
            durationMin = 180,
            allowlistMode = false,
            apps = DEFAULT_GAMING_PACKAGES + DEFAULT_VIDEO_PACKAGES,
            blockShorts = true,
            blockReels = true,
            mindfulPauseApps = DEFAULT_SOCIAL_PACKAGES
        ),
        ModeConfig(
            id = "weekend",
            templateKey = "weekend",
            name = "Weekend Mode",
            iconKey = "weekend",
            colorHex = "#3C6255",
            category = ModeCategory.WELLBEING,
            durationMin = 120,
            apps = DEFAULT_WORK_COMMUNICATION_PACKAGES,
            scheduleStartMin = 9 * 60,
            scheduleEndMin = 18 * 60,
            scheduleDays = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        ),
        ModeConfig(
            id = "meeting",
            templateKey = "meeting",
            name = "Meeting Mode",
            iconKey = "groups",
            colorHex = "#2B4A62",
            category = ModeCategory.PRODUCTIVITY,
            durationMin = 30,
            apps = DEFAULT_SOCIAL_PACKAGES + DEFAULT_GAMING_PACKAGES,
            dndSuggested = true
        ),
        ModeConfig(
            id = "meditation",
            templateKey = "meditation",
            name = "Meditation Mode",
            iconKey = "spa",
            colorHex = "#245448",
            category = ModeCategory.WELLBEING,
            durationMin = 15,
            apps = DEFAULT_SOCIAL_PACKAGES + DEFAULT_VIDEO_PACKAGES + DEFAULT_GAMING_PACKAGES,
            dndSuggested = true
        ),
        ModeConfig(
            id = "mindful",
            templateKey = "mindful",
            name = "Mindful Mode",
            iconKey = "air",
            colorHex = "#366B5A",
            category = ModeCategory.WELLBEING,
            durationMin = 60,
            mindfulPauseApps = DEFAULT_SOCIAL_PACKAGES + setOf("com.google.android.youtube")
        ),
        ModeConfig(
            id = "screen_reduction",
            templateKey = "screen_reduction",
            name = "Screen-Time Reduction",
            iconKey = "trending_down",
            colorHex = "#5A5A2F",
            category = ModeCategory.DETOX,
            durationMin = 120,
            appLimitsMin = (DEFAULT_SOCIAL_PACKAGES + DEFAULT_VIDEO_PACKAGES).associateWith { 30 },
            appLaunchLimits = DEFAULT_SOCIAL_PACKAGES.associateWith { 8 }
        ),
        ModeConfig(
            id = "group_study",
            templateKey = "group_study",
            name = "Group Study Mode (Future)",
            iconKey = "diversity",
            colorHex = "#485E6B",
            category = ModeCategory.STUDY,
            durationMin = 50,
            futureScoped = true,
            enabled = false
        )
    )

    private val canonicalOrderById: Map<String, Int> by lazy {
        defaultModes().withIndex().associate { (idx, m) -> m.id to idx }
    }

    fun defaultOrderFor(modeId: String): Int =
        canonicalOrderById[modeId] ?: Int.MAX_VALUE
}

object ModePolicyEngine {
    fun evaluate(ctx: PolicyContext): PolicyDecision {
        val pkg = ctx.pkg
        // 1. OS safety packages & FocusUp itself are never blocked
        if (!safePackage(pkg, ctx.ownPkg, ctx.protectedPackages)) {
            return PolicyDecision(BlockAction.ALLOW, "safe_package")
        }

        // 2. Kids Mode + Parent Bedtime/School-Time (Highest Priority; cannot be overridden by adult Focus or expired rewards)
        val kids = ctx.kidsPolicy
        val parentScheduleActive =
            (kids.schoolSchedule?.active(ctx.nowLocal) == true) ||
                (kids.bedtimeSchedule?.active(ctx.nowLocal) == true)

        if (kids.kidsModeActive || parentScheduleActive) {
            if (pkg == YOUTUBE_PKG || isYouTubeWebHost(ctx.detectedBrowserHost)) {
                return PolicyDecision(
                    action = BlockAction.KIDS_YOUTUBE_REDIRECT,
                    reasonCode = "kids_youtube_redirect",
                    modeName = "Kids Mode",
                    strict = true,
                    enforceWithoutEmergency = true
                )
            }

            val modeLabel = if (kids.bedtimeSchedule?.active(ctx.nowLocal) == true) {
                "Kids Bedtime"
            } else if (kids.schoolSchedule?.active(ctx.nowLocal) == true) {
                "School Schedule"
            } else {
                "Kids Mode"
            }

            // Preserve caregiver-granted temporary access for ordinary apps. The YouTube
            // redirect and official Kids setup/cap requirements are never overridden here.
            val parentExceptionUntil = ctx.kidsExceptionUntilElapsedByPkg[pkg] ?: 0L
            if (pkg != YOUTUBE_KIDS_PKG && ctx.nowElapsedMs < parentExceptionUntil) {
                return PolicyDecision(BlockAction.ALLOW, "kids_parent_exception", modeLabel)
            }

            // Kids per-app limit applies even to approved apps
            val kidsCapMin = kids.appLimitsMin[pkg] ?: 0
            if (kidsCapMin > 0 && (ctx.todayUsageMsByPkg[pkg] ?: 0L) >= kidsCapMin * MINUTE_MS) {
                return PolicyDecision(
                    action = BlockAction.BLOCK_FULL,
                    reasonCode = "kids_app_limit",
                    modeName = modeLabel,
                    strict = true,
                    enforceWithoutEmergency = true
                )
            }

            if (pkg == YOUTUBE_KIDS_PKG) {
                return if (kids.allowYouTubeKids && kids.youtubeKidsGuidedDone)
                    PolicyDecision(BlockAction.ALLOW, "kids_youtube_kids_allowed", modeLabel)
                else PolicyDecision(BlockAction.BLOCK_FULL, "kids_youtube_setup_required", modeLabel, strict = true, enforceWithoutEmergency = true)
            }
            val isBrowser = isSupportedBrowser(pkg) || isLikelyBrowserPackage(pkg)
            if (isBrowser) {
                if (kids.restrictBrowser || pkg !in kids.approvedApps) {
                    return PolicyDecision(
                        action = BlockAction.BLOCK_FULL,
                        reasonCode = "kids_browser_restricted",
                        modeName = modeLabel,
                        strict = true,
                        enforceWithoutEmergency = true
                    )
                }
                if (kids.safeBrowsing && !isSupportedBrowser(pkg)) {
                    return PolicyDecision(
                        action = BlockAction.BLOCK_BROWSER_UNSUPPORTED,
                        reasonCode = "unsupported_browser",
                        modeName = modeLabel,
                        strict = true,
                        enforceWithoutEmergency = true
                    )
                }
                if (kids.safeBrowsing &&
                    (ctx.detectedBrowserHost != null || ctx.browserObservation != null || ctx.detectedBrowserTitle.isNotBlank())
                ) {
                    val webEval = evaluateBrowserObservation(
                        pkg = pkg,
                        observation = ctx.browserObservation,
                        fallbackHost = ctx.detectedBrowserHost,
                        pageTitle = ctx.detectedBrowserTitle,
                        allowlistMode = false,
                        customDomains = emptySet(),
                        enabledCategories = setOf(DomainCategory.ADULT_UNSAFE),
                        kidsRestricted = true,
                        detectedViewIds = ctx.detectedViewIds
                    )
                    if (webEval.action != null) {
                        return PolicyDecision(
                            action = webEval.action,
                            reasonCode = webEval.reasonCode,
                            modeName = modeLabel,
                            strict = true,
                            enforceWithoutEmergency = true
                        )
                    }
                }
            } else if (pkg !in kids.approvedApps) {
                return PolicyDecision(
                    action = BlockAction.BLOCK_FULL,
                    reasonCode = if (parentScheduleActive && !kids.kidsModeActive) "kids_schedule_block" else "kids_unapproved_app",
                    modeName = modeLabel,
                    strict = true,
                    enforceWithoutEmergency = true
                )
            }
        }

        // 3. Independent user-configured timed/manual app blocks (cannot be skipped by stale adult emergency pass)
        ctx.timedAppBlock?.decision(
            pkg = pkg,
            own = ctx.ownPkg,
            protected = ctx.protectedPackages,
            nowWall = ctx.nowWallMs,
            nowElapsed = ctx.nowElapsedMs,
            boot = ctx.currentBoot
        )?.let { return it }

        // 4. Merge active Focus/Mode + Concurrent Scheduled Modes via Conflict Resolution (strictest wins)
        val runningMode = ctx.activeMode?.takeIf { !it.futureScoped && it.enabled }?.let { mode ->
            val clock = ctx.activeClock
            if (clock == null || clock.stopwatchMode || clock.remaining(ctx.nowWallMs, ctx.nowElapsedMs, ctx.currentBoot) > 0L) {
                mode
            } else null
        }

        val activeModes = buildList<ModeConfig> {
            if (runningMode != null) add(runningMode)
            for (m in ctx.activeScheduleModes) {
                if (!m.futureScoped && m.enabled && none { it.id == m.id }) add(m)
            }
        }

        val activeRemainingMs = runningMode?.let {
            ctx.activeClock?.remaining(ctx.nowWallMs, ctx.nowElapsedMs, ctx.currentBoot)
        }

        val effectiveEnforcement = activeModes.isNotEmpty() || ctx.legacySessionActive || ctx.legacyScheduleActive
        val strict = ctx.activeStrict || activeModes.any { it.strictMode }
        val modeDisablesEmergency = strict || activeModes.any { !it.allowEmergency }

        // 5. Adult emergency bypass applies BEFORE non-strict adult blocks/limits, ONLY when
        // non-strict, allowEmergency=true across all active modes, non-Kids, non-Schedule, and non-YouTube-Study.
        if (!modeDisablesEmergency &&
            !kids.kidsModeActive &&
            !parentScheduleActive &&
            !(pkg == YOUTUBE_PKG && activeModes.any { it.youtubeStudyOnly }) &&
            ctx.nowElapsedMs < ctx.emergencyBypassUntilElapsed
        ) {
            return PolicyDecision(BlockAction.ALLOW, "emergency_bypass")
        }

        // Check app daily limits & daily launch limits across legacy rule + all active modes
        val candidateMinuteLimits = buildList {
            if (ctx.legacyAppLimitMin > 0) add(ctx.legacyAppLimitMin to null)
            for (m in activeModes) {
                val cap = m.appLimitsMin[pkg] ?: 0
                if (cap > 0) add(cap to m.name)
            }
        }
        val strictMinLimit = candidateMinuteLimits.minByOrNull { it.first }
        if (strictMinLimit != null && (ctx.todayUsageMsByPkg[pkg] ?: 0L) >= strictMinLimit.first * MINUTE_MS) {
            return PolicyDecision(
                action = BlockAction.BLOCK_FULL,
                reasonCode = "daily_limit_reached",
                modeName = strictMinLimit.second,
                remainingMs = activeRemainingMs,
                strict = strict,
                enforceWithoutEmergency = modeDisablesEmergency
            )
        }

        val strictLaunchLimit = activeModes
            .mapNotNull { m -> m.appLaunchLimits[pkg]?.takeIf { it > 0 }?.let { it to m.name } }
            .minByOrNull { it.first }
        if (strictLaunchLimit != null && (ctx.todayLaunchesByPkg[pkg] ?: 0) > strictLaunchLimit.first) {
            return PolicyDecision(
                action = BlockAction.BLOCK_FULL,
                reasonCode = "launch_limit_reached",
                modeName = strictLaunchLimit.second,
                remainingMs = activeRemainingMs,
                strict = strict,
                enforceWithoutEmergency = modeDisablesEmergency
            )
        }

        // App-level block evaluation across active modes + legacy settings
        for (mode in activeModes) {
            if (!mode.validateAllowlist(ctx.installedUserPackages).safeToActivate) continue
            val blockedByMode = if (mode.allowlistMode) pkg !in mode.apps else pkg in mode.apps
            if (blockedByMode) {
                return PolicyDecision(
                    action = BlockAction.BLOCK_FULL,
                    reasonCode = "mode_app_blocked",
                    modeName = mode.name,
                    remainingMs = activeRemainingMs,
                    strict = strict,
                    enforceWithoutEmergency = !mode.allowEmergency || modeDisablesEmergency
                )
            }
        }
        if ((ctx.legacySessionActive || ctx.legacyScheduleActive) &&
            !(ctx.legacyAllowlistMode && ctx.legacyBlockedApps.isEmpty()) &&
            blockReason(
                pkg = pkg,
                own = ctx.ownPkg,
                protected = ctx.protectedPackages,
                selected = ctx.legacyBlockedApps,
                active = true,
                limitReached = false,
                allowlistMode = ctx.legacyAllowlistMode
            ) != null
        ) {
            return PolicyDecision(
                action = BlockAction.BLOCK_FULL,
                reasonCode = if (ctx.legacySessionActive) "focus_boundary" else "schedule_boundary",
                modeName = runningMode?.name,
                remainingMs = activeRemainingMs,
                strict = strict,
                enforceWithoutEmergency = modeDisablesEmergency
            )
        }

        // 6. Content-level filters (YouTube Study / Shorts / Reels / Safe Browsing / Browser Study)
        val shortsRequested = ctx.legacyShortsEnabled ||
            activeModes.any { it.blockShorts || it.youtubeStudyOnly }
        val reelsRequested = ctx.legacyShortsEnabled ||
            activeModes.any { it.blockReels }
        val youtubeStudyMode = activeModes.firstOrNull { it.youtubeStudyOnly }

        if (pkg == YOUTUBE_PKG) {
            if (shortsRequested && shortVideo(pkg, ctx.detectedViewIds)) {
                return PolicyDecision(
                    action = BlockAction.BLOCK_SHORTS,
                    reasonCode = "shorts_blocked",
                    modeName = activeModes.firstOrNull { it.blockShorts || it.youtubeStudyOnly }?.name,
                    remainingMs = activeRemainingMs,
                    strict = strict,
                    enforceWithoutEmergency = strict || youtubeStudyMode != null
                )
            }
            if (youtubeStudyMode != null) {
                val ytRestricted = YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(
                    ids = ctx.detectedViewIds,
                    rawScreenText = ctx.detectedYouTubeText,
                    channelMetaText = ctx.detectedYouTubeChannelText,
                    titleMetaText = ctx.detectedYouTubeTitleText,
                    approvedItems = ctx.approvedYouTubeItems,
                    blockHomeAndRecs = strict || ctx.blockYouTubeHomeRecommendations || youtubeStudyMode.youtubeStudyOnly,
                    blockComments = strict || ctx.blockYouTubeComments
                )
                if (ytRestricted != null) {
                    return PolicyDecision(
                        action = BlockAction.BLOCK_YOUTUBE_NON_STUDY,
                        reasonCode = ytRestricted,
                        modeName = youtubeStudyMode.name,
                        remainingMs = activeRemainingMs,
                        strict = strict,
                        enforceWithoutEmergency = true
                    )
                }
            }
        } else if (pkg == "com.instagram.android" || pkg == "com.facebook.katana") {
            if (reelsRequested && shortVideo(pkg, ctx.detectedViewIds)) {
                return PolicyDecision(
                    action = BlockAction.BLOCK_REELS,
                    reasonCode = "reels_blocked",
                    modeName = activeModes.firstOrNull { it.blockReels }?.name,
                    remainingMs = activeRemainingMs,
                    strict = strict
                )
            }
        } else if (isSupportedBrowser(pkg) || isLikelyBrowserPackage(pkg)) {
            val shortKind = ctx.browserObservation?.shortVideoUrlKind ?: ShortVideoUrlKind.NONE
            if (shortsRequested && shortKind == ShortVideoUrlKind.YOUTUBE_SHORTS) {
                return PolicyDecision(
                    action = BlockAction.BLOCK_SHORTS,
                    reasonCode = "shorts_blocked",
                    modeName = activeModes.firstOrNull { it.blockShorts || it.youtubeStudyOnly }?.name,
                    remainingMs = activeRemainingMs,
                    strict = strict,
                    enforceWithoutEmergency = strict || youtubeStudyMode != null
                )
            }
            if (reelsRequested && shortKind == ShortVideoUrlKind.META_REELS) {
                return PolicyDecision(
                    action = BlockAction.BLOCK_REELS,
                    reasonCode = "reels_blocked",
                    modeName = activeModes.firstOrNull { it.blockReels }?.name,
                    remainingMs = activeRemainingMs,
                    strict = strict
                )
            }
        }

        // Browser Study + Safe Browsing
        val safeBrowsingMode = activeModes.firstOrNull { it.blockUnsafeDomains }
        val allowModes = activeModes.filter { it.browserAllowlistMode }
        val primaryAllowMode = allowModes.firstOrNull()
        val legacyDomainsActive = ctx.legacyDomains.isNotEmpty()
        val hasDomainPolicy = safeBrowsingMode != null ||
            allowModes.isNotEmpty() ||
            activeModes.any { it.domains.isNotEmpty() } ||
            legacyDomainsActive ||
            ctx.enabledBrowserCategories.isNotEmpty()

        if (hasDomainPolicy && (isSupportedBrowser(pkg) || isLikelyBrowserPackage(pkg))) {
            if (!isSupportedBrowser(pkg) && (primaryAllowMode != null || safeBrowsingMode != null)) {
                return PolicyDecision(
                    action = BlockAction.BLOCK_BROWSER_UNSUPPORTED,
                    reasonCode = "unsupported_browser",
                    modeName = (primaryAllowMode ?: safeBrowsingMode)?.name,
                    remainingMs = activeRemainingMs,
                    strict = strict
                )
            }
            val mergedBlockDomains = buildSet {
                if (legacyDomainsActive) addAll(ctx.legacyDomains)
                activeModes.filter { !it.browserAllowlistMode }.forEach { addAll(it.domains) }
            }
            val categories = ctx.enabledBrowserCategories +
                if (safeBrowsingMode != null) setOf(DomainCategory.ADULT_UNSAFE) else emptySet()

            // Enforce blocklists, categories, and Safe Browsing even when an allowlist mode is also active.
            if (mergedBlockDomains.isNotEmpty() || categories.isNotEmpty()) {
                val blockEval = evaluateBrowserObservation(
                    pkg = pkg,
                    observation = ctx.browserObservation,
                    fallbackHost = ctx.detectedBrowserHost,
                    pageTitle = ctx.detectedBrowserTitle,
                    allowlistMode = false,
                    customDomains = mergedBlockDomains,
                    enabledCategories = categories,
                    kidsRestricted = false,
                    detectedViewIds = ctx.detectedViewIds
                )
                if (blockEval.action != null) {
                    return PolicyDecision(
                        action = blockEval.action,
                        reasonCode = blockEval.reasonCode,
                        modeName = (safeBrowsingMode ?: activeModes.firstOrNull())?.name,
                        remainingMs = activeRemainingMs,
                        strict = strict
                    )
                }
            }

            // Intersect all active browser allowlist modes (every allowlist mode must permit the host/page).
            for (allowMode in allowModes) {
                val allowEval = evaluateBrowserObservation(
                    pkg = pkg,
                    observation = ctx.browserObservation,
                    fallbackHost = ctx.detectedBrowserHost,
                    pageTitle = ctx.detectedBrowserTitle,
                    allowlistMode = true,
                    customDomains = allowMode.domains,
                    enabledCategories = categories,
                    kidsRestricted = false,
                    detectedViewIds = ctx.detectedViewIds
                )
                if (allowEval.action != null) {
                    return PolicyDecision(
                        action = allowEval.action,
                        reasonCode = allowEval.reasonCode,
                        modeName = allowMode.name,
                        remainingMs = activeRemainingMs,
                        strict = strict
                    )
                }
            }
        }

        // 7. Mindful breathing pause (only when no hard block fired)
        val pauseSet = ctx.legacyPauseApps + activeModes.flatMap { it.mindfulPauseApps }
        val hardBlockedInMode = effectiveEnforcement && activeModes.any { mode ->
            mode.validateAllowlist(ctx.installedUserPackages).safeToActivate &&
                if (mode.allowlistMode) pkg !in mode.apps else pkg in mode.apps
        }
        if (shouldTriggerMindfulPause(
                pkg = pkg,
                own = ctx.ownPkg,
                protected = ctx.protectedPackages,
                pausePackages = pauseSet,
                enforcementActive = hardBlockedInMode,
                limitReached = false,
                nowElapsedMs = ctx.nowElapsedMs,
                pausePassUntilMs = ctx.pausePassUntilElapsed
            )
        ) {
            return PolicyDecision(
                action = BlockAction.MINDFUL_PAUSE,
                reasonCode = "mindful_pause",
                modeName = activeModes.firstOrNull { pkg in it.mindfulPauseApps }?.name
            )
        }

        return PolicyDecision(BlockAction.ALLOW, "allowed", runningMode?.name, activeRemainingMs)
    }
}

data class TimetableInputSubject(
    val name: String,
    val unfinishedTasks: Int,
    val unfinishedChapters: Int,
    val nearestExamDate: LocalDate?,
    val unfinishedChapterMinutes: Int = 0
)

enum class TimetableReasonType {
    URGENT_EXAM,
    PENDING_CHAPTERS,
    PENDING_TASKS,
    DAILY_REVISION
}

data class TimetableBlock(
    val subject: String,
    val allocatedMinutes: Int,
    val reason: String,
    val reasonType: TimetableReasonType = TimetableReasonType.DAILY_REVISION,
    val reasonCount: Int = 0
)

/**
 * Deterministic local timetable generator weighting exam proximity, pending chapters,
 * chapter target minutes, and pending tasks cleanly without any cloud or paid AI dependency.
 */
fun generateStudyTimetable(
    subjects: List<TimetableInputSubject>,
    dailyGoalMinutes: Int,
    today: LocalDate
): List<TimetableBlock> {
    val cleanGoal = dailyGoalMinutes.coerceIn(15, 720)
    val candidates = subjects.filter { it.name.isNotBlank() }
    if (candidates.isEmpty()) return emptyList()

    val scored = candidates.map { s ->
        val examBoost = when (s.nearestExamDate?.let { ChronoUnit.DAYS.between(today, it) }) {
            null -> 0
            in Long.MIN_VALUE..0L -> 1
            in 1L..7L -> 6
            in 8L..21L -> 4
            else -> 2
        }
        val chapterEffort = (s.unfinishedChapterMinutes.coerceAtLeast(0) / 45).coerceIn(0, 4)
        val workWeight = (s.unfinishedChapters.coerceAtLeast(0) * 2 + s.unfinishedTasks.coerceAtLeast(0) + chapterEffort).coerceAtMost(10)
        val totalWeight = (1 + examBoost + workWeight).coerceAtLeast(1)
        Triple(s, totalWeight, examBoost)
    }.sortedWith(compareByDescending<Triple<TimetableInputSubject, Int, Int>> { it.second }.thenBy { it.first.name })

    val selected = scored.take(6)
    val minBlock = if (cleanGoal >= selected.size * 10) 10 else 5
    val maxFittingSubjects = (cleanGoal / minBlock).coerceAtLeast(1)
    val cappedSelected = selected.take(maxFittingSubjects)
    val weightSum = cappedSelected.sumOf { it.second }.coerceAtLeast(1)
    var remaining = cleanGoal
    return cappedSelected.mapIndexed { index, (subj, weight, examBoost) ->
        val rawMin = if (index == cappedSelected.lastIndex) {
            remaining
        } else {
            val slotsLeftAfter = cappedSelected.size - 1 - index
            val maxAlloc = (remaining - slotsLeftAfter * minBlock).coerceAtLeast(minBlock)
            ((cleanGoal * weight.toDouble()) / weightSum).toInt().coerceIn(minBlock, maxAlloc)
        }
        val rounded = if (index == cappedSelected.lastIndex) {
            remaining
        } else {
            val slotsLeftAfter = cappedSelected.size - 1 - index
            val maxAlloc = (remaining - slotsLeftAfter * minBlock).coerceAtLeast(minBlock)
            ((rawMin / 5) * 5).coerceIn(minBlock, maxAlloc)
        }
        remaining = (remaining - rounded).coerceAtLeast(0)
        val (reasonType, reasonCount, reason) = when {
            examBoost >= 6 -> Triple(TimetableReasonType.URGENT_EXAM, 0, "Urgent exam prep")
            subj.unfinishedChapters > 0 -> Triple(
                TimetableReasonType.PENDING_CHAPTERS,
                subj.unfinishedChapters,
                "${subj.unfinishedChapters} chapters pending"
            )
            subj.unfinishedTasks > 0 -> Triple(
                TimetableReasonType.PENDING_TASKS,
                subj.unfinishedTasks,
                "${subj.unfinishedTasks} tasks pending"
            )
            else -> Triple(TimetableReasonType.DAILY_REVISION, 0, "Daily revision block")
        }
        TimetableBlock(subj.name, rounded, reason, reasonType, reasonCount)
    }.filter { it.allocatedMinutes > 0 }
}
