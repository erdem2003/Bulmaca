package com.voyaword.app.presentation.game

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.voyaword.app.R
import com.voyaword.app.presentation.city.CityButton
import com.voyaword.app.presentation.city.CityColors
import com.voyaword.app.presentation.city.CityText
import com.voyaword.app.presentation.city.DesignUnits
import com.voyaword.app.presentation.city.uppercaseFor
import kotlin.math.roundToInt

private val Scrim = Color(0xB8061860)
private val Body = Color(0xFF4A68B0)
private val DotOn = Color(0xFF0B6CF5)
private val DotOff = Color(0xFFBCD4F8)

private enum class CoachStep(@StringRes val title: Int, @StringRes val text: Int) {
    READ(R.string.coach_read_title, R.string.coach_read_text),
    WRITE(R.string.coach_write_title, R.string.coach_write_text),
    STUCK(R.string.coach_stuck_title, R.string.coach_stuck_text),
}

/**
 * Three short explanations over the very first puzzle (approved "Nasıl oynanır, Tahtanın üstünde"
 * design). Each one leaves the part it talks about bright. Shown until [onDone] is called.
 *
 * @param targets the bright part of each step, in pixels of this screen: clue, keyboard, hint button.
 */
@Composable
fun Coach(targets: List<Rect>, u: DesignUnits, onDone: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val step = CoachStep.entries[index]
    fun next() {
        if (index == CoachStep.entries.lastIndex) onDone() else index++
    }
    BackHandler(onBack = onDone)
    val target = targets[index]
    Box(
        Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRect(Scrim)
            val corner = CornerRadius(u(40).toPx())
            drawRoundRect(Color.Black, target.topLeft, target.size, corner, blendMode = BlendMode.Clear)
            drawRoundRect(CityColors.Gold, target.topLeft, target.size, corner, style = Stroke(u(9).toPx()))
        }
        val shape = RoundedCornerShape(u(64))
        val gap = with(LocalDensity.current) { u(60).toPx() }
        // The navigation buttons of the phone stay free.
        val bottomSpace = with(LocalDensity.current) { u(170).toPx() }
        Column(
            Modifier
                // Below the bright part when there is room, otherwise above it.
                .layout { measurable, constraints ->
                    val card = measurable.measure(constraints.copy(minHeight = 0))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        val below = target.bottom + gap
                        val y = if (below + card.height + bottomSpace <= constraints.maxHeight) below else (target.top - gap - card.height).coerceAtLeast(0f)
                        card.place((constraints.maxWidth - card.width) / 2, y.roundToInt())
                    }
                }
                .width(u(960))
                .shadow(u(36), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
                .background(CityColors.WhiteLip, shape)
                .padding(bottom = u(14))
                .background(Color.White, shape)
                .padding(u(52)),
        ) {
            Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                CityText(stringResource(step.title), u(76), CityColors.Ink)
                BasicText(
                    stringResource(step.text),
                    Modifier.padding(top = u(12)),
                    TextStyle(Body, with(LocalDensity.current) { u(48).toSp() }, FontWeight.Medium),
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = u(40)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(Modifier.clearAndSetSemantics {}, Arrangement.spacedBy(u(16))) {
                    CoachStep.entries.forEach {
                        Box(Modifier.size(u(if (it == step) 60 else 24), u(24)).background(if (it == step) DotOn else DotOff, CircleShape))
                    }
                }
                CityButton(
                    stringResource(if (index == CoachStep.entries.lastIndex) R.string.coach_done else R.string.coach_next).uppercaseFor(),
                    u, ::next, Modifier.size(u(400), u(124)), titleSize = 56,
                )
            }
        }
    }
}
