package com.crosspaw.app.presentation.map

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.zIndex
import com.crosspaw.app.R
import com.crosspaw.app.domain.model.LevelState
import com.crosspaw.app.domain.model.MapProgress
import com.crosspaw.app.presentation.common.GameText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Measurements of the level map, in map units unless noted. */
private object LevelMapConfig {
    const val CLOUD_HEIGHT = 100f

    /** Where the border between two worlds runs through the cloud band, from its top. */
    const val CLOUD_SEAM = 58f
    const val GATE_HEIGHT = 250f

    /** The current level rests at this fraction of the viewport, measured from the bottom. */
    const val FOCUS_FROM_BOTTOM = 0.48f

    /** Map width as a share of the screen height in landscape. */
    const val WIDE_SCREEN_RATIO = 1.1f
    val SignText = Color(0xFF5F3416)
}

internal val WorldTitleColor = Color(0xFF5133AF)
internal val WorldAccentColor = Color(0xFFF04B55)

/**
 * The vertical level map. Level 1 is at the bottom and the player scrolls up, but only as far as
 * the worlds already opened: the next world stays hidden behind a locked cloud gate.
 */
@Composable
fun LevelMap(
    progress: MapProgress,
    listState: LazyListState,
    onLevelClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // In landscape the map keeps a portrait shape in the middle; otherwise it would be huge.
        val width = if (maxWidth > maxHeight) min(maxWidth, maxHeight * LevelMapConfig.WIDE_SCREEN_RATIO) else maxWidth
        val unit = width / MapWorld.MAP_WIDTH
        FocusCurrentLevel(progress, listState, unit, constraints.maxHeight)
        val openWorlds = progress.openWorld + 1
        LazyColumn(state = listState, reverseLayout = true, modifier = Modifier.width(width).fillMaxHeight()) {
            items(count = openWorlds, key = { it }) { index ->
                WorldSection(
                    index = index,
                    progress = progress,
                    unit = unit,
                    onLevelClick = onLevelClick,
                    // The koala of a top-row level may reach above its world, so draw that world last.
                    modifier = Modifier.zIndex(if (index == progress.openWorld) 1f else 0f),
                )
            }
            if (openWorlds < MapWorld.entries.size) {
                item(key = "gate") { LockedWorldGate(openWorlds, unit) }
            }
        }
    }
}

/** Jumps to the current level when the map first opens and glides to it when the player advances. */
@Composable
private fun FocusCurrentLevel(progress: MapProgress, listState: LazyListState, unit: Dp, viewport: Int) {
    var focused by rememberSaveable { mutableIntStateOf(0) }
    val density = LocalDensity.current
    LaunchedEffect(progress.focusLevel, viewport) {
        val level = progress.focusLevel
        if (focused == level) return@LaunchedEffect
        val world = MapWorld.entries[MapProgress.worldOf(level)]
        val spot = world.spots[(level - 1) % MapProgress.LEVELS_PER_WORLD]
        val fromBottom = with(density) { (unit * (world.height - spot.y)).toPx() }
        val offset = (fromBottom - viewport * LevelMapConfig.FOCUS_FROM_BOTTOM).toInt()
        val sameWorld = focused != 0 && MapProgress.worldOf(focused) == world.ordinal
        focused = level
        if (sameWorld) {
            listState.animateScrollToItem(world.ordinal, offset)
        } else {
            listState.scrollToItem(world.ordinal, offset)
        }
    }
}

@Composable
private fun WorldSection(
    index: Int,
    progress: MapProgress,
    unit: Dp,
    onLevelClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val world = MapWorld.entries[index]
    val firstLevel = index * MapProgress.LEVELS_PER_WORLD + 1
    Box(modifier.fillMaxWidth().height(unit * world.height)) {
        Box(Modifier.matchParentSize().clipToBounds().background(world.background)) {
            WorldArt(world.art, Modifier.matchParentSize())
            world.sign?.let { SignText(it, firstLevel + MapProgress.LEVELS_PER_WORLD - 1, unit) }
            // Each world draws its own half of the cloud band, so it never pops in while scrolling.
            if (index > 0) CloudBand(unit, top = world.height - LevelMapConfig.CLOUD_SEAM)
            if (index < MapWorld.entries.lastIndex) CloudBand(unit, top = -LevelMapConfig.CLOUD_SEAM)
        }
        world.spots.forEachIndexed { i, spot ->
            val level = firstLevel + i
            val state = progress.stateOf(level)
            val stars = progress.starsOf(level)
            LevelButton(
                level = level,
                state = state,
                stars = stars,
                description = when (state) {
                    LevelState.COMPLETED -> stringResource(R.string.map_level_completed_description, level, stars)
                    LevelState.CURRENT -> stringResource(R.string.map_level_title, level)
                    LevelState.LOCKED -> stringResource(R.string.map_level_locked_description, level)
                },
                unit = unit,
                onClick = { onLevelClick(level) },
                modifier = Modifier
                    // The koala above the current level must cover the neighbouring buttons.
                    .zIndex(if (state == LevelState.CURRENT) 1f else 0f)
                    .offset(
                        x = unit * (spot.x - LEVEL_TOUCH_SIZE / 2),
                        y = unit * (spot.y - LEVEL_TOUCH_SIZE / 2),
                    ),
            )
        }
    }
}

/** Decodes the picture off the main thread; the world's plain color shows until it is ready. */
@Composable
private fun WorldArt(@DrawableRes art: Int, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val bitmap by produceState<ImageBitmap?>(null, art) {
        value = withContext(Dispatchers.IO) { ImageBitmap.imageResource(resources, art) }
    }
    bitmap?.let { Image(it, contentDescription = null, modifier = modifier, contentScale = ContentScale.FillBounds) }
}

@Composable
private fun CloudBand(unit: Dp, top: Float) {
    Image(
        painter = painterResource(R.drawable.map_cloud),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .offset(y = unit * top)
            .fillMaxWidth()
            .height(unit * LevelMapConfig.CLOUD_HEIGHT),
    )
}

@Composable
private fun SignText(sign: MapSign, level: Int, unit: Dp) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .centeredAt(unit * sign.center.x, unit * sign.center.y)
            .graphicsLayer { rotationZ = sign.rotation },
    ) {
        if (!sign.small) GameText(stringResource(R.string.map_level_sign), unit * 9, LevelMapConfig.SignText)
        GameText(level.toString(), unit * 15, LevelMapConfig.SignText)
    }
}

/** Places the content with its center at ([x], [y]) of the parent. */
private fun Modifier.centeredAt(x: Dp, y: Dp) = layout { measurable, constraints ->
    val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(p.width, p.height) { p.place(x.roundToPx() - p.width / 2, y.roundToPx() - p.height / 2) }
}

/** End of the scrollable map: the next world, hidden by clouds until it is opened. */
@Composable
private fun LockedWorldGate(nextWorld: Int, unit: Dp) {
    val lastLevel = nextWorld * MapProgress.LEVELS_PER_WORLD
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .height(unit * LevelMapConfig.GATE_HEIGHT)
            .background(Color.White)
            .padding(start = unit * 16, end = unit * 16, bottom = unit * 22),
    ) {
        Padlock(unit * 44)
        Spacer(Modifier.height(unit * 6))
        GameText(stringResource(R.string.map_locked_world), unit * 13, WorldAccentColor, decorative = false)
        GameText(stringResource(MapWorld.entries[nextWorld].title), unit * 24, WorldTitleColor, decorative = false)
        GameText(stringResource(R.string.map_locked_world_hint, lastLevel), unit * 13, WorldTitleColor, decorative = false)
    }
}
