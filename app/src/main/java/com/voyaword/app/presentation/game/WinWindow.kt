package com.voyaword.app.presentation.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.voyaword.app.R
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.presentation.city.City
import com.voyaword.app.presentation.city.CityButton
import com.voyaword.app.presentation.city.CityColors
import com.voyaword.app.presentation.city.CityStamp
import com.voyaword.app.presentation.city.CityText
import com.voyaword.app.presentation.city.DesignUnits
import com.voyaword.app.presentation.city.uppercaseFor
import com.voyaword.app.presentation.common.AdBanner
import com.voyaword.app.presentation.common.Star
import com.voyaword.app.presentation.common.StarColors
import com.voyaword.app.presentation.common.rememberBanner

private val Scrim = Color(0x9E061860)
private val Text = Color(0xFF4A68B0)
private val EmptyPart = Color(0xFFD9E7FB)
private val WinStars = StarColors(
    earned = listOf(Color(0xFFFFE45C), Color(0xFFFFB70F)),
    earnedOutline = Color(0xFFE08A00),
    empty = Color(0xFFD3E2FA),
    emptyOutline = Color(0xFFA9C3EC),
)

/** Height of the window with some room around it, in design units. */
private const val WINDOW_SPACE = 1400f

/** The picture is this much larger than its frame until the city is finished. */
private const val PICTURE_ZOOM = 1.65f

/** Which part of the picture levels 1 to 9 show: 0 = left or top, 1 = right or bottom. */
private val PictureParts = listOf(
    0.5f to 0.4f, 0.9f to 0.3f, 0.1f to 0.3f, 0.15f to 0.7f, 0.85f to 0.7f, 0.5f to 0.8f, 0.3f to 0.45f, 0.7f to 0.45f, 0.5f to 0.15f,
)

/**
 * The window at the end of a level (approved "Bölüm sonu" design): a part of the city's picture,
 * the stars and how much of the city is solved. The last level shows the whole picture with the stamp.
 */
@Composable
fun WinWindow(level: Int, stars: Int, hintsUsed: Int, result: CityResult, onContinue: () -> Unit) {
    BackHandler(onBack = onContinue)
    val city = City.ofLevel(level)
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().background(Scrim).clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        val banner = rememberBanner()
        val u = DesignUnits.fit(maxWidth, (maxHeight - banner.height) * (DesignUnits.HEIGHT / WINDOW_SPACE))
        val shape = RoundedCornerShape(u(72))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(bottom = banner.height)
                .width(u(940))
                .shadow(u(36), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
                .background(CityColors.WhiteLip, shape)
                .padding(bottom = u(18))
                .background(Color.White, shape)
                .padding(start = u(26), end = u(26), top = u(26), bottom = u(60)),
        ) {
            Box(Modifier.fillMaxWidth().height(u(686))) {
                CityPicture(city, MapProgress.numberInWorld(level), whole = result.finished, u)
                if (result.finished) {
                    CityStamp(stringResource(city.title), u(270), Modifier.align(Alignment.TopEnd).padding(end = u(26)).offset(y = u(26)))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(u(6)),
                    modifier = Modifier.align(Alignment.BottomCenter).height(u(326)),
                ) {
                    repeat(MapProgress.MAX_STARS) {
                        val middle = it == 1
                        Star(it < stars, u(if (middle) 280 else 220), Modifier.offset(y = u(if (middle) 0 else 46)), WinStars)
                    }
                }
            }
            CityText(stringResource(if (result.finished) R.string.game_city_finished else R.string.game_win_title), u(104), CityColors.Ink, align = TextAlign.Center)
            CityText(
                when {
                    result.finished -> stringResource(R.string.game_city_stamp)
                    hintsUsed == 0 -> stringResource(R.string.game_win_no_help)
                    else -> LocalResources.current.getQuantityString(R.plurals.game_win_hints, hintsUsed, hintsUsed)
                },
                u(46), Text, align = TextAlign.Center, weight = FontWeight.Medium,
            )
            Row(Modifier.padding(top = u(36), bottom = u(16)).width(u(808))) {
                CityText(stringResource(city.title), u(44), CityColors.Ink, Modifier.weight(1f))
                CityText("${result.solved} / ${MapProgress.LEVELS_PER_WORLD}", u(44), Text)
            }
            Row(Modifier.width(u(808)).clearAndSetSemantics {}, Arrangement.spacedBy(u(10))) {
                repeat(MapProgress.LEVELS_PER_WORLD) {
                    Box(Modifier.weight(1f).height(u(30)).background(if (it < result.solved) CityColors.Gold else EmptyPart, CircleShape))
                }
            }
            CityButton(
                stringResource(if (result.flight) R.string.game_fly else R.string.game_continue).uppercaseFor(), u, onContinue,
                Modifier.padding(top = u(52)).size(u(808), u(158)),
                titleSize = 72,
            )
        }
        AdBanner(banner, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun CityPicture(city: City, number: Int, whole: Boolean, u: DesignUnits) {
    val (x, y) = if (whole) 0.5f to 0.5f else PictureParts[(number - 1) % PictureParts.size]
    Box(Modifier.fillMaxWidth().height(u(500)).clip(RoundedCornerShape(u(52)))) {
        Image(
            painterResource(city.picture),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val zoom = if (whole) 1f else PICTURE_ZOOM
                scaleX = zoom
                scaleY = zoom
                transformOrigin = TransformOrigin(x, y)
            },
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(2 * x - 1, 2 * y - 1),
        )
    }
}
