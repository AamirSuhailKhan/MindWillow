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
import com.stillfocus.core.TransitionAction
import com.stillfocus.core.TransitionRequest
import com.stillfocus.core.TransitionResult
import com.stillfocus.core.UserAgeContext
import com.stillfocus.core.YOUTUBE_KIDS_PKG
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
import org.json.JSONArray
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
    fun remaining(context: Context): Long =
        FocusClock(start, elapsed, duration, boot)
            .remaining(System.currentTimeMillis(), SystemClock.elapsedRealtime(), bootCount(context))
}

data class ActiveModeState(
    val modeId: String,
    val clock: ActiveModeClock,
    val subject: String,
    val strict: Boolean = false,
    val intention: String = ""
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
}

fun daysFromMask(mask: Int): Set<DayOfWeek> =
    DayOfWeek.entries.filter { (mask and (1 shl (it.value - 1))) != 0 }.toSet()

fun maskFromDays(days: Set<DayOfWeek>): Int =
    days.fold(0) { acc, d -> acc or (1 shl (d.value - 1)) }

fun bootCount(c: Context): Int = Settings.Global.getInt(c.contentResolver, Settings.Global.BOOT_COUNT, -1)

class Store private constructor(context: Context) : SQLiteOpenHelper(context.applicationContext, "stillfocus.db", null, 8) {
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
    private var naturalFocusCounter = 0L
    private var lastNaturalFocusEventId = 0L
    private var lastNaturalFocusSubject: String? = null
    private var reconcilingExpired = false
    @Volatile private var lastAppsRefreshElapsed = 0L
    @Volatile private var lastSnapshotElapsed = 0L
    @Volatile private var usageHistoryBackfilled = false

    init {
        setWriteAheadLoggingEnabled(true)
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
                        db.insertWithOnConflict("modes", null, modeToValues(fixedMinimalist), SQLiteDatabase.CONFLICT_REPLACE)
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
                "kids_pin_exit INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS active_mode(" +
                "id INTEGER PRIMARY KEY CHECK(id=1),mode_id TEXT NOT NULL,start_wall INTEGER NOT NULL,start_elapsed INTEGER NOT NULL," +
                "duration_ms INTEGER NOT NULL,boot_count INTEGER NOT NULL,paused INTEGER NOT NULL DEFAULT 0," +
                "paused_at_elapsed INTEGER NOT NULL DEFAULT 0,accumulated_pause_ms INTEGER NOT NULL DEFAULT 0," +
                "stopwatch INTEGER NOT NULL DEFAULT 0,subject TEXT NOT NULL DEFAULT 'General',strict INTEGER NOT NULL DEFAULT 0)"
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
            for (daysAgo in 1L..6L) {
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
    private fun emitSnapshot() {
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
            revision = _snapshot.value.revision + 1
        )
        _snapshot.value = snap
        syncExternalSurfacesLocked(snap)
    }

    private fun syncExternalSurfacesLocked(snap: StoreSnapshot) {
        runCatching { FocusWidgetProvider.updateAll(appContext) }
        runCatching { FocusScheduler.syncOngoingSessionNotification(appContext, snap) }
        runCatching {
            TileService.requestListeningState(
                appContext,
                ComponentName(appContext, FocusQuickTileService::class.java)
            )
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
                    val finishedId = openSession?.id ?: state.clock.startWall
                    val wasFocus = state.modeId != "kids" && state.modeId != STANDALONE_BREAK_ID
                    val subj = state.subject
                    val autoBreakAllowed = state.modeId == STANDALONE_FOCUS_ID || state.modeId == "pomodoro"
                    closeActiveRowsLocked(complete = true, preserveAudio = autoBreakAllowed && prefs.getBoolean("pomodoro_cycle", false))
                    applyCompletionOutcomeLocked(finishedId, wasFocus, subj, state.modeId)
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
        writableDatabase.delete("active_mode", null, null)
        prefs.edit { remove("active_mode_paused_elapsed_ms") }
        val openSession = readOpenSessionRaw()
        if (openSession != null) {
            val actual = if (state != null) {
                if (complete && !state.clock.stopwatchMode) state.clock.durationMs
                else state.clock.elapsed(System.currentTimeMillis(), SystemClock.elapsedRealtime(), bootCount(appContext))
            } else if (complete) {
                openSession.duration
            } else {
                (openSession.duration - openSession.remaining(appContext)).coerceIn(0L, openSession.duration)
            }
            val finishedAt = if (complete && state == null) minOf(System.currentTimeMillis(), openSession.start + openSession.duration)
            else System.currentTimeMillis()
            writableDatabase.update(
                "sessions",
                ContentValues().apply {
                    put("finished", finishedAt)
                    put("actual", actual.coerceAtLeast(0L))
                },
                "id=? AND finished IS NULL",
                arrayOf(openSession.id.toString())
            )
        }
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
        val lastHandled = prefs.getLong("last_completed_session_id", 0L)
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
        if (outcome.nextHandledSessionId != lastHandled) {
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
        val strictCompleted = focusSessions.count { it.strict && it.actual >= it.duration }
        val completedTasks = tasks().count { it.done }

        val earned = buildList {
            add("first_session")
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
            "SELECT mode_id,start_wall,start_elapsed,duration_ms,boot_count,paused,paused_at_elapsed,accumulated_pause_ms,stopwatch,subject,strict,intention FROM active_mode WHERE id=1",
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
                intention = if (it.columnCount > 11 && !it.isNull(11)) it.getString(11) else ""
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
        if (pc.kidsModeActive) {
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
        active()
        activeModeState()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val activeDesc = currentActiveSessionDescriptor()
        val decision = SessionTransitionPolicy.evaluate(
            TransitionRequest(
                action = TransitionAction.START_STANDALONE,
                activeSession = activeDesc,
                caregiverAuthenticated = caregiverAuthenticated,
                replaceActiveConfirmed = replaceActiveConfirmed,
                strictExitProof = strictExitProof,
                nowWallMs = nowWall,
                nowElapsedMs = nowElapsed
            )
        )
        if (decision != TransitionResult.Allowed) return decision

        if (activeDesc != null) {
            finishActiveModeLocked(complete = false, preserveAudio = true)
        }
        if (kind == "focus") {
            AppRuntimeState.isShieldTemporarilyPaused = false
        }

        val boot = bootCount(appContext)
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
        if (reconcileExpiredQuietLocked()) {
            emitSnapshot()
        }
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val activeDesc = currentActiveSessionDescriptor()
        if (!complete && activeDesc != null) {
            val check = SessionTransitionPolicy.evaluate(
                TransitionRequest(
                    action = TransitionAction.FINISH_EARLY,
                    activeSession = activeDesc,
                    caregiverAuthenticated = caregiverAuthenticated,
                    strictExitProof = strictExitProof,
                    nowWallMs = nowWall,
                    nowElapsedMs = nowElapsed
                )
            )
            if (check != TransitionResult.Allowed) return check
        }
        finishActiveModeLocked(complete)
        return TransitionResult.Allowed
    }

    @Synchronized
    fun finish(s: Session, complete: Boolean = false) {
        if (!complete && s.strict) {
            // Early termination of a strict session must pass a verified StrictExitProof
            return
        }
        closeActiveRowsLocked(complete)
        if (complete) {
            applyCompletionOutcomeLocked(s.id, s.kind == "focus", s.subject)
        }
        emitSnapshot()
    }

    fun finishAsync(
        s: Session,
        strictExitProof: StrictExitProof? = null,
        caregiverAuthenticated: Boolean = false
    ) {
        ioScope.launch {
            if (!s.strict) {
                finish(s, complete = false)
            } else {
                tryFinishActiveLocked(complete = false, strictExitProof = strictExitProof, caregiverAuthenticated = caregiverAuthenticated)
            }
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
                intention = intention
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
        intention: String = ""
    ): TransitionResult {
        val rawMode = modes().firstOrNull { it.id == modeId } ?: return TransitionResult.ModeNotFound
        active()
        activeModeState()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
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
                nowElapsedMs = nowElapsed
            )
        )
        if (policyResult != TransitionResult.Allowed) return policyResult

        val mode = rawMode.sanitizeForSave()
        if (activeDesc != null) {
            finishActiveModeLocked(complete = false, preserveAudio = true)
        }
        AppRuntimeState.isShieldTemporarilyPaused = false
        AppRuntimeState.floatingPillHiddenSessionId = null
        val minutes = (durationMinOverride ?: mode.durationMin).coerceIn(1, 720)
        val boot = bootCount(appContext)
        val cleanSubject = subject.trim().ifBlank { "General" }.take(60)
        val cleanIntention = intention.trim().take(120)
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

    fun pauseActiveModeAsync(caregiverAuthenticated: Boolean = false) {
        ioScope.launch { pauseOrResumeActiveModeLocked(pause = true, caregiverAuthenticated = caregiverAuthenticated) }
    }

    fun resumeActiveModeAsync(caregiverAuthenticated: Boolean = false) {
        ioScope.launch { pauseOrResumeActiveModeLocked(pause = false, caregiverAuthenticated = caregiverAuthenticated) }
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
        caregiverAuthenticated: Boolean = false
    ) {
        ioScope.launch {
            tryFinishActiveLocked(
                complete = complete,
                strictExitProof = strictExitProof,
                caregiverAuthenticated = caregiverAuthenticated
            )
        }
    }

    @Synchronized
    fun reconcileBackgroundLifecycleLocked(ctx: Context) {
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
        emitSnapshot()
    }

    @Synchronized
    private fun finishActiveModeLocked(complete: Boolean, preserveAudio: Boolean = false) {
        val state = readActiveModeStateRaw()
        val openSession = readOpenSessionRaw()
        val sid = openSession?.id ?: state?.clock?.startWall ?: 0L
        val wasFocus = state?.modeId != "kids" && (openSession == null || openSession.kind == "focus")
        val subj = state?.subject ?: openSession?.subject ?: "General"
        closeActiveRowsLocked(complete, preserveAudio = preserveAudio)
        if (complete && sid > 0L) {
            applyCompletionOutcomeLocked(sid, wasFocus, subj, state?.modeId)
        }
        emitSnapshot()
    }

    fun history(): List<Session> =
        readableDatabase.rawQuery("SELECT * FROM sessions WHERE finished IS NOT NULL ORDER BY start DESC", null).use {
            buildList { while (it.moveToNext()) add(it.session()) }
        }

    fun modes(): List<ModeConfig> {
        val list = readModesFromDb(readableDatabase)
        return if (list.isEmpty()) ModeCatalog.defaultModes() else list
    }

    private fun readModesFromDb(db: SQLiteDatabase): List<ModeConfig> =
        db.rawQuery(
            "SELECT id,template_key,name,icon_key,color_hex,category,duration_min,allowlist,apps_csv,limits_json,launches_json," +
                "block_shorts,block_reels,block_unsafe,yt_study,browser_allow,domains_csv,strict,allow_emergency,allow_pause_resume," +
                "pause_apps_csv,dnd,sched_start,sched_end,sched_days,sched_enabled,favorite,enabled,future_scoped,kids_pin_exit FROM modes",
            null
        ).use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        ModeConfig(
                            id = it.getString(0),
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
                            requiresKidsPinToExit = it.getInt(29) == 1
                        )
                    )
                }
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
            insertWithOnConflict("modes", null, modeToValues(safeMode), SQLiteDatabase.CONFLICT_REPLACE)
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
                insertWithOnConflict("modes", null, modeToValues(updated), SQLiteDatabase.CONFLICT_REPLACE)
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
            insertWithOnConflict("modes", null, modeToValues(def), SQLiteDatabase.CONFLICT_REPLACE)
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
        if (key in setOf("yt_block_home", "yt_block_comments") && studyRulesLocked()) return
        prefs.edit { putBoolean(key, value) }
        refreshSnapshotAsync()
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
            val mode = modes().firstOrNull { it.id == modeId } ?: return@launch
            saveModeSync(mode.copy(favorite = !mode.favorite))
        }
    }

    fun createCustomModeAsync(name: String, iconKey: String, colorHex: String, durationMin: Int, apps: Set<String>, allowlist: Boolean, strict: Boolean) {
        val cleanName = name.trim().ifBlank { "Custom Focus" }.take(40)
        val id = "custom_${UUID.randomUUID().toString().take(8)}"
        saveModeAsync(
            ModeConfig(
                id = id,
                templateKey = "custom",
                name = cleanName,
                iconKey = iconKey,
                colorHex = colorHex,
                category = ModeCategory.CUSTOM,
                durationMin = durationMin.coerceIn(5, 720),
                allowlistMode = allowlist,
                apps = apps,
                strictMode = strict
            )
        )
    }

    fun deleteCustomModeAsync(modeId: String) {
        if (!modeId.startsWith("custom_")) return
        ioScope.launch {
            writableDatabase.delete("modes", "id=?", arrayOf(modeId))
            emitSnapshot()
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

    private fun studyRulesLocked(): Boolean {
        val state = snapshot.value
        val parent = state.parentConfig.toKidsPolicyConfig()
        val now = LocalDateTime.now()
        return state.isStrictActive() || parent.kidsModeActive ||
            parent.schoolSchedule?.active(now) == true || parent.bedtimeSchedule?.active(now) == true ||
            state.modes.any { it.strictMode && it.isScheduledActive(now) }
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
            if (studyRulesLocked()) return@launch
            writableDatabase.delete("youtube_study_rules", "id=?", arrayOf(id.toString()))
            emitSnapshot()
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

    fun markYouTubeItemOpenedAsync(id: Long) {
        ioScope.launch {
            writableDatabase.update(
                "youtube_study_rules",
                ContentValues().apply { put("last_opened_at", System.currentTimeMillis()) },
                "id=?",
                arrayOf(id.toString())
            )
            emitSnapshot()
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
                    csv.orEmpty().split(',').mapNotNull { runCatching { StudyCategory.valueOf(it.trim()) }.getOrNull() }.toSet()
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
            writableDatabase.insertWithOnConflict("session_templates", null, templateToValues(template), SQLiteDatabase.CONFLICT_REPLACE)
            emitSnapshot()
        }
    }

    fun deleteSessionTemplateAsync(id: String) {
        ioScope.launch {
            writableDatabase.delete("session_templates", "id=?", arrayOf(id))
            emitSnapshot()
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
        val recentDup = readableDatabase.rawQuery(
            "SELECT ts,pkg,reason_code FROM block_events ORDER BY id DESC LIMIT 1",
            null
        ).use { c ->
            c.moveToFirst() &&
                (now - c.getLong(0)) in 0L until 15_000L &&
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

    fun toggleChapterAsync(id: Long, completed: Boolean) {
        ioScope.launch {
            writableDatabase.update(
                "chapters",
                ContentValues().apply { put("completed", if (completed) 1 else 0) },
                "id=?",
                arrayOf(id.toString())
            )
            emitSnapshot()
        }
    }

    fun deleteChapterAsync(id: Long) {
        ioScope.launch {
            writableDatabase.delete("chapters", "id=?", arrayOf(id.toString()))
            emitSnapshot()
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

    fun addSubject(s: String) {
        ioScope.launch { addSubjectSync(s) }
    }

    @Synchronized
    private fun addSubjectSync(s: String) {
        if (s.isNotBlank()) {
            writableDatabase.insertWithOnConflict(
                "subjects",
                null,
                ContentValues().apply { put("name", s.trim().take(60)) },
                SQLiteDatabase.CONFLICT_IGNORE
            )
            emitSnapshot()
        }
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

    fun previewLocalBackupJson(jsonStr: String): BackupPreview? = runCatching {
        if (jsonStr.length > 2_000_000) return@runCatching null
        val root = JSONObject(jsonStr)
        val schema = root.optInt("schema", 0)
        if (schema !in 1..6) return@runCatching null
        val modesArr = root.optJSONArray("modes")
        var customCount = 0
        if (modesArr != null) {
            for (i in 0 until modesArr.length()) {
                val id = modesArr.optJSONObject(i)?.optString("id").orEmpty()
                if (id.startsWith("custom_")) customCount++
            }
        }
        BackupPreview(
            schema = schema,
            exportedAt = root.optLong("exportedAt", 0L),
            subjectsCount = root.optJSONArray("subjects")?.length() ?: 0,
            tasksCount = root.optJSONArray("tasks")?.length() ?: 0,
            chaptersCount = root.optJSONArray("chapters")?.length() ?: 0,
            examsCount = root.optJSONArray("exams")?.length() ?: 0,
            plansCount = root.optJSONArray("plans")?.length() ?: 0,
            customModesCount = customCount,
            rulesCount = root.optJSONArray("rules")?.length() ?: 0,
            youtubeRulesCount = root.optJSONArray("youtubeItems")?.length() ?: 0,
            historyCount = root.optJSONArray("history")?.length() ?: 0,
            includesParentConfig = root.has("parentConfig")
        )
    }.getOrNull()

    /**
     * Exports all non-secret user study, mode, history, achievement, category, and non-credential
     * parent schedule/app settings in versioned Schema 5 JSON. Never exports PIN hashes, recovery
     * codes, install bearer tokens, or Keystore keys.
     */
    @Synchronized
    fun exportLocalBackupJson(): String {
        val snap = _snapshot.value
        val root = JSONObject()
        root.put("schema", 6)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("subjects", JSONArray(snap.subjects))
        val ytById = snap.youtubeItems.associateBy { it.id }
        root.put(
            "tasks",
            JSONArray().apply {
                snap.tasks.forEach { t ->
                    val linkedRule = ytById[t.sourceRuleId]
                    put(
                        JSONObject()
                            .put("title", t.title)
                            .put("done", t.done)
                            .put("subject", t.subject)
                            .put("priority", t.priority)
                            .put("sourceRuleId", t.sourceRuleId)
                            .put("sourceRuleKind", linkedRule?.kind?.name.orEmpty())
                            .put("sourceRuleValue", linkedRule?.value.orEmpty())
                    )
                }
            }
        )
        root.put(
            "chapters",
            JSONArray().apply {
                snap.chapters.forEach { c ->
                    put(JSONObject().put("subject", c.subject).put("title", c.title).put("completed", c.completed).put("targetMinutes", c.targetMinutes))
                }
            }
        )
        root.put(
            "exams",
            JSONArray().apply {
                snap.exams.forEach { e ->
                    put(JSONObject().put("title", e.title).put("subject", e.subject).put("examDate", e.examDate))
                }
            }
        )
        root.put(
            "plans",
            JSONArray().apply {
                snap.plans.forEach { p ->
                    put(JSONObject().put("start", p.start).put("end", p.end).put("days", p.days))
                }
            }
        )
        root.put(
            "modes",
            JSONArray().apply {
                snap.modes.filter { !it.futureScoped }.forEach { m ->
                    put(
                        JSONObject()
                            .put("id", m.id)
                            .put("templateKey", m.templateKey)
                            .put("name", m.name)
                            .put("iconKey", m.iconKey)
                            .put("colorHex", m.colorHex)
                            .put("category", m.category.name)
                            .put("durationMin", m.durationMin)
                            .put("allowlistMode", m.allowlistMode)
                            .put("apps", JSONArray(m.apps.toList()))
                            .put("appLimitsMin", JSONObject(intMapToJson(m.appLimitsMin)))
                            .put("appLaunchLimits", JSONObject(intMapToJson(m.appLaunchLimits)))
                            .put("blockShorts", m.blockShorts)
                            .put("blockReels", m.blockReels)
                            .put("blockUnsafeDomains", m.blockUnsafeDomains)
                            .put("youtubeStudyOnly", m.youtubeStudyOnly)
                            .put("browserAllowlistMode", m.browserAllowlistMode)
                            .put("domains", JSONArray(m.domains.toList()))
                            .put("strictMode", m.strictMode)
                            .put("allowEmergency", m.allowEmergency)
                            .put("allowPauseResume", m.allowPauseResume)
                            .put("mindfulPauseApps", JSONArray(m.mindfulPauseApps.toList()))
                            .put("dndSuggested", m.dndSuggested)
                            .put("scheduleStartMin", m.scheduleStartMin)
                            .put("scheduleEndMin", m.scheduleEndMin)
                            .put("scheduleDays", maskFromDays(m.scheduleDays))
                            .put("scheduleEnabled", m.scheduleEnabled)
                            .put("favorite", m.favorite)
                            .put("enabled", m.enabled)
                    )
                }
            }
        )
        root.put(
            "rules",
            JSONArray().apply {
                snap.rules.forEach { r ->
                    put(JSONObject().put("pkg", r.pkg).put("limit", r.limit).put("blocked", r.blocked).put("pause", r.pause))
                }
            }
        )
        root.put("browserCategories", JSONArray(snap.enabledBrowserCategories.map { it.name }))
        root.put(
            "youtubeItems",
            JSONArray().apply {
                snap.youtubeItems.forEach { y ->
                    val meta = snap.studyItemMetas[y.id]
                    put(
                        JSONObject()
                            .put("kind", y.kind.name)
                            .put("value", y.value)
                            .put("label", y.label)
                            .put("subjectTag", meta?.subjectTag ?: "General")
                            .put("favorite", meta?.favorite == true)
                            .put("lastOpenedAt", meta?.lastOpenedAtMs ?: 0L)
                            .put("note", meta?.note.orEmpty())
                    )
                }
            }
        )
        root.put(
            "history",
            JSONArray().apply {
                snap.history.forEach { s ->
                    put(
                        JSONObject()
                            .put("start", s.start)
                            .put("duration", s.duration)
                            .put("subject", s.subject)
                            .put("strict", s.strict)
                            .put("kind", s.kind)
                            .put("finished", s.finished ?: s.start)
                            .put("actual", s.actual)
                            .put("intention", s.intention)
                    )
                }
            }
        )
        root.put("achievements", JSONArray(snap.unlockedAchievements.toList()))
        root.put(
            "parentConfig",
            JSONObject()
                .put("approvedApps", JSONArray(snap.parentConfig.approvedApps.toList()))
                .put("appLimitsMin", JSONObject(intMapToJson(snap.parentConfig.appLimitsMin)))
                .put("schoolStartMin", snap.parentConfig.schoolStartMin)
                .put("schoolEndMin", snap.parentConfig.schoolEndMin)
                .put("schoolDaysMask", snap.parentConfig.schoolDaysMask)
                .put("schoolEnabled", snap.parentConfig.schoolEnabled)
                .put("bedtimeStartMin", snap.parentConfig.bedtimeStartMin)
                .put("bedtimeEndMin", snap.parentConfig.bedtimeEndMin)
                .put("bedtimeDaysMask", snap.parentConfig.bedtimeDaysMask)
                .put("bedtimeEnabled", snap.parentConfig.bedtimeEnabled)
                .put("restrictBrowser", snap.parentConfig.restrictBrowser)
                .put("safeBrowsing", snap.parentConfig.safeBrowsing)
                .put("allowYouTubeKids", snap.parentConfig.allowYouTubeKids)
                .put("youtubeKidsGuidedDone", snap.parentConfig.youtubeKidsGuidedDone)
        )
        root.put(
            "preferences",
            JSONObject()
                .put("goal", snap.dailyGoalMin)
                .put("shorts", snap.legacyShortsEnabled)
                .put("domains", snap.legacyDomains.joinToString(","))
                .put("allowlist_mode", snap.legacyAllowlistMode)
                .put("yt_block_home", snap.ytBlockHome)
                .put("yt_block_comments", snap.ytBlockComments)
                .put("floating_timer", snap.floatingTimerEnabled)
                .put("dnd_auto", snap.autoDndEnabled)
                .put("appearance_mode", snap.appearanceMode.storageKey)
                .put("custom_overlay_msg", snap.customOverlayMessage)
                .put("gentle_bedtime_reminder", snap.gentleBedtimeReminder)
        )
        root.put(
            "studyPreferences",
            JSONObject()
                .put("schoolLevel", snap.studyPreferences.schoolLevel)
                .put("examTracks", JSONArray(snap.studyPreferences.examTracks.map { it.name }))
                .put("subjects", JSONArray(snap.studyPreferences.subjects.map { it.name }))
                .put("preferredLanguage", snap.studyPreferences.preferredLanguage)
                .put("learningGoal", snap.studyPreferences.learningGoal)
                .put("setupDone", snap.studyPreferences.setupDone)
        )
        root.put(
            "sessionTemplates",
            JSONArray().apply {
                snap.sessionTemplates.forEach { t ->
                    put(
                        JSONObject()
                            .put("id", t.id)
                            .put("name", t.name)
                            .put("modeId", t.modeId)
                            .put("durationMin", t.durationMin)
                            .put("kind", t.kind)
                            .put("subject", t.subject)
                            .put("strict", t.strict)
                            .put("intention", t.intention)
                    )
                }
            }
        )
        return root.toString(2)
    }

    @Synchronized
    fun importLocalBackupJson(
        jsonStr: String,
        importMode: BackupImportMode = BackupImportMode.MERGE,
        applyParentConfig: Boolean = false
    ): Boolean = runCatching {
        if (jsonStr.length > 2_000_000) return@runCatching false
        val root = JSONObject(jsonStr)
        val schema = root.optInt("schema", 0)
        if (schema !in 1..6) return@runCatching false

        writableDatabase.transaction {
            if (importMode == BackupImportMode.REPLACE) {
                listOf("tasks", "chapters", "exams", "plans", "rules", "mode_preset_state", "youtube_study_rules", "browser_categories", "unlocked_achievements", "session_templates").forEach {
                    delete(it, null, null)
                }
                delete("sessions", "finished IS NOT NULL", null)
                delete("modes", "id LIKE 'custom_%'", null)
                execSQL("UPDATE study_preferences SET school_level='', exams_csv='', subjects_csv='', preferred_lang='en', learning_goal='', setup_done=0 WHERE id=1")
                seedTemplatesIfEmpty(this)
            }

            fun existsRow(sql: String, args: Array<String>): Boolean =
                rawQuery(sql, args).use { it.moveToFirst() }

            root.optJSONArray("subjects")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim().take(60)
                    if (s.isNotBlank()) insertWithOnConflict("subjects", null, ContentValues().apply { put("name", s) }, SQLiteDatabase.CONFLICT_IGNORE)
                }
            }
            root.optJSONArray("youtubeItems")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val kind = o.optString("kind", "CHANNEL").trim()
                    val value = o.optString("value").trim().take(120)
                    if (value.isNotBlank() && !existsRow("SELECT 1 FROM youtube_study_rules WHERE kind=? AND value=? LIMIT 1", arrayOf(kind, value))) {
                        insert("youtube_study_rules", null, ContentValues().apply {
                            put("kind", kind)
                            put("value", value)
                            put("label", o.optString("label", value).take(80))
                            put("created_at", System.currentTimeMillis())
                            put("subject_tag", o.optString("subjectTag", "General").take(60))
                            put("favorite", if (o.optBoolean("favorite", false)) 1 else 0)
                            put("last_opened_at", o.optLong("lastOpenedAt", 0L).coerceAtLeast(0L))
                            put("note", o.optString("note", "").take(500))
                        })
                    }
                }
            }
            val importedYtIdByKey = HashMap<Pair<String, String>, Long>()
            rawQuery("SELECT id,kind,value FROM youtube_study_rules", null).use { c ->
                while (c.moveToNext()) {
                    importedYtIdByKey[c.getString(1) to c.getString(2)] = c.getLong(0)
                }
            }
            root.optJSONArray("tasks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title").trim().take(150)
                    val subj = o.optString("subject", "General").trim().ifBlank { "General" }.take(60)
                    if (title.isNotBlank() && !existsRow("SELECT 1 FROM tasks WHERE title=? AND subject=? LIMIT 1", arrayOf(title, subj))) {
                        val ruleKind = o.optString("sourceRuleKind", "").trim()
                        val ruleValue = o.optString("sourceRuleValue", "").trim()
                        val mappedRuleId = if (ruleKind.isNotBlank() && ruleValue.isNotBlank()) {
                            importedYtIdByKey[ruleKind to ruleValue] ?: 0L
                        } else {
                            o.optLong("sourceRuleId", 0L).coerceAtLeast(0L)
                        }
                        insert("tasks", null, ContentValues().apply {
                            put("title", title)
                            put("done", if (o.optBoolean("done")) 1 else 0)
                            put("subject", subj)
                            put("priority", o.optInt("priority", 1).coerceIn(0, 2))
                            put("source_rule_id", mappedRuleId)
                        })
                    }
                }
            }
            root.optJSONArray("chapters")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title").trim().take(100)
                    val subj = o.optString("subject", "General").trim().ifBlank { "General" }.take(60)
                    if (title.isNotBlank() && !existsRow("SELECT 1 FROM chapters WHERE title=? AND subject=? LIMIT 1", arrayOf(title, subj))) {
                        insert("chapters", null, ContentValues().apply {
                            put("subject", subj)
                            put("title", title)
                            put("completed", if (o.optBoolean("completed")) 1 else 0)
                            put("target_minutes", o.optInt("targetMinutes", 45).coerceIn(10, 300))
                        })
                    }
                }
            }
            root.optJSONArray("exams")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title").trim().take(80)
                    val subj = o.optString("subject", "General").trim().ifBlank { "General" }.take(60)
                    val date = o.optString("examDate")
                    if (title.isNotBlank() && runCatching { LocalDate.parse(date) }.isSuccess &&
                        !existsRow("SELECT 1 FROM exams WHERE title=? AND subject=? AND exam_date=? LIMIT 1", arrayOf(title, subj, date))
                    ) {
                        insert("exams", null, ContentValues().apply {
                            put("title", title)
                            put("subject", subj)
                            put("exam_date", date)
                        })
                    }
                }
            }
            root.optJSONArray("plans")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val start = o.optInt("start", -1)
                    val end = o.optInt("end", -1)
                    val days = o.optInt("days", 0)
                    if (start in 0..1439 && end in 0..1439 && start != end && days in 1..127 &&
                        !existsRow("SELECT 1 FROM plans WHERE start=? AND end=? AND days=? LIMIT 1", arrayOf(start.toString(), end.toString(), days.toString()))
                    ) {
                        insert("plans", null, ContentValues().apply {
                            put("start", start)
                            put("end", end)
                            put("days", days)
                        })
                    }
                }
            }
            root.optJSONArray("rules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val pkg = o.optString("pkg").trim()
                    if (pkg.isNotBlank()) {
                        insertWithOnConflict("rules", null, ContentValues().apply {
                            put("pkg", pkg)
                            put("lim", o.optInt("limit", 0).coerceIn(0, 1440))
                            put("blocked", if (o.optBoolean("blocked", true)) 1 else 0)
                            put("pause", if (o.optBoolean("pause", false)) 1 else 0)
                        }, SQLiteDatabase.CONFLICT_REPLACE)
                    }
                }
            }
            root.optJSONArray("browserCategories")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val name = arr.optString(i).trim()
                    if (runCatching { DomainCategory.valueOf(name) }.isSuccess) {
                        insertWithOnConflict("browser_categories", null, ContentValues().apply {
                            put("category", name)
                            put("enabled", 1)
                        }, SQLiteDatabase.CONFLICT_REPLACE)
                    }
                }
            }
            root.optJSONArray("modes")?.let { arr ->
                val defaultsById = ModeCatalog.defaultModes().associateBy { it.id }
                fun jsonToSet(ja: JSONArray?): Set<String> = buildSet {
                    if (ja != null) for (j in 0 until ja.length()) ja.optString(j).trim().takeIf { it.isNotBlank() }?.let { add(it) }
                }
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    if (id.isBlank() || id == "group_study" || id == "kids") continue
                    val mode = ModeConfig(
                        id = id,
                        templateKey = o.optString("templateKey", "custom"),
                        name = o.optString("name", "Custom Mode").trim().ifBlank { "Custom Mode" }.take(40),
                        iconKey = o.optString("iconKey", "tune"),
                        colorHex = o.optString("colorHex", "#1E5641"),
                        category = runCatching { ModeCategory.valueOf(o.optString("category")) }.getOrDefault(ModeCategory.CUSTOM),
                        durationMin = o.optInt("durationMin", 25).coerceIn(1, 720),
                        allowlistMode = o.optBoolean("allowlistMode", false),
                        apps = jsonToSet(o.optJSONArray("apps")),
                        appLimitsMin = jsonToIntMap(o.optJSONObject("appLimitsMin")?.toString()),
                        appLaunchLimits = jsonToIntMap(o.optJSONObject("appLaunchLimits")?.toString()),
                        blockShorts = o.optBoolean("blockShorts", false),
                        blockReels = o.optBoolean("blockReels", false),
                        blockUnsafeDomains = o.optBoolean("blockUnsafeDomains", false),
                        youtubeStudyOnly = o.optBoolean("youtubeStudyOnly", false),
                        browserAllowlistMode = o.optBoolean("browserAllowlistMode", false),
                        domains = jsonToSet(o.optJSONArray("domains")),
                        strictMode = o.optBoolean("strictMode", false),
                        allowEmergency = o.optBoolean("allowEmergency", true),
                        allowPauseResume = o.optBoolean("allowPauseResume", true),
                        mindfulPauseApps = jsonToSet(o.optJSONArray("mindfulPauseApps")),
                        dndSuggested = o.optBoolean("dndSuggested", false),
                        scheduleStartMin = o.optInt("scheduleStartMin", 0).coerceIn(0, 1439),
                        scheduleEndMin = o.optInt("scheduleEndMin", 0).coerceIn(0, 1439),
                        scheduleDays = daysFromMask(o.optInt("scheduleDays", 0)),
                        scheduleEnabled = o.optBoolean("scheduleEnabled", false) && importMode == BackupImportMode.REPLACE,
                        favorite = o.optBoolean("favorite", false),
                        enabled = o.optBoolean("enabled", true)
                    ).sanitizeForSave()
                    insertWithOnConflict("modes", null, modeToValues(mode), SQLiteDatabase.CONFLICT_REPLACE)
                    if (!mode.id.startsWith("custom_")) {
                        defaultsById[mode.id]?.let { def ->
                            val migratedState = PresetSyncEngine.deriveStateForLegacyMigration(mode, def)
                            insertWithOnConflict(
                                "mode_preset_state",
                                null,
                                presetStateToValues(migratedState),
                                SQLiteDatabase.CONFLICT_IGNORE
                            )
                        }
                    }
                }
            }
            root.optJSONArray("history")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val start = o.optLong("start", 0L)
                    val duration = o.optLong("duration", 0L)
                    val kind = o.optString("kind", "focus")
                    if (start > 0L && duration > 0L &&
                        !existsRow("SELECT 1 FROM sessions WHERE start=? AND duration=? AND kind=? LIMIT 1", arrayOf(start.toString(), duration.toString(), kind))
                    ) {
                        insert("sessions", null, ContentValues().apply {
                            put("start", start)
                            put("elapsed", 0L)
                            put("duration", duration)
                            put("boot", -1)
                            put("subject", o.optString("subject", "General").take(60))
                            put("strict", if (o.optBoolean("strict")) 1 else 0)
                            put("premium", 0)
                            put("kind", kind)
                            put("finished", o.optLong("finished", start))
                            put("actual", o.optLong("actual", 0L).coerceAtLeast(0L))
                            put("intention", o.optString("intention", "").take(120))
                        })
                    }
                }
            }
            root.optJSONArray("achievements")?.let { arr ->
                val now = System.currentTimeMillis()
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i).trim()
                    if (id.isNotBlank()) {
                        insertWithOnConflict("unlocked_achievements", null, ContentValues().apply {
                            put("id", id)
                            put("unlocked_at", now)
                        }, SQLiteDatabase.CONFLICT_IGNORE)
                    }
                }
            }
            root.optJSONObject("studyPreferences")?.let { sp ->
                fun jsonToCats(ja: JSONArray?): String = buildList {
                    if (ja != null) {
                        for (j in 0 until ja.length()) {
                            val name = ja.optString(j).trim()
                            if (runCatching { StudyCategory.valueOf(name) }.isSuccess) add(name)
                        }
                    }
                }.distinct().joinToString(",")
                insertWithOnConflict(
                    "study_preferences",
                    null,
                    ContentValues().apply {
                        put("id", 1)
                        put("school_level", sp.optString("schoolLevel", "").trim().take(60))
                        put("exams_csv", jsonToCats(sp.optJSONArray("examTracks")))
                        put("subjects_csv", jsonToCats(sp.optJSONArray("subjects")))
                        put("preferred_lang", sp.optString("preferredLanguage", "en").trim().ifBlank { "en" }.take(10))
                        put("learning_goal", sp.optString("learningGoal", "").trim().take(120))
                        put("setup_done", if (sp.optBoolean("setupDone", false)) 1 else 0)
                    },
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            root.optJSONArray("sessionTemplates")?.let { arr ->
                if (importMode == BackupImportMode.REPLACE) {
                    delete("session_templates", null, null)
                }
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim().take(48)
                    val name = o.optString("name").trim().take(40)
                    if (id.isNotBlank() && name.isNotBlank()) {
                        insertWithOnConflict(
                            "session_templates",
                            null,
                            templateToValues(
                                SessionTemplate(
                                    id = id,
                                    name = name,
                                    modeId = o.optString("modeId", "study").take(40),
                                    durationMin = o.optInt("durationMin", 45).coerceIn(1, 720),
                                    kind = o.optString("kind", "focus").take(20),
                                    subject = o.optString("subject", "General").take(60),
                                    strict = o.optBoolean("strict", false),
                                    intention = o.optString("intention", "").take(120)
                                )
                            ),
                            if (importMode == BackupImportMode.REPLACE) SQLiteDatabase.CONFLICT_REPLACE else SQLiteDatabase.CONFLICT_IGNORE
                        )
                    }
                }
                seedTemplatesIfEmpty(this)
            }
            if (applyParentConfig) {
                root.optJSONObject("parentConfig")?.let { pc ->
                    val cur = parentConfig()
                    val appArr = pc.optJSONArray("approvedApps")
                    val apps = if (appArr != null) {
                        buildSet { for (j in 0 until appArr.length()) appArr.optString(j).trim().takeIf { it.isNotBlank() }?.let { add(it) } }
                            .ifEmpty { setOf(YOUTUBE_KIDS_PKG) }
                    } else cur.approvedApps
                    insertWithOnConflict("parent_config", null, ContentValues().apply {
                        put("id", 1)
                        put("age_context", cur.ageContext.name)
                        // Never silently activate locked Kids Mode from an imported file
                        put("kids_active", if (cur.kidsModeActive) 1 else 0)
                        put("approved_apps_csv", setToCsv(apps))
                        put("limits_json", intMapToJson(jsonToIntMap(pc.optJSONObject("appLimitsMin")?.toString())))
                        put("school_start", pc.optInt("schoolStartMin", cur.schoolStartMin).coerceIn(0, 1439))
                        put("school_end", pc.optInt("schoolEndMin", cur.schoolEndMin).coerceIn(0, 1439))
                        put("school_days", pc.optInt("schoolDaysMask", cur.schoolDaysMask).coerceIn(0, 127))
                        put("school_enabled", if (pc.optBoolean("schoolEnabled", false) && importMode == BackupImportMode.REPLACE) 1 else 0)
                        put("bedtime_start", pc.optInt("bedtimeStartMin", cur.bedtimeStartMin).coerceIn(0, 1439))
                        put("bedtime_end", pc.optInt("bedtimeEndMin", cur.bedtimeEndMin).coerceIn(0, 1439))
                        put("bedtime_days", pc.optInt("bedtimeDaysMask", cur.bedtimeDaysMask).coerceIn(0, 127))
                        put("bedtime_enabled", if (pc.optBoolean("bedtimeEnabled", false) && importMode == BackupImportMode.REPLACE) 1 else 0)
                        put("restrict_browser", if (pc.optBoolean("restrictBrowser", true)) 1 else 0)
                        put("safe_browsing", if (pc.optBoolean("safeBrowsing", true)) 1 else 0)
                        put("allow_yt_kids", if (pc.optBoolean("allowYouTubeKids", true)) 1 else 0)
                        put("yt_kids_guided", if (pc.optBoolean("youtubeKidsGuidedDone", false)) 1 else 0)
                        put("biometric_enabled", if (cur.biometricEnabled) 1 else 0)
                    }, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }
        }
        root.optJSONObject("preferences")?.let { p ->
            prefs.edit {
                if (p.has("goal")) putInt("goal", p.optInt("goal", 120).coerceIn(15, 720))
                if (p.has("shorts")) putBoolean("shorts", p.optBoolean("shorts"))
                if (p.has("domains")) putString("domains", p.optString("domains"))
                if (p.has("allowlist_mode")) putBoolean("allowlist_mode", p.optBoolean("allowlist_mode"))
                if (p.has("yt_block_home")) putBoolean("yt_block_home", p.optBoolean("yt_block_home", true))
                if (p.has("yt_block_comments")) putBoolean("yt_block_comments", p.optBoolean("yt_block_comments", true))
                if (p.has("floating_timer")) putBoolean("floating_timer", p.optBoolean("floating_timer"))
                if (p.has("dnd_auto")) putBoolean("dnd_auto", p.optBoolean("dnd_auto"))
                if (p.has("appearance_mode")) {
                    AppearanceMode.fromStorageKey(p.optString("appearance_mode"))?.let {
                        putString("appearance_mode", it.storageKey)
                    }
                }
                if (p.has("custom_overlay_msg")) {
                    putString("custom_overlay_msg", p.optString("custom_overlay_msg", "").take(120))
                }
                if (p.has("gentle_bedtime_reminder")) {
                    putBoolean("gentle_bedtime_reminder", p.optBoolean("gentle_bedtime_reminder", false))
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

    private fun modeToValues(m: ModeConfig) = ContentValues().apply {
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
