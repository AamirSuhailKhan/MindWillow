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
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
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

class Monetization(private val activity: MainActivity, private val store: Store) {
    private fun lstr(resId: Int, vararg args: Any): String =
        if (args.isEmpty()) LocaleHelper.wrapContext(activity).getString(resId)
        else LocaleHelper.wrapContext(activity).getString(resId, *args)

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

    val premium: Boolean get() = until > System.currentTimeMillis()
    val childSafeIsolated: Boolean
        get() {
            val pc = store.snapshot.value.parentConfig
            return pc.kidsModeActive || pc.ageContext != UserAgeContext.ADULT_18_PLUS
        }
    private val debugLocal = BuildConfig.DEBUG && BuildConfig.API_URL.isBlank()
    private val vault = store.vault

    @Volatile
    private var token: String = ""

    init {
        val cachedUntil = store.snapshot.value.cachedSubscriptionUntilMs
        if (cachedUntil > System.currentTimeMillis() && !childSafeIsolated) {
            until = cachedUntil
            subscriptionStatus = "SUBSCRIPTION_STATE_ACTIVE"
        }
        activity.lifecycleScope.launch { ensureToken() }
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
    private var adsInitialized = false
    private val consent by lazy { UserMessagingPlatform.getConsentInformation(activity) }

    private val client: BillingClient = BillingClient.newBuilder(activity)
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
                message = result.debugMessage.ifBlank { lstr(R.string.billing_purchase_not_completed) }
            }
        }
        .build()

    fun connect(silentRestore: Boolean = true) {
        if (client.isReady) {
            if (details == null) loadProducts()
            return
        }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingServiceDisconnected() {
                message = lstr(R.string.billing_disconnected)
            }

            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    loadProducts()
                    if (silentRestore) restore(explicit = false)
                } else {
                    price = lstr(R.string.billing_unavailable)
                }
            }
        })
    }

    private fun loadProducts() {
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(BuildConfig.PRODUCT_ID)
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        client.queryProductDetailsAsync(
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
        if (!client.isReady) {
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
            val result = client.launchBillingFlow(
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
        if (!client.isReady) {
            connect(silentRestore = true)
            return
        }
        client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                verifyPurchases(purchases, isExplicitRestore = explicit)
                refresh()
            } else if (explicit) {
                activity.runOnUiThread { message = result.debugMessage }
            }
        }
    }

    private fun verifyPurchases(purchases: List<Purchase>, isExplicitRestore: Boolean) {
        if (BuildConfig.API_URL.isBlank()) return
        activity.lifecycleScope.launch {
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
    }

    fun refresh() {
        activity.lifecycleScope.launch {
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

    suspend fun authorizeAndStart(minutes: Int, subject: String, strict: Boolean): Boolean {
        val requestId = UUID.randomUUID().toString()
        withContext(Dispatchers.IO) {
            store.createPendingSpend(requestId, minutes, subject, strict, "focus")
        }

        if (debugLocal) {
            if (credits < minutes) {
                withContext(Dispatchers.IO) {
                    store.updatePendingSpendState(requestId, PendingSpend.STATE_CANCELLED, "Insufficient debug credits")
                }
                return false
            }
            credits -= minutes
            store.prefs.edit { putInt("debug_credits", credits) }
            withContext(Dispatchers.IO) {
                store.updatePendingSpendState(requestId, PendingSpend.STATE_DEBITED)
            }
            val started = withContext(Dispatchers.IO) {
                store.start(minutes, subject, strict, premium = true, kind = "focus")
            }
            if (started) {
                withContext(Dispatchers.IO) {
                    store.updatePendingSpendState(requestId, PendingSpend.STATE_CONSUMED)
                }
                return true
            }
            credits += minutes
            store.prefs.edit { putInt("debug_credits", credits) }
            withContext(Dispatchers.IO) {
                store.updatePendingSpendState(requestId, PendingSpend.STATE_CANCELLED, lstr(R.string.billing_spend_no_session))
            }
            return false
        }

        if (BuildConfig.API_URL.isBlank()) {
            withContext(Dispatchers.IO) {
                store.updatePendingSpendState(requestId, PendingSpend.STATE_CANCELLED, lstr(R.string.billing_spend_no_backend))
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
            message = lstr(R.string.billing_spend_check_failed_fmt, it.message.orEmpty())
            recoverPendingSpends()
            return false
        }

        if (!allowed) {
            withContext(Dispatchers.IO) {
                store.updatePendingSpendState(requestId, PendingSpend.STATE_CANCELLED, lstr(R.string.billing_spend_insufficient))
            }
            return false
        }

        withContext(Dispatchers.IO) {
            store.updatePendingSpendState(requestId, PendingSpend.STATE_DEBITED)
        }
        val started = withContext(Dispatchers.IO) {
            store.start(minutes, subject, strict, premium = true, kind = "focus")
        }
        if (started) {
            withContext(Dispatchers.IO) {
                store.updatePendingSpendState(requestId, PendingSpend.STATE_CONSUMED)
            }
            pendingRecovery = null
            return true
        }

        // Local session failed to start after server debit -> attempt immediate refund
        refundSpend(requestId)
        return false
    }

    suspend fun recoverPendingSpends() {
        val unresolved = withContext(Dispatchers.IO) { store.unresolvedPendingSpends() }
        if (unresolved.isEmpty()) {
            pendingRecovery = null
            return
        }
        val currentActive = withContext(Dispatchers.IO) { store.active() }
        for (item in unresolved) {
            if (item.state == PendingSpend.STATE_PENDING_DEBIT) {
                if (debugLocal || BuildConfig.API_URL.isBlank()) {
                    withContext(Dispatchers.IO) {
                        store.updatePendingSpendState(item.requestId, PendingSpend.STATE_CANCELLED)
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
                val started = withContext(Dispatchers.IO) {
                    store.start(debited.minutes, debited.subject, debited.strict, premium = true, kind = debited.kind)
                }
                if (started) {
                    withContext(Dispatchers.IO) {
                        store.updatePendingSpendState(debited.requestId, PendingSpend.STATE_CONSUMED)
                    }
                    pendingRecovery = null
                    message = lstr(R.string.billing_recovered_banner)
                    return
                }
            }
        }
        pendingRecovery = debited
    }

    fun resumeRecoveredSession() {
        val item = pendingRecovery ?: return
        activity.lifecycleScope.launch {
            val started = withContext(Dispatchers.IO) {
                store.start(item.minutes, item.subject, item.strict, premium = true, kind = item.kind)
            }
            if (started) {
                withContext(Dispatchers.IO) {
                    store.updatePendingSpendState(item.requestId, PendingSpend.STATE_CONSUMED)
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
                message = lstr(R.string.billing_refunded_fmt, item.minutes)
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
            }
            true
        }.getOrElse {
            message = lstr(R.string.billing_refund_failed_fmt, it.message.orEmpty())
            false
        }
    }

    fun ad() {
        if (busy) return
        if (childSafeIsolated) {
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
        busy = true
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null || !consent.canRequestAds()) {
                        busy = false
                        message = lstr(R.string.ads_consent_unavailable)
                    } else {
                        ensureAdsInitializedThenLoad()
                    }
                }
            },
            {
                busy = false
                message = lstr(R.string.ads_consent_failed)
            }
        )
    }

    private fun ensureAdsInitializedThenLoad() {
        if (adsInitialized) {
            loadAd()
        } else {
            MobileAds.initialize(activity) {
                adsInitialized = true
                activity.runOnUiThread { loadAd() }
            }
        }
    }

    private fun loadAd() {
        activity.lifecycleScope.launch {
            val claim = if (debugLocal) {
                "debug"
            } else {
                runCatching { api("/claim", JSONObject()).getString("claim") }.getOrElse {
                    busy = false
                    message = lstr(R.string.ads_prepare_failed_fmt, it.message.orEmpty())
                    return@launch
                }
            }

            val unitId = if (BuildConfig.DEBUG) {
                "ca-app-pub-3940256099942544/5224354917"
            } else {
                BuildConfig.AD_UNIT
            }

            RewardedAd.load(
                activity,
                unitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdFailedToLoad(e: LoadAdError) {
                        busy = false
                        message = lstr(R.string.ads_none_available)
                    }

                    override fun onAdLoaded(ad: RewardedAd) {
                        if (!debugLocal) {
                            ad.setServerSideVerificationOptions(
                                ServerSideVerificationOptions.Builder().setCustomData(claim).build()
                            )
                        }
                        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                            override fun onAdDismissedFullScreenContent() {
                                busy = false
                                refresh()
                            }

                            override fun onAdFailedToShowFullScreenContent(e: AdError) {
                                busy = false
                                message = lstr(R.string.ads_show_failed)
                            }
                        }
                        ad.show(activity) {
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
                                        val updated = runCatching { api("/state") }.getOrNull()
                                        if (updated != null) {
                                            applyState(updated)
                                            if (credits > baselineCredits) {
                                                message = lstr(R.string.ads_reward_credited)
                                                return@launch
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    fun recoveryCode(): String = recoveryCodeState.ifEmpty { token }

    fun setRecoveryCode(code: String): Boolean {
        val normalized = code.trim().lowercase().replace("-", "").replace(" ", "")
        if (!Regex("^[a-f0-9]{64}$").matches(normalized)) return false
        token = normalized
        recoveryCodeState = normalized
        activity.lifecycleScope.launch(Dispatchers.IO) {
            vault.replaceToken(normalized)
        }
        refresh()
        return true
    }

    fun privacy() {
        if (childSafeIsolated) {
            message = lstr(R.string.ads_child_adfree)
            return
        }
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { e ->
            message = e?.message ?: lstr(R.string.ads_privacy_updated)
        }
    }

    fun close() {
        client.endConnection()
    }

    suspend fun deleteRemote(): Boolean {
        val ok = if (BuildConfig.API_URL.isBlank()) {
            true
        } else {
            runCatching {
                api("/delete", JSONObject())
                true
            }.getOrElse {
                message = lstr(R.string.account_delete_remote_failed_fmt, it.message.orEmpty())
                false
            }
        }
        if (ok) {
            val fresh = withContext(Dispatchers.IO) {
                vault.clear()
                vault.getOrCreateToken()
            }
            token = fresh
            recoveryCodeState = fresh
            credits = 0
            until = 0L
            subscriptionStatus = "NONE"
            pendingRecovery = null
            store.refreshSnapshotAsync()
        }
        return ok
    }

    private suspend fun api(path: String, body: JSONObject? = null): JSONObject {
        val tok = ensureToken()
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
