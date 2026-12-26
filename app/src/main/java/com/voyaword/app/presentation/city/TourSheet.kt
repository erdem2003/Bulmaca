package com.voyaword.app.presentation.city

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.voyaword.app.R
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.Tour

private val Scrim = Color(0xB3021C6B)
private val SelectedFill = Color(0xFFFFF4CC)
private val SelectedEdge = Color(0xFFFFC31A)
private val SelectedLip = Color(0xFFF0A000)
private val BlueLip = Color(0xFF0650C4)
private val CloseFill = Color(0xFFE3EDFB)

private val Tour.title: Int
    @StringRes get() = when (this) {
        Tour.A1 -> R.string.tour_a1
        Tour.A2 -> R.string.tour_a2
        Tour.B1 -> R.string.tour_b1
        Tour.B2 -> R.string.tour_b2
        Tour.C1 -> R.string.tour_c1
        Tour.C2 -> R.string.tour_c2
    }

/** Sheet for changing the English level (approved "Seviyeni seç" design). Every level can be chosen. */
@Composable
fun TourSheet(
    visible: Boolean,
    selected: Tour,
    progress: Map<Tour, MapProgress>,
    u: DesignUnits,
    onSelect: (Tour) -> Unit,
    onClose: () -> Unit,
) {
    CitySheet(visible, u, Color.White, 30, onClose) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.width(u(960)).padding(bottom = u(20))) {
            CityText(stringResource(R.string.tour_choose), u(92), CityColors.Ink, Modifier.weight(1f))
            CloseButton(u, onClose)
        }
        Tour.entries.forEach { tour ->
            TourRow(tour, progress.getValue(tour), tour == selected, u) { onSelect(tour) }
        }
    }
}

/** A window that slides up from the bottom over a darkened screen. A tap beside it or back closes it. */
@Composable
fun CitySheet(
    visible: Boolean,
    u: DesignUnits,
    color: Color,
    spacing: Int,
    onClose: () -> Unit,
    onBack: () -> Unit = onClose,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(enabled = visible, onBack = onBack)
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier.fillMaxSize().background(Scrim).clearAndSetSemantics {}
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClose),
            )
        }
        AnimatedVisibility(
            visible,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(u(spacing)),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color, RoundedCornerShape(topStart = u(90), topEnd = u(90)))
                    // Keeps taps between the rows from closing the sheet.
                    .clickable(remember { MutableInteractionSource() }, indication = null) {}
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(top = u(50), bottom = u(50)),
                content = content,
            )
        }
    }
}

@Composable
private fun TourRow(tour: Tour, progress: MapProgress, selected: Boolean, u: DesignUnits, onClick: () -> Unit) {
    val shape = RoundedCornerShape(u(64))
    val done = progress.stars.size
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(u(36)),
        modifier = Modifier
            .size(u(960), u(216))
            .shadow(u(16), shape, ambientColor = CityColors.Shadow, spotColor = CityColors.Shadow)
            .background(CityColors.WhiteLip, shape)
            .then(
                if (selected) Modifier.background(SelectedFill, shape).border(u(10), SelectedEdge, shape)
                else Modifier.padding(bottom = u(12)).background(Color.White, shape),
            )
            .clip(shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = u(34)),
    ) {
        val tile = RoundedCornerShape(u(36))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(u(156))
                .background(if (selected) SelectedLip else BlueLip, tile)
                .padding(bottom = u(12))
                .background(if (selected) CityColors.Gold else CityColors.Icon, tile),
        ) {
            CityText(tour.name, u(80), if (selected) CityColors.Ink else Color.White, align = TextAlign.Center)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(u(12))) {
            CityText(stringResource(tour.title), u(60), CityColors.Ink)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(u(26))) {
                StarBar(done.toFloat() / progress.levelCount, u, Modifier.weight(1f))
                CityText("$done / ${progress.levelCount}", u(50), CityColors.Muted, Modifier.width(u(210)))
            }
        }
    }
}

@Composable
private fun CloseButton(u: DesignUnits, onClose: () -> Unit) {
    WhitePlate(stringResource(R.string.tour_close), u, Modifier.size(u(128)), onClose) {
        Box(Modifier.fillMaxSize().background(CloseFill), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(u(44))) {
                val w = size.width
                val stroke = w * 0.24f
                drawLine(CityColors.Icon, Offset.Zero, Offset(w, w), stroke, StrokeCap.Round)
                drawLine(CityColors.Icon, Offset(w, 0f), Offset(0f, w), stroke, StrokeCap.Round)
            }
        }
    }
}
