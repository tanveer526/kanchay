package com.kanchay.game

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/** Consent (UMP), a rewarded "continue" ad and an interstitial every few levels. Main thread only. */
class AdsManager(
    private val activity: Activity,
    private val onEvent: (String, String) -> Unit
) {
    private val tag = "KanchayAds"
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var consent: ConsentInformation
    private var initialized = false

    @Volatile private var rewarded: RewardedAd? = null
    private var rewardedLoading = false
    private var rewardedRetries = 0

    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var lastFullScreenAt = 0L

    fun start() {
        consent = UserMessagingPlatform.getConsentInformation(activity)
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(tag, "Consent form: ${error.message}")
                    initIfAllowed()
                }
            },
            { error ->
                Log.w(tag, "Consent update failed: ${error.message}")
                onEvent("note", "Consent: ${error.message}")
                initIfAllowed()
            }
        )
        initIfAllowed()
    }

    private fun initIfAllowed() {
        if (initialized || !consent.canRequestAds()) return
        initialized = true
        if (BuildConfig.DEBUG) {
            MobileAds.setRequestConfiguration(
                RequestConfiguration.Builder().setTestDeviceIds(listOf(AdRequest.DEVICE_ID_EMULATOR)).build()
            )
        }
        MobileAds.initialize(activity) {
            handler.post {
                loadRewarded()
                loadInterstitial()
            }
        }
    }

    fun isRewardedReady(): Boolean = rewarded != null

    fun loadRewarded() {
        if (!initialized || rewarded != null || rewardedLoading) return
        rewardedLoading = true
        RewardedAd.load(
            activity,
            BuildConfig.ADMOB_REWARDED_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedLoading = false
                    rewardedRetries = 0
                    rewarded = ad
                    onEvent("ready", "")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedLoading = false
                    rewarded = null
                    Log.w(tag, "Rewarded failed: ${error.message}")
                    onEvent("loadFailed", "Error ${error.code}: ${error.message}")
                    if (rewardedRetries < 3) {
                        rewardedRetries++
                        handler.postDelayed({ loadRewarded() }, 5000L * rewardedRetries)
                    }
                }
            }
        )
    }

    fun showRewarded() {
        val ad = rewarded
        if (ad == null) {
            onEvent("showFailed", "Ad not ready")
            loadRewarded()
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null
                lastFullScreenAt = SystemClock.elapsedRealtime()
                onEvent(if (earned) "closed" else "dismissed", "")
                loadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewarded = null
                onEvent("showFailed", "Ad could not be shown: ${error.message}")
                loadRewarded()
            }
        }
        ad.show(activity) {
            earned = true
            onEvent("rewarded", "")
        }
    }

    private fun loadInterstitial() {
        if (!initialized || interstitial != null || interstitialLoading) return
        interstitialLoading = true
        InterstitialAd.load(
            activity,
            BuildConfig.ADMOB_INTERSTITIAL_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialLoading = false
                    interstitial = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialLoading = false
                    interstitial = null
                    Log.w(tag, "Interstitial failed: ${error.message}")
                    onEvent("note", "Interstitial error ${error.code}: ${error.message}")
                }
            }
        )
    }

    /** Called when the player taps "Next level". Shows an interstitial every 3rd level, at most every 2 minutes. */
    fun onLevelDone(level: Int) {
        if (!initialized || level % 3 != 0) return
        if (SystemClock.elapsedRealtime() - lastFullScreenAt < 120_000L) return
        val ad = interstitial
        if (ad == null) {
            loadInterstitial()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                lastFullScreenAt = SystemClock.elapsedRealtime()
                loadInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitial = null
                loadInterstitial()
            }
        }
        lastFullScreenAt = SystemClock.elapsedRealtime()
        ad.show(activity)
    }

    fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
    }
}
