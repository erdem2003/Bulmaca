package com.voyaword.app.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.voyaword.app.BuildConfig
import com.voyaword.app.VoyawordApp

/** One banner ad. [height] is 0 while there is none, so the screen can use the whole height. */
@Stable
class BannerState internal constructor(internal val view: AdView?, private val fullHeight: Dp) {
    internal var failed by mutableStateOf(false)

    /** Kept free from before the ad arrives, so a button never moves away under a finger. */
    val height: Dp get() = if (view == null || failed) 0.dp else fullHeight
}

@Composable
fun rememberBanner(): BannerState {
    val context = LocalContext.current
    val ads = (context.applicationContext as VoyawordApp).container.ads
    val allowed by ads.allowed.collectAsState()
    val width = LocalConfiguration.current.screenWidthDp
    val state = remember(allowed, width) {
        if (!allowed) return@remember BannerState(null, 0.dp)
        val size = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, width)
        val view = AdView(context).apply {
            adUnitId = BuildConfig.BANNER_AD_UNIT
            setAdSize(size)
        }
        BannerState(view, size.height.dp).also { banner ->
            view.adListener = object : AdListener() {
                override fun onAdLoaded() {
                    banner.failed = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    banner.failed = true
                }
            }
            view.loadAd(AdRequest.Builder().build())
        }
    }
    DisposableEffect(state) { onDispose { state.view?.destroy() } }
    return state
}

/** The banner above the system navigation bar. Place it at the bottom of the screen. */
@Composable
fun AdBanner(state: BannerState, modifier: Modifier = Modifier) {
    val view = state.view ?: return
    if (state.height == 0.dp) return
    Box(modifier.fillMaxWidth().background(Color.White).navigationBarsPadding().height(state.height), Alignment.Center) {
        AndroidView(factory = { view })
    }
}
