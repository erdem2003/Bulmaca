package com.voyaword.app.presentation.home

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyaword.app.R
import com.voyaword.app.WordAlaApp
import com.voyaword.app.domain.model.GameSettings
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.SavedGame
import com.voyaword.app.domain.repository.ProgressRepository
import com.voyaword.app.domain.repository.SettingsRepository
import com.voyaword.app.presentation.city.CityColors
import com.voyaword.app.presentation.city.CityScreen
import com.voyaword.app.presentation.city.FlightScene
import com.voyaword.app.presentation.city.cities
import com.voyaword.app.presentation.game.CityResult
import com.voyaword.app.presentation.game.GameScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private val MessageBackground = Color(0xF20A2F9E)
private const val MESSAGE_MS = 1_800L


/**
 * Home: the city cards, the puzzle screen and the flight to the next city.
 *
 * Progress, hints and an unfinished level are kept on the device ([ProgressRepository]) and
 * read once when home opens. Solving the last level of a city starts the flight.
 * [onReady] runs once the saved progress is read and home is in place.
 */
@Composable
fun HomeScreen(modifier: Modifier = Modifier, onReady: () -> Unit = {}) {
    val container = (LocalContext.current.applicationContext as WordAlaApp).container
    val game by produceState<SavedGame?>(null) { value = container.progress.game.first() }
    val settings by produceState<GameSettings?>(null) { value = container.settings.settings.first() }
    val savedGame = game
    val savedSettings = settings
    if (savedGame == null || savedSettings == null) {
        Box(modifier.fillMaxSize().background(CityColors.Blue))
        return
    }
    val currentOnReady by rememberUpdatedState(onReady)
    LaunchedEffect(Unit) { currentOnReady() }
    HomeContent(savedGame, container.progress, savedSettings, container.settings, modifier)
}

/**
 * Decodes the pictures home opens with, away from the main thread. While the returned drawables
 * are kept, home finds them already decoded and appears without a pause.
 */
suspend fun preloadHomePictures(context: Context): List<Drawable> = withContext(Dispatchers.IO) {
    val game = (context.applicationContext as WordAlaApp).container.progress.game.first()
    val open = game.tours.getValue(game.selected).openWorld
    val cities = game.selected.cities.filter { it.stop in open - 1..open + 1 }.map { it.picture }
    (cities + R.drawable.city_background).mapNotNull { context.getDrawable(it) }
}

@Composable
private fun HomeContent(
    saved: SavedGame,
    repository: ProgressRepository,
    savedSettings: GameSettings,
    settingsRepository: SettingsRepository,
    modifier: Modifier,
) {
    var settings by remember { mutableStateOf(savedSettings) }
    LaunchedEffect(settings) { settingsRepository.save(settings) }
    var tours by remember { mutableStateOf(saved.tours) }
    var tour by remember { mutableStateOf(saved.selected) }
    val progress = tours.getValue(tour)
    // File id of the level being played; 0 on the city cards.
    var playing by rememberSaveable { mutableIntStateOf(0) }
    // Stop of the city the plane is flying to; 0 when there is no flight.
    var flyingTo by rememberSaveable { mutableIntStateOf(0) }
    var hints by remember { mutableIntStateOf(saved.hints) }
    var board by remember { mutableStateOf(saved.board) }
    LaunchedEffect(tour, progress) { repository.saveProgress(tour, progress) }
    LaunchedEffect(tour) { repository.saveSelected(tour) }
    LaunchedEffect(hints) { repository.saveHints(hints) }
    LaunchedEffect(board) { repository.saveBoard(board) }
    var message by remember { mutableStateOf<String?>(null) }
    val resources = LocalResources.current
    // A new city starts with its own card in the middle.
    val pager = key(tour, progress.openWorld) { rememberPagerState(progress.openWorld) { tour.cities.size } }

    LaunchedEffect(message) {
        if (message != null) {
            delay(MESSAGE_MS)
            message = null
        }
    }

    if (playing > 0) {
        GameScreen(
            level = playing,
            city = CityResult.of(progress, playing - tour.levelId(0)),
            settings = settings,
            onSettings = { settings = it },
            hints = hints,
            savedBoard = board?.takeIf { it.levelId == playing },
            onBoardChanged = { board = it },
            onHintUsed = { hints = (hints - 1).coerceAtLeast(0) },
            onSolved = { stars ->
                val after = progress.record(playing - tour.levelId(0), stars)
                if (after.openWorld > progress.openWorld) flyingTo = after.openWorld
                if (after.isFinished && !progress.isFinished) {
                    val wholeTour = after.levelCount == MapProgress.LEVEL_COUNT
                    message = resources.getString(if (wholeTour) R.string.city_tour_finished else R.string.city_more_soon)
                }
                tours = tours + (tour to after)
                board = null
                playing = 0
            },
            onExit = { playing = 0 },
            modifier = modifier,
        )
        return
    }
    if (flyingTo > 0) {
        FlightScene(tour.cities[flyingTo - 1], tour.cities[flyingTo], onOpen = { flyingTo = 0 }, modifier = modifier)
        return
    }
    Box(modifier.fillMaxSize()) {
        CityScreen(
            tour = tour,
            tours = tours,
            pager = pager,
            onPlay = { playing = tour.levelId(it) },
            onTour = { tour = it },
            settings = settings,
            onSettings = { settings = it },
            onMessage = { message = it },
            onSoon = { message = resources.getString(R.string.map_coming_soon) },
        )
        Message(message, Modifier.align(Alignment.BottomCenter))
    }
}

/** Short notice above the main button. */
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
            .padding(start = 24.dp, end = 24.dp, bottom = 120.dp),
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
