package com.voyaword.app.presentation.city

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.voyaword.app.R
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.Tour
import com.voyaword.app.presentation.common.Star
import kotlin.math.roundToInt

private const val PICTURES_PER_ROW = 4

/** The end of a whole tour (approved "A1 bitti" design). [onNext] is null after the last tour. */
@Composable
fun TourFinishedScreen(tour: Tour, progress: MapProgress, onNext: (() -> Unit)?, onStay: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onStay)
    val next = Tour.entries.getOrNull(tour.ordinal + 1)
    val most = progress.levelCount * MapProgress.MAX_STARS
    BoxWithConstraints(modifier.fillMaxSize().background(CityColors.Blue)) {
        val u = remember(maxWidth, maxHeight) { DesignUnits.fit(maxWidth, maxHeight) }
        val left = (maxWidth - u(DesignUnits.WIDTH)) / 2
        val top = (maxHeight - u(DesignUnits.HEIGHT)) / 2
        Image(painterResource(R.drawable.city_background), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        val line = Modifier.width(u(960))
        CityText(stringResource(R.string.tour_finished_title, tour.name), u(124), Color.White, line.offset(left + u(60), top + u(160)), TextAlign.Center)
        CityText(
            stringResource(R.string.tour_finished_text, MapProgress.WORLD_COUNT, progress.levelCount), u(54), Color(0xFFFFE37A),
            line.offset(left + u(60), top + u(318)), TextAlign.Center,
        )
        val shape = RoundedCornerShape(u(72))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .offset(left + u(70), top + u(480))
                .size(u(940), u(1170))
                .shadow(u(36), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
                .background(CityColors.WhiteLip, shape)
                .padding(bottom = u(18))
                .background(Color.White, shape)
                .padding(u(40)),
        ) {
            val earned = (progress.totalStars * MapProgress.MAX_STARS.toFloat() / most).roundToInt()
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(u(20))) {
                repeat(MapProgress.MAX_STARS) { Star(it < earned, u(if (it == 1) 230 else 180)) }
            }
            CityText(stringResource(R.string.tour_finished_stars, progress.totalStars, most), u(80), CityColors.Ink, align = TextAlign.Center)
            Column(
                Modifier.width(u(860)).background(Color(0xFFE4EEFC), RoundedCornerShape(u(48))).padding(vertical = u(32)),
                Arrangement.spacedBy(u(16)), Alignment.CenterHorizontally,
            ) {
                tour.cities.chunked(PICTURES_PER_ROW).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(u(16))) {
                        row.forEach {
                            val frame = RoundedCornerShape(u(28))
                            Image(
                                painterResource(it.picture), stringResource(it.title),
                                Modifier.size(u(170), u(126)).clip(frame).border(u(6), Color.White, frame), contentScale = ContentScale.Crop,
                            )
                        }
                    }
                }
            }
            if (next != null) {
                CityText(
                    stringResource(R.string.tour_finished_next, next.name, stringResource(next.cities.first().title)), u(48), CityColors.Muted,
                    align = TextAlign.Center, weight = FontWeight.Medium,
                )
            }
        }
        val button = Modifier.offset(left + u(110), top + u(1800)).size(u(860), u(190))
        if (next != null && onNext != null) {
            CityButton(stringResource(R.string.tour_go, next.name).uppercaseFor(), u, onNext, button, titleSize = 72)
            Box(
                Modifier.offset(left + u(240), top + u(2020)).size(u(600), u(120)).clickable(role = Role.Button, onClick = onStay), Alignment.Center,
            ) { CityText(stringResource(R.string.tour_stay, tour.name), u(50), Color.White, align = TextAlign.Center, weight = FontWeight.Bold) }
        } else {
            CityButton(stringResource(R.string.game_continue).uppercaseFor(), u, onStay, button, titleSize = 80)
        }
    }
}
