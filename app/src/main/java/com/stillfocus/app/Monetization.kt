package com.stillfocus.app

import android.app.Activity
import androidx.compose.runtime.*
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import com.android.billingclient.api.*
import com.google.android.gms.ads.*
import com.google.android.gms.ads.rewarded.*
import com.google.android.ump.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.security.MessageDigest
import java.security.SecureRandom

class Monetization(private val activity:MainActivity,private val store:Store){
    var message by mutableStateOf("");private set
    var busy by mutableStateOf(false);private set
    var price by mutableStateOf("Not available");private set
    var credits by mutableIntStateOf(0);private set
    var until by mutableLongStateOf(0);private set
    val premium get()=until>System.currentTimeMillis()
    private val debugLocal=BuildConfig.DEBUG && BuildConfig.API_URL.isBlank()
    private val token:String by lazy(LazyThreadSafetyMode.SYNCHRONIZED){store.prefs.getString("install_token",null)?:ByteArray(32).also{SecureRandom().nextBytes(it)}.joinToString(""){"%02x".format(it.toInt() and 255)}.also{store.prefs.edit { putString("install_token",it) }}}
    private val accountId get()=MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString(""){"%02x".format(it.toInt() and 255)}
    private var details:ProductDetails?=null
    private var offer:ProductDetails.SubscriptionOfferDetails?=null
    private var adsReady=false
    private val consent=UserMessagingPlatform.getConsentInformation(activity)
    private val client=BillingClient.newBuilder(activity).enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()).setListener{result,purchases->if(result.responseCode==BillingClient.BillingResponseCode.OK)verify(purchases.orEmpty()) else message=result.debugMessage.ifBlank{"Purchase not completed"}}.build()
    fun connect(){if(client.isReady)return;client.startConnection(object:BillingClientStateListener{override fun onBillingServiceDisconnected(){message="Play Billing disconnected. Tap refresh to retry."};override fun onBillingSetupFinished(r:BillingResult){if(r.responseCode==BillingClient.BillingResponseCode.OK){loadProducts();restore()}else message="Play Billing unavailable: ${r.debugMessage}"}})}
    private fun loadProducts(){val p=QueryProductDetailsParams.Product.newBuilder().setProductId(BuildConfig.PRODUCT_ID).setProductType(BillingClient.ProductType.SUBS).build();client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(p)).build()){r,res->activity.runOnUiThread{details=res.productDetailsList.firstOrNull();offer=details?.subscriptionOfferDetails?.firstOrNull{it.offerId==null && it.pricingPhases.pricingPhaseList.size==1 && it.pricingPhases.pricingPhaseList[0].billingPeriod=="P1M"};price=offer?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice?:"Unavailable";if(r.responseCode!=0)message=r.debugMessage}}}
    fun buy(){if(BuildConfig.API_URL.isBlank()){message="Configure verification backend before accepting payments.";return};val d=details;val o=offer;if(d==null||o==null){message="Monthly plan is not available in Play. Refresh after setup.";return};val p=BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).setOfferToken(o.offerToken).build();val r=client.launchBillingFlow(activity,BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(p)).setObfuscatedAccountId(accountId).build());if(r.responseCode!=0)message=r.debugMessage}
    fun restore(){if(!client.isReady){connect();return};client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()){r,p->if(r.responseCode==0){verify(p);refresh()}else activity.runOnUiThread{message=r.debugMessage}}}
    private fun verify(purchases:List<Purchase>){if(BuildConfig.API_URL.isBlank())return;activity.lifecycleScope.launch{for(p in purchases){if(p.purchaseState!=Purchase.PurchaseState.PURCHASED){message="Payment pending";continue};runCatching{api("/purchase",JSONObject().put("purchaseToken",p.purchaseToken))}.onSuccess{applyState(it);message="Purchase verified"}.onFailure{message="Verification failed: ${it.message}"}}}}
    fun refresh(){if(debugLocal){credits=store.prefs.getInt("debug_credits",0);return};if(BuildConfig.API_URL.isBlank())return;activity.lifecycleScope.launch{runCatching{api("/state")}.onSuccess{applyState(it)}.onFailure{message="Could not refresh access: ${it.message}"}}}
    private fun applyState(j:JSONObject){credits=j.optInt("credits");until=j.optLong("premiumUntil")}
    suspend fun authorize(minutes:Int):Boolean{if(debugLocal){if(credits<minutes)return false;credits-=minutes;store.prefs.edit { putInt("debug_credits",credits) };return true};if(BuildConfig.API_URL.isBlank())return false;return runCatching{val request=JSONObject().put("minutes",minutes).put("requestId",java.util.UUID.randomUUID().toString());val result=try{api("/spend",request)}catch(e:java.io.IOException){api("/spend",request)};applyState(result);result.optBoolean("allowed")}.getOrElse{message="Access check failed: ${it.message}";false}}
    fun ad(){if(busy)return;if(!store.prefs.getBoolean("adult",false)){message="Rewarded ads are available only to adults in this release.";return};if(!debugLocal&&BuildConfig.API_URL.isBlank()){message="Reward service not configured.";return};if(!BuildConfig.DEBUG&&BuildConfig.AD_UNIT.startsWith("ca-app-pub-3940256099942544")){message="Production ad unit not configured.";return};busy=true
        consent.requestConsentInfoUpdate(activity,ConsentRequestParameters.Builder().build(),{UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity){error->if(error!=null||!consent.canRequestAds()){busy=false;message="Ads not available with current consent."}else loadAd()}},{busy=false;message="Could not obtain ad consent."})
    }
    private fun loadAd(){if(!adsReady){MobileAds.initialize(activity){};adsReady=true};activity.lifecycleScope.launch{val claim=if(debugLocal)"debug" else runCatching{api("/claim",JSONObject()).getString("claim")}.getOrElse{busy=false;message="Could not prepare ad: ${it.message}";return@launch};RewardedAd.load(activity,if(BuildConfig.DEBUG)"ca-app-pub-3940256099942544/5224354917" else BuildConfig.AD_UNIT,AdRequest.Builder().build(),object:RewardedAdLoadCallback(){override fun onAdFailedToLoad(e:LoadAdError){busy=false;message="No ad available. Basic focus remains free."};override fun onAdLoaded(ad:RewardedAd){if(!debugLocal)ad.setServerSideVerificationOptions(ServerSideVerificationOptions.Builder().setCustomData(claim).build());ad.fullScreenContentCallback=object:FullScreenContentCallback(){override fun onAdDismissedFullScreenContent(){busy=false;refresh()};override fun onAdFailedToShowFullScreenContent(e:AdError){busy=false;message="Ad could not be shown"}};ad.show(activity){if(debugLocal){credits+=60;store.prefs.edit { putInt("debug_credits",credits) };message="Test ad: 60 debug minutes"}else{message="Reward pending verification. Refresh if it takes time.";activity.lifecycleScope.launch{repeat(5){delay(3000);runCatching{api("/state")}.onSuccess{applyState(it)}}}}}}})}}
    fun recoveryCode()=token
    fun setRecoveryCode(code:String):Boolean { if(!code.matches(Regex("[a-f0-9]{64}")))return false;store.prefs.edit { putString("install_token",code) };return true }
    fun privacy(){UserMessagingPlatform.showPrivacyOptionsForm(activity){e->message=e?.message?:"Privacy choices updated"}}
    fun close(){client.endConnection()}
    suspend fun deleteRemote():Boolean = if(BuildConfig.API_URL.isBlank())true else runCatching{api("/delete",JSONObject());true}.getOrElse{message="Remote deletion failed: ${it.message}";false}
    private suspend fun api(path:String,body:JSONObject?=null):JSONObject=withContext(Dispatchers.IO){val base=BuildConfig.API_URL.trimEnd('/');require(base.startsWith("https://")){"HTTPS backend required"};val conn=URL(base+path).openConnection() as HttpsURLConnection;try{conn.connectTimeout=12000;conn.readTimeout=12000;conn.instanceFollowRedirects=false;conn.setRequestProperty("Authorization","Bearer $token");if(body!=null){conn.requestMethod="POST";conn.doOutput=true;conn.setRequestProperty("Content-Type","application/json");conn.outputStream.use{it.write(body.toString().toByteArray())}};val status=conn.responseCode;val raw=(if(status in 200..299)conn.inputStream else conn.errorStream)?.bufferedReader()?.use{it.readText()}.orEmpty();if(status !in 200..299)error("HTTP $status");JSONObject(raw)}finally{conn.disconnect()}}
}
