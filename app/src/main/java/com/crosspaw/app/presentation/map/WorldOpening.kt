package com.crosspaw.app.presentation.map

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.crosspaw.app.R
import com.crosspaw.app.presentation.common.GameText

/** Timing of the "new world" cloud transition. */
object WorldOpeningConfig {
    const val CLOSE_MS = 600
    const val HOLD_MS = 1_100L
    const val OPEN_MS = 700
}

/** Each cloud bank covers a little over half of the screen. */
private const val PANEL_FRACTION = 0.54f

/** Height of the fluffy edge, in map units. */
private const val EDGE_HEIGHT = 146f

/** The title appears during the last part of the closing. */
private const val TITLE_FROM = 0.7f

/**
 * Two banks of cloud that slide over the screen and apart again when a new world opens.
 *
 * @param closed 0 = fully open, 1 = the clouds meet in the middle.
 */
@Composable
fun WorldOpening(world: MapWorld, closed: () -> Float, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            // Swallow touches while the clouds move.
            .pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
            },
    ) {
        val unit = maxWidth / MapWorld.MAP_WIDTH
        val panel = maxHeight * PANEL_FRACTION
        val edge = unit * EDGE_HEIGHT
        for (top in listOf(true, false)) {
            val direction = if (top) -1f else 1f
            Box(
                Modifier
                    .align(if (top) Alignment.TopCenter else Alignment.BottomCenter)
                    .graphicsLayer { translationY = direction * (1f - closed()) * (panel + edge).toPx() }
                    .fillMaxWidth()
                    .height(panel)
                    .background(Color.White),
            ) {
                Image(
                    painter = painterResource(R.drawable.map_cloud),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .align(if (top) Alignment.BottomCenter else Alignment.TopCenter)
                        .graphicsLayer { translationY = -direction * edge.toPx() / 2 }
                        .fillMaxWidth()
                        .height(edge),
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    alpha = ((closed() - TITLE_FROM) / (1f - TITLE_FROM)).coerceIn(0f, 1f)
                    translationY = -(unit * 70).toPx()
                },
        ) {
            GameText(stringResource(R.string.map_new_world), unit * 16, WorldAccentColor, decorative = false)
            GameText(stringResource(world.title), unit * 34, WorldTitleColor, decorative = false)
        }
    }
}
