package com.stillfocus.core

/**
 * Pure policy rules governing child-safe monetization/ads isolation.
 */
object AdSafetyPolicy {
    fun isChildSafeIsolated(ageContext: UserAgeContext, kidsModeActive: Boolean): Boolean =
        kidsModeActive || ageContext != UserAgeContext.ADULT_18_PLUS

    fun canInitializeAdsSdk(
        adsBuildEnabled: Boolean,
        ageContext: UserAgeContext,
        kidsModeActive: Boolean
    ): Boolean = adsBuildEnabled && !isChildSafeIsolated(ageContext, kidsModeActive)

    fun canInitializeBilling(ageContext: UserAgeContext, kidsModeActive: Boolean): Boolean =
        !isChildSafeIsolated(ageContext, kidsModeActive)

    fun shouldResetAdsSession(wasAdultEligible: Boolean, nowAdultEligible: Boolean): Boolean =
        wasAdultEligible && !nowAdultEligible
}

enum class ParentSensitiveAction {
    VIEW_PARENT_AREA,
    CHANGE_PIN,
    REMOVE_PIN,
    DELETE_ALL_DATA,
    RESTORE_PARENT_CONFIG
}

/**
 * Process-local caregiver session authorization rules.
 */
object ParentSessionPolicy {
    const val DEFAULT_WINDOW_MS = 300_000L

    fun hasValidUnlock(
        pinSet: Boolean,
        unlockedAtElapsedMs: Long?,
        nowElapsedMs: Long,
        kidsModeActive: Boolean,
        windowMs: Long = DEFAULT_WINDOW_MS
    ): Boolean {
        if (!pinSet) return true
        if (kidsModeActive) return false
        val started = unlockedAtElapsedMs ?: return false
        val elapsed = nowElapsedMs - started
        return elapsed >= 0L && elapsed < windowMs
    }

    fun requiresFreshReauth(pinSet: Boolean, action: ParentSensitiveAction): Boolean {
        if (!pinSet) return false
        return when (action) {
            ParentSensitiveAction.VIEW_PARENT_AREA -> false
            ParentSensitiveAction.CHANGE_PIN,
            ParentSensitiveAction.REMOVE_PIN,
            ParentSensitiveAction.DELETE_ALL_DATA,
            ParentSensitiveAction.RESTORE_PARENT_CONFIG -> true
        }
    }
}

data class DomainListParseResult(
    val normalized: Set<String>,
    val rejected: List<String>
)

/**
 * Normalizes comma/newline/semicolon-separated domain rules using the exact
 * [normalizeDomainRule] canonicalizer used by browser blocking enforcement.
 */
fun parseDomainRuleInput(rawInput: String): DomainListParseResult {
    val normalized = linkedSetOf<String>()
    val rejected = mutableListOf<String>()
    for (token in rawInput.split(',', '\n', ';')) {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) continue
        val clean = normalizeDomainRule(trimmed)
        if (clean != null) {
            normalized += clean
        } else {
            rejected += trimmed
        }
    }
    return DomainListParseResult(normalized = normalized, rejected = rejected)
}

/**
 * Caregiver recovery backup confirmation & credential hygiene helpers.
 */
object RecoveryBackupPolicy {
    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace("-", "").replace(" ", "")

    fun lastFourCharacters(code: String): String =
        normalizeCode(code).takeLast(4)

    fun isBackupAcknowledged(
        generatedCode: String,
        acknowledgedCheckbox: Boolean,
        optionalLastFourEntry: String? = null
    ): Boolean {
        if (!acknowledgedCheckbox) return false
        val normalizedGenerated = normalizeCode(generatedCode)
        if (normalizedGenerated.length < 8) return false
        if (!optionalLastFourEntry.isNullOrBlank()) {
            return normalizeCode(optionalLastFourEntry) == lastFourCharacters(normalizedGenerated)
        }
        return true
    }

    fun canEnrollBiometricOnPinSetup(
        strongBiometricAvailable: Boolean,
        biometricOptInSelected: Boolean
    ): Boolean = strongBiometricAvailable && biometricOptInSelected
}
