package com.stillfocus.core

import java.time.DayOfWeek
import java.time.LocalDateTime

enum class StudyCategory(val key: String) {
    CLASS_6_10("class_6_10"),
    CLASS_11_12("class_11_12"),
    JEE("jee"),
    NEET("neet"),
    UPSC("upsc"),
    SSC("ssc"),
    BANKING("banking"),
    MATHEMATICS("mathematics"),
    PHYSICS("physics"),
    CHEMISTRY("chemistry"),
    BIOLOGY("biology"),
    COMPUTER_SCIENCE("computer_science"),
    CODING("coding"),
    ENGLISH("english"),
    LANGUAGES("languages"),
    GENERAL("general"),
    PROFESSIONAL("professional"),
    CUSTOM("custom")
}

/**
 * Parses either an enum constant name ("PHYSICS"), serialized key ("physics"), or human display
 * string ("Physics", "Computer Science") into a [StudyCategory].
 */
fun parseStudyCategoryToken(raw: String): StudyCategory? {
    val clean = raw.trim()
    if (clean.isEmpty()) return null
    val normalizedAlnum = clean.lowercase().filter { it.isLetterOrDigit() }
    return StudyCategory.entries.firstOrNull { cat ->
        cat.name.equals(clean, ignoreCase = true) ||
            cat.key.equals(clean, ignoreCase = true) ||
            (normalizedAlnum.isNotEmpty() && cat.key.filter { it.isLetterOrDigit() } == normalizedAlnum)
    }
}

data class StudyPreferences(
    val schoolLevel: String = "",
    val examTracks: Set<StudyCategory> = emptySet(),
    val subjects: Set<StudyCategory> = emptySet(),
    val preferredLanguage: String = "en",
    val learningGoal: String = "",
    val setupDone: Boolean = false
)

data class CuratedStudyChannel(
    val id: String,
    val title: String,
    val educatorOrOrg: String,
    val handleUrl: String,
    val parsedTarget: String,
    val ruleKind: YouTubeRuleKind,
    val categories: Set<StudyCategory>,
    val language: String = "en",
    val verifiedNote: String
)

data class StudyItemMeta(
    val ruleId: Long,
    val subjectTag: String = "General",
    val favorite: Boolean = false,
    val lastOpenedAtMs: Long = 0L,
    val note: String = ""
)

data class SessionTemplate(
    val id: String,
    val name: String,
    val modeId: String,
    val durationMin: Int,
    val kind: String = "focus",
    val subject: String = "General",
    val strict: Boolean = false,
    val intention: String = ""
)

data class ModeRecommendation(
    val modeId: String,
    val reasonKey: String,
    val recommendedMinutes: Int
)

data class KidsLearningActivity(
    val id: String,
    val titleKey: String,
    val suggestedMinutes: Int,
    val categoryKey: String
)

/**
 * Curated local-only official educational channel & course registry.
 * Contains only real, verifiable official public educational handles—never fabricated view counts,
 * thumbnails, or watch progress. Users can review and approve individual channels or import URLs.
 */
object StudyCatalog {
    val curatedChannels: List<CuratedStudyChannel> = listOf(
        CuratedStudyChannel(
            id = "khan_academy",
            title = "Khan Academy",
            educatorOrOrg = "Nonprofit K-12 & Exam Foundations",
            handleUrl = "https://www.youtube.com/@khanacademy",
            parsedTarget = "@khanacademy",
            ruleKind = YouTubeRuleKind.CHANNEL,
            categories = setOf(
                StudyCategory.CLASS_6_10,
                StudyCategory.CLASS_11_12,
                StudyCategory.MATHEMATICS,
                StudyCategory.PHYSICS,
                StudyCategory.CHEMISTRY,
                StudyCategory.BIOLOGY,
                StudyCategory.ENGLISH,
                StudyCategory.GENERAL
            ),
            language = "en",
            verifiedNote = "Official verified handle @khanacademy"
        ),
        CuratedStudyChannel(
            id = "ncert_official",
            title = "NCERT Official",
            educatorOrOrg = "National Council of Educational Research & Training",
            handleUrl = "https://www.youtube.com/@NCERTOFFICIAL",
            parsedTarget = "@NCERTOFFICIAL",
            ruleKind = YouTubeRuleKind.CHANNEL,
            categories = setOf(
                StudyCategory.CLASS_6_10,
                StudyCategory.CLASS_11_12,
                StudyCategory.JEE,
                StudyCategory.NEET,
                StudyCategory.UPSC,
                StudyCategory.MATHEMATICS,
                StudyCategory.PHYSICS,
                StudyCategory.CHEMISTRY,
                StudyCategory.BIOLOGY,
                StudyCategory.GENERAL,
                StudyCategory.LANGUAGES
            ),
            language = "en/hi",
            verifiedNote = "Official verified handle @NCERTOFFICIAL"
        ),
        CuratedStudyChannel(
            id = "nptel_iit",
            title = "NPTEL / IIT Open Courses",
            educatorOrOrg = "IIT & IISc Engineering, Science & GATE",
            handleUrl = "https://www.youtube.com/@iit",
            parsedTarget = "@iit",
            ruleKind = YouTubeRuleKind.CHANNEL,
            categories = setOf(
                StudyCategory.JEE,
                StudyCategory.PHYSICS,
                StudyCategory.MATHEMATICS,
                StudyCategory.CHEMISTRY,
                StudyCategory.COMPUTER_SCIENCE,
                StudyCategory.CODING,
                StudyCategory.PROFESSIONAL
            ),
            language = "en",
            verifiedNote = "Official verified handle @iit"
        ),
        CuratedStudyChannel(
            id = "three_blue_one_brown",
            title = "3Blue1Brown",
            educatorOrOrg = "Visual Mathematics, Linear Algebra & Calculus",
            handleUrl = "https://www.youtube.com/@3blue1brown",
            parsedTarget = "@3blue1brown",
            ruleKind = YouTubeRuleKind.CHANNEL,
            categories = setOf(
                StudyCategory.CLASS_11_12,
                StudyCategory.JEE,
                StudyCategory.MATHEMATICS,
                StudyCategory.COMPUTER_SCIENCE,
                StudyCategory.CODING
            ),
            language = "en",
            verifiedNote = "Official verified handle @3blue1brown"
        ),
        CuratedStudyChannel(
            id = "mit_ocw",
            title = "MIT OpenCourseWare",
            educatorOrOrg = "MIT Open Lecture Archive",
            handleUrl = "https://www.youtube.com/@mitocw",
            parsedTarget = "@mitocw",
            ruleKind = YouTubeRuleKind.CHANNEL,
            categories = setOf(
                StudyCategory.MATHEMATICS,
                StudyCategory.PHYSICS,
                StudyCategory.COMPUTER_SCIENCE,
                StudyCategory.CODING,
                StudyCategory.PROFESSIONAL
            ),
            language = "en",
            verifiedNote = "Official verified handle @mitocw"
        ),
        CuratedStudyChannel(
            id = "crash_course",
            title = "CrashCourse",
            educatorOrOrg = "Structured Concise Humanities, CS & Science Series",
            handleUrl = "https://www.youtube.com/@crashcourse",
            parsedTarget = "@crashcourse",
            ruleKind = YouTubeRuleKind.CHANNEL,
            categories = setOf(
                StudyCategory.CLASS_6_10,
                StudyCategory.CLASS_11_12,
                StudyCategory.BIOLOGY,
                StudyCategory.CHEMISTRY,
                StudyCategory.COMPUTER_SCIENCE,
                StudyCategory.ENGLISH,
                StudyCategory.UPSC,
                StudyCategory.SSC,
                StudyCategory.BANKING,
                StudyCategory.GENERAL
            ),
            language = "en",
            verifiedNote = "Official verified handle @crashcourse"
        )
    )

    val defaultTemplates: List<SessionTemplate> = listOf(
        SessionTemplate("tpl_morning_study", "Morning Study", "study", 50, "focus", "General", false, "Complete core concepts cleanly"),
        SessionTemplate("tpl_pomo_sprint", "Pomodoro Sprint", "pomodoro", 25, "focus", "General", false, "Focused 25-min work sprint"),
        SessionTemplate("tpl_exam_block", "Exam Mock Block", "exam", 90, "focus", "General", true, "Timed practice without distractions"),
        SessionTemplate("tpl_calm_read", "Calm Reading", "reading", 45, "focus", "English", false, "Deep uninterrupted reading")
    )

    val kidsActivities: List<KidsLearningActivity> = listOf(
        KidsLearningActivity("kids_breath", "calm_breathing", 3, "wellbeing"),
        KidsLearningActivity("kids_reading", "quiet_reading", 15, "reading"),
        KidsLearningActivity("kids_math", "math_practice", 15, "math"),
        KidsLearningActivity("kids_creative", "creative_sketch", 20, "creativity")
    )

    fun availableCategories(
        savedItems: List<YouTubeStudyItem>,
        customSubjects: Set<String>
    ): List<StudyCategory> {
        val covered = LinkedHashSet<StudyCategory>()
        curatedChannels.forEach { covered.addAll(it.categories) }
        if (savedItems.isNotEmpty()) {
            covered.add(StudyCategory.GENERAL)
        }
        if (customSubjects.any { !it.equals("General", ignoreCase = true) }) {
            covered.add(StudyCategory.CUSTOM)
        }
        return StudyCategory.entries.filter { it in covered }
    }

    fun filterCurated(
        category: StudyCategory?,
        query: String,
        preferredLanguage: String = "",
        preferredCategories: Set<StudyCategory> = emptySet()
    ): List<CuratedStudyChannel> {
        val q = query.trim().lowercase()
        val langNorm = preferredLanguage.trim().lowercase()
        return curatedChannels.filter { ch ->
            val catOk = category == null || category in ch.categories
            val qOk = q.isEmpty() ||
                ch.title.lowercase().contains(q) ||
                ch.educatorOrOrg.lowercase().contains(q) ||
                ch.parsedTarget.lowercase().contains(q) ||
                ch.categories.any { it.name.lowercase().contains(q) }
            catOk && qOk
        }.sortedByDescending { ch ->
            val prefMatch = if (preferredCategories.isNotEmpty() && ch.categories.any { it in preferredCategories }) 2 else 0
            val langMatch = if (langNorm.isNotEmpty() && langNorm in ch.language.lowercase()) 1 else 0
            prefMatch + langMatch
        }
    }
}

/**
 * Clean optional boundary for future official YouTube Data API v3 integration.
 * Remains strictly offline and keyless unless explicitly provisioned behind user/backend credentials.
 */
data class YouTubeCatalogSearchQuery(
    val query: String,
    val category: StudyCategory? = null,
    val preferredLanguage: String = "en",
    val safeSearchStrict: Boolean = true,
    val maxResults: Int = 10
)

data class YouTubeCatalogEntry(
    val id: String,
    val kind: YouTubeRuleKind,
    val title: String,
    val channelTitle: String,
    val canonicalUrl: String
)

sealed interface YouTubeCatalogResult {
    data class LocalResults(val channels: List<CuratedStudyChannel>) : YouTubeCatalogResult
    data class LiveApiResults(val items: List<YouTubeCatalogEntry>, val cached: Boolean) : YouTubeCatalogResult
    data object OfflineKeylessUnavailable : YouTubeCatalogResult
}

interface YouTubeDataApiProvider {
    val isLiveApiConfigured: Boolean
    fun searchLiveCatalogue(request: YouTubeCatalogSearchQuery): YouTubeCatalogResult
}

object OfflineKeylessYouTubeProvider : YouTubeDataApiProvider {
    override val isLiveApiConfigured: Boolean = false
    override fun searchLiveCatalogue(request: YouTubeCatalogSearchQuery): YouTubeCatalogResult =
        YouTubeCatalogResult.OfflineKeylessUnavailable
}

/**
 * Deterministic local mode recommendation engine using wall clock, day, and active study load.
 * Never invents AI scores or fabricated analytics.
 */
object ModeRecommendationEngine {
    fun recommend(
        nowLocal: LocalDateTime,
        hasUrgentExam: Boolean,
        pendingTasksCount: Int,
        approvedYouTubeCount: Int,
        studyPreferences: StudyPreferences = StudyPreferences()
    ): ModeRecommendation {
        val hour = nowLocal.hour
        val isWeekend = nowLocal.dayOfWeek == DayOfWeek.SATURDAY || nowLocal.dayOfWeek == DayOfWeek.SUNDAY
        val examFocusPreferred = studyPreferences.examTracks.any {
            it == StudyCategory.JEE || it == StudyCategory.NEET || it == StudyCategory.UPSC ||
                it == StudyCategory.SSC || it == StudyCategory.BANKING || it == StudyCategory.CLASS_11_12
        }
        return when {
            hour >= 22 || hour < 6 -> ModeRecommendation("sleep", "rec_reason_night", 480)
            hour in 6..7 -> ModeRecommendation("morning_routine", "rec_reason_morning", 45)
            hasUrgentExam -> ModeRecommendation("exam", "rec_reason_exam", 120)
            approvedYouTubeCount > 0 && pendingTasksCount > 0 -> ModeRecommendation("youtube_study", "rec_reason_yt_study", 45)
            isWeekend && hour in 9..17 -> ModeRecommendation("weekend", "rec_reason_weekend", 120)
            pendingTasksCount >= 3 || (examFocusPreferred && pendingTasksCount >= 1) -> ModeRecommendation("deep_focus", "rec_reason_tasks", 90)
            else -> ModeRecommendation("pomodoro", "rec_reason_steady", 25)
        }
    }
}
