package com.crosspaw.app.presentation.home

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crosspaw.app.R
import kotlin.math.roundToInt

/** Tabs of the home navigation bar, left to right. */
enum class HomeTab(@DrawableRes val icon: Int, @StringRes val label: Int) {
    MAP(R.drawable.nav_icon_map, R.string.nav_map),
    EVENTS(R.drawable.nav_icon_events, R.string.nav_events),
    SHOP(R.drawable.nav_icon_shop, R.string.nav_shop),
}

/**
 * Sizes and colors of the navigation bar, from the user's "nihai" navbar design
 * (Figma 03 · Ana Ekran, node 93:46). Heights are fixed in dp (common mobile game range,
 * ~88 dp in total) so the bar does not grow with screen width.
 */
object NavBarConfig {
    val BarHeight: Dp = 66.dp
    val IconSize: Dp = 60.dp
    val IconSelectedScale = 1.15f

    /** How far the icons rise above the top edge of the bar. */
    val IconOverhang: Dp = 22.dp

    /** Vertical center of the label, measured from the top of the bar. */
    val LabelCenter: Dp = 48.dp
    val LabelSize = 15.sp
    const val LABEL_MIN_SCALE = 0.65f
    val LabelOutline: Dp = 3.dp
    val LabelSidePadding: Dp = 6.dp

    /** Bar image (nav_bar_base) geometry in its own pixels. */
    const val IMAGE_WIDTH = 1440f
    const val IMAGE_HEIGHT = 283f

    /** Left and right parts kept unstretched so the rounded corners keep their shape. */
    const val IMAGE_CAP = 100f

    /** Section edges along the image (the separators), in image pixels. */
    val ImageSectionEdges = listOf(0f, 487f, 956f, IMAGE_WIDTH)

    /** Selected tab highlight, painted only where the bar image has pixels. */
    val HighlightTop = Color(0xFFFFE95C)
    val HighlightBottom = Color(0xFFFFC21F)
    val HighlightRim = Color(0xFFE5A417)
    val HighlightRimHeight: Dp = 3.dp

    val LabelFill = Color(0xFFF8EBB8)
    val LabelOutlineColor = Color(0xFF4A2490)
    val LabelSelectedFill = Color(0xFF6A3A12)
    val LabelSelectedOutline = Color(0xFFFFF4C2)

    /** Fills the area behind the system navigation bar, matching the bar's bottom edge. */
    val InsetBackground = Color(0xFF6D3BC6)
}

/**
 * Maps an x position in the bar image to an x position on screen when the image is drawn
 * [height] tall and [width] wide: the caps scale uniformly, the middle stretches.
 */
private fun mapImageX(x: Float, width: Float, height: Float): Float {
    val scale = height / NavBarConfig.IMAGE_HEIGHT
    val cap = NavBarConfig.IMAGE_CAP
    val capOut = cap * scale
    val middleIn = NavBarConfig.IMAGE_WIDTH - 2 * cap
    val middleOut = width - 2 * capOut
    return when {
        x <= cap -> x * scale
        x >= NavBarConfig.IMAGE_WIDTH - cap -> width - (NavBarConfig.IMAGE_WIDTH - x) * scale
        else -> capOut + (x - cap) / middleIn * middleOut
    }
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
    val density = LocalDensity.current
    Column(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(NavBarConfig.BarHeight + NavBarConfig.IconOverhang),
        ) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { NavBarConfig.BarHeight.toPx() }
            val edgesPx = NavBarConfig.ImageSectionEdges.map { mapImageX(it, widthPx, heightPx) }
            BarBase(
                base = base,
                edgesPx = edgesPx,
                selected = selected,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(NavBarConfig.BarHeight)
                    .align(Alignment.BottomCenter),
            )
            Box(modifier = Modifier.fillMaxWidth().fillMaxHeight().selectableGroup()) {
                HomeTab.entries.forEach { tab ->
                    val left = with(density) { edgesPx[tab.ordinal].toDp() }
                    val right = with(density) { edgesPx[tab.ordinal + 1].toDp() }
                    NavItem(
                        tab = tab,
                        isSelected = tab == selected,
                        onClick = { onSelect(tab) },
                        modifier = Modifier
                            .offset(x = left)
                            .width(right - left)
                            .fillMaxHeight(),
                    )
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
private fun BarBase(
    base: ImageBitmap,
    edgesPx: List<Float>,
    selected: HomeTab,
    modifier: Modifier = Modifier,
) {
    val left by animateFloatAsState(edgesPx[selected.ordinal], spring(stiffness = 500f), label = "highlightLeft")
    val right by animateFloatAsState(edgesPx[selected.ordinal + 1], spring(stiffness = 500f), label = "highlightRight")
    val rimHeight = with(LocalDensity.current) { NavBarConfig.HighlightRimHeight.toPx() }
    Canvas(modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
        drawStretchedBar(base)
        val w = right - left
        drawRect(
            brush = Brush.verticalGradient(listOf(NavBarConfig.HighlightTop, NavBarConfig.HighlightBottom)),
            topLeft = Offset(left, 0f),
            size = Size(w, size.height),
            blendMode = BlendMode.SrcAtop,
        )
        drawRect(
            color = NavBarConfig.HighlightRim,
            topLeft = Offset(left, 0f),
            size = Size(w, rimHeight),
            blendMode = BlendMode.SrcAtop,
        )
    }
}

/** Draws the bar image in three slices: unstretched caps, horizontally stretched middle. */
private fun DrawScope.drawStretchedBar(base: ImageBitmap) {
    val srcW = base.width
    val srcH = base.height
    val cap = (NavBarConfig.IMAGE_CAP * srcW / NavBarConfig.IMAGE_WIDTH).roundToInt()
    val h = size.height.roundToInt()
    val w = size.width.roundToInt()
    val capOut = (cap * size.height / srcH).roundToInt()
    drawImage(base, IntOffset(0, 0), IntSize(cap, srcH), IntOffset(0, 0), IntSize(capOut, h))
    drawImage(base, IntOffset(cap, 0), IntSize(srcW - 2 * cap, srcH), IntOffset(capOut, 0), IntSize(w - 2 * capOut, h))
    drawImage(base, IntOffset(srcW - cap, 0), IntSize(cap, srcH), IntOffset(w - capOut, 0), IntSize(capOut, h))
}

@Composable
private fun NavItem(
    tab: HomeTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) NavBarConfig.IconSelectedScale else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 400f),
        label = "iconScale",
    )
    val fill by animateColorAsState(if (isSelected) NavBarConfig.LabelSelectedFill else NavBarConfig.LabelFill, label = "labelFill")
    val outline by animateColorAsState(if (isSelected) NavBarConfig.LabelSelectedOutline else NavBarConfig.LabelOutlineColor, label = "labelOutline")
    val label = stringResource(tab.label)
    val density = LocalDensity.current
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
                .size(NavBarConfig.IconSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
        )
        val outlineWidth = with(density) { NavBarConfig.LabelOutline.toPx() }
        val labelHeight = with(density) { NavBarConfig.LabelSize.toDp() } * 1.2f
        val labelTop = NavBarConfig.IconOverhang + NavBarConfig.LabelCenter - labelHeight / 2
        val style = TextStyle(
            fontSize = NavBarConfig.LabelSize,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
        )
        // Long translations (e.g. French "ÉVÉNEMENTS") shrink to fit the section instead of wrapping.
        val autoSize = TextAutoSize.StepBased(
            minFontSize = NavBarConfig.LabelSize * NavBarConfig.LABEL_MIN_SCALE,
            maxFontSize = NavBarConfig.LabelSize,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = labelTop)
                .padding(horizontal = NavBarConfig.LabelSidePadding),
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
