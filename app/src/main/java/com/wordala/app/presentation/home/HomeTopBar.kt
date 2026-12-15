package com.wordala.app.presentation.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wordala.app.R
import com.wordala.app.presentation.common.GameText
import com.wordala.app.presentation.common.Star

private val ButtonTop = Color(0xFF9A7BF5)
private val ButtonBottom = Color(0xFF5E36C9)
private val PillColor = Color(0xF04B2BA8)
private val TileTop = Color(0xFFFFF8E8)
private val TileBottom = Color(0xFFF7DDB0)
private val TileLetter = Color(0xFF5A2FC8)
private val PlusTop = Color(0xFF7EE08A)
private val PlusBottom = Color(0xFF2FAE4B)

/** Top bar of the map: settings, total stars and hint balance with a "get hints" button. */
@Composable
fun HomeTopBar(
    stars: Int,
    hints: Int,
    onSettings: () -> Unit,
    onGetHints: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        RoundButton(stringResource(R.string.top_bar_settings), onSettings) { Gear() }
        Counter(stars, 116.dp, stringResource(R.string.top_bar_stars, stars)) { Star(earned = true, size = 40.dp) }
        Box(contentAlignment = Alignment.CenterEnd) {
            Counter(hints, 124.dp, stringResource(R.string.top_bar_hints, hints)) { LetterTile() }
            RoundButton(stringResource(R.string.top_bar_get_hints), onGetHints, Modifier.offset(x = 10.dp)) { Plus() }
        }
    }
}

@Composable
private fun RoundButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) { icon() }
}

@Composable
private fun Counter(value: Int, width: Dp, description: String, icon: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .width(width)
            .height(48.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(start = 14.dp)
                .fillMaxWidth()
                .height(34.dp)
                .background(PillColor, CircleShape)
                .border(2.5.dp, Color.White, CircleShape),
        ) { GameText(value.toString(), 18.dp, Color.White) }
        icon()
    }
}

@Composable
private fun LetterTile() {
    val shape = RoundedCornerShape(9.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .background(Brush.verticalGradient(listOf(TileTop, TileBottom)), shape)
            .border(2.5.dp, Color.White, shape),
    ) { GameText("A", 20.dp, TileLetter) }
}

@Composable
private fun Plus() {
    Canvas(
        Modifier
            .size(28.dp)
            .background(Brush.verticalGradient(listOf(PlusTop, PlusBottom)), CircleShape)
            .border(2.5.dp, Color.White, CircleShape),
    ) {
        val arm = 6.dp.toPx()
        val stroke = 3.5.dp.toPx()
        drawLine(Color.White, center - Offset(arm, 0f), center + Offset(arm, 0f), stroke)
        drawLine(Color.White, center - Offset(0f, arm), center + Offset(0f, arm), stroke)
    }
}

@Composable
private fun Gear() {
    Canvas(
        Modifier
            .size(44.dp)
            .background(Brush.verticalGradient(listOf(ButtonTop, ButtonBottom)), CircleShape)
            .border(3.dp, Color.White, CircleShape),
    ) {
        val u = 1.dp.toPx()
        repeat(8) { i ->
            rotate(i * 45f) { drawRect(Color.White, center + Offset(-2.4f * u, -11.5f * u), Size(4.8f * u, 6 * u)) }
        }
        drawCircle(Color.White, 6.2f * u, style = Stroke(4.4f * u))
    }
}
