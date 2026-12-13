package com.wordala.app.presentation.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wordala.app.R

/** Values from the approved splash design (Figma 02 · Splash, "nihai" + Splash / Dolma barı). */
object SplashConfig {
    const val FILL_DURATION_MS = 3_000

    /** Bottom edge color of the splash image; fills the space below it on tall screens. */
    val ScreenBackground = Color(0xFFDBE8F1)

    val BarWidth = 240.dp
    val BarHeight = 14.dp
    val BarBottomPadding = 52.dp
    val BarBorderWidth = 2.dp
    val BarTrack = Color.White.copy(alpha = 0.55f)
    val BarBorder = Color(0xFF294FCC)
    val BarFillStart = Color(0xFFFFC726)
    val BarFillEnd = Color(0xFFFFA80D)
}

/**
 * Full-screen splash shown after the system splash: the "nihai" image across the
 * full width, a yellow progress bar at the bottom. When the bar is full, [onFinished] runs.
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnFinished = rememberUpdatedState(onFinished)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = SplashConfig.FILL_DURATION_MS, easing = LinearEasing),
        )
        currentOnFinished.value()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SplashConfig.ScreenBackground),
    ) {
        Image(
            painter = painterResource(R.drawable.splash_nihai),
            contentDescription = stringResource(R.string.splash_art_description),
            contentScale = ContentScale.FillWidth,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
        )
        LoadingBar(
            progress = progress.value,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = SplashConfig.BarBottomPadding),
        )
    }
}

@Composable
private fun LoadingBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = 50)
    val description = stringResource(R.string.splash_loading_description)
    Box(
        modifier = modifier
            .size(SplashConfig.BarWidth, SplashConfig.BarHeight)
            .clip(shape)
            .background(SplashConfig.BarTrack)
            .border(SplashConfig.BarBorderWidth, SplashConfig.BarBorder, shape)
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(SplashConfig.BarFillStart, SplashConfig.BarFillEnd))),
        )
    }
}
