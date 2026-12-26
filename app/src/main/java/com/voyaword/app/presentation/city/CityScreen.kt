package com.voyaword.app.presentation.city

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.voyaword.app.R
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import com.voyaword.app.presentation.common.AdBanner
import com.voyaword.app.presentation.common.rememberBanner
import com.voyaword.app.domain.model.GameSettings
import com.voyaword.app.domain.model.LevelState
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.Tour
import com.voyaword.app.presentation.common.NavigationBarIcons
import com.voyaword.app.presentation.common.Star
import com.voyaword.app.presentation.settings.SettingsSheet
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CARD_WIDTH = 944
private const val CARD_HEIGHT = 1540
private const val CARD_GAP = 24

/** With a banner the card gives up [BANNER_LIFT], so the screen needs only [HEIGHT_OVER_BANNER] above it. */
private const val BANNER_LIFT = 120
private const val HEIGHT_OVER_BANNER = 2280
private const val CARD_START = 44

/** Cities on each side of the card in the middle whose pictures stay decoded. */
private const val READY_NEIGHBORS = 3

/**
 * Home screen: one card per city, swiped sideways, with the button that continues the game
 * (approved "Şehir kartı" design). The gear opens the settings window. The globe calls [onMap].
 */
@Composable
fun CityScreen(
    tour: Tour,
    tours: Map<Tour, MapProgress>,
    pager: PagerState,
    onPlay: (level: Int) -> Unit,
    onMessage: (String) -> Unit,
    onMap: () -> Unit,
    onTour: (Tour) -> Unit,
    settings: GameSettings,
    onSettings: (GameSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = tours.getValue(tour)
    val cities = tour.cities
    var choosing by rememberSaveable { mutableStateOf(false) }
    var inSettings by rememberSaveable { mutableStateOf(false) }
    NavigationBarIcons(dark = choosing || inSettings)
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    BoxWithConstraints(modifier.fillMaxSize().background(CityColors.Blue)) {
        val banner = rememberBanner()
        val sheetUnits = remember(maxWidth, maxHeight) { DesignUnits.fit(maxWidth, maxHeight) }
        val withBanner = banner.height > 0.dp
        val free = maxHeight - banner.height - if (withBanner) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp
        // Above a banner the design is squeezed as far as it goes before it is made smaller.
        val u = if (withBanner) DesignUnits.fit(maxWidth, free * (DesignUnits.HEIGHT / HEIGHT_OVER_BANNER)) else sheetUnits
        val left = (maxWidth - u(DesignUnits.WIDTH)) / 2
        val top = if (withBanner) 0.dp else (maxHeight - u(DesignUnits.HEIGHT)) / 2
        val lift = if (withBanner) (u(HEIGHT_OVER_BANNER + BANNER_LIFT) - free).coerceIn(0.dp, u(BANNER_LIFT)) else navigationLift(maxHeight - top - u(2347), u)
        val open = progress.openWorld
        val viewed = pager.currentPage

        Image(painterResource(R.drawable.city_background), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        KeepPicturesReady(cities, viewed)
        HorizontalPager(
            state = pager,
            pageSize = PageSize.Fixed(u(CARD_WIDTH)),
            pageSpacing = u(CARD_GAP),
            contentPadding = PaddingValues(start = left + u(CARD_START), end = maxWidth - left - u(CARD_START + CARD_WIDTH)),
            beyondViewportPageCount = 1,
            verticalAlignment = Alignment.Top,
            modifier = Modifier.offset(y = top + u(300)).fillMaxWidth().height(u(CARD_HEIGHT + 70) - lift),
        ) { page ->
            // A neighbor that peeks in from the side is brought to the middle by a tap.
            Box(Modifier.padding(top = u(20))) {
                CityCard(
                    city = cities[page],
                    progress = progress,
                    u = u,
                    onLevelClick = { level ->
                        when {
                            progress.stateOf(level) != LevelState.LOCKED -> onPlay(level)
                            !progress.hasLevels(page) -> onMessage(resources.getString(R.string.city_soon))
                            page > open -> onMessage(resources.getString(R.string.city_locked, resources.getString(cities[page - 1].title)))
                            else -> onMessage(resources.getString(R.string.map_level_locked, MapProgress.numberInWorld(progress.currentLevel)))
                        }
                    },
                    onMapClick = onMap,
                    modifier = Modifier.size(u(CARD_WIDTH), u(CARD_HEIGHT) - lift),
                )
                if (page != viewed) {
                    Box(
                        Modifier
                            .size(u(CARD_WIDTH), u(CARD_HEIGHT) - lift)
                            .clearAndSetSemantics {}
                            .clickable(remember { MutableInteractionSource() }, indication = null) {
                                scope.launch { pager.animateScrollToPage(page) }
                            },
                    )
                }
            }
        }
        Dots(viewed, open, u, Modifier.offset(left, top + u(1905) - lift).width(u(DesignUnits.WIDTH)))
        CityText(
            text = when {
                viewed < open || progress.isFinished && viewed == open -> stringResource(R.string.city_label_stamped, viewed + 1)
                viewed > open -> stringResource(R.string.city_label_locked, viewed + 1)
                viewed == cities.lastIndex -> stringResource(R.string.city_label_last, viewed + 1)
                else -> stringResource(R.string.city_label_next, viewed + 1, stringResource(cities[viewed + 1].title))
            },
            size = u(50),
            color = Color.White,
            align = TextAlign.Center,
            modifier = Modifier.offset(left + u(60), top + u(1950) - lift).width(u(960)),
        )
        TopBar(tour, tours.values.sumOf { it.totalStars }, u, { inSettings = true }, { choosing = true }, Modifier.offset(left, top + u(120)))
        val button = Modifier.offset(left + u(110), top + u(2125) - lift).size(u(860), u(200))
        when {
            progress.isFinished && viewed <= open -> {
                val level = progress.nextToImprove(viewed)
                CityButton(
                    stringResource(R.string.map_replay), u, { onPlay(level) }, button,
                    stringResource(R.string.map_level_title, MapProgress.numberInWorld(level)),
                )
            }
            viewed == open -> CityButton(
                stringResource(R.string.city_continue), u, { onPlay(progress.currentLevel) }, button,
                stringResource(R.string.map_level_title, MapProgress.numberInWorld(progress.currentLevel)),
            )
            else -> CityButton(
                stringResource(R.string.city_back_to, stringResource(cities[open].title)).uppercaseFor(), u,
                { scope.launch { pager.animateScrollToPage(open) } }, button, secondary = true,
            )
        }
        // The windows cover the whole screen; an ad must not lie under them.
        if (!choosing && !inSettings) AdBanner(banner, Modifier.align(Alignment.BottomCenter))
        TourSheet(
            visible = choosing,
            selected = tour,
            progress = tours,
            u = sheetUnits,
            onSelect = {
                choosing = false
                onTour(it)
            },
            onClose = { choosing = false },
        )
        SettingsSheet(inSettings, settings, onSettings, sheetUnits, onClose = { inSettings = false })
    }
}

@Composable
private fun Dots(viewed: Int, open: Int, u: DesignUnits, modifier: Modifier) {
    Row(modifier.clearAndSetSemantics {}, Arrangement.spacedBy(u(16), Alignment.CenterHorizontally)) {
        repeat(MapProgress.WORLD_COUNT) { i ->
            val color = if (i == viewed) CityColors.Gold else if (i < open) Color.White else Color.White.copy(alpha = 0.5f)
            Box(Modifier.size(u(if (i == viewed) 70 else 26), u(26)).background(color, CircleShape))
        }
    }
}

@Composable
private fun TopBar(tour: Tour, stars: Int, u: DesignUnits, onSettings: () -> Unit, onTour: () -> Unit, modifier: Modifier) {
    Box(modifier.size(u(DesignUnits.WIDTH), u(128))) {
        WhitePlate(stringResource(R.string.top_bar_settings), u, Modifier.offset(u(56)).size(u(128)), onSettings) { BlueGear(u) }
        WhitePlate(stringResource(R.string.city_tour, tour.name), u, Modifier.align(Alignment.Center).size(u(280), u(128)), onTour) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(u(18))) {
                CityText(tour.name, u(62), CityColors.Ink)
                ChevronIcon(u(38))
            }
        }
        WhitePlate(stringResource(R.string.top_bar_stars, stars), u, Modifier.align(Alignment.TopEnd).padding(end = u(56)).height(u(128))) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(u(14)),
                modifier = Modifier.padding(horizontal = u(30)),
            ) {
                Star(earned = true, size = u(80))
                CityText("$stars", u(58), CityColors.Ink)
            }
        }
    }
}

@Composable
private fun BlueGear(u: DesignUnits) {
    Canvas(Modifier.size(u(70))) {
        val s = size.width / 24
        repeat(8) { i ->
            rotate(i * 45f) { drawRect(CityColors.Icon, center + Offset(-2.4f * s, -11.5f * s), Size(4.8f * s, 6 * s)) }
        }
        drawCircle(CityColors.Icon, 6.2f * s, style = Stroke(4.4f * s))
    }
}

/** Decodes the pictures near [viewed] off the main thread and holds them, so swiping never waits for one. */
@Composable
private fun KeepPicturesReady(cities: List<City>, viewed: Int) {
    val resources = LocalResources.current
    val held = remember(cities) { mutableMapOf<Int, Drawable>() }
    LaunchedEffect(cities, viewed) {
        val near = (viewed - READY_NEIGHBORS..viewed + READY_NEIGHBORS).filter { it in cities.indices }
        held.keys.retainAll(near.toSet())
        for (page in near.sortedBy { abs(it - viewed) }) {
            if (page in held) continue
            withContext(Dispatchers.IO) { resources.getDrawable(cities[page].picture, null) }?.let { held[page] = it }
        }
    }
}
