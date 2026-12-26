package com.crosspaw.app.presentation.game

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.crosspaw.app.R
import com.crosspaw.app.WordAlaApp
import com.crosspaw.app.domain.engine.AnswerChecker
import com.crosspaw.app.domain.engine.GameAction
import com.crosspaw.app.domain.engine.GameEngine
import com.crosspaw.app.domain.engine.StarCalculator
import com.crosspaw.app.domain.model.BoardState
import com.crosspaw.app.domain.model.CheckMode
import com.crosspaw.app.domain.model.MapProgress
import com.crosspaw.app.domain.model.Position
import com.crosspaw.app.domain.model.PuzzleCell
import com.crosspaw.app.domain.model.PuzzleGrid
import com.crosspaw.app.domain.model.SavedBoard
import com.crosspaw.app.domain.model.Selection
import com.crosspaw.app.presentation.city.City
import com.crosspaw.app.presentation.city.CityText
import com.crosspaw.app.presentation.city.DesignUnits
import com.crosspaw.app.presentation.city.WhitePlate
import com.crosspaw.app.presentation.common.GearIcon
import com.crosspaw.app.presentation.common.Notice
import com.crosspaw.app.presentation.common.Star
import com.crosspaw.app.presentation.game.components.BoardMetrics
import com.crosspaw.app.presentation.game.components.ChevronSide
import com.crosspaw.app.presentation.game.components.CityBackdrop
import com.crosspaw.app.presentation.game.components.ClueBar
import com.crosspaw.app.presentation.game.components.GameActions
import com.crosspaw.app.presentation.game.components.GameColors
import com.crosspaw.app.presentation.game.components.GameKeyboard
import com.crosspaw.app.presentation.game.components.KeyboardStyle
import com.crosspaw.app.presentation.game.components.PuzzleBoard
import com.crosspaw.app.presentation.game.components.frostedGlass
import com.crosspaw.app.presentation.game.components.rememberCityBlur
import kotlinx.coroutines.delay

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
 * @param keyboardStyle look of the keyboard; the player will choose it once settings exist.
 * @param hints the player's hint balance; [onHintUsed] is called for each hint spent.
 * @param savedBoard this level's unfinished board, if any; [onBoardChanged] gets every change
 *   (null once the level is solved).
 * @param onSolved called with the stars when the player leaves the win window.
 */
@Composable
fun GameScreen(
    level: Int,
    hints: Int,
    savedBoard: SavedBoard?,
    onBoardChanged: (SavedBoard?) -> Unit,
    onHintUsed: () -> Unit,
    onSolved: (stars: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    keyboardStyle: KeyboardStyle = KeyboardStyle.LIGHT,
) {
    BackHandler(onBack = onExit)
    NavigationBarIcons(dark = keyboardStyle == KeyboardStyle.LIGHT)
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].language
    val repository = remember { (context.applicationContext as WordAlaApp).container.levels }
    val loading by produceState<Loading>(Loading.InProgress, level, language) {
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
            Loading.Failed -> Column {
                TopBar(level, u, onExit)
                Text(
                    stringResource(R.string.game_load_failed),
                    color = GameColors.Ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(32.dp)
                        .fillMaxWidth()
                        .background(GameColors.Plate, RoundedCornerShape(16.dp))
                        .padding(24.dp),
                )
            }
            is Loading.Ready -> Board(
                level, l.grid, hints, savedBoard, onBoardChanged, onHintUsed, onSolved, onExit, u, landscape, keyboardStyle,
                glass = { frostedGlass(blur, screen, u(BoardMetrics.PANEL_CORNER), u(BoardMetrics.PANEL_EDGE)) },
            )
        }
    }
}

@Composable
private fun Board(
    level: Int,
    grid: PuzzleGrid,
    hints: Int,
    savedBoard: SavedBoard?,
    onBoardChanged: (SavedBoard?) -> Unit,
    onHintUsed: () -> Unit,
    onSolved: (Int) -> Unit,
    onExit: () -> Unit,
    u: DesignUnits,
    landscape: Boolean,
    keyboardStyle: KeyboardStyle,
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

    val onSettings = { notice = resources.getString(R.string.map_coming_soon) }
    val board: @Composable (Modifier) -> Unit = { mod ->
        PuzzleBoard(
            state = state,
            u = u,
            onCell = { play(GameAction.SelectCell(it)) },
            onClue = { position, index -> play(GameAction.SelectClue(position, index)) },
            glass = glass,
            modifier = mod,
            alignment = BoardAlignment,
        )
    }
    val clueBar: @Composable (Modifier) -> Unit = { mod ->
        ClueBar(word = state.selectedWord, u = u, onPrevious = { selectWordAt(-1) }, onNext = { selectWordAt(1) }, modifier = mod)
    }
    val actions: @Composable (Modifier) -> Unit = { mod ->
        GameActions(
            hints = hints,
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
                    hints <= 0 -> notice = resources.getString(R.string.game_no_hints)
                    !GameEngine.canReveal(state) -> notice = resources.getString(R.string.game_word_already_right)
                    else -> {
                        play(GameAction.RevealLetter)
                        onHintUsed()
                    }
                }
            },
            modifier = mod,
        )
    }
    val keyboard: @Composable () -> Unit = {
        GameKeyboard(u, keyboardStyle, onLetter = { play(GameAction.InputLetter(it)) }, onDelete = { play(GameAction.Delete) })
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
        if (showWin) {
            WinWindow(stars = StarCalculator.starsFor(state.hintsUsed), hintsUsed = state.hintsUsed) {
                onSolved(StarCalculator.starsFor(state.hintsUsed))
            }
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

@Composable
private fun WinWindow(stars: Int, hintsUsed: Int, onContinue: () -> Unit) {
    BackHandler(onBack = onContinue)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().background(Color(0x800F1423)).clickable(enabled = false) {},
    ) {
        Box(Modifier.padding(horizontal = 32.dp).widthIn(max = 360.dp)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(top = 44.dp)
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(22.dp))
                    .padding(start = 18.dp, end = 18.dp, top = 56.dp, bottom = 20.dp),
            ) {
                Text(stringResource(R.string.game_win_title), color = GameColors.Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 10.dp)) {
                    repeat(MapProgress.MAX_STARS) { Star(earned = it < stars, size = 46.dp) }
                }
                Text(
                    if (hintsUsed == 0) {
                        stringResource(R.string.game_win_no_help)
                    } else {
                        LocalResources.current.getQuantityString(R.plurals.game_win_hints, hintsUsed, hintsUsed)
                    },
                    color = GameColors.Muted,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(GameColors.Accent)
                        .clickable(role = Role.Button, onClick = onContinue)
                        .padding(horizontal = 40.dp, vertical = 12.dp),
                ) {
                    Text(stringResource(R.string.game_continue), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            Image(
                painter = painterResource(R.drawable.koala_avatar),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 0.dp)
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFE3F1))
                    .border(4.dp, Color.White, CircleShape),
            )
        }
    }
}

/** The light keyboard reaches under the navigation bar, so its icons turn dark while it is shown. */
@Composable
private fun NavigationBarIcons(dark: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, dark) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightNavigationBars = dark
        onDispose { if (before != null) controller.isAppearanceLightNavigationBars = before }
    }
}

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
