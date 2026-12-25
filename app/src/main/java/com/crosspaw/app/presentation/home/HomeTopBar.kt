package com.crosspaw.app.presentation.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.crosspaw.app.R
import com.crosspaw.app.presentation.common.GameText
import com.crosspaw.app.presentation.common.GearIcon
import com.crosspaw.app.presentation.common.RoundButton
import com.crosspaw.app.presentation.common.Star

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
        RoundButton(stringResource(R.string.top_bar_settings), onSettings) { GearIcon() }
        Counter(stars, 116.dp, stringResource(R.string.top_bar_stars, stars)) { Star(earned = true, size = 40.dp) }
        Box(contentAlignment = Alignment.CenterEnd) {
            Counter(hints, 124.dp, stringResource(R.string.top_bar_hints, hints)) { LetterTile() }
            RoundButton(stringResource(R.string.top_bar_get_hints), onGetHints, Modifier.offset(x = 10.dp)) { Plus() }
        }
    }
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
