package com.voyaword.app.presentation.game.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.voyaword.app.R
import com.voyaword.app.domain.model.PuzzleWord
import com.voyaword.app.presentation.city.CityColors
import com.voyaword.app.presentation.city.CityText
import com.voyaword.app.presentation.city.DesignUnits

private val KeyRows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
private const val KEY_WIDTH = 94
private const val KEY_HEIGHT = 136
private const val DELETE_WIDTH = 156
private const val KEY_GAP = 9.3f
private const val KEY_ROW_GAP = 18
private const val KEY_CORNER = 30
private const val PRESSED_SCALE = 0.94f

/** The selected word's clue with buttons to step through the words. */
@Composable
fun ClueBar(word: PuzzleWord, u: DesignUnits, onPrevious: () -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(u(44))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(u(128))
            .shadow(u(14), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
            .background(Color.White, shape),
    ) {
        ArrowButton(stringResource(R.string.game_previous_word), pointsLeft = true, u, onPrevious)
        val picture = word.picture
        if (picture != null) {
            CityText(picture, u(62), Color.Unspecified, Modifier.padding(end = u(20)))
        }
        BasicText(
            text = word.clue,
            style = TextStyle(GameColors.Ink, fontWeight = FontWeight.ExtraBold),
            autoSize = with(LocalDensity.current) { TextAutoSize.StepBased(minFontSize = u(32).toSp(), maxFontSize = u(50).toSp()) },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        CityText(
            stringResource(R.string.game_letter_count, word.answer.length), u(36), GameColors.Muted,
            Modifier.padding(start = u(12)),
        )
        ArrowButton(stringResource(R.string.game_next_word), pointsLeft = false, u, onNext)
    }
}

@Composable
private fun ArrowButton(description: String, pointsLeft: Boolean, u: DesignUnits, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxHeight()
            .width(u(118))
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) { ChevronSide(u(60), pointsLeft) }
}

/** A thick arrowhead pointing left or right. */
@Composable
fun ChevronSide(size: Dp, pointsLeft: Boolean) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        fun x(share: Float) = if (pointsLeft) w * share else w * (1 - share)
        val path = Path().apply {
            moveTo(x(0.63f), w * 0.17f)
            lineTo(x(0.3f), w * 0.5f)
            lineTo(x(0.63f), w * 0.83f)
        }
        drawPath(path, GameColors.Accent, style = Stroke(w * 0.18f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** "Check" and the hint button with the hint balance. */
@Composable
fun GameActions(hints: Int, u: DesignUnits, onCheck: () -> Unit, onHint: () -> Unit, modifier: Modifier = Modifier, hintModifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(u(36)), modifier = modifier.fillMaxWidth().height(u(128))) {
        CheckButton(u, onCheck, Modifier.weight(1f).fillMaxHeight())
        val description = stringResource(R.string.game_hint_description, hints)
        val shape = RoundedCornerShape(u(38))
        Box(
            hintModifier
                .width(u(156))
                .fillMaxHeight()
                .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onHint)
                .semantics { contentDescription = description },
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(if (hints > 0) 1f else 0.6f)
                    .shadow(u(14), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
                    .background(Color.White, shape),
            ) { CityText(BULB, u(70), Color.Unspecified, align = TextAlign.Center) }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = u(14), y = u(-20))
                    .size(u(62))
                    .background(Color.White, CircleShape)
                    .padding(u(5))
                    .background(GameColors.Badge, CircleShape),
            ) { CityText(hints.toString(), u(36), Color.White, align = TextAlign.Center) }
        }
    }
}

private const val BULB = "\uD83D\uDCA1"

@Composable
private fun CheckButton(u: DesignUnits, onClick: () -> Unit, modifier: Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val locale = LocalConfiguration.current.locales[0]
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .offset(y = if (pressed) u(6) else 0.dp)
            .drawBehind {
                val radius = CornerRadius(u(56).toPx())
                drawRoundRect(CityColors.GoldLip, Offset(0f, u(if (pressed) 3 else 9).toPx()), size, radius)
                drawRoundRect(Color(0xFFFFF3A6), cornerRadius = radius)
                val shine = u(5).toPx()
                drawRoundRect(
                    Brush.verticalGradient(listOf(CityColors.GoldTop, CityColors.Gold, CityColors.GoldBottom)),
                    Offset(0f, shine), Size(size.width, size.height - shine), radius,
                )
            }
            .padding(horizontal = u(40)),
    ) {
        CityText(stringResource(R.string.game_check).uppercase(locale), u(58), GameColors.Ink, align = TextAlign.Center)
    }
}

/**
 * A soft A-Z keyboard; there are no Turkish letters because answers are English.
 * The panel reaches under the system navigation bar.
 */
@Composable
fun GameKeyboard(u: DesignUnits, style: KeyboardStyle, onLetter: (Char) -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val bar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shape = RoundedCornerShape(topStart = u(56), topEnd = u(56))
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(u(KEY_ROW_GAP)),
        modifier = modifier
            .fillMaxWidth()
            .background(style.panel, shape)
            .padding(top = u(34), bottom = max(bar + u(16), u(60))),
    ) {
        KeyRows.forEachIndexed { i, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(u(KEY_GAP))) {
                row.forEach { letter ->
                    Key(u, KEY_WIDTH, style, style.key, onClick = { onLetter(letter) }) {
                        CityText(letter.toString(), u(60), style.ink, align = TextAlign.Center, weight = FontWeight.Medium)
                    }
                }
                if (i == KeyRows.lastIndex) {
                    val description = stringResource(R.string.game_delete)
                    Key(u, DELETE_WIDTH, style, style.deleteKey, onDelete, Modifier.semantics { contentDescription = description }) {
                        DeleteIcon(u(66), style)
                    }
                }
            }
        }
    }
}

@Composable
private fun Key(
    u: DesignUnits,
    width: Int,
    style: KeyboardStyle,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(u(KEY_CORNER))
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(u(width), u(KEY_HEIGHT))
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .scale(if (pressed) PRESSED_SCALE else 1f)
            .then(if (style.hasShadow) Modifier.shadow(u(5), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow) else Modifier)
            .drawBehind {
                val radius = u(KEY_CORNER).toPx()
                drawRoundRect(if (pressed) style.keyPressed else color, cornerRadius = CornerRadius(radius))
                val w = u(2.5f).toPx()
                drawRoundRect(style.edge, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(radius - w / 2), Stroke(w))
            },
    ) { content() }
}

@Composable
private fun DeleteIcon(size: Dp, style: KeyboardStyle) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width / 24
        val body = Path().apply {
            moveTo(9 * s, 5 * s); lineTo(20 * s, 5 * s); lineTo(21.5f * s, 6.5f * s); lineTo(21.5f * s, 17.5f * s)
            lineTo(20 * s, 19 * s); lineTo(9 * s, 19 * s); lineTo(2 * s, 12 * s); close()
        }
        drawPath(body, style.deleteInk)
        drawLine(style.deleteCross, Offset(11.7f * s, 9.2f * s), Offset(17.3f * s, 14.8f * s), 2.2f * s, StrokeCap.Round)
        drawLine(style.deleteCross, Offset(17.3f * s, 9.2f * s), Offset(11.7f * s, 14.8f * s), 2.2f * s, StrokeCap.Round)
    }
}
