package com.example.ads

import android.util.Log
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.delay

@Composable
fun TopAdBannerSlot(modifier: Modifier = Modifier) {
    if (!AdConfig.ADS_ENABLED) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sdkReady by AdMobController.isInitialized.collectAsStateWithLifecycle()
    var windowSettled by remember { mutableStateOf(false) }
    var isLoaded by remember { mutableStateOf(false) }
    var hasFailed by remember { mutableStateOf(false) }
    var adViewRef by remember { mutableStateOf<AdView?>(null) }

    LaunchedEffect(context, lifecycleOwner, sdkReady) {
        AdMobController.initializeIfEnabled(context, initialDelayMs = 800L)
        if (sdkReady && !windowSettled) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (!windowSettled) {
                    withFrameNanos { }
                    delay(1200L)
                    windowSettled = true
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, adViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> adViewRef?.resume()
                Lifecycle.Event.ON_PAUSE -> adViewRef?.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (!sdkReady || !windowSettled || hasFailed) return

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val widthDp = maxWidth.value.toInt().coerceAtLeast(320)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .testTag("top_banner_ad_slot"),
                factory = { ctx ->
                    val adaptiveSize = try {
                        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp)
                    } catch (_: Throwable) {
                        AdSize.BANNER
                    }
                    AdView(ctx).apply {
                        visibility = View.GONE
                        setAdSize(adaptiveSize)
                        adUnitId = AdConfig.BANNER_AD_UNIT_ID
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        adListener = object : AdListener() {
                            override fun onAdLoaded() {
                                visibility = View.VISIBLE
                                isLoaded = true
                                hasFailed = false
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                Log.w("TopAdBannerSlot", "Banner failed to load: ${error.message}")
                                visibility = View.GONE
                                isLoaded = false
                                hasFailed = true
                            }
                        }
                        post {
                            if (adViewRef === this && !hasFailed) {
                                try {
                                    loadAd(AdRequest.Builder().build())
                                } catch (t: Throwable) {
                                    Log.w("TopAdBannerSlot", "Banner loadAd exception", t)
                                    visibility = View.GONE
                                    hasFailed = true
                                }
                            }
                        }
                    }.also { created ->
                        adViewRef = created
                    }
                },
                onRelease = { adView ->
                    if (adViewRef === adView) {
                        adViewRef = null
                    }
                    try {
                        adView.destroy()
                    } catch (_: Throwable) {
                    }
                }
            )
            if (isLoaded) {
                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}
