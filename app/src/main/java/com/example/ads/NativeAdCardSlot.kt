package com.example.ads

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView

enum class NativeAdStyle {
    CHAT_RESPONSE,
    GALLERY,
    ALL_TOOLS
}

sealed interface NativeAdSlotState {
    data object Loading : NativeAdSlotState
    data class Loaded(val ad: NativeAd) : NativeAdSlotState
    data object Failed : NativeAdSlotState
}

@Stable
class NativeAdSlotStore {
    private val states = mutableStateMapOf<String, NativeAdSlotState>()
    private var disposed = false

    fun stateFor(slotKey: String): NativeAdSlotState? = states[slotKey]

    fun requestIfNeeded(context: Context, slotKey: String) {
        if (!AdConfig.ADS_ENABLED || disposed) return
        if (states.containsKey(slotKey)) return
        states[slotKey] = NativeAdSlotState.Loading
        AdMobController.initializeIfEnabled(context)

        try {
            val options = NativeAdOptions.Builder()
                .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                .build()
            val loader = AdLoader.Builder(context.applicationContext, AdConfig.NATIVE_AD_UNIT_ID)
                .withNativeAdOptions(options)
                .forNativeAd { nativeAd ->
                    if (disposed) {
                        nativeAd.destroy()
                        return@forNativeAd
                    }
                    val previous = (states[slotKey] as? NativeAdSlotState.Loaded)?.ad
                    if (previous != null && previous !== nativeAd) {
                        previous.destroy()
                    }
                    states[slotKey] = NativeAdSlotState.Loaded(nativeAd)
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w("NativeAdSlot", "Native ad [$slotKey] failed: ${error.message}")
                        if (!disposed) {
                            states[slotKey] = NativeAdSlotState.Failed
                        }
                    }
                })
                .build()
            loader.loadAd(AdRequest.Builder().build())
        } catch (t: Throwable) {
            Log.w("NativeAdSlot", "Native ad [$slotKey] threw", t)
            if (!disposed) {
                states[slotKey] = NativeAdSlotState.Failed
            }
        }
    }

    fun clear() {
        states.values.forEach { entry ->
            if (entry is NativeAdSlotState.Loaded) {
                try {
                    entry.ad.destroy()
                } catch (_: Throwable) {
                }
            }
        }
        states.clear()
    }

    fun dispose() {
        disposed = true
        clear()
    }
}

@Composable
fun rememberNativeAdSlotStore(): NativeAdSlotStore {
    val store = remember { NativeAdSlotStore() }
    DisposableEffect(store) {
        onDispose {
            store.dispose()
        }
    }
    return store
}

@Composable
fun NativeAdCardSlot(
    modifier: Modifier = Modifier,
    style: NativeAdStyle = NativeAdStyle.GALLERY,
    slotKey: String = style.name,
    store: NativeAdSlotStore? = null
) {
    if (!AdConfig.ADS_ENABLED) return

    val context = LocalContext.current
    val sdkReady by AdMobController.isInitialized.collectAsStateWithLifecycle()
    DisposableEffect(context) {
        AdMobController.initializeIfEnabled(context)
        onDispose {}
    }

    val resolvedAd: NativeAd? = if (store != null) {
        DisposableEffect(store, slotKey, sdkReady) {
            if (sdkReady) {
                store.requestIfNeeded(context, slotKey)
            }
            onDispose {}
        }
        (store.stateFor(slotKey) as? NativeAdSlotState.Loaded)?.ad
    } else {
        var localAd by remember(slotKey) { mutableStateOf<NativeAd?>(null) }
        DisposableEffect(context, slotKey, sdkReady) {
            if (!sdkReady) {
                return@DisposableEffect onDispose {}
            }
            var active = true
            try {
                val options = NativeAdOptions.Builder()
                    .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                    .build()
                val loader = AdLoader.Builder(context.applicationContext, AdConfig.NATIVE_AD_UNIT_ID)
                    .withNativeAdOptions(options)
                    .forNativeAd { nativeAd ->
                        if (!active) {
                            nativeAd.destroy()
                            return@forNativeAd
                        }
                        localAd?.destroy()
                        localAd = nativeAd
                    }
                    .withAdListener(object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            Log.w("NativeAdSlot", "Native ad [$slotKey] failed: ${error.message}")
                        }
                    })
                    .build()
                loader.loadAd(AdRequest.Builder().build())
            } catch (t: Throwable) {
                Log.w("NativeAdSlot", "Native ad [$slotKey] threw", t)
            }
            onDispose {
                active = false
                localAd?.destroy()
                localAd = null
            }
        }
        localAd
    }

    // Gracefully collapse when loading or failed so zero empty space appears
    val nativeAd = resolvedAd ?: return

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardShape = when (style) {
        NativeAdStyle.CHAT_RESPONSE -> RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = 4.dp,
            bottomEnd = 18.dp
        )
        NativeAdStyle.GALLERY, NativeAdStyle.ALL_TOOLS -> RoundedCornerShape(18.dp)
    }
    val borderColor = if (isDark) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    val badgeAccent = when (style) {
        NativeAdStyle.CHAT_RESPONSE -> if (isDark) Color(0xFFD4A754) else MaterialTheme.colorScheme.primary
        NativeAdStyle.GALLERY, NativeAdStyle.ALL_TOOLS -> MaterialTheme.colorScheme.secondary
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val ctaContainer = when (style) {
        NativeAdStyle.CHAT_RESPONSE -> if (isDark) Color(0xFF2B6DF5) else primaryColor
        NativeAdStyle.GALLERY, NativeAdStyle.ALL_TOOLS -> primaryColor
    }
    val ctaTextColor = if (ctaContainer == primaryColor) onPrimaryColor else Color.White
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val iconContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)

    val cardContent: @Composable (Modifier) -> Unit = { cardModifier ->
        Card(
            shape = cardShape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(0.8.dp, borderColor),
            modifier = cardModifier.testTag("native_ad_slot_${slotKey}")
        ) {
            NativeAdAndroidView(
                nativeAd = nativeAd,
                style = style,
                onSurfaceArgb = onSurface.toArgb(),
                onSurfaceVariantArgb = onSurfaceVariant.toArgb(),
                badgeAccentArgb = badgeAccent.toArgb(),
                badgeBgArgb = badgeAccent.copy(alpha = 0.16f).toArgb(),
                iconBgArgb = iconContainerColor.toArgb(),
                ctaBgArgb = ctaContainer.toArgb(),
                ctaTextArgb = ctaTextColor.toArgb()
            )
        }
    }

    if (style == NativeAdStyle.CHAT_RESPONSE) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            cardContent(Modifier.widthIn(max = 350.dp))
        }
    } else {
        cardContent(modifier.fillMaxWidth())
    }
}

@Composable
private fun NativeAdAndroidView(
    nativeAd: NativeAd,
    style: NativeAdStyle,
    onSurfaceArgb: Int,
    onSurfaceVariantArgb: Int,
    badgeAccentArgb: Int,
    badgeBgArgb: Int,
    iconBgArgb: Int,
    ctaBgArgb: Int,
    ctaTextArgb: Int
) {
    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        factory = { ctx ->
            fun dp(value: Int): Int = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value.toFloat(),
                ctx.resources.displayMetrics
            ).toInt()

            val root = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }

            // Attribution row ("Ad" / "Sponsored" pill + Advertiser, leaving right space for AdChoices)
            val attributionRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 0, dp(28), dp(8))
            }

            val adBadge = TextView(ctx).apply {
                text = if (style == NativeAdStyle.CHAT_RESPONSE) "Sponsored" else "Ad"
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setPadding(dp(8), dp(2), dp(8), dp(2))
                background = GradientDrawable().apply {
                    cornerRadius = dp(99).toFloat()
                    setColor(badgeBgArgb)
                }
            }

            val advertiserView = TextView(ctx).apply {
                textSize = 11.5f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(dp(8), 0, 0, 0)
            }

            attributionRow.addView(adBadge)
            attributionRow.addView(advertiserView)
            root.addView(attributionRow)

            // Optional MediaView for Gallery style when media is available
            val mediaView = if (style == NativeAdStyle.GALLERY) {
                MediaView(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(146)
                    ).apply {
                        bottomMargin = dp(10)
                    }
                    clipToOutline = true
                }.also { root.addView(it) }
            } else {
                null
            }

            // Header row: Icon + Headline
            val headerRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(6)
                }
            }

            val iconView = ImageView(ctx).apply {
                val iconSize = dp(40)
                layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply {
                    marginEnd = dp(10)
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
                setPadding(dp(4), dp(4), dp(4), dp(4))
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(iconBgArgb)
                }
                clipToOutline = true
            }

            val headlineView = TextView(ctx).apply {
                textSize = 15.5f
                setTypeface(null, Typeface.BOLD)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            headerRow.addView(iconView)
            headerRow.addView(headlineView)
            root.addView(headerRow)

            // Body copy
            val bodyView = TextView(ctx).apply {
                textSize = 13f
                maxLines = 3
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(10)
                }
            }
            root.addView(bodyView)

            // CTA button
            val ctaView = Button(ctx).apply {
                isAllCaps = false
                textSize = 13.5f
                setTypeface(null, Typeface.BOLD)
                minHeight = dp(48)
                minimumHeight = dp(48)
                setPadding(dp(16), dp(8), dp(16), dp(8))
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(ctaBgArgb)
                }
                layoutParams = LinearLayout.LayoutParams(
                    if (style == NativeAdStyle.ALL_TOOLS || style == NativeAdStyle.GALLERY) {
                        ViewGroup.LayoutParams.MATCH_PARENT
                    } else {
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    },
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            root.addView(ctaView)

            NativeAdView(ctx).apply {
                tag = NativeViewRefs(
                    adBadge = adBadge,
                    advertiserView = advertiserView,
                    iconView = iconView,
                    headlineView = headlineView,
                    bodyView = bodyView,
                    ctaView = ctaView,
                    mediaView = mediaView
                )
                this.advertiserView = advertiserView
                this.iconView = iconView
                this.headlineView = headlineView
                this.bodyView = bodyView
                this.callToActionView = ctaView
                if (mediaView != null) {
                    this.mediaView = mediaView
                }
                addView(root)
            }
        },
        update = { adView ->
            val refs = adView.tag as? NativeViewRefs ?: return@AndroidView
            val density = adView.resources.displayMetrics.density
            fun dpf(v: Int): Float = v * density

            refs.adBadge.setTextColor(badgeAccentArgb)
            refs.adBadge.background = GradientDrawable().apply {
                cornerRadius = dpf(99)
                setColor(badgeBgArgb)
            }

            refs.advertiserView.setTextColor(onSurfaceVariantArgb)
            val advertiserText = nativeAd.advertiser
            if (advertiserText.isNullOrBlank()) {
                refs.advertiserView.visibility = View.GONE
            } else {
                refs.advertiserView.visibility = View.VISIBLE
                refs.advertiserView.text = advertiserText
            }

            val icon = nativeAd.icon
            if (icon?.drawable != null) {
                refs.iconView.visibility = View.VISIBLE
                refs.iconView.setImageDrawable(icon.drawable)
                refs.iconView.background = GradientDrawable().apply {
                    cornerRadius = dpf(12)
                    setColor(iconBgArgb)
                }
            } else {
                refs.iconView.visibility = View.GONE
            }

            refs.headlineView.setTextColor(onSurfaceArgb)
            refs.headlineView.text = nativeAd.headline.orEmpty()

            refs.bodyView.setTextColor(onSurfaceVariantArgb)
            val bodyText = nativeAd.body
            if (bodyText.isNullOrBlank()) {
                refs.bodyView.visibility = View.GONE
            } else {
                refs.bodyView.visibility = View.VISIBLE
                refs.bodyView.text = bodyText
            }

            refs.mediaView?.let { mv ->
                val media = nativeAd.mediaContent
                if (media != null) {
                    mv.visibility = View.VISIBLE
                    mv.mediaContent = media
                } else {
                    mv.visibility = View.GONE
                }
            }

            refs.ctaView.setTextColor(ctaTextArgb)
            refs.ctaView.background = GradientDrawable().apply {
                cornerRadius = dpf(12)
                setColor(ctaBgArgb)
            }
            val ctaText = nativeAd.callToAction
            if (ctaText.isNullOrBlank()) {
                refs.ctaView.visibility = View.GONE
            } else {
                refs.ctaView.visibility = View.VISIBLE
                refs.ctaView.text = ctaText
            }

            if (refs.boundAd !== nativeAd) {
                refs.boundAd = nativeAd
                adView.setNativeAd(nativeAd)
            }
        }
    )
}

private data class NativeViewRefs(
    val adBadge: TextView,
    val advertiserView: TextView,
    val iconView: ImageView,
    val headlineView: TextView,
    val bodyView: TextView,
    val ctaView: Button,
    val mediaView: MediaView?,
    var boundAd: NativeAd? = null
)
