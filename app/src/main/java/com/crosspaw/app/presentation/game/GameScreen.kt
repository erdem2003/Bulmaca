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
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.crosspaw.app.presentation.common.GearIcon
import com.crosspaw.app.presentation.common.Notice
import com.crosspaw.app.presentation.common.Star
import com.crosspaw.app.presentation.game.components.ClueBar
import com.crosspaw.app.presentation.game.components.GameActions
import com.crosspaw.app.presentation.game.components.GameColors
import com.crosspaw.app.presentation.game.components.GameKeyboard
import com.crosspaw.app.presentation.game.components.PuzzleBoard
import com.crosspaw.app.presentation.map.MapWorld
import kotlinx.coroutines.delay

/** Pause between the last correct letter and the win window, so the full board can be seen. */
private const val WIN_DELAY_MS = 600L

/** In landscape the controls take this share of the width, at most [LANDSCAPE_PANEL_MAX]. */
private const val LANDSCAPE_PANEL_SHARE = 0.48f
private val LANDSCAPE_PANEL_MAX = 420.dp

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
 * The puzzle screen (approved option A, Figma 05 · Bulmaca Ekranı). The rules live in
 * [GameEngine]; this screen only shows the board and forwards taps.
 *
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
) {
    BackHandler(onBack = onExit)
    DarkSystemBarIcons()
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].language
    val repository = remember { (context.applicationContext as WordAlaApp).container.levels }
    val loading by produceState<Loading>(Loading.InProgress, level, language) {
        value = repository.load(level, language).fold({ Loading.Ready(it) }, { Loading.Failed })
    }
    Box(modifier.fillMaxSize().background(GameColors.Background)) {
        Column(Modifier.fillMaxSize()) {
            when (val l = loading) {
                Loading.InProgress -> TopBar(level, null, onExit)
                Loading.Failed -> {
                    TopBar(level, null, onExit)
                    Text(
                        stringResource(R.string.game_load_failed),
                        color = GameColors.Ink,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                    )
                }
                is Loading.Ready -> Board(level, l.grid, hints, savedBoard, onBoardChanged, onHintUsed, onSolved, onExit)
            }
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

    val stars = StarCalculator.starsFor(state.hintsUsed)
    val onSettings = { notice = resources.getString(R.string.map_coming_soon) }
    val board: @Composable (Modifier) -> Unit = { mod ->
        PuzzleBoard(
            state = state,
            onCell = { play(GameAction.SelectCell(it)) },
            onClue = { position, index -> play(GameAction.SelectClue(position, index)) },
            modifier = mod,
        )
    }
    val clueBar: @Composable (Modifier) -> Unit = { mod ->
        ClueBar(word = state.selectedWord, onPrevious = { selectWordAt(-1) }, onNext = { selectWordAt(1) }, modifier = mod)
    }
    val actions: @Composable (Modifier) -> Unit = { mod ->
        GameActions(
            hints = hints,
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
        GameKeyboard(onLetter = { play(GameAction.InputLetter(it)) }, onDelete = { play(GameAction.Delete) })
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val panel = min(maxWidth * LANDSCAPE_PANEL_SHARE, LANDSCAPE_PANEL_MAX)
        if (maxWidth > maxHeight) {
            // Landscape: the board fills the left side, everything you tap is on the right.
            Row(Modifier.fillMaxSize().displayCutoutPadding()) {
                board(Modifier.weight(1f).fillMaxHeight().statusBarsPadding().navigationBarsPadding().padding(8.dp))
                Column(
                    Modifier
                        .width(panel)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    TopBar(level, stars, onExit, onSettings)
                    Spacer(Modifier.weight(1f))
                    clueBar(Modifier.padding(horizontal = 8.dp))
                    actions(Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp))
                    keyboard()
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                TopBar(level, stars, onExit, onSettings)
                board(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp))
                clueBar(Modifier.padding(horizontal = 12.dp))
                actions(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp))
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
private fun TopBar(level: Int, stars: Int?, onBack: () -> Unit, onSettings: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        IconButton(stringResource(R.string.game_back), onBack) {
            Canvas(Modifier.size(24.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.62f, size.height * 0.18f)
                    lineTo(size.width * 0.3f, size.height * 0.5f)
                    lineTo(size.width * 0.62f, size.height * 0.82f)
                }
                drawPath(path, GameColors.Accent, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.map_level_title, level), color = GameColors.Ink, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                stringResource(MapWorld.entries[MapProgress.worldOf(level)].title),
                color = GameColors.Muted,
                fontSize = 13.sp,
            )
            if (stars != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(MapProgress.MAX_STARS) { Star(earned = it < stars, size = 15.dp) }
                }
            }
        }
        if (onSettings != null) {
            IconButton(stringResource(R.string.top_bar_settings), onSettings) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(GameColors.Accent), contentAlignment = Alignment.Center) {
                    GearIcon()
                }
            }
        } else {
            Spacer(Modifier.size(48.dp))
        }
    }
}

@Composable
private fun IconButton(description: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) { icon() }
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

/** The screen is white, so the status and navigation bar icons turn dark while it is shown. */
@Composable
private fun DarkSystemBarIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val status = controller?.isAppearanceLightStatusBars
        val navigation = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = true
        controller?.isAppearanceLightNavigationBars = true
        onDispose {
            if (status != null) controller.isAppearanceLightStatusBars = status
            if (navigation != null) controller.isAppearanceLightNavigationBars = navigation
        }
    }
}

/** Continues a saved board; letters on cells that are not letter cells of this grid are dropped. */
private fun resume(grid: PuzzleGrid, saved: SavedBoard?): BoardState {
    if (saved == null) return GameEngine.start(grid)
    val cells = grid.letterPositions
    return GameEngine.start(
        grid,
        saved.entries.filterKeys { it in cells },
        saved.revealed.filter { it in cells }.toSet(),
        saved.hintsUsed,
    )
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
