package com.crosspaw.app.presentation.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val StarTop = Color(0xFFFFF3B0)
private val StarBottom = Color(0xFFF4A21E)
private val StarEmpty = Color(0xFFE4DEFA)
private val StarOutline = Color(0xFF8A4A10)
private const val STAR_POINTS = 5
private const val STAR_INNER_RATIO = 0.5f
private const val STAR_OUTLINE_RATIO = 0.07f

/** Fill and outline of a [Star]. */
data class StarColors(val earned: List<Color>, val earnedOutline: Color, val empty: Color, val emptyOutline: Color)

private val DefaultColors = StarColors(listOf(StarTop, StarBottom), StarOutline, StarEmpty, StarOutline)

/** Golden star, or a pale one when not [earned]. */
@Composable
fun Star(earned: Boolean, size: Dp, modifier: Modifier = Modifier, colors: StarColors = DefaultColors) {
    Canvas(modifier = modifier.size(size)) {
        val outline = this.size.width * STAR_OUTLINE_RATIO
        val outer = this.size.width / 2 - outline
        val path = Path()
        repeat(STAR_POINTS * 2) { i ->
            val r = if (i % 2 == 0) outer else outer * STAR_INNER_RATIO
            val a = -PI / 2 + i * PI / STAR_POINTS
            val x = center.x + (r * cos(a)).toFloat()
            val y = center.y + (r * sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, if (earned) colors.earnedOutline else colors.emptyOutline, style = Stroke(width = outline * 2, join = StrokeJoin.Round))
        drawPath(path, Brush.verticalGradient(if (earned) colors.earned else listOf(colors.empty, colors.empty)))
    }
}
