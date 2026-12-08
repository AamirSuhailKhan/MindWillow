package com.stillfocus.app.ads

import androidx.activity.ComponentActivity
import com.stillfocus.core.UserAgeContext

sealed interface AdRequestOutcome {
    data object UnavailableChildSafe : AdRequestOutcome
    data object ConsentUnavailable : AdRequestOutcome
    data object ConsentFailed : AdRequestOutcome
    data class ClaimPrepareFailed(val detail: String) : AdRequestOutcome
    data object NoAdAvailable : AdRequestOutcome
    data object ShowFailed : AdRequestOutcome
    data object RewardedAndDismissed : AdRequestOutcome
    data object DismissedWithoutReward : AdRequestOutcome
}

sealed interface PrivacyOptionsOutcome {
    data object Updated : PrivacyOptionsOutcome
    data object ConsentWithdrawn : PrivacyOptionsOutcome
    data object ChildSafeBlocked : PrivacyOptionsOutcome
    data class Error(val detail: String) : PrivacyOptionsOutcome
}

/**
 * Flavor-isolated contract for optional adult rewarded ads.
 * The default `adfree` flavor supplies a strict no-op implementation with zero Ads/UMP SDKs.
 */
interface RewardedAdController {
    fun isProductionAdUnitConfigured(): Boolean

    fun requestAndShowRewardedAd(
        activity: ComponentActivity,
        debugLocal: Boolean,
        isAdultEligible: () -> Boolean,
        prepareClaim: suspend () -> Result<String>,
        onOutcome: (AdRequestOutcome) -> Unit
    )

    fun openPrivacyOptions(
        activity: ComponentActivity,
        isAdultEligible: () -> Boolean,
        onOutcome: (PrivacyOptionsOutcome) -> Unit
    )

    fun enforceChildSafetyReset(
        activity: ComponentActivity,
        ageContext: UserAgeContext,
        kidsModeActive: Boolean
    )

    fun clearSession()
}
