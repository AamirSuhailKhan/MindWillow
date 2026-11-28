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
import com.stillfocus.core.FocusClock
import com.stillfocus.core.MINUTE_MS
import com.stillfocus.core.Schedule
import com.stillfocus.core.calculateStreak
import com.stillfocus.core.gardenSummary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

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

data class Task(
    val id: Long,
    val title: String,
    val done: Boolean,
    val subject: String = "General",
    val priority: Int = 1
)

data class Rule(
    val pkg: String,
    val limit: Int,
    val blocked: Boolean = true,
    val pause: Boolean = false
)
data class Plan(val id:Long, val start:Int, val end:Int, val days:Int)
data class ExamItem(val id: Long, val title: String, val subject: String, val examDate: String)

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
    val revision: Int = 0
)

fun bootCount(c: Context): Int = Settings.Global.getInt(c.contentResolver, Settings.Global.BOOT_COUNT, -1)

class Store private constructor(context: Context) : SQLiteOpenHelper(context.applicationContext, "stillfocus.db", null, 3) {
    private val appContext: Context = context.applicationContext
    val prefs: SharedPreferences = appContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _snapshot = MutableStateFlow(StoreSnapshot())
    val snapshot: StateFlow<StoreSnapshot> = _snapshot.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _todayUsage = MutableStateFlow<List<AppUsageInfo>>(emptyList())
    val todayUsage: StateFlow<List<AppUsageInfo>> = _todayUsage.asStateFlow()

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
    }

    private fun createV2Tables(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS exams(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,subject TEXT NOT NULL,exam_date TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS pending_spends(request_id TEXT PRIMARY KEY,minutes INTEGER NOT NULL,subject TEXT NOT NULL,strict INTEGER NOT NULL,kind TEXT NOT NULL,state TEXT NOT NULL,created_at INTEGER NOT NULL,updated_at INTEGER NOT NULL,error_msg TEXT)")
        db.execSQL("CREATE TABLE IF NOT EXISTS usage_daily(day TEXT NOT NULL,pkg TEXT NOT NULL,ms INTEGER NOT NULL,PRIMARY KEY(day,pkg))")
        db.execSQL("CREATE TABLE IF NOT EXISTS unlocked_achievements(id TEXT PRIMARY KEY,unlocked_at INTEGER NOT NULL)")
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
        val hist = history()
        evaluateAchievementsLocked(hist)
        val snap = StoreSnapshot(
            active = currentActive,
            history = hist,
            rules = rules(),
            plans = plans(),
            tasks = tasks(),
            subjects = subjects(),
            exams = exams(),
            unlockedAchievements = unlockedAchievements(),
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
        val rowId = writableDatabase.insert(
            "sessions",
            null,
            ContentValues().apply {
                put("start", System.currentTimeMillis())
                put("elapsed", SystemClock.elapsedRealtime())
                put("duration", minutes * MINUTE_MS)
                put("boot", bootCount(appContext))
                put("subject", subject.trim().ifBlank { "General" }.take(60))
                put("strict", if (strict) 1 else 0)
                put("premium", if (premium) 1 else 0)
                put("kind", kind)
            }
        )
        if (rowId != -1L) {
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
        emitSnapshot()
    }

    fun finishAsync(s: Session) {
        ioScope.launch { finish(s, complete = false) }
    }

    fun history(): List<Session> =
        readableDatabase.rawQuery("SELECT * FROM sessions WHERE finished IS NOT NULL ORDER BY start DESC", null).use {
            buildList { while (it.moveToNext()) add(it.session()) }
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
            val daySet = DayOfWeek.entries.filter { (p.days and (1 shl (it.value - 1))) != 0 }.toSet()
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
                "unlocked_achievements"
            ).forEach { delete(it, null, null) }
            execSQL("INSERT INTO subjects VALUES ('General')")
        }
        prefs.edit { clear() }
        emitSnapshot()
    }

    companion object {
        fun create(c: Context): Store = Store(c.applicationContext)
        fun get(c: Context): Store = (c.applicationContext as StillFocusApp).store
        fun isScheduleActive(plans: List<Plan>, now: LocalDateTime = LocalDateTime.now()): Boolean =
            plans.any { p ->
                val daySet = DayOfWeek.entries.filter { (p.days and (1 shl (it.value - 1))) != 0 }.toSet()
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
