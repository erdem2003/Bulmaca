package com.voyaword.app.presentation.home

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.voyaword.app.VoyawordApp
import com.voyaword.app.domain.model.GameSettings
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.SavedGame
import com.voyaword.app.domain.model.Tour
import com.voyaword.app.domain.repository.ProgressRepository
import com.voyaword.app.domain.repository.SettingsRepository
import com.voyaword.app.presentation.city.City
import com.voyaword.app.presentation.city.CityColors
import com.voyaword.app.presentation.city.CityScreen
import com.voyaword.app.presentation.city.FlightScene
import com.voyaword.app.presentation.city.PassportScreen
import com.voyaword.app.presentation.city.PostcardScreen
import com.voyaword.app.presentation.city.TourFinishedScreen
import com.voyaword.app.presentation.city.WorldMapScreen
import com.voyaword.app.presentation.city.cities
import com.voyaword.app.presentation.city.rememberFlightArt
import com.voyaword.app.presentation.game.CityResult
import com.voyaword.app.presentation.game.GameScreen
import com.voyaword.app.presentation.game.today
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val MessageBackground = Color(0xF20A2F9E)
private const val MESSAGE_MS = 1_800L

/** A shorter break, such as moving from Wi-Fi to mobile data, is not worth a window. */
private const val OFFLINE_GRACE_MS = 2_500L


/**
 * Home: the city cards, the puzzle screen and the flight to the next city.
 *
 * Progress, hints and an unfinished level are kept on the device ([ProgressRepository]) and
 * read once when home opens. Solving the last level of a city starts the flight.
 * [onReady] runs once the saved progress is read and home is in place.
 */
@Composable
fun HomeScreen(modifier: Modifier = Modifier, onReady: () -> Unit = {}) {
    val container = (LocalContext.current.applicationContext as VoyawordApp).container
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
    val game = (context.applicationContext as VoyawordApp).container.progress.game.first()
    val open = game.tours.getValue(game.selected).openWorld
    val cities = game.selected.cities.filter { it.stop in open - 1..open + 1 }.map { it.picture }
    (cities + R.drawable.city_background).mapNotNull { context.getDrawable(it) }
}

/** What home shows when no level is played and no plane flies. */
private enum class Place { CARDS, MAP, PASSPORT, TOUR_FINISHED }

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
    // The finished city whose postcard is open.
    var postcard by rememberSaveable { mutableStateOf<City?>(null) }
    var place by rememberSaveable { mutableStateOf(Place.CARDS) }
    // The level being played is solved and its win window is open.
    var solved by rememberSaveable { mutableStateOf(false) }
    // Read when the level opens: solving it changes the progress this is worked out from.
    val result = rememberSaveable(playing, saver = CityResult.Saver) {
        if (playing > 0) CityResult.of(progress, playing - tour.levelId(0)) else CityResult(0, finished = false, flight = false)
    }
    var wallet by remember { mutableStateOf(saved.wallet) }
    val scope = rememberCoroutineScope()
    var board by remember { mutableStateOf(saved.board) }
    LaunchedEffect(tour, progress) { repository.saveProgress(tour, progress) }
    LaunchedEffect(tour) { repository.saveSelected(tour) }
    LaunchedEffect(wallet) { repository.saveWallet(wallet) }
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

    val ads = (LocalContext.current.applicationContext as VoyawordApp).container.ads
    val activity = LocalActivity.current
    val internet = (LocalContext.current.applicationContext as VoyawordApp).container.internet
    // Home needs internet, because ads pay for the game; a puzzle, a postcard or
    // a flight that is already running is never cut off.
    var offline by remember { mutableStateOf(!internet.isOnline()) }
    LaunchedEffect(internet) {
        internet.online.collectLatest { online ->
            if (online) {
                // Ads that could not load before are asked for again.
                if (offline) activity?.let(ads::start)
            } else {
                delay(OFFLINE_GRACE_MS)
            }
            offline = !online
        }
    }
    // DEVAM was tapped and an ad may be on its way: a second tap must not leave twice.
    var leaving by remember { mutableStateOf(false) }

    fun leaveLevel() {
        if (solved && result.finished) postcard = tour.cities[MapProgress.worldOf(playing - tour.levelId(0))]
        if (solved && result.flight) flyingTo = MapProgress.worldOf(playing - tour.levelId(0)) + 1
        if (solved && result.finished && !result.flight) {
            val wholeTour = progress.levelCount == MapProgress.LEVEL_COUNT
            if (wholeTour) place = Place.TOUR_FINISHED else message = resources.getString(R.string.city_more_soon)
        }
        solved = false
        playing = 0
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        // The next city, from the moment the last level of this one is solved: the pictures of the
        // flight load behind the win window, so the map is there when the flight starts.
        val nextStop = when {
            flyingTo > 0 -> flyingTo
            playing > 0 && solved && result.flight -> MapProgress.worldOf(playing - tour.levelId(0)) + 1
            else -> 0
        }
        val flightArt = if (nextStop > 0) rememberFlightArt(tour.cities[nextStop - 1], tour.cities[nextStop], maxWidth, maxHeight) else null
        val shownCard = postcard
        when {
            playing > 0 -> GameScreen(
                level = playing,
                city = result,
                settings = settings,
                onSettings = { settings = it },
                wallet = wallet,
                savedBoard = board?.takeIf { it.levelId == playing },
                onBoardChanged = { board = it },
                onHintUsed = { wallet = wallet.spend() },
                onRewarded = {
                    wallet = wallet.rewarded(today())
                    // The ad still covers the screen, so effects wait; an earned hint must not.
                    val earned = wallet
                    scope.launch { repository.saveWallet(earned) }
                },
                onSolved = { stars ->
                    tours = tours + (tour to progress.record(playing - tour.levelId(0), stars))
                    board = null
                    solved = true
                    ads.levelSolved()
                },
                onContinue = {
                    if (!leaving) {
                        leaving = true
                        ads.betweenLevels(activity, result.finished) {
                            leaving = false
                            leaveLevel()
                        }
                    }
                },
                onExit = ::leaveLevel,
                showCoach = !settings.coachDone && tours.values.all { it.stars.isEmpty() },
            )
            shownCard != null -> PostcardScreen(shownCard, onContinue = { postcard = null })
            flyingTo > 0 -> FlightScene(tour.cities[flyingTo - 1], tour.cities[flyingTo], flightArt, onOpen = { flyingTo = 0 })
            place == Place.MAP -> WorldMapScreen(
                tour, tours,
                onTour = { tour = it },
                onPlay = {
                    place = Place.CARDS
                    playing = tour.levelId(it)
                },
                onPassport = { place = Place.PASSPORT },
                onBack = { place = Place.CARDS },
            )
            place == Place.PASSPORT -> PassportScreen(tour, tours, onPostcard = { postcard = it }, onBack = { place = Place.MAP })
            place == Place.TOUR_FINISHED -> TourFinishedScreen(
                tour, progress,
                onNext = Tour.entries.getOrNull(tour.ordinal + 1)?.let { next ->
                    {
                        tour = next
                        place = Place.CARDS
                    }
                },
                onStay = { place = Place.CARDS },
            )
            else -> {
                CityScreen(
                    tour = tour,
                    tours = tours,
                    pager = pager,
                    onPlay = { playing = tour.levelId(it) },
                    onTour = { tour = it },
                    settings = settings,
                    onSettings = { settings = it },
                    onMessage = { message = it },
                    onMap = { place = Place.MAP },
                )
                Message(message, Modifier.align(Alignment.BottomCenter))
            }
        }
        if (offline && playing == 0 && postcard == null && flyingTo == 0) InternetWindow(onRetry = internet::recheck)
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
