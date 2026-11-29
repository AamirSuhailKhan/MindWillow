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
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import androidx.core.content.edit
import androidx.core.database.sqlite.transaction
import com.stillfocus.core.ActiveModeClock
import com.stillfocus.core.DomainCategory
import com.stillfocus.core.FocusClock
import com.stillfocus.core.KidsPolicyConfig
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.ModeCatalog
import com.stillfocus.core.ModeCategory
import com.stillfocus.core.ModeConfig
import com.stillfocus.core.Schedule
import com.stillfocus.core.UserAgeContext
import com.stillfocus.core.YOUTUBE_KIDS_PKG
import com.stillfocus.core.YouTubeRuleKind
import com.stillfocus.core.YouTubeStudyItem
import com.stillfocus.core.calculateStreak
import com.stillfocus.core.gardenSummary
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
    val actual: Long
) {
    fun remaining(context: Context): Long =
        FocusClock(start, elapsed, duration, boot)
            .remaining(System.currentTimeMillis(), SystemClock.elapsedRealtime(), bootCount(context))
}

data class ActiveModeState(
    val modeId: String,
    val clock: ActiveModeClock,
    val subject: String
)

data class Task(
    val id: Long,
    val title: String,
    val done: Boolean,
    val subject: String = "General",
    val priority: Int = 1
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
        allowEmergencyCalling = true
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
    val revision: Int = 0
)

fun daysFromMask(mask: Int): Set<DayOfWeek> =
    DayOfWeek.entries.filter { (mask and (1 shl (it.value - 1))) != 0 }.toSet()

fun maskFromDays(days: Set<DayOfWeek>): Int =
    days.fold(0) { acc, d -> acc or (1 shl (d.value - 1)) }

fun bootCount(c: Context): Int = Settings.Global.getInt(c.contentResolver, Settings.Global.BOOT_COUNT, -1)

class Store private constructor(context: Context) : SQLiteOpenHelper(context.applicationContext, "stillfocus.db", null, 4) {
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

    init {
        setWriteAheadLoggingEnabled(true)
        refreshSnapshotAsync()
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
        seedModesIfEmpty(db)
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
                "stopwatch INTEGER NOT NULL DEFAULT 0,subject TEXT NOT NULL DEFAULT 'General')"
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
    }

    private fun seedModesIfEmpty(db: SQLiteDatabase) {
        val count = db.rawQuery("SELECT COUNT(*) FROM modes", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        if (count == 0) {
            for (m in ModeCatalog.defaultModes()) {
                db.insertWithOnConflict("modes", null, modeToValues(m), SQLiteDatabase.CONFLICT_IGNORE)
            }
        }
    }

    private fun ensureParentConfigRow(db: SQLiteDatabase) {
        db.execSQL("INSERT OR IGNORE INTO parent_config(id) VALUES (1)")
    }

    fun refreshSnapshotAsync() {
        ioScope.launch { emitSnapshot() }
    }

    fun refreshAppsAndUsageAsync() {
        ioScope.launch {
            val safe = protectedPackages(appContext)
            _installedApps.value = UsageTracker.loadInstalledApps(appContext, safe)
            refreshUsageNow()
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
        if (UsageTracker.hasUsageAccess(appContext)) {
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
        val currentActive = active()
        val currentActiveMode = activeModeState()
        val hist = history()
        evaluateAchievementsLocked(hist)
        val nowElapsed = SystemClock.elapsedRealtime()
        parentExceptionsByPkg.entries.removeIf { it.value <= nowElapsed }
        val snap = StoreSnapshot(
            active = currentActive,
            history = hist,
            rules = rules(),
            plans = plans(),
            tasks = tasks(),
            subjects = subjects(),
            exams = exams(),
            unlockedAchievements = unlockedAchievements(),
            modes = modes(),
            activeMode = currentActiveMode,
            parentConfig = parentConfig(),
            youtubeItems = youtubeItems(),
            enabledBrowserCategories = enabledBrowserCategories(),
            chapters = chapters(),
            parentExceptionsUntilElapsed = HashMap(parentExceptionsByPkg),
            parentPinSet = vault.hasParentPin(),
            revision = _snapshot.value.revision + 1
        )
        _snapshot.value = snap
        runCatching { FocusWidgetProvider.updateAll(appContext) }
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
    fun active(): Session? {
        val s = readableDatabase.rawQuery("SELECT * FROM sessions WHERE finished IS NULL", null).use {
            if (it.moveToFirst()) it.session() else null
        }
        if (s != null && s.remaining(appContext) == 0L) {
            finish(s, complete = true)
            return null
        }
        return s
    }

    private fun android.database.Cursor.session() = Session(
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
        actual = getLong(10)
    )

    @Synchronized
    fun start(
        minutes: Int,
        subject: String,
        strict: Boolean,
        premium: Boolean,
        kind: String = "focus"
    ): Boolean {
        if (active() != null || minutes !in 1..180) return false
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val boot = bootCount(appContext)
        val rowId = writableDatabase.insert(
            "sessions",
            null,
            ContentValues().apply {
                put("start", nowWall)
                put("elapsed", nowElapsed)
                put("duration", minutes * MINUTE_MS)
                put("boot", boot)
                put("subject", subject.trim().ifBlank { "General" }.take(60))
                put("strict", if (strict) 1 else 0)
                put("premium", if (premium) 1 else 0)
                put("kind", kind)
            }
        )
        if (rowId != -1L) {
            if (kind == "focus") {
                val modeId = if (premium) "deep_focus" else "study"
                writableDatabase.insertWithOnConflict(
                    "active_mode",
                    null,
                    ContentValues().apply {
                        put("id", 1)
                        put("mode_id", modeId)
                        put("start_wall", nowWall)
                        put("start_elapsed", nowElapsed)
                        put("duration_ms", minutes * MINUTE_MS)
                        put("boot_count", boot)
                        put("paused", 0)
                        put("paused_at_elapsed", 0L)
                        put("accumulated_pause_ms", 0L)
                        put("stopwatch", 0)
                        put("subject", subject.trim().ifBlank { "General" }.take(60))
                    },
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            emitSnapshot()
            return true
        }
        return false
    }

    @Synchronized
    fun finish(s: Session, complete: Boolean = false) {
        val now = System.currentTimeMillis()
        val actual = if (complete) s.duration else (s.duration - s.remaining(appContext)).coerceIn(0L, s.duration)
        val finishedAt = if (complete) minOf(now, s.start + s.duration) else now
        writableDatabase.update(
            "sessions",
            ContentValues().apply {
                put("finished", finishedAt)
                put("actual", actual)
            },
            "id=? AND finished IS NULL",
            arrayOf(s.id.toString())
        )
        writableDatabase.delete("active_mode", null, null)
        emitSnapshot()
    }

    fun finishAsync(s: Session) {
        ioScope.launch { finish(s, complete = false) }
    }

    @Synchronized
    fun activeModeState(): ActiveModeState? {
        val state = readableDatabase.rawQuery(
            "SELECT mode_id,start_wall,start_elapsed,duration_ms,boot_count,paused,paused_at_elapsed,accumulated_pause_ms,stopwatch,subject FROM active_mode WHERE id=1",
            null
        ).use {
            if (!it.moveToFirst()) return null
            ActiveModeState(
                modeId = it.getString(0),
                clock = ActiveModeClock(
                    startWall = it.getLong(1),
                    startElapsed = it.getLong(2),
                    durationMs = it.getLong(3),
                    bootCount = it.getInt(4),
                    paused = it.getInt(5) == 1,
                    pausedAtElapsed = it.getLong(6),
                    accumulatedPauseMs = it.getLong(7),
                    stopwatchMode = it.getInt(8) == 1
                ),
                subject = it.getString(9)
            )
        }
        if (!state.clock.stopwatchMode &&
            state.clock.remaining(System.currentTimeMillis(), SystemClock.elapsedRealtime(), bootCount(appContext)) == 0L
        ) {
            finishActiveModeLocked(complete = true)
            return null
        }
        return state
    }

    fun startModeAsync(modeId: String, subject: String = "General", durationMinOverride: Int? = null, stopwatchMode: Boolean = false) {
        ioScope.launch { startModeLocked(modeId, subject, durationMinOverride, stopwatchMode) }
    }

    @Synchronized
    fun startModeLocked(modeId: String, subject: String = "General", durationMinOverride: Int? = null, stopwatchMode: Boolean = false): Boolean {
        val mode = modes().firstOrNull { it.id == modeId } ?: return false
        if (mode.futureScoped) return false
        val minutes = (durationMinOverride ?: mode.durationMin).coerceIn(1, 720)
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val boot = bootCount(appContext)
        val cleanSubject = subject.trim().ifBlank { "General" }.take(60)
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
                    put("duration_ms", minutes * MINUTE_MS)
                    put("boot_count", boot)
                    put("paused", 0)
                    put("paused_at_elapsed", 0L)
                    put("accumulated_pause_ms", 0L)
                    put("stopwatch", if (stopwatchMode) 1 else 0)
                    put("subject", cleanSubject)
                },
                SQLiteDatabase.CONFLICT_REPLACE
            )
        }
        if (active() == null && modeId != "kids") {
            val focusDur = if (stopwatchMode) 180 * MINUTE_MS else minOf(minutes, 180) * MINUTE_MS
            writableDatabase.insert(
                "sessions",
                null,
                ContentValues().apply {
                    put("start", nowWall)
                    put("elapsed", nowElapsed)
                    put("duration", focusDur)
                    put("boot", boot)
                    put("subject", cleanSubject)
                    put("strict", if (mode.strictMode) 1 else 0)
                    put("premium", 0)
                    put("kind", "focus")
                }
            )
        }
        emitSnapshot()
        return true
    }

    fun pauseActiveModeAsync() {
        ioScope.launch { pauseOrResumeActiveModeLocked(pause = true) }
    }

    fun resumeActiveModeAsync() {
        ioScope.launch { pauseOrResumeActiveModeLocked(pause = false) }
    }

    @Synchronized
    private fun pauseOrResumeActiveModeLocked(pause: Boolean) {
        val cur = activeModeState() ?: return
        val mode = modes().firstOrNull { it.id == cur.modeId }
        if (mode != null && !mode.allowPauseResume) return
        val nowElapsed = SystemClock.elapsedRealtime()
        val updated = if (pause) cur.clock.pause(nowElapsed) else cur.clock.resume(nowElapsed)
        writableDatabase.update(
            "active_mode",
            ContentValues().apply {
                put("paused", if (updated.paused) 1 else 0)
                put("paused_at_elapsed", updated.pausedAtElapsed)
                put("accumulated_pause_ms", updated.accumulatedPauseMs)
            },
            "id=1",
            null
        )
        emitSnapshot()
    }

    fun finishActiveModeAsync(complete: Boolean = false) {
        ioScope.launch { finishActiveModeLocked(complete) }
    }

    @Synchronized
    private fun finishActiveModeLocked(complete: Boolean) {
        val state = readableDatabase.rawQuery(
            "SELECT mode_id,start_wall,start_elapsed,duration_ms,boot_count,paused,paused_at_elapsed,accumulated_pause_ms,stopwatch,subject FROM active_mode WHERE id=1",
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
                    stopwatchMode = it.getInt(8) == 1
                ),
                subject = it.getString(9)
            )
        }
        writableDatabase.delete("active_mode", null, null)
        val openSession = readableDatabase.rawQuery("SELECT * FROM sessions WHERE finished IS NULL", null).use {
            if (it.moveToFirst()) it.session() else null
        }
        if (openSession != null) {
            val actual = if (state != null) {
                if (complete && !state.clock.stopwatchMode) state.clock.durationMs
                else state.clock.elapsed(System.currentTimeMillis(), SystemClock.elapsedRealtime(), bootCount(appContext))
            } else if (complete) {
                openSession.duration
            } else {
                (openSession.duration - openSession.remaining(appContext)).coerceIn(0L, openSession.duration)
            }
            writableDatabase.update(
                "sessions",
                ContentValues().apply {
                    put("finished", System.currentTimeMillis())
                    put("actual", actual.coerceAtLeast(0L))
                },
                "id=? AND finished IS NULL",
                arrayOf(openSession.id.toString())
            )
        }
        emitSnapshot()
    }

    fun history(): List<Session> =
        readableDatabase.rawQuery("SELECT * FROM sessions WHERE finished IS NOT NULL ORDER BY start DESC", null).use {
            buildList { while (it.moveToNext()) add(it.session()) }
        }

    fun modes(): List<ModeConfig> {
        val list = readableDatabase.rawQuery(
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
        return if (list.isEmpty()) ModeCatalog.defaultModes() else list
    }

    fun saveModeAsync(mode: ModeConfig) {
        ioScope.launch { saveModeSync(mode) }
    }

    @Synchronized
    private fun saveModeSync(mode: ModeConfig) {
        writableDatabase.insertWithOnConflict("modes", null, modeToValues(mode), SQLiteDatabase.CONFLICT_REPLACE)
        emitSnapshot()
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
                durationMin = durationMin.coerceIn(5, 360),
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

    fun addYouTubeItemAsync(item: YouTubeStudyItem) {
        ioScope.launch { addYouTubeItemSync(item) }
    }

    @Synchronized
    private fun addYouTubeItemSync(item: YouTubeStudyItem) {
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
            writableDatabase.delete("youtube_study_rules", "id=?", arrayOf(id.toString()))
            emitSnapshot()
        }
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
        readableDatabase.rawQuery("SELECT id,title,done,subject,priority FROM tasks ORDER BY done, priority DESC, id DESC", null).use {
            buildList {
                while (it.moveToNext()) {
                    add(Task(it.getLong(0), it.getString(1), it.getInt(2) == 1, it.getString(3), it.getInt(4)))
                }
            }
        }

    fun addTask(title: String, subject: String = "General", priority: Int = 1) {
        ioScope.launch { addTaskSync(title, subject, priority) }
    }

    @Synchronized
    private fun addTaskSync(title: String, subject: String, priority: Int) {
        if (title.isNotBlank()) {
            writableDatabase.insert(
                "tasks",
                null,
                ContentValues().apply {
                    put("title", title.trim().take(150))
                    put("subject", subject.trim().ifBlank { "General" }.take(60))
                    put("priority", priority.coerceIn(0, 2))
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

    @Synchronized
    fun exportLocalBackupJson(): String {
        val snap = _snapshot.value
        val root = JSONObject()
        root.put("schema", 4)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("subjects", JSONArray(snap.subjects))
        root.put(
            "tasks",
            JSONArray().apply {
                snap.tasks.forEach { t ->
                    put(JSONObject().put("title", t.title).put("done", t.done).put("subject", t.subject).put("priority", t.priority))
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
            "rules",
            JSONArray().apply {
                snap.rules.forEach { r ->
                    put(JSONObject().put("pkg", r.pkg).put("limit", r.limit).put("blocked", r.blocked).put("pause", r.pause))
                }
            }
        )
        root.put(
            "youtubeItems",
            JSONArray().apply {
                snap.youtubeItems.forEach { y ->
                    put(JSONObject().put("kind", y.kind.name).put("value", y.value).put("label", y.label))
                }
            }
        )
        return root.toString(2)
    }

    @Synchronized
    fun importLocalBackupJson(jsonStr: String): Boolean = runCatching {
        val root = JSONObject(jsonStr)
        if (root.optInt("schema", 0) < 1) return@runCatching false
        writableDatabase.transaction {
            root.optJSONArray("subjects")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim().take(60)
                    if (s.isNotBlank()) insertWithOnConflict("subjects", null, ContentValues().apply { put("name", s) }, SQLiteDatabase.CONFLICT_IGNORE)
                }
            }
            root.optJSONArray("tasks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title").trim().take(150)
                    if (title.isNotBlank()) {
                        insert("tasks", null, ContentValues().apply {
                            put("title", title)
                            put("done", if (o.optBoolean("done")) 1 else 0)
                            put("subject", o.optString("subject", "General").take(60))
                            put("priority", o.optInt("priority", 1).coerceIn(0, 2))
                        })
                    }
                }
            }
            root.optJSONArray("chapters")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title").trim().take(100)
                    if (title.isNotBlank()) {
                        insert("chapters", null, ContentValues().apply {
                            put("subject", o.optString("subject", "General").take(60))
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
                    val date = o.optString("examDate")
                    if (title.isNotBlank() && runCatching { LocalDate.parse(date) }.isSuccess) {
                        insert("exams", null, ContentValues().apply {
                            put("title", title)
                            put("subject", o.optString("subject", "General").take(60))
                            put("exam_date", date)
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
            root.optJSONArray("youtubeItems")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val value = o.optString("value").trim().take(120)
                    if (value.isNotBlank()) {
                        insert("youtube_study_rules", null, ContentValues().apply {
                            put("kind", o.optString("kind", "CHANNEL"))
                            put("value", value)
                            put("label", o.optString("label", value).take(80))
                            put("created_at", System.currentTimeMillis())
                        })
                    }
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
                "active_mode",
                "youtube_study_rules",
                "chapters",
                "browser_categories"
            ).forEach { delete(it, null, null) }
            execSQL("INSERT INTO subjects VALUES ('General')")
            seedModesIfEmpty(this)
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
