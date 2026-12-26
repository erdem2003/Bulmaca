package com.voyaword.app.presentation.game

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.voyaword.app.R
import com.voyaword.app.VoyawordApp
import com.voyaword.app.core.ads.RewardedState
import com.voyaword.app.domain.engine.AnswerChecker
import com.voyaword.app.domain.engine.GameAction
import com.voyaword.app.domain.engine.GameEngine
import com.voyaword.app.domain.engine.StarCalculator
import com.voyaword.app.domain.model.BoardState
import com.voyaword.app.domain.model.CheckMode
import com.voyaword.app.domain.model.GameSettings
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.Position
import com.voyaword.app.domain.model.PuzzleCell
import com.voyaword.app.domain.model.PuzzleGrid
import com.voyaword.app.domain.model.SavedBoard
import com.voyaword.app.domain.model.Selection
import com.voyaword.app.domain.monetization.HintWallet
import com.voyaword.app.presentation.city.City
import com.voyaword.app.presentation.city.CityText
import com.voyaword.app.presentation.city.DesignUnits
import com.voyaword.app.presentation.city.WhitePlate
import com.voyaword.app.presentation.common.GearIcon
import com.voyaword.app.presentation.common.NavigationBarIcons
import com.voyaword.app.presentation.common.Notice
import com.voyaword.app.presentation.game.components.BoardMetrics
import com.voyaword.app.presentation.game.components.ChevronSide
import com.voyaword.app.presentation.game.components.CityBackdrop
import com.voyaword.app.presentation.game.components.ClueBar
import com.voyaword.app.presentation.game.components.GameActions
import com.voyaword.app.presentation.game.components.GameColors
import com.voyaword.app.presentation.game.components.GameKeyboard
import com.voyaword.app.presentation.game.components.KeyboardStyle
import com.voyaword.app.presentation.game.components.PuzzleBoard
import com.voyaword.app.presentation.game.components.frostedGlass
import com.voyaword.app.presentation.game.components.rememberCityBlur
import com.voyaword.app.presentation.settings.SettingsSheet
import kotlinx.coroutines.delay
import java.util.TimeZone

/** Pause between the last correct letter and the win window, so the full board can be seen. */
private const val WIN_DELAY_MS = 600L

/** In landscape the controls take this share of the width, at most [LANDSCAPE_PANEL_MAX]. */
private const val LANDSCAPE_PANEL_SHARE = 0.48f
private val LANDSCAPE_PANEL_MAX = 420.dp

/** Height of the sharp city picture in portrait, in design units. */
private const val PICTURE_HEIGHT = 740

/** A small board sits lower in its space, so more of the city shows above it. */
private val BoardAlignment = BiasAlignment(0f, 0.6f)

/** Wait after the last change before the board is written to storage. */
private const val SAVE_DELAY_MS = 400L

/** Check mode until the setting exists (OQ-05). */
private val DefaultCheckMode = CheckMode.ON_COMPLETE

private sealed interface Loading {
    data object InProgress : Loading
    data class Ready(val grid: PuzzleGrid) : Loading
    data object Failed : Loading
}

/**
 * The puzzle screen (approved "Şehir üstte, saydam kutular" design): the city of the level on top,
 * the board on frosted glass and a soft keyboard. The rules live in [GameEngine]; this screen only
 * shows the board and forwards taps.
 *
 * @param city what solving this level means for its city, shown in the win window.
 * @param settings the player's choices; [onSettings] gets every change made in the settings window.
 * @param wallet the player's hints; [onHintUsed] is called for each hint spent and [onRewarded]
 *   when an ad was watched to its reward.
 * @param savedBoard this level's unfinished board, if any; [onBoardChanged] gets every change
 *   (null once the level is solved).
 * @param onSolved called with the stars as soon as the last letter is right, so the result is kept
 *   even if the app is closed in the win window. May be called again after the screen is recreated.
 * @param onContinue called when the player leaves the win window.
 * @param showCoach explains the game over the board, for a player who has never solved a level.
 */
@Composable
fun GameScreen(
    level: Int,
    city: CityResult,
    settings: GameSettings,
    onSettings: (GameSettings) -> Unit,
    wallet: HintWallet,
    savedBoard: SavedBoard?,
    onBoardChanged: (SavedBoard?) -> Unit,
    onHintUsed: () -> Unit,
    onRewarded: () -> Unit,
    onSolved: (stars: Int) -> Unit,
    onContinue: () -> Unit,
    onExit: () -> Unit,
    showCoach: Boolean,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)
    val keyboardStyle = if (settings.glassKeyboard) KeyboardStyle.GLASS else KeyboardStyle.LIGHT
    var inSettings by rememberSaveable { mutableStateOf(false) }
    var restarting by rememberSaveable { mutableStateOf(false) }
    NavigationBarIcons(dark = inSettings || keyboardStyle == KeyboardStyle.LIGHT)
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].language
    val repository = remember { (context.applicationContext as VoyawordApp).container.levels }
    var attempt by remember { mutableIntStateOf(0) }
    val loading by produceState<Loading>(Loading.InProgress, level, language, attempt) {
        value = repository.load(level, language).fold({ Loading.Ready(it) }, { Loading.Failed })
    }
    val picture = City.ofLevel(level).picture
    BoxWithConstraints(modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val u = DesignUnits((if (landscape) min(maxWidth * LANDSCAPE_PANEL_SHARE, LANDSCAPE_PANEL_MAX) else maxWidth) / DesignUnits.WIDTH)
        val pictureHeight = if (landscape) maxHeight else min(u(PICTURE_HEIGHT), maxHeight)
        val screen = IntSize(constraints.maxWidth, constraints.maxHeight)
        val blur = rememberCityBlur(picture, screen, pictureHeight / maxHeight)
        CityBackdrop(picture, blur, pictureHeight)
        when (val l = loading) {
            Loading.InProgress -> TopBar(level, u, onExit)
            Loading.Failed -> LoadFailedWindow(onRetry = { attempt++ }, onExit = onExit)
            is Loading.Ready -> Board(
                level, city, l.grid, wallet, savedBoard, onBoardChanged, onHintUsed, onRewarded, onSolved, onContinue, onExit, { inSettings = true }, u, landscape, keyboardStyle,
                restarting = restarting,
                onRestartClosed = { restarting = false },
                showCoach = showCoach && !landscape,
                onCoachDone = { onSettings(settings.copy(coachDone = true)) },
                glass = { frostedGlass(blur, screen, u(BoardMetrics.PANEL_CORNER), u(BoardMetrics.PANEL_EDGE)) },
            )
        }
        SettingsSheet(
            inSettings, settings, onSettings, u,
            onClose = { inSettings = false },
            onRestart = {
                inSettings = false
                restarting = true
            }.takeIf { savedBoard != null },
        )
    }
}

@Composable
private fun Board(
    level: Int,
    city: CityResult,
    grid: PuzzleGrid,
    wallet: HintWallet,
    savedBoard: SavedBoard?,
    onBoardChanged: (SavedBoard?) -> Unit,
    onHintUsed: () -> Unit,
    onRewarded: () -> Unit,
    onSolved: (Int) -> Unit,
    onContinue: () -> Unit,
    onExit: () -> Unit,
    onSettings: () -> Unit,
    u: DesignUnits,
    landscape: Boolean,
    keyboardStyle: KeyboardStyle,
    restarting: Boolean,
    onRestartClosed: () -> Unit,
    showCoach: Boolean,
    onCoachDone: () -> Unit,
    glass: @Composable Modifier.() -> Modifier,
) {
    var state by rememberSaveable(grid, stateSaver = boardSaver(grid)) { mutableStateOf(resume(grid, savedBoard)) }
    // Saves the board a moment after the player stops typing.
    LaunchedEffect(state) {
        delay(SAVE_DELAY_MS)
        onBoardChanged(
            if (state.isCompleted || (state.entries.isEmpty() && state.hintsUsed == 0)) {
                null
            } else {
                SavedBoard(level, state.entries, state.revealed, state.hintsUsed)
            },
        )
    }
    var notice by remember { mutableStateOf<String?>(null) }
    var hintWindow by rememberSaveable { mutableStateOf(false) }
    var hintsEarned by rememberSaveable { mutableStateOf(false) }
    val activity = LocalActivity.current
    val ads = (LocalContext.current.applicationContext as VoyawordApp).container.ads
    val rewardedAd by ads.rewarded.collectAsState()
    var panelBounds by remember { mutableStateOf(Rect.Zero) }
    var hintBounds by remember { mutableStateOf(Rect.Zero) }
    var keyboardBounds by remember { mutableStateOf(Rect.Zero) }
    var showWin by rememberSaveable { mutableStateOf(false) }
    val resources = LocalResources.current

    fun play(action: GameAction) {
        val before = state
        state = GameEngine.reduce(state, action, DefaultCheckMode)
        val filledNow = AnswerChecker.isAllFilled(grid, state.entries) && !AnswerChecker.isAllFilled(grid, before.entries)
        if (filledNow && !state.isCompleted) notice = resources.getString(R.string.game_some_wrong)
    }
    LaunchedEffect(state.isCompleted) {
        if (state.isCompleted) {
            onSolved(StarCalculator.starsFor(state.hintsUsed))
            delay(WIN_DELAY_MS)
            showWin = true
        }
    }
    val words = grid.puzzle.words
    fun selectWordAt(offset: Int) {
        val i = words.indexOfFirst { it.id == state.selection.wordId }
        val word = words[(i + offset + words.size) % words.size]
        val clue = grid.cellAt(word.cluePosition) as PuzzleCell.Clue
        play(GameAction.SelectClue(word.cluePosition, clue.wordIds.indexOf(word.id)))
    }

    val board: @Composable (Modifier) -> Unit = { mod ->
        PuzzleBoard(
            state = state,
            u = u,
            onCell = { play(GameAction.SelectCell(it)) },
            onClue = { position, index -> play(GameAction.SelectClue(position, index)) },
            glass = glass,
            modifier = mod,
            alignment = BoardAlignment,
            panelModifier = Modifier.onGloballyPositioned { panelBounds = it.boundsInRoot() },
        )
    }
    val clueBar: @Composable (Modifier) -> Unit = { mod ->
        ClueBar(word = state.selectedWord, u = u, onPrevious = { selectWordAt(-1) }, onNext = { selectWordAt(1) }, modifier = mod)
    }
    val actions: @Composable (Modifier) -> Unit = { mod ->
        GameActions(
            hints = wallet.hints,
            u = u,
            onCheck = {
                play(GameAction.Check)
                val wrong = state.markedWrong.size
                notice = if (wrong > 0) {
                    resources.getQuantityString(R.plurals.game_wrong_letters, wrong, wrong)
                } else {
                    resources.getString(R.string.game_all_right_so_far)
                }
            },
            onHint = {
                when {
                    wallet.hints <= 0 -> {
                        activity?.let(ads::start)
                        hintWindow = true
                    }
                    !GameEngine.canReveal(state) -> notice = resources.getString(R.string.game_word_already_right)
                    else -> {
                        play(GameAction.RevealLetter)
                        onHintUsed()
                    }
                }
            },
            modifier = mod,
            hintModifier = Modifier.onGloballyPositioned { hintBounds = it.boundsInRoot() },
        )
    }
    val keyboard: @Composable () -> Unit = {
        GameKeyboard(
            u, keyboardStyle, onLetter = { play(GameAction.InputLetter(it)) }, onDelete = { play(GameAction.Delete) },
            modifier = Modifier.onGloballyPositioned { keyboardBounds = it.boundsInRoot() },
        )
    }

    Box(Modifier.fillMaxSize()) {
        if (landscape) {
            // Landscape: the board fills the left side, everything you tap is on the right.
            Row(Modifier.fillMaxSize().displayCutoutPadding()) {
                board(Modifier.weight(1f).fillMaxHeight().statusBarsPadding().navigationBarsPadding().padding(8.dp))
                Column(Modifier.width(u(DesignUnits.WIDTH)).fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
                    TopBar(level, u, onExit, onSettings)
                    Spacer(Modifier.weight(1f))
                    clueBar(Modifier.padding(horizontal = u(24)))
                    actions(Modifier.padding(start = u(24), end = u(38), top = u(26), bottom = u(20)))
                    keyboard()
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                TopBar(level, u, onExit, onSettings)
                board(Modifier.weight(1f).fillMaxWidth().padding(start = u(8), end = u(8), top = u(24), bottom = u(24)))
                clueBar(Modifier.padding(horizontal = u(44)))
                actions(Modifier.padding(start = u(44), end = u(44), top = u(30), bottom = u(24)))
                keyboard()
            }
        }
        Notice(notice, onShown = { notice = null }, modifier = Modifier.align(Alignment.TopCenter).padding(top = 110.dp))
        if (showCoach && !panelBounds.isEmpty && !hintBounds.isEmpty && !keyboardBounds.isEmpty) {
            val around = with(LocalDensity.current) { u(22).toPx() }
            Coach(listOf(clueBounds(state, panelBounds), keyboardBounds, hintBounds).map { it.inflate(around) }, u, onCoachDone)
        }
        if (restarting) {
            RestartWindow(
                onKeep = onRestartClosed,
                onRestart = {
                    play(GameAction.Restart)
                    onRestartClosed()
                },
            )
        }
        if (hintWindow) {
            HintWindow(
                offer = when {
                    hintsEarned -> HintOffer.EARNED
                    !wallet.canWatchAd(today()) -> HintOffer.DAY_LIMIT
                    else -> when (rewardedAd) {
                        RewardedState.READY -> HintOffer.READY
                        RewardedState.LOADING -> HintOffer.LOADING
                        RewardedState.OFFLINE -> HintOffer.OFFLINE
                        RewardedState.NONE -> HintOffer.NO_AD
                    }
                },
                onWatch = {
                    activity?.let {
                        ads.showRewarded(it) {
                            onRewarded()
                            hintsEarned = true
                        }
                    }
                },
                onClose = {
                    hintWindow = false
                    hintsEarned = false
                },
            )
        }
        if (showWin) {
            WinWindow(level, StarCalculator.starsFor(state.hintsUsed), state.hintsUsed, city, onContinue)
        }
    }
}

@Composable
private fun TopBar(level: Int, u: DesignUnits, onBack: () -> Unit, onSettings: (() -> Unit)? = null) {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = u(44), end = u(44), top = maxOf(statusBar + u(12), u(80)))
            .height(u(122)),
    ) {
        WhitePlate(stringResource(R.string.game_back), u, Modifier.size(u(122)), onBack) { ChevronSide(u(62), pointsLeft = true) }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(horizontal = u(16))) {
            CityText(stringResource(City.ofLevel(level).title), u(62), Color.White, align = TextAlign.Center)
            CityText(
                "${stringResource(R.string.map_level_title, MapProgress.numberInWorld(level))} / ${MapProgress.LEVELS_PER_WORLD}",
                u(38), Color.White, align = TextAlign.Center,
            )
        }
        if (onSettings != null) {
            WhitePlate(stringResource(R.string.top_bar_settings), u, Modifier.size(u(122)), onSettings) {
                Box(Modifier.size(u(74)).background(GameColors.Accent, CircleShape), contentAlignment = Alignment.Center) { GearIcon() }
            }
        } else {
            Spacer(Modifier.size(u(122)))
        }
    }
}

/** The part of the board [panel] with the selected clue and the start of its word, at most [COACH_ROWS] rows. */
private fun clueBounds(state: BoardState, panel: Rect): Rect {
    val word = state.selectedWord
    val rows = word.cells.map { it.row } + word.cluePosition.row
    val first = rows.min()
    val last = rows.max().coerceAtMost(first + COACH_ROWS - 1)
    val height = panel.height / state.grid.puzzle.rows
    return Rect(panel.left, panel.top + first * height, panel.right, panel.top + (last + 1) * height)
}

private const val COACH_ROWS = 3

/** The number of the current day in the phone's time zone, see [HintWallet]. */
internal fun today(): Long {
    val now = System.currentTimeMillis()
    return (now + TimeZone.getDefault().getOffset(now)) / MS_PER_DAY
}

private const val MS_PER_DAY = 24 * 60 * 60 * 1000L

/** Continues a saved board. A board that does not fit this grid was left on an older version of the level: start again. */
private fun resume(grid: PuzzleGrid, saved: SavedBoard?): BoardState {
    val cells = grid.letterPositions
    if (saved == null || saved.entries.keys.any { it !in cells } || saved.revealed.any { it !in cells }) {
        return GameEngine.start(grid)
    }
    return GameEngine.start(grid, saved.entries, saved.revealed, saved.hintsUsed)
}

/** Keeps the board across rotation and process death: letters, hints and the selection. */
private fun boardSaver(grid: PuzzleGrid) = Saver<BoardState, ArrayList<String>>(
    save = { s ->
        arrayListOf(
            s.entries.entries.joinToString(";") { "${it.key.row},${it.key.column},${it.value}" },
            s.revealed.joinToString(";") { "${it.row},${it.column}" },
            s.hintsUsed.toString(),
            s.selection.wordId,
            "${s.selection.activePosition.row},${s.selection.activePosition.column}",
        )
    },
    restore = { saved ->
        fun pos(text: String) = text.split(",").let { Position(it[0].toInt(), it[1].toInt()) }
        val entries = saved[0].split(";").filter { it.isNotEmpty() }.associate { e ->
            val p = e.split(",")
            Position(p[0].toInt(), p[1].toInt()) to p[2].single()
        }
        val revealed = saved[1].split(";").filter { it.isNotEmpty() }.map(::pos).toSet()
        GameEngine.start(grid, entries, revealed, saved[2].toInt())
            .copy(selection = Selection(saved[3], pos(saved[4])))
    },
)
