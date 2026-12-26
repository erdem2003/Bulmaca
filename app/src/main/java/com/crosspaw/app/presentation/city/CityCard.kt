package com.crosspaw.app.presentation.city

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import com.crosspaw.app.R
import com.crosspaw.app.domain.model.LevelState
import com.crosspaw.app.domain.model.MapProgress
import com.crosspaw.app.presentation.common.Star

private val DoneTile = listOf(Color(0xFFFFE45A), Color(0xFFFFCB1C))
private val DoneLip = Color(0xFFF0A000)
private val CurrentTile = listOf(Color(0xFF3B95FF), Color(0xFF0A6CF5))
private val CurrentLip = Color(0xFF0650C4)
private val LockedTile = listOf(Color(0xFFE3EDFB), Color(0xFFE3EDFB))
private val LockedLip = Color(0xFFB5CBEA)
private val LockedInk = Color(0xFF5A77B0)
private val BarFill = listOf(Color(0xFFFFE95C), Color(0xFFFFC414), Color(0xFFF79B00))
private val Gray = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
private const val TILES_PER_ROW = 5

/** One city: its picture, progress and ten level tiles. Finished cities carry a stamp, locked ones a lock. */
@Composable
fun CityCard(
    city: City,
    progress: MapProgress,
    u: DesignUnits,
    onLevelClick: (level: Int) -> Unit,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val group = city.stop
    val state = progress.stateOfWorld(group)
    val name = stringResource(city.title)
    val shape = RoundedCornerShape(u(80))
    Box(
        modifier
            .shadow(u(36), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
            .background(CityColors.WhiteLip, shape)
            .clip(shape),
    ) {
        Box(Modifier.fillMaxSize().padding(bottom = u(16)).background(Color.White, shape))
        Image(
            painter = painterResource(city.picture),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = if (state == LevelState.LOCKED) Gray else null,
            alpha = if (state == LevelState.LOCKED) 0.45f else 1f,
            modifier = Modifier.fillMaxWidth().height(u(629)),
        )
        when (state) {
            LevelState.COMPLETED -> CityStamp(name, u(250), Modifier.offset(u(640), u(380)))
            LevelState.CURRENT -> WhitePlate(
                stringResource(R.string.city_world_map), u,
                Modifier.offset(u(772), u(32)).size(u(140)), onMapClick,
            ) { GlobeIcon(u(76)) }
            LevelState.LOCKED -> Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.offset(u(372), u(200)).size(u(200)).background(Color.White, CircleShape),
            ) { LockIcon(u(110), CityColors.Muted) }
        }
        val stars = progress.starsOfWorld(group)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.offset(y = u(655)).padding(horizontal = u(60)).fillMaxWidth().height(u(130)),
        ) {
            CityText(name, u(96), CityColors.Ink, Modifier.weight(1f))
            Star(earned = true, size = u(66))
            CityText(" $stars / ${MapProgress.LEVELS_PER_WORLD * MapProgress.MAX_STARS}", u(60), CityColors.Ink)
        }
        StarBar(stars.toFloat() / (MapProgress.LEVELS_PER_WORLD * MapProgress.MAX_STARS), u, Modifier.offset(u(60), u(810)).width(u(824)))
        CityText(
            text = when (state) {
                LevelState.COMPLETED -> stringResource(R.string.city_all_done)
                LevelState.CURRENT -> stringResource(R.string.city_levels_done, progress.completedInWorld(group), MapProgress.LEVELS_PER_WORLD)
                LevelState.LOCKED -> if (progress.hasLevels(group)) {
                    stringResource(R.string.city_locked, stringResource(city.tour.cities[group - 1].title))
                } else {
                    stringResource(R.string.city_soon)
                }
            },
            size = u(48),
            color = CityColors.Muted,
            modifier = Modifier.offset(u(60), u(895)).width(u(824)),
        )
        repeat(MapProgress.LEVELS_PER_WORLD) { i ->
            val level = MapProgress.firstLevelOf(group) + i
            LevelTile(
                number = i + 1,
                state = progress.stateOf(level),
                stars = progress.starsOf(level),
                u = u,
                onClick = { onLevelClick(level) },
                modifier = Modifier.offset(u(106 + i % TILES_PER_ROW * 184 - TILE_AREA / 2), u(1090 + i / TILES_PER_ROW * 220 - TILE_AREA / 2)),
            )
        }
    }
}

@Composable
internal fun StarBar(share: Float, u: DesignUnits, modifier: Modifier) {
    Box(modifier.height(u(52)).background(CityColors.Track, CircleShape).padding(u(8))) {
        if (share > 0f) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(share.coerceAtLeast(0.05f)).background(Brush.verticalGradient(BarFill), CircleShape))
        }
    }
}

/** Touch area of a tile, in design units; the visible tile is smaller. */
private const val TILE_AREA = 184

@Composable
private fun LevelTile(number: Int, state: LevelState, stars: Int, u: DesignUnits, onClick: () -> Unit, modifier: Modifier) {
    val label = when (state) {
        LevelState.COMPLETED -> stringResource(R.string.map_level_completed_description, number, stars)
        LevelState.CURRENT -> stringResource(R.string.map_level_title, number)
        LevelState.LOCKED -> stringResource(R.string.map_level_locked_description, number)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(u(TILE_AREA))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                onClick { onClick(); true }
            },
    ) {
        val current = state == LevelState.CURRENT
        val (fill, lip) = when (state) {
            LevelState.COMPLETED -> DoneTile to DoneLip
            LevelState.CURRENT -> CurrentTile to CurrentLip
            LevelState.LOCKED -> LockedTile to LockedLip
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .size(u(if (current) 158 else 138))
                .drawBehind {
                    val r = u(36).toPx()
                    fun plate(grow: Float, color: Color) = drawRoundRect(
                        color, Offset(-grow, -grow), Size(size.width + 2 * grow, size.height + 2 * grow), CornerRadius(r + grow),
                    )
                    if (current) {
                        plate(u(13).toPx(), CityColors.Gold)
                        plate(u(6).toPx(), Color.White)
                    }
                    plate(0f, lip)
                    drawRoundRect(Brush.verticalGradient(fill), size = Size(size.width, size.height - u(12).toPx()), cornerRadius = CornerRadius(r))
                }
                .padding(bottom = u(12)),
        ) {
            when (state) {
                LevelState.LOCKED -> {
                    CityText("$number", u(52), LockedInk)
                    LockIcon(u(38), LockedInk)
                }
                else -> CityText("$number", u(80), if (current) Color.White else CityColors.Ink)
            }
        }
        if (state == LevelState.COMPLETED) {
            Row(Modifier.align(Alignment.BottomCenter)) {
                repeat(MapProgress.MAX_STARS) { Star(earned = it < stars, size = u(52)) }
            }
        }
    }
}
