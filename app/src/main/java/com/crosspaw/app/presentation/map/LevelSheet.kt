package com.crosspaw.app.presentation.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crosspaw.app.R
import com.crosspaw.app.domain.model.MapProgress
import com.crosspaw.app.presentation.common.Star

private val Dim = Color(0x730F0828)
private val SheetTop = Color(0xFF8C67F0)
private val SheetBottom = Color(0xFF5E36C9)
private val Subtitle = Color(0xFFE8E0FF)
private val PlayTop = Color(0xFF7EE08A)
private val PlayBottom = Color(0xFF2FAE4B)
private val PlayLip = Color(0xFF1F7D35)

/** Window shown when an unlocked level is tapped: level, world, best result and the play button. */
@Composable
fun LevelSheet(level: Int, stars: Int, onPlay: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onDismiss)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize().background(Dim).plainClickable(onDismiss),
    ) {
        val shape = RoundedCornerShape(26.dp)
        Box(
            Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(SheetTop, SheetBottom)), shape)
                .border(4.dp, Color.White, shape)
                .plainClickable {},
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                Text(
                    text = stringResource(R.string.map_level_title, level),
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = stringResource(MapWorld.entries[MapProgress.worldOf(level)].title),
                    color = Subtitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(MapProgress.MAX_STARS) { Star(earned = it < stars, size = 42.dp) }
                }
                Spacer(Modifier.height(16.dp))
                PlayButton(stringResource(if (stars > 0) R.string.map_replay else R.string.map_play), onPlay)
            }
            val close = stringResource(R.string.close)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(48.dp)
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .semantics { contentDescription = close },
            ) {
                Text("✕", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

/** Green button with a white rim, as on the level window. */
@Composable
internal fun PlayButton(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Text(
        text = text,
        color = Color.White,
        fontSize = 22.sp,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .drawBehind { drawRoundRect(PlayLip, Offset(0f, 4.dp.toPx()), cornerRadius = CornerRadius(18.dp.toPx())) }
            .background(Brush.verticalGradient(listOf(PlayTop, PlayBottom)), shape)
            .border(3.dp, Color.White, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 40.dp, vertical = 11.dp),
    )
}

@Composable
private fun Modifier.plainClickable(onClick: () -> Unit): Modifier =
    clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
