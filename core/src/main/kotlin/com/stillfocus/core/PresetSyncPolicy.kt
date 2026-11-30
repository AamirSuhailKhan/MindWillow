package com.stillfocus.core

const val CURRENT_MODE_PRESET_VERSION = 2

data class ModePresetState(
    val modeId: String,
    val appliedVersion: Int = 1,
    val customized: Boolean = false,
    val dismissedVersion: Int = 0,
    val excludedApps: Set<String> = emptySet()
)

data class ModePresetUpdateCandidate(
    val modeId: String,
    val modeName: String,
    val addedApps: Set<String>,
    val installedAddedApps: Set<String>,
    val addedLimitsMin: Map<String, Int>,
    val customized: Boolean
)

/**
 * Pure policy governing safe, version-aware updates of built-in mode presets without
 * overwriting user customizations, custom modes, or explicitly excluded apps.
 */
object PresetSyncEngine {
    /**
     * Evaluates all built-in non-future modes against [ModeCatalog.defaultModes] and persisted [states].
     * Custom modes (`custom_*`) are ignored automatically.
     */
    fun findAvailableUpdates(
        storedModes: List<ModeConfig>,
        states: Map<String, ModePresetState>,
        installedUserPackages: Set<String>? = null,
        targetVersion: Int = CURRENT_MODE_PRESET_VERSION
    ): List<ModePresetUpdateCandidate> {
        val defaultsById = ModeCatalog.defaultModes()
            .filter { !it.futureScoped && !it.id.startsWith("custom_") }
            .associateBy { it.id }

        val updates = ArrayList<ModePresetUpdateCandidate>()
        for (current in storedModes) {
            if (current.id.startsWith("custom_") || current.futureScoped) continue
            val latest = defaultsById[current.id] ?: continue
            val state = states[current.id] ?: ModePresetState(
                modeId = current.id,
                appliedVersion = 1,
                customized = !matchesDefaultConfiguration(current, latest)
            )
            if (state.appliedVersion >= targetVersion || state.dismissedVersion >= targetVersion) continue

            val newApps = (latest.apps - current.apps) - state.excludedApps
            val newLimits = latest.appLimitsMin.filterKeys { pkg ->
                pkg !in current.appLimitsMin && pkg !in state.excludedApps &&
                    (pkg in current.apps || pkg in newApps)
            }
            if (newApps.isEmpty() && newLimits.isEmpty()) continue

            val installedMatches = if (installedUserPackages != null) {
                newApps.filterTo(LinkedHashSet()) { it in installedUserPackages }
            } else {
                emptySet()
            }
            updates.add(
                ModePresetUpdateCandidate(
                    modeId = current.id,
                    modeName = current.name,
                    addedApps = newApps,
                    installedAddedApps = installedMatches,
                    addedLimitsMin = newLimits,
                    customized = state.customized || !matchesDefaultConfiguration(current, latest)
                )
            )
        }
        return updates
    }

    /**
     * Applies an accepted preset update additively, keeping the user's duration, strict mode,
     * schedule, allowlist flag, custom name/accent, user-added apps, and explicitly excluded apps intact.
     */
    fun applyPresetUpdate(
        current: ModeConfig,
        latestDefault: ModeConfig,
        previousState: ModePresetState?,
        targetVersion: Int = CURRENT_MODE_PRESET_VERSION
    ): Pair<ModeConfig, ModePresetState> {
        val excluded = previousState?.excludedApps.orEmpty()
        val addedApps = (latestDefault.apps - current.apps) - excluded
        val mergedApps = current.apps + addedApps
        val addedLimits = latestDefault.appLimitsMin.filterKeys { pkg ->
            pkg !in current.appLimitsMin && pkg !in excluded && pkg in mergedApps
        }
        val mergedLimits = current.appLimitsMin + addedLimits
        val updatedMode = current.copy(
            apps = mergedApps,
            appLimitsMin = mergedLimits
        )
        val nextState = ModePresetState(
            modeId = current.id,
            appliedVersion = targetVersion,
            customized = previousState?.customized ?: !matchesDefaultConfiguration(current, latestDefault),
            dismissedVersion = 0,
            excludedApps = excluded
        )
        return updatedMode to nextState
    }

    /**
     * Records explicit removals of recommended apps whenever a user saves a built-in mode manually,
     * and clears exclusions if the user intentionally adds an app back.
     */
    fun trackManualEdit(
        before: ModeConfig,
        after: ModeConfig,
        latestDefault: ModeConfig?,
        previousState: ModePresetState?
    ): ModePresetState {
        val priorExcluded = previousState?.excludedApps.orEmpty()
        val defaultApps = latestDefault?.apps.orEmpty()
        val removedFromDefaults = (before.apps - after.apps).filterTo(HashSet()) { it in defaultApps }
        val nextExcluded = (priorExcluded + removedFromDefaults) - after.apps
        return ModePresetState(
            modeId = after.id,
            appliedVersion = previousState?.appliedVersion ?: CURRENT_MODE_PRESET_VERSION,
            customized = latestDefault == null || !matchesDefaultConfiguration(after, latestDefault) || nextExcluded.isNotEmpty(),
            dismissedVersion = previousState?.dismissedVersion ?: 0,
            excludedApps = nextExcluded
        )
    }

    /**
     * Classifies an existing SQLite v5/v6 row during forward migration to schema v7 without
     * overwriting the user's saved rules.
     */
    fun deriveStateForLegacyMigration(
        existing: ModeConfig,
        latestDefault: ModeConfig
    ): ModePresetState {
        val missingAnyDefaultApps = (latestDefault.apps - existing.apps).isNotEmpty() ||
            (latestDefault.appLimitsMin.keys - existing.appLimitsMin.keys).isNotEmpty()
        val appliedVer = if (missingAnyDefaultApps) 1 else CURRENT_MODE_PRESET_VERSION
        val nonAppCustomized = existing.durationMin != latestDefault.durationMin ||
            existing.allowlistMode != latestDefault.allowlistMode ||
            existing.strictMode != latestDefault.strictMode ||
            existing.scheduleEnabled != latestDefault.scheduleEnabled ||
            existing.domains != latestDefault.domains
        return ModePresetState(
            modeId = existing.id,
            appliedVersion = appliedVer,
            customized = nonAppCustomized,
            dismissedVersion = 0,
            excludedApps = emptySet()
        )
    }

    private fun matchesDefaultConfiguration(current: ModeConfig, defaultMode: ModeConfig): Boolean =
        current.durationMin == defaultMode.durationMin &&
            current.allowlistMode == defaultMode.allowlistMode &&
            current.apps == defaultMode.apps &&
            current.appLimitsMin == defaultMode.appLimitsMin &&
            current.appLaunchLimits == defaultMode.appLaunchLimits &&
            current.blockShorts == defaultMode.blockShorts &&
            current.blockReels == defaultMode.blockReels &&
            current.blockUnsafeDomains == defaultMode.blockUnsafeDomains &&
            current.youtubeStudyOnly == defaultMode.youtubeStudyOnly &&
            current.browserAllowlistMode == defaultMode.browserAllowlistMode &&
            current.domains == defaultMode.domains &&
            current.strictMode == defaultMode.strictMode &&
            current.scheduleEnabled == defaultMode.scheduleEnabled
}
