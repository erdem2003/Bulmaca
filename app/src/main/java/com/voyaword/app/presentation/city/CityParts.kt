package com.voyaword.app.presentation.city

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min

/** Colors of the city card and flight screens (approved "Şehir kartları" design). */
object CityColors {
    val Ink = Color(0xFF0A2F9E)
    val Muted = Color(0xFF3A5FB5)
    val Blue = Color(0xFF0B57E0)
    val Icon = Color(0xFF0A6CF5)
    val WhiteLip = Color(0xFFB9D8FB)
    val Track = Color(0xFFCFE2FB)
    val Gold = Color(0xFFFFD21F)
    val GoldTop = Color(0xFFFFE75A)
    val GoldBottom = Color(0xFFFFC210)
    val GoldLip = Color(0xFFD98200)
    val Stamp = Color(0xFFD6283C)
    val Shadow = Color(0xFF02206E)
}

/**
 * How far the lower part of a screen moves up so that its button, ending [bottomGap] above the
 * screen edge, stays clear of the system navigation buttons. Limited to the free space of the design.
 */
@Composable
fun navigationLift(bottomGap: Dp, u: DesignUnits): Dp {
    val bar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return (bar + u(12) - bottomGap).coerceIn(0.dp, u(120))
}

/** The design is 1080 x 2400 units; this turns units into dp for the current screen. */
class DesignUnits(private val unit: Dp) {
    operator fun invoke(units: Number): Dp = unit * units.toFloat()

    companion object {
        const val WIDTH = 1080f
        const val HEIGHT = 2400f

        /** The largest scale at which the whole design fits. */
        fun fit(width: Dp, height: Dp) = DesignUnits(min(width / WIDTH, height / HEIGHT))
    }
}

/**
 * One line of heavy lettering that shrinks to fit. Sized in dp like the artwork around it, so it
 * does not outgrow its place with the system font scale.
 */
@Composable
fun CityText(
    text: String,
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
    weight: FontWeight = FontWeight.Black,
) {
    val max = with(LocalDensity.current) { size.toSp() }
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(color = color, fontWeight = weight, textAlign = align),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = remember(max) { TextAutoSize.StepBased(minFontSize = max * 0.5f, maxFontSize = max, stepSize = max * 0.05f) },
    )
}

/** The wide main button: golden, or white when it is a secondary action. */
@Composable
fun CityButton(
    title: String,
    u: DesignUnits,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    secondary: Boolean = false,
    titleSize: Int = if (secondary) 66 else 100,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .offset(y = if (pressed) u(12) else 0.dp)
            .drawBehind {
                val radius = CornerRadius(u(64).toPx())
                val lip = u(if (pressed) 10 else 22).toPx()
                if (secondary) {
                    drawRoundRect(CityColors.WhiteLip, Offset(0f, lip), size, radius)
                    drawRoundRect(Color.White, cornerRadius = radius)
                } else {
                    drawRoundRect(CityColors.GoldLip, Offset(0f, lip), size, radius)
                    drawRoundRect(Color(0xFFFFF3A6), cornerRadius = radius)
                    drawRoundRect(
                        Brush.verticalGradient(listOf(CityColors.GoldTop, CityColors.Gold, CityColors.GoldBottom)),
                        Offset(0f, u(10).toPx()), Size(size.width, size.height - u(10).toPx()), radius,
                    )
                }
            }
            .padding(horizontal = u(40)),
    ) {
        CityText(title, u(titleSize), CityColors.Ink, align = TextAlign.Center)
        if (subtitle != null) CityText(subtitle, u(46), CityColors.Ink, align = TextAlign.Center)
    }
}

/** White raised plate of the top bar and card buttons. */
@Composable
fun WhitePlate(
    description: String,
    u: DesignUnits,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(u(48))
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .shadow(u(20), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
            .background(CityColors.WhiteLip, shape)
            .padding(bottom = u(10))
            .background(Color.White, shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) { content() }
}

/** The round red passport stamp of a finished city. */
@Composable
fun CityStamp(name: String, size: Dp, modifier: Modifier = Modifier) {
    val unit = size / 100
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .size(size)
            .rotate(STAMP_TILT)
            .background(Color.White.copy(alpha = 0.95f), CircleShape)
            .drawBehind {
                val w = this.size.width
                drawCircle(CityColors.Stamp, w * 0.48f, style = Stroke(w * 0.04f))
                drawCircle(CityColors.Stamp, w * 0.42f, style = Stroke(w * 0.014f))
            }
            .padding(horizontal = unit * 12),
    ) {
        Canvas(Modifier.size(unit * 26)) { drawCheck(CityColors.Stamp) }
        CityText(name.uppercaseFor(), unit * 15, CityColors.Stamp, align = TextAlign.Center)
        CityText("10 / 10", unit * 10, CityColors.Stamp, align = TextAlign.Center)
    }
}

private const val STAMP_TILT = -14f

internal fun DrawScope.drawCheck(color: Color) {
    val w = size.width
    val path = Path().apply {
        moveTo(w * 0.17f, w * 0.5f)
        lineTo(w * 0.42f, w * 0.75f)
        lineTo(w * 0.83f, w * 0.25f)
    }
    drawPath(path, color, style = Stroke(w * 0.19f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
internal fun LockIcon(size: Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width / 24
        val path = Path().apply {
            moveTo(7 * s, 12 * s)
            lineTo(7 * s, 8 * s)
            arcTo(Rect(7 * s, 3 * s, 17 * s, 13 * s), 180f, 180f, false)
            lineTo(17 * s, 12 * s)
        }
        drawPath(path, color, style = Stroke(3 * s))
        drawRoundRect(color, Offset(4 * s, 10.5f * s), Size(16 * s, 11 * s), CornerRadius(3 * s))
    }
}

@Composable
internal fun GlobeIcon(size: Dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width / 24
        val line = Stroke(2.2f * s)
        drawCircle(CityColors.Icon, 10 * s, style = line)
        drawOval(CityColors.Icon, Offset(8 * s, 2 * s), Size(8 * s, 20 * s), style = line)
        drawLine(CityColors.Icon, Offset(2 * s, 12 * s), Offset(22 * s, 12 * s), 2.2f * s)
    }
}

@Composable
internal fun ChevronIcon(size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val path = Path().apply {
            moveTo(w * 0.15f, w * 0.35f)
            lineTo(w * 0.5f, w * 0.68f)
            lineTo(w * 0.85f, w * 0.35f)
        }
        drawPath(path, CityColors.Icon, style = Stroke(w * 0.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
