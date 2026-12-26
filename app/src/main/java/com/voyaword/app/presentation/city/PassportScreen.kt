package com.voyaword.app.presentation.city

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.voyaword.app.R
import com.voyaword.app.domain.model.LevelState
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.Tour
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val Cover = Color(0xFF7A2433)
private val Paper = Color(0xFFFDF1D9)
private val PaperInk = Color(0xFFA08C62)
private val PaperLine = Color(0xFFCDBB92)
private val Subtitle = Color(0xFFFFE37A)

/** The small map is this much coarser than the big one. */
private const val SMALL_MAP_SAMPLE = 4
private const val MAP_WIDTH = 996
private const val STAMPS_PER_ROW = 4

/** The stamps of every tour (approved "Pasaportum" design). A stamp opens the postcard of its city. */
@Composable
fun PassportScreen(selected: Tour, tours: Map<Tour, MapProgress>, onPostcard: (City) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    var tour by rememberSaveable { mutableStateOf(selected) }
    val progress = tours.getValue(tour)
    val context = LocalContext.current
    val map by produceState<List<ImageBitmap>?>(null) {
        value = withContext(Dispatchers.IO) { WorldMap.tiles.flatten().map { decode(context, it, sample = SMALL_MAP_SAMPLE).asImageBitmap() } }
    }
    BoxWithConstraints(modifier.fillMaxSize().background(CityColors.Blue)) {
        val u = remember(maxWidth, maxHeight) { DesignUnits.fit(maxWidth, maxHeight) }
        val left = (maxWidth - u(DesignUnits.WIDTH)) / 2
        val top = (maxHeight - u(DesignUnits.HEIGHT)) / 2
        val lift = navigationLift(maxHeight - top - u(2347), u)
        Image(painterResource(R.drawable.city_background), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Row(Modifier.offset(left + u(60), top + u(130)).width(u(960)), verticalAlignment = Alignment.CenterVertically) {
            CityText(stringResource(R.string.passport_title), u(88), Color.White, Modifier.weight(1f))
            CityText(stringResource(R.string.map_stamps, tours.stampCount, City.entries.size), u(52), Subtitle)
        }
        SmallMap(map, tour, progress, u, Modifier.offset(left + u(42), top + u(290)))
        Row(Modifier.offset(left + u(42), top + u(880)).width(u(MAP_WIDTH)), Arrangement.spacedBy(u(18))) {
            Tour.entries.forEach { TourTab(it, it == tour, u, Modifier.weight(1f)) { tour = it } }
        }
        StampPage(tour, progress, u, onPostcard, Modifier.offset(left + u(42), top + u(1040)))
        CityButton(
            stringResource(R.string.passport_back).uppercaseFor(), u, onBack,
            Modifier.offset(left + u(110), top + u(2125) - lift).size(u(860), u(200)), titleSize = 84,
        )
    }
}

@Composable
private fun SmallMap(map: List<ImageBitmap>?, tour: Tour, progress: MapProgress, u: DesignUnits, modifier: Modifier) {
    val shape = RoundedCornerShape(u(48))
    Box(modifier.size(u(MAP_WIDTH), u(540)).background(Color.White, shape).padding(u(8)).clip(RoundedCornerShape(u(40))).background(FlightColors.SeaTop)) {
        Canvas(Modifier.fillMaxSize().clearAndSetSemantics {}) {
            val scale = size.width / WorldMap.WIDTH
            val y = (size.height - WorldMap.HEIGHT * scale) / 2
            drawRect(FlightColors.SeaBottom, Offset(0f, size.height / 2), Size(size.width, size.height / 2))
            map?.forEachIndexed { i, tile ->
                val column = i % WorldMap.COLUMNS
                val row = i / WorldMap.COLUMNS
                // Whole pixels on shared edges, so there is no seam.
                val x0 = (column * WorldMap.TILE_WIDTH * scale).roundToInt()
                val x1 = ((column + 1) * WorldMap.TILE_WIDTH * scale).roundToInt()
                val y0 = (y + row * WorldMap.TILE_HEIGHT * scale).roundToInt()
                val y1 = (y + (row + 1) * WorldMap.TILE_HEIGHT * scale).roundToInt()
                drawImage(tile, dstOffset = IntOffset(x0, y0), dstSize = IntSize(x1 - x0, y1 - y0))
            }
            tour.cities.forEach { city ->
                val at = Offset(city.point.x * scale, y + city.point.y * scale)
                val state = progress.stateOfWorld(city.stop)
                val r = u(if (state == LevelState.CURRENT) 18 else 13).toPx()
                val (fill, edge) = when (state) {
                    LevelState.COMPLETED -> CityColors.Stamp to Color.White
                    LevelState.CURRENT -> CityColors.Gold to CityColors.Ink
                    LevelState.LOCKED -> Color.White to CityColors.Ink
                }
                drawCircle(edge, r, at)
                drawCircle(fill, r * 0.7f, at)
            }
        }
    }
}

@Composable
private fun TourTab(tour: Tour, chosen: Boolean, u: DesignUnits, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(u(40))
    Box(
        modifier
            .height(u(116))
            .background(if (chosen) CityColors.GoldLip else CityColors.WhiteLip, shape)
            .padding(bottom = u(10))
            .background(if (chosen) CityColors.Gold else Color.White, shape)
            .clip(shape)
            .selectable(chosen, role = Role.Tab, onClick = onClick),
        Alignment.Center,
    ) { CityText(tour.name, u(54), CityColors.Ink, align = TextAlign.Center) }
}

@Composable
private fun StampPage(tour: Tour, progress: MapProgress, u: DesignUnits, onPostcard: (City) -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(u(56))
    Column(
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.size(u(MAP_WIDTH), u(900)).background(Paper, shape).border(u(14), Cover, shape).padding(u(44)),
    ) {
        tour.cities.chunked(STAMPS_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(u(24))) {
                row.forEach { city ->
                    val name = stringResource(city.title)
                    val state = progress.stateOfWorld(city.stop)
                    if (state == LevelState.COMPLETED) {
                        CityStamp(name, u(204), Modifier.clip(CircleShape).clickable(role = Role.Button) { onPostcard(city) })
                    } else {
                        val color = if (state == LevelState.CURRENT) CityColors.Icon else PaperLine
                        Box(Modifier.size(u(204)), Alignment.Center) {
                            Canvas(Modifier.fillMaxSize()) {
                                val w = size.width
                                drawCircle(color, w * 0.46f, style = Stroke(w * 0.022f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.06f, w * 0.04f))))
                            }
                            CityText(
                                name, u(38), if (state == LevelState.CURRENT) CityColors.Icon else PaperInk, Modifier.padding(horizontal = u(20)), TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}
