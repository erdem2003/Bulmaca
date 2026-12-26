package com.crosspaw.app.presentation.splash

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import kotlin.math.hypot
import kotlin.math.max

/** Start and length of one movement, in milliseconds since the scene began. */
data class Beat(val startMs: Float, val durationMs: Float) {
    val endMs: Float get() = startMs + durationMs

    /** Share of the beat that has passed at [timeMs], from 0 to 1. */
    fun progress(timeMs: Float): Float = ((timeMs - startMs) / durationMs).coerceIn(0f, 1f)
}

/** Position and pose of the globe relative to its resting place, in design units. */
data class JumpPose(val offsetY: Float, val scaleX: Float, val scaleY: Float)

/** Pose of one tile of the closing transition. [roundness] is 1 for a circle, 0 for a square. */
data class WipePose(val scale: Float, val rotation: Float, val roundness: Float)

/**
 * When everything in the opening scene happens (approved design: "Kurulan dünya").
 * The board builds itself, letters turn over, the globe jumps in and is put together into the
 * app icon, the bar fills, then tiles cover the screen and shrink away to uncover home.
 */
object SplashTimeline {
    val Overshoot: Easing = CubicBezierEasing(0.3f, 1.5f, 0.5f, 1f)
    val Pop: Easing = CubicBezierEasing(0.3f, 1.7f, 0.5f, 1f)
    val Turn: Easing = CubicBezierEasing(0.3f, 1.4f, 0.5f, 1f)
    val Burst: Easing = CubicBezierEasing(0.1f, 0.7f, 0.3f, 1f)
    val Fill: Easing = CubicBezierEasing(0.5f, 0.1f, 0.4f, 1f)
    val EaseOut: Easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)
    val Fly: Easing = CubicBezierEasing(0.4f, 0.1f, 0.3f, 1f)
    private val Ease: Easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
    private val Jump: Easing = CubicBezierEasing(0.25f, 0.9f, 0.35f, 1f)

    private const val BUILD_START_MS = 50f
    private const val BUILD_STEP_MS = 32f
    private const val BUILD_MS = 500f
    private const val LETTERS_START_MS = 750f
    private const val LETTER_MS = 460f

    val Shade = Beat(1_150f, 500f)
    val Rays = Beat(1_250f, 600f)
    val Globe = Beat(1_200f, 850f)
    val Flight = Beat(2_300f, 950f)
    val Confetti = Beat(1_400f, 800f)
    val BarAppear = Beat(1_500f, 300f)
    val BarFill = Beat(1_700f, 1_600f)

    private const val WIPE_START_MS = 3_400f
    private const val WIPE_SPREAD_MS = 450f
    private const val WIPE_TILE_MS = 1_300f
    private const val WIPE_CLOSED = 0.30f
    private const val WIPE_OPENING = 0.69f
    private const val WIPE_FULL_SCALE = 1.02f
    private const val WIPE_ROTATION = 45f

    /** The transition tiles hide the whole screen at this moment; home can appear underneath. */
    const val COVERED_MS = 4_270f

    /** The last transition tile is gone. */
    const val END_MS = WIPE_START_MS + WIPE_SPREAD_MS + WIPE_TILE_MS

    /** A moment that shows the finished picture, used when the device has animations turned off. */
    const val STILL_MS = 3_300f

    fun boardTile(row: Int, column: Int): Beat =
        Beat(BUILD_START_MS + max(row + column, 0) * BUILD_STEP_MS, BUILD_MS)

    fun letter(delayMs: Int): Beat = Beat(LETTERS_START_MS + delayMs, LETTER_MS)

    /** The arrow, G, O and empty tiles turn onto the globe one after another. */
    fun globeTile(index: Int): Beat = Beat(1_500f + index * 110f, LETTER_MS)

    /** The landmarks pop out of the globe one after another. */
    fun landmark(index: Int): Beat = Beat(1_950f + index * 100f, 500f)

    /** [distance] runs from 0 at the globe to 1 at the farthest tile. */
    fun wipeTile(distance: Float): Beat =
        Beat(WIPE_START_MS + distance.coerceIn(0f, 1f) * WIPE_SPREAD_MS, WIPE_TILE_MS)

    fun wipePose(progress: Float): WipePose = when {
        progress < WIPE_CLOSED -> {
            val p = Ease.transform(progress / WIPE_CLOSED)
            WipePose(WIPE_FULL_SCALE * p, -WIPE_ROTATION * (1 - p), 1 - p)
        }
        progress <= WIPE_OPENING -> WipePose(WIPE_FULL_SCALE, 0f, 0f)
        else -> {
            val p = Ease.transform((progress - WIPE_OPENING) / (1 - WIPE_OPENING))
            WipePose(WIPE_FULL_SCALE * (1 - p), WIPE_ROTATION * p, p)
        }
    }

    private val jumpKeys = listOf(
        0f to JumpPose(1_500f, 0.8f, 1.1f),
        0.55f to JumpPose(-70f, 0.97f, 1.05f),
        0.74f to JumpPose(16f, 1.03f, 0.96f),
        0.88f to JumpPose(-8f, 1f, 1f),
        1f to JumpPose(0f, 1f, 1f),
    )

    fun jumpPose(progress: Float): JumpPose {
        val next = jumpKeys.indexOfFirst { it.first >= progress }.coerceAtLeast(1)
        val (fromAt, from) = jumpKeys[next - 1]
        val (toAt, to) = jumpKeys[next]
        val p = Jump.transform((progress - fromAt) / (toAt - fromAt))
        return JumpPose(
            offsetY = mix(from.offsetY, to.offsetY, p),
            scaleX = mix(from.scaleX, to.scaleX, p),
            scaleY = mix(from.scaleY, to.scaleY, p),
        )
    }

    /** Slow turn of the light rays, in degrees. */
    fun raysRotation(timeMs: Float): Float = LinearEasing.transform((timeMs / 14_000f).coerceIn(0f, 1f)) * 60f

    fun mix(from: Float, to: Float, p: Float): Float = from + (to - from) * p
}

/** Grid of transition tiles that covers a screen of any shape; the wave starts at the globe. */
class WipeGrid(val columns: Int, val rows: Int) {
    private val centerColumn = (columns - 1) / 2f
    private val centerRow = rows * 0.6f
    private val farthest = listOf(0, columns - 1).flatMap { c -> listOf(0, rows - 1).map { r -> reach(r, c) } }.max()

    private fun reach(row: Int, column: Int) = hypot((column - centerColumn) * 1.15f, row - centerRow)

    fun beat(row: Int, column: Int): Beat = SplashTimeline.wipeTile(reach(row, column) / farthest)
}
