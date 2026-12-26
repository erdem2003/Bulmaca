package com.voyaword.app.presentation.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.voyaword.app.R
import com.voyaword.app.presentation.city.CityButton
import com.voyaword.app.presentation.city.CityColors
import com.voyaword.app.presentation.city.CityText
import com.voyaword.app.presentation.city.DesignUnits
import com.voyaword.app.presentation.city.uppercaseFor
import com.voyaword.app.presentation.game.SoftLip
import com.voyaword.app.presentation.game.SoftScrim
import com.voyaword.app.presentation.game.SoftText
import com.voyaword.app.presentation.game.components.GameColors
import kotlinx.coroutines.delay

private val Plate = Color(0xFFE9F2FF)
private val OffButton = Color(0xFFECEEF3)
private val OffText = Color(0xFF7A8296)
private const val WINDOW_SPACE = 1200f

/** How long the button says "checking" before it can be tapped again. */
private const val CHECK_MS = 3_000L

/**
 * Covers home while there is no internet (approved "İnternet gerekli, Beyaz pencere" design).
 * It closes by itself once there is a connection; [onRetry] asks for a new check.
 */
@Composable
fun InternetWindow(onRetry: () -> Unit) {
    var checking by remember { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(checking) {
        if (checking) {
            delay(CHECK_MS)
            checking = false
        }
    }
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().background(SoftScrim).clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        val u = DesignUnits.fit(maxWidth, maxHeight * (DesignUnits.HEIGHT / WINDOW_SPACE))
        val shape = RoundedCornerShape(u(72))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(u(940))
                .shadow(u(36), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
                .background(SoftLip, shape)
                .padding(bottom = u(18))
                .background(Color.White, shape)
                .padding(top = u(70), bottom = u(16)),
        ) {
            Box(Modifier.size(u(300)).background(Plate, CircleShape), Alignment.Center) {
                Canvas(Modifier.size(u(180), u(150))) { noInternetIcon() }
            }
            CityText(
                stringResource(R.string.internet_title), u(88), CityColors.Ink,
                Modifier.padding(start = u(50), end = u(50), top = u(34)).semantics { liveRegion = LiveRegionMode.Polite }, TextAlign.Center,
            )
            BasicText(
                text = stringResource(R.string.internet_text),
                style = TextStyle(SoftText, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center),
                autoSize = with(LocalDensity.current) { TextAutoSize.StepBased(minFontSize = u(34).toSp(), maxFontSize = u(46).toSp()) },
                maxLines = 3,
                modifier = Modifier.padding(horizontal = u(66), vertical = u(20)),
            )
            val button = Modifier.padding(top = u(20)).size(u(820), u(152))
            if (checking) {
                Box(button.background(OffButton, RoundedCornerShape(u(64))).semantics { disabled() }, Alignment.Center) {
                    CityText(stringResource(R.string.internet_checking).uppercaseFor(), u(66), OffText, Modifier.padding(horizontal = u(40)), TextAlign.Center)
                }
            } else {
                CityButton(
                    stringResource(R.string.load_failed_retry).uppercaseFor(), u,
                    onClick = {
                        checking = true
                        onRetry()
                    },
                    button, titleSize = 66,
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(top = u(26)).height(u(120)).clickable(role = Role.Button) { openInternetSettings(context) }.padding(horizontal = u(60)),
            ) { CityText(stringResource(R.string.internet_settings), u(50), SoftText, align = TextAlign.Center, weight = FontWeight.Bold) }
        }
    }
}

private fun openInternetSettings(context: Context) {
    val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIRELESS_SETTINGS
    try {
        context.startActivity(Intent(action))
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}

/** Wi-Fi waves with a line through them, on a 120 x 100 drawing. */
private fun DrawScope.noInternetIcon() {
    val s = size.width / 120
    val wave = Stroke(11 * s, cap = StrokeCap.Round)
    fun arc(radius: Float) = drawArc(
        GameColors.Accent, -135f, 90f, false,
        Offset((60 - radius) * s, (88 - radius) * s), Size(2 * radius * s, 2 * radius * s), style = wave,
    )
    arc(68f)
    arc(42f)
    drawCircle(GameColors.Accent, 9 * s, Offset(60 * s, 80 * s))
    drawLine(Plate, Offset(22 * s, 92 * s), Offset(98 * s, 12 * s), 24 * s, StrokeCap.Round)
    drawLine(GameColors.Badge, Offset(22 * s, 92 * s), Offset(98 * s, 12 * s), 10 * s, StrokeCap.Round)
}
