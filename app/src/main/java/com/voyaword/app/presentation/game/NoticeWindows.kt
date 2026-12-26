package com.voyaword.app.presentation.game

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.voyaword.app.R
import com.voyaword.app.presentation.city.CityButton
import com.voyaword.app.presentation.city.CityColors
import com.voyaword.app.presentation.city.CityText
import com.voyaword.app.presentation.city.DesignUnits
import com.voyaword.app.presentation.city.uppercaseFor
import com.voyaword.app.presentation.game.components.GameColors

/** Shown when a level file cannot be read (approved "Bölüm açılamadı" design). */
@Composable
fun LoadFailedWindow(onRetry: () -> Unit, onExit: () -> Unit) {
    NoticeWindow(
        GameColors.Badge, DrawScope::warningIcon, R.string.load_failed_title, R.string.load_failed_text,
        R.string.load_failed_retry, onRetry, R.string.load_failed_back, onExit,
    )
}

/** Asked before the letters of a puzzle are deleted (approved "Baştan başla?" design). */
@Composable
fun RestartWindow(onKeep: () -> Unit, onRestart: () -> Unit) {
    BackHandler(onBack = onKeep)
    NoticeWindow(
        GameColors.Accent, DrawScope::restartIcon, R.string.restart_title, R.string.restart_text,
        R.string.restart_keep, onKeep, R.string.restart_confirm, onRestart,
    )
}

/** A white window with one golden button and a quieter second choice below it. */
@Composable
private fun NoticeWindow(
    tile: Color,
    icon: DrawScope.() -> Unit,
    @StringRes title: Int,
    @StringRes text: Int,
    @StringRes button: Int,
    onButton: () -> Unit,
    @StringRes link: Int,
    onLink: () -> Unit,
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color(0x9E061860)).clickable(remember { MutableInteractionSource() }, indication = null) {},
        Alignment.Center,
    ) {
        val u = DesignUnits.fit(maxWidth, maxHeight * (DesignUnits.HEIGHT / 1100f))
        val shape = RoundedCornerShape(u(72))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(u(940))
                .shadow(u(36), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
                .background(CityColors.WhiteLip, shape)
                .padding(bottom = u(18))
                .background(Color.White, shape)
                .padding(horizontal = u(60), vertical = u(60)),
        ) {
            Box(Modifier.size(u(200)).background(tile, RoundedCornerShape(u(56))), Alignment.Center) {
                Canvas(Modifier.size(u(112)), icon)
            }
            CityText(stringResource(title), u(84), CityColors.Ink, Modifier.padding(top = u(30)), TextAlign.Center)
            BasicText(
                stringResource(text),
                Modifier.padding(top = u(16), bottom = u(46)),
                TextStyle(Color(0xFF4A68B0), with(LocalDensity.current) { u(46).toSp() }, FontWeight.Medium, textAlign = TextAlign.Center),
            )
            CityButton(stringResource(button).uppercaseFor(), u, onButton, Modifier.size(u(820), u(152)), titleSize = 66)
            Box(
                Modifier.padding(top = u(26)).height(u(120)).clickable(role = Role.Button, onClick = onLink).padding(horizontal = u(60)),
                Alignment.Center,
            ) { CityText(stringResource(link), u(50), GameColors.Accent, align = TextAlign.Center, weight = FontWeight.Bold) }
        }
    }
}

private fun DrawScope.warningIcon() {
    val w = size.width
    drawCircle(Color.White, w * 0.44f, style = Stroke(w * 0.1f))
    drawLine(Color.White, Offset(w / 2, w * 0.27f), Offset(w / 2, w * 0.53f), w * 0.11f, StrokeCap.Round)
    drawCircle(Color.White, w * 0.06f, Offset(w / 2, w * 0.72f))
}

/** An arrow going back round to its start. */
internal fun DrawScope.restartIcon() {
    val w = size.width
    val line = Stroke(w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawArc(Color.White, -140f, 300f, false, Offset(w * 0.16f, w * 0.18f), Size(w * 0.68f, w * 0.68f), style = line)
    drawPath(
        Path().apply {
            moveTo(w * 0.2f, w * 0.1f)
            lineTo(w * 0.2f, w * 0.32f)
            lineTo(w * 0.42f, w * 0.32f)
        },
        Color.White, style = line,
    )
}
