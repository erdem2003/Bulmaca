package com.voyaword.app.presentation.settings

import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.voyaword.app.R
import com.voyaword.app.core.locale.AppLanguage
import com.voyaword.app.domain.model.GameSettings
import com.voyaword.app.presentation.city.CityColors
import com.voyaword.app.presentation.city.CitySheet
import com.voyaword.app.presentation.city.CityText
import com.voyaword.app.presentation.city.DesignUnits
import com.voyaword.app.presentation.city.drawCheck
import com.voyaword.app.presentation.game.components.ChevronSide
import com.voyaword.app.presentation.game.components.KeyboardStyle
import com.voyaword.app.presentation.game.restartIcon

private val Sheet = Color(0xFFF3F8FF)
private val Muted = Color(0xFF4A68B0)
private val PlateLip = Color(0xFFD6E5FB)
private val Divider = Color(0xFFE6EFFC)
private val Button = Color(0xFFDFECFF)
private val ButtonLip = Color(0xFFBCD4F8)
private val Accent = Color(0xFF0B6CF5)
private val SwitchOff = Color(0xFFB7C6E2)
private val IconTile = Brush.verticalGradient(listOf(Color(0xFF3C94FF), Color(0xFF0B5CE6)))
private val Chosen = Color(0xFFFFC91F)
private val NotChosen = Color(0xFFCFE0F8)
private val LightPreview = Brush.verticalGradient(listOf(Color(0xFFE6EFFD), Color(0xFFE6EFFD)))
private val GlassPreview = Brush.verticalGradient(listOf(Color(0xFF2F7BEA), Color(0xFF0B4FD6)))

/** Width of everything inside the window, in design units. */
private const val CONTENT = 968

/** Public page with the privacy policy; Google Play asks for a link to it inside the app too. */
private const val PRIVACY_POLICY = "https://erdem2003.github.io/voyaword-privacy/"

private enum class Page { MAIN, LANGUAGE, ABOUT }

/** Sources that must be named, with what they were used for. The names are not translated. */
private val Credits = listOf(
    R.string.about_pictures to "Designed by Freepik",
    R.string.about_words to "CEFR-J Wordlist 1.5",
    R.string.about_map to "Natural Earth",
)

/**
 * Settings window (approved "Ayarlar" design), opened by the gear of the city cards and of the
 * puzzle. Every change counts at once and is passed to [onChange]; the language rebuilds the
 * screen, after which the window is still open. [onRestart] adds a row that empties the puzzle.
 */
@Composable
fun SettingsSheet(visible: Boolean, settings: GameSettings, onChange: (GameSettings) -> Unit, u: DesignUnits, onClose: () -> Unit, onRestart: (() -> Unit)? = null) {
    var page by rememberSaveable { mutableStateOf(Page.MAIN) }
    val close = {
        page = Page.MAIN
        onClose()
    }
    CitySheet(visible, u, Sheet, spacing = 0, onClose = close, onBack = { if (page == Page.MAIN) close() else page = Page.MAIN }) {
        when (page) {
            Page.MAIN -> {
                Header(R.string.top_bar_settings, u, close)
                MainPage(settings, onChange, u, onRestart) { page = it }
            }
            Page.LANGUAGE -> {
                Header(R.string.settings_language, u, close) { page = Page.MAIN }
                LanguagePage(u)
            }
            Page.ABOUT -> {
                Header(R.string.settings_about, u, close) { page = Page.MAIN }
                AboutPage(u)
            }
        }
    }
}

@Composable
private fun Header(@StringRes title: Int, u: DesignUnits, onClose: () -> Unit, onBack: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(u(24)),
        modifier = Modifier.padding(bottom = u(40)).width(u(CONTENT)),
    ) {
        if (onBack != null) SquareButton(stringResource(R.string.settings_back), u, onBack) { ChevronSide(u(60), pointsLeft = true) }
        CityText(stringResource(title), u(80), CityColors.Ink, Modifier.weight(1f))
        SquareButton(stringResource(R.string.tour_close), u, onClose) {
            Canvas(Modifier.size(u(36))) {
                val w = size.width
                drawLine(Accent, Offset.Zero, Offset(w, w), w * 0.25f, StrokeCap.Round)
                drawLine(Accent, Offset(w, 0f), Offset(0f, w), w * 0.25f, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun SquareButton(description: String, u: DesignUnits, onClick: () -> Unit, icon: @Composable () -> Unit) {
    val shape = RoundedCornerShape(u(34))
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(u(116), u(123))
            .background(ButtonLip, shape)
            .padding(bottom = u(7))
            .background(Button, shape)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) { icon() }
}

@Composable
private fun MainPage(settings: GameSettings, onChange: (GameSettings) -> Unit, u: DesignUnits, onRestart: (() -> Unit)?, onPage: (Page) -> Unit) {
    val context = LocalContext.current
    val language = remember(context) { AppLanguage.chosen(context) ?: AppLanguage.ofPhone(context) }
    Plate(u) {
        SwitchRow(R.string.settings_music, settings.music, u, DrawScope::musicIcon) { onChange(settings.copy(music = it)) }
        Line(u)
        SwitchRow(R.string.settings_effects, settings.effects, u, DrawScope::effectsIcon) { onChange(settings.copy(effects = it)) }
    }
    CityText(
        stringResource(R.string.settings_keyboard), u(40), Muted,
        Modifier.padding(top = u(34), bottom = u(24)).width(u(CONTENT - 24)), weight = FontWeight.Bold,
    )
    Row(Modifier.width(u(CONTENT)), Arrangement.spacedBy(u(36))) {
        KeyboardCard(KeyboardStyle.LIGHT, !settings.glassKeyboard, u) { onChange(settings.copy(glassKeyboard = false)) }
        KeyboardCard(KeyboardStyle.GLASS, settings.glassKeyboard, u) { onChange(settings.copy(glassKeyboard = true)) }
    }
    Box(Modifier.height(u(44)))
    Plate(u) {
        if (onRestart != null) {
            PageRow(R.string.restart_confirm, u, DrawScope::restartIcon, onClick = onRestart)
            Line(u)
        }
        PageRow(R.string.settings_language, u, DrawScope::languageIcon, language.ownName) { onPage(Page.LANGUAGE) }
        Line(u)
        PageRow(R.string.settings_about, u, DrawScope::aboutIcon) { onPage(Page.ABOUT) }
    }
}

@Composable
private fun LanguagePage(u: DesignUnits) {
    val activity = LocalActivity.current ?: return
    val chosen = remember(activity) { AppLanguage.chosen(activity) }
    val phone = remember(activity) { AppLanguage.ofPhone(activity) }
    Plate(u) {
        LanguageRow(stringResource(R.string.settings_language_phone), chosen == null, u, stringResource(R.string.settings_language_now, phone.ownName)) {
            AppLanguage.choose(activity, null)
        }
        AppLanguage.entries.forEach { language ->
            Line(u)
            LanguageRow(language.ownName, chosen == language, u) { AppLanguage.choose(activity, language) }
        }
    }
}

@Composable
private fun AboutPage(u: DesignUnits) {
    val context = LocalContext.current
    val links = LocalUriHandler.current
    val version = remember(context) { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(u(36)),
        modifier = Modifier.padding(bottom = u(44)).width(u(CONTENT - 16)),
    ) {
        AppIcon(u)
        Column(Modifier.weight(1f)) {
            CityText(stringResource(R.string.app_name), u(76), CityColors.Ink)
            CityText(stringResource(R.string.about_version, version), u(40), Muted, weight = FontWeight.Medium)
        }
    }
    Plate(u) {
        Credits.forEachIndexed { i, (use, source) ->
            if (i > 0) Line(u)
            Column(Modifier.fillMaxWidth().height(u(150)).semantics(mergeDescendants = true) {}, Arrangement.Center) {
                CityText(stringResource(use), u(52), CityColors.Ink)
                CityText(source, u(36), Muted, weight = FontWeight.Medium)
            }
        }
        Line(u)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            // A phone without a browser throws here; the row then does nothing.
            modifier = Modifier.fillMaxWidth().height(u(150)).clickable(role = Role.Button) { runCatching { links.openUri(PRIVACY_POLICY) } },
        ) {
            CityText(stringResource(R.string.about_privacy), u(52), CityColors.Ink, Modifier.weight(1f))
            ChevronSide(u(48), pointsLeft = false)
        }
    }
}

/** The launcher icon, put together from its two layers. */
@Composable
private fun AppIcon(u: DesignUnits) {
    Box(Modifier.size(u(190)).clip(RoundedCornerShape(u(44)))) {
        // Launcher layers are larger than what the launcher shows: 108 of which 72 are visible.
        val layer = Modifier.align(Alignment.Center).requiredSize(u(285))
        Image(painterResource(R.mipmap.ic_launcher_background), null, layer)
        Image(painterResource(R.mipmap.ic_launcher_foreground), null, layer)
    }
}

@Composable
private fun Plate(u: DesignUnits, rows: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(u(44))
    Column(
        Modifier
            .width(u(CONTENT))
            .background(PlateLip, shape)
            .padding(bottom = u(8))
            .background(Color.White, shape)
            .clip(shape)
            .padding(horizontal = u(40)),
        content = rows,
    )
}

@Composable
private fun Line(u: DesignUnits) = Box(Modifier.fillMaxWidth().height(u(4)).background(Divider))

@Composable
private fun SettingRow(
    @StringRes title: Int, u: DesignUnits, icon: DrawScope.() -> Unit, modifier: Modifier, end: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(u(30)),
        modifier = modifier.fillMaxWidth().height(u(148)),
    ) {
        Box(Modifier.size(u(88)).background(IconTile, RoundedCornerShape(u(26))), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(u(60))) { icon() }
        }
        CityText(stringResource(title), u(52), CityColors.Ink, Modifier.weight(1f))
        end()
    }
}

@Composable
private fun SwitchRow(@StringRes title: Int, on: Boolean, u: DesignUnits, icon: DrawScope.() -> Unit, onChange: (Boolean) -> Unit) {
    val position = animateFloatAsState(if (on) 1f else 0f, label = "switch")
    SettingRow(title, u, icon, Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange)) {
        Canvas(Modifier.size(u(156), u(88))) {
            val p = position.value
            drawRoundRect(lerp(SwitchOff, Accent, p), cornerRadius = CornerRadius(size.height / 2))
            val r = size.height / 2
            drawCircle(Color.White, r * 0.82f, Offset(r + (size.width - 2 * r) * p, r))
        }
    }
}

@Composable
private fun PageRow(@StringRes title: Int, u: DesignUnits, icon: DrawScope.() -> Unit, value: String? = null, onClick: () -> Unit) {
    SettingRow(title, u, icon, Modifier.clickable(role = Role.Button, onClick = onClick)) {
        if (value != null) CityText(value, u(44), Muted, weight = FontWeight.Bold)
        ChevronSide(u(48), pointsLeft = false)
    }
}

@Composable
private fun LanguageRow(name: String, chosen: Boolean, u: DesignUnits, note: String? = null, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(u(142)).selectable(chosen, role = Role.RadioButton, onClick = onClick),
    ) {
        Column(Modifier.weight(1f)) {
            CityText(name, u(52), if (chosen) Accent else CityColors.Ink)
            if (note != null) CityText(note, u(36), Muted, weight = FontWeight.Medium)
        }
        if (chosen) CheckMark(u)
    }
}

@Composable
private fun CheckMark(u: DesignUnits, modifier: Modifier = Modifier) {
    Box(modifier.size(u(72)).background(Chosen, CircleShape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(u(38))) { drawCheck(CityColors.Ink) }
    }
}

@Composable
private fun RowScope.KeyboardCard(style: KeyboardStyle, chosen: Boolean, u: DesignUnits, onClick: () -> Unit) {
    val glass = style == KeyboardStyle.GLASS
    val shape = RoundedCornerShape(u(38))
    Box(Modifier.weight(1f)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(u(14)),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, shape)
                .border(u(if (chosen) 10 else 4), if (chosen) Chosen else NotChosen, shape)
                .clip(shape)
                .selectable(chosen, role = Role.RadioButton, onClick = onClick)
                .padding(u(22)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(u(12), Alignment.CenterVertically),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(u(228))
                    .background(if (glass) GlassPreview else LightPreview, RoundedCornerShape(u(26)))
                    .clearAndSetSemantics {},
            ) {
                PreviewKeys("QWERT", style, u)
                PreviewKeys("ASDF", style, u)
            }
            CityText(
                stringResource(if (glass) R.string.settings_keyboard_glass else R.string.settings_keyboard_light),
                u(46), CityColors.Ink, align = TextAlign.Center,
            )
        }
        if (chosen) {
            Box(
                Modifier.align(Alignment.TopEnd).offset(u(14), u(-18)).size(u(86)).background(Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) { CheckMark(u) }
        }
    }
}

@Composable
private fun PreviewKeys(letters: String, style: KeyboardStyle, u: DesignUnits) {
    val shape = RoundedCornerShape(u(18))
    Row(horizontalArrangement = Arrangement.spacedBy(u(10))) {
        letters.forEach {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(u(60), u(80))
                    .drawBehind {
                        if (style.hasShadow) drawRoundRect(NotChosen, Offset(0f, u(5).toPx()), size, CornerRadius(u(18).toPx()))
                    }
                    .background(style.key, shape)
                    .border(u(3), style.edge, shape),
            ) { CityText(it.toString(), u(40), style.ink, align = TextAlign.Center, weight = FontWeight.Bold) }
        }
    }
}

// Row icons, drawn in a box of 24 x 24.

private fun DrawScope.musicIcon() {
    val s = size.width / 24
    val notes = Path().apply { moveTo(9 * s, 18 * s); lineTo(9 * s, 6 * s); lineTo(19 * s, 4 * s); lineTo(19 * s, 16 * s) }
    drawPath(notes, Color.White, style = Stroke(2.4f * s, join = StrokeJoin.Round))
    drawCircle(Color.White, 2.8f * s, Offset(6.6f * s, 18 * s))
    drawCircle(Color.White, 2.8f * s, Offset(16.6f * s, 16 * s))
}

private fun DrawScope.effectsIcon() {
    val s = size.width / 24
    val speaker = Path().apply {
        moveTo(4 * s, 9.5f * s); lineTo(4 * s, 14.5f * s); lineTo(7.6f * s, 14.5f * s); lineTo(13 * s, 19 * s)
        lineTo(13 * s, 5 * s); lineTo(7.6f * s, 9.5f * s); close()
    }
    drawPath(speaker, Color.White)
    val wave = Stroke(2.2f * s, cap = StrokeCap.Round)
    for (r in listOf(4f, 8f)) {
        drawArc(Color.White, -45f, 90f, false, Offset((13.2f - r) * s, (12 - r) * s), Size(2 * r * s, 2 * r * s), style = wave)
    }
}

private fun DrawScope.languageIcon() {
    val s = size.width / 24
    val line = Stroke(2 * s)
    drawCircle(Color.White, 8.6f * s, style = line)
    drawOval(Color.White, Offset(8 * s, 3.4f * s), Size(8 * s, 17.2f * s), style = line)
    drawLine(Color.White, Offset(3.6f * s, 12 * s), Offset(20.4f * s, 12 * s), 2 * s)
}

private fun DrawScope.aboutIcon() {
    val s = size.width / 24
    drawCircle(Color.White, 1.9f * s, Offset(12 * s, 6.4f * s))
    drawLine(Color.White, Offset(12 * s, 11 * s), Offset(12 * s, 18.4f * s), 3.4f * s, StrokeCap.Round)
}
