package com.voyaword.app.presentation.game.components

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Width of the blurred background picture; it is stretched over the whole screen. */
private const val BLUR_WIDTH = 108
private const val BLUR_RADIUS = 3
private const val BLUR_PASSES = 3
private const val SOURCE_SAMPLE = 4

/** Part of the city picture's height where it starts to melt into the background. */
private const val FADE_START = 0.72f
private val TopShade = Color(0xB3062078)

/**
 * The blurred city behind the puzzle, made once per city and screen size. A small picture blurred
 * ahead of time looks the same on every phone and costs nothing while playing.
 */
@Composable
fun rememberCityBlur(@DrawableRes picture: Int, screen: IntSize, pictureShare: Float): ImageBitmap? {
    val resources = LocalResources.current
    val blur by produceState<ImageBitmap?>(null, picture, screen, pictureShare) {
        value = if (screen.width == 0 || screen.height == 0) {
            null
        } else {
            withContext(Dispatchers.Default) { cityBlur(resources, picture, screen, pictureShare) }
        }
    }
    return blur
}

/** The city, sharp at the top of the screen and blurred into the app's blue below. */
@Composable
fun CityBackdrop(@DrawableRes picture: Int, blur: ImageBitmap?, pictureHeight: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().drawBehind {
            drawRect(GameColors.Background)
            if (blur != null) {
                drawImage(blur, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.High)
            }
        },
    ) {
        Image(
            painter = painterResource(picture),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(pictureHeight)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(Brush.verticalGradient(listOf(TopShade, Color.Transparent), endY = size.height * 0.4f))
                    drawRect(
                        Brush.verticalGradient(FADE_START to Color.Black, 1f to Color.Transparent),
                        blendMode = BlendMode.DstIn,
                    )
                },
        )
    }
}

/** A frosted glass panel: shows [blur] exactly where the panel lies on the [screen], lightened. */
@Composable
fun Modifier.frostedGlass(blur: ImageBitmap?, screen: IntSize, corner: Dp, edge: Dp): Modifier {
    var origin by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { origin = it.positionInRoot() }
        .drawBehind {
            val radius = CornerRadius(corner.toPx())
            val shape = Path().apply { addRoundRect(RoundRect(ComposeRect(Offset.Zero, size), radius)) }
            clipPath(shape) {
                if (blur != null) {
                    drawImage(
                        blur,
                        dstOffset = IntOffset(-origin.x.roundToInt(), -origin.y.roundToInt()),
                        dstSize = screen,
                        filterQuality = FilterQuality.High,
                    )
                }
                drawRect(GameColors.Panel)
            }
            drawRoundRect(GameColors.PanelEdge, cornerRadius = radius, style = Stroke(edge.toPx()))
        }
}

private fun cityBlur(resources: Resources, picture: Int, screen: IntSize, pictureShare: Float): ImageBitmap? {
    val source = BitmapFactory.decodeResource(
        resources, picture, BitmapFactory.Options().apply { inSampleSize = SOURCE_SAMPLE; inScaled = false },
    ) ?: return null
    val w = BLUR_WIDTH
    val h = (w.toFloat() * screen.height / screen.width).roundToInt().coerceAtLeast(1)
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val blue = android.graphics.Color.rgb(11, 79, 214)
    canvas.drawColor(blue)
    val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
    val sharpHeight = h * pictureShare

    // Below the picture: its mirror image, sinking into the blue.
    val mirror = RectF(0f, sharpHeight * 0.75f, w.toFloat(), h.toFloat())
    canvas.save()
    canvas.scale(1f, -1f, 0f, mirror.centerY())
    canvas.drawBitmap(source, coverCrop(source, mirror), mirror, smooth)
    canvas.restore()
    fun blue(alpha: Int) = android.graphics.Color.argb(alpha, 11, 79, 214)
    canvas.drawRect(
        0f, 0f, w.toFloat(), h.toFloat(),
        Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(blue(0), blue(128), blue(219), blue(255)), floatArrayOf(0.24f, 0.40f, 0.68f, 0.92f), Shader.TileMode.CLAMP,
            )
        },
    )

    // The picture itself with the same fade as the sharp one.
    val top = RectF(0f, 0f, w.toFloat(), sharpHeight)
    canvas.saveLayer(top, null)
    canvas.drawBitmap(source, coverCrop(source, top), top, smooth)
    canvas.drawRect(
        top,
        Paint().apply {
            shader = LinearGradient(
                0f, sharpHeight * FADE_START, 0f, sharpHeight,
                android.graphics.Color.BLACK, android.graphics.Color.TRANSPARENT, Shader.TileMode.CLAMP,
            )
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        },
    )
    canvas.restore()
    source.recycle()

    val pixels = IntArray(w * h)
    out.getPixels(pixels, 0, w, 0, 0, w, h)
    repeat(BLUR_PASSES) {
        blurLines(pixels, lines = h, length = w, lineStep = w, step = 1)
        blurLines(pixels, lines = w, length = h, lineStep = 1, step = w)
    }
    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out.asImageBitmap()
}

/** The centered part of [source] that fills [target] without stretching. */
private fun coverCrop(source: Bitmap, target: RectF): Rect {
    val scale = maxOf(target.width() / source.width, target.height() / source.height)
    val w = (target.width() / scale).roundToInt()
    val h = (target.height() / scale).roundToInt()
    val x = (source.width - w) / 2
    val y = (source.height - h) / 2
    return Rect(x, y, x + w, y + h)
}

/** One box blur pass along rows or columns of opaque pixels. */
private fun blurLines(pixels: IntArray, lines: Int, length: Int, lineStep: Int, step: Int) {
    val line = IntArray(length)
    val count = BLUR_RADIUS * 2 + 1
    for (l in 0 until lines) {
        for (i in 0 until length) line[i] = pixels[l * lineStep + i * step]
        for (i in 0 until length) {
            var r = 0
            var g = 0
            var b = 0
            for (d in -BLUR_RADIUS..BLUR_RADIUS) {
                val c = line[(i + d).coerceIn(0, length - 1)]
                r += c shr 16 and 0xFF
                g += c shr 8 and 0xFF
                b += c and 0xFF
            }
            pixels[l * lineStep + i * step] = (0xFF shl 24) or (r / count shl 16) or (g / count shl 8) or (b / count)
        }
    }
}
