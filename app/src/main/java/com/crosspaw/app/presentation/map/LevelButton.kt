package com.crosspaw.app.presentation.map

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import com.crosspaw.app.R
import com.crosspaw.app.domain.model.LevelState
import com.crosspaw.app.domain.model.MapProgress
import com.crosspaw.app.presentation.common.GameText
import com.crosspaw.app.presentation.common.Star

/** Colors of the red block level button, from the approved design. */
private class BlockColors(val top: Color, val bottom: Color, val lip: Color, val line: Color, val text: Color)

private val OpenColors =
    BlockColors(Color(0xFFFF7A75), Color(0xFFEA4350), Color(0xFFC23345), Color(0xFF8C2233), Color.White)
private val LockedColors =
    BlockColors(Color(0xFFC99A9E), Color(0xFFB27D84), Color(0xFF94646D), Color(0xFF7A5560), Color(0xFFF6E9EA))
private val BlockShadow = Color(0x55280A1E)
private val BlockGloss = Color(0x8CFFFFFF)
private val GlowColor = Color(0xFFFFDC5A)
private val PadlockColor = Color(0xFF6F4AD8)
private val AvatarBackground = Color(0xFFFFE3F1)

/** Touch area of a level, in map units; larger than the visible block. */
const val LEVEL_TOUCH_SIZE = 54f

/**
 * One level on the map: a red block with its number; stars above when completed, the koala above
 * when it is the current level, a padlock when locked. The layout is [LEVEL_TOUCH_SIZE] square
 * and centered on the block; stars and koala are drawn above it, outside the bounds.
 *
 * @param unit size of one map unit.
 */
@Composable
fun LevelButton(
    level: Int,
    state: LevelState,
    stars: Int,
    description: String,
    unit: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCurrent = state == LevelState.CURRENT
    val block = if (isCurrent) DpSize(unit * 54, unit * 50) else DpSize(unit * 46, unit * 43)
    val colors = if (state == LevelState.LOCKED) LockedColors else OpenColors
    val textSize = when {
        isCurrent -> 25
        level >= 100 -> 17
        else -> 21
    }
    Box(
        modifier = modifier
            .size(unit * LEVEL_TOUCH_SIZE)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (isCurrent) Glow(block, unit)
        Box(
            modifier = Modifier
                .size(block)
                .drawBehind { drawBlock(colors, unit.toPx()) },
            contentAlignment = Alignment.Center,
        ) {
            GameText(
                text = level.toString(),
                size = unit * textSize,
                color = colors.text,
                outline = colors.line,
                outlineWidth = unit * 4,
                modifier = Modifier.padding(bottom = unit * 4),
            )
        }
        when (state) {
            LevelState.COMPLETED -> EarnedStars(stars, unit, Modifier.align(Alignment.TopCenter).offset(y = unit * -10))
            LevelState.LOCKED -> Padlock(unit * 18, Modifier.align(Alignment.BottomEnd))
            LevelState.CURRENT -> KoalaPin(unit, Modifier.align(Alignment.TopCenter).offset(y = unit * -60))
        }
    }
}

private fun DrawScope.drawBlock(c: BlockColors, u: Float) {
    val r = CornerRadius(13 * u)
    drawRoundRect(BlockShadow, Offset(0f, 3 * u), size, r)
    drawRoundRect(c.line, cornerRadius = r)
    val inset = 2 * u
    val face = Size(size.width - 2 * inset, size.height - 2 * inset)
    val inner = CornerRadius(11 * u)
    drawRoundRect(c.lip, Offset(inset, inset), face, inner)
    drawRoundRect(
        Brush.verticalGradient(listOf(c.top, c.bottom)),
        Offset(inset, inset),
        face.copy(height = face.height - 5 * u),
        inner,
    )
    val gloss = Offset(6 * u, 6 * u)
    rotate(-12f, gloss) { drawOval(BlockGloss, gloss, Size(11 * u, 5 * u)) }
}

/** White rim and a pulsing halo, built from stacked translucent shapes so it works on every API level. */
@Composable
private fun Glow(block: DpSize, unit: Dp) {
    val pulse by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "glowPulse",
    )
    Canvas(Modifier.size(block)) {
        val u = unit.toPx()
        fun ring(color: Color, reach: Float) = drawRoundRect(
            color,
            Offset(-reach, -reach),
            Size(size.width + 2 * reach, size.height + 2 * reach),
            CornerRadius(13 * u + reach),
        )
        val halo = (11 + 6 * pulse) * u
        for (step in 1..5) ring(GlowColor.copy(alpha = 0.2f), halo * step / 5)
        ring(Color.White, 4 * u)
    }
}

@Composable
private fun EarnedStars(stars: Int, unit: Dp, modifier: Modifier = Modifier) {
    Row(modifier.requiredWidth(unit * 50), horizontalArrangement = Arrangement.Center) {
        repeat(MapProgress.MAX_STARS) { i ->
            val middle = i == 1
            Star(
                earned = i < stars,
                size = unit * (if (middle) 17 else 15),
                modifier = Modifier.offset(y = unit * (if (middle) -4 else 1)),
            )
        }
    }
}

/** Round badge with a padlock; also used on the locked world gate. */
@Composable
fun Padlock(size: Dp, modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .size(size)
            .background(PadlockColor, CircleShape)
            .border(size * 0.11f, Color.White, CircleShape),
    ) {
        val s = this.size.width
        val shackle = Path().apply {
            moveTo(s * .38f, s * .48f)
            lineTo(s * .38f, s * .38f)
            cubicTo(s * .38f, s * .22f, s * .62f, s * .22f, s * .62f, s * .38f)
            lineTo(s * .62f, s * .48f)
        }
        drawPath(shackle, Color.White, style = Stroke(s * .08f))
        drawRoundRect(Color.White, Offset(s * .3f, s * .45f), Size(s * .4f, s * .28f), CornerRadius(s * .06f))
    }
}

@Composable
private fun KoalaPin(unit: Dp, modifier: Modifier = Modifier) {
    val bob by rememberInfiniteTransition(label = "koala").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "koalaBob",
    )
    Box(
        modifier = modifier
            .graphicsLayer { translationY = -6 * bob * unit.toPx() }
            .requiredSize(width = unit * 52, height = unit * 62)
            .drawBehind {
                val u = unit.toPx()
                val tip = Path().apply {
                    moveTo(17 * u, 49 * u)
                    lineTo(35 * u, 49 * u)
                    lineTo(26 * u, 62 * u)
                    close()
                }
                drawPath(tip, Color.White)
            },
    ) {
        Image(
            painter = painterResource(R.drawable.koala_avatar),
            contentDescription = null,
            modifier = Modifier
                .size(unit * 52)
                .clip(CircleShape)
                .background(AvatarBackground)
                .border(unit * 4, Color.White, CircleShape),
        )
    }
}
