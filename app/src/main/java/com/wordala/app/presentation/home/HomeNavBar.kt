package com.wordala.app.presentation.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.wordala.app.R
import kotlin.math.roundToInt

/** Tabs of the home navigation bar, left to right. */
enum class HomeTab(@DrawableRes val icon: Int, @StringRes val label: Int) {
    MAP(R.drawable.nav_icon_map, R.string.nav_map),
    EVENTS(R.drawable.nav_icon_events, R.string.nav_events),
    SHOP(R.drawable.nav_icon_shop, R.string.nav_shop),
}

/**
 * Geometry and colors of the navigation bar, from the user's "nihai" navbar design
 * (Figma 03 · Ana Ekran, node 93:46). Lengths are in base-image units: the bar image
 * ([BASE_WIDTH] × [BASE_HEIGHT]) is drawn at full screen width.
 */
object NavBarConfig {
    const val BASE_WIDTH = 2486f
    const val BASE_HEIGHT = 488f

    /** How far the icons rise above the top edge of the bar. */
    const val ICON_OVERHANG = 230f
    const val ICON_HEIGHT = 470f
    const val ICON_SELECTED_SCALE = 1.14f

    /** Section edges along the bar, as fractions of its width (the separators in the image). */
    val SectionEdges = listOf(0f, 0.338f, 0.664f, 1f)

    /** Label baseline area: vertical center and text size. */
    const val LABEL_CENTER_Y = 368f
    const val LABEL_SIZE = 96f
    const val LABEL_OUTLINE = 14f
    const val LABEL_MIN_SCALE = 0.6f
    const val LABEL_SIDE_PADDING = 40f

    /** Selected tab highlight, painted only where the bar image has pixels. */
    val HighlightTop = Color(0xFFFFE95C)
    val HighlightBottom = Color(0xFFFFC21F)
    val HighlightRim = Color(0xFFE5A417)
    const val HIGHLIGHT_RIM_HEIGHT = 22f

    val LabelFill = Color(0xFFF8EBB8)
    val LabelOutline = Color(0xFF4A2490)
    val LabelSelectedFill = Color(0xFF6A3A12)
    val LabelSelectedOutline = Color(0xFFFFF4C2)

    /** Fills the area behind the system navigation bar, matching the bar's bottom edge. */
    val InsetBackground = Color(0xFF6D3BC6)
}

/**
 * Bottom navigation bar: the purple base image, one highlighted (yellow) section for the
 * selected tab, icons that rise above the bar and outlined labels.
 */
@Composable
fun HomeNavBar(
    selected: HomeTab,
    onSelect: (HomeTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val base = ImageBitmap.imageResource(R.drawable.nav_bar_base)
    Column(modifier = modifier.background(Color.Transparent)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val unit: Dp = maxWidth / NavBarConfig.BASE_WIDTH
            val barHeight = unit * NavBarConfig.BASE_HEIGHT
            val totalHeight = barHeight + unit * NavBarConfig.ICON_OVERHANG
            Box(modifier = Modifier.fillMaxWidth().height(totalHeight)) {
                BarBase(
                    base = base,
                    selected = selected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .align(Alignment.BottomCenter),
                )
                Row(modifier = Modifier.fillMaxSize().selectableGroup()) {
                    HomeTab.entries.forEach { tab ->
                        val i = tab.ordinal
                        val weight = NavBarConfig.SectionEdges[i + 1] - NavBarConfig.SectionEdges[i]
                        NavItem(
                            tab = tab,
                            isSelected = tab == selected,
                            unit = unit,
                            onClick = { onSelect(tab) },
                            modifier = Modifier.weight(weight).fillMaxHeight(),
                        )
                    }
                }
            }
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavBarConfig.InsetBackground)
                .navigationBarsPadding(),
        )
    }
}

@Composable
private fun BarBase(base: ImageBitmap, selected: HomeTab, modifier: Modifier = Modifier) {
    val edges = NavBarConfig.SectionEdges
    val left by animateFloatAsState(edges[selected.ordinal], spring(stiffness = 500f), label = "highlightLeft")
    val right by animateFloatAsState(edges[selected.ordinal + 1], spring(stiffness = 500f), label = "highlightRight")
    Canvas(modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
        drawImage(
            image = base,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        )
        val x = left * size.width
        val w = (right - left) * size.width
        drawRect(
            brush = Brush.verticalGradient(listOf(NavBarConfig.HighlightTop, NavBarConfig.HighlightBottom)),
            topLeft = Offset(x, 0f),
            size = Size(w, size.height),
            blendMode = BlendMode.SrcAtop,
        )
        drawRect(
            color = NavBarConfig.HighlightRim,
            topLeft = Offset(x, 0f),
            size = Size(w, size.height / NavBarConfig.BASE_HEIGHT * NavBarConfig.HIGHLIGHT_RIM_HEIGHT),
            blendMode = BlendMode.SrcAtop,
        )
    }
}

@Composable
private fun NavItem(
    tab: HomeTab,
    isSelected: Boolean,
    unit: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) NavBarConfig.ICON_SELECTED_SCALE else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 400f),
        label = "iconScale",
    )
    val fill by animateColorAsState(if (isSelected) NavBarConfig.LabelSelectedFill else NavBarConfig.LabelFill, label = "labelFill")
    val outline by animateColorAsState(if (isSelected) NavBarConfig.LabelSelectedOutline else NavBarConfig.LabelOutline, label = "labelOutline")
    val label = stringResource(tab.label)
    Box(
        modifier = modifier.selectable(
            selected = isSelected,
            onClick = onClick,
            role = Role.Tab,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ),
    ) {
        Image(
            painter = painterResource(tab.icon),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(unit * NavBarConfig.ICON_HEIGHT)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                },
        )
        val density = LocalDensity.current
        val fontSize = with(density) { (unit * NavBarConfig.LABEL_SIZE).toSp() }
        val minFontSize = fontSize * NavBarConfig.LABEL_MIN_SCALE
        val outlineWidth = with(density) { (unit * NavBarConfig.LABEL_OUTLINE).toPx() }
        val labelTop = unit * (NavBarConfig.ICON_OVERHANG + NavBarConfig.LABEL_CENTER_Y) - (unit * NavBarConfig.LABEL_SIZE * 0.7f)
        val style = TextStyle(fontSize = fontSize, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        // Long translations (e.g. French "ÉVÉNEMENTS") shrink to fit the section instead of wrapping.
        val autoSize = TextAutoSize.StepBased(minFontSize = minFontSize, maxFontSize = fontSize)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = labelTop)
                .padding(horizontal = unit * NavBarConfig.LABEL_SIDE_PADDING),
        ) {
            BasicText(
                text = label,
                style = style.copy(color = outline, drawStyle = Stroke(width = outlineWidth)),
                maxLines = 1,
                softWrap = false,
                autoSize = autoSize,
                modifier = Modifier.fillMaxWidth(),
            )
            BasicText(
                text = label,
                style = style.copy(color = fill),
                maxLines = 1,
                softWrap = false,
                autoSize = autoSize,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
