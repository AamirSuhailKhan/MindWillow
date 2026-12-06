package com.stillfocus.app

import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.service.quicksettings.TileService
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import androidx.core.content.edit
import androidx.core.database.sqlite.transaction
import com.stillfocus.core.ActiveModeClock
import com.stillfocus.core.ActiveSessionDescriptor
import com.stillfocus.core.AppearanceMode
import com.stillfocus.core.CURRENT_MODE_PRESET_VERSION
import com.stillfocus.core.DomainCategory
import com.stillfocus.core.FocusClock
import com.stillfocus.core.KidsPolicyConfig
import com.stillfocus.core.LocalBackupCodec
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.ModeCatalog
import com.stillfocus.core.ModeCategory
import com.stillfocus.core.ModeConfig
import com.stillfocus.core.ModePresetState
import com.stillfocus.core.ModePresetUpdateCandidate
import com.stillfocus.core.PomodoroCompletionPolicy
import com.stillfocus.core.PresetSyncEngine
import com.stillfocus.core.STANDALONE_BREAK_ID
import com.stillfocus.core.STANDALONE_FOCUS_ID
import com.stillfocus.core.STANDALONE_STOPWATCH_ID
import com.stillfocus.core.Schedule
import com.stillfocus.core.SessionExitPolicy
import com.stillfocus.core.SessionTemplate
import com.stillfocus.core.SessionTransitionPolicy
import com.stillfocus.core.StrictExitProof
import com.stillfocus.core.StudyCatalog
import com.stillfocus.core.StudyCategory
import com.stillfocus.core.StudyItemMeta
import com.stillfocus.core.StudyPreferences
import com.stillfocus.core.TimedAppBlock
import com.stillfocus.core.TransitionAction
import com.stillfocus.core.TransitionRequest
import com.stillfocus.core.TransitionResult
import com.stillfocus.core.UserAgeContext
import com.stillfocus.core.YOUTUBE_KIDS_PKG
import com.stillfocus.core.YOUTUBE_PKG
import com.stillfocus.core.YouTubeRuleKind
import com.stillfocus.core.YouTubeStudyItem
import com.stillfocus.core.calculateStreak
import com.stillfocus.core.gardenSummary
import com.stillfocus.core.isStandaloneSessionId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

data class Session(
    val id: Long,
    val start: Long,
    val elapsed: Long,
    val duration: Long,
    val boot: Int,
    val subject: String,
    val strict: Boolean,
    val premium: Boolean,
    val kind: String,
    val finished: Long?,
    val actual: Long,
    val intention: String = ""
) {
    fun remainingAt(nowWall: Long, nowElapsed: Long, currentBoot: Int): Long =
        FocusClock(start, elapsed, duration, boot).remaining(nowWall, nowElapsed, currentBoot)

    fun remaining(context: Context): Long =
        remainingAt(System.currentTimeMillis(), SystemClock.elapsedRealtime(), bootCount(context))
}

data class ActiveModeState(
    val modeId: String,
    val clock: ActiveModeClock,
    val subject: String,
    val strict: Boolean = false,
    val intention: String = "",
    val sessionLabel: String = ""
)

data class Task(
    val id: Long,
    val title: String,
    val done: Boolean,
    val subject: String = "General",
    val priority: Int = 1,
    val sourceRuleId: Long = 0L
)

data class BlockEvent(
    val id: Long,
    val ts: Long,
    val pkg: String,
    val reasonCode: String,
    val modeName: String = ""
)

data class ChapterItem(
    val id: Long,
    val subject: String,
    val title: String,
    val completed: Boolean,
    val targetMinutes: Int = 45
)

data class Rule(
    val pkg: String,
    val limit: Int,
    val blocked: Boolean = true,
    val pause: Boolean = false
)

data class Plan(val id: Long, val start: Int, val end: Int, val days: Int)
data class ExamItem(val id: Long, val title: String, val subject: String, val examDate: String)

data class ParentConfig(
    val ageContext: UserAgeContext = UserAgeContext.UNKNOWN,
    val kidsModeActive: Boolean = false,
    val approvedApps: Set<String> = setOf(YOUTUBE_KIDS_PKG),
    val appLimitsMin: Map<String, Int> = emptyMap(),
    val schoolStartMin: Int = 8 * 60,
    val schoolEndMin: Int = 14 * 60,
    val schoolDaysMask: Int = 31,
    val schoolEnabled: Boolean = false,
    val bedtimeStartMin: Int = 21 * 60,
    val bedtimeEndMin: Int = 7 * 60,
    val bedtimeDaysMask: Int = 127,
    val bedtimeEnabled: Boolean = false,
    val restrictBrowser: Boolean = true,
    val safeBrowsing: Boolean = true,
    val allowYouTubeKids: Boolean = true,
    val youtubeKidsGuidedDone: Boolean = false,
    val biometricEnabled: Boolean = false
) {
    fun toKidsPolicyConfig(): KidsPolicyConfig = KidsPolicyConfig(
        kidsModeActive = kidsModeActive,
        approvedApps = approvedApps,
        appLimitsMin = appLimitsMin,
        schoolSchedule = if (schoolEnabled) Schedule(schoolStartMin, schoolEndMin, daysFromMask(schoolDaysMask)) else null,
        bedtimeSchedule = if (bedtimeEnabled) Schedule(bedtimeStartMin, bedtimeEndMin, daysFromMask(bedtimeDaysMask)) else null,
        restrictBrowser = restrictBrowser,
        safeBrowsing = safeBrowsing,
        allowYouTubeKids = allowYouTubeKids,
        allowEmergencyCalling = true,
        youtubeKidsGuidedDone = youtubeKidsGuidedDone
    )
}

data class PendingSpend(
    val requestId: String,
    val minutes: Int,
    val subject: String,
    val strict: Boolean,
    val kind: String,
    val state: String,
    val createdAt: Long,
    val updatedAt: Long,
    val errorMsg: String?
) {
    companion object {
        const val STATE_PENDING_DEBIT = "PENDING_DEBIT"
        const val STATE_DEBITED = "DEBITED"
        const val STATE_CONSUMED = "CONSUMED"
        const val STATE_CANCELLED = "CANCELLED"
    }
}

enum class BackupImportMode {
    MERGE,
    REPLACE
}

data class BackupPreview(
    val schema: Int,
    val exportedAt: Long,
    val subjectsCount: Int,
    val tasksCount: Int,
    val chaptersCount: Int,
    val examsCount: Int,
    val plansCount: Int,
    val customModesCount: Int,
    val rulesCount: Int,
    val youtubeRulesCount: Int,
    val historyCount: Int,
    val includesParentConfig: Boolean
)

data class StoreSnapshot(
    val active: Session? = null,
    val history: List<Session> = emptyList(),
    val rules: List<Rule> = emptyList(),
    val plans: List<Plan> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val subjects: List<String> = listOf("General"),
    val exams: List<ExamItem> = emptyList(),
    val unlockedAchievements: Set<String> = emptySet(),
    val modes: List<ModeConfig> = ModeCatalog.defaultModes(),
    val activeMode: ActiveModeState? = null,
    val parentConfig: ParentConfig = ParentConfig(),
    val youtubeItems: List<YouTubeStudyItem> = emptyList(),
    val enabledBrowserCategories: Set<DomainCategory> = emptySet(),
    val chapters: List<ChapterItem> = emptyList(),
    val parentExceptionsUntilElapsed: Map<String, Long> = emptyMap(),
    val parentPinSet: Boolean = false,
    val legacyShortsEnabled: Boolean = false,
    val legacyDomains: Set<String> = emptySet(),
    val legacyAllowlistMode: Boolean = false,
    val ytBlockHome: Boolean = true,
    val ytBlockComments: Boolean = true,
    val floatingTimerEnabled: Boolean = false,
    val autoDndEnabled: Boolean = false,
    val pomodoroEnabled: Boolean = false,
    val dailyGoalMin: Int = 120,
    val cachedSubscriptionUntilMs: Long = 0L,
    val vaultHealthy: Boolean = true,
    val activeSessionId: Long? = null,
    val lastNaturalFocusEventId: Long = 0L,
    val lastNaturalFocusSubject: String? = null,
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val presetUpdates: List<ModePresetUpdateCandidate> = emptyList(),
    val studyPreferences: StudyPreferences = StudyPreferences(),
    val studyItemMetas: Map<Long, StudyItemMeta> = emptyMap(),
    val sessionTemplates: List<SessionTemplate> = StudyCatalog.defaultTemplates,
    val blockEvents: List<BlockEvent> = emptyList(),
    val customOverlayMessage: String = "",
    val gentleBedtimeReminder: Boolean = false,
    val timedAppBlock: TimedAppBlock? = null,
    val focusBlockSelection: Set<String> = emptySet(),
    val easyViewEnabled: Boolean = false,
    val notifFilterEnabled: Boolean = false,
    val revision: Int = 0
) {
    fun effectiveRemainingMs(context: Context, nowWallMs: Long = System.currentTimeMillis(), nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
        val boot = bootCount(context)
        val am = activeMode
        if (am != null) {
            return if (am.clock.stopwatchMode) {
                am.clock.elapsed(nowWallMs, nowElapsedMs, boot)
            } else {
                am.clock.remaining(nowWallMs, nowElapsedMs, boot)
            }
        }
        return active?.remaining(context) ?: 0L
    }

    fun isSessionActive(): Boolean = activeMode != null || active != null
    fun isPaused(): Boolean = activeMode?.clock?.paused == true
    fun isStopwatch(): Boolean = activeMode?.clock?.stopwatchMode == true
    fun isStrictActive(): Boolean {
        val amStrict = activeMode?.strict == true
        val modeStrict = activeMode?.let { am ->
            if (isStandaloneSessionId(am.modeId)) false
            else modes.firstOrNull { it.id == am.modeId }?.strictMode
        } ?: false
        return amStrict || modeStrict || active?.strict == true
    }

    fun resolvedSessionId(): Long? = activeSessionId ?: active?.id ?: activeMode?.clock?.startWall

    fun canLaunchYouTubeLesson(nowLocal: LocalDateTime = LocalDateTime.now()): Boolean {
        val kids = parentConfig.toKidsPolicyConfig()
        if (kids.kidsModeActive || kids.schoolSchedule?.active(nowLocal) == true || kids.bedtimeSchedule?.active(nowLocal) == true) {
            return false
        }
        val activeObj = activeMode?.takeUnless { it.modeId == STANDALONE_BREAK_ID || isStandaloneSessionId(it.modeId) }
            ?.let { am -> modes.firstOrNull { it.id == am.modeId } }
        val schedModes = modes.filter { it.isScheduledActive(nowLocal) }
        val restrictingModes = listOfNotNull(activeObj) + schedModes
        if (restrictingModes.any { m ->
                !m.youtubeStudyOnly && ((m.allowlistMode && YOUTUBE_PKG !in m.apps) || (!m.allowlistMode && YOUTUBE_PKG in m.apps))
            }
        ) {
            return false
        }
        val ytRule = rules.firstOrNull { it.pkg == YOUTUBE_PKG }
        val legacyEnforced = (activeMode != null && activeMode.modeId != STANDALONE_BREAK_ID) ||
            active?.kind == "focus" ||
            Store.isScheduleActive(plans, nowLocal)
        if (legacyEnforced && restrictingModes.none { it.youtubeStudyOnly }) {
            if (legacyAllowlistMode && ytRule?.blocked != true) return false
            if (!legacyAllowlistMode && ytRule?.blocked == true) return false
        }
        return true
    }
}

fun daysFromMask(mask: Int): Set<DayOfWeek> =
    DayOfWeek.entries.filter { (mask and (1 shl (it.value - 1))) != 0 }.toSet()

fun maskFromDays(days: Set<DayOfWeek>): Int =
    days.fold(0) { acc, d -> acc or (1 shl (d.value - 1)) }

@Volatile
private var bootCountCache: Int = Int.MIN_VALUE

fun bootCount(c: Context): Int {
    val cached = bootCountCache
    if (cached != Int.MIN_VALUE) return cached
    val value = Settings.Global.getInt(c.contentResolver, Settings.Global.BOOT_COUNT, -1)
    if (value >= 0) bootCountCache = value
    return value
}

class Store private constructor(context: Context) : SQLiteOpenHelper(context.applicationContext, "stillfocus.db", null, 10) {
    private val appContext: Context = context.applicationContext
    val prefs: SharedPreferences = appContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    val vault: SecureVault by lazy { SecureVault(appContext, prefs) }
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _snapshot = MutableStateFlow(StoreSnapshot())
    val snapshot: StateFlow<StoreSnapshot> = _snapshot.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _todayUsage = MutableStateFlow<List<AppUsageInfo>>(emptyList())
    val todayUsage: StateFlow<List<AppUsageInfo>> = _todayUsage.asStateFlow()

    private val parentExceptionsByPkg = HashMap<String, Long>()
    private val consumedStrictProofNonces = LinkedHashSet<String>()
    private var naturalFocusCounter = 0L
    private var lastNaturalFocusEventId = 0L
    private var lastNaturalFocusSubject: String? = null
    private var reconcilingExpired = false
    @Volatile private var lastAppsRefreshElapsed = 0L
    @Volatile private var lastSnapshotElapsed = 0L
    @Volatile private var usageHistoryBackfilled = false

    init {
        setWriteAheadLoggingEnabled(true)
        prefs.getString("consumed_strict_nonces", null)
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.takeLast(16)
            ?.let { consumedStrictProofNonces.addAll(it) }
        lastSnapshotElapsed = SystemClock.elapsedRealtime()
        refreshSnapshotAsync(force = true)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE sessions(id INTEGER PRIMARY KEY AUTOINCREMENT,start INTEGER NOT NULL,elapsed INTEGER NOT NULL,duration INTEGER NOT NULL,boot INTEGER NOT NULL,subject TEXT NOT NULL,strict INTEGER NOT NULL,premium INTEGER NOT NULL,kind TEXT NOT NULL,finished INTEGER,actual INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE UNIQUE INDEX single_active ON sessions((1)) WHERE finished IS NULL")
        db.execSQL("CREATE TABLE rules(pkg TEXT PRIMARY KEY,lim INTEGER NOT NULL DEFAULT 0,blocked INTEGER NOT NULL DEFAULT 1,pause INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE plans(id INTEGER PRIMARY KEY AUTOINCREMENT,start INTEGER NOT NULL,end INTEGER NOT NULL,days INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE tasks(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,done INTEGER NOT NULL DEFAULT 0,subject TEXT NOT NULL DEFAULT 'General',priority INTEGER NOT NULL DEFAULT 1)")
        db.execSQL("CREATE TABLE subjects(name TEXT PRIMARY KEY)")
        db.execSQL("INSERT INTO subjects VALUES ('General')")
        createV2Tables(db)
        createV4Tables(db)
        createV8Tables(db)
        createV9Tables(db)
        createV10Indexes(db)
        seedModesIfEmpty(db)
        seedTemplatesIfEmpty(db)
        ensureParentConfigRow(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN subject TEXT NOT NULL DEFAULT 'General'")
            db.execSQL("ALTER TABLE tasks ADD COLUMN priority INTEGER NOT NULL DEFAULT 1")
            createV2Tables(db)
            val legacyExam = prefs.getString("exam", "").orEmpty().trim()
            if (legacyExam.isNotBlank()) {
                db.insert(
                    "exams",
                    null,
                    ContentValues().apply {
                        put("title", "Target Exam")
                        put("subject", "General")
                        put("exam_date", legacyExam)
                    }
                )
            }
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE rules ADD COLUMN blocked INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE rules ADD COLUMN pause INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 4) {
            createV4Tables(db)
            seedModesIfEmpty(db)
            ensureParentConfigRow(db)
            val legacyAdult = prefs.getBoolean("adult", false)
            if (legacyAdult) {
                db.update(
                    "parent_config",
                    ContentValues().apply { put("age_context", UserAgeContext.ADULT_18_PLUS.name) },
                    "id=1",
                    null
                )
            }
        }
        if (oldVersion < 5) {
            // Repair factory Digital Minimalist & Kids rows from DB v4 without disturbing user custom modes
            ModeCatalog.defaultModes().firstOrNull { it.id == "digital_minimalist" }?.let { fixedMinimalist ->
                db.rawQuery("SELECT allowlist, apps_csv FROM modes WHERE id='digital_minimalist'", null).use { c ->
                    if (c.moveToFirst() && c.getInt(0) == 1 && c.getString(1).isNullOrBlank()) {
                        db.insertWithOnConflict(
                            "modes",
                            null,
                            modeToValues(fixedMinimalist, includeDisplayOrder = false),
                            SQLiteDatabase.CONFLICT_REPLACE
                        )
                    }
                }
            }
            ModeCatalog.defaultModes().firstOrNull { it.id == "kids" }?.let { fixedKids ->
                db.rawQuery("SELECT apps_csv FROM modes WHERE id='kids'", null).use { c ->
                    if (c.moveToFirst() && c.getString(0).isNullOrBlank()) {
                        db.update(
                            "modes",
                            ContentValues().apply { put("apps_csv", setToCsv(fixedKids.apps)) },
                            "id='kids'",
                            null
                        )
                    }
                }
            }
        }
        if (oldVersion < 6) {
            if (!hasColumn(db, "active_mode", "strict")) {
                db.execSQL("ALTER TABLE active_mode ADD COLUMN strict INTEGER NOT NULL DEFAULT 0")
            }
        }
        if (oldVersion < 7) {
            createPresetStateTable(db)
            val defaultsById = ModeCatalog.defaultModes().associateBy { it.id }
            val migratedRows = readModesFromDb(db)
            for (existing in migratedRows) {
                if (existing.id.startsWith("custom_") || existing.futureScoped) continue
                val def = defaultsById[existing.id] ?: continue
                val state = PresetSyncEngine.deriveStateForLegacyMigration(existing, def)
                db.insertWithOnConflict("mode_preset_state", null, presetStateToValues(state), SQLiteDatabase.CONFLICT_IGNORE)
            }
        }
        if (oldVersion < 8) {
            createV8Tables(db)
            seedTemplatesIfEmpty(db)
        }
        if (oldVersion < 9) {
            createV9Tables(db)
        }
        if (oldVersion < 10) {
            createV10Indexes(db)
        }
    }

    private fun hasColumn(db: SQLiteDatabase, table: String, column: String): Boolean =
        db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (nameIdx >= 0 && c.getString(nameIdx) == column) return@use true
            }
            false
        }

    private fun createV2Tables(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS exams(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,subject TEXT NOT NULL,exam_date TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS pending_spends(request_id TEXT PRIMARY KEY,minutes INTEGER NOT NULL,subject TEXT NOT NULL,strict INTEGER NOT NULL,kind TEXT NOT NULL,state TEXT NOT NULL,created_at INTEGER NOT NULL,updated_at INTEGER NOT NULL,error_msg TEXT)")
        db.execSQL("CREATE TABLE IF NOT EXISTS usage_daily(day TEXT NOT NULL,pkg TEXT NOT NULL,ms INTEGER NOT NULL,PRIMARY KEY(day,pkg))")
        db.execSQL("CREATE TABLE IF NOT EXISTS unlocked_achievements(id TEXT PRIMARY KEY,unlocked_at INTEGER NOT NULL)")
    }

    private fun createV4Tables(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS modes(" +
                "id TEXT PRIMARY KEY,template_key TEXT NOT NULL,name TEXT NOT NULL,icon_key TEXT NOT NULL,color_hex TEXT NOT NULL," +
                "category TEXT NOT NULL,duration_min INTEGER NOT NULL,allowlist INTEGER NOT NULL,apps_csv TEXT NOT NULL," +
                "limits_json TEXT NOT NULL,launches_json TEXT NOT NULL,block_shorts INTEGER NOT NULL,block_reels INTEGER NOT NULL," +
                "block_unsafe INTEGER NOT NULL,yt_study INTEGER NOT NULL,browser_allow INTEGER NOT NULL,domains_csv TEXT NOT NULL," +
                "strict INTEGER NOT NULL,allow_emergency INTEGER NOT NULL,allow_pause_resume INTEGER NOT NULL,pause_apps_csv TEXT NOT NULL," +
                "dnd INTEGER NOT NULL,sched_start INTEGER NOT NULL,sched_end INTEGER NOT NULL,sched_days INTEGER NOT NULL," +
                "sched_enabled INTEGER NOT NULL,favorite INTEGER NOT NULL,enabled INTEGER NOT NULL,future_scoped INTEGER NOT NULL," +
                "kids_pin_exit INTEGER NOT NULL,display_order INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS active_mode(" +
                "id INTEGER PRIMARY KEY CHECK(id=1),mode_id TEXT NOT NULL,start_wall INTEGER NOT NULL,start_elapsed INTEGER NOT NULL," +
                "duration_ms INTEGER NOT NULL,boot_count INTEGER NOT NULL,paused INTEGER NOT NULL DEFAULT 0," +
                "paused_at_elapsed INTEGER NOT NULL DEFAULT 0,accumulated_pause_ms INTEGER NOT NULL DEFAULT 0," +
                "stopwatch INTEGER NOT NULL DEFAULT 0,subject TEXT NOT NULL DEFAULT 'General',strict INTEGER NOT NULL DEFAULT 0," +
                "session_label TEXT NOT NULL DEFAULT '')"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS parent_config(" +
                "id INTEGER PRIMARY KEY CHECK(id=1),age_context TEXT NOT NULL DEFAULT 'UNKNOWN',kids_active INTEGER NOT NULL DEFAULT 0," +
                "approved_apps_csv TEXT NOT NULL DEFAULT 'com.google.android.apps.youtube.kids',limits_json TEXT NOT NULL DEFAULT '{}'," +
                "school_start INTEGER NOT NULL DEFAULT 480,school_end INTEGER NOT NULL DEFAULT 840,school_days INTEGER NOT NULL DEFAULT 31," +
                "school_enabled INTEGER NOT NULL DEFAULT 0,bedtime_start INTEGER NOT NULL DEFAULT 1260,bedtime_end INTEGER NOT NULL DEFAULT 420," +
                "bedtime_days INTEGER NOT NULL DEFAULT 127,bedtime_enabled INTEGER NOT NULL DEFAULT 0,restrict_browser INTEGER NOT NULL DEFAULT 1," +
                "safe_browsing INTEGER NOT NULL DEFAULT 1,allow_yt_kids INTEGER NOT NULL DEFAULT 1,yt_kids_guided INTEGER NOT NULL DEFAULT 0," +
                "biometric_enabled INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL("CREATE TABLE IF NOT EXISTS youtube_study_rules(id INTEGER PRIMARY KEY AUTOINCREMENT,kind TEXT NOT NULL,value TEXT NOT NULL,label TEXT NOT NULL,created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS chapters(id INTEGER PRIMARY KEY AUTOINCREMENT,subject TEXT NOT NULL,title TEXT NOT NULL,completed INTEGER NOT NULL DEFAULT 0,target_minutes INTEGER NOT NULL DEFAULT 45)")
        db.execSQL("CREATE TABLE IF NOT EXISTS browser_categories(category TEXT PRIMARY KEY,enabled INTEGER NOT NULL DEFAULT 0)")
        createPresetStateTable(db)
    }

    private fun createPresetStateTable(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS mode_preset_state(" +
                "mode_id TEXT PRIMARY KEY," +
                "applied_version INTEGER NOT NULL DEFAULT 1," +
                "customized INTEGER NOT NULL DEFAULT 0," +
                "dismissed_version INTEGER NOT NULL DEFAULT 0," +
                "excluded_apps_csv TEXT NOT NULL DEFAULT '')"
        )
    }

    private fun createV8Tables(db: SQLiteDatabase) {
        if (!hasColumn(db, "sessions", "intention")) {
            db.execSQL("ALTER TABLE sessions ADD COLUMN intention TEXT NOT NULL DEFAULT ''")
        }
        if (!hasColumn(db, "active_mode", "intention")) {
            db.execSQL("ALTER TABLE active_mode ADD COLUMN intention TEXT NOT NULL DEFAULT ''")
        }
        if (!hasColumn(db, "tasks", "source_rule_id")) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN source_rule_id INTEGER NOT NULL DEFAULT 0")
        }
        if (!hasColumn(db, "youtube_study_rules", "subject_tag")) {
            db.execSQL("ALTER TABLE youtube_study_rules ADD COLUMN subject_tag TEXT NOT NULL DEFAULT 'General'")
        }
        if (!hasColumn(db, "youtube_study_rules", "favorite")) {
            db.execSQL("ALTER TABLE youtube_study_rules ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0")
        }
        if (!hasColumn(db, "youtube_study_rules", "last_opened_at")) {
            db.execSQL("ALTER TABLE youtube_study_rules ADD COLUMN last_opened_at INTEGER NOT NULL DEFAULT 0")
        }
        if (!hasColumn(db, "youtube_study_rules", "note")) {
            db.execSQL("ALTER TABLE youtube_study_rules ADD COLUMN note TEXT NOT NULL DEFAULT ''")
        }
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS study_preferences(" +
                "id INTEGER PRIMARY KEY CHECK(id=1)," +
                "school_level TEXT NOT NULL DEFAULT ''," +
                "exams_csv TEXT NOT NULL DEFAULT ''," +
                "subjects_csv TEXT NOT NULL DEFAULT ''," +
                "preferred_lang TEXT NOT NULL DEFAULT 'en'," +
                "learning_goal TEXT NOT NULL DEFAULT ''," +
                "setup_done INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL("INSERT OR IGNORE INTO study_preferences(id) VALUES (1)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS session_templates(" +
                "id TEXT PRIMARY KEY," +
                "name TEXT NOT NULL," +
                "mode_id TEXT NOT NULL," +
                "duration_min INTEGER NOT NULL," +
                "kind TEXT NOT NULL DEFAULT 'focus'," +
                "subject TEXT NOT NULL DEFAULT 'General'," +
                "strict INTEGER NOT NULL DEFAULT 0," +
                "intention TEXT NOT NULL DEFAULT '')"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS block_events(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "ts INTEGER NOT NULL," +
                "pkg TEXT NOT NULL," +
                "reason_code TEXT NOT NULL," +
                "mode_name TEXT NOT NULL DEFAULT '')"
        )
    }

    private fun createV9Tables(db: SQLiteDatabase) {
        if (!hasColumn(db, "modes", "display_order")) {
            db.execSQL("ALTER TABLE modes ADD COLUMN display_order INTEGER NOT NULL DEFAULT 0")
            val existingIds = ArrayList<String>()
            db.rawQuery("SELECT id FROM modes ORDER BY rowid ASC", null).use { c ->
                while (c.moveToNext()) existingIds.add(c.getString(0))
            }
            var customIdx = 0
            for (id in existingIds) {
                val orderVal = if (id.startsWith("custom_")) {
                    1000 + customIdx++
                } else {
                    ModeCatalog.defaultOrderFor(id)
                }
                db.update(
                    "modes",
                    ContentValues().apply { put("display_order", orderVal) },
                    "id=?",
                    arrayOf(id)
                )
            }
        }
        if (!hasColumn(db, "active_mode", "session_label")) {
            db.execSQL("ALTER TABLE active_mode ADD COLUMN session_label TEXT NOT NULL DEFAULT ''")
        }
    }

    private fun createV10Indexes(db: SQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sessions_finished_start ON sessions(start DESC) WHERE finished IS NOT NULL")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_block_events_ts ON block_events(ts DESC)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_yt_rules_kind_val ON youtube_study_rules(kind, value)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tasks_subject ON tasks(subject, title)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tasks_source_rule ON tasks(source_rule_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_chapters_subject ON chapters(subject, title)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_exams_subject_date ON exams(subject, exam_date)")
    }

    private fun seedTemplatesIfEmpty(db: SQLiteDatabase) {
        val count = db.rawQuery("SELECT COUNT(*) FROM session_templates", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        if (count == 0) {
            for (tpl in StudyCatalog.defaultTemplates) {
                db.insertWithOnConflict("session_templates", null, templateToValues(tpl), SQLiteDatabase.CONFLICT_IGNORE)
            }
        }
    }

    private fun templateToValues(t: SessionTemplate) = ContentValues().apply {
        put("id", t.id)
        put("name", t.name.take(40))
        put("mode_id", t.modeId)
        put("duration_min", t.durationMin.coerceIn(1, 720))
        put("kind", t.kind)
        put("subject", t.subject.take(60))
        put("strict", if (t.strict) 1 else 0)
        put("intention", t.intention.take(120))
    }

    private fun seedModesIfEmpty(db: SQLiteDatabase) {
        val count = db.rawQuery("SELECT COUNT(*) FROM modes", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        if (count == 0) {
            for (m in ModeCatalog.defaultModes()) {
                db.insertWithOnConflict("modes", null, modeToValues(m), SQLiteDatabase.CONFLICT_IGNORE)
                if (!m.id.startsWith("custom_") && !m.futureScoped) {
                    db.insertWithOnConflict(
                        "mode_preset_state",
                        null,
                        presetStateToValues(
                            ModePresetState(
                                modeId = m.id,
                                appliedVersion = CURRENT_MODE_PRESET_VERSION,
                                customized = false,
                                dismissedVersion = 0,
                                excludedApps = emptySet()
                            )
                        ),
                        SQLiteDatabase.CONFLICT_IGNORE
                    )
                }
            }
        }
    }

    private fun ensureParentConfigRow(db: SQLiteDatabase) {
        db.execSQL("INSERT OR IGNORE INTO parent_config(id) VALUES (1)")
    }

    fun refreshSnapshotAsync(force: Boolean = true) {
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastSnapshotElapsed < 1_500L) return
        lastSnapshotElapsed = now
        ioScope.launch { emitSnapshot() }
    }

    fun refreshAppsAndUsageAsync(force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && _installedApps.value.isNotEmpty() && now - lastAppsRefreshElapsed < 30_000L) {
            ioScope.launch { refreshUsageNow() }
            return
        }
        lastAppsRefreshElapsed = now
        ioScope.launch {
            val safe = protectedPackages(appContext)
            _installedApps.value = UsageTracker.loadInstalledApps(appContext, safe)
            refreshUsageNow()
            emitSnapshot()
        }
    }

    fun refreshUsageNow() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val list = UsageTracker.queryTodayUsage(appContext)
        _todayUsage.value = list
        if (list.isNotEmpty()) {
            persistDailyUsageSnapshot(today.toString(), list)
        }
        if (!usageHistoryBackfilled && UsageTracker.hasUsageAccess(appContext)) {
            usageHistoryBackfilled = true
            for (daysAgo in 1L..29L) {
                val day = today.minusDays(daysAgo)
                val dayStr = day.toString()
                if (!hasDailyUsageSnapshot(dayStr)) {
                    val startMs = day.atStartOfDay(zone).toInstant().toEpochMilli()
                    val endMs = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                    val pastList = UsageTracker.queryWindowUsage(appContext, startMs, endMs)
                    if (pastList.isNotEmpty()) {
                        persistDailyUsageSnapshot(dayStr, pastList)
                    }
                }
            }
        }
    }

    private fun hasDailyUsageSnapshot(day: String): Boolean =
        readableDatabase.rawQuery("SELECT 1 FROM usage_daily WHERE day=? LIMIT 1", arrayOf(day)).use {
            it.moveToFirst()
        }

    @Synchronized
    private fun persistDailyUsageSnapshot(day: String, items: List<AppUsageInfo>) {
        writableDatabase.transaction {
            for (item in items) {
                insertWithOnConflict(
                    "usage_daily",
                    null,
                    ContentValues().apply {
                        put("day", day)
                        put("pkg", item.pkg)
                        put("ms", item.ms)
                    },
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
        }
    }

    @Synchronized
    fun ensureLoadedLocked(): StoreSnapshot {
        if (_snapshot.value.revision == 0) {
            emitSnapshot(syncSurfaces = false)
        }
        return _snapshot.value
    }

    @Synchronized
    private fun emitSnapshot(syncSurfaces: Boolean = true) {
        reconcileExpiredQuietLocked()
        val currentActive = readOpenSessionRaw()
        val currentActiveMode = readActiveModeStateRaw()
        val hist = history()
        evaluateAchievementsLocked(hist)
        val nowElapsed = SystemClock.elapsedRealtime()
        parentExceptionsByPkg.entries.removeIf { it.value <= nowElapsed }
        val domainsSet = prefs.getString("domains", "").orEmpty()
            .split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val modesList = modes()
        val installedPkgs = _installedApps.value.mapTo(HashSet()) { it.pkg }.takeIf { it.isNotEmpty() }
        val presetUpdates = PresetSyncEngine.findAvailableUpdates(
            storedModes = modesList,
            states = modePresetStates(),
            installedUserPackages = installedPkgs
        )
        val snap = StoreSnapshot(
            active = currentActive,
            history = hist,
            rules = rules(),
            plans = plans(),
            tasks = tasks(),
            subjects = subjects(),
            exams = exams(),
            unlockedAchievements = unlockedAchievements(),
            modes = modesList,
            activeMode = currentActiveMode,
            parentConfig = parentConfig(),
            youtubeItems = youtubeItems(),
            enabledBrowserCategories = enabledBrowserCategories(),
            chapters = chapters(),
            parentExceptionsUntilElapsed = HashMap(parentExceptionsByPkg),
            parentPinSet = vault.hasParentPin(),
            legacyShortsEnabled = prefs.getBoolean("shorts", false),
            legacyDomains = domainsSet,
            legacyAllowlistMode = prefs.getBoolean("allowlist_mode", false),
            ytBlockHome = prefs.getBoolean("yt_block_home", true),
            ytBlockComments = prefs.getBoolean("yt_block_comments", true),
            floatingTimerEnabled = prefs.getBoolean("floating_timer", false),
            autoDndEnabled = prefs.getBoolean("dnd_auto", false),
            pomodoroEnabled = prefs.getBoolean("pomodoro_cycle", false),
            dailyGoalMin = prefs.getInt("goal", 120),
            cachedSubscriptionUntilMs = vault.readCachedSubscriptionUntil(),
            vaultHealthy = vault.isHealthy(),
            activeSessionId = currentActive?.id ?: currentActiveMode?.clock?.startWall,
            lastNaturalFocusEventId = lastNaturalFocusEventId,
            lastNaturalFocusSubject = lastNaturalFocusSubject,
            appearanceMode = appearanceMode(),
            presetUpdates = presetUpdates,
            studyPreferences = studyPreferences(),
            studyItemMetas = studyItemMetas(),
            sessionTemplates = sessionTemplates(),
            blockEvents = recentBlockEvents(),
            customOverlayMessage = prefs.getString("custom_overlay_msg", "").orEmpty(),
            gentleBedtimeReminder = prefs.getBoolean("gentle_bedtime_reminder", false),
            timedAppBlock = readTimedAppBlock(),
            focusBlockSelection = readFocusBlockSelection(),
            easyViewEnabled = prefs.getBoolean("easy_mode", false),
            notifFilterEnabled = prefs.getBoolean("notif_filter", false),
            revision = _snapshot.value.revision + 1
        )
        _snapshot.value = snap
        if (syncSurfaces) {
            syncExternalSurfacesAsync(snap)
        }
    }

    private fun syncExternalSurfacesAsync(snap: StoreSnapshot) {
        // Dispatch widget, notification, and Quick Tile binder updates off Store's monitor lock to prevent main-thread ANRs.
        ioScope.launch {
            runCatching { FocusWidgetProvider.updateAll(appContext) }
            runCatching { FocusScheduler.syncOngoingSessionNotification(appContext, snap) }
            runCatching {
                TileService.requestListeningState(
                    appContext,
                    ComponentName(appContext, FocusQuickTileService::class.java)
                )
            }
        }
    }

    private fun readOpenSessionRaw(): Session? =
        readableDatabase.rawQuery("SELECT * FROM sessions WHERE finished IS NULL", null).use {
            if (it.moveToFirst()) it.session() else null
        }

    @Synchronized
    private fun reconcileExpiredQuietLocked(): Boolean {
        if (reconcilingExpired) return false
        reconcilingExpired = true
        try {
            val state = readActiveModeStateRaw()
            val openSession = readOpenSessionRaw()
            val nowWall = System.currentTimeMillis()
            val nowElapsed = SystemClock.elapsedRealtime()
            val boot = bootCount(appContext)

            if (state != null) {
                if (!state.clock.stopwatchMode && !state.clock.paused &&
                    state.clock.remaining(nowWall, nowElapsed, boot) == 0L
                ) {
                    val finishedId = openSession?.id ?: 0L
                    val wasFocus = state.modeId != "kids" && state.modeId != STANDALONE_BREAK_ID
                    val subj = state.subject
                    val autoBreakAllowed = state.modeId == STANDALONE_FOCUS_ID || state.modeId == "pomodoro"
                    closeActiveRowsLocked(complete = true, preserveAudio = autoBreakAllowed && prefs.getBoolean("pomodoro_cycle", false))
                    if (wasFocus && finishedId > 0L) {
                        applyCompletionOutcomeLocked(finishedId, true, subj, state.modeId)
                    }
                    return true
                }
                return false
            }

            if (openSession != null && openSession.remaining(appContext) == 0L) {
                val finishedId = openSession.id
                val wasFocus = openSession.kind == "focus"
                val subj = openSession.subject
                closeActiveRowsLocked(complete = true, preserveAudio = wasFocus && prefs.getBoolean("pomodoro_cycle", false))
                applyCompletionOutcomeLocked(finishedId, wasFocus, subj, STANDALONE_FOCUS_ID)
                return true
            }
            return false
        } finally {
            reconcilingExpired = false
        }
    }

    @Synchronized
    private fun closeActiveRowsLocked(complete: Boolean, preserveAudio: Boolean = false) {
        val state = readActiveModeStateRaw()
        val openSession = readOpenSessionRaw()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val boot = bootCount(appContext)
        writableDatabase.transaction {
            delete("active_mode", null, null)
            if (openSession != null) {
                val actual = if (state != null) {
                    if (complete && !state.clock.stopwatchMode) state.clock.durationMs
                    else state.clock.elapsed(nowWall, nowElapsed, boot)
                } else if (complete) {
                    openSession.duration
                } else {
                    (openSession.duration - openSession.remaining(appContext)).coerceIn(0L, openSession.duration)
                }
                val finishedAt = if (complete && state == null) minOf(nowWall, openSession.start + openSession.duration)
                else nowWall
                update(
                    "sessions",
                    ContentValues().apply {
                        put("finished", finishedAt)
                        put("actual", actual.coerceAtLeast(0L))
                    },
                    "id=? AND finished IS NULL",
                    arrayOf(openSession.id.toString())
                )
            }
        }
        prefs.edit { remove("active_mode_paused_elapsed_ms") }
        FocusScheduler.cancelCompletion(appContext)
        if (prefs.getBoolean("dnd_auto", false)) {
            DndHelper.applyFocusDnd(appContext, this, false)
        }
        if (state?.modeId != "kids" && !preserveAudio) {
            AmbientAudioBus.stop(appContext)
        }
    }

    @Synchronized
    private fun applyCompletionOutcomeLocked(
        sessionId: Long,
        wasFocusWork: Boolean,
        subject: String,
        completedModeId: String? = null
    ) {
        val rawLastHandled = prefs.getLong("last_completed_session_id", 0L)
        // Heal legacy epoch-ms poison values (>1e12) from earlier Kids Mode expirations.
        val lastHandled = if (rawLastHandled >= 1_000_000_000_000L) 0L else rawLastHandled
        val pomodoroEligible = completedModeId == null ||
            completedModeId == STANDALONE_FOCUS_ID ||
            completedModeId == "pomodoro"
        val pomodoroEnabled = pomodoroEligible && prefs.getBoolean("pomodoro_cycle", false)
        val outcome = PomodoroCompletionPolicy.evaluate(
            sessionId = sessionId,
            wasFocusWorkSession = wasFocusWork,
            pomodoroEnabled = pomodoroEnabled,
            lastHandledSessionId = lastHandled
        )
        if (outcome.nextHandledSessionId != rawLastHandled) {
            prefs.edit { putLong("last_completed_session_id", outcome.nextHandledSessionId) }
        }
        val localized = LocaleHelper.wrapContext(appContext)
        if (outcome.shouldNotify) {
            FocusScheduler.postCompletionNotification(
                appContext,
                localized.getString(R.string.focus_complete_title),
                localized.getString(R.string.focus_complete_desc_fmt, subject)
            )
        }
        if (outcome.shouldAutoStartBreak) {
            tryStartStandaloneTimerLocked(
                minutes = 5,
                subject = localized.getString(R.string.focus_break_label),
                strict = false,
                premium = false,
                kind = "break"
            )
        }
        if (outcome.shouldShowInAppBreakDialog) {
            lastNaturalFocusEventId = ++naturalFocusCounter
            lastNaturalFocusSubject = subject
        }
    }

    private fun evaluateAchievementsLocked(hist: List<Session>) {
        val focusSessions = hist.filter { it.kind == "focus" && it.actual > 0L }
        if (focusSessions.isEmpty()) return
        val totalMs = focusSessions.sumOf { it.actual }
        val leaves = gardenSummary(totalMs).leaves
        val zone = ZoneId.systemDefault()
        val activeDays = focusSessions
            .filter { it.actual >= MINUTE_MS }
            .map { Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate() }
            .toSet()
        val streak = calculateStreak(activeDays, LocalDate.now(zone))
        val strictCompleted = focusSessions.count {
            it.strict && com.stillfocus.core.LivingPlantGrowth.isEligibleCompletedSession(it.kind, it.actual, it.duration, it.finished)
        }
        val completedTasks = tasks().count { it.done }

        val earned = buildList {
            if (focusSessions.any { it.actual >= MINUTE_MS }) add("first_session")
            if (streak >= 3) add("streak_3")
            if (streak >= 7) add("streak_7")
            if (leaves >= 10) add("leaves_10")
            if (totalMs >= 600L * MINUTE_MS) add("hours_10")
            if (strictCompleted >= 5) add("strict_5")
            if (completedTasks >= 5) add("tasks_5")
        }
        val now = System.currentTimeMillis()
        for (id in earned) {
            writableDatabase.insertWithOnConflict(
                "unlocked_achievements",
                null,
                ContentValues().apply {
                    put("id", id)
                    put("unlocked_at", now)
                },
                SQLiteDatabase.CONFLICT_IGNORE
            )
        }
    }

    @Synchronized
    private fun readActiveModeStateRaw(): ActiveModeState? =
        readableDatabase.rawQuery(
            "SELECT mode_id,start_wall,start_elapsed,duration_ms,boot_count,paused,paused_at_elapsed,accumulated_pause_ms,stopwatch,subject,strict,intention,session_label FROM active_mode WHERE id=1",
            null
        ).use {
            if (!it.moveToFirst()) null else ActiveModeState(
                modeId = it.getString(0),
                clock = ActiveModeClock(
                    startWall = it.getLong(1),
                    startElapsed = it.getLong(2),
                    durationMs = it.getLong(3),
                    bootCount = it.getInt(4),
                    paused = it.getInt(5) == 1,
                    pausedAtElapsed = it.getLong(6),
                    accumulatedPauseMs = it.getLong(7),
                    stopwatchMode = it.getInt(8) == 1,
                    elapsedAtPauseMs = if (it.getInt(5) == 1) prefs.getLong("active_mode_paused_elapsed_ms", -1L) else -1L
                ),
                subject = it.getString(9),
                strict = it.getInt(10) == 1,
                intention = if (it.columnCount > 11 && !it.isNull(11)) it.getString(11) else "",
                sessionLabel = if (it.columnCount > 12 && !it.isNull(12)) it.getString(12) else ""
            )
        }

    fun installedUserPackageSet(): Set<String>? =
        _installedApps.value.map { it.pkg }.toSet().takeIf { it.isNotEmpty() }

    @Synchronized
    fun currentActiveSessionDescriptor(): ActiveSessionDescriptor? {
        val openSession = readableDatabase.rawQuery("SELECT * FROM sessions WHERE finished IS NULL", null).use {
            if (it.moveToFirst()) it.session() else null
        }
        val curMode = readActiveModeStateRaw()
        val pc = parentConfig()
        val kidsPolicy = pc.toKidsPolicyConfig()
        val nowLocal = LocalDateTime.now()
        if (kidsPolicy.kidsModeActive ||
            kidsPolicy.schoolSchedule?.active(nowLocal) == true ||
            kidsPolicy.bedtimeSchedule?.active(nowLocal) == true
        ) {
            return ActiveSessionDescriptor(
                sessionId = openSession?.id ?: curMode?.clock?.startWall ?: -1L,
                modeId = "kids",
                strict = true,
                kidsLocked = true,
                allowPauseResume = false
            )
        }
        if (openSession == null && curMode == null) return null
        val modeObj = curMode?.let { cm ->
            if (isStandaloneSessionId(cm.modeId)) null else modes().firstOrNull { it.id == cm.modeId }
        }
        val strict = curMode?.strict == true || modeObj?.strictMode == true || openSession?.strict == true
        return ActiveSessionDescriptor(
            sessionId = openSession?.id ?: curMode?.clock?.startWall ?: -1L,
            modeId = curMode?.modeId,
            strict = strict,
            kidsLocked = false,
            allowPauseResume = modeObj?.allowPauseResume ?: true
        )
    }

    @Synchronized
    fun active(): Session? {
        if (reconcileExpiredQuietLocked()) {
            emitSnapshot()
        }
        return readOpenSessionRaw()
    }

    private fun android.database.Cursor.session(): Session {
        val intIdx = getColumnIndex("intention")
        return Session(
            id = getLong(0),
            start = getLong(1),
            elapsed = getLong(2),
            duration = getLong(3),
            boot = getInt(4),
            subject = getString(5),
            strict = getInt(6) == 1,
            premium = getInt(7) == 1,
            kind = getString(8),
            finished = if (isNull(9)) null else getLong(9),
            actual = getLong(10),
            intention = if (intIdx >= 0 && !isNull(intIdx)) getString(intIdx) else ""
        )
    }

    @Synchronized
    fun tryStartStandaloneTimerLocked(
        minutes: Int,
        subject: String,
        strict: Boolean,
        premium: Boolean = false,
        kind: String = "focus",
        stopwatchMode: Boolean = false,
        replaceActiveConfirmed: Boolean = false,
        strictExitProof: StrictExitProof? = null,
        caregiverAuthenticated: Boolean = false,
        intention: String = ""
    ): TransitionResult {
        if (minutes !in 1..720) return TransitionResult.ModeNotFound
        val expiredBeforeStart = reconcileExpiredQuietLocked()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val boot = bootCount(appContext)
        val activeDesc = currentActiveSessionDescriptor()
        val decision = SessionTransitionPolicy.evaluate(
            TransitionRequest(
                action = TransitionAction.START_STANDALONE,
                activeSession = activeDesc,
                caregiverAuthenticated = caregiverAuthenticated,
                replaceActiveConfirmed = replaceActiveConfirmed,
                strictExitProof = strictExitProof,
                nowWallMs = nowWall,
                nowElapsedMs = nowElapsed,
                nowBootCount = boot,
                consumedProofNonces = consumedStrictProofNonces
            )
        )
        if (decision != TransitionResult.Allowed) {
            if (expiredBeforeStart) emitSnapshot()
            return decision
        }
        markStrictProofConsumed(strictExitProof)

        if (activeDesc != null) {
            finishActiveModeLocked(complete = false, preserveAudio = true, emit = false)
        }
        if (kind == "focus") {
            AppRuntimeState.isShieldTemporarilyPaused = false
        }

        val cleanSubject = subject.trim().ifBlank { "General" }.take(60)
        val cleanIntention = intention.trim().take(120)
        val sessionDurMs = if (stopwatchMode) 720 * MINUTE_MS else minutes * MINUTE_MS
        val standaloneId = when {
            kind == "break" -> STANDALONE_BREAK_ID
            stopwatchMode -> STANDALONE_STOPWATCH_ID
            else -> STANDALONE_FOCUS_ID
        }

        var inserted = false
        writableDatabase.transaction {
            delete("active_mode", null, null)
            val rowId = insert(
                "sessions",
                null,
                ContentValues().apply {
                    put("start", nowWall)
                    put("elapsed", nowElapsed)
                    put("duration", sessionDurMs)
                    put("boot", boot)
                    put("subject", cleanSubject)
                    put("strict", if (strict) 1 else 0)
                    put("premium", if (premium) 1 else 0)
                    put("kind", kind)
                    put("intention", cleanIntention)
                }
            )
            if (rowId != -1L) {
                if (kind == "focus") {
                    insertWithOnConflict(
                        "active_mode",
                        null,
                        ContentValues().apply {
                            put("id", 1)
                            put("mode_id", standaloneId)
                            put("start_wall", nowWall)
                            put("start_elapsed", nowElapsed)
                            put("duration_ms", sessionDurMs)
                            put("boot_count", boot)
                            put("paused", 0)
                            put("paused_at_elapsed", 0L)
                            put("accumulated_pause_ms", 0L)
                            put("stopwatch", if (stopwatchMode) 1 else 0)
                            put("subject", cleanSubject)
                            put("strict", if (strict) 1 else 0)
                            put("intention", cleanIntention)
                        },
                        SQLiteDatabase.CONFLICT_REPLACE
                    )
                }
                inserted = true
            }
        }
        if (!inserted) return TransitionResult.ModeNotFound
        AppRuntimeState.floatingPillHiddenSessionId = null
        if (!stopwatchMode) {
            FocusScheduler.scheduleCompletion(appContext, sessionDurMs)
        } else {
            FocusScheduler.cancelCompletion(appContext)
        }
        emitSnapshot()
        return TransitionResult.Allowed
    }

    @Synchronized
    fun start(
        minutes: Int,
        subject: String,
        strict: Boolean,
        premium: Boolean,
        kind: String = "focus"
    ): Boolean = tryStartStandaloneTimerLocked(
        minutes = minutes,
        subject = subject,
        strict = strict,
        premium = premium,
        kind = kind
    ) == TransitionResult.Allowed

    @Synchronized
    fun tryFinishActiveLocked(
        complete: Boolean = false,
        strictExitProof: StrictExitProof? = null,
        caregiverAuthenticated: Boolean = false
    ): TransitionResult {
        val expiredFirst = reconcileExpiredQuietLocked()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val boot = bootCount(appContext)
        val activeDesc = currentActiveSessionDescriptor()
        if (!complete && activeDesc != null) {
            val check = SessionTransitionPolicy.evaluate(
                TransitionRequest(
                    action = TransitionAction.FINISH_EARLY,
                    activeSession = activeDesc,
                    caregiverAuthenticated = caregiverAuthenticated,
                    strictExitProof = strictExitProof,
                    nowWallMs = nowWall,
                    nowElapsedMs = nowElapsed,
                    nowBootCount = boot,
                    consumedProofNonces = consumedStrictProofNonces
                )
            )
            if (check != TransitionResult.Allowed) {
                if (expiredFirst) emitSnapshot()
                return check
            }
            markStrictProofConsumed(strictExitProof)
        }
        finishActiveModeLocked(complete, emit = true)
        return TransitionResult.Allowed
    }

    @Synchronized
    fun finish(s: Session, complete: Boolean = false) {
        if (!complete) {
            tryFinishActiveLocked(complete = false)
            return
        }
        closeActiveRowsLocked(complete = true)
        applyCompletionOutcomeLocked(s.id, s.kind == "focus", s.subject)
        emitSnapshot()
    }

    fun finishAsync(
        s: Session,
        strictExitProof: StrictExitProof? = null,
        caregiverAuthenticated: Boolean = false,
        onResult: ((TransitionResult) -> Unit)? = null
    ) {
        ioScope.launch {
            val res = tryFinishActiveLocked(
                complete = false,
                strictExitProof = strictExitProof,
                caregiverAuthenticated = caregiverAuthenticated
            )
            onResult?.invoke(res)
        }
    }

    @Synchronized
    fun activeModeState(): ActiveModeState? {
        if (reconcileExpiredQuietLocked()) {
            emitSnapshot()
        }
        return readActiveModeStateRaw()
    }

    fun startModeAsync(
        modeId: String,
        subject: String = "General",
        durationMinOverride: Int? = null,
        stopwatchMode: Boolean = false,
        strictOverride: Boolean? = null,
        replaceActiveConfirmed: Boolean = false,
        strictExitProof: StrictExitProof? = null,
        caregiverAuthenticated: Boolean = false,
        intention: String = "",
        sessionLabel: String = "",
        onResult: ((TransitionResult) -> Unit)? = null
    ) {
        ioScope.launch {
            val res = tryStartModeLocked(
                modeId = modeId,
                subject = subject,
                durationMinOverride = durationMinOverride,
                stopwatchMode = stopwatchMode,
                strictOverride = strictOverride,
                replaceActiveConfirmed = replaceActiveConfirmed,
                strictExitProof = strictExitProof,
                caregiverAuthenticated = caregiverAuthenticated,
                intention = intention,
                sessionLabel = sessionLabel
            )
            onResult?.invoke(res)
        }
    }

    @Synchronized
    fun tryStartModeLocked(
        modeId: String,
        subject: String = "General",
        durationMinOverride: Int? = null,
        stopwatchMode: Boolean = false,
        strictOverride: Boolean? = null,
        replaceActiveConfirmed: Boolean = false,
        strictExitProof: StrictExitProof? = null,
        caregiverAuthenticated: Boolean = false,
        installedPackagesOverride: Set<String>? = installedUserPackageSet(),
        intention: String = "",
        sessionLabel: String = ""
    ): TransitionResult {
        val rawMode = modes().firstOrNull { it.id == modeId } ?: return TransitionResult.ModeNotFound
        val expiredBeforeStart = reconcileExpiredQuietLocked()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val curBoot = bootCount(appContext)
        val activeDesc = currentActiveSessionDescriptor()
        val action = if (activeDesc != null) TransitionAction.SWITCH_MODE else TransitionAction.START_MODE
        val policyResult = SessionTransitionPolicy.evaluate(
            TransitionRequest(
                action = action,
                targetMode = rawMode,
                activeSession = activeDesc,
                caregiverAuthenticated = caregiverAuthenticated,
                replaceActiveConfirmed = replaceActiveConfirmed,
                strictExitProof = strictExitProof,
                installedUserPackages = installedPackagesOverride,
                nowWallMs = nowWall,
                nowElapsedMs = nowElapsed,
                nowBootCount = curBoot,
                consumedProofNonces = consumedStrictProofNonces
            )
        )
        if (policyResult != TransitionResult.Allowed) {
            if (expiredBeforeStart) emitSnapshot()
            return policyResult
        }
        markStrictProofConsumed(strictExitProof)

        val mode = rawMode.sanitizeForSave()
        if (activeDesc != null) {
            finishActiveModeLocked(complete = false, preserveAudio = true, emit = false)
        }
        AppRuntimeState.isShieldTemporarilyPaused = false
        AppRuntimeState.floatingPillHiddenSessionId = null
        val minutes = (durationMinOverride ?: mode.durationMin).coerceIn(1, 720)
        val boot = bootCount(appContext)
        val cleanSubject = subject.trim().ifBlank { "General" }.take(60)
        val cleanIntention = intention.trim().take(120)
        val cleanLabel = sessionLabel.trim().take(60)
        val durationMs = minutes * MINUTE_MS
        val effectiveStrict = strictOverride ?: mode.strictMode
        writableDatabase.transaction {
            delete("active_mode", null, null)
            insertWithOnConflict(
                "active_mode",
                null,
                ContentValues().apply {
                    put("id", 1)
                    put("mode_id", modeId)
                    put("start_wall", nowWall)
                    put("start_elapsed", nowElapsed)
                    put("duration_ms", durationMs)
                    put("boot_count", boot)
                    put("paused", 0)
                    put("paused_at_elapsed", 0L)
                    put("accumulated_pause_ms", 0L)
                    put("stopwatch", if (stopwatchMode) 1 else 0)
                    put("subject", cleanSubject)
                    put("strict", if (effectiveStrict) 1 else 0)
                    put("intention", cleanIntention)
                    put("session_label", cleanLabel)
                },
                SQLiteDatabase.CONFLICT_REPLACE
            )
            if (modeId != "kids") {
                val focusDur = if (stopwatchMode) 720 * MINUTE_MS else durationMs
                insert(
                    "sessions",
                    null,
                    ContentValues().apply {
                        put("start", nowWall)
                        put("elapsed", nowElapsed)
                        put("duration", focusDur)
                        put("boot", boot)
                        put("subject", cleanSubject)
                        put("strict", if (effectiveStrict) 1 else 0)
                        put("premium", 0)
                        put("kind", "focus")
                        put("intention", cleanIntention)
                    }
                )
            }
        }
        if (!stopwatchMode) {
            FocusScheduler.scheduleCompletion(appContext, durationMs)
        } else {
            FocusScheduler.cancelCompletion(appContext)
        }
        if (mode.dndSuggested && prefs.getBoolean("dnd_auto", false)) {
            DndHelper.applyFocusDnd(appContext, this, true)
        }
        emitSnapshot()
        return TransitionResult.Allowed
    }

    @Synchronized
    private fun markStrictProofConsumed(proof: StrictExitProof?) {
        val nonce = proof?.nonce?.trim().orEmpty()
        if (nonce.isBlank()) return
        if (consumedStrictProofNonces.size >= 16) {
            consumedStrictProofNonces.firstOrNull()?.let { consumedStrictProofNonces.remove(it) }
        }
        consumedStrictProofNonces.add(nonce)
        prefs.edit { putString("consumed_strict_nonces", consumedStrictProofNonces.joinToString(",")) }
    }

    @Synchronized
    fun startModeLocked(
        modeId: String,
        subject: String = "General",
        durationMinOverride: Int? = null,
        stopwatchMode: Boolean = false,
        strictOverride: Boolean? = null
    ): Boolean = tryStartModeLocked(
        modeId = modeId,
        subject = subject,
        durationMinOverride = durationMinOverride,
        stopwatchMode = stopwatchMode,
        strictOverride = strictOverride
    ) == TransitionResult.Allowed

    fun pauseActiveModeAsync(
        caregiverAuthenticated: Boolean = false,
        onResult: ((TransitionResult) -> Unit)? = null
    ) {
        ioScope.launch {
            val res = pauseOrResumeActiveModeLocked(pause = true, caregiverAuthenticated = caregiverAuthenticated)
            onResult?.invoke(res)
        }
    }

    fun resumeActiveModeAsync(
        caregiverAuthenticated: Boolean = false,
        onResult: ((TransitionResult) -> Unit)? = null
    ) {
        ioScope.launch {
            val res = pauseOrResumeActiveModeLocked(pause = false, caregiverAuthenticated = caregiverAuthenticated)
            onResult?.invoke(res)
        }
    }

    @Synchronized
    private fun pauseOrResumeActiveModeLocked(pause: Boolean, caregiverAuthenticated: Boolean = false): TransitionResult {
        val cur = activeModeState() ?: return TransitionResult.Allowed
        val activeDesc = currentActiveSessionDescriptor()
        val check = SessionTransitionPolicy.evaluate(
            TransitionRequest(
                action = TransitionAction.PAUSE_RESUME,
                activeSession = activeDesc,
                caregiverAuthenticated = caregiverAuthenticated
            )
        )
        if (check != TransitionResult.Allowed) return check
        val mode = if (isStandaloneSessionId(cur.modeId)) null else modes().firstOrNull { it.id == cur.modeId }
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val boot = bootCount(appContext)
        val updated = if (pause) cur.clock.pause(nowElapsed, nowWall, boot) else cur.clock.resume(nowElapsed, nowWall, boot)
        prefs.edit {
            if (updated.paused) putLong("active_mode_paused_elapsed_ms", updated.elapsedAtPauseMs)
            else remove("active_mode_paused_elapsed_ms")
        }
        writableDatabase.update(
            "active_mode",
            ContentValues().apply {
                put("start_wall", updated.startWall)
                put("start_elapsed", updated.startElapsed)
                put("boot_count", updated.bootCount)
                put("paused", if (updated.paused) 1 else 0)
                put("paused_at_elapsed", updated.pausedAtElapsed)
                put("accumulated_pause_ms", updated.accumulatedPauseMs)
            },
            "id=1",
            null
        )
        if (updated.paused) {
            AmbientAudioBus.pauseForSession(appContext)
        } else {
            AmbientAudioBus.resumeForSession(appContext)
        }
        if (updated.paused || updated.stopwatchMode) {
            FocusScheduler.cancelCompletion(appContext)
            if (prefs.getBoolean("dnd_auto", false)) {
                DndHelper.applyFocusDnd(appContext, this, false)
            }
        } else {
            val rem = updated.remaining(nowWall, nowElapsed, boot)
            FocusScheduler.scheduleCompletion(appContext, rem)
            if (mode?.dndSuggested == true && prefs.getBoolean("dnd_auto", false)) {
                DndHelper.applyFocusDnd(appContext, this, true)
            }
        }
        emitSnapshot()
        return TransitionResult.Allowed
    }

    fun finishActiveModeAsync(
        complete: Boolean = false,
        strictExitProof: StrictExitProof? = null,
        caregiverAuthenticated: Boolean = false,
        onResult: ((TransitionResult) -> Unit)? = null
    ) {
        ioScope.launch {
            val res = tryFinishActiveLocked(
                complete = complete,
                strictExitProof = strictExitProof,
                caregiverAuthenticated = caregiverAuthenticated
            )
            onResult?.invoke(res)
        }
    }

    @Synchronized
    fun reconcileBackgroundLifecycleLocked(ctx: Context, syncSurfaces: Boolean = false) {
        reconcileExpiredQuietLocked()
        val curMode = readActiveModeStateRaw()
        val openSession = readOpenSessionRaw()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val boot = bootCount(ctx)

        if (curMode != null && !curMode.clock.stopwatchMode && !curMode.clock.paused) {
            val rem = curMode.clock.remaining(nowWall, nowElapsed, boot)
            if (rem > 0L) FocusScheduler.scheduleCompletion(ctx, rem)
        } else if (curMode == null && openSession != null) {
            val rem = openSession.remaining(ctx)
            if (rem > 0L) FocusScheduler.scheduleCompletion(ctx, rem)
        }
        FocusScheduler.scheduleBedtimeReminder(ctx, prefs.getBoolean("gentle_bedtime_reminder", false))
        emitSnapshot(syncSurfaces = syncSurfaces)
    }

    @Synchronized
    private fun finishActiveModeLocked(complete: Boolean, preserveAudio: Boolean = false, emit: Boolean = true) {
        val state = readActiveModeStateRaw()
        val openSession = readOpenSessionRaw()
        val sid = openSession?.id ?: 0L
        val wasFocus = state?.modeId != "kids" && (openSession == null || openSession.kind == "focus")
        val subj = state?.subject ?: openSession?.subject ?: "General"
        closeActiveRowsLocked(complete, preserveAudio = preserveAudio)
        if (complete && wasFocus && sid > 0L) {
            applyCompletionOutcomeLocked(sid, true, subj, state?.modeId)
        }
        if (emit) emitSnapshot()
    }

    fun history(): List<Session> =
        readableDatabase.rawQuery("SELECT * FROM sessions WHERE finished IS NOT NULL ORDER BY start DESC", null).use {
            buildList { while (it.moveToNext()) add(it.session()) }
        }

    fun modes(): List<ModeConfig> {
        val list = readModesFromDb(readableDatabase)
        return if (list.isEmpty()) ModeCatalog.defaultModes() else list
    }

    private fun readModesFromDb(db: SQLiteDatabase): List<ModeConfig> {
        val hasOrderCol = hasColumn(db, "modes", "display_order")
        val sql = if (hasOrderCol) {
            "SELECT id,template_key,name,icon_key,color_hex,category,duration_min,allowlist,apps_csv,limits_json,launches_json," +
                "block_shorts,block_reels,block_unsafe,yt_study,browser_allow,domains_csv,strict,allow_emergency,allow_pause_resume," +
                "pause_apps_csv,dnd,sched_start,sched_end,sched_days,sched_enabled,favorite,enabled,future_scoped,kids_pin_exit,display_order " +
                "FROM modes ORDER BY CASE WHEN id LIKE 'custom_%' THEN 1 ELSE 0 END ASC, " +
                "CASE WHEN display_order >= 0 THEN display_order ELSE 999999 END ASC, rowid ASC"
        } else {
            "SELECT id,template_key,name,icon_key,color_hex,category,duration_min,allowlist,apps_csv,limits_json,launches_json," +
                "block_shorts,block_reels,block_unsafe,yt_study,browser_allow,domains_csv,strict,allow_emergency,allow_pause_resume," +
                "pause_apps_csv,dnd,sched_start,sched_end,sched_days,sched_enabled,favorite,enabled,future_scoped,kids_pin_exit FROM modes"
        }
        return db.rawQuery(sql, null).use {
            buildList {
                while (it.moveToNext()) {
                    val id = it.getString(0)
                    val orderVal = if (hasOrderCol && it.columnCount > 30) it.getInt(30) else ModeCatalog.defaultOrderFor(id)
                    add(
                        ModeConfig(
                            id = id,
                            templateKey = it.getString(1),
                            name = it.getString(2),
                            iconKey = it.getString(3),
                            colorHex = it.getString(4),
                            category = runCatching { ModeCategory.valueOf(it.getString(5)) }.getOrDefault(ModeCategory.CUSTOM),
                            durationMin = it.getInt(6),
                            allowlistMode = it.getInt(7) == 1,
                            apps = csvToSet(it.getString(8)),
                            appLimitsMin = jsonToIntMap(it.getString(9)),
                            appLaunchLimits = jsonToIntMap(it.getString(10)),
                            blockShorts = it.getInt(11) == 1,
                            blockReels = it.getInt(12) == 1,
                            blockUnsafeDomains = it.getInt(13) == 1,
                            youtubeStudyOnly = it.getInt(14) == 1,
                            browserAllowlistMode = it.getInt(15) == 1,
                            domains = csvToSet(it.getString(16)),
                            strictMode = it.getInt(17) == 1,
                            allowEmergency = it.getInt(18) == 1,
                            allowPauseResume = it.getInt(19) == 1,
                            mindfulPauseApps = csvToSet(it.getString(20)),
                            dndSuggested = it.getInt(21) == 1,
                            scheduleStartMin = it.getInt(22),
                            scheduleEndMin = it.getInt(23),
                            scheduleDays = daysFromMask(it.getInt(24)),
                            scheduleEnabled = it.getInt(25) == 1,
                            favorite = it.getInt(26) == 1,
                            enabled = it.getInt(27) == 1,
                            futureScoped = it.getInt(28) == 1,
                            requiresKidsPinToExit = it.getInt(29) == 1,
                            displayOrder = orderVal
                        )
                    )
                }
            }
        }
    }

    private fun nextCustomDisplayOrderLocked(db: SQLiteDatabase): Int {
        val maxExisting = db.rawQuery("SELECT COALESCE(MAX(display_order), 999) FROM modes WHERE id LIKE 'custom_%'", null).use {
            if (it.moveToFirst()) it.getInt(0) else 999
        }
        return maxOf(maxExisting + 1, 1000)
    }

    private fun upsertModePreservingOrderLocked(db: SQLiteDatabase, mode: ModeConfig) {
        val hasOrderCol = hasColumn(db, "modes", "display_order")
        var existingOrder: Int? = null
        if (hasOrderCol) {
            db.rawQuery("SELECT display_order FROM modes WHERE id=? LIMIT 1", arrayOf(mode.id)).use { c ->
                if (c.moveToFirst()) existingOrder = c.getInt(0)
            }
        } else {
            db.rawQuery("SELECT 1 FROM modes WHERE id=? LIMIT 1", arrayOf(mode.id)).use { c ->
                if (c.moveToFirst()) existingOrder = ModeCatalog.defaultOrderFor(mode.id)
            }
        }
        val resolvedOrder = when {
            existingOrder != null -> {
                val cur = existingOrder!!
                when {
                    mode.id.startsWith("custom_") -> if (cur >= 1000) cur else nextCustomDisplayOrderLocked(db)
                    cur > 0 || mode.id == "study" -> cur
                    else -> ModeCatalog.defaultOrderFor(mode.id)
                }
            }
            mode.id.startsWith("custom_") -> if (mode.displayOrder >= 1000) mode.displayOrder else nextCustomDisplayOrderLocked(db)
            mode.displayOrder >= 0 -> mode.displayOrder
            else -> ModeCatalog.defaultOrderFor(mode.id)
        }
        val values = modeToValues(mode, orderOverride = resolvedOrder, includeDisplayOrder = hasOrderCol)
        if (existingOrder != null) {
            db.update("modes", values, "id=?", arrayOf(mode.id))
        } else {
            db.insertWithOnConflict("modes", null, values, SQLiteDatabase.CONFLICT_ABORT)
        }
    }

    fun modePresetStates(db: SQLiteDatabase = readableDatabase): Map<String, ModePresetState> =
        db.rawQuery(
            "SELECT mode_id,applied_version,customized,dismissed_version,excluded_apps_csv FROM mode_preset_state",
            null
        ).use { c ->
            buildMap {
                while (c.moveToNext()) {
                    val id = c.getString(0)
                    put(
                        id,
                        ModePresetState(
                            modeId = id,
                            appliedVersion = c.getInt(1),
                            customized = c.getInt(2) == 1,
                            dismissedVersion = c.getInt(3),
                            excludedApps = csvToSet(c.getString(4))
                        )
                    )
                }
            }
        }

    fun saveModeAsync(mode: ModeConfig) {
        ioScope.launch { saveModeSync(mode) }
    }

    @Synchronized
    private fun saveModeSync(mode: ModeConfig) {
        val safeMode = mode.sanitizeForSave()
        val before = modes().firstOrNull { it.id == safeMode.id }
        val latestDefault = ModeCatalog.defaultModes().firstOrNull { it.id == safeMode.id }
        val prevState = modePresetStates()[safeMode.id]
        writableDatabase.transaction {
            upsertModePreservingOrderLocked(this, safeMode)
            if (!safeMode.id.startsWith("custom_") && !safeMode.futureScoped) {
                val nextState = PresetSyncEngine.trackManualEdit(before ?: safeMode, safeMode, latestDefault, prevState)
                insertWithOnConflict("mode_preset_state", null, presetStateToValues(nextState), SQLiteDatabase.CONFLICT_REPLACE)
            }
        }
        emitSnapshot()
    }

    fun acceptPresetUpdatesAsync(modeIds: Set<String>? = null) {
        ioScope.launch { acceptPresetUpdatesSync(modeIds) }
    }

    @Synchronized
    fun acceptPresetUpdatesSync(modeIds: Set<String>? = null) {
        val defaultsById = ModeCatalog.defaultModes().associateBy { it.id }
        val currentModes = modes()
        val states = modePresetStates()
        writableDatabase.transaction {
            for (cur in currentModes) {
                if (cur.id.startsWith("custom_") || cur.futureScoped) continue
                if (modeIds != null && cur.id !in modeIds) continue
                val def = defaultsById[cur.id] ?: continue
                val prev = states[cur.id]
                val (updated, nextState) = PresetSyncEngine.applyPresetUpdate(cur, def, prev)
                upsertModePreservingOrderLocked(this, updated)
                insertWithOnConflict("mode_preset_state", null, presetStateToValues(nextState), SQLiteDatabase.CONFLICT_REPLACE)
            }
        }
        emitSnapshot()
    }

    fun dismissPresetUpdatesAsync(modeIds: Set<String>? = null) {
        ioScope.launch { dismissPresetUpdatesSync(modeIds) }
    }

    @Synchronized
    fun dismissPresetUpdatesSync(modeIds: Set<String>? = null) {
        val defaultsById = ModeCatalog.defaultModes().associateBy { it.id }
        val currentModes = modes()
        val states = modePresetStates()
        writableDatabase.transaction {
            for (cur in currentModes) {
                if (cur.id.startsWith("custom_") || cur.futureScoped) continue
                if (modeIds != null && cur.id !in modeIds) continue
                val def = defaultsById[cur.id] ?: continue
                val prev = states[cur.id] ?: PresetSyncEngine.deriveStateForLegacyMigration(cur, def)
                insertWithOnConflict(
                    "mode_preset_state",
                    null,
                    presetStateToValues(prev.copy(dismissedVersion = CURRENT_MODE_PRESET_VERSION)),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
        }
        emitSnapshot()
    }

    fun resetModeToRecommendedDefaultsAsync(modeId: String) {
        ioScope.launch { resetModeToRecommendedDefaultsSync(modeId) }
    }

    @Synchronized
    fun resetModeToRecommendedDefaultsSync(modeId: String) {
        if (modeId.startsWith("custom_")) return
        val def = ModeCatalog.defaultModes().firstOrNull { it.id == modeId && !it.futureScoped } ?: return
        writableDatabase.transaction {
            upsertModePreservingOrderLocked(this, def)
            insertWithOnConflict(
                "mode_preset_state",
                null,
                presetStateToValues(
                    ModePresetState(
                        modeId = modeId,
                        appliedVersion = CURRENT_MODE_PRESET_VERSION,
                        customized = false,
                        dismissedVersion = 0,
                        excludedApps = emptySet()
                    )
                ),
                SQLiteDatabase.CONFLICT_REPLACE
            )
        }
        emitSnapshot()
    }

    fun setPrefBooleanAsync(key: String, value: Boolean) {
        ioScope.launch {
            synchronized(this@Store) {
                if (key in setOf("yt_block_home", "yt_block_comments") && studyRulesLocked()) return@synchronized
                prefs.edit { putBoolean(key, value) }
                emitSnapshot()
            }
        }
    }

    fun appearanceMode(): AppearanceMode {
        val raw = prefs.getString("appearance_mode", null)
        return AppearanceMode.resolveInitial(
            persistedMode = raw,
            hasLegacyDarkKey = prefs.contains("dark"),
            legacyDarkValue = prefs.getBoolean("dark", false)
        )
    }

    fun setAppearanceModeAsync(mode: AppearanceMode) {
        prefs.edit {
            putString("appearance_mode", mode.storageKey)
            when (mode) {
                AppearanceMode.SYSTEM -> remove("dark")
                AppearanceMode.LIGHT -> putBoolean("dark", false)
                AppearanceMode.DARK -> putBoolean("dark", true)
            }
        }
        refreshSnapshotAsync()
    }

    fun setPrefIntAsync(key: String, value: Int) {
        prefs.edit { putInt(key, value) }
        refreshSnapshotAsync()
    }

    fun setLegacyDomainsAsync(csv: String) {
        prefs.edit { putString("domains", csv) }
        refreshSnapshotAsync()
    }

    fun toggleModeFavoriteAsync(modeId: String) {
        ioScope.launch {
            synchronized(this@Store) {
                val mode = modes().firstOrNull { it.id == modeId } ?: return@synchronized
                saveModeSync(mode.copy(favorite = !mode.favorite))
            }
        }
    }

    fun createCustomModeAsync(
        name: String,
        iconKey: String,
        colorHex: String,
        durationMin: Int,
        apps: Set<String>,
        allowlist: Boolean,
        strict: Boolean,
        category: ModeCategory = ModeCategory.CUSTOM,
        scheduleEnabled: Boolean = false,
        scheduleStartMin: Int = 9 * 60,
        scheduleEndMin: Int = 17 * 60,
        scheduleDays: Set<java.time.DayOfWeek> = java.time.DayOfWeek.entries.toSet()
    ) {
        val cleanName = name.trim().ifBlank { "Custom Focus" }.take(40)
        val id = "custom_${UUID.randomUUID().toString().take(8)}"
        saveModeAsync(
            ModeConfig(
                id = id,
                templateKey = "custom",
                name = cleanName,
                iconKey = iconKey,
                colorHex = colorHex,
                category = category,
                durationMin = durationMin.coerceIn(5, 720),
                allowlistMode = allowlist,
                apps = apps,
                strictMode = strict,
                scheduleEnabled = scheduleEnabled && scheduleStartMin != scheduleEndMin && scheduleDays.isNotEmpty(),
                scheduleStartMin = scheduleStartMin,
                scheduleEndMin = scheduleEndMin,
                scheduleDays = scheduleDays
            )
        )
    }

    fun deleteCustomModeAsync(modeId: String) {
        if (!modeId.startsWith("custom_")) return
        ioScope.launch {
            synchronized(this@Store) {
                writableDatabase.delete("modes", "id=?", arrayOf(modeId))
                emitSnapshot()
            }
        }
    }

    fun parentConfig(): ParentConfig =
        readableDatabase.rawQuery(
            "SELECT age_context,kids_active,approved_apps_csv,limits_json,school_start,school_end,school_days,school_enabled," +
                "bedtime_start,bedtime_end,bedtime_days,bedtime_enabled,restrict_browser,safe_browsing,allow_yt_kids,yt_kids_guided,biometric_enabled FROM parent_config WHERE id=1",
            null
        ).use {
            if (!it.moveToFirst()) ParentConfig()
            else ParentConfig(
                ageContext = runCatching { UserAgeContext.valueOf(it.getString(0)) }.getOrDefault(UserAgeContext.UNKNOWN),
                kidsModeActive = it.getInt(1) == 1,
                approvedApps = csvToSet(it.getString(2)).ifEmpty { setOf(YOUTUBE_KIDS_PKG) },
                appLimitsMin = jsonToIntMap(it.getString(3)),
                schoolStartMin = it.getInt(4),
                schoolEndMin = it.getInt(5),
                schoolDaysMask = it.getInt(6),
                schoolEnabled = it.getInt(7) == 1,
                bedtimeStartMin = it.getInt(8),
                bedtimeEndMin = it.getInt(9),
                bedtimeDaysMask = it.getInt(10),
                bedtimeEnabled = it.getInt(11) == 1,
                restrictBrowser = it.getInt(12) == 1,
                safeBrowsing = it.getInt(13) == 1,
                allowYouTubeKids = it.getInt(14) == 1,
                youtubeKidsGuidedDone = it.getInt(15) == 1,
                biometricEnabled = it.getInt(16) == 1
            )
        }

    fun updateParentConfigAsync(transform: (ParentConfig) -> ParentConfig) {
        ioScope.launch { updateParentConfigSync(transform) }
    }

    @Synchronized
    fun updateParentConfigSync(transform: (ParentConfig) -> ParentConfig) {
        val next = transform(parentConfig())
        writableDatabase.insertWithOnConflict(
            "parent_config",
            null,
            ContentValues().apply {
                put("id", 1)
                put("age_context", next.ageContext.name)
                put("kids_active", if (next.kidsModeActive) 1 else 0)
                put("approved_apps_csv", setToCsv(next.approvedApps))
                put("limits_json", intMapToJson(next.appLimitsMin))
                put("school_start", next.schoolStartMin)
                put("school_end", next.schoolEndMin)
                put("school_days", next.schoolDaysMask)
                put("school_enabled", if (next.schoolEnabled) 1 else 0)
                put("bedtime_start", next.bedtimeStartMin)
                put("bedtime_end", next.bedtimeEndMin)
                put("bedtime_days", next.bedtimeDaysMask)
                put("bedtime_enabled", if (next.bedtimeEnabled) 1 else 0)
                put("restrict_browser", if (next.restrictBrowser) 1 else 0)
                put("safe_browsing", if (next.safeBrowsing) 1 else 0)
                put("allow_yt_kids", if (next.allowYouTubeKids) 1 else 0)
                put("yt_kids_guided", if (next.youtubeKidsGuidedDone) 1 else 0)
                put("biometric_enabled", if (next.biometricEnabled) 1 else 0)
            },
            SQLiteDatabase.CONFLICT_REPLACE
        )
        prefs.edit {
            putBoolean("adult", next.ageContext == UserAgeContext.ADULT_18_PLUS)
        }
        emitSnapshot()
    }

    fun grantParentExceptionAsync(pkg: String, durationMinutes: Int) {
        ioScope.launch {
            val untilElapsed = SystemClock.elapsedRealtime() + durationMinutes.coerceIn(1, 120) * MINUTE_MS
            synchronized(this@Store) {
                parentExceptionsByPkg[pkg] = untilElapsed
            }
            emitSnapshot()
        }
    }

    fun youtubeItems(): List<YouTubeStudyItem> =
        readableDatabase.rawQuery("SELECT id,kind,value,label FROM youtube_study_rules ORDER BY id DESC", null).use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        YouTubeStudyItem(
                            id = it.getLong(0),
                            kind = runCatching { YouTubeRuleKind.valueOf(it.getString(1)) }.getOrDefault(YouTubeRuleKind.CHANNEL),
                            value = it.getString(2),
                            label = it.getString(3)
                        )
                    )
                }
            }
        }

    @Synchronized
    private fun studyRulesLocked(): Boolean {
        val dbModes = modes()
        val pc = parentConfig()
        val parent = pc.toKidsPolicyConfig()
        val curActive = readActiveModeStateRaw()
        val activeStrict = curActive?.strict == true ||
            (curActive != null && !isStandaloneSessionId(curActive.modeId) &&
                dbModes.firstOrNull { it.id == curActive.modeId }?.strictMode == true)
        val now = LocalDateTime.now()
        return activeStrict || parent.kidsModeActive ||
            parent.schoolSchedule?.active(now) == true || parent.bedtimeSchedule?.active(now) == true ||
            dbModes.any { it.strictMode && it.isScheduledActive(now) }
    }

    fun addYouTubeItemAsync(item: YouTubeStudyItem) {
        ioScope.launch { addYouTubeItemSync(item) }
    }

    @Synchronized
    private fun addYouTubeItemSync(item: YouTubeStudyItem) {
        if (studyRulesLocked()) return
        if (youtubeItems().any { it.kind == item.kind && it.value == item.value }) return
        writableDatabase.insert(
            "youtube_study_rules",
            null,
            ContentValues().apply {
                put("kind", item.kind.name)
                put("value", item.value.trim().take(120))
                put("label", item.label.trim().ifBlank { item.value }.take(80))
                put("created_at", System.currentTimeMillis())
            }
        )
        emitSnapshot()
    }

    fun deleteYouTubeItemAsync(id: Long) {
        ioScope.launch {
            synchronized(this@Store) {
                if (studyRulesLocked()) return@synchronized
                writableDatabase.transaction {
                    update(
                        "tasks",
                        ContentValues().apply { put("source_rule_id", 0L) },
                        "source_rule_id=?",
                        arrayOf(id.toString())
                    )
                    delete("youtube_study_rules", "id=?", arrayOf(id.toString()))
                }
                emitSnapshot()
            }
        }
    }

    fun studyItemMetas(): Map<Long, StudyItemMeta> =
        readableDatabase.rawQuery(
            "SELECT id,subject_tag,favorite,last_opened_at,note FROM youtube_study_rules",
            null
        ).use {
            buildMap {
                while (it.moveToNext()) {
                    val id = it.getLong(0)
                    put(
                        id,
                        StudyItemMeta(
                            ruleId = id,
                            subjectTag = if (it.isNull(1)) "General" else it.getString(1).ifBlank { "General" },
                            favorite = !it.isNull(2) && it.getInt(2) == 1,
                            lastOpenedAtMs = if (it.isNull(3)) 0L else it.getLong(3),
                            note = if (it.isNull(4)) "" else it.getString(4)
                        )
                    )
                }
            }
        }

    fun updateYouTubeItemMetaAsync(
        id: Long,
        subjectTag: String? = null,
        favorite: Boolean? = null,
        note: String? = null,
        label: String? = null
    ) {
        ioScope.launch {
            synchronized(this@Store) {
                if (studyRulesLocked()) return@synchronized
                val cv = ContentValues()
                if (subjectTag != null) cv.put("subject_tag", subjectTag.trim().ifBlank { "General" }.take(60))
                if (favorite != null) cv.put("favorite", if (favorite) 1 else 0)
                if (note != null) cv.put("note", note.trim().take(500))
                if (label != null && label.isNotBlank()) cv.put("label", label.trim().take(80))
                if (cv.size() > 0) {
                    writableDatabase.update("youtube_study_rules", cv, "id=?", arrayOf(id.toString()))
                    emitSnapshot()
                }
            }
        }
    }

    fun markYouTubeItemOpenedAsync(id: Long) {
        ioScope.launch {
            synchronized(this@Store) {
                writableDatabase.update(
                    "youtube_study_rules",
                    ContentValues().apply { put("last_opened_at", System.currentTimeMillis()) },
                    "id=?",
                    arrayOf(id.toString())
                )
                emitSnapshot()
            }
        }
    }

    fun studyPreferences(): StudyPreferences =
        readableDatabase.rawQuery(
            "SELECT school_level,exams_csv,subjects_csv,preferred_lang,learning_goal,setup_done FROM study_preferences WHERE id=1",
            null
        ).use { c ->
            if (!c.moveToFirst()) StudyPreferences()
            else {
                fun parseCats(csv: String?): Set<StudyCategory> =
                    csv.orEmpty().split(',').mapNotNull { com.stillfocus.core.parseStudyCategoryToken(it) }.toSet()
                StudyPreferences(
                    schoolLevel = c.getString(0).orEmpty(),
                    examTracks = parseCats(c.getString(1)),
                    subjects = parseCats(c.getString(2)),
                    preferredLanguage = c.getString(3).orEmpty().ifBlank { "en" },
                    learningGoal = c.getString(4).orEmpty(),
                    setupDone = c.getInt(5) == 1
                )
            }
        }

    fun saveStudyPreferencesAsync(pref: StudyPreferences) {
        ioScope.launch {
            synchronized(this@Store) {
                writableDatabase.insertWithOnConflict(
                    "study_preferences",
                    null,
                    ContentValues().apply {
                        put("id", 1)
                        put("school_level", pref.schoolLevel.trim().take(60))
                        put("exams_csv", pref.examTracks.joinToString(",") { it.name })
                        put("subjects_csv", pref.subjects.joinToString(",") { it.name })
                        put("preferred_lang", pref.preferredLanguage.trim().ifBlank { "en" }.take(10))
                        put("learning_goal", pref.learningGoal.trim().take(120))
                        put("setup_done", if (pref.setupDone) 1 else 0)
                    },
                    SQLiteDatabase.CONFLICT_REPLACE
                )
                emitSnapshot()
            }
        }
    }

    fun sessionTemplates(): List<SessionTemplate> =
        readableDatabase.rawQuery(
            "SELECT id,name,mode_id,duration_min,kind,subject,strict,intention FROM session_templates ORDER BY rowid ASC",
            null
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        SessionTemplate(
                            id = c.getString(0),
                            name = c.getString(1),
                            modeId = c.getString(2),
                            durationMin = c.getInt(3),
                            kind = c.getString(4),
                            subject = c.getString(5),
                            strict = c.getInt(6) == 1,
                            intention = c.getString(7)
                        )
                    )
                }
            }
        }

    fun saveSessionTemplateAsync(template: SessionTemplate) {
        if (template.name.isBlank()) return
        ioScope.launch {
            synchronized(this@Store) {
                writableDatabase.insertWithOnConflict("session_templates", null, templateToValues(template), SQLiteDatabase.CONFLICT_REPLACE)
                emitSnapshot()
            }
        }
    }

    fun deleteSessionTemplateAsync(id: String) {
        ioScope.launch {
            synchronized(this@Store) {
                writableDatabase.delete("session_templates", "id=?", arrayOf(id))
                emitSnapshot()
            }
        }
    }

    fun recentBlockEvents(limit: Int = 200): List<BlockEvent> =
        readableDatabase.rawQuery(
            "SELECT id,ts,pkg,reason_code,mode_name FROM block_events ORDER BY ts DESC LIMIT ?",
            arrayOf(limit.coerceIn(1, 500).toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(BlockEvent(c.getLong(0), c.getLong(1), c.getString(2), c.getString(3), c.getString(4)))
                }
            }
        }

    fun recordBlockEventAsync(pkg: String, reasonCode: String, modeName: String?) {
        if (pkg.isBlank()) return
        ioScope.launch {
            recordBlockEventSync(pkg, reasonCode, modeName)
        }
    }

    @Synchronized
    private fun recordBlockEventSync(pkg: String, reasonCode: String, modeName: String?) {
        val now = System.currentTimeMillis()
        // Short 600ms guard catches parallel Accessibility callbacks inside one transition;
        // real episode deduplication lives in OverlayLifecycleController.shouldRecordRestrictionEpisode.
        val recentDup = readableDatabase.rawQuery(
            "SELECT ts,pkg,reason_code FROM block_events ORDER BY id DESC LIMIT 1",
            null
        ).use { c ->
            c.moveToFirst() &&
                (now - c.getLong(0)) in 0L until 600L &&
                c.getString(1) == pkg.take(120) &&
                c.getString(2) == reasonCode.take(64)
        }
        if (recentDup) return

        writableDatabase.transaction {
            insert(
                "block_events",
                null,
                ContentValues().apply {
                    put("ts", now)
                    put("pkg", pkg.take(120))
                    put("reason_code", reasonCode.take(64))
                    put("mode_name", modeName.orEmpty().take(60))
                }
            )
            execSQL("DELETE FROM block_events WHERE id NOT IN (SELECT id FROM block_events ORDER BY ts DESC LIMIT 500)")
        }
        val latestEvents = recentBlockEvents()
        _snapshot.value = _snapshot.value.copy(
            blockEvents = latestEvents,
            revision = _snapshot.value.revision + 1
        )
    }

    fun clearBlockEventsAsync() {
        ioScope.launch {
            synchronized(this@Store) {
                writableDatabase.delete("block_events", null, null)
                _snapshot.value = _snapshot.value.copy(
                    blockEvents = emptyList(),
                    revision = _snapshot.value.revision + 1
                )
            }
        }
    }

    fun setCustomOverlayMessageAsync(message: String) {
        prefs.edit { putString("custom_overlay_msg", message.trim().take(120)) }
        refreshSnapshotAsync()
    }

    fun setGentleBedtimeReminderAsync(enabled: Boolean) {
        prefs.edit { putBoolean("gentle_bedtime_reminder", enabled) }
        FocusScheduler.scheduleBedtimeReminder(appContext, enabled)
        refreshSnapshotAsync()
    }

    fun chapters(): List<ChapterItem> =
        readableDatabase.rawQuery("SELECT id,subject,title,completed,target_minutes FROM chapters ORDER BY completed, subject, id DESC", null).use {
            buildList {
                while (it.moveToNext()) {
                    add(ChapterItem(it.getLong(0), it.getString(1), it.getString(2), it.getInt(3) == 1, it.getInt(4)))
                }
            }
        }

    fun addChapterAsync(subject: String, title: String, targetMinutes: Int = 45) {
        if (title.isBlank()) return
        ioScope.launch {
            synchronized(this@Store) {
                writableDatabase.insert(
                    "chapters",
                    null,
                    ContentValues().apply {
                        put("subject", subject.trim().ifBlank { "General" }.take(60))
                        put("title", title.trim().take(100))
                        put("completed", 0)
                        put("target_minutes", targetMinutes.coerceIn(10, 300))
                    }
                )
                emitSnapshot()
            }
        }
    }

    fun toggleChapterAsync(id: Long, completed: Boolean) {
        ioScope.launch {
            synchronized(this@Store) {
                writableDatabase.update(
                    "chapters",
                    ContentValues().apply { put("completed", if (completed) 1 else 0) },
                    "id=?",
                    arrayOf(id.toString())
                )
                emitSnapshot()
            }
        }
    }

    fun deleteChapterAsync(id: Long) {
        ioScope.launch {
            synchronized(this@Store) {
                writableDatabase.delete("chapters", "id=?", arrayOf(id.toString()))
                emitSnapshot()
            }
        }
    }

    fun enabledBrowserCategories(): Set<DomainCategory> =
        readableDatabase.rawQuery("SELECT category FROM browser_categories WHERE enabled=1", null).use {
            buildSet {
                while (it.moveToNext()) {
                    runCatching { DomainCategory.valueOf(it.getString(0)) }.getOrNull()?.let { add(it) }
                }
            }
        }

    fun setBrowserCategoryAsync(cat: DomainCategory, enabled: Boolean) {
        ioScope.launch {
            synchronized(this@Store) {
                writableDatabase.insertWithOnConflict(
                    "browser_categories",
                    null,
                    ContentValues().apply {
                        put("category", cat.name)
                        put("enabled", if (enabled) 1 else 0)
                    },
                    SQLiteDatabase.CONFLICT_REPLACE
                )
                emitSnapshot()
            }
        }
    }

    fun rules(): List<Rule> =
        readableDatabase.rawQuery("SELECT pkg,lim,blocked,pause FROM rules ORDER BY pkg", null).use {
            buildList {
                while (it.moveToNext()) {
                    add(Rule(it.getString(0), it.getInt(1), it.getInt(2) == 1, it.getInt(3) == 1))
                }
            }
        }

    fun rule(pkg: String, limit: Int?, blocked: Boolean = true, pause: Boolean = false) {
        ioScope.launch { ruleSync(pkg, limit, blocked, pause) }
    }

    @Synchronized
    private fun ruleSync(pkg: String, limit: Int?, blocked: Boolean, pause: Boolean) {
        if (limit == null || (!blocked && limit <= 0 && !pause)) {
            writableDatabase.delete("rules", "pkg=?", arrayOf(pkg))
        } else {
            writableDatabase.insertWithOnConflict(
                "rules",
                null,
                ContentValues().apply {
                    put("pkg", pkg)
                    put("lim", limit.coerceIn(0, 1440))
                    put("blocked", if (blocked) 1 else 0)
                    put("pause", if (pause) 1 else 0)
                },
                SQLiteDatabase.CONFLICT_REPLACE
            )
        }
        emitSnapshot()
    }

    fun plans(): List<Plan> =
        readableDatabase.rawQuery("SELECT * FROM plans ORDER BY start", null).use {
            buildList { while (it.moveToNext()) add(Plan(it.getLong(0), it.getInt(1), it.getInt(2), it.getInt(3))) }
        }

    fun addPlan(start: Int, end: Int, days: Int) {
        ioScope.launch { addPlanSync(start, end, days) }
    }

    @Synchronized
    private fun addPlanSync(start: Int, end: Int, days: Int) {
        if (start in 0..1439 && end in 0..1439 && start != end && days in 1..127) {
            writableDatabase.insert(
                "plans",
                null,
                ContentValues().apply {
                    put("start", start)
                    put("end", end)
                    put("days", days)
                }
            )
            emitSnapshot()
        }
    }

    fun deletePlan(id: Long) {
        ioScope.launch { deletePlanSync(id) }
    }

    @Synchronized
    private fun deletePlanSync(id: Long) {
        writableDatabase.delete("plans", "id=?", arrayOf(id.toString()))
        emitSnapshot()
    }

    fun scheduleActive(now: LocalDateTime = LocalDateTime.now()): Boolean =
        plans().any { p ->
            val daySet = daysFromMask(p.days)
            Schedule(p.start, p.end, daySet).active(now)
        }

    fun tasks(): List<Task> =
        readableDatabase.rawQuery("SELECT id,title,done,subject,priority,source_rule_id FROM tasks ORDER BY done, priority DESC, id DESC", null).use {
            buildList {
                while (it.moveToNext()) {
                    add(Task(it.getLong(0), it.getString(1), it.getInt(2) == 1, it.getString(3), it.getInt(4), if (it.isNull(5)) 0L else it.getLong(5)))
                }
            }
        }

    fun addTask(title: String, subject: String = "General", priority: Int = 1, sourceRuleId: Long = 0L) {
        ioScope.launch { addTaskSync(title, subject, priority, sourceRuleId) }
    }

    @Synchronized
    private fun addTaskSync(title: String, subject: String, priority: Int, sourceRuleId: Long = 0L) {
        if (title.isNotBlank()) {
            writableDatabase.insert(
                "tasks",
                null,
                ContentValues().apply {
                    put("title", title.trim().take(150))
                    put("subject", subject.trim().ifBlank { "General" }.take(60))
                    put("priority", priority.coerceIn(0, 2))
                    put("source_rule_id", sourceRuleId.coerceAtLeast(0L))
                }
            )
            emitSnapshot()
        }
    }

    fun taskDone(id: Long, done: Boolean) {
        ioScope.launch { taskDoneSync(id, done) }
    }

    @Synchronized
    private fun taskDoneSync(id: Long, done: Boolean) {
        writableDatabase.update(
            "tasks",
            ContentValues().apply { put("done", if (done) 1 else 0) },
            "id=?",
            arrayOf(id.toString())
        )
        emitSnapshot()
    }

    fun deleteTask(id: Long) {
        ioScope.launch { deleteTaskSync(id) }
    }

    @Synchronized
    private fun deleteTaskSync(id: Long) {
        writableDatabase.delete("tasks", "id=?", arrayOf(id.toString()))
        emitSnapshot()
    }

    fun subjects(): List<String> =
        readableDatabase.rawQuery("SELECT name FROM subjects ORDER BY name", null).use {
            buildList { while (it.moveToNext()) add(it.getString(0)) }
        }

    fun addSubject(s: String, onAdded: ((String) -> Unit)? = null) {
        val trimmed = s.trim().take(60)
        if (trimmed.isBlank()) return
        ioScope.launch {
            val saved = addSubjectSync(trimmed)
            if (saved != null) onAdded?.invoke(saved)
        }
    }

    @Synchronized
    private fun addSubjectSync(clean: String): String? {
        if (clean.isBlank()) return null
        writableDatabase.insertWithOnConflict(
            "subjects",
            null,
            ContentValues().apply { put("name", clean) },
            SQLiteDatabase.CONFLICT_IGNORE
        )
        emitSnapshot()
        return clean
    }

    fun deleteSubject(s: String) {
        ioScope.launch { deleteSubjectSync(s) }
    }

    @Synchronized
    private fun deleteSubjectSync(s: String) {
        if (s != "General") {
            writableDatabase.delete("subjects", "name=?", arrayOf(s))
            emitSnapshot()
        }
    }

    fun exams(): List<ExamItem> =
        readableDatabase.rawQuery("SELECT id,title,subject,exam_date FROM exams ORDER BY exam_date ASC", null).use {
            buildList {
                while (it.moveToNext()) {
                    add(ExamItem(it.getLong(0), it.getString(1), it.getString(2), it.getString(3)))
                }
            }
        }

    fun addExam(title: String, subject: String, examDate: String) {
        ioScope.launch { addExamSync(title, subject, examDate) }
    }

    @Synchronized
    private fun addExamSync(title: String, subject: String, examDate: String) {
        if (title.isNotBlank() && runCatching { LocalDate.parse(examDate) }.isSuccess) {
            writableDatabase.insert(
                "exams",
                null,
                ContentValues().apply {
                    put("title", title.trim().take(80))
                    put("subject", subject.trim().ifBlank { "General" }.take(60))
                    put("exam_date", examDate)
                }
            )
            emitSnapshot()
        }
    }

    fun deleteExam(id: Long) {
        ioScope.launch { deleteExamSync(id) }
    }

    @Synchronized
    private fun deleteExamSync(id: Long) {
        writableDatabase.delete("exams", "id=?", arrayOf(id.toString()))
        emitSnapshot()
    }

    fun unlockedAchievements(): Set<String> =
        readableDatabase.rawQuery("SELECT id FROM unlocked_achievements", null).use {
            buildSet { while (it.moveToNext()) add(it.getString(0)) }
        }

    fun usageHistoryForDays(days: Int): Map<String, Long> {
        val cutoff = LocalDate.now().minusDays((days - 1).coerceAtLeast(0).toLong()).toString()
        val result = LinkedHashMap<String, Long>()
        readableDatabase.rawQuery(
            "SELECT pkg, SUM(ms) FROM usage_daily WHERE day>=? GROUP BY pkg ORDER BY SUM(ms) DESC",
            arrayOf(cutoff)
        ).use {
            while (it.moveToNext()) {
                result[it.getString(0)] = it.getLong(1)
            }
        }
        return result
    }

    fun previewLocalBackupJson(jsonStr: String): BackupPreview? {
        val p = LocalBackupCodec.preview(jsonStr) ?: return null
        return BackupPreview(
            schema = p.schema,
            exportedAt = p.exportedAt,
            subjectsCount = p.subjectsCount,
            tasksCount = p.tasksCount,
            chaptersCount = p.chaptersCount,
            examsCount = p.examsCount,
            plansCount = p.plansCount,
            customModesCount = p.customModesCount,
            rulesCount = p.rulesCount,
            youtubeRulesCount = p.youtubeRulesCount,
            historyCount = p.historyCount,
            includesParentConfig = p.includesParentConfig
        )
    }

    /**
     * Exports all non-secret user study, mode, history, achievement, category, and non-credential
     * parent schedule/app settings via [LocalBackupCodec] (Schema 6). Never exports PIN hashes,
     * recovery codes, install bearer tokens, or Keystore keys.
     */
    @Synchronized
    fun exportLocalBackupJson(): String {
        val snap = _snapshot.value
        val ytById = snap.youtubeItems.associateBy { it.id }
        val payload = LocalBackupCodec.ParsedBackup(
            schema = LocalBackupCodec.CURRENT_SCHEMA,
            exportedAt = System.currentTimeMillis(),
            subjects = snap.subjects,
            youtubeItems = snap.youtubeItems.map { y ->
                val meta = snap.studyItemMetas[y.id]
                LocalBackupCodec.BackupYouTubeRecord(
                    kind = y.kind.name,
                    value = y.value,
                    label = y.label,
                    subjectTag = meta?.subjectTag ?: "General",
                    favorite = meta?.favorite == true,
                    lastOpenedAt = meta?.lastOpenedAtMs ?: 0L,
                    note = meta?.note.orEmpty()
                )
            },
            tasks = snap.tasks.map { t ->
                val linkedRule = ytById[t.sourceRuleId]
                LocalBackupCodec.BackupTaskRecord(
                    title = t.title,
                    done = t.done,
                    subject = t.subject,
                    priority = t.priority,
                    sourceRuleId = t.sourceRuleId,
                    sourceRuleKind = linkedRule?.kind?.name.orEmpty(),
                    sourceRuleValue = linkedRule?.value.orEmpty()
                )
            },
            chapters = snap.chapters.map { c ->
                LocalBackupCodec.BackupChapterRecord(c.subject, c.title, c.completed, c.targetMinutes)
            },
            exams = snap.exams.map { e ->
                LocalBackupCodec.BackupExamRecord(e.title, e.subject, e.examDate)
            },
            plans = snap.plans.map { p ->
                LocalBackupCodec.BackupPlanRecord(p.start, p.end, p.days)
            },
            rules = snap.rules.map { r ->
                LocalBackupCodec.BackupRuleRecord(r.pkg, r.limit, r.blocked, r.pause)
            },
            browserCategories = snap.enabledBrowserCategories.toList(),
            modes = snap.modes,
            history = snap.history.map { s ->
                LocalBackupCodec.BackupSessionRecord(
                    start = s.start,
                    duration = s.duration,
                    subject = s.subject,
                    strict = s.strict,
                    kind = s.kind,
                    finished = s.finished ?: s.start,
                    actual = s.actual,
                    intention = s.intention
                )
            },
            achievements = snap.unlockedAchievements.toList(),
            studyPreferences = snap.studyPreferences,
            sessionTemplates = snap.sessionTemplates,
            parentConfig = LocalBackupCodec.BackupParentConfigRecord(
                approvedApps = snap.parentConfig.approvedApps,
                appLimitsMin = snap.parentConfig.appLimitsMin,
                schoolStartMin = snap.parentConfig.schoolStartMin,
                schoolEndMin = snap.parentConfig.schoolEndMin,
                schoolDaysMask = snap.parentConfig.schoolDaysMask,
                schoolEnabled = snap.parentConfig.schoolEnabled,
                bedtimeStartMin = snap.parentConfig.bedtimeStartMin,
                bedtimeEndMin = snap.parentConfig.bedtimeEndMin,
                bedtimeDaysMask = snap.parentConfig.bedtimeDaysMask,
                bedtimeEnabled = snap.parentConfig.bedtimeEnabled,
                restrictBrowser = snap.parentConfig.restrictBrowser,
                safeBrowsing = snap.parentConfig.safeBrowsing,
                allowYouTubeKids = snap.parentConfig.allowYouTubeKids,
                youtubeKidsGuidedDone = snap.parentConfig.youtubeKidsGuidedDone
            ),
            preferences = LocalBackupCodec.BackupPreferencesRecord(
                hasGoal = true,
                goal = snap.dailyGoalMin,
                hasShorts = true,
                shorts = snap.legacyShortsEnabled,
                hasDomains = true,
                domains = snap.legacyDomains.joinToString(","),
                hasAllowlistMode = true,
                allowlistMode = snap.legacyAllowlistMode,
                hasYtBlockHome = true,
                ytBlockHome = snap.ytBlockHome,
                hasYtBlockComments = true,
                ytBlockComments = snap.ytBlockComments,
                hasFloatingTimer = true,
                floatingTimer = snap.floatingTimerEnabled,
                hasDndAuto = true,
                dndAuto = snap.autoDndEnabled,
                hasAppearanceMode = true,
                appearanceMode = snap.appearanceMode.storageKey,
                hasCustomOverlayMsg = true,
                customOverlayMsg = snap.customOverlayMessage,
                hasGentleBedtimeReminder = true,
                gentleBedtimeReminder = snap.gentleBedtimeReminder
            )
        )
        return LocalBackupCodec.encode(payload)
    }

    @Synchronized
    fun importLocalBackupJson(
        jsonStr: String,
        importMode: BackupImportMode = BackupImportMode.MERGE,
        applyParentConfig: Boolean = false
    ): Boolean = runCatching {
        if (studyRulesLocked() || !canEditTimedBlocks()) return@runCatching false
        if (LocalBackupCodec.containsForbiddenSecrets(jsonStr)) return@runCatching false
        val parsed = LocalBackupCodec.parse(jsonStr) ?: return@runCatching false

        writableDatabase.transaction {
            if (importMode == BackupImportMode.REPLACE) {
                listOf("subjects", "tasks", "chapters", "exams", "plans", "rules", "mode_preset_state", "youtube_study_rules", "browser_categories", "unlocked_achievements", "session_templates").forEach {
                    delete(it, null, null)
                }
                execSQL("INSERT OR IGNORE INTO subjects VALUES ('General')")
                delete("sessions", "finished IS NOT NULL", null)
                delete("modes", null, null)
                seedModesIfEmpty(this)
                execSQL("UPDATE study_preferences SET school_level='', exams_csv='', subjects_csv='', preferred_lang='en', learning_goal='', setup_done=0 WHERE id=1")
                seedTemplatesIfEmpty(this)
            }

            fun existsRow(sql: String, args: Array<String>): Boolean =
                rawQuery(sql, args).use { it.moveToFirst() }

            parsed.subjects.forEach { s ->
                insertWithOnConflict("subjects", null, ContentValues().apply { put("name", s) }, SQLiteDatabase.CONFLICT_IGNORE)
            }
            parsed.youtubeItems.forEach { item ->
                if (!existsRow("SELECT 1 FROM youtube_study_rules WHERE kind=? AND value=? LIMIT 1", arrayOf(item.kind, item.value))) {
                    insert("youtube_study_rules", null, ContentValues().apply {
                        put("kind", item.kind)
                        put("value", item.value)
                        put("label", item.label)
                        put("created_at", System.currentTimeMillis())
                        put("subject_tag", item.subjectTag)
                        put("favorite", if (item.favorite) 1 else 0)
                        put("last_opened_at", item.lastOpenedAt)
                        put("note", item.note)
                    })
                }
            }
            val importedYtIdByKey = HashMap<Pair<String, String>, Long>()
            rawQuery("SELECT id,kind,value FROM youtube_study_rules", null).use { c ->
                while (c.moveToNext()) {
                    importedYtIdByKey[c.getString(1) to c.getString(2)] = c.getLong(0)
                }
            }
            parsed.tasks.forEach { t ->
                if (!existsRow("SELECT 1 FROM tasks WHERE title=? AND subject=? LIMIT 1", arrayOf(t.title, t.subject))) {
                    val mappedRuleId = LocalBackupCodec.resolveTaskRuleId(t, importedYtIdByKey)
                    insert("tasks", null, ContentValues().apply {
                        put("title", t.title)
                        put("done", if (t.done) 1 else 0)
                        put("subject", t.subject)
                        put("priority", t.priority)
                        put("source_rule_id", mappedRuleId)
                    })
                }
            }
            parsed.chapters.forEach { c ->
                if (!existsRow("SELECT 1 FROM chapters WHERE title=? AND subject=? LIMIT 1", arrayOf(c.title, c.subject))) {
                    insert("chapters", null, ContentValues().apply {
                        put("subject", c.subject)
                        put("title", c.title)
                        put("completed", if (c.completed) 1 else 0)
                        put("target_minutes", c.targetMinutes)
                    })
                }
            }
            parsed.exams.forEach { e ->
                if (runCatching { LocalDate.parse(e.examDate) }.isSuccess &&
                    !existsRow("SELECT 1 FROM exams WHERE title=? AND subject=? AND exam_date=? LIMIT 1", arrayOf(e.title, e.subject, e.examDate))
                ) {
                    insert("exams", null, ContentValues().apply {
                        put("title", e.title)
                        put("subject", e.subject)
                        put("exam_date", e.examDate)
                    })
                }
            }
            parsed.plans.forEach { p ->
                if (!existsRow("SELECT 1 FROM plans WHERE start=? AND end=? AND days=? LIMIT 1", arrayOf(p.start.toString(), p.end.toString(), p.days.toString()))) {
                    insert("plans", null, ContentValues().apply {
                        put("start", p.start)
                        put("end", p.end)
                        put("days", p.days)
                    })
                }
            }
            parsed.rules.forEach { r ->
                insertWithOnConflict("rules", null, ContentValues().apply {
                    put("pkg", r.pkg)
                    put("lim", r.limit)
                    put("blocked", if (r.blocked) 1 else 0)
                    put("pause", if (r.pause) 1 else 0)
                }, SQLiteDatabase.CONFLICT_REPLACE)
            }
            parsed.browserCategories.forEach { cat ->
                insertWithOnConflict("browser_categories", null, ContentValues().apply {
                    put("category", cat.name)
                    put("enabled", 1)
                }, SQLiteDatabase.CONFLICT_REPLACE)
            }
            val defaultsById = ModeCatalog.defaultModes().associateBy { it.id }
            parsed.modes.forEach { rawMode ->
                val existsLocally = existsRow("SELECT 1 FROM modes WHERE id=? LIMIT 1", arrayOf(rawMode.id))
                if (importMode == BackupImportMode.REPLACE || !existsLocally) {
                    val keepSchedule = importMode == BackupImportMode.REPLACE || rawMode.id.startsWith("custom_")
                    val mode = rawMode.copy(
                        scheduleEnabled = rawMode.scheduleEnabled && keepSchedule
                    ).sanitizeForSave()
                    upsertModePreservingOrderLocked(this, mode)
                    if (!mode.id.startsWith("custom_") && !mode.futureScoped) {
                        defaultsById[mode.id]?.let { def ->
                            val migratedState = PresetSyncEngine.deriveStateForLegacyMigration(mode, def)
                            insertWithOnConflict(
                                "mode_preset_state",
                                null,
                                presetStateToValues(migratedState),
                                SQLiteDatabase.CONFLICT_REPLACE
                            )
                        }
                    }
                }
            }
            parsed.history.forEach { h ->
                if (!existsRow("SELECT 1 FROM sessions WHERE start=? AND duration=? AND kind=? LIMIT 1", arrayOf(h.start.toString(), h.duration.toString(), h.kind))) {
                    insert("sessions", null, ContentValues().apply {
                        put("start", h.start)
                        put("elapsed", 0L)
                        put("duration", h.duration)
                        put("boot", -1)
                        put("subject", h.subject)
                        put("strict", if (h.strict) 1 else 0)
                        put("premium", 0)
                        put("kind", h.kind)
                        put("finished", h.finished)
                        put("actual", h.actual)
                        put("intention", h.intention)
                    })
                }
            }
            val now = System.currentTimeMillis()
            parsed.achievements.forEach { id ->
                insertWithOnConflict("unlocked_achievements", null, ContentValues().apply {
                    put("id", id)
                    put("unlocked_at", now)
                }, SQLiteDatabase.CONFLICT_IGNORE)
            }
            parsed.studyPreferences?.let { sp ->
                insertWithOnConflict(
                    "study_preferences",
                    null,
                    ContentValues().apply {
                        put("id", 1)
                        put("school_level", sp.schoolLevel)
                        put("exams_csv", sp.examTracks.joinToString(",") { it.name })
                        put("subjects_csv", sp.subjects.joinToString(",") { it.name })
                        put("preferred_lang", sp.preferredLanguage)
                        put("learning_goal", sp.learningGoal)
                        put("setup_done", if (sp.setupDone) 1 else 0)
                    },
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            parsed.sessionTemplates?.let { tplList ->
                if (importMode == BackupImportMode.REPLACE) {
                    delete("session_templates", null, null)
                }
                tplList.forEach { tpl ->
                    insertWithOnConflict(
                        "session_templates",
                        null,
                        templateToValues(tpl),
                        if (importMode == BackupImportMode.REPLACE) SQLiteDatabase.CONFLICT_REPLACE else SQLiteDatabase.CONFLICT_IGNORE
                    )
                }
                seedTemplatesIfEmpty(this)
            }
            if (applyParentConfig) {
                parsed.parentConfig?.let { pc ->
                    val cur = parentConfig()
                    val isReplace = importMode == BackupImportMode.REPLACE
                    val mergedApproved = if (isReplace) pc.approvedApps else cur.approvedApps
                    val mergedLimits = if (isReplace) pc.appLimitsMin else (pc.appLimitsMin + cur.appLimitsMin)
                    val nextSchoolEnabled = if (isReplace) pc.schoolEnabled else cur.schoolEnabled
                    val nextBedtimeEnabled = if (isReplace) pc.bedtimeEnabled else cur.bedtimeEnabled
                    val nextRestrictBrowser = if (isReplace) pc.restrictBrowser else (cur.restrictBrowser || pc.restrictBrowser)
                    val nextSafeBrowsing = if (isReplace) pc.safeBrowsing else (cur.safeBrowsing || pc.safeBrowsing)
                    val nextAllowYtKids = if (isReplace) pc.allowYouTubeKids else (cur.allowYouTubeKids && pc.allowYouTubeKids)
                    val nextYtKidsGuided = if (isReplace) pc.youtubeKidsGuidedDone else (cur.youtubeKidsGuidedDone && pc.youtubeKidsGuidedDone)
                    insertWithOnConflict("parent_config", null, ContentValues().apply {
                        put("id", 1)
                        put("age_context", cur.ageContext.name)
                        // Never silently activate locked Kids Mode from an imported file
                        put("kids_active", if (cur.kidsModeActive) 1 else 0)
                        put("approved_apps_csv", setToCsv(mergedApproved))
                        put("limits_json", intMapToJson(mergedLimits))
                        put("school_start", if (isReplace) pc.schoolStartMin else cur.schoolStartMin)
                        put("school_end", if (isReplace) pc.schoolEndMin else cur.schoolEndMin)
                        put("school_days", if (isReplace) pc.schoolDaysMask else cur.schoolDaysMask)
                        put("school_enabled", if (nextSchoolEnabled) 1 else 0)
                        put("bedtime_start", if (isReplace) pc.bedtimeStartMin else cur.bedtimeStartMin)
                        put("bedtime_end", if (isReplace) pc.bedtimeEndMin else cur.bedtimeEndMin)
                        put("bedtime_days", if (isReplace) pc.bedtimeDaysMask else cur.bedtimeDaysMask)
                        put("bedtime_enabled", if (nextBedtimeEnabled) 1 else 0)
                        put("restrict_browser", if (nextRestrictBrowser) 1 else 0)
                        put("safe_browsing", if (nextSafeBrowsing) 1 else 0)
                        put("allow_yt_kids", if (nextAllowYtKids) 1 else 0)
                        put("yt_kids_guided", if (nextYtKidsGuided) 1 else 0)
                        put("biometric_enabled", if (cur.biometricEnabled) 1 else 0)
                    }, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }
        }
        parsed.preferences?.let { p ->
            prefs.edit(commit = true) {
                if (p.hasGoal) putInt("goal", p.goal)
                if (p.hasShorts) putBoolean("shorts", p.shorts)
                if (p.hasDomains) putString("domains", p.domains)
                if (p.hasAllowlistMode) putBoolean("allowlist_mode", p.allowlistMode)
                if (p.hasYtBlockHome) putBoolean("yt_block_home", p.ytBlockHome)
                if (p.hasYtBlockComments) putBoolean("yt_block_comments", p.ytBlockComments)
                if (p.hasFloatingTimer) putBoolean("floating_timer", p.floatingTimer)
                if (p.hasDndAuto) putBoolean("dnd_auto", p.dndAuto)
                if (p.hasAppearanceMode) {
                    AppearanceMode.fromStorageKey(p.appearanceMode)?.let { mode ->
                        putString("appearance_mode", mode.storageKey)
                        when (mode) {
                            AppearanceMode.SYSTEM -> remove("dark")
                            AppearanceMode.LIGHT -> putBoolean("dark", false)
                            AppearanceMode.DARK -> putBoolean("dark", true)
                        }
                    }
                }
                if (p.hasCustomOverlayMsg) {
                    putString("custom_overlay_msg", p.customOverlayMsg)
                }
                if (p.hasGentleBedtimeReminder) {
                    putBoolean("gentle_bedtime_reminder", p.gentleBedtimeReminder)
                    FocusScheduler.scheduleBedtimeReminder(appContext, p.gentleBedtimeReminder)
                }
            }
        }
        emitSnapshot()
        true
    }.getOrDefault(false)

    // Durable pending spend intent tracking for crash-safe credit recovery
    @Synchronized
    fun createPendingSpend(requestId: String, minutes: Int, subject: String, strict: Boolean, kind: String = "focus") {
        val now = System.currentTimeMillis()
        writableDatabase.insertWithOnConflict(
            "pending_spends",
            null,
            ContentValues().apply {
                put("request_id", requestId)
                put("minutes", minutes)
                put("subject", subject)
                put("strict", if (strict) 1 else 0)
                put("kind", kind)
                put("state", PendingSpend.STATE_PENDING_DEBIT)
                put("created_at", now)
                put("updated_at", now)
            },
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    @Synchronized
    fun updatePendingSpendState(requestId: String, state: String, errorMsg: String? = null) {
        writableDatabase.update(
            "pending_spends",
            ContentValues().apply {
                put("state", state)
                put("updated_at", System.currentTimeMillis())
                if (errorMsg != null) put("error_msg", errorMsg) else putNull("error_msg")
            },
            "request_id=?",
            arrayOf(requestId)
        )
    }

    fun unresolvedPendingSpends(): List<PendingSpend> =
        readableDatabase.rawQuery(
            "SELECT request_id,minutes,subject,strict,kind,state,created_at,updated_at,error_msg FROM pending_spends WHERE state IN (?,?) ORDER BY created_at ASC",
            arrayOf(PendingSpend.STATE_PENDING_DEBIT, PendingSpend.STATE_DEBITED)
        ).use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        PendingSpend(
                            requestId = it.getString(0),
                            minutes = it.getInt(1),
                            subject = it.getString(2),
                            strict = it.getInt(3) == 1,
                            kind = it.getString(4),
                            state = it.getString(5),
                            createdAt = it.getLong(6),
                            updatedAt = it.getLong(7),
                            errorMsg = if (it.isNull(8)) null else it.getString(8)
                        )
                    )
                }
            }
        }

    @Synchronized
    fun clear() {
        writableDatabase.transaction {
            listOf(
                "sessions",
                "rules",
                "plans",
                "tasks",
                "subjects",
                "exams",
                "pending_spends",
                "usage_daily",
                "unlocked_achievements",
                "modes",
                "mode_preset_state",
                "active_mode",
                "youtube_study_rules",
                "chapters",
                "browser_categories",
                "study_preferences",
                "session_templates",
                "block_events"
            ).forEach { delete(it, null, null) }
            execSQL("INSERT INTO subjects VALUES ('General')")
            execSQL("INSERT OR IGNORE INTO study_preferences(id) VALUES (1)")
            seedModesIfEmpty(this)
            seedTemplatesIfEmpty(this)
            delete("parent_config", null, null)
            ensureParentConfigRow(this)
        }
        parentExceptionsByPkg.clear()
        vault.clear()
        prefs.edit { clear() }
        emitSnapshot()
    }

    private fun modeToValues(
        m: ModeConfig,
        orderOverride: Int? = null,
        includeDisplayOrder: Boolean = true
    ) = ContentValues().apply {
        put("id", m.id)
        put("template_key", m.templateKey)
        put("name", m.name)
        put("icon_key", m.iconKey)
        put("color_hex", m.colorHex)
        put("category", m.category.name)
        put("duration_min", m.durationMin)
        put("allowlist", if (m.allowlistMode) 1 else 0)
        put("apps_csv", setToCsv(m.apps))
        put("limits_json", intMapToJson(m.appLimitsMin))
        put("launches_json", intMapToJson(m.appLaunchLimits))
        put("block_shorts", if (m.blockShorts) 1 else 0)
        put("block_reels", if (m.blockReels) 1 else 0)
        put("block_unsafe", if (m.blockUnsafeDomains) 1 else 0)
        put("yt_study", if (m.youtubeStudyOnly) 1 else 0)
        put("browser_allow", if (m.browserAllowlistMode) 1 else 0)
        put("domains_csv", setToCsv(m.domains))
        put("strict", if (m.strictMode) 1 else 0)
        put("allow_emergency", if (m.allowEmergency) 1 else 0)
        put("allow_pause_resume", if (m.allowPauseResume) 1 else 0)
        put("pause_apps_csv", setToCsv(m.mindfulPauseApps))
        put("dnd", if (m.dndSuggested) 1 else 0)
        put("sched_start", m.scheduleStartMin)
        put("sched_end", m.scheduleEndMin)
        put("sched_days", maskFromDays(m.scheduleDays))
        put("sched_enabled", if (m.scheduleEnabled) 1 else 0)
        put("favorite", if (m.favorite) 1 else 0)
        put("enabled", if (m.enabled) 1 else 0)
        put("future_scoped", if (m.futureScoped) 1 else 0)
        put("kids_pin_exit", if (m.requiresKidsPinToExit) 1 else 0)
        if (includeDisplayOrder) {
            val resolved = orderOverride ?: if (m.displayOrder >= 0) m.displayOrder else ModeCatalog.defaultOrderFor(m.id)
            put("display_order", resolved)
        }
    }

    fun readTimedAppBlock(): TimedAppBlock? {
        val pkgs = csvToSet(prefs.getString("timed_block_pkgs", ""))
        if (pkgs.isEmpty()) return null
        val untilStopped = prefs.getBoolean("timed_block_until_stopped", false)
        val updatedWall = prefs.getLong("timed_block_updated_wall", 0L)
        val clock = if (untilStopped) {
            null
        } else {
            val durMs = prefs.getLong("timed_block_duration_ms", 0L)
            if (durMs <= 0L) return null
            FocusClock(
                startWall = prefs.getLong("timed_block_start_wall", 0L),
                startElapsed = prefs.getLong("timed_block_start_elapsed", 0L),
                durationMs = durMs,
                bootCount = prefs.getInt("timed_block_boot", -1)
            )
        }
        val block = TimedAppBlock(pkgs, clock, updatedWall)
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val boot = bootCount(appContext)
        return block.takeIf { it.isActive(nowWall, nowElapsed, boot) }
    }

    fun canEditTimedBlocks(pc: ParentConfig = parentConfig()): Boolean {
        val nowLocal = LocalDateTime.now()
        val kidsLocked = pc.toKidsPolicyConfig().let { kp ->
            kp.kidsModeActive || kp.schoolSchedule?.active(nowLocal) == true || kp.bedtimeSchedule?.active(nowLocal) == true
        }
        return !kidsLocked
    }

    fun readFocusBlockSelection(): Set<String> =
        csvToSet(prefs.getString("focus_block_selection", ""))

    fun setFocusBlockSelectionAsync(packages: Set<String>, onResult: ((Boolean) -> Unit)? = null) {
        ioScope.launch {
            val safe = protectedPackages(appContext)
            val clean = packages.map { it.trim() }.filter { it.isNotBlank() && it !in safe && it != appContext.packageName }.toSet()
            val committed = prefs.edit().putString("focus_block_selection", setToCsv(clean)).commit()
            if (committed) emitSnapshot()
            if (onResult != null) kotlinx.coroutines.withContext(Dispatchers.Main) { onResult(committed) }
        }
    }

    fun setTimedAppBlockAsync(
        packages: Set<String>,
        durationMinutes: Int?,
        caregiverAuthenticated: Boolean = false,
        onResult: ((Boolean) -> Unit)? = null
    ) {
        ioScope.launch {
            val res = setTimedAppBlockSync(packages, durationMinutes, caregiverAuthenticated)
            if (onResult != null) kotlinx.coroutines.withContext(Dispatchers.Main) { onResult(res) }
        }
    }

    @Synchronized
    fun setTimedAppBlockSync(
        packages: Set<String>,
        durationMinutes: Int?,
        caregiverAuthenticated: Boolean = false
    ): Boolean {
        if (!canEditTimedBlocks() && !caregiverAuthenticated) return false
        val safe = protectedPackages(appContext)
        val requested = packages.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val clean = requested.filter { it !in safe && it != appContext.packageName }.toSet()
        if (clean.isEmpty() || clean != requested) return false
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val boot = bootCount(appContext)
        val untilStopped = durationMinutes == null
        val durMs = (durationMinutes ?: 0).coerceIn(1, 1440) * MINUTE_MS
        val committed = prefs.edit().apply {
            putString("focus_block_selection", setToCsv(clean))
            putString("timed_block_pkgs", setToCsv(clean))
            putBoolean("timed_block_until_stopped", untilStopped)
            putLong("timed_block_updated_wall", nowWall)
            if (untilStopped) {
                remove("timed_block_start_wall")
                remove("timed_block_start_elapsed")
                remove("timed_block_duration_ms")
                remove("timed_block_boot")
            } else {
                putLong("timed_block_start_wall", nowWall)
                putLong("timed_block_start_elapsed", nowElapsed)
                putLong("timed_block_duration_ms", durMs)
                putInt("timed_block_boot", boot)
            }
        }.commit()
        emitSnapshot()
        return committed
    }

    fun clearTimedAppBlockAsync(caregiverAuthenticated: Boolean = false, onResult: ((Boolean) -> Unit)? = null) {
        ioScope.launch {
            val res = clearTimedAppBlockSync(caregiverAuthenticated)
            if (onResult != null) kotlinx.coroutines.withContext(Dispatchers.Main) { onResult(res) }
        }
    }

    @Synchronized
    fun clearTimedAppBlockSync(caregiverAuthenticated: Boolean = false): Boolean {
        if (!canEditTimedBlocks() && !caregiverAuthenticated) return false
        val committed = prefs.edit().apply {
            remove("timed_block_pkgs")
            remove("timed_block_until_stopped")
            remove("timed_block_updated_wall")
            remove("timed_block_start_wall")
            remove("timed_block_start_elapsed")
            remove("timed_block_duration_ms")
            remove("timed_block_boot")
        }.commit()
        emitSnapshot()
        return committed
    }

    private fun presetStateToValues(s: ModePresetState) = ContentValues().apply {
        put("mode_id", s.modeId)
        put("applied_version", s.appliedVersion)
        put("customized", if (s.customized) 1 else 0)
        put("dismissed_version", s.dismissedVersion)
        put("excluded_apps_csv", setToCsv(s.excludedApps))
    }

    private fun setToCsv(set: Set<String>): String =
        set.map { it.trim() }.filter { it.isNotBlank() }.joinToString(",")

    private fun csvToSet(csv: String?): Set<String> =
        csv.orEmpty().split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()

    private fun intMapToJson(map: Map<String, Int>): String =
        JSONObject().apply { map.forEach { (k, v) -> put(k, v) } }.toString()

    private fun jsonToIntMap(json: String?): Map<String, Int> = runCatching {
        val obj = JSONObject(json ?: "{}")
        buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, obj.optInt(k, 0))
            }
        }
    }.getOrDefault(emptyMap())

    companion object {
        fun create(c: Context): Store = Store(c.applicationContext)
        fun get(c: Context): Store = (c.applicationContext as StillFocusApp).store
        fun isScheduleActive(plans: List<Plan>, now: LocalDateTime = LocalDateTime.now()): Boolean =
            plans.any { p ->
                val daySet = daysFromMask(p.days)
                Schedule(p.start, p.end, daySet).active(now)
            }
    }
}

fun protectedPackages(c: Context): Set<String> = buildSet {
    addAll(
        listOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.samsung.android.packageinstaller",
            "com.miui.packageinstaller",
            "com.android.emergency",
            "com.google.android.dialer",
            "com.android.dialer",
            "com.samsung.android.dialer",
            "com.android.contacts",
            "com.android.incallui",
            "com.samsung.android.incallui",
            "com.google.android.apps.safetyhub"
        )
    )
    val pm = c.packageManager
    val queryIntents = listOf(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
        Intent(Intent.ACTION_DIAL),
        Intent(Settings.ACTION_SETTINGS),
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
        Intent(Intent.ACTION_DELETE)
    )
    queryIntents.forEach { intent ->
        val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        list.forEach { add(it.activityInfo.packageName) }
    }
    runCatching { c.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }
        .getOrNull()?.let { add(it) }
    runCatching {
        c.getSystemService(InputMethodManager::class.java)?.enabledInputMethodList?.forEach {
            add(it.packageName)
        }
    }
}

fun hasUsage(c: Context): Boolean = UsageTracker.hasUsageAccess(c)

fun hasBlocking(c: Context): Boolean =
    Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        .orEmpty()
        .split(':')
        .any { ComponentName.unflattenFromString(it) == ComponentName(c, FocusAccessibility::class.java) }
