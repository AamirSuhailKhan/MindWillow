package com.stillfocus.app.ads

import androidx.activity.ComponentActivity
import com.stillfocus.core.UserAgeContext

/**
 * Default child-safe ad controller for the `adfree` distribution flavor.
 * Contains zero Google Mobile Ads or UMP SDK references.
 */
object AdBridgeFactory {
    fun create(): RewardedAdController = NoOpRewardedAdController
}

private object NoOpRewardedAdController : RewardedAdController {
    override fun isProductionAdUnitConfigured(): Boolean = false

    override fun requestAndShowRewardedAd(
        activity: ComponentActivity,
        debugLocal: Boolean,
        isAdultEligible: () -> Boolean,
        prepareClaim: suspend () -> Result<String>,
        onOutcome: (AdRequestOutcome) -> Unit
    ) {
        onOutcome(AdRequestOutcome.UnavailableChildSafe)
    }

    override fun openPrivacyOptions(
        activity: ComponentActivity,
        isAdultEligible: () -> Boolean,
        onOutcome: (PrivacyOptionsOutcome) -> Unit
    ) {
        onOutcome(PrivacyOptionsOutcome.ChildSafeBlocked)
    }

    override fun enforceChildSafetyReset(
        activity: ComponentActivity,
        ageContext: UserAgeContext,
        kidsModeActive: Boolean
    ) = Unit

    override fun clearSession() = Unit
}
