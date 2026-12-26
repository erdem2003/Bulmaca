package com.crosspaw.app.presentation.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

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
