package com.crosspaw.app.presentation.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp

/**
 * Chunky game lettering, optionally with a colored outline. The size is in dp on purpose: the
 * text sits on artwork of a fixed size, so it must not grow with the system font scale.
 * Decorative only when [decorative]; then the caller provides the accessibility label.
 */
@Composable
fun GameText(
    text: String,
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    outline: Color? = null,
    outlineWidth: Dp = Dp.Hairline,
    decorative: Boolean = true,
) {
    val density = LocalDensity.current
    val style = with(density) {
        TextStyle(
            fontSize = size.toSp(),
            lineHeight = (size * 1.15f).toSp(),
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
        )
    }
    Box(
        modifier = if (decorative) modifier.clearAndSetSemantics {} else modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (outline != null) {
            val stroke = with(density) { Stroke(width = outlineWidth.toPx(), join = StrokeJoin.Round) }
            BasicText(text = text, style = style.copy(color = outline, drawStyle = stroke))
        }
        BasicText(text = text, style = style.copy(color = color))
    }
}
