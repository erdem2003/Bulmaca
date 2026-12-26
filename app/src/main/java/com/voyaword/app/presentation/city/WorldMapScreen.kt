package com.voyaword.app.presentation.city

import android.content.Context
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.voyaword.app.R
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.Tour
import com.voyaword.app.presentation.game.components.ChevronSide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** Design units per map unit when the map opens, and the limits of pinching. */
private const val START_ZOOM = 1.14f
private const val MAX_ZOOM = 2.6f

/** Height of the free map between the top bar and the card; the open city starts in its middle. */
private const val MAP_MIDDLE = 960

/** How far the map may be pushed up beyond its lower edge, in design units. */
private const val UNDER_CARD = 700

/** Below this zoom only the open city keeps its name. */
private const val NAMES_FROM = 0.6f

private val PassportPlate = Color(0xFFE4EEFC)
private val PassportLip = Color(0xFFBCD4F8)

/** Pictures of the whole map and of one tour's cities. */
internal class MapArt(val tiles: List<PlacedTile>, val stamped: List<Path>, val current: Path?, val cities: List<ImageBitmap>)

@Composable
internal fun rememberMapArt(tour: Tour, open: City, finished: Boolean): MapArt? {
    val context = LocalContext.current
    val art by produceState<MapArt?>(null, tour, open, finished) { value = loadMapArt(context, tour, open, finished) }
    return art
}

private suspend fun loadMapArt(context: Context, tour: Tour, open: City, finished: Boolean): MapArt = withContext(Dispatchers.IO) {
    coroutineScope {
        val tiles = WorldMap.tiles.flatMapIndexed { row, ids ->
            ids.mapIndexed { column, id -> async { PlacedTile(column, row, decode(context, id, hardware = true)) } }
        }
        val cities = tour.cities.map { async { roundPicture(context, it, gray = it > open) } }
        val outlines = context.resources.openRawResource(R.raw.city_countries).bufferedReader().useLines { it.toList() }
        // Countries are drawn for the first tour only so far, see City.
        fun outline(city: City) = outlines.getOrNull(city.ordinal)?.let { PathParser().parsePathString(it).toPath() }
        MapArt(
            tiles.awaitAll(),
            tour.cities.filter { it < open || finished && it == open }.mapNotNull(::outline),
            if (finished) null else outline(open),
            cities.awaitAll(),
        )
    }
}

/**
 * The world map of a tour (approved "Büyük harita" design): stamped countries in gold, the route so
 * far and the card of the open city. The map can be dragged and pinched.
 */
@Composable
fun WorldMapScreen(
    tour: Tour,
    tours: Map<Tour, MapProgress>,
    onTour: (Tour) -> Unit,
    onPlay: (level: Int) -> Unit,
    onPassport: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = tours.getValue(tour)
    val open = tour.cities[progress.openWorld]
    val art = rememberMapArt(tour, open, progress.isFinished)
    var choosing by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onBack)
    BoxWithConstraints(modifier.fillMaxSize().background(FlightColors.SeaTop)) {
        val u = remember(maxWidth, maxHeight) { DesignUnits.fit(maxWidth, maxHeight) }
        val left = (maxWidth - u(DesignUnits.WIDTH)) / 2
        val top = (maxHeight - u(DesignUnits.HEIGHT)) / 2
        val lift = navigationLift(maxHeight - top - u(2330), u)
        val wide = maxWidth / u(1)
        val high = maxHeight / u(1)
        // The whole width of the world fits on the screen.
        val minZoom = wide / WorldMap.WIDTH
        var zoom by rememberSaveable(tour) { mutableFloatStateOf(START_ZOOM) }
        var x by rememberSaveable(tour) { mutableFloatStateOf(open.point.x) }
        var y by rememberSaveable(tour) { mutableFloatStateOf(open.point.y + (high / 2 - MAP_MIDDLE) / START_ZOOM) }
        fun look(newX: Float, newY: Float, newZoom: Float) {
            zoom = newZoom.coerceIn(minZoom, MAX_ZOOM)
            val halfWidth = wide / 2 / zoom
            val halfHeight = high / 2 / zoom
            x = newX.coerceIn(minOf(halfWidth, WorldMap.WIDTH / 2), maxOf(WorldMap.WIDTH - halfWidth, WorldMap.WIDTH / 2))
            // The sea goes on above and below, so the south can be moved out from under the card.
            y = newY.coerceIn(minOf(halfHeight, WorldMap.HEIGHT / 2), maxOf(WorldMap.HEIGHT - halfHeight, WorldMap.HEIGHT / 2) + UNDER_CARD / zoom)
        }
        LaunchedEffect(tour, minZoom) { look(x, y, zoom) }
        val unit = with(LocalDensity.current) { u(1).toPx() }
        if (art != null) {
            MapCanvas(
                art, tour, open, progress.isFinished, u, { Triple(x, y, zoom) },
                Modifier.fillMaxSize().pointerInput(tour, unit) {
                    detectTransformGestures { centroid, pan, pinch, _ ->
                        val before = zoom
                        val after = (before * pinch).coerceIn(minZoom, MAX_ZOOM)
                        // The point between the fingers stays under them.
                        val cx = (centroid.x - size.width / 2f) / unit
                        val cy = (centroid.y - size.height / 2f) / unit
                        look(
                            x - pan.x / unit / after + cx / before - cx / after,
                            y - pan.y / unit / after + cy / before - cy / after,
                            after,
                        )
                    }
                },
            )
        }
        Box(Modifier.offset(left, top + u(120)).size(u(DesignUnits.WIDTH), u(128))) {
            WhitePlate(stringResource(R.string.map_back), u, Modifier.offset(u(56)).size(u(128)), onBack) { ChevronSide(u(64), pointsLeft = true) }
            WhitePlate(stringResource(R.string.city_tour, tour.name), u, Modifier.align(Alignment.Center).size(u(280), u(128)), { choosing = true }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(u(18))) {
                    CityText(tour.name, u(62), CityColors.Ink)
                    ChevronIcon(u(38))
                }
            }
            val stamps = tours.stampCount
            WhitePlate(stringResource(R.string.map_stamps, stamps, City.entries.size), u, Modifier.align(Alignment.TopEnd).padding(end = u(56)).height(u(128))) {
                Row(
                    Modifier.padding(horizontal = u(26)).clearAndSetSemantics {}, Arrangement.spacedBy(u(16)), Alignment.CenterVertically,
                ) {
                    Canvas(Modifier.size(u(74))) {
                        drawCircle(CityColors.Stamp, size.width * 0.46f, style = Stroke(size.width * 0.08f))
                        withTransform({ scale(0.62f, 0.62f) }) { drawCheck(CityColors.Stamp) }
                    }
                    CityText("$stamps / ${City.entries.size}", u(54), CityColors.Ink)
                }
            }
        }
        WhitePlate(stringResource(R.string.map_whole_world), u, Modifier.offset(left + u(896), top + u(1466) - lift).size(u(128)), {
            val zoomedOut = zoom < minZoom * 1.05f
            val from = Triple(x, y, zoom)
            val to = if (zoomedOut) Triple(open.point.x, open.point.y + (high / 2 - MAP_MIDDLE) / START_ZOOM, START_ZOOM) else Triple(WorldMap.WIDTH / 2, WorldMap.HEIGHT / 2 + (high / 2 - MAP_MIDDLE) / minZoom, minZoom)
            scope.launch {
                animate(0f, 1f) { t, _ ->
                    look(from.first + (to.first - from.first) * t, from.second + (to.second - from.second) * t, from.third + (to.third - from.third) * t)
                }
            }
        }) { GlobeIcon(u(76)) }
        OpenCityCard(open, progress, u, onPlay, onPassport, Modifier.offset(left + u(44), top + u(1640) - lift))
        TourSheet(choosing, tour, tours, u, onSelect = { choosing = false; onTour(it) }, onClose = { choosing = false })
    }
}

/** Finished cities of all tours. */
internal val Map<Tour, MapProgress>.stampCount: Int get() = values.sumOf { it.stars.size / MapProgress.LEVELS_PER_WORLD }

@Composable
private fun OpenCityCard(city: City, progress: MapProgress, u: DesignUnits, onPlay: (Int) -> Unit, onPassport: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(u(72))
    val done = progress.completedInWorld(city.stop)
    val level = if (progress.isFinished) progress.nextToImprove(city.stop) else progress.currentLevel
    Column(
        modifier
            .width(u(992))
            .shadow(u(36), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
            .background(CityColors.WhiteLip, shape)
            .padding(bottom = u(16))
            .background(Color.White, shape)
            .padding(u(36)),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(u(40)), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(city.picture), null, Modifier.size(u(380), u(300)).clip(RoundedCornerShape(u(48))), contentScale = ContentScale.Crop,
            )
            Column(Modifier.weight(1f)) {
                CityText(stringResource(R.string.flight_stop, city.stop + 1), u(44), CityColors.Stamp)
                CityText(stringResource(city.title), u(92), CityColors.Ink)
                CityText(stringResource(R.string.city_levels_done, done, MapProgress.LEVELS_PER_WORLD), u(44), CityColors.Muted, weight = FontWeight.Bold)
                Row(Modifier.padding(top = u(16)).fillMaxWidth().clearAndSetSemantics {}, Arrangement.spacedBy(u(8))) {
                    repeat(MapProgress.LEVELS_PER_WORLD) {
                        Box(Modifier.weight(1f).height(u(16)).background(if (it < done) CityColors.GoldBottom else CityColors.Track, CircleShape))
                    }
                }
            }
        }
        Row(Modifier.padding(top = u(46), bottom = u(22)), Arrangement.spacedBy(u(36))) {
            CityButton(
                stringResource(if (progress.isFinished) R.string.map_replay else R.string.city_continue), u, { onPlay(level) },
                Modifier.weight(1f).height(u(196)),
                stringResource(R.string.map_level_title, MapProgress.numberInWorld(level)), titleSize = 84,
            )
            val plate = RoundedCornerShape(u(56))
            Box(
                Modifier
                    .size(u(250), u(212))
                    .background(PassportLip, plate)
                    .padding(bottom = u(12))
                    .background(PassportPlate, plate)
                    .clip(plate)
                    .clickable(role = Role.Button, onClick = onPassport)
                    .padding(horizontal = u(16)),
                Alignment.Center,
            ) { CityText(stringResource(R.string.map_passport), u(48), CityColors.Ink, align = TextAlign.Center) }
        }
    }
}

@Composable
private fun MapCanvas(
    art: MapArt, tour: Tour, open: City, finished: Boolean, u: DesignUnits, camera: () -> Triple<Float, Float, Float>, modifier: Modifier,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val resources = LocalResources.current
    val labels = remember(measurer, density, resources, tour) {
        val style = with(density) { TextStyle(CityColors.Ink, u(38).toSp(), FontWeight.Black) }
        tour.cities.map { measurer.measure(resources.getString(it.title), style) }
    }
    val shapes = remember { FlightShapes() }
    val tilePaint = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
    val routes = remember(tour, open) {
        tour.cities.zipWithNext().filter { (_, to) -> to <= open }.map { (from, to) ->
            val t = FlightTimeline(from.point, to.point)
            Path().apply {
                moveTo(t.from.x, t.from.y)
                quadraticTo(t.bend.x, t.bend.y, t.to.x, t.to.y)
            }
        }
    }
    Canvas(modifier) {
        val (x, y, zoomUnits) = camera()
        val unit = u(1).toPx()
        val zoom = zoomUnits * unit
        val origin = Offset(size.width / 2 - x * zoom, size.height / 2 - y * zoom)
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
                art.tiles.forEach { canvas.nativeCanvas.drawBitmap(it.bitmap, it.column * WorldMap.TILE_WIDTH, it.row * WorldMap.TILE_HEIGHT, tilePaint) }
            }
            val border = Stroke(3.4f, join = StrokeJoin.Round)
            fun country(path: Path, color: Color) {
                drawPath(path, color)
                drawPath(path, Color.White, style = border)
            }
            art.stamped.forEach { country(it, FlightColors.StampedCountry) }
            art.current?.let { country(it, FlightColors.TargetCountry) }
            val line = Stroke(12f / zoomUnits, cap = StrokeCap.Round)
            // A route over the edge of the map goes on from the other side.
            for (shift in listOf(-WorldMap.WIDTH, 0f, WorldMap.WIDTH)) translate(left = shift) { routes.forEach { drawPath(it, CityColors.Stamp, style = line) } }
        }
        tour.cities.sortedBy { it == open }.forEach { city ->
            val stamped = city < open || finished && city == open
            pin(
                tip = Offset(origin.x + city.point.x * zoom, origin.y + city.point.y * zoom),
                scale = (if (city == open) 1.15f else FlightTimeline.SMALL_PIN) * unit * zoomUnits.coerceIn(0.45f, 1.2f),
                unit = unit,
                color = if (stamped) CityColors.Stamp else if (city == open) CityColors.Gold else Color.White,
                reached = city <= open,
                picture = art.cities[city.stop],
                label = labels[city.stop].takeIf { city == open || zoomUnits >= NAMES_FROM && city.stop <= open.stop + 1 },
                // Beside the pin when the big pin of the open city would cover the name.
                labelBeside = city != open && abs(city.point.x - open.point.x) * zoomUnits < 170 && (open.point.y - city.point.y) * zoomUnits in 0f..330f,
                shapes = shapes,
            )
        }
    }
}
