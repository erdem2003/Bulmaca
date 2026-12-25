package com.crosspaw.app.presentation.game.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crosspaw.app.R
import com.crosspaw.app.domain.model.PuzzleWord

private val KeyboardBackground = Color(0xFFE4E8EE)
private val Key = Color.White
private val KeyPressed = Color(0xFFCFD5DF)
private val KeyShadow = Color(0xFF8F99AA)
private val KeyInk = Color(0xFF1F1A2E)
private val DeleteKey = Color(0xFFAAB3C2)
private val DeleteKeyPressed = Color(0xFF8F99AA)
private val KeyRows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
private val KeyGap = 5.dp
private val KeyHeight = 46.dp

/** The selected word's clue with buttons to step through the words. */
@Composable
fun ClueBar(word: PuzzleWord, onPrevious: () -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(GameColors.Soft, RoundedCornerShape(12.dp))
            .padding(horizontal = 2.dp),
    ) {
        ArrowButton(stringResource(R.string.game_previous_word), pointsLeft = true, onClick = onPrevious)
        val picture = word.picture
        if (picture != null) {
            Text(picture, fontSize = 22.sp, modifier = Modifier.padding(end = 6.dp))
        }
        Text(
            text = if (picture != null) stringResource(R.string.game_picture_clue) else word.clue,
            color = GameColors.Ink,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.game_letter_count, word.answer.length),
            color = GameColors.Muted,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        ArrowButton(stringResource(R.string.game_next_word), pointsLeft = false, onClick = onNext)
    }
}

@Composable
private fun ArrowButton(description: String, pointsLeft: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.size(16.dp)) {
            val x = if (pointsLeft) size.width * 0.65f else size.width * 0.35f
            val tip = if (pointsLeft) size.width * 0.3f else size.width * 0.7f
            val path = Path().apply {
                moveTo(x, size.height * 0.15f)
                lineTo(tip, size.height * 0.5f)
                lineTo(x, size.height * 0.85f)
            }
            drawPath(path, GameColors.Accent, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** "Check" and the hint button with the hint balance. */
@Composable
fun GameActions(hints: Int, onCheck: () -> Unit, onHint: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(GameColors.Accent)
                .clickable(role = Role.Button, onClick = onCheck),
        ) {
            Text(stringResource(R.string.game_check), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        val description = stringResource(R.string.game_hint_description, hints)
        Box(Modifier.size(56.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .align(Alignment.BottomStart)
                    .clip(CircleShape)
                    .background(GameColors.Soft)
                    .clickable(role = Role.Button, onClick = onHint)
                    .semantics { contentDescription = description },
            ) { BulbIcon() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp)
                    .heightIn(min = 22.dp)
                    .widthIn(min = 22.dp)
                    .background(if (hints > 0) GameColors.Accent else GameColors.Revealed, CircleShape)
                    .padding(horizontal = 5.dp),
            ) {
                Text(if (hints > 0) hints.toString() else "+", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BulbIcon() {
    Canvas(Modifier.size(26.dp)) {
        val u = size.width / 24
        val stroke = Stroke(2 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val glass = Path().apply {
            moveTo(9.4f * u, 15.8f * u)
            cubicTo(9.4f * u, 15f * u, 9f * u, 14.3f * u, 8.4f * u, 13.8f * u)
            cubicTo(4.6f * u, 10.9f * u, 6.4f * u, 3f * u, 12f * u, 3f * u)
            cubicTo(17.6f * u, 3f * u, 19.4f * u, 10.9f * u, 15.6f * u, 13.8f * u)
            cubicTo(15f * u, 14.3f * u, 14.6f * u, 15f * u, 14.6f * u, 15.8f * u)
            close()
        }
        drawPath(glass, GameColors.Accent, style = stroke)
        drawLine(GameColors.Accent, Offset(9 * u, 18.5f * u), Offset(15 * u, 18.5f * u), 2 * u, StrokeCap.Round)
        drawLine(GameColors.Accent, Offset(10 * u, 21.5f * u), Offset(14 * u, 21.5f * u), 2 * u, StrokeCap.Round)
    }
}

/** A plain phone-style A-Z keyboard; there are no Turkish letters because answers are English. */
@Composable
fun GameKeyboard(onLetter: (Char) -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(KeyboardBackground)
            .navigationBarsPadding()
            .padding(start = 3.dp, end = 3.dp, top = 6.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val key = (maxWidth - KeyGap * 9) / 10
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                KeyRows.forEachIndexed { i, row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KeyGap, Alignment.CenterHorizontally)) {
                        row.forEach { LetterKey(it, key) { onLetter(it) } }
                        if (i == KeyRows.lastIndex) DeleteKey(key * 1.8f, onDelete)
                    }
                }
            }
        }
        Spacer(Modifier.height(0.dp))
    }
}

@Composable
private fun LetterKey(letter: Char, width: Dp, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(width)
            .height(KeyHeight)
            .drawBehind { drawKey(if (pressed) KeyPressed else Key, KeyShadow) }
            .clickable(source, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Text(letter.toString(), color = KeyInk, fontSize = 21.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DeleteKey(width: Dp, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val description = stringResource(R.string.game_delete)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(width)
            .height(KeyHeight)
            .drawBehind { drawKey(if (pressed) DeleteKeyPressed else DeleteKey, Color(0xFF7D778F)) }
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.size(width = 26.dp, height = 19.dp)) {
            val u = size.width / 30
            val body = Path().apply {
                moveTo(10 * u, 2 * u); lineTo(26 * u, 2 * u); lineTo(29 * u, 5 * u); lineTo(29 * u, 17 * u)
                lineTo(26 * u, 20 * u); lineTo(10 * u, 20 * u); lineTo(1 * u, 11 * u); close()
            }
            drawPath(body, Color.White)
            drawLine(DeleteKey, Offset(14 * u, 7 * u), Offset(22 * u, 15 * u), 3 * u, StrokeCap.Round)
            drawLine(DeleteKey, Offset(22 * u, 7 * u), Offset(14 * u, 15 * u), 3 * u, StrokeCap.Round)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawKey(face: Color, shadow: Color) {
    val r = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
    drawRoundRect(shadow, topLeft = Offset(0f, 1.5.dp.toPx()), size = size, cornerRadius = r)
    drawRoundRect(face, size = Size(size.width, size.height), cornerRadius = r)
}
