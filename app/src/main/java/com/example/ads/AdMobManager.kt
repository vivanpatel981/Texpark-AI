package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.crash.StudioCrashlytics
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Central AdMob configuration with live AdMob Ad Unit IDs.
 */
object AdConfig {
    const val ADS_ENABLED: Boolean = true

    const val BANNER_AD_UNIT_ID: String = "ca-app-pub-6178402035798483/6784761468"
    const val NATIVE_AD_UNIT_ID: String = "ca-app-pub-6178402035798483/2845516452"
    const val REWARDED_AD_UNIT_ID: String = "ca-app-pub-6178402035798483/2994077309"

    const val VIDEO_AD_REWARD_REBELS: Long = 250L
    const val REFERRAL_REWARD_REBELS: Long = 500L
}

enum class RewardedAdStatus {
    IDLE,
    LOADING,
    READY,
    FAILED
}

object AdMobController {
    private const val TAG = "AdMobController"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var initialized = false

    @Volatile
    private var initializing = false

    @Volatile
    private var cachedRewardedAd: RewardedAd? = null

    @Volatile
    private var isLoadingRewarded = false

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _rewardedStatus = MutableStateFlow(RewardedAdStatus.IDLE)
    val rewardedStatus: StateFlow<RewardedAdStatus> = _rewardedStatus.asStateFlow()

    fun initializeIfEnabled(context: Context, initialDelayMs: Long = 0L) {
        if (!AdConfig.ADS_ENABLED || initialized || initializing) return
        initializing = true
        val appContext = context.applicationContext
        initScope.launch {
            try {
                if (initialDelayMs > 0L) {
                    delay(initialDelayMs)
                }
                MobileAds.initialize(appContext) {
                    initialized = true
                    initializing = false
                    _isInitialized.value = true
                    initScope.launch {
                        delay(1200L)
                        preloadRewardedAd(appContext)
                    }
                }
            } catch (t: Throwable) {
                initializing = false
                _rewardedStatus.value = RewardedAdStatus.FAILED
                Log.w(TAG, "MobileAds initialization skipped", t)
                StudioCrashlytics.recordNonFatal("AdMobInit", t)
            }
        }
    }

    fun preloadRewardedAd(context: Context) {
        if (!AdConfig.ADS_ENABLED) return
        val appContext = context.applicationContext
        if (!initialized) {
            initializeIfEnabled(appContext)
            return
        }
        if (isLoadingRewarded || cachedRewardedAd != null) return
        runOnMain {
            if (isLoadingRewarded || cachedRewardedAd != null) return@runOnMain
            isLoadingRewarded = true
            _rewardedStatus.value = RewardedAdStatus.LOADING
            try {
                val request = AdRequest.Builder().build()
                RewardedAd.load(
                    appContext,
                    AdConfig.REWARDED_AD_UNIT_ID,
                    request,
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            cachedRewardedAd = ad
                            isLoadingRewarded = false
                            _rewardedStatus.value = RewardedAdStatus.READY
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            cachedRewardedAd = null
                            isLoadingRewarded = false
                            _rewardedStatus.value = RewardedAdStatus.FAILED
                            Log.w(TAG, "RewardedAd failed to load: ${error.message}")
                        }
                    }
                )
            } catch (t: Throwable) {
                cachedRewardedAd = null
                isLoadingRewarded = false
                _rewardedStatus.value = RewardedAdStatus.FAILED
                Log.w(TAG, "RewardedAd load threw exception", t)
                StudioCrashlytics.recordNonFatal("RewardedAdLoad", t)
            }
        }
    }

    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onDisabledOrUnavailable: (String) -> Unit,
        onAdClosed: () -> Unit = {}
    ) {
        if (!AdConfig.ADS_ENABLED) {
            onDisabledOrUnavailable("Rewarded video ads are currently disabled.")
            return
        }
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onDisabledOrUnavailable("Unable to display ad outside an active screen.")
            return
        }

        val ad = cachedRewardedAd
        if (ad == null) {
            val wasLoading = isLoadingRewarded
            preloadRewardedAd(activity)
            val msg = if (wasLoading) {
                "Rewarded video ad is still loading. Please try again in a moment."
            } else {
                "Rewarded video ad isn't ready yet. Loading a fresh ad now..."
            }
            onDisabledOrUnavailable(msg)
            return
        }

        cachedRewardedAd = null
        _rewardedStatus.value = RewardedAdStatus.IDLE
        var rewardGranted = false

        try {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    ad.fullScreenContentCallback = null
                    preloadRewardedAd(activity.applicationContext)
                    onAdClosed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    ad.fullScreenContentCallback = null
                    Log.w(TAG, "RewardedAd failed to show: ${adError.message}")
                    preloadRewardedAd(activity.applicationContext)
                    onDisabledOrUnavailable("Ad unavailable right now. Loading a new video...")
                }
            }
            ad.show(activity) {
                if (!rewardGranted) {
                    rewardGranted = true
                    onRewardEarned()
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Error showing RewardedAd", t)
            StudioCrashlytics.recordNonFatal("RewardedAdShow", t)
            preloadRewardedAd(activity.applicationContext)
            onDisabledOrUnavailable("Ad unavailable right now. Please try again shortly.")
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }
}
