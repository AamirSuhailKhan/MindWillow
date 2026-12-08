package com.stillfocus.app.ads

import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.stillfocus.app.BuildConfig
import com.stillfocus.core.AdSafetyPolicy
import com.stillfocus.core.UserAgeContext
import kotlinx.coroutines.launch

/**
 * Adult-gated UMP + AdMob rewarded ad controller compiled exclusively into the `monetized` flavor.
 */
object AdBridgeFactory {
    fun create(): RewardedAdController = MonetizedRewardedAdController()
}

private class MonetizedRewardedAdController : RewardedAdController {
    private var adsInitialized = false
    private var consentTouched = false
    private var loadedAd: RewardedAd? = null
    private var requestGeneration = 0L

    override fun isProductionAdUnitConfigured(): Boolean =
        BuildConfig.DEBUG || !BuildConfig.AD_UNIT.startsWith("ca-app-pub-3940256099942544")

    override fun requestAndShowRewardedAd(
        activity: ComponentActivity,
        debugLocal: Boolean,
        isAdultEligible: () -> Boolean,
        prepareClaim: suspend () -> Result<String>,
        onOutcome: (AdRequestOutcome) -> Unit
    ) {
        if (!isAdultEligible()) {
            onOutcome(AdRequestOutcome.UnavailableChildSafe)
            return
        }
        val unitId = if (BuildConfig.DEBUG) {
            "ca-app-pub-3940256099942544/5224354917"
        } else {
            BuildConfig.AD_UNIT
        }

        val gen = requestGeneration
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        consentTouched = true
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        consent.requestConsentInfoUpdate(
            activity,
            params,
            {
                if (gen != requestGeneration || !isAdultEligible()) {
                    onOutcome(AdRequestOutcome.UnavailableChildSafe)
                    return@requestConsentInfoUpdate
                }
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (gen != requestGeneration || !isAdultEligible()) {
                        onOutcome(AdRequestOutcome.UnavailableChildSafe)
                    } else if (error != null || !consent.canRequestAds()) {
                        onOutcome(AdRequestOutcome.ConsentUnavailable)
                    } else {
                        ensureInitializedAndLoad(
                            activity = activity,
                            gen = gen,
                            unitId = unitId,
                            debugLocal = debugLocal,
                            isAdultEligible = isAdultEligible,
                            canRequestAds = { consent.canRequestAds() },
                            prepareClaim = prepareClaim,
                            onOutcome = onOutcome
                        )
                    }
                }
            },
            {
                if (gen != requestGeneration || !isAdultEligible()) {
                    onOutcome(AdRequestOutcome.UnavailableChildSafe)
                } else {
                    onOutcome(AdRequestOutcome.ConsentFailed)
                }
            }
        )
    }

    private fun ensureInitializedAndLoad(
        activity: ComponentActivity,
        gen: Long,
        unitId: String,
        debugLocal: Boolean,
        isAdultEligible: () -> Boolean,
        canRequestAds: () -> Boolean,
        prepareClaim: suspend () -> Result<String>,
        onOutcome: (AdRequestOutcome) -> Unit
    ) {
        if (gen != requestGeneration || !isAdultEligible() || !canRequestAds()) {
            onOutcome(AdRequestOutcome.UnavailableChildSafe)
            return
        }
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                .build()
        )
        if (adsInitialized) {
            loadRewarded(activity, gen, unitId, debugLocal, isAdultEligible, canRequestAds, prepareClaim, onOutcome)
        } else {
            MobileAds.initialize(activity) {
                adsInitialized = true
                activity.runOnUiThread {
                    if (gen != requestGeneration || !isAdultEligible() || !canRequestAds()) {
                        onOutcome(AdRequestOutcome.UnavailableChildSafe)
                    } else {
                        loadRewarded(activity, gen, unitId, debugLocal, isAdultEligible, canRequestAds, prepareClaim, onOutcome)
                    }
                }
            }
        }
    }

    private fun loadRewarded(
        activity: ComponentActivity,
        gen: Long,
        unitId: String,
        debugLocal: Boolean,
        isAdultEligible: () -> Boolean,
        canRequestAds: () -> Boolean,
        prepareClaim: suspend () -> Result<String>,
        onOutcome: (AdRequestOutcome) -> Unit
    ) {
        activity.lifecycleScope.launch {
            val claim = if (debugLocal) {
                "debug"
            } else {
                val res = prepareClaim()
                if (res.isFailure) {
                    onOutcome(AdRequestOutcome.ClaimPrepareFailed(res.exceptionOrNull()?.message.orEmpty()))
                    return@launch
                }
                res.getOrThrow()
            }

            if (gen != requestGeneration || !isAdultEligible() || !canRequestAds() || activity.isFinishing || activity.isDestroyed) {
                onOutcome(AdRequestOutcome.UnavailableChildSafe)
                return@launch
            }

            RewardedAd.load(
                activity,
                unitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdFailedToLoad(e: LoadAdError) {
                        loadedAd = null
                        onOutcome(
                            if (gen != requestGeneration || !isAdultEligible()) {
                                AdRequestOutcome.UnavailableChildSafe
                            } else {
                                AdRequestOutcome.NoAdAvailable
                            }
                        )
                    }

                    override fun onAdLoaded(ad: RewardedAd) {
                        if (gen != requestGeneration || !isAdultEligible() || !canRequestAds() || activity.isFinishing || activity.isDestroyed) {
                            loadedAd = null
                            onOutcome(AdRequestOutcome.UnavailableChildSafe)
                            return
                        }
                        loadedAd = ad
                        var rewarded = false
                        if (!debugLocal) {
                            ad.setServerSideVerificationOptions(
                                ServerSideVerificationOptions.Builder().setCustomData(claim).build()
                            )
                        }
                        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                            override fun onAdDismissedFullScreenContent() {
                                loadedAd = null
                                onOutcome(
                                    if (rewarded) AdRequestOutcome.RewardedAndDismissed
                                    else AdRequestOutcome.DismissedWithoutReward
                                )
                            }

                            override fun onAdFailedToShowFullScreenContent(e: AdError) {
                                loadedAd = null
                                onOutcome(AdRequestOutcome.ShowFailed)
                            }
                        }
                        ad.show(activity) {
                            rewarded = true
                        }
                    }
                }
            )
        }
    }

    override fun openPrivacyOptions(
        activity: ComponentActivity,
        isAdultEligible: () -> Boolean,
        onOutcome: (PrivacyOptionsOutcome) -> Unit
    ) {
        if (!isAdultEligible()) {
            onOutcome(PrivacyOptionsOutcome.ChildSafeBlocked)
            return
        }
        consentTouched = true
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) {
                onOutcome(PrivacyOptionsOutcome.Error(error.message.orEmpty()))
            } else {
                val consent = UserMessagingPlatform.getConsentInformation(activity)
                if (!consent.canRequestAds()) {
                    clearSession()
                    onOutcome(PrivacyOptionsOutcome.ConsentWithdrawn)
                } else {
                    onOutcome(PrivacyOptionsOutcome.Updated)
                }
            }
        }
    }

    override fun enforceChildSafetyReset(
        activity: ComponentActivity,
        ageContext: UserAgeContext,
        kidsModeActive: Boolean
    ) {
        if (!AdSafetyPolicy.isChildSafeIsolated(ageContext, kidsModeActive)) return
        requestGeneration++
        loadedAd = null
        // Avoid initializing or probing GMS singletons if adult ads/consent were never used.
        if (adsInitialized) {
            MobileAds.setRequestConfiguration(
                RequestConfiguration.Builder()
                    .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE)
                    .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE)
                    .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                    .build()
            )
            adsInitialized = false
        }
        if (consentTouched) {
            runCatching { UserMessagingPlatform.getConsentInformation(activity).reset() }
            consentTouched = false
        }
    }

    override fun clearSession() {
        requestGeneration++
        loadedAd = null
    }
}
