package com.crosspaw.app.presentation.game.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.crosspaw.app.R
import com.crosspaw.app.domain.model.ArrowType
import com.crosspaw.app.domain.model.BoardState
import com.crosspaw.app.domain.model.Position
import com.crosspaw.app.domain.model.PuzzleCell

/** Sizes of the board (approved option A, "temiz, klavyeli"). */
object BoardMetrics {
    val MaxCell = 60.dp
    val MinCell = 14.dp
    val Gap = 2.dp
    val Frame = 3.dp
    val CellCorner = 3.dp
    val ArrowSize = 10.dp
    const val LETTER_SCALE = 0.56f
    const val PICTURE_SCALE = 0.58f
    const val SINGLE_CLUE_SCALE = 0.21f
    const val DOUBLE_CLUE_SCALE = 0.185f
    const val MIN_CLUE_SCALE = 0.13f
}

/** Colors of option A. */
object GameColors {
    val Background = Color.White
    val Ink = Color(0xFF24324D)
    val Accent = Color(0xFF2F80ED)
    val Soft = Color(0xFFEEF3FA)
    val Muted = Color(0xFF8A96AD)
    val Grid = Color(0xFF7D95B8)
    val Clue = Color(0xFFCFDFF4)
    val ClueSelected = Color(0xFFBCD6F6)
    val ClueHalf = Color(0x2E2F80ED)
    val ClueInk = Color(0xFF1F2B44)
    val Letter = Color.White
    val LetterInk = Color(0xFF1C2C4C)
    val LetterShade = Color(0x213C5A8C)
    val Word = Color(0xFFE6F0FF)
    val Active = Color(0xFFFFE066)
    val ActiveRing = Color(0xFFD9A300)
    val Wrong = Color(0xFFFFE3E6)
    val WrongInk = Color(0xFFD62839)
    val Revealed = Color(0xFF1F8A43)
    val Empty = Color(0xFFE9EEF5)
    val EmptyHatch = Color(0x29687EA5)
    val Arrow = Color(0xFF5D6F8F)
}

/**
 * The puzzle grid. Cells grow to fill the space they are given, up to [BoardMetrics.MaxCell], so a
 * bigger level gets smaller cells. Arrows are drawn above the cells, on the edge of the clue cell.
 */
@Composable
fun PuzzleBoard(
    state: BoardState,
    onCell: (Position) -> Unit,
    onClue: (Position, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val puzzle = state.grid.puzzle
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val m = BoardMetrics
        val byWidth = (maxWidth - m.Frame * 2 - m.Gap * (puzzle.columns - 1)) / puzzle.columns
        val byHeight = (maxHeight - m.Frame * 2 - m.Gap * (puzzle.rows - 1)) / puzzle.rows
        val cell = min(m.MaxCell, min(byWidth, byHeight)).coerceAtLeast(m.MinCell)
        Box(
            Modifier
                .background(GameColors.Grid, RoundedCornerShape(6.dp))
                .padding(m.Frame),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(m.Gap)) {
                state.grid.cells.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(m.Gap)) {
                        row.forEach { Cell(it, state, cell, onCell, onClue) }
                    }
                }
            }
            Arrows(state, cell, Modifier.matchParentSize())
        }
    }
}

@Composable
private fun Cell(cell: PuzzleCell, state: BoardState, size: Dp, onCell: (Position) -> Unit, onClue: (Position, Int) -> Unit) {
    when (cell) {
        is PuzzleCell.Empty -> EmptyCell(size)
        is PuzzleCell.Letter -> LetterCell(cell, state, size) { onCell(cell.position) }
        is PuzzleCell.Clue -> ClueCell(cell, state, size, onClue)
    }
}

private val CellShape = RoundedCornerShape(BoardMetrics.CellCorner)

@Composable
private fun EmptyCell(size: Dp) {
    Box(
        Modifier
            .size(size)
            .background(GameColors.Empty, CellShape)
            .clipToBounds()
            .drawBehind {
                val step = 7.dp.toPx()
                val w = 3.dp.toPx()
                var x = -this.size.height
                while (x < this.size.width) {
                    drawLine(GameColors.EmptyHatch, Offset(x, this.size.height), Offset(x + this.size.height, 0f), w)
                    x += step
                }
            },
    )
}

@Composable
private fun LetterCell(cell: PuzzleCell.Letter, state: BoardState, size: Dp, onClick: () -> Unit) {
    val position = cell.position
    val isActive = position == state.selection.activePosition && !state.isCompleted
    val isWrong = position in state.markedWrong
    val isRevealed = position in state.revealed
    val fill = when {
        isWrong -> GameColors.Wrong
        isActive -> GameColors.Active
        position in state.selectedWord.cells -> GameColors.Word
        else -> GameColors.Letter
    }
    val letter = state.entries[position]
    // Never names the solution: only what the player typed.
    val description = if (letter == null) {
        stringResource(R.string.game_cell_empty)
    } else {
        stringResource(R.string.game_cell_letter, letter.toString())
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .background(fill, CellShape)
            .then(if (isActive) Modifier.border(2.dp, GameColors.ActiveRing, CellShape) else Modifier)
            .drawBehind {
                if (!isActive) drawRect(GameColors.LetterShade, Offset(0f, this.size.height - 2.dp.toPx()), Size(this.size.width, 2.dp.toPx()))
            }
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        if (letter != null) {
            BoardText(
                text = letter.toString(),
                size = size * BoardMetrics.LETTER_SCALE,
                color = when {
                    isWrong -> GameColors.WrongInk
                    isRevealed -> GameColors.Revealed
                    else -> GameColors.LetterInk
                },
            )
        }
        if (isRevealed) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(size * 0.08f)
                    .size(size * 0.11f)
                    .background(GameColors.Revealed, CircleShape),
            )
        }
    }
}

@Composable
private fun ClueCell(cell: PuzzleCell.Clue, state: BoardState, size: Dp, onClick: (Position, Int) -> Unit) {
    val words = cell.wordIds.map(state.grid.wordsById::getValue)
    val double = words.size == 2
    val locale = LocalConfiguration.current.locales[0]
    Column(
        Modifier
            .size(size)
            .background(if (state.selection.wordId in cell.wordIds) GameColors.ClueSelected else GameColors.Clue, CellShape),
    ) {
        words.forEachIndexed { index, word ->
            if (index == 1) Box(Modifier.fillMaxWidth().height(2.dp).background(GameColors.Grid))
            val selectedHalf = double && state.selection.wordId == word.id
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(if (selectedHalf) Modifier.background(GameColors.ClueHalf) else Modifier)
                    .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                        onClick(cell.position, index)
                    }
                    .semantics { contentDescription = word.clue }
                    .padding(horizontal = 2.dp, vertical = 1.dp),
            ) {
                val picture = word.picture
                if (picture != null) {
                    BoardText(picture, size * BoardMetrics.PICTURE_SCALE * (if (double) 0.55f else 1f), Color.Unspecified, bold = false)
                } else {
                    // Display only: the language's own capitals (Turkish "ı" stays dotless).
                    ClueText(
                        word.clue.uppercase(locale),
                        size * if (double) BoardMetrics.DOUBLE_CLUE_SCALE else BoardMetrics.SINGLE_CLUE_SCALE,
                        size,
                    )
                }
            }
        }
    }
}

/** Text tied to the cell size, not to the system font scale, so it always fits the grid. */
@Composable
private fun BoardText(text: String, size: Dp, color: Color, bold: Boolean = true) {
    val style = with(LocalDensity.current) {
        TextStyle(
            color = color,
            fontSize = size.toSp(),
            lineHeight = size.toSp(),
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
        )
    }
    BasicText(text, style = style, maxLines = 1, softWrap = false)
}

/** Shrinks to fit the clue cell; long clues wrap over up to three lines. */
@Composable
private fun ClueText(text: String, max: Dp, cell: Dp) {
    val density = LocalDensity.current
    val style = with(density) {
        TextStyle(
            color = GameColors.ClueInk,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = (max * 1.02f).toSp(),
        )
    }
    val autoSize = with(density) {
        TextAutoSize.StepBased(minFontSize = (cell * BoardMetrics.MIN_CLUE_SCALE).toSp(), maxFontSize = max.toSp())
    }
    BasicText(text, style = style, autoSize = autoSize, maxLines = 3)
}

/** Small arrows on the edge of each clue cell that faces the first letter (docs/GAMEPLAY.md §2). */
@Composable
private fun Arrows(state: BoardState, cell: Dp, modifier: Modifier) {
    Canvas(modifier) {
        val step = (cell + BoardMetrics.Gap).toPx()
        val c = cell.toPx()
        val frame = BoardMetrics.Frame.toPx()
        val a = BoardMetrics.ArrowSize.toPx()
        for (word in state.grid.puzzle.words) {
            val clue = state.grid.cellAt(word.cluePosition) as? PuzzleCell.Clue ?: continue
            val arrow = word.arrowType ?: continue
            val left = frame + word.cluePosition.column * step
            val top = frame + word.cluePosition.row * step
            val half = when {
                clue.wordIds.size == 1 -> 0.5f
                clue.wordIds.indexOf(word.id) == 0 -> 0.25f
                else -> 0.75f
            }
            val startsRight = word.startPosition.column > word.cluePosition.column
            val origin = if (startsRight) Offset(left + c - a, top + c * half - a / 2) else Offset(left + c / 2 - a / 2, top + c - a)
            translate(origin.x, origin.y) { drawArrow(arrow, a) }
        }
    }
}

private fun DrawScope.drawArrow(arrow: ArrowType, size: Float) {
    val u = size / 10
    val points = when (arrow) {
        ArrowType.RIGHT -> listOf(2f to 2f, 9f to 5f, 2f to 8f)
        ArrowType.DOWN -> listOf(2f to 2f, 8f to 2f, 5f to 9f)
        ArrowType.RIGHT_THEN_DOWN -> listOf(1f to 1f, 6f to 1f, 6f to 5f, 8.5f to 5f, 5f to 9.5f, 1.5f to 5f, 4f to 5f, 4f to 3f, 1f to 3f)
        ArrowType.DOWN_THEN_RIGHT -> listOf(1f to 1f, 3f to 1f, 3f to 4f, 5f to 4f, 5f to 1.5f, 9.5f to 5f, 5f to 8.5f, 5f to 6f, 1f to 6f)
    }
    val path = Path().apply {
        points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * u, y * u) else lineTo(x * u, y * u) }
        close()
    }
    drawPath(path, GameColors.Arrow)
}
