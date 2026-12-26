package com.voyaword.app.presentation.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.voyaword.app.R
import com.voyaword.app.domain.monetization.HintWallet
import com.voyaword.app.presentation.city.CityButton
import com.voyaword.app.presentation.city.CityColors
import com.voyaword.app.presentation.city.CityText
import com.voyaword.app.presentation.city.DesignUnits
import com.voyaword.app.presentation.city.uppercaseFor
import com.voyaword.app.presentation.game.components.GameColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** What the hint window says. */
enum class HintOffer { READY, LOADING, OFFLINE, NO_AD, DAY_LIMIT, EARNED }

private val Scrim = Color(0x9E061860)
private val Body = Color(0xFF4A68B0)
private val OffButton = Color(0xFFDCE6F7)
private val OffText = Color(0xFF6C82B4)
private val HeaderTop = Color(0xFF0B57E0)
private val HeaderRay = Color(0xFF2B7DF5)
private const val WINDOW_SPACE = 1300f
private const val RAYS = 14

/**
 * The window that opens when the hint button is tapped without hints left (approved "İpucu bitince,
 * Pencere" design). The player starts every ad; [onWatch] shows it and [onClose] goes back to the board.
 */
@Composable
fun HintWindow(offer: HintOffer, onWatch: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().background(Scrim).clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        val u = DesignUnits.fit(maxWidth, maxHeight * (DesignUnits.HEIGHT / WINDOW_SPACE))
        val shape = RoundedCornerShape(u(72))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(u(940))
                .shadow(u(36), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
                .background(CityColors.WhiteLip, shape)
                .padding(bottom = u(18))
                .background(Color.White, shape)
                .clip(shape),
        ) {
            Header(offer, u)
            Spacer(Modifier.height(u(40)))
            CityText(
                stringResource(
                    when (offer) {
                        HintOffer.DAY_LIMIT -> R.string.hint_limit_title
                        HintOffer.EARNED -> R.string.hint_earned_title
                        else -> R.string.hint_none_title
                    },
                ),
                u(88), CityColors.Ink, Modifier.padding(horizontal = u(50)), TextAlign.Center,
            )
            BasicText(
                text = when (offer) {
                    HintOffer.READY -> stringResource(R.string.hint_ready_text)
                    HintOffer.LOADING -> stringResource(R.string.hint_loading_text)
                    HintOffer.OFFLINE -> stringResource(R.string.hint_offline_text)
                    HintOffer.NO_AD -> stringResource(R.string.hint_no_ad_text)
                    HintOffer.DAY_LIMIT -> stringResource(R.string.hint_limit_text, HintWallet.MAX_ADS_PER_DAY)
                    HintOffer.EARNED -> stringResource(R.string.hint_earned_text)
                },
                style = TextStyle(Body, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center),
                autoSize = with(LocalDensity.current) { TextAutoSize.StepBased(minFontSize = u(34).toSp(), maxFontSize = u(46).toSp()) },
                maxLines = 3,
                modifier = Modifier.padding(horizontal = u(66), vertical = u(20)).semantics { liveRegion = LiveRegionMode.Polite },
            )
            val button = Modifier.padding(top = u(20)).size(u(820), u(152))
            when (offer) {
                HintOffer.READY -> WatchButton(u, onWatch, button)
                HintOffer.DAY_LIMIT -> CityButton(stringResource(R.string.hint_back).uppercaseFor(), u, onClose, button, titleSize = 66)
                HintOffer.EARNED -> CityButton(stringResource(R.string.game_continue).uppercaseFor(), u, onClose, button, titleSize = 66)
                else -> Box(button.background(OffButton, RoundedCornerShape(u(64))).semantics { disabled() }, Alignment.Center) {
                    CityText(stringResource(R.string.hint_watch).uppercaseFor(), u(66), OffText, Modifier.padding(horizontal = u(40)), TextAlign.Center)
                }
            }
            if (offer == HintOffer.DAY_LIMIT || offer == HintOffer.EARNED) {
                Spacer(Modifier.height(u(70)))
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(top = u(26), bottom = u(16)).height(u(120)).clickable(role = Role.Button, onClick = onClose).padding(horizontal = u(60)),
                ) {
                    CityText(
                        stringResource(if (offer == HintOffer.READY) R.string.hint_cancel else R.string.hint_back),
                        u(50), GameColors.Accent, align = TextAlign.Center, weight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** The golden button with a small "play" sign, so it is clear that a video follows. */
@Composable
private fun WatchButton(u: DesignUnits, onClick: () -> Unit, modifier: Modifier) {
    Box(modifier, Alignment.Center) {
        val label = stringResource(R.string.hint_watch).uppercaseFor()
        CityButton("", u, onClick, Modifier.fillMaxSize().semantics { contentDescription = label })
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(u(28)),
            modifier = Modifier.padding(horizontal = u(50)).clearAndSetSemantics {},
        ) {
            Canvas(Modifier.size(u(60), u(46))) {
                drawRoundRect(CityColors.Ink, cornerRadius = CornerRadius(size.height * 0.28f))
                val h = size.height
                val play = Path().apply {
                    moveTo(size.width * 0.39f, h * 0.26f)
                    lineTo(size.width * 0.69f, h * 0.5f)
                    lineTo(size.width * 0.39f, h * 0.74f)
                    close()
                }
                drawPath(play, CityColors.Gold)
            }
            CityText(label, u(66), CityColors.Ink)
        }
    }
}

@Composable
private fun Header(offer: HintOffer, u: DesignUnits) {
    Box(Modifier.fillMaxWidth().height(u(428)).clipToBounds().background(HeaderTop).clearAndSetSemantics {}, Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val far = size.width
            repeat(RAYS) { i ->
                val from = i * 2 * PI / RAYS
                val to = from + PI / RAYS
                val ray = Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(center.x + (far * cos(from)).toFloat(), center.y + (far * sin(from)).toFloat())
                    lineTo(center.x + (far * cos(to)).toFloat(), center.y + (far * sin(to)).toFloat())
                    close()
                }
                drawPath(ray, Brush.radialGradient(listOf(HeaderRay, HeaderTop), center, far * 0.62f))
            }
        }
        if (offer == HintOffer.EARNED) {
            Row(horizontalArrangement = Arrangement.spacedBy(u(100))) {
                repeat(HintWallet.HINTS_PER_AD) { Bulb(lit = true, u(270), Modifier.rotate(if (it == 0) -8f else 8f)) }
            }
        } else {
            val lit = offer == HintOffer.READY || offer == HintOffer.LOADING
            Bulb(lit, u(310))
            if (lit) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(u(160), u(-96))
                        .size(u(146), u(98))
                        .background(Color.White, CircleShape)
                        .padding(u(8))
                        .background(GameColors.Badge, CircleShape),
                ) { CityText("+${HintWallet.HINTS_PER_AD}", u(58), Color.White) }
            }
        }
    }
}

/** A light bulb [height] tall: golden, or grey glass when it is out. */
@Composable
fun Bulb(lit: Boolean, height: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(height * 0.74f, height)) { drawBulb(lit) }
}

private fun DrawScope.drawBulb(lit: Boolean) {
    val s = size.height / 100
    val line = Stroke(3.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val edge = if (lit) Color(0xFFE88A00) else Color(0xFF6E8CC4)
    val glass = Path().apply {
        arcTo(Rect(3 * s, 3 * s, 71 * s, 71 * s), 140f, 260f, true)
        lineTo(53 * s, 77 * s)
        lineTo(21 * s, 77 * s)
        close()
    }
    drawPath(glass, Brush.verticalGradient(if (lit) listOf(Color(0xFFFFE45C), Color(0xFFFFB70F)) else listOf(Color(0xFFB4C9EC), Color(0xFF8FABDC))))
    drawPath(glass, edge, style = line)
    val wire = Path().apply {
        moveTo(29 * s, 75 * s)
        lineTo(29 * s, 54 * s)
        lineTo(37 * s, 46 * s)
        lineTo(45 * s, 54 * s)
        lineTo(45 * s, 75 * s)
    }
    drawPath(wire, edge, style = line)
    drawArc(Color.White.copy(alpha = 0.85f), 185f, 65f, false, Offset(13 * s, 13 * s), Size(48 * s, 48 * s), style = Stroke(5 * s, cap = StrokeCap.Round))
    drawRoundRect(if (lit) Color(0xFF1E7BF2) else Color(0xFF5B77AE), Offset(20 * s, 79 * s), Size(34 * s, 8 * s), CornerRadius(4 * s))
    drawRoundRect(if (lit) CityColors.Ink else Color(0xFF45608F), Offset(24 * s, 89 * s), Size(26 * s, 9 * s), CornerRadius(4.5f * s))
}
