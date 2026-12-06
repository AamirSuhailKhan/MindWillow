package com.stillfocus.core

/**
 * Pure Kotlin RFC-8259 JSON reader/writer and schema 1..6 local backup codec.
 * Shared directly between Android [Store] and JVM unit tests so backup export,
 * preview, validation, malformed rejection, and foreign-key remapping execute
 * identical production logic without stubbing org.json.
 */
object LocalBackupCodec {
    const val MAX_BACKUP_CHARS = 2_000_000
    const val MAX_JSON_DEPTH = 32
    const val CURRENT_SCHEMA = 6

    private val FORBIDDEN_SECRET_KEYS = setOf(
        "install_token", "installToken", "pin", "pinHash", "parentPinHash",
        "recoveryCode", "recoveryHash", "enc_token_v1", "fallback_token_v1",
        "enc_parent_pin_hash_v1", "fallback_parent_pin_hash_v1",
        "enc_parent_pin_rec_v1", "fallback_parent_pin_rec_v1",
        "enc_sub_until_v1", "enc_pending_delete_v1", "keystore", "secret"
    )

    data class BackupPreviewData(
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

    data class BackupTaskRecord(
        val title: String,
        val done: Boolean,
        val subject: String,
        val priority: Int,
        val sourceRuleId: Long,
        val sourceRuleKind: String,
        val sourceRuleValue: String
    )

    data class BackupChapterRecord(
        val subject: String,
        val title: String,
        val completed: Boolean,
        val targetMinutes: Int
    )

    data class BackupExamRecord(
        val title: String,
        val subject: String,
        val examDate: String
    )

    data class BackupPlanRecord(
        val start: Int,
        val end: Int,
        val days: Int
    )

    data class BackupRuleRecord(
        val pkg: String,
        val limit: Int,
        val blocked: Boolean,
        val pause: Boolean
    )

    data class BackupYouTubeRecord(
        val kind: String,
        val value: String,
        val label: String,
        val subjectTag: String,
        val favorite: Boolean,
        val lastOpenedAt: Long,
        val note: String
    )

    data class BackupSessionRecord(
        val start: Long,
        val duration: Long,
        val subject: String,
        val strict: Boolean,
        val kind: String,
        val finished: Long,
        val actual: Long,
        val intention: String
    )

    data class BackupParentConfigRecord(
        val approvedApps: Set<String>,
        val appLimitsMin: Map<String, Int>,
        val schoolStartMin: Int,
        val schoolEndMin: Int,
        val schoolDaysMask: Int,
        val schoolEnabled: Boolean,
        val bedtimeStartMin: Int,
        val bedtimeEndMin: Int,
        val bedtimeDaysMask: Int,
        val bedtimeEnabled: Boolean,
        val restrictBrowser: Boolean,
        val safeBrowsing: Boolean,
        val allowYouTubeKids: Boolean,
        val youtubeKidsGuidedDone: Boolean
    )

    data class BackupPreferencesRecord(
        val hasGoal: Boolean = false,
        val goal: Int = 120,
        val hasShorts: Boolean = false,
        val shorts: Boolean = false,
        val hasDomains: Boolean = false,
        val domains: String = "",
        val hasAllowlistMode: Boolean = false,
        val allowlistMode: Boolean = false,
        val hasYtBlockHome: Boolean = false,
        val ytBlockHome: Boolean = true,
        val hasYtBlockComments: Boolean = false,
        val ytBlockComments: Boolean = true,
        val hasFloatingTimer: Boolean = false,
        val floatingTimer: Boolean = false,
        val hasDndAuto: Boolean = false,
        val dndAuto: Boolean = false,
        val hasAppearanceMode: Boolean = false,
        val appearanceMode: String = "",
        val hasCustomOverlayMsg: Boolean = false,
        val customOverlayMsg: String = "",
        val hasGentleBedtimeReminder: Boolean = false,
        val gentleBedtimeReminder: Boolean = false
    )

    data class ParsedBackup(
        val schema: Int,
        val exportedAt: Long,
        val subjects: List<String>,
        val youtubeItems: List<BackupYouTubeRecord>,
        val tasks: List<BackupTaskRecord>,
        val chapters: List<BackupChapterRecord>,
        val exams: List<BackupExamRecord>,
        val plans: List<BackupPlanRecord>,
        val rules: List<BackupRuleRecord>,
        val browserCategories: List<DomainCategory>,
        val modes: List<ModeConfig>,
        val history: List<BackupSessionRecord>,
        val achievements: List<String>,
        val studyPreferences: StudyPreferences?,
        val sessionTemplates: List<SessionTemplate>?,
        val parentConfig: BackupParentConfigRecord?,
        val preferences: BackupPreferencesRecord?
    )

    fun preview(jsonStr: String): BackupPreviewData? = runCatching {
        if (jsonStr.length > MAX_BACKUP_CHARS) return@runCatching null
        val root = JsonParser(jsonStr).parseObjectOrNull() ?: return@runCatching null
        val schema = root.intVal("schema", 0)
        if (schema !in 1..CURRENT_SCHEMA) return@runCatching null
        val modesArr = root.arrayVal("modes")
        var customCount = 0
        modesArr?.forEach { elem ->
            val id = (elem as? Map<*, *>)?.strVal("id").orEmpty()
            if (id.startsWith("custom_")) customCount++
        }
        BackupPreviewData(
            schema = schema,
            exportedAt = root.longVal("exportedAt", 0L),
            subjectsCount = root.arrayVal("subjects")?.size ?: 0,
            tasksCount = root.arrayVal("tasks")?.size ?: 0,
            chaptersCount = root.arrayVal("chapters")?.size ?: 0,
            examsCount = root.arrayVal("exams")?.size ?: 0,
            plansCount = root.arrayVal("plans")?.size ?: 0,
            customModesCount = customCount,
            rulesCount = root.arrayVal("rules")?.size ?: 0,
            youtubeRulesCount = root.arrayVal("youtubeItems")?.size ?: 0,
            historyCount = root.arrayVal("history")?.size ?: 0,
            includesParentConfig = root.containsKey("parentConfig") && root["parentConfig"] is Map<*, *>
        )
    }.getOrNull()

    fun parse(jsonStr: String): ParsedBackup? = runCatching {
        if (jsonStr.length > MAX_BACKUP_CHARS) return@runCatching null
        val root = JsonParser(jsonStr).parseObjectOrNull() ?: return@runCatching null
        val schema = root.intVal("schema", 0)
        if (schema !in 1..CURRENT_SCHEMA) return@runCatching null

        val subjects = root.arrayVal("subjects").orEmpty().mapNotNull {
            (it as? String)?.trim()?.take(60)?.takeIf { s -> s.isNotBlank() }
        }.distinct()

        val ytItems = root.arrayVal("youtubeItems").orEmpty().mapNotNull { elem ->
            val o = elem as? Map<*, *> ?: return@mapNotNull null
            val kind = o.strVal("kind", "CHANNEL").trim()
            val value = o.strVal("value").trim().take(120)
            if (value.isBlank()) return@mapNotNull null
            BackupYouTubeRecord(
                kind = kind,
                value = value,
                label = o.strVal("label", value).take(80),
                subjectTag = o.strVal("subjectTag", "General").take(60),
                favorite = o.boolVal("favorite", false),
                lastOpenedAt = o.longVal("lastOpenedAt", 0L).coerceAtLeast(0L),
                note = o.strVal("note", "").take(500)
            )
        }

        val tasks = root.arrayVal("tasks").orEmpty().mapNotNull { elem ->
            val o = elem as? Map<*, *> ?: return@mapNotNull null
            val title = o.strVal("title").trim().take(150)
            if (title.isBlank()) return@mapNotNull null
            BackupTaskRecord(
                title = title,
                done = o.boolVal("done", false),
                subject = o.strVal("subject", "General").trim().ifBlank { "General" }.take(60),
                priority = o.intVal("priority", 1).coerceIn(0, 2),
                sourceRuleId = o.longVal("sourceRuleId", 0L).coerceAtLeast(0L),
                sourceRuleKind = o.strVal("sourceRuleKind", "").trim(),
                sourceRuleValue = o.strVal("sourceRuleValue", "").trim()
            )
        }

        val chapters = root.arrayVal("chapters").orEmpty().mapNotNull { elem ->
            val o = elem as? Map<*, *> ?: return@mapNotNull null
            val title = o.strVal("title").trim().take(100)
            if (title.isBlank()) return@mapNotNull null
            BackupChapterRecord(
                subject = o.strVal("subject", "General").trim().ifBlank { "General" }.take(60),
                title = title,
                completed = o.boolVal("completed", false),
                targetMinutes = o.intVal("targetMinutes", 45).coerceIn(10, 300)
            )
        }

        val exams = root.arrayVal("exams").orEmpty().mapNotNull { elem ->
            val o = elem as? Map<*, *> ?: return@mapNotNull null
            val title = o.strVal("title").trim().take(80)
            val date = o.strVal("examDate").trim()
            if (title.isBlank() || date.isBlank()) return@mapNotNull null
            BackupExamRecord(
                title = title,
                subject = o.strVal("subject", "General").trim().ifBlank { "General" }.take(60),
                examDate = date
            )
        }

        val plans = root.arrayVal("plans").orEmpty().mapNotNull { elem ->
            val o = elem as? Map<*, *> ?: return@mapNotNull null
            val start = o.intVal("start", -1)
            val end = o.intVal("end", -1)
            val days = o.intVal("days", 0)
            if (start !in 0..1439 || end !in 0..1439 || start == end || days !in 1..127) return@mapNotNull null
            BackupPlanRecord(start, end, days)
        }

        val rules = root.arrayVal("rules").orEmpty().mapNotNull { elem ->
            val o = elem as? Map<*, *> ?: return@mapNotNull null
            val pkg = o.strVal("pkg").trim()
            if (pkg.isBlank()) return@mapNotNull null
            BackupRuleRecord(
                pkg = pkg,
                limit = o.intVal("limit", 0).coerceIn(0, 1440),
                blocked = o.boolVal("blocked", true),
                pause = o.boolVal("pause", false)
            )
        }

        val categories = root.arrayVal("browserCategories").orEmpty().mapNotNull { elem ->
            val name = (elem as? String)?.trim() ?: return@mapNotNull null
            runCatching { DomainCategory.valueOf(name) }.getOrNull()
        }.distinct()

        val modes = root.arrayVal("modes").orEmpty().mapNotNull { elem ->
            val o = elem as? Map<*, *> ?: return@mapNotNull null
            val id = o.strVal("id").trim()
            if (id.isBlank() || id == "group_study" || id == "kids") return@mapNotNull null
            ModeConfig(
                id = id,
                templateKey = o.strVal("templateKey", "custom"),
                name = o.strVal("name", "Custom Mode").trim().ifBlank { "Custom Mode" }.take(40),
                iconKey = o.strVal("iconKey", "tune"),
                colorHex = o.strVal("colorHex", "#1E5641"),
                category = runCatching { ModeCategory.valueOf(o.strVal("category")) }.getOrDefault(ModeCategory.CUSTOM),
                durationMin = o.intVal("durationMin", 25).coerceIn(1, 720),
                allowlistMode = o.boolVal("allowlistMode", false),
                apps = o.strSet("apps"),
                appLimitsMin = o.intMap("appLimitsMin"),
                appLaunchLimits = o.intMap("appLaunchLimits"),
                blockShorts = o.boolVal("blockShorts", false),
                blockReels = o.boolVal("blockReels", false),
                blockUnsafeDomains = o.boolVal("blockUnsafeDomains", false),
                youtubeStudyOnly = o.boolVal("youtubeStudyOnly", false),
                browserAllowlistMode = o.boolVal("browserAllowlistMode", false),
                domains = o.strSet("domains"),
                strictMode = o.boolVal("strictMode", false),
                allowEmergency = o.boolVal("allowEmergency", true),
                allowPauseResume = o.boolVal("allowPauseResume", true),
                mindfulPauseApps = o.strSet("mindfulPauseApps"),
                dndSuggested = o.boolVal("dndSuggested", false),
                scheduleStartMin = o.intVal("scheduleStartMin", 0).coerceIn(0, 1439),
                scheduleEndMin = o.intVal("scheduleEndMin", 0).coerceIn(0, 1439),
                scheduleDays = daysFromMaskCore(o.intVal("scheduleDays", 0)),
                scheduleEnabled = o.boolVal("scheduleEnabled", false),
                favorite = o.boolVal("favorite", false),
                enabled = o.boolVal("enabled", true)
            ).sanitizeForSave()
        }

        val history = root.arrayVal("history").orEmpty().mapNotNull { elem ->
            val o = elem as? Map<*, *> ?: return@mapNotNull null
            val start = o.longVal("start", 0L)
            val duration = o.longVal("duration", 0L)
            val kind = o.strVal("kind", "focus")
            if (start <= 0L || duration <= 0L) return@mapNotNull null
            BackupSessionRecord(
                start = start,
                duration = duration,
                subject = o.strVal("subject", "General").take(60),
                strict = o.boolVal("strict", false),
                kind = kind,
                finished = o.longVal("finished", start),
                actual = o.longVal("actual", 0L).coerceAtLeast(0L),
                intention = o.strVal("intention", "").take(120)
            )
        }

        val achievements = root.arrayVal("achievements").orEmpty().mapNotNull {
            (it as? String)?.trim()?.takeIf { id -> id.isNotBlank() }
        }.distinct()

        val studyPrefs = root.objVal("studyPreferences")?.let { sp ->
            StudyPreferences(
                schoolLevel = sp.strVal("schoolLevel", "").trim().take(60),
                examTracks = sp.arrayVal("examTracks").orEmpty().mapNotNull { e ->
                    parseStudyCategoryToken((e as? String).orEmpty())
                }.toSet(),
                subjects = sp.arrayVal("subjects").orEmpty().mapNotNull { e ->
                    parseStudyCategoryToken((e as? String).orEmpty())
                }.toSet(),
                preferredLanguage = sp.strVal("preferredLanguage", "en").trim().ifBlank { "en" }.take(10),
                learningGoal = sp.strVal("learningGoal", "").trim().take(120),
                setupDone = sp.boolVal("setupDone", false)
            )
        }

        val templates = if (root.containsKey("sessionTemplates")) {
            root.arrayVal("sessionTemplates").orEmpty().mapNotNull { elem ->
                val o = elem as? Map<*, *> ?: return@mapNotNull null
                val id = o.strVal("id").trim().take(48)
                val name = o.strVal("name").trim().take(40)
                if (id.isBlank() || name.isBlank()) return@mapNotNull null
                SessionTemplate(
                    id = id,
                    name = name,
                    modeId = o.strVal("modeId", "study").take(40),
                    durationMin = o.intVal("durationMin", 45).coerceIn(1, 720),
                    kind = o.strVal("kind", "focus").take(20),
                    subject = o.strVal("subject", "General").take(60),
                    strict = o.boolVal("strict", false),
                    intention = o.strVal("intention", "").take(120)
                )
            }
        } else null

        val parentCfg = root.objVal("parentConfig")?.let { pc ->
            val apps = pc.strSet("approvedApps").ifEmpty { setOf(YOUTUBE_KIDS_PKG) }
            BackupParentConfigRecord(
                approvedApps = apps,
                appLimitsMin = pc.intMap("appLimitsMin"),
                schoolStartMin = pc.intVal("schoolStartMin", 9 * 60).coerceIn(0, 1439),
                schoolEndMin = pc.intVal("schoolEndMin", 15 * 60).coerceIn(0, 1439),
                schoolDaysMask = pc.intVal("schoolDaysMask", 31).coerceIn(0, 127),
                schoolEnabled = pc.boolVal("schoolEnabled", false),
                bedtimeStartMin = pc.intVal("bedtimeStartMin", 21 * 60).coerceIn(0, 1439),
                bedtimeEndMin = pc.intVal("bedtimeEndMin", 7 * 60).coerceIn(0, 1439),
                bedtimeDaysMask = pc.intVal("bedtimeDaysMask", 127).coerceIn(0, 127),
                bedtimeEnabled = pc.boolVal("bedtimeEnabled", false),
                restrictBrowser = pc.boolVal("restrictBrowser", true),
                safeBrowsing = pc.boolVal("safeBrowsing", true),
                allowYouTubeKids = pc.boolVal("allowYouTubeKids", true),
                youtubeKidsGuidedDone = pc.boolVal("youtubeKidsGuidedDone", false)
            )
        }

        val prefs = root.objVal("preferences")?.let { p ->
            BackupPreferencesRecord(
                hasGoal = p.containsKey("goal"),
                goal = p.intVal("goal", 120).coerceIn(15, 720),
                hasShorts = p.containsKey("shorts"),
                shorts = p.boolVal("shorts", false),
                hasDomains = p.containsKey("domains"),
                domains = p.strVal("domains", ""),
                hasAllowlistMode = p.containsKey("allowlist_mode"),
                allowlistMode = p.boolVal("allowlist_mode", false),
                hasYtBlockHome = p.containsKey("yt_block_home"),
                ytBlockHome = p.boolVal("yt_block_home", true),
                hasYtBlockComments = p.containsKey("yt_block_comments"),
                ytBlockComments = p.boolVal("yt_block_comments", true),
                hasFloatingTimer = p.containsKey("floating_timer"),
                floatingTimer = p.boolVal("floating_timer", false),
                hasDndAuto = p.containsKey("dnd_auto"),
                dndAuto = p.boolVal("dnd_auto", false),
                hasAppearanceMode = p.containsKey("appearance_mode"),
                appearanceMode = p.strVal("appearance_mode", ""),
                hasCustomOverlayMsg = p.containsKey("custom_overlay_msg"),
                customOverlayMsg = p.strVal("custom_overlay_msg", "").take(120),
                hasGentleBedtimeReminder = p.containsKey("gentle_bedtime_reminder"),
                gentleBedtimeReminder = p.boolVal("gentle_bedtime_reminder", false)
            )
        }

        ParsedBackup(
            schema = schema,
            exportedAt = root.longVal("exportedAt", 0L),
            subjects = subjects,
            youtubeItems = ytItems,
            tasks = tasks,
            chapters = chapters,
            exams = exams,
            plans = plans,
            rules = rules,
            browserCategories = categories,
            modes = modes,
            history = history,
            achievements = achievements,
            studyPreferences = studyPrefs,
            sessionTemplates = templates,
            parentConfig = parentCfg,
            preferences = prefs
        )
    }.getOrNull()

    fun resolveTaskRuleId(
        task: BackupTaskRecord,
        ytIdByKindValue: Map<Pair<String, String>, Long>
    ): Long {
        if (task.sourceRuleKind.isBlank() || task.sourceRuleValue.isBlank()) return 0L
        return ytIdByKindValue[task.sourceRuleKind to task.sourceRuleValue] ?: 0L
    }

    fun containsForbiddenSecrets(jsonStr: String): Boolean {
        val obj = runCatching { JsonParser(jsonStr).parseObjectOrNull() }.getOrNull() ?: return false
        fun scan(v: Any?, depth: Int = 0): Boolean {
            if (depth > MAX_JSON_DEPTH) return false
            return when (v) {
                is Map<*, *> -> v.any { (k, inner) ->
                    (k is String && k in FORBIDDEN_SECRET_KEYS) || scan(inner, depth + 1)
                }
                is List<*> -> v.any { scan(it, depth + 1) }
                else -> false
            }
        }
        return scan(obj)
    }

    fun encode(data: ParsedBackup): String {
        val root = linkedMapOf<String, Any?>(
            "schema" to CURRENT_SCHEMA,
            "exportedAt" to data.exportedAt,
            "subjects" to data.subjects,
            "tasks" to data.tasks.map { t ->
                linkedMapOf(
                    "title" to t.title,
                    "done" to t.done,
                    "subject" to t.subject,
                    "priority" to t.priority,
                    "sourceRuleId" to t.sourceRuleId,
                    "sourceRuleKind" to t.sourceRuleKind,
                    "sourceRuleValue" to t.sourceRuleValue
                )
            },
            "chapters" to data.chapters.map { c ->
                linkedMapOf(
                    "subject" to c.subject,
                    "title" to c.title,
                    "completed" to c.completed,
                    "targetMinutes" to c.targetMinutes
                )
            },
            "exams" to data.exams.map { e ->
                linkedMapOf(
                    "title" to e.title,
                    "subject" to e.subject,
                    "examDate" to e.examDate
                )
            },
            "plans" to data.plans.map { p ->
                linkedMapOf("start" to p.start, "end" to p.end, "days" to p.days)
            },
            "modes" to data.modes.filter { !it.futureScoped }.map { m ->
                linkedMapOf(
                    "id" to m.id,
                    "templateKey" to m.templateKey,
                    "name" to m.name,
                    "iconKey" to m.iconKey,
                    "colorHex" to m.colorHex,
                    "category" to m.category.name,
                    "durationMin" to m.durationMin,
                    "allowlistMode" to m.allowlistMode,
                    "apps" to m.apps.toList(),
                    "appLimitsMin" to m.appLimitsMin,
                    "appLaunchLimits" to m.appLaunchLimits,
                    "blockShorts" to m.blockShorts,
                    "blockReels" to m.blockReels,
                    "blockUnsafeDomains" to m.blockUnsafeDomains,
                    "youtubeStudyOnly" to m.youtubeStudyOnly,
                    "browserAllowlistMode" to m.browserAllowlistMode,
                    "domains" to m.domains.toList(),
                    "strictMode" to m.strictMode,
                    "allowEmergency" to m.allowEmergency,
                    "allowPauseResume" to m.allowPauseResume,
                    "mindfulPauseApps" to m.mindfulPauseApps.toList(),
                    "dndSuggested" to m.dndSuggested,
                    "scheduleStartMin" to m.scheduleStartMin,
                    "scheduleEndMin" to m.scheduleEndMin,
                    "scheduleDays" to maskFromDaysCore(m.scheduleDays),
                    "scheduleEnabled" to m.scheduleEnabled,
                    "favorite" to m.favorite,
                    "enabled" to m.enabled
                )
            },
            "rules" to data.rules.map { r ->
                linkedMapOf("pkg" to r.pkg, "limit" to r.limit, "blocked" to r.blocked, "pause" to r.pause)
            },
            "browserCategories" to data.browserCategories.map { it.name },
            "youtubeItems" to data.youtubeItems.map { y ->
                linkedMapOf(
                    "kind" to y.kind,
                    "value" to y.value,
                    "label" to y.label,
                    "subjectTag" to y.subjectTag,
                    "favorite" to y.favorite,
                    "lastOpenedAt" to y.lastOpenedAt,
                    "note" to y.note
                )
            },
            "history" to data.history.map { h ->
                linkedMapOf(
                    "start" to h.start,
                    "duration" to h.duration,
                    "subject" to h.subject,
                    "strict" to h.strict,
                    "kind" to h.kind,
                    "finished" to h.finished,
                    "actual" to h.actual,
                    "intention" to h.intention
                )
            },
            "achievements" to data.achievements
        )
        data.parentConfig?.let { pc ->
            root["parentConfig"] = linkedMapOf(
                "approvedApps" to pc.approvedApps.toList(),
                "appLimitsMin" to pc.appLimitsMin,
                "schoolStartMin" to pc.schoolStartMin,
                "schoolEndMin" to pc.schoolEndMin,
                "schoolDaysMask" to pc.schoolDaysMask,
                "schoolEnabled" to pc.schoolEnabled,
                "bedtimeStartMin" to pc.bedtimeStartMin,
                "bedtimeEndMin" to pc.bedtimeEndMin,
                "bedtimeDaysMask" to pc.bedtimeDaysMask,
                "bedtimeEnabled" to pc.bedtimeEnabled,
                "restrictBrowser" to pc.restrictBrowser,
                "safeBrowsing" to pc.safeBrowsing,
                "allowYouTubeKids" to pc.allowYouTubeKids,
                "youtubeKidsGuidedDone" to pc.youtubeKidsGuidedDone
            )
        }
        data.preferences?.let { pr ->
            root["preferences"] = linkedMapOf(
                "goal" to pr.goal,
                "shorts" to pr.shorts,
                "domains" to pr.domains,
                "allowlist_mode" to pr.allowlistMode,
                "yt_block_home" to pr.ytBlockHome,
                "yt_block_comments" to pr.ytBlockComments,
                "floating_timer" to pr.floatingTimer,
                "dnd_auto" to pr.dndAuto,
                "appearance_mode" to pr.appearanceMode,
                "custom_overlay_msg" to pr.customOverlayMsg,
                "gentle_bedtime_reminder" to pr.gentleBedtimeReminder
            )
        }
        data.studyPreferences?.let { sp ->
            root["studyPreferences"] = linkedMapOf(
                "schoolLevel" to sp.schoolLevel,
                "examTracks" to sp.examTracks.map { it.name },
                "subjects" to sp.subjects.map { it.name },
                "preferredLanguage" to sp.preferredLanguage,
                "learningGoal" to sp.learningGoal,
                "setupDone" to sp.setupDone
            )
        }
        data.sessionTemplates?.let { list ->
            root["sessionTemplates"] = list.map { t ->
                linkedMapOf(
                    "id" to t.id,
                    "name" to t.name,
                    "modeId" to t.modeId,
                    "durationMin" to t.durationMin,
                    "kind" to t.kind,
                    "subject" to t.subject,
                    "strict" to t.strict,
                    "intention" to t.intention
                )
            }
        }
        return JsonWriter.write(root, indent = 2)
    }

    private fun maskFromDaysCore(days: Set<java.time.DayOfWeek>): Int =
        days.fold(0) { acc, d -> acc or (1 shl (d.value - 1)) }

    private fun daysFromMaskCore(mask: Int): Set<java.time.DayOfWeek> =
        java.time.DayOfWeek.entries.filter { (mask and (1 shl (it.value - 1))) != 0 }.toSet()

    private fun Map<*, *>.strVal(key: String, default: String = ""): String =
        (this[key] as? String) ?: default

    private fun Map<*, *>.boolVal(key: String, default: Boolean = false): Boolean =
        when (val v = this[key]) {
            is Boolean -> v
            is Number -> v.toInt() != 0
            is String -> v.equals("true", ignoreCase = true)
            else -> default
        }

    private fun Map<*, *>.intVal(key: String, default: Int = 0): Int =
        when (val v = this[key]) {
            is Number -> v.toInt()
            is String -> v.toIntOrNull() ?: default
            else -> default
        }

    private fun Map<*, *>.longVal(key: String, default: Long = 0L): Long =
        when (val v = this[key]) {
            is Number -> v.toLong()
            is String -> v.toLongOrNull() ?: default
            else -> default
        }

    private fun Map<*, *>.arrayVal(key: String): List<Any?>? = this[key] as? List<*>

    private fun Map<*, *>.objVal(key: String): Map<*, *>? = this[key] as? Map<*, *>

    private fun Map<*, *>.strSet(key: String): Set<String> =
        arrayVal(key).orEmpty().mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotBlank() } }.toSet()

    private fun Map<*, *>.intMap(key: String): Map<String, Int> {
        val m = objVal(key) ?: return emptyMap()
        return m.entries.mapNotNull { (k, v) ->
            val ks = k as? String ?: return@mapNotNull null
            val vi = (v as? Number)?.toInt() ?: (v as? String)?.toIntOrNull() ?: return@mapNotNull null
            if (vi >= 0) ks to vi else null
        }.toMap()
    }

    private class JsonParser(private val src: String) {
        private var pos = 0

        fun parseObjectOrNull(): Map<String, Any?>? {
            skipWs()
            if (pos >= src.length || src[pos] != '{') return null
            val obj = parseObject(0)
            skipWs()
            return if (pos == src.length) obj else null
        }

        private fun parseValue(depth: Int): Any? {
            if (depth > MAX_JSON_DEPTH) throw IllegalArgumentException("JSON nesting exceeds maximum depth")
            skipWs()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected EOF")
            return when (val c = src[pos]) {
                '{' -> parseObject(depth + 1)
                '[' -> parseArray(depth + 1)
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char $c")
            }
        }

        private fun parseObject(depth: Int): Map<String, Any?> {
            if (depth > MAX_JSON_DEPTH) throw IllegalArgumentException("JSON nesting exceeds maximum depth")
            pos++ // '{'
            skipWs()
            val out = LinkedHashMap<String, Any?>()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return out
            }
            while (true) {
                skipWs()
                if (pos >= src.length || src[pos] != '"') throw IllegalArgumentException("Expected key")
                val key = parseString()
                skipWs()
                if (pos >= src.length || src[pos] != ':') throw IllegalArgumentException("Expected :")
                pos++
                out[key] = parseValue(depth)
                skipWs()
                if (pos >= src.length) throw IllegalArgumentException("Unterminated object")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> { pos++; return out }
                    else -> throw IllegalArgumentException("Expected , or }")
                }
            }
        }

        private fun parseArray(depth: Int): List<Any?> {
            if (depth > MAX_JSON_DEPTH) throw IllegalArgumentException("JSON nesting exceeds maximum depth")
            pos++ // '['
            skipWs()
            val out = ArrayList<Any?>()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return out
            }
            while (true) {
                out.add(parseValue(depth))
                skipWs()
                if (pos >= src.length) throw IllegalArgumentException("Unterminated array")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> { pos++; return out }
                    else -> throw IllegalArgumentException("Expected , or ]")
                }
            }
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                if (c == '"') return sb.toString()
                if (c == '\\') {
                    if (pos >= src.length) throw IllegalArgumentException("Bad escape")
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > src.length) throw IllegalArgumentException("Bad unicode")
                            sb.append(src.substring(pos, pos + 4).toInt(16).toChar())
                            pos += 4
                        }
                        else -> throw IllegalArgumentException("Bad escape $esc")
                    }
                } else {
                    sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseLiteral(lit: String, value: Any?): Any? {
            if (!src.startsWith(lit, pos)) throw IllegalArgumentException("Bad literal")
            pos += lit.length
            return value
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }

    private object JsonWriter {
        fun write(v: Any?, indent: Int = 2, depth: Int = 0): String = when (v) {
            null -> "null"
            is Boolean, is Number -> v.toString()
            is String -> escape(v)
            is Map<*, *> -> {
                if (v.isEmpty()) "{}"
                else buildString {
                    append("{\n")
                    val pad = " ".repeat((depth + 1) * indent)
                    val endPad = " ".repeat(depth * indent)
                    var first = true
                    for ((k, inner) in v) {
                        if (!first) append(",\n")
                        first = false
                        append(pad).append(escape(k.toString())).append(": ").append(write(inner, indent, depth + 1))
                    }
                    append('\n').append(endPad).append('}')
                }
            }
            is Collection<*> -> {
                if (v.isEmpty()) "[]"
                else buildString {
                    append("[\n")
                    val pad = " ".repeat((depth + 1) * indent)
                    val endPad = " ".repeat(depth * indent)
                    var first = true
                    for (item in v) {
                        if (!first) append(",\n")
                        first = false
                        append(pad).append(write(item, indent, depth + 1))
                    }
                    append('\n').append(endPad).append(']')
                }
            }
            else -> escape(v.toString())
        }

        private fun escape(s: String): String = buildString(s.length + 2) {
            append('"')
            for (c in s) {
                when (c) {
                    '"' -> append("\\\"")
                    '\\' -> append("\\\\")
                    '\b' -> append("\\b")
                    '\u000C' -> append("\\f")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> if (c.code < 0x20) append("\\u%04x".format(c.code)) else append(c)
                }
            }
            append('"')
        }
    }
}
