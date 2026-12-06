package com.stillfocus.core

/**
 * Independent user-configured app block rule with its own lifecycle and monotonic clock.
 * Neither focus session transitions, pause actions, Return Home navigation, nor overlay dismissal
 * can alter or cancel this rule while active.
 */
data class TimedAppBlock(
    val packages: Set<String>,
    val clock: FocusClock?,
    val updatedAtWallMs: Long = 0L
) {
    fun isActive(nowWall: Long, nowElapsed: Long, boot: Int): Boolean =
        packages.isNotEmpty() && (clock == null || clock.remaining(nowWall, nowElapsed, boot) > 0L)

    fun remaining(nowWall: Long, nowElapsed: Long, boot: Int): Long? =
        clock?.remaining(nowWall, nowElapsed, boot)

    fun decision(
        pkg: String,
        own: String,
        protected: Set<String>,
        nowWall: Long,
        nowElapsed: Long,
        boot: Int
    ): PolicyDecision? =
        if (pkg in packages && safePackage(pkg, own, protected) && isActive(nowWall, nowElapsed, boot)) {
            PolicyDecision(
                action = BlockAction.BLOCK_FULL,
                reasonCode = "timed_app_block",
                remainingMs = remaining(nowWall, nowElapsed, boot),
                strict = false,
                enforceWithoutEmergency = true
            )
        } else {
            null
        }
}

/**
 * Botanical species grown during real focus sessions and stored in the personal Living Garden.
 * Every listed species is unlocked and backed by distinct native Canvas artwork.
 */
enum class PlantSpecies(
    val key: String,
    val displayNameEn: String,
    val displayNameHi: String
) {
    SUNFLOWER("sunflower", "Sunflower", "सूरजमुखी"),
    DAISY("daisy", "Garden Daisy", "गुलबहार"),
    LAVENDER("lavender", "Lavender", "लैवेंडर"),
    TULIP("tulip", "Spring Tulip", "ट्यूलिप"),
    FERN("fern", "Woodland Fern", "फर्न"),
    BONSAI("bonsai", "Mini Bonsai", "बोनसाई"),
    SUCCULENT("succulent", "Jade Succulent", "जेड पौधा"),
    CHERRY_BLOSSOM("cherry_blossom", "Cherry Blossom", "चेरी ब्लॉसम"),
    SMALL_OAK("small_oak", "Small Oak", "छोटा ओक"),
    PEACE_LILY("peace_lily", "Peace Lily", "पीस लिली");

    companion object {
        fun fromKey(raw: String?): PlantSpecies =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: SUNFLOWER
    }
}

/**
 * Authoritative focus-to-plant progression math.
 * Growth is strictly derived from persisted focus session progress rather than an independent UI timer.
 */
object LivingPlantGrowth {
    const val STOPWATCH_MILESTONE_MS: Long = 60L * MINUTE_MS
    const val STOPWATCH_TARGET_SENTINEL_MS: Long = 720L * MINUTE_MS

    /**
     * Authoritative completion eligibility shared across Living Garden plant rewards,
     * Insights completion stats, and strict achievement evaluations.
     */
    fun isEligibleCompletedSession(
        kind: String,
        actualMs: Long,
        targetDurationMs: Long,
        finishedAt: Long?
    ): Boolean {
        if (kind != "focus" || finishedAt == null || targetDurationMs <= 0L) return false
        val requiredMs = if (targetDurationMs >= STOPWATCH_TARGET_SENTINEL_MS) STOPWATCH_MILESTONE_MS else targetDurationMs
        return actualMs >= requiredMs
    }

    fun fraction(
        active: Boolean,
        isBreak: Boolean,
        stopwatch: Boolean,
        displayMs: Long,
        durationMs: Long
    ): Float {
        if (!active || isBreak) return 0f
        val safeDur = durationMs.coerceAtLeast(1L)
        val elapsed = if (stopwatch) {
            displayMs.coerceAtLeast(0L)
        } else {
            (safeDur - displayMs.coerceIn(0L, safeDur)).coerceAtLeast(0L)
        }
        val target = if (stopwatch) STOPWATCH_MILESTONE_MS else safeDur
        return (elapsed.toDouble() / target.toDouble()).coerceIn(0.0, 1.0).toFloat()
    }

    /** Maps 0f..1f progress into 6 natural growth stages: 0=Seed..5=Bloom. */
    fun stageIndex(fraction: Float): Int {
        val g = fraction.coerceIn(0f, 1f)
        return when {
            g <= 0.005f -> 0
            g <= 0.20f -> 1
            g <= 0.40f -> 2
            g <= 0.65f -> 3
            g <= 0.85f -> 4
            else -> 5
        }
    }

    fun speciesForSession(
        sessionId: Long,
        subject: String,
        intention: String
    ): PlantSpecies {
        val tagPrefix = "[plant:"
        val idx = intention.indexOf(tagPrefix)
        if (idx >= 0) {
            val end = intention.indexOf(']', idx + tagPrefix.length)
            if (end > idx + tagPrefix.length) {
                return PlantSpecies.fromKey(intention.substring(idx + tagPrefix.length, end))
            }
        }
        val hash = ((sessionId xor subject.hashCode().toLong()) and 0x7FFFFFFFL).toInt()
        return PlantSpecies.entries[hash % PlantSpecies.entries.size]
    }

    fun stripPlantTag(intention: String): String =
        intention.replace(Regex("\\[plant:[a-z_]+]\\s*"), "").trim()

    fun attachPlantTag(intention: String, species: PlantSpecies): String {
        val clean = stripPlantTag(intention)
        val tag = "[plant:${species.key}]"
        return if (clean.isBlank()) tag else "$tag $clean".take(120)
    }
}

/**
 * Sanitized evaluation record for blocking diagnostics. Never captures screen text or private content.
 */
data class BlockingDiagnosticRecord(
    val timestampElapsedMs: Long,
    val foregroundPkg: String,
    val ruleId: String,
    val ruleSource: String,
    val ruleExpiresAtWallMs: Long?,
    val policyGeneration: Long,
    val serviceBound: Boolean,
    val bypassActive: Boolean,
    val decisionAction: BlockAction,
    val overlayState: String,
    val reasonCode: String
)

object BlockingDiagnosticLog {
    private const val MAX_ENTRIES = 50
    private val entries = java.util.ArrayDeque<BlockingDiagnosticRecord>(MAX_ENTRIES)

    @Synchronized
    fun record(entry: BlockingDiagnosticRecord) {
        val prev = entries.lastOrNull()
        if (prev != null &&
            prev.foregroundPkg == entry.foregroundPkg &&
            prev.decisionAction == entry.decisionAction &&
            prev.reasonCode == entry.reasonCode &&
            prev.overlayState == entry.overlayState &&
            prev.policyGeneration == entry.policyGeneration
        ) {
            return
        }
        if (entries.size >= MAX_ENTRIES) entries.removeFirst()
        entries.addLast(entry)
    }

    @Synchronized
    fun snapshot(): List<BlockingDiagnosticRecord> = entries.toList()

    @Synchronized
    fun clear() {
        entries.clear()
    }
}
