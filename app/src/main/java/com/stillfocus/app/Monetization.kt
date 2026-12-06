package com.stillfocus.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.stillfocus.app.ads.AdBridgeFactory
import com.stillfocus.app.ads.AdRequestOutcome
import com.stillfocus.app.ads.PrivacyOptionsOutcome
import com.stillfocus.app.ads.RewardedAdController
import com.stillfocus.core.AdSafetyPolicy
import com.stillfocus.core.UserAgeContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

enum class RecoveryCodeResult {
    SUCCESS,
    INVALID_FORMAT,
    VAULT_SAVE_FAILED
}

enum class DeleteAccountResult {
    COMPLETED,
    LOCAL_CLEARED_REMOTE_PENDING
}

class Monetization(private val activity: MainActivity, private val store: Store) {
    private fun lstr(resId: Int, vararg args: Any): String =
        if (args.isEmpty()) LocaleHelper.wrapContext(activity).getString(resId)
        else LocaleHelper.wrapContext(activity).getString(resId, *args)

    private fun lplural(resId: Int, quantity: Int, vararg args: Any): String =
        LocaleHelper.wrapContext(activity).resources.getQuantityString(resId, quantity, *args)

    var message by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var price by mutableStateOf(lstr(R.string.billing_unavailable))
        private set
    var credits by mutableIntStateOf(0)
        private set
    var until by mutableLongStateOf(0L)
        private set
    var subscriptionStatus by mutableStateOf("NONE")
        private set
    var pendingRecovery by mutableStateOf<PendingSpend?>(null)
        private set
    var recoveryCodeState by mutableStateOf("")
        private set
    var hasPendingRemoteDelete by mutableStateOf(false)
        private set

    val premium: Boolean get() = until > System.currentTimeMillis()
    val childSafeIsolated: Boolean
        get() {
            val pc = store.snapshot.value.parentConfig
            return AdSafetyPolicy.isChildSafeIsolated(pc.ageContext, pc.kidsModeActive)
        }
    private val debugLocal = BuildConfig.DEBUG && BuildConfig.API_URL.isBlank()
    private val vault = store.vault
    private val adController: RewardedAdController = AdBridgeFactory.create()

    @Volatile
    private var token: String = ""

    init {
        val cachedUntil = store.snapshot.value.cachedSubscriptionUntilMs
        if (cachedUntil > System.currentTimeMillis() && !childSafeIsolated) {
            until = cachedUntil
            subscriptionStatus = "SUBSCRIPTION_STATE_ACTIVE"
        }
        activity.lifecycleScope.launch {
            ensureToken()
            hasPendingRemoteDelete = withContext(Dispatchers.IO) {
                !vault.readPendingRemoteDeleteToken().isNullOrBlank()
            }
        }
    }

    private suspend fun ensureToken(): String {
        val current = token
        if (current.isNotEmpty()) return current
        val loaded = withContext(Dispatchers.IO) { vault.getOrCreateToken() }
        token = loaded
        recoveryCodeState = loaded
        return loaded
    }

    private fun accountIdFor(tok: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(tok.toByteArray())
            .joinToString("") { "%02x".format(it.toInt() and 255) }

    private var details: ProductDetails? = null
    private var offer: ProductDetails.SubscriptionOfferDetails? = null
    private var client: BillingClient? = null
    @Volatile
    private var connectInFlight = false
    @Volatile
    private var restoreInFlight = false

    /**
     * Constructs BillingClient strictly on demand for adult non-child profiles so underage
     * and unknown-age sessions never initialize Play Billing.
     */
    private fun getOrCreateBillingClient(): BillingClient? {
        if (childSafeIsolated) return null
        client?.let { return it }
        val built = BillingClient.newBuilder(activity)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .enablePrepaidPlans()
                    .build()
            )
            .setListener { result, purchases ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    verifyPurchases(purchases.orEmpty(), isExplicitRestore = false)
                } else if (result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED) {
                    activity.runOnUiThread {
                        message = result.debugMessage.ifBlank { lstr(R.string.billing_purchase_not_completed) }
                    }
                }
            }
            .build()
        client = built
        return built
    }

    /**
     * Enforces immediate monetization teardown and AdMob/UMP child-safe lockout whenever a session
     * switches into Kids Mode or an underage/unknown age context.
     */
    fun onContextSafetyChanged(ageContext: UserAgeContext, kidsModeActive: Boolean) {
        adController.enforceChildSafetyReset(activity, ageContext, kidsModeActive)
        if (AdSafetyPolicy.isChildSafeIsolated(ageContext, kidsModeActive)) {
            client?.endConnection()
            client = null
            details = null
            offer = null
            price = lstr(R.string.billing_unavailable)
            credits = 0
            until = 0L
            subscriptionStatus = "NONE"
            pendingRecovery = null
            busy = false
        } else {
            val cachedUntil = store.snapshot.value.cachedSubscriptionUntilMs
            if (cachedUntil > System.currentTimeMillis()) {
                until = cachedUntil
                subscriptionStatus = "SUBSCRIPTION_STATE_ACTIVE"
            }
            refresh()
            connect(silentRestore = true)
        }
    }

    private fun savePendingSpendMeta(requestId: String, stopwatchMode: Boolean, intention: String) {
        val obj = JSONObject()
            .put("stopwatchMode", stopwatchMode)
            .put("intention", intention.take(120))
        store.prefs.edit { putString("pending_spend_meta_$requestId", obj.toString()) }
    }

    private fun readPendingSpendMeta(requestId: String): Pair<Boolean, String> {
        val raw = store.prefs.getString("pending_spend_meta_$requestId", null).orEmpty()
        if (raw.isBlank()) return false to ""
        return runCatching {
            val obj = JSONObject(raw)
            obj.optBoolean("stopwatchMode", false) to obj.optString("intention", "")
        }.getOrElse { false to "" }
    }

    private fun clearPendingSpendMeta(requestId: String) {
        store.prefs.edit { remove("pending_spend_meta_$requestId") }
    }

    fun connect(silentRestore: Boolean = true) {
        val activeClient = getOrCreateBillingClient() ?: return
        if (activeClient.isReady) {
            if (details == null) loadProducts()
            return
        }
        if (connectInFlight) return
        connectInFlight = true
        activeClient.startConnection(object : BillingClientStateListener {
            override fun onBillingServiceDisconnected() {
                connectInFlight = false
                activity.runOnUiThread {
                    message = lstr(R.string.billing_disconnected)
                }
            }

            override fun onBillingSetupFinished(result: BillingResult) {
                connectInFlight = false
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    loadProducts()
                    if (silentRestore && !childSafeIsolated) restore(explicit = false)
                } else {
                    activity.runOnUiThread {
                        price = lstr(R.string.billing_unavailable)
                    }
                }
            }
        })
    }

    private fun loadProducts() {
        val activeClient = getOrCreateBillingClient() ?: return
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(BuildConfig.PRODUCT_ID)
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        activeClient.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
        ) { result, productDetailsResult ->
            activity.runOnUiThread {
                details = productDetailsResult.productDetailsList.firstOrNull()
                offer = details?.subscriptionOfferDetails?.firstOrNull {
                    it.offerId == null &&
                        it.pricingPhases.pricingPhaseList.size == 1 &&
                        it.pricingPhases.pricingPhaseList[0].billingPeriod == "P1M"
                } ?: details?.subscriptionOfferDetails?.firstOrNull()
                price = offer?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice ?: lstr(R.string.billing_unavailable)
                if (result.responseCode != BillingClient.BillingResponseCode.OK && result.debugMessage.isNotBlank()) {
                    message = result.debugMessage
                }
            }
        }
    }

    fun buy() {
        if (store.snapshot.value.parentConfig.kidsModeActive) {
            message = lstr(R.string.billing_kids_disabled)
            return
        }
        if (store.snapshot.value.parentConfig.ageContext != UserAgeContext.ADULT_18_PLUS) {
            message = lstr(R.string.billing_adult_required)
            return
        }
        if (BuildConfig.API_URL.isBlank()) {
            message = lstr(R.string.billing_backend_unconfigured)
            return
        }
        val activeClient = getOrCreateBillingClient() ?: return
        if (!activeClient.isReady) {
            connect(silentRestore = false)
            message = lstr(R.string.billing_connecting)
            return
        }
        val d = details
        val o = offer
        if (d == null || o == null) {
            loadProducts()
            message = lstr(R.string.billing_plan_unavailable)
            return
        }
        val params = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(d)
            .setOfferToken(o.offerToken)
            .build()
        activity.lifecycleScope.launch {
            val tok = ensureToken()
            val result = activeClient.launchBillingFlow(
                activity,
                BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(listOf(params))
                    .setObfuscatedAccountId(accountIdFor(tok))
                    .build()
            )
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                message = result.debugMessage
            }
        }
    }

    fun restore(explicit: Boolean = true) {
        if (childSafeIsolated) {
            if (explicit) message = lstr(R.string.billing_restore_child_disabled)
            return
        }
        val activeClient = getOrCreateBillingClient() ?: return
        if (!activeClient.isReady) {
            connect(silentRestore = true)
            return
        }
        if (restoreInFlight) return
        restoreInFlight = true
        activeClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                activity.lifecycleScope.launch {
                    try {
                        verifyPurchasesNow(purchases, isExplicitRestore = explicit)
                        refresh()
                    } finally {
                        restoreInFlight = false
                    }
                }
            } else {
                restoreInFlight = false
                if (explicit) {
                    activity.runOnUiThread { message = result.debugMessage }
                }
            }
        }
    }

    private fun verifyPurchases(purchases: List<Purchase>, isExplicitRestore: Boolean) {
        if (BuildConfig.API_URL.isBlank()) return
        activity.lifecycleScope.launch {
            verifyPurchasesNow(purchases, isExplicitRestore)
        }
    }

    private suspend fun verifyPurchasesNow(purchases: List<Purchase>, isExplicitRestore: Boolean) {
            for (p in purchases) {
                if (p.purchaseState == Purchase.PurchaseState.PENDING) {
                    subscriptionStatus = "PENDING"
                    message = lstr(R.string.billing_payment_pending)
                    continue
                }
                if (p.purchaseState != Purchase.PurchaseState.PURCHASED) continue
                runCatching {
                    api(
                        "/purchase",
                        JSONObject()
                            .put("purchaseToken", p.purchaseToken)
                            .put("restore", isExplicitRestore)
                    )
                }.onSuccess {
                    applyState(it)
                    message = lstr(if (isExplicitRestore) R.string.billing_sub_restored else R.string.billing_purchase_verified)
                }.onFailure {
                    if (isExplicitRestore) {
                        message = lstr(R.string.billing_verify_failed_fmt, it.message.orEmpty())
                    }
                }
            }
        }

    fun refresh() {
        activity.lifecycleScope.launch {
            if (hasPendingRemoteDelete) {
                retryPendingRemoteDelete(silent = true)
            }
            if (childSafeIsolated) return@launch
            if (debugLocal) {
                credits = store.prefs.getInt("debug_credits", 0)
            } else if (BuildConfig.API_URL.isNotBlank()) {
                runCatching { api("/state") }
                    .onSuccess { applyState(it) }
                    .onFailure { message = lstr(R.string.billing_refresh_failed_fmt, it.message.orEmpty()) }
            }
            recoverPendingSpends()
        }
    }

    private fun applyState(j: JSONObject) {
        credits = j.optInt("credits", 0)
        val newUntil = j.optLong("premiumUntil", 0L)
        until = newUntil
        subscriptionStatus = j.optString("subscriptionStatus", if (premium) "SUBSCRIPTION_STATE_ACTIVE" else "NONE")
        activity.lifecycleScope.launch(Dispatchers.IO) {
            vault.saveCachedSubscriptionUntil(newUntil)
            store.refreshSnapshotAsync()
        }
    }

    suspend fun authorizeAndStart(
        minutes: Int,
        subject: String,
        strict: Boolean,
        intention: String = "",
        stopwatchMode: Boolean = false
    ): Boolean {
        message = ""
        val requestId = UUID.randomUUID().toString()
        withContext(Dispatchers.IO) {
            store.createPendingSpend(requestId, minutes, subject, strict, "focus")
            savePendingSpendMeta(requestId, stopwatchMode, intention)
        }

        if (debugLocal) {
            if (credits < minutes) {
                message = lstr(R.string.notice_insufficient_credits)
                withContext(Dispatchers.IO) {
                    store.updatePendingSpendState(requestId, PendingSpend.STATE_CANCELLED, "Insufficient debug credits")
                    clearPendingSpendMeta(requestId)
                }
                return false
            }
            credits -= minutes
            store.prefs.edit { putInt("debug_credits", credits) }
            withContext(Dispatchers.IO) {
                store.updatePendingSpendState(requestId, PendingSpend.STATE_DEBITED)
            }
            val started = withContext(Dispatchers.IO) {
                store.tryStartStandaloneTimerLocked(
                    minutes = minutes,
                    subject = subject,
                    strict = strict,
                    premium = true,
                    kind = "focus",
                    stopwatchMode = stopwatchMode,
                    intention = intention
                ) == com.stillfocus.core.TransitionResult.Allowed
            }
            if (started) {
                withContext(Dispatchers.IO) {
                    store.updatePendingSpendState(requestId, PendingSpend.STATE_CONSUMED)
                    clearPendingSpendMeta(requestId)
                }
                return true
            }
            credits += minutes
            store.prefs.edit { putInt("debug_credits", credits) }
            message = lstr(R.string.notice_session_failed)
            withContext(Dispatchers.IO) {
                store.updatePendingSpendState(requestId, PendingSpend.STATE_CANCELLED, lstr(R.string.billing_spend_no_session))
                clearPendingSpendMeta(requestId)
            }
            return false
        }

        if (BuildConfig.API_URL.isBlank()) {
            message = lstr(R.string.billing_spend_no_backend)
            withContext(Dispatchers.IO) {
                store.updatePendingSpendState(requestId, PendingSpend.STATE_CANCELLED, lstr(R.string.billing_spend_no_backend))
                clearPendingSpendMeta(requestId)
            }
            return false
        }

        val allowed = runCatching {
            val payload = JSONObject().put("minutes", minutes).put("requestId", requestId)
            val result = try {
                api("/spend", payload)
            } catch (_: IOException) {
                api("/spend", payload)
            }
            applyState(result)
            result.optBoolean("allowed", false)
        }.getOrElse {
            val recoveredSelf = recoverPendingSpends(autoStartRequestId = requestId)
            if (recoveredSelf) {
                return true
            }
            message = lstr(R.string.billing_spend_check_failed_fmt, it.message.orEmpty())
            return false
        }

        if (!allowed) {
            message = lstr(R.string.notice_insufficient_credits)
            withContext(Dispatchers.IO) {
                store.updatePendingSpendState(requestId, PendingSpend.STATE_CANCELLED, lstr(R.string.billing_spend_insufficient))
                clearPendingSpendMeta(requestId)
            }
            return false
        }

        withContext(Dispatchers.IO) {
            store.updatePendingSpendState(requestId, PendingSpend.STATE_DEBITED)
        }
        val started = withContext(Dispatchers.IO) {
            store.tryStartStandaloneTimerLocked(
                minutes = minutes,
                subject = subject,
                strict = strict,
                premium = true,
                kind = "focus",
                stopwatchMode = stopwatchMode,
                intention = intention
            ) == com.stillfocus.core.TransitionResult.Allowed
        }
        if (started) {
            withContext(Dispatchers.IO) {
                store.updatePendingSpendState(requestId, PendingSpend.STATE_CONSUMED)
                clearPendingSpendMeta(requestId)
            }
            pendingRecovery = null
            return true
        }

        message = lstr(R.string.notice_session_failed)
        // Local session failed to start after server debit -> attempt immediate refund; surface recovery if offline
        if (!refundSpend(requestId)) {
            val nowMs = System.currentTimeMillis()
            pendingRecovery = PendingSpend(
                requestId = requestId,
                minutes = minutes,
                subject = subject,
                strict = strict,
                kind = "focus",
                state = PendingSpend.STATE_DEBITED,
                createdAt = nowMs,
                updatedAt = nowMs,
                errorMsg = null
            )
        }
        return false
    }

    suspend fun recoverPendingSpends(autoStartRequestId: String? = null): Boolean {
        val unresolved = withContext(Dispatchers.IO) { store.unresolvedPendingSpends() }
        if (unresolved.isEmpty()) {
            pendingRecovery = null
            return false
        }
        val currentActive = withContext(Dispatchers.IO) { store.active() }
        for (item in unresolved) {
            if (item.state == PendingSpend.STATE_PENDING_DEBIT) {
                if (debugLocal || BuildConfig.API_URL.isBlank()) {
                    withContext(Dispatchers.IO) {
                        store.updatePendingSpendState(item.requestId, PendingSpend.STATE_CANCELLED)
                        clearPendingSpendMeta(item.requestId)
                    }
                    continue
                }
                val status = runCatching {
                    api("/spend/status", JSONObject().put("requestId", item.requestId))
                }.getOrNull() ?: continue
                applyState(status)
                if (status.optBoolean("debited") && !status.optBoolean("refunded")) {
                    withContext(Dispatchers.IO) {
                        store.updatePendingSpendState(item.requestId, PendingSpend.STATE_DEBITED)
                    }
                } else {
                    withContext(Dispatchers.IO) {
                        store.updatePendingSpendState(item.requestId, PendingSpend.STATE_CANCELLED)
                        clearPendingSpendMeta(item.requestId)
                    }
                }
            }
        }

        val debited = withContext(Dispatchers.IO) {
            store.unresolvedPendingSpends().firstOrNull { it.state == PendingSpend.STATE_DEBITED }
        }
        if (debited != null && currentActive == null) {
            val ageMs = System.currentTimeMillis() - debited.createdAt
            if (ageMs <= 3 * 60_000L) {
                val (swMode, savedIntention) = withContext(Dispatchers.IO) {
                    readPendingSpendMeta(debited.requestId)
                }
                val started = withContext(Dispatchers.IO) {
                    store.tryStartStandaloneTimerLocked(
                        minutes = debited.minutes,
                        subject = debited.subject,
                        strict = debited.strict,
                        premium = true,
                        kind = debited.kind,
                        stopwatchMode = swMode,
                        intention = savedIntention
                    ) == com.stillfocus.core.TransitionResult.Allowed
                }
                if (started) {
                    withContext(Dispatchers.IO) {
                        store.updatePendingSpendState(debited.requestId, PendingSpend.STATE_CONSUMED)
                        clearPendingSpendMeta(debited.requestId)
                    }
                    pendingRecovery = null
                    message = lstr(R.string.billing_recovered_banner)
                    return autoStartRequestId == null || debited.requestId == autoStartRequestId
                }
            }
        }
        pendingRecovery = debited
        return false
    }

    fun resumeRecoveredSession() {
        val item = pendingRecovery ?: return
        activity.lifecycleScope.launch {
            val (swMode, savedIntention) = withContext(Dispatchers.IO) {
                readPendingSpendMeta(item.requestId)
            }
            val started = withContext(Dispatchers.IO) {
                store.tryStartStandaloneTimerLocked(
                    minutes = item.minutes,
                    subject = item.subject,
                    strict = item.strict,
                    premium = true,
                    kind = item.kind,
                    stopwatchMode = swMode,
                    intention = savedIntention
                ) == com.stillfocus.core.TransitionResult.Allowed
            }
            if (started) {
                withContext(Dispatchers.IO) {
                    store.updatePendingSpendState(item.requestId, PendingSpend.STATE_CONSUMED)
                    clearPendingSpendMeta(item.requestId)
                }
                pendingRecovery = null
                message = lstr(R.string.billing_recovered_started)
            } else {
                message = lstr(R.string.billing_finish_first)
            }
        }
    }

    fun refundRecoveredSpend() {
        val item = pendingRecovery ?: return
        activity.lifecycleScope.launch {
            if (refundSpend(item.requestId)) {
                pendingRecovery = null
                message = lplural(R.plurals.billing_refunded_fmt, item.minutes, item.minutes)
            }
        }
    }

    private suspend fun refundSpend(requestId: String): Boolean {
        if (debugLocal) {
            val item = withContext(Dispatchers.IO) {
                store.unresolvedPendingSpends().firstOrNull { it.requestId == requestId }
            }
            if (item != null) {
                credits += item.minutes
                store.prefs.edit { putInt("debug_credits", credits) }
                withContext(Dispatchers.IO) {
                    store.updatePendingSpendState(requestId, PendingSpend.STATE_CANCELLED)
                    clearPendingSpendMeta(requestId)
                }
            }
            return true
        }
        if (BuildConfig.API_URL.isBlank()) return false
        return runCatching {
            val res = api("/refund", JSONObject().put("requestId", requestId))
            applyState(res)
            withContext(Dispatchers.IO) {
                store.updatePendingSpendState(requestId, PendingSpend.STATE_CANCELLED)
                clearPendingSpendMeta(requestId)
            }
            true
        }.getOrElse {
            message = lstr(R.string.billing_refund_failed_fmt, it.message.orEmpty())
            false
        }
    }

    fun ad() {
        if (busy) return
        if (!BuildConfig.ADS_ENABLED || childSafeIsolated) {
            message = lstr(R.string.ads_child_adfree)
            return
        }
        if (store.snapshot.value.active != null || store.snapshot.value.activeMode != null) {
            message = lstr(R.string.ads_no_during_session)
            return
        }
        if (!debugLocal && BuildConfig.API_URL.isBlank()) {
            message = lstr(R.string.ads_service_unconfigured)
            return
        }
        if (!BuildConfig.DEBUG && BuildConfig.AD_UNIT.startsWith("ca-app-pub-3940256099942544")) {
            message = lstr(R.string.ads_prod_unit_unconfigured)
            return
        }
        val unitId = if (BuildConfig.DEBUG) {
            "ca-app-pub-3940256099942544/5224354917"
        } else {
            BuildConfig.AD_UNIT
        }
        busy = true
        adController.requestAndShowRewardedAd(
            activity = activity,
            unitId = unitId,
            debugLocal = debugLocal,
            isAdultEligible = { BuildConfig.ADS_ENABLED && !childSafeIsolated },
            prepareClaim = {
                runCatching { api("/claim", JSONObject()).getString("claim") }
            },
            onOutcome = { outcome ->
                activity.runOnUiThread {
                    busy = false
                    when (outcome) {
                        AdRequestOutcome.UnavailableChildSafe -> message = lstr(R.string.ads_child_adfree)
                        AdRequestOutcome.ConsentUnavailable -> message = lstr(R.string.ads_consent_unavailable)
                        AdRequestOutcome.ConsentFailed -> message = lstr(R.string.ads_consent_failed)
                        is AdRequestOutcome.ClaimPrepareFailed ->
                            message = lstr(R.string.ads_prepare_failed_fmt, outcome.detail)
                        AdRequestOutcome.NoAdAvailable -> message = lstr(R.string.ads_none_available)
                        AdRequestOutcome.ShowFailed -> message = lstr(R.string.ads_show_failed)
                        AdRequestOutcome.DismissedWithoutReward -> refresh()
                        AdRequestOutcome.RewardedAndDismissed -> {
                            if (debugLocal) {
                                credits += 60
                                store.prefs.edit { putInt("debug_credits", credits) }
                                message = lstr(R.string.ads_debug_granted)
                            } else {
                                val baselineCredits = credits
                                message = lstr(R.string.ads_reward_pending)
                                activity.lifecycleScope.launch {
                                    repeat(6) {
                                        delay(2500)
                                        if (childSafeIsolated) return@launch
                                        val updated = runCatching { api("/state") }.getOrNull()
                                        if (updated != null) {
                                            applyState(updated)
                                            if (credits > baselineCredits) {
                                                message = lstr(R.string.ads_reward_credited)
                                                return@launch
                                            }
                                        }
                                    }
                                    refresh()
                                }
                            }
                        }
                    }
                }
            }
        )
    }

    fun recoveryCode(): String = recoveryCodeState.ifEmpty { token }

    suspend fun setRecoveryCode(code: String): RecoveryCodeResult {
        val normalized = code.trim().lowercase().replace("-", "").replace(" ", "")
        if (!Regex("^[a-f0-9]{64}$").matches(normalized)) {
            return RecoveryCodeResult.INVALID_FORMAT
        }
        val persisted = withContext(Dispatchers.IO) { vault.replaceToken(normalized) }
        if (!persisted) {
            return RecoveryCodeResult.VAULT_SAVE_FAILED
        }
        token = normalized
        recoveryCodeState = normalized
        credits = 0
        until = 0L
        subscriptionStatus = "NONE"
        refresh()
        return RecoveryCodeResult.SUCCESS
    }

    fun privacy() {
        if (!BuildConfig.ADS_ENABLED || childSafeIsolated) {
            message = lstr(R.string.ads_child_adfree)
            return
        }
        adController.openPrivacyOptions(
            activity = activity,
            isAdultEligible = { BuildConfig.ADS_ENABLED && !childSafeIsolated },
            onOutcome = { outcome ->
                activity.runOnUiThread {
                    message = when (outcome) {
                        PrivacyOptionsOutcome.Updated -> lstr(R.string.ads_privacy_updated)
                        PrivacyOptionsOutcome.ConsentWithdrawn -> lstr(R.string.ads_consent_unavailable)
                        PrivacyOptionsOutcome.ChildSafeBlocked -> lstr(R.string.ads_child_adfree)
                        is PrivacyOptionsOutcome.Error -> outcome.detail.ifBlank { lstr(R.string.ads_privacy_updated) }
                    }
                }
            }
        )
    }

    fun close() {
        client?.endConnection()
        client = null
        adController.clearSession()
    }

    /**
     * Erases all local SQLite, preferences, PIN, and vault secrets immediately even offline,
     * and queues only an encrypted remote-delete retry token if the backend cannot be reached.
     */
    suspend fun deleteAllData(): DeleteAccountResult {
        val oldToken = ensureToken()
        val fresh = withContext(Dispatchers.IO) {
            store.clear()
            vault.getOrCreateToken()
        }
        client?.endConnection()
        client = null
        adController.clearSession()
        token = fresh
        recoveryCodeState = fresh
        details = null
        offer = null
        credits = 0
        until = 0L
        subscriptionStatus = "NONE"
        pendingRecovery = null

        if (BuildConfig.API_URL.isBlank()) {
            hasPendingRemoteDelete = false
            return DeleteAccountResult.COMPLETED
        }
        val remoteDeleted = if (oldToken.isBlank()) {
            false
        } else {
            runCatching {
                api("/delete", JSONObject(), overrideToken = oldToken)
                true
            }.getOrDefault(false)
        }
        return if (remoteDeleted) {
            withContext(Dispatchers.IO) { vault.clearPendingRemoteDeleteToken() }
            hasPendingRemoteDelete = false
            DeleteAccountResult.COMPLETED
        } else {
            val savedPending = if (oldToken.isNotBlank()) {
                withContext(Dispatchers.IO) { vault.savePendingRemoteDeleteToken(oldToken) }
            } else {
                false
            }
            hasPendingRemoteDelete = savedPending
            if (savedPending) {
                message = lstr(R.string.account_delete_local_done_remote_pending)
            }
            DeleteAccountResult.LOCAL_CLEARED_REMOTE_PENDING
        }
    }

    suspend fun retryPendingRemoteDelete(silent: Boolean = false): Boolean {
        val pendingToken = withContext(Dispatchers.IO) { vault.readPendingRemoteDeleteToken() }
        if (pendingToken == null) {
            hasPendingRemoteDelete = false
            return true
        }
        if (BuildConfig.API_URL.isBlank()) {
            withContext(Dispatchers.IO) { vault.clearPendingRemoteDeleteToken() }
            hasPendingRemoteDelete = false
            return true
        }
        return runCatching {
            api("/delete", JSONObject(), overrideToken = pendingToken)
            withContext(Dispatchers.IO) { vault.clearPendingRemoteDeleteToken() }
            hasPendingRemoteDelete = false
            if (!silent) message = lstr(R.string.account_delete_pending_done)
            true
        }.getOrElse {
            if (!silent) message = lstr(R.string.account_delete_remote_failed_fmt, it.message.orEmpty())
            false
        }
    }

    fun dismissPendingRemoteDelete() {
        activity.lifecycleScope.launch(Dispatchers.IO) {
            vault.clearPendingRemoteDeleteToken()
            activity.runOnUiThread { hasPendingRemoteDelete = false }
        }
    }

    private suspend fun api(
        path: String,
        body: JSONObject? = null,
        overrideToken: String? = null
    ): JSONObject {
        val tok = overrideToken ?: ensureToken()
        return withContext(Dispatchers.IO) {
            val base = BuildConfig.API_URL.trimEnd('/')
            require(base.startsWith("https://")) { "HTTPS backend required" }
            val conn = URL(base + path).openConnection() as HttpsURLConnection
            try {
                conn.connectTimeout = 12_000
                conn.readTimeout = 12_000
                conn.instanceFollowRedirects = false
                conn.setRequestProperty("Authorization", "Bearer $tok")
                if (body != null) {
                    conn.requestMethod = "POST"
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.outputStream.use { it.write(body.toString().toByteArray()) }
                }
                val status = conn.responseCode
                val raw = (if (status in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
                if (status !in 200..299) {
                    val serverErr = runCatching { JSONObject(raw).optString("error") }.getOrNull().orEmpty()
                    error(if (serverErr.isNotBlank()) "$serverErr ($status)" else "HTTP $status")
                }
                JSONObject(raw)
            } finally {
                conn.disconnect()
            }
        }
    }
}
