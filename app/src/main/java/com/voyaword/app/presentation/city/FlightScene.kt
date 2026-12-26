package com.voyaword.app.presentation.city

import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.voyaword.app.R
import com.voyaword.app.domain.model.MapProgress

/** Colors of the world map, shared by the flight, the map and the passport. */
internal object FlightColors {
    val SeaTop = Color(0xFF3AA6F8)
    val SeaBottom = Color(0xFF1B7FE8)
    val StampedCountry = Color(0xFFFFCB1C)
    val TargetCountry = Color(0xFFFF8A3D)
}

private val HeaderBlue = Color(0xFF0746C8)
private val Subtitle = Color(0xFFFFE37A)
private val PlaneRed = Color(0xFFE4432F)

/**
 * The flight to a new city: the finished city is stamped, the plane flies over the map and the
 * new city's card comes up. The flight always plays to its end: taps and the back button do
 * nothing before that, and it goes on where it was after the app was in the background.
 * It waits for [art], see [rememberFlightArt]. [onOpen] leaves the scene.
 */
@Composable
fun FlightScene(from: City, to: City, art: FlightArt?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val timeline = remember(from, to) { FlightTimeline(from.point, to.point) }
    var time by rememberSaveable(from, to) { mutableFloatStateOf(0f) }
    val landed by remember(timeline) { derivedStateOf { time >= timeline.totalMs } }
    BackHandler { if (landed) onOpen() }
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(FlightColors.SeaTop, FlightColors.SeaBottom))),
    ) {
        val u = remember(maxWidth, maxHeight) { DesignUnits.fit(maxWidth, maxHeight) }
        val left = (maxWidth - u(DesignUnits.WIDTH)) / 2
        val top = (maxHeight - u(DesignUnits.HEIGHT)) / 2
        val lift = navigationLift(maxHeight - top - u(2277), u)
        val ready = art != null
        LaunchedEffect(ready, timeline) {
            if (!ready) return@LaunchedEffect
            if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) time = timeline.totalMs
            // Stands still while the app is not in front.
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                var last = withFrameNanos { it }
                while (time < timeline.totalMs) {
                    withFrameNanos { now ->
                        time = timeline.advance(time, (now - last) / 1_000_000f)
                        last = now
                    }
                }
            }
        }

        art?.let { MapLayer(it, from, to, timeline, u, { time }) }
        Box(
            Modifier.fillMaxWidth().height(top.coerceAtLeast(u(0)) + u(470))
                .background(Brush.verticalGradient(0.35f to HeaderBlue, 1f to HeaderBlue.copy(alpha = 0f))),
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(u(4)),
            modifier = Modifier
                .offset(left + u(30), top + u(120))
                .width(u(1020))
                .graphicsLayer { translationY = (timeline.at(time).title - 1f) * u(560).toPx() }
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        ) {
            CityText(LocalResources.current.flightTitle(to), u(92), Color.White, align = TextAlign.Center)
            CityText(stringResource(R.string.flight_stop, to.stop + 1), u(54), Subtitle, align = TextAlign.Center)
        }
        CityStamp(
            stringResource(from.title), u(430),
            Modifier.offset(left + u(325), top + u(685)).graphicsLayer {
                val f = timeline.at(time)
                scaleX = f.stampScale
                scaleY = f.stampScale
                alpha = if (ready) f.stampAlpha else 0f
            },
        )
        ArrivalCard(
            to, u, onOpen,
            Modifier.offset(left + u(44), top + u(1330) - lift).graphicsLayer {
                translationY = (1f - timeline.at(time).card) * u(1150).toPx()
            },
        )
    }
}

@Composable
private fun ArrivalCard(city: City, u: DesignUnits, onOpen: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(u(80))
    Box(
        modifier
            .size(u(992), u(1000))
            .shadow(u(36), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
            .background(CityColors.WhiteLip, shape)
            .clip(shape),
    ) {
        Box(Modifier.fillMaxSize().padding(bottom = u(16)).background(Color.White, shape))
        Image(painterResource(city.picture), null, Modifier.fillMaxWidth().height(u(560)), contentScale = ContentScale.Crop)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.offset(y = u(575)).padding(horizontal = u(54)).fillMaxWidth().height(u(140)),
        ) {
            CityText(stringResource(city.title), u(84), CityColors.Ink, Modifier.weight(1f))
            CityText(stringResource(R.string.flight_levels, MapProgress.LEVELS_PER_WORLD), u(46), CityColors.Muted)
        }
        CityButton(
            stringResource(R.string.map_play), u, onOpen,
            Modifier.offset(u(66), u(735)).size(u(860), u(190)),
            stringResource(R.string.map_level_title, 1),
        )
    }
}

private class PinLabel(val text: TextLayoutResult, val city: City)

@Composable
private fun MapLayer(art: FlightArt, from: City, to: City, timeline: FlightTimeline, u: DesignUnits, time: () -> Float) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val resources = LocalResources.current
    val labels = remember(measurer, density, resources, to) {
        val style = with(density) { TextStyle(CityColors.Ink, u(38).toSp(), FontWeight.Black) }
        to.tour.cities.filter { it <= to }.map { PinLabel(measurer.measure(resources.getString(it.title), style), it) }
    }
    val shapes = remember { FlightShapes() }
    // Not smoothed at the edges, so that neighboring tiles leave no seam.
    val tilePaint = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
    val route = remember(timeline) {
        Path().apply {
            moveTo(timeline.from.x, timeline.from.y)
            quadraticTo(timeline.bend.x, timeline.bend.y, timeline.to.x, timeline.to.y)
        }
    }
    val travelled = remember { Path() }
    Canvas(Modifier.fillMaxSize()) {
        val f = timeline.at(time())
        val unit = u(1).toPx()
        val zoom = f.zoom * unit
        val origin = Offset(size.width / 2 - f.camera.x * zoom, (size.height - DesignUnits.HEIGHT * unit) / 2 + f.cameraY * unit - f.camera.y * zoom)
        val shift = timeline.to.x - to.point.x
        withTransform({
            translate(origin.x, origin.y)
            scale(zoom, zoom, Offset.Zero)
        }) {
            // The sea goes on beyond the upper and lower edge of the map in the same color.
            val sea = Size(size.width / zoom, size.height / zoom)
            val seaLeft = -origin.x / zoom
            drawRect(FlightColors.SeaTop, Offset(seaLeft, 1f - sea.height), sea)
            drawRect(FlightColors.SeaBottom, Offset(seaLeft, WorldMap.HEIGHT - 1f), sea)
            drawIntoCanvas { canvas ->
                art.tiles.forEach {
                    canvas.nativeCanvas.drawBitmap(it.bitmap, it.column * WorldMap.TILE_WIDTH, it.row * WorldMap.TILE_HEIGHT, tilePaint)
                }
            }
            val border = Stroke(3.4f, join = StrokeJoin.Round)
            art.stamped.forEach {
                drawPath(it, FlightColors.StampedCountry)
                drawPath(it, Color.White, style = border)
            }
            if (f.arrival > 0f) {
                translate(left = shift) {
                    drawPath(art.target, FlightColors.TargetCountry, alpha = f.arrival)
                    drawPath(art.target, Color.White, alpha = f.arrival, style = border)
                }
            }
            drawPath(
                route, Color.White,
                style = Stroke(9f / f.zoom, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f / f.zoom, 26f / f.zoom))),
            )
            if (f.travelled > 0f) {
                // The first part of a quadratic curve is itself a quadratic curve.
                travelled.rewind()
                travelled.moveTo(timeline.from.x, timeline.from.y)
                travelled.quadraticTo(
                    timeline.from.x + (timeline.bend.x - timeline.from.x) * f.travelled,
                    timeline.from.y + (timeline.bend.y - timeline.from.y) * f.travelled,
                    f.plane.x, f.plane.y,
                )
                drawPath(travelled, CityColors.Stamp, style = Stroke(12f / f.zoom, cap = StrokeCap.Round))
            }
        }
        fun screen(p: MapPoint) = Offset(origin.x + p.x * zoom, origin.y + p.y * zoom)
        // The new city last, so its pin lies on top.
        to.tour.cities.sortedBy { it == to }.forEach { city ->
            val point = if (city == to) timeline.to else city.point
            val scale = (if (city == to) f.pinScale else FlightTimeline.SMALL_PIN) * unit
            pin(
                screen(point), scale, unit,
                color = if (city <= from) CityColors.Stamp else if (city == to) CityColors.Gold else Color.White,
                reached = city <= to,
                picture = art.cities[city.stop],
                label = labels.firstOrNull { it.city == city }?.text,
                shapes = shapes,
            )
        }
        plane(screen(f.plane), f, unit, shapes)
    }
}

internal class FlightShapes {
    private fun path(data: String) = PathParser().parsePathString(data).toPath()

    val pin = path("M50 126C44 108 4 86 4 50A46 46 0 0 1 96 50C96 86 56 108 50 126Z")
    val plane = path("M21 16v-2l-8-5V3.5a1.5 1.5 0 0 0-3 0V9l-8 5v2l8-2.5V19l-2 1.5V22l3.5-1 3.5 1v-1.5L13 19v-5.5z")
    val wings = path("M21 16v-1l-8-4v2.5zM2 16v-1l8-4v2.5z")
}

/** A map pin whose tip is at [tip]; drawn in the 100 x 128 box of the pin shape. */
internal fun DrawScope.pin(
    tip: Offset, scale: Float, unit: Float, color: Color, reached: Boolean, picture: ImageBitmap, label: TextLayoutResult?, shapes: FlightShapes,
    labelBeside: Boolean = false,
) {
    if (tip.x < -200 * unit || tip.x > size.width + 200 * unit) return
    withTransform({
        translate(tip.x - 65 * scale, tip.y - 166 * scale)
        scale(1.3f * scale, 1.3f * scale, Offset.Zero)
    }) {
        drawPath(shapes.pin, color)
        if (reached) drawPath(shapes.pin, Color.White, style = Stroke(5f))
        drawCircle(if (reached) Color.White else Color(0xFFE3EDFB), 42f, Offset(50f, 50f))
        translate(10f, 10f) {
            scale(80f / picture.width, Offset.Zero) { drawImage(picture) }
        }
    }
    if (label != null) {
        val s = scale / unit
        val text = label.size
        val pad = 18 * unit
        val side = if (labelBeside) (text.width / 2f + pad) * s + 72 * scale else 0f
        translate(tip.x + side, tip.y + (if (labelBeside) -130 else 8) * scale) {
            scale(s, Offset.Zero) {
                drawRoundRect(
                    Color.White, Offset(-text.width / 2f - pad, 0f), Size(text.width + 2 * pad, text.height + 6 * unit), CornerRadius(18 * unit),
                )
                drawText(label, topLeft = Offset(-text.width / 2f, 3 * unit))
            }
        }
    }
}

private fun DrawScope.plane(at: Offset, f: FlightFrame, unit: Float, shapes: FlightShapes) {
    if (f.planeScale <= 0f) return
    val side = 170 * unit * f.planeScale
    fun shape(center: Offset, draw: DrawScope.() -> Unit) = withTransform({
        translate(center.x - side / 2, center.y - side / 2)
        rotate(f.heading, Offset(side / 2, side / 2))
        scale(side / 24, side / 24, Offset.Zero)
    }) { draw() }
    val center = Offset(at.x, at.y - 46 * f.height * unit)
    shape(Offset(center.x, center.y + (14 + 50 * f.height) * unit)) { drawPath(shapes.plane, CityColors.Shadow, alpha = 0.25f) }
    shape(center) {
        drawPath(shapes.plane, Color.White)
        drawPath(shapes.plane, CityColors.Ink, style = Stroke(0.8f, join = StrokeJoin.Round))
        drawPath(shapes.wings, PlaneRed)
    }
}
