package com.voyaword.app.core.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AgeRestrictedTreatment
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.voyaword.app.BuildConfig
import com.voyaword.app.domain.monetization.InterstitialPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Whether an ad for hints can be watched now. */
enum class RewardedState { LOADING, READY, OFFLINE, NONE }

/**
 * AdMob for the whole app. Everything here is optional: without a connection no ad loads and the
 * game plays on.
 *
 * The game is for all ages and does not ask for the player's age, so everybody is treated as a
 * child: no personalised ads, no advertising id and only ads rated G.
 * Call from the main thread.
 */
class Ads(private val app: Context, private val scope: CoroutineScope = MainScope()) {
    private val _allowed = MutableStateFlow(false)

    /** The SDK is ready and ads may be requested. */
    val allowed: StateFlow<Boolean> = _allowed.asStateFlow()

    private val _rewarded = MutableStateFlow(RewardedState.LOADING)
    val rewarded: StateFlow<RewardedState> = _rewarded.asStateFlow()

    private var asking = false
    private var loading = false
    private var ad: RewardedAd? = null
    private var loadedAt = 0L
    private var interstitial: InterstitialAd? = null
    private var interstitialLoadedAt = 0L
    private var loadingInterstitial = false
    private var policy = InterstitialPolicy()

    /** Asks for permission to request ads and gets the first ad ready. Safe to call again. */
    fun start(activity: Activity) {
        if (_allowed.value) {
            loadInterstitial()
            return loadRewarded()
        }
        if (asking) return
        asking = true
        _rewarded.value = RewardedState.LOADING
        val consent = UserMessagingPlatform.getConsentInformation(app)
        // Under the age of consent: no consent form is shown and ads stay non-personalised.
        val request = ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(true).build()
        val answered = {
            if (consent.canRequestAds()) {
                initialize()
            } else {
                asking = false
                _rewarded.value = RewardedState.OFFLINE
            }
        }
        consent.requestConsentInfoUpdate(activity, request, { answered() }, { answered() })
    }

    private fun initialize() {
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setAgeRestrictedTreatment(AgeRestrictedTreatment.CHILD)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                .build(),
        )
        scope.launch {
            withContext(Dispatchers.IO) { MobileAds.initialize(app) {} }
            asking = false
            _allowed.value = true
            loadRewarded()
            loadInterstitial()
        }
    }

    private fun loadInterstitial() {
        if (loadingInterstitial || !_allowed.value) return
        if (interstitial != null && SystemClock.elapsedRealtime() - interstitialLoadedAt < AD_LIFETIME_MS) return
        interstitial = null
        loadingInterstitial = true
        InterstitialAd.load(app, BuildConfig.INTERSTITIAL_AD_UNIT, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(loaded: InterstitialAd) {
                loadingInterstitial = false
                interstitial = loaded
                interstitialLoadedAt = SystemClock.elapsedRealtime()
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                loadingInterstitial = false
            }
        })
    }

    /** Counts a solved level and gets an ad ready if there is none. */
    fun levelSolved() {
        policy = policy.levelSolved()
        loadInterstitial()
    }

    /** Runs [then] once: after the ad when one is due and ready, otherwise straight away. */
    fun betweenLevels(activity: Activity?, cityFinished: Boolean, then: () -> Unit) {
        val now = SystemClock.elapsedRealtime()
        val ready = interstitial?.takeIf { now - interstitialLoadedAt < AD_LIFETIME_MS }
        if (activity == null || ready == null || !policy.canShow(now, cityFinished)) return then()
        interstitial = null
        ready.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                policy = policy.interstitialShown(SystemClock.elapsedRealtime())
                loadInterstitial()
                then()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                loadInterstitial()
                then()
            }
        }
        ready.show(activity)
    }

    private fun loadRewarded() {
        if (loading) return
        if (ad != null && SystemClock.elapsedRealtime() - loadedAt < AD_LIFETIME_MS) return
        ad = null
        loading = true
        _rewarded.value = RewardedState.LOADING
        RewardedAd.load(app, BuildConfig.REWARDED_AD_UNIT, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(loaded: RewardedAd) {
                loading = false
                ad = loaded
                loadedAt = SystemClock.elapsedRealtime()
                _rewarded.value = RewardedState.READY
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                loading = false
                _rewarded.value = if (error.code == AdRequest.ERROR_CODE_NETWORK_ERROR) RewardedState.OFFLINE else RewardedState.NONE
            }
        })
    }

    /** Shows the ad. [onReward] runs only when the player watched enough of it to earn the reward. */
    fun showRewarded(activity: Activity, onReward: () -> Unit) {
        val ready = ad ?: return loadRewarded()
        ad = null
        _rewarded.value = RewardedState.LOADING
        ready.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                policy = policy.rewardedShown(SystemClock.elapsedRealtime())
                loadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) = loadRewarded()
        }
        ready.show(activity) { onReward() }
    }

    private companion object {
        /** Google drops a loaded ad after an hour; a little less keeps clear of that. */
        const val AD_LIFETIME_MS = 55 * 60 * 1000L
    }
}
