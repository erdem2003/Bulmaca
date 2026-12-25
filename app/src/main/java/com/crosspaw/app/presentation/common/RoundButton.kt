package com.crosspaw.app.presentation.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val ButtonTop = Color(0xFF9A7BF5)
private val ButtonBottom = Color(0xFF5E36C9)

/** The purple round button of the top bars, 48 dp touch area. */
@Composable
fun RoundButton(description: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .background(Brush.verticalGradient(listOf(ButtonTop, ButtonBottom)), CircleShape)
                .border(3.dp, Color.White, CircleShape),
        ) { icon() }
    }
}

@Composable
fun GearIcon() {
    Canvas(Modifier.size(24.dp)) {
        val u = size.width / 24
        repeat(8) { i ->
            rotate(i * 45f) { drawRect(Color.White, center + Offset(-2.4f * u, -11.5f * u), Size(4.8f * u, 6 * u)) }
        }
        drawCircle(Color.White, 6.2f * u, style = Stroke(4.4f * u))
    }
}

@Composable
fun BackIcon() {
    Canvas(Modifier.size(20.dp)) {
        val u = size.width / 20
        val path = Path().apply {
            moveTo(13 * u, 3 * u)
            lineTo(6 * u, 10 * u)
            lineTo(13 * u, 17 * u)
        }
        drawPath(path, Color.White, style = Stroke(3.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
