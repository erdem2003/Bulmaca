package com.wordala.app.presentation.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.wordala.app.R

/**
 * Values from the splash design: the user's "nihai" image (Figma 02 · Splash, node 67:415),
 * shipped 2x sharpened as `splash_nihai`. Positions are in that node's units:
 * [DESIGN_WIDTH] × [DESIGN_HEIGHT].
 */
object SplashConfig {
    const val FILL_DURATION_MS = 3_000

    const val DESIGN_WIDTH = 1503f
    const val DESIGN_HEIGHT = 2255f

    /** Loading bar geometry and colors, measured from the "nihai" reference (design units). */
    val BarOuter = Rect(left = 240f, top = 1902f, right = 1262f, bottom = 2042f)
    val BarInner = Rect(left = 260f, top = 1928f, right = 1242f, bottom = 2024f)
    const val BarShadowOffset = 10f
    const val BarEdgeWidth = 3f
    const val BarHighlightInset = 14f
    const val BarHighlightHeight = 9f
    val BarShadow = Color(0x809A81F7)
    val BarRim = Color(0xFFFFFFFF)
    val TrackTop = Color(0xFF302BD9)
    val TrackBottom = Color(0xFF496FFC)
    val TrackEdge = Color(0xFF2A1FC4)
    val FillTop = Color(0xFFC479FC)
    val FillBottom = Color(0xFF7F22FA)
    val FillEdge = Color(0xFF6713EF)
    val FillHighlight = Color(0x59FFFFFF)

    /** Bottom edge color of the image; fills the strip behind the navigation bar. */
    val BottomBackground = Color(0xFFB0B0FF)
}

/**
 * Full-screen splash shown after the system splash: the "nihai" image across the full width,
 * anchored to the bottom, with its top rows stretched to fill taller screens. The loading bar
 * is drawn over the bar in the image and fills in [SplashConfig.FILL_DURATION_MS]; then
 * [onFinished] runs.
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
    BoxWithConstraints(modifier.fillMaxSize().background(SplashConfig.BottomBackground)) {
        if (maxWidth > maxHeight) {
            WideSplash(progress.value)
        } else {
            TallSplash(progress.value)
        }
    }
}

/** Landscape: the whole picture at full height in the middle, the sky stretched behind it. */
@Composable
private fun WideSplash(progress: Float) {
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.splash_top),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.Center) {
            val width = maxHeight * (SplashConfig.DESIGN_WIDTH / SplashConfig.DESIGN_HEIGHT)
            Box(Modifier.width(width).fillMaxHeight()) {
                Image(
                    painter = painterResource(R.drawable.splash_nihai),
                    contentDescription = stringResource(R.string.splash_art_description),
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize(),
                )
                LoadingBar(progress = progress, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

/** Portrait: the picture across the full width, its top rows stretched to fill taller screens. */
@Composable
private fun TallSplash(progress: Float) {
    Column(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.splash_top),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            val imageHeight = maxWidth * (SplashConfig.DESIGN_HEIGHT / SplashConfig.DESIGN_WIDTH)
            Image(
                painter = painterResource(R.drawable.splash_nihai),
                contentDescription = stringResource(R.string.splash_art_description),
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(imageHeight),
            )
            LoadingBar(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(imageHeight),
            )
        }
    }
}

/** Draws the loading bar (white rim, blue track, glossy purple fill) at its design position. */
@Composable
private fun LoadingBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.splash_loading_description)
    Canvas(
        modifier = modifier.semantics {
            contentDescription = description
            progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
        },
    ) {
        val k = size.width / SplashConfig.DESIGN_WIDTH
        val outer = SplashConfig.BarOuter.scaled(k)
        val inner = SplashConfig.BarInner.scaled(k)
        val edge = SplashConfig.BarEdgeWidth * k

        pill(outer.translate(Offset(0f, SplashConfig.BarShadowOffset * k)), SolidColor(SplashConfig.BarShadow))
        pill(outer, SolidColor(SplashConfig.BarRim))
        pill(inner, Brush.verticalGradient(listOf(SplashConfig.TrackTop, SplashConfig.TrackBottom), inner.top, inner.bottom))
        pill(inner, SolidColor(SplashConfig.TrackEdge), Stroke(edge))

        if (progress > 0f) {
            val minWidth = inner.height
            val fill = Rect(inner.left, inner.top, inner.left + minWidth + (inner.width - minWidth) * progress, inner.bottom)
            pill(fill, Brush.verticalGradient(listOf(SplashConfig.FillTop, SplashConfig.FillBottom), fill.top, fill.bottom))
            pill(fill, SolidColor(SplashConfig.FillEdge), Stroke(edge))
            val inset = SplashConfig.BarHighlightInset * k
            val shine = Rect(fill.left + inset * 2, fill.top + inset * 0.6f, fill.right - inset * 2, fill.top + inset * 0.6f + SplashConfig.BarHighlightHeight * k)
            if (shine.width > 0f) pill(shine, SolidColor(SplashConfig.FillHighlight))
        }
    }
}

private fun Rect.scaled(k: Float) = Rect(left * k, top * k, right * k, bottom * k)

private fun DrawScope.pill(rect: Rect, brush: Brush, style: DrawStyle = Fill) {
    drawRoundRect(
        brush = brush,
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(rect.height / 2),
        style = style,
    )
}
