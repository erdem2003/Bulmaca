package com.crosspaw.app.presentation.home

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crosspaw.app.R
import com.crosspaw.app.domain.model.LevelState
import com.crosspaw.app.domain.model.MapProgress
import com.crosspaw.app.WordAlaApp
import com.crosspaw.app.domain.model.SavedGame
import com.crosspaw.app.domain.repository.ProgressRepository
import com.crosspaw.app.presentation.game.GameScreen
import com.crosspaw.app.presentation.map.LevelMap
import com.crosspaw.app.presentation.map.LevelSheet
import com.crosspaw.app.presentation.map.MapWorld
import com.crosspaw.app.presentation.map.WorldOpening
import com.crosspaw.app.presentation.map.WorldOpeningConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext

/** Background of the tabs whose design is not approved yet (events, shop). */
private val EmptyTabBackground = Color(0xFF5133AF)
private val MessageBackground = Color(0xEB1E0F46)
private val StatusBarShade = Color(0xB3140A32)
private const val MESSAGE_MS = 1_800L


/**
 * Home: the level map with the top bar, and the bottom navigation bar.
 *
 * Progress, hints and an unfinished level are kept on the device ([ProgressRepository]) and
 * read once when home opens. "Play" opens the puzzle screen; solving the current level unlocks
 * the next one. [onReady] runs once the saved progress is read and home is in place.
 */
@Composable
fun HomeScreen(modifier: Modifier = Modifier, onReady: () -> Unit = {}) {
    val repository = (LocalContext.current.applicationContext as WordAlaApp).container.progress
    val saved by produceState<SavedGame?>(null) { value = repository.game.first() }
    val game = saved
    if (game == null) {
        Box(modifier.fillMaxSize().background(EmptyTabBackground))
        return
    }
    val currentOnReady by rememberUpdatedState(onReady)
    LaunchedEffect(Unit) { currentOnReady() }
    HomeContent(game, repository, modifier)
}

/**
 * Decodes the pictures home opens with, away from the main thread. While the returned drawables
 * are kept, home finds them already decoded and appears without a pause.
 */
suspend fun preloadHomePictures(context: Context): List<Drawable> = withContext(Dispatchers.IO) {
    val openWorld = (context.applicationContext as WordAlaApp).container.progress.game.first().progress.openWorld
    val worlds = MapWorld.entries.filterIndexed { index, _ -> index in openWorld - 1..openWorld + 1 }.map { it.art }
    val shared = listOf(R.drawable.nav_bar_base, R.drawable.map_cloud, R.drawable.koala_avatar) + HomeTab.entries.map { it.icon }
    (shared + worlds).mapNotNull { context.getDrawable(it) }
}

@Composable
private fun HomeContent(saved: SavedGame, repository: ProgressRepository, modifier: Modifier) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.MAP) }
    var progress by remember { mutableStateOf(saved.progress) }
    // What the map shows; lags behind progress while the clouds close over a world change.
    var shown by remember { mutableStateOf(progress) }
    var openLevel by rememberSaveable { mutableIntStateOf(0) }
    var playing by rememberSaveable { mutableIntStateOf(0) }
    var hints by remember { mutableIntStateOf(saved.hints) }
    var board by remember { mutableStateOf(saved.board) }
    LaunchedEffect(progress) { repository.saveProgress(progress) }
    LaunchedEffect(hints) { repository.saveHints(hints) }
    LaunchedEffect(board) { repository.saveBoard(board) }
    var message by remember { mutableStateOf<String?>(null) }
    val clouds = remember { Animatable(0f) }
    val listState = rememberLazyListState()
    val resources = LocalResources.current

    LaunchedEffect(progress) {
        if (progress.openWorld > shown.openWorld) {
            clouds.animateTo(1f, tween(WorldOpeningConfig.CLOSE_MS))
            shown = progress
            delay(WorldOpeningConfig.HOLD_MS)
            clouds.animateTo(0f, tween(WorldOpeningConfig.OPEN_MS))
        } else {
            shown = progress
        }
    }
    LaunchedEffect(message) {
        if (message != null) {
            delay(MESSAGE_MS)
            message = null
        }
    }

    if (playing > 0) {
        GameScreen(
            level = playing,
            hints = hints,
            savedBoard = board?.takeIf { it.levelId == playing },
            onBoardChanged = { board = it },
            onHintUsed = { hints = (hints - 1).coerceAtLeast(0) },
            onSolved = { stars ->
                progress = progress.record(playing, stars)
                board = null
                playing = 0
            },
            onExit = { playing = 0 },
            modifier = modifier,
        )
        return
    }

    Box(modifier.fillMaxSize().background(EmptyTabBackground)) {
        if (tab == HomeTab.MAP) {
            LevelMap(
                progress = shown,
                listState = listState,
                onLevelClick = { level ->
                    if (shown.stateOf(level) == LevelState.LOCKED) {
                        message = resources.getString(R.string.map_level_locked, shown.currentLevel)
                    } else {
                        openLevel = level
                    }
                },
            )
            // Keeps the white status bar icons readable over the snow and the clouds.
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(Brush.verticalGradient(listOf(StatusBarShade, Color.Transparent))),
            )
            HomeTopBar(
                stars = shown.totalStars,
                hints = hints,
                onSettings = { message = resources.getString(R.string.map_coming_soon) },
                onGetHints = { message = resources.getString(R.string.map_coming_soon) },
            )
        }
        HomeNavBar(
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
        )
        if (openLevel > 0) {
            LevelSheet(
                level = openLevel,
                stars = shown.starsOf(openLevel),
                onPlay = {
                    playing = openLevel
                    openLevel = 0
                },
                onDismiss = { openLevel = 0 },
            )
        }
        Message(message, Modifier.align(Alignment.BottomCenter))
        if (clouds.value > 0f) {
            WorldOpening(world = MapWorld.entries[progress.openWorld], closed = { clouds.value })
        }
    }
}

/** Short notice above the navigation bar. */
@Composable
private fun Message(text: String?, modifier: Modifier = Modifier) {
    // Keeps the last text while fading out.
    var last by remember { mutableStateOf("") }
    LaunchedEffect(text) { if (text != null) last = text }
    AnimatedVisibility(
        visible = text != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, bottom = NavBarConfig.BarHeight + NavBarConfig.IconOverhang + 16.dp),
    ) {
        val shape = RoundedCornerShape(16.dp)
        Text(
            text = text ?: last,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .background(MessageBackground, shape)
                .border(2.dp, Color.White, shape)
                .padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}
