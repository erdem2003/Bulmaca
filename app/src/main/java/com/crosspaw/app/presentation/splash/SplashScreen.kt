package com.crosspaw.app.presentation.splash

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.crosspaw.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Measures and colors of the approved scene. Lengths are in design units: 1080 × 2400. */
object SplashConfig {
    const val DESIGN_WIDTH = 1080f
    const val DESIGN_HEIGHT = 2400f

    /** The part of the design height that must stay visible on short and wide screens. */
    const val SAFE_HEIGHT = 2160f

    const val TILE = 146f
    const val TILE_STEP = 157f
    const val TILE_CORNER = 30f
    const val TILE_EDGE = 9f
    const val BOARD_LEFT = -8f
    const val BOARD_TOP = 40f

    const val WIPE_COLUMN = 1080f / 7f
    const val WIPE_ROW = 150f

    /** Longest step of the scene's clock. After a slow frame the scene waits instead of jumping. */
    const val MAX_FRAME_MS = 34L
    const val STILL_HOLD_MS = 1_200L

    /** Time from starting the music until it is heard; the picture waits for it. */
    const val SOUND_LATENCY_MS = 40L

    val Background = Color(0xFF0B4FD6)
    val Letter = Color(0xFF0A2F9E)
    val White = TileColors(Color.White, Color(0xFFB9D8FB))
    val Blue = TileColors(Color(0xFF0A6CF5), Color(0xFF0650C4))
    val Gold = TileColors(Color(0xFFFFD21F), Color(0xFFF0A000))
    val Shade = arrayOf(0f to Color(0x000746C8), 0.42f to Color(0xE80746C8), 1f to Color(0xFF04329C))
    val Ray = Color(0xFF7FD6FF)
    const val RAY_ALPHA = 0.55f
    val BarTrack = Color(0xFF04257A)
    val BarFill = arrayOf(0f to Color(0xFFFFE95C), 0.5f to Color(0xFFFFC414), 1f to Color(0xFFF79B00))
    val Confetti = listOf(Color(0xFFFFD21F), Color.White, Color(0xFF6FD0FF))
    val Wipe = listOf(Color(0xFF0A6CF5), Color(0xFF1F86FF), Color(0xFF0B57E0), Color.White)
}

data class TileColors(val face: Color, val edge: Color)

/** `#` is a blue tile, `_` an empty white one. The letters are listed in [BoardLetters]. */
private val BoardRows = listOf(
    "_#___#_", "#__#___", "_______", "#_#__#_", "_______", "#______", "___#__#", "#____#_",
    "_#_#___", "__#___#", "#__#_#_", "_#___#_", "__#_#__", "#____#_", "_#_#__#", "___#___",
)

private class BoardLetter(val row: Int, val column: Int, val char: Char, delayMs: Int, val colors: TileColors) {
    val beat = SplashTimeline.letter(delayMs)
}

/** CROSS and PAW in gold, then CAR and STAR, which cross them. */
private val BoardLetters = listOf(
    BoardLetter(2, 1, 'C', 0, SplashConfig.Gold),
    BoardLetter(2, 2, 'R', 90, SplashConfig.Gold),
    BoardLetter(2, 3, 'O', 180, SplashConfig.Gold),
    BoardLetter(2, 4, 'S', 270, SplashConfig.Gold),
    BoardLetter(2, 5, 'S', 360, SplashConfig.Gold),
    BoardLetter(3, 1, 'A', 450, SplashConfig.White),
    BoardLetter(4, 1, 'R', 560, SplashConfig.White),
    BoardLetter(3, 4, 'T', 550, SplashConfig.White),
    BoardLetter(4, 3, 'P', 620, SplashConfig.Gold),
    BoardLetter(4, 4, 'A', 700, SplashConfig.Gold),
    BoardLetter(4, 5, 'W', 780, SplashConfig.Gold),
    BoardLetter(5, 4, 'R', 650, SplashConfig.White),
)

/** Order of the letters in `splash_letters`, one square cell each. */
private const val LETTER_SHEET = "CROSPAWT"

private class Sticker(val left: Float, val top: Float, val width: Float, val rotation: Float, startMs: Float) {
    val beat = Beat(startMs, 500f)
}

private val Stars = listOf(
    Sticker(60f, 900f, 110f, -12f, 1_750f),
    Sticker(890f, 850f, 130f, 8f, 1_850f),
    Sticker(60f, 1_190f, 84f, -10f, 2_000f),
    Sticker(960f, 1_130f, 70f, 0f, 2_100f),
)

/** Side of the square the app icon is drawn in; the layers below keep their places in it. */
private const val ICON_SIZE = 1_024f
private const val ICON_TOP = 985f
private const val ICON_SCALE = SplashConfig.DESIGN_WIDTH / ICON_SIZE

/** A cut-out layer of the icon. It grows or turns around [pivot]. */
private class Layer(@param:DrawableRes val picture: Int, val left: Float, val top: Float, val pivot: Offset)

private val Landmarks = listOf(
    Layer(R.drawable.splash_torii, 62f, 317f, Offset(256f, 471f)),
    Layer(R.drawable.splash_big_ben, 159f, 196f, Offset(317f, 389f)),
    Layer(R.drawable.splash_eiffel, 317f, 99f, Offset(440f, 338f)),
    Layer(R.drawable.splash_liberty, 489f, 102f, Offset(553f, 338f)),
    Layer(R.drawable.splash_taj_mahal, 557f, 220f, Offset(635f, 389f)),
)
private val Globe = Layer(R.drawable.splash_globe, 179f, 304f, Offset(471f, 594f))
private val GlobeTiles = listOf(
    Layer(R.drawable.splash_tile_arrow, 207f, 412f, Offset(312f, 553f)),
    Layer(R.drawable.splash_tile_g, 382f, 420f, Offset(502f, 573f)),
    Layer(R.drawable.splash_tile_o, 575f, 455f, Offset(671f, 604f)),
    Layer(R.drawable.splash_tile_empty, 358f, 671f, Offset(466f, 768f)),
)

/** The plane circles this point and draws its golden route behind it. */
private val OrbitCenter = Offset(481f, 600f)
private val Route = Layer(R.drawable.splash_route, 171f, 502f, OrbitCenter)
private val Plane = Layer(R.drawable.splash_plane, 754f, 370f, OrbitCenter)
private const val ORBIT_DEGREES = 185f

/** Clockwise from twelve o'clock: where the route begins and where the plane stops. */
private const val ROUTE_FROM = 285f
private const val ROUTE_TO = 60f

private val BarBounds = Rect(Offset(190f, 2_150f), Size(700f, 66f))
private val RayCenter = Offset(540f, 1_500f)
private const val RAY_COUNT = 20
private const val RAY_RADIUS = 1_200f
private const val CONFETTI_COUNT = 14

private class SplashArt(val layers: Map<Layer, ImageBitmap>, val star: ImageBitmap, val letters: ImageBitmap)

/**
 * The opening scene, drawn over home. It starts once [homeReady], so nothing interrupts it.
 * [onCovered] runs when the transition tiles hide the whole screen and home can be shown;
 * [onFinished] runs when the last one is gone. The last note of [sound] rings on over home, so
 * the caller owns it (see [rememberSplashSound]).
 */
@Composable
fun SplashScreen(
    sound: SplashSound,
    homeReady: Boolean,
    onCovered: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnCovered by rememberUpdatedState(onCovered)
    val currentHomeReady by rememberUpdatedState(homeReady)
    val currentOnFinished by rememberUpdatedState(onFinished)
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        snapshotFlow { currentHomeReady }.first { it }
        if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) {
            clock.floatValue = SplashTimeline.STILL_MS
            delay(SplashConfig.STILL_HOLD_MS)
            currentOnCovered()
        } else {
            if (sound.start()) delay(SplashConfig.SOUND_LATENCY_MS)
            var last = withFrameMillis { it }
            var covered = false
            while (clock.floatValue < SplashTimeline.END_MS) {
                val now = withFrameMillis { it }
                val next = clock.floatValue + (now - last).coerceAtMost(SplashConfig.MAX_FRAME_MS)
                last = now
                if (covered || next < SplashTimeline.COVERED_MS) {
                    clock.floatValue = next
                } else {
                    clock.floatValue = SplashTimeline.COVERED_MS
                    covered = true
                    sound.open()
                    currentOnCovered()
                }
            }
        }
        currentOnFinished()
    }

    val art = SplashArt(
        layers = (Landmarks + Globe + GlobeTiles + Route + Plane).associateWith { ImageBitmap.imageResource(it.picture) },
        star = ImageBitmap.imageResource(R.drawable.splash_star),
        letters = ImageBitmap.imageResource(R.drawable.splash_letters),
    )
    val rays = remember { rayPath() }
    val description = stringResource(R.string.splash_loading_description)
    Canvas(
        modifier
            .fillMaxSize()
            // Home is already underneath during the transition; it must not receive touches yet.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
    ) {
        val time = clock.floatValue
        val k = min(size.width / SplashConfig.DESIGN_WIDTH, size.height / SplashConfig.SAFE_HEIGHT)
        val left = (size.width / k - SplashConfig.DESIGN_WIDTH) / 2
        val top = (size.height / k - SplashConfig.DESIGN_HEIGHT) / 2
        // Everything below is in design units; `screen` is the visible area in those units.
        val screen = Rect(Offset(-left, -top), Size(size.width / k, size.height / k))
        withTransform({
            scale(k, k, Offset.Zero)
            translate(left, top)
        }) {
            if (time < SplashTimeline.COVERED_MS) scene(time, screen, art, rays)
            wipe(time, screen)
        }
    }
}

private fun DrawScope.scene(time: Float, screen: Rect, art: SplashArt, rays: Path) {
    drawRect(SplashConfig.Background, screen.topLeft, screen.size)
    board(time, screen)
    BoardLetters.forEach { letter(time, it, art.letters) }

    val shadeTop = 900f
    drawRect(
        brush = Brush.verticalGradient(*SplashConfig.Shade, startY = shadeTop, endY = max(SplashConfig.DESIGN_HEIGHT, screen.bottom)),
        topLeft = Offset(screen.left, shadeTop),
        size = Size(screen.width, max(screen.bottom - shadeTop, 0f)),
        alpha = SplashTimeline.EaseOut.transform(SplashTimeline.Shade.progress(time)),
    )
    rotate(SplashTimeline.raysRotation(time), RayCenter) {
        drawPath(
            path = rays,
            brush = Brush.radialGradient(
                0.25f to SplashConfig.Ray,
                0.72f to SplashConfig.Ray.copy(alpha = 0f),
                center = RayCenter,
                radius = RAY_RADIUS,
            ),
            alpha = SplashConfig.RAY_ALPHA * SplashTimeline.EaseOut.transform(SplashTimeline.Rays.progress(time)),
        )
    }
    confetti(time)
    translate(0f, ICON_TOP) { scale(ICON_SCALE, Offset.Zero) { world(time, art.layers) } }
    Stars.forEach { sticker(time, it, art.star) }
    loadingBar(time)
}

private fun DrawScope.board(time: Float, screen: Rect) {
    val columns = tilesIn(screen.left - SplashConfig.BOARD_LEFT, screen.right - SplashConfig.BOARD_LEFT)
    val rows = tilesIn(screen.top - SplashConfig.BOARD_TOP, screen.bottom - SplashConfig.BOARD_TOP)
    for (row in rows) for (column in columns) {
        val beat = SplashTimeline.boardTile(row, column)
        if (time <= beat.startMs) continue
        val p = SplashTimeline.Overshoot.transform(beat.progress(time))
        val grow = SplashTimeline.mix(0.3f, 1f, p)
        val tilt = cos(Math.toRadians(80.0 * (1 - p))).toFloat()
        val center = tileCenter(row, column)
        withTransform({
            translate(center.x, center.y - 90f * (1 - p))
            scale(grow, grow * tilt, Offset.Zero)
        }) {
            tile(if (isBlue(row, column)) SplashConfig.Blue else SplashConfig.White, p.coerceIn(0f, 1f))
        }
    }
}

private fun tilesIn(from: Float, to: Float): IntRange =
    floor(from / SplashConfig.TILE_STEP).toInt()..floor(to / SplashConfig.TILE_STEP).toInt()

/** The designed pattern, repeated where the screen shows more tiles than the design. */
private fun isBlue(row: Int, column: Int): Boolean {
    val line = BoardRows[row.mod(BoardRows.size)]
    return line[column.mod(line.length)] == '#'
}

private fun tileCenter(row: Int, column: Int) = Offset(
    SplashConfig.BOARD_LEFT + column * SplashConfig.TILE_STEP + SplashConfig.TILE / 2,
    SplashConfig.BOARD_TOP + row * SplashConfig.TILE_STEP + SplashConfig.TILE / 2,
)

/** One tile centered on the origin. */
private fun DrawScope.tile(colors: TileColors, alpha: Float = 1f) {
    val corner = CornerRadius(SplashConfig.TILE_CORNER)
    val half = SplashConfig.TILE / 2
    drawRoundRect(colors.edge, Offset(-half, -half), Size(SplashConfig.TILE, SplashConfig.TILE), corner, alpha = alpha)
    drawRoundRect(colors.face, Offset(-half, -half), Size(SplashConfig.TILE, SplashConfig.TILE - SplashConfig.TILE_EDGE), corner, alpha = alpha)
}

private class TurnPose(val width: Float, val height: Float)

/** A tile that turns over sideways and settles; null while its edge or back faces the viewer. */
private fun turnPose(beat: Beat, time: Float): TurnPose? {
    if (time <= beat.startMs) return null
    val progress = beat.progress(time)
    val turnShare = 0.6f
    if (progress >= turnShare) {
        val size = SplashTimeline.mix(1.16f, 1f, SplashTimeline.Turn.transform((progress - turnShare) / (1 - turnShare)))
        return TurnPose(size, size)
    }
    val p = SplashTimeline.Turn.transform(progress / turnShare)
    val size = SplashTimeline.mix(1.1f, 1.16f, p)
    val turn = cos(Math.toRadians(92.0 * (1 - p))).toFloat()
    return if (turn > 0f) TurnPose(size * turn, size) else null
}

private fun DrawScope.letter(time: Float, letter: BoardLetter, sheet: ImageBitmap) {
    val pose = turnPose(letter.beat, time) ?: return
    val center = tileCenter(letter.row, letter.column)
    val cell = sheet.height
    val half = (SplashConfig.TILE / 2).roundToInt()
    withTransform({
        translate(center.x, center.y)
        scale(pose.width, pose.height, Offset.Zero)
    }) {
        tile(letter.colors)
        drawImage(
            image = sheet,
            srcOffset = IntOffset(LETTER_SHEET.indexOf(letter.char) * cell, 0),
            srcSize = IntSize(cell, cell),
            dstOffset = IntOffset(-half, -half),
            dstSize = IntSize(half * 2, half * 2),
            colorFilter = ColorFilter.tint(SplashConfig.Letter),
        )
    }
}

private fun rayPath() = Path().apply {
    val step = 2 * PI / RAY_COUNT
    repeat(RAY_COUNT) { i ->
        val from = i * step
        val to = from + step / 2
        moveTo(RayCenter.x, RayCenter.y)
        lineTo(RayCenter.x + RAY_RADIUS * cos(from).toFloat(), RayCenter.y + RAY_RADIUS * sin(from).toFloat())
        lineTo(RayCenter.x + RAY_RADIUS * cos(to).toFloat(), RayCenter.y + RAY_RADIUS * sin(to).toFloat())
        close()
    }
}

private fun DrawScope.confetti(time: Float) {
    val progress = SplashTimeline.Confetti.progress(time)
    if (progress <= 0f || progress >= 1f) return
    val p = SplashTimeline.Burst.transform(progress)
    val fade = ((1 - progress) / 0.4f).coerceIn(0f, 1f)
    repeat(CONFETTI_COUNT) { i ->
        val angle = i * 2 * PI / CONFETTI_COUNT
        val center = Offset(540f + 620f * cos(angle).toFloat() * p, 1_465f + (520f * sin(angle).toFloat() - 60f) * p)
        val radius = 15f * (if (p < 0.2f) p / 0.2f else SplashTimeline.mix(1f, 0.4f, (p - 0.2f) / 0.8f))
        drawCircle(SplashConfig.Confetti[i % SplashConfig.Confetti.size], radius, center, alpha = fade)
    }
}

/** Puts the app icon together, layer by layer, in the icon's own coordinates. */
private fun DrawScope.world(time: Float, art: Map<Layer, ImageBitmap>) {
    Landmarks.forEachIndexed { i, landmark ->
        val beat = SplashTimeline.landmark(i)
        if (time > beat.startMs) {
            val grow = max(SplashTimeline.Pop.transform(beat.progress(time)), 0f)
            scale(grow, landmark.pivot) { layer(landmark, art) }
        }
    }
    if (time > SplashTimeline.Globe.startMs) {
        val pose = SplashTimeline.jumpPose(SplashTimeline.Globe.progress(time))
        withTransform({
            translate(0f, pose.offsetY / ICON_SCALE)
            scale(pose.scaleX, pose.scaleY, Globe.pivot)
        }) { layer(Globe, art) }
    }
    GlobeTiles.forEachIndexed { i, tile ->
        val pose = turnPose(SplashTimeline.globeTile(i), time)
        if (pose != null) scale(pose.width, pose.height, tile.pivot) { layer(tile, art) }
    }
    flight(time, art)
}

private fun DrawScope.flight(time: Float, art: Map<Layer, ImageBitmap>) {
    if (time <= SplashTimeline.Flight.startMs) return
    val progress = SplashTimeline.Flight.progress(time)
    val p = SplashTimeline.Fly.transform(progress)
    val behind = SplashTimeline.mix(ROUTE_FROM, ROUTE_TO, p)
    val flown = Path().apply {
        moveTo(OrbitCenter.x, OrbitCenter.y)
        arcTo(Rect(OrbitCenter, ICON_SIZE), behind - 90f, 360f - behind, forceMoveTo = false)
        close()
    }
    clipPath(flown) { layer(Route, art, alpha = (progress / 0.05f).coerceAtMost(1f)) }
    withTransform({
        rotate(ORBIT_DEGREES * (1 - p), OrbitCenter)
        val size = SplashTimeline.mix(0.7f, 1f, p)
        scale(size, size, OrbitCenter)
    }) { layer(Plane, art, alpha = (progress / 0.08f).coerceAtMost(1f)) }
}

private fun DrawScope.layer(layer: Layer, art: Map<Layer, ImageBitmap>, alpha: Float = 1f) {
    drawImage(art.getValue(layer), Offset(layer.left, layer.top), alpha = alpha)
}

private fun DrawScope.sticker(time: Float, sticker: Sticker, image: ImageBitmap) {
    if (time <= sticker.beat.startMs) return
    val p = SplashTimeline.Pop.transform(sticker.beat.progress(time))
    val bounds = Rect(Offset(sticker.left, sticker.top), Size(sticker.width, sticker.width * image.height / image.width))
    rotate(sticker.rotation - 90f * (1 - p), bounds.center) {
        scale(max(p, 0f), bounds.center) { image(image, bounds) }
    }
}

private fun DrawScope.image(image: ImageBitmap, bounds: Rect) {
    drawImage(
        image = image,
        dstOffset = IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()),
        dstSize = IntSize(bounds.width.roundToInt(), bounds.height.roundToInt()),
    )
}

private fun DrawScope.loadingBar(time: Float) {
    val alpha = SplashTimeline.BarAppear.progress(time)
    if (alpha <= 0f) return
    val rim = 9f
    pill(BarBounds, Brush.verticalGradient(listOf(Color.White, Color.White)), alpha)
    val track = BarBounds.deflate(rim)
    pill(track, Brush.verticalGradient(listOf(SplashConfig.BarTrack, SplashConfig.BarTrack)), alpha)
    val inner = track.deflate(7f)
    val p = SplashTimeline.Fill.transform(SplashTimeline.BarFill.progress(time))
    val fill = Rect(inner.topLeft, Size(SplashTimeline.mix(inner.height, inner.width, p), inner.height))
    pill(fill, Brush.verticalGradient(*SplashConfig.BarFill, startY = fill.top, endY = fill.bottom), alpha)
}

private fun DrawScope.pill(rect: Rect, brush: Brush, alpha: Float) {
    drawRoundRect(brush, rect.topLeft, rect.size, CornerRadius(rect.height / 2), alpha = alpha)
}

/** Closing transition: tiles grow until they cover the screen, then shrink away. */
private fun DrawScope.wipe(time: Float, screen: Rect) {
    if (time < SplashTimeline.wipeTile(0f).startMs) return
    val grid = WipeGrid(
        columns = ceil(screen.width / SplashConfig.WIPE_COLUMN - 0.01f).toInt(),
        rows = ceil(screen.height / SplashConfig.WIPE_ROW - 0.01f).toInt(),
    )
    val tile = Size(SplashConfig.WIPE_COLUMN + 2, SplashConfig.WIPE_ROW + 2)
    for (row in 0 until grid.rows) for (column in 0 until grid.columns) {
        val pose = SplashTimeline.wipePose(grid.beat(row, column).progress(time))
        if (pose.scale <= 0f) continue
        translate(
            screen.left + (column + 0.5f) * SplashConfig.WIPE_COLUMN,
            screen.top + (row + 0.5f) * SplashConfig.WIPE_ROW,
        ) {
            rotate(pose.rotation, Offset.Zero) {
                scale(pose.scale, Offset.Zero) {
                    drawRoundRect(
                        color = SplashConfig.Wipe[(row * 3 + column * 5) % SplashConfig.Wipe.size],
                        topLeft = Offset(-tile.width / 2, -tile.height / 2),
                        size = tile,
                        cornerRadius = CornerRadius(tile.width / 2 * pose.roundness, tile.height / 2 * pose.roundness),
                    )
                }
            }
        }
    }
}
