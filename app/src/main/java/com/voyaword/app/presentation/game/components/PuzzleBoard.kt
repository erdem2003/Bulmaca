package com.voyaword.app.presentation.game.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import com.voyaword.app.R
import com.voyaword.app.domain.engine.AnswerChecker
import com.voyaword.app.domain.model.ArrowType
import com.voyaword.app.domain.model.BoardState
import com.voyaword.app.domain.model.Position
import com.voyaword.app.domain.model.PuzzleCell
import com.voyaword.app.presentation.city.DesignUnits
import kotlin.math.min

/** Sizes of the board, as parts of one cell step (cell and gap) unless given in design units. */
object BoardMetrics {
    const val MAX_STEP = 150
    const val PANEL_PADDING = 20
    const val PANEL_CORNER = 48
    const val PANEL_EDGE = 3
    const val GAP = 0.047f
    const val CORNER = 0.17f
    const val LIP = 0.06f
    const val RING = 0.05f
    const val ARROW = 0.33f
    const val LETTER = 0.58f
    const val PICTURE = 0.54f
    const val CLUE = 0.235f
    const val DOUBLE_CLUE = 0.2f
    const val MIN_CLUE = 0.1f
}

/**
 * The puzzle grid on a frosted glass panel. Cells grow to fill the space they are given, up to
 * [BoardMetrics.MAX_STEP], so a bigger level gets smaller cells. Arrows are drawn above the cells,
 * on the edge between the clue and the first letter.
 *
 * @param glass draws the panel behind the cells.
 * @param panelModifier is applied to the panel itself, not to the space around it.
 */
@Composable
fun PuzzleBoard(
    state: BoardState,
    u: DesignUnits,
    onCell: (Position) -> Unit,
    onClue: (Position, Int) -> Unit,
    glass: @Composable Modifier.() -> Modifier,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    panelModifier: Modifier = Modifier,
) {
    val puzzle = state.grid.puzzle
    val solved = remember(state.grid, state.entries) {
        puzzle.words.filter { AnswerChecker.isWordCorrect(state.grid, state.entries, it) }
    }
    val solvedIds = remember(solved) { solved.map { it.id }.toSet() }
    val solvedCells = remember(solved) { solved.flatMap { it.cells }.toSet() }
    BoxWithConstraints(modifier, contentAlignment = alignment) {
        val padding = u(BoardMetrics.PANEL_PADDING)
        val byWidth = (maxWidth - padding * 2) / puzzle.columns
        val byHeight = (maxHeight - padding * 2) / puzzle.rows
        val step = min(u(BoardMetrics.MAX_STEP), min(byWidth, byHeight))
        Box(panelModifier.glass().padding(padding)) {
            Column {
                state.grid.cells.forEach { row ->
                    Row {
                        row.forEach { cell ->
                            Box(Modifier.size(step).padding(step * BoardMetrics.GAP / 2)) {
                                when (cell) {
                                    is PuzzleCell.Empty -> EmptyCell(step)
                                    is PuzzleCell.Letter -> LetterCell(cell, state, step, cell.position in solvedCells) { onCell(cell.position) }
                                    is PuzzleCell.Clue -> ClueCell(cell, state, step, solvedIds, onClue)
                                }
                            }
                        }
                    }
                }
            }
            Arrows(state, step, Modifier.matchParentSize())
        }
    }
}

@Composable
private fun EmptyCell(step: Dp) {
    Box(Modifier.fillMaxSize().drawBehind { drawGlassTile(GameColors.Empty, GameColors.EmptyEdge, step.toPx()) })
}

private class TileLook(val face: List<Color>, val lip: Color, val ink: Color)

private val LetterLook = TileLook(GameColors.Letter, GameColors.LetterLip, GameColors.Ink)
private val WordLook = TileLook(GameColors.Word, GameColors.WordLip, GameColors.Ink)
private val SolvedLook = TileLook(GameColors.Solved, GameColors.SolvedLip, GameColors.Ink)
private val WrongLook = TileLook(GameColors.Wrong, GameColors.WrongLip, GameColors.WrongInk)
private val RevealedLook = TileLook(GameColors.Revealed, GameColors.RevealedLip, GameColors.RevealedInk)

@Composable
private fun LetterCell(cell: PuzzleCell.Letter, state: BoardState, step: Dp, isSolved: Boolean, onClick: () -> Unit) {
    val position = cell.position
    val isActive = position == state.selection.activePosition && !state.isCompleted
    val isRevealed = position in state.revealed
    val look = when {
        position in state.markedWrong -> WrongLook
        isSolved -> SolvedLook
        isRevealed -> RevealedLook
        isActive -> LetterLook
        position in state.selectedWord.cells -> WordLook
        else -> LetterLook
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
            .fillMaxSize()
            .drawBehind {
                val s = step.toPx()
                drawTile(look, s)
                if (isActive) {
                    val ring = s * BoardMetrics.RING
                    drawRoundRect(
                        GameColors.ActiveRing, Offset(ring / 2, ring / 2), Size(size.width - ring, size.height - ring),
                        CornerRadius(s * BoardMetrics.CORNER - ring / 2), Stroke(ring),
                    )
                    if (letter == null) {
                        val h = s * 0.055f
                        drawRoundRect(GameColors.ActiveRing, Offset(size.width * 0.28f, size.height * 0.8f - h), Size(size.width * 0.44f, h), CornerRadius(h / 2))
                    }
                }
            }
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        if (letter != null) BoardText(letter.toString(), step * BoardMetrics.LETTER, look.ink)
        if (isRevealed) {
            Box(Modifier.align(Alignment.TopEnd).padding(step * 0.03f)) { BoardText(HINT_MARK, step * 0.2f, Color.Unspecified, bold = false) }
        }
    }
}

private const val HINT_MARK = "\uD83D\uDCA1"

@Composable
private fun ClueCell(cell: PuzzleCell.Clue, state: BoardState, step: Dp, solvedIds: Set<String>, onClick: (Position, Int) -> Unit) {
    val words = cell.wordIds.map(state.grid.wordsById::getValue)
    val double = words.size == 2
    val isSelected = state.selection.wordId in cell.wordIds && !state.isCompleted
    val isDone = solvedIds.containsAll(cell.wordIds)
    Column(
        Modifier.fillMaxSize().drawBehind {
            val s = step.toPx()
            when {
                isSelected -> {
                    drawGlassTile(GameColors.ClueSelected, GameColors.ClueRing, s, BoardMetrics.RING)
                }
                else -> drawGlassTile(if (isDone) GameColors.ClueDone else GameColors.Clue, GameColors.ClueEdge, s)
            }
        },
    ) {
        words.forEachIndexed { index, word ->
            if (index == 1) Box(Modifier.fillMaxWidth().padding(horizontal = step * 0.06f).height(step * 0.02f).background(GameColors.ClueEdge))
            // In a double cell the clue that is not selected steps back.
            val faded = word.id in solvedIds || (double && isSelected && state.selection.wordId != word.id)
            val startsRight = word.startPosition.column > word.cluePosition.column
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                        onClick(cell.position, index)
                    }
                    .semantics { contentDescription = word.clue }
                    .alpha(if (faded) 0.75f else 1f)
                    // Room for the arrow that sits on the edge.
                    .padding(start = step * 0.05f, end = step * if (startsRight) 0.13f else 0.05f, bottom = step * if (startsRight || double) 0f else 0.06f),
            ) {
                val picture = word.picture
                if (picture != null) {
                    BoardText(picture, step * BoardMetrics.PICTURE * (if (double) 0.6f else 1f), Color.Unspecified, bold = false)
                } else {
                    ClueText(word.clue, step, step * if (double) BoardMetrics.DOUBLE_CLUE else BoardMetrics.CLUE)
                }
            }
        }
    }
}

/** A raised tile: colored face with a darker lower lip. */
private fun DrawScope.drawTile(look: TileLook, step: Float) {
    val radius = CornerRadius(step * BoardMetrics.CORNER)
    drawRoundRect(look.lip, cornerRadius = radius)
    drawRoundRect(Brush.verticalGradient(look.face), size = Size(size.width, size.height - step * BoardMetrics.LIP), cornerRadius = radius)
}

/** A see-through tile with a fine edge. */
private fun DrawScope.drawGlassTile(fill: Color, edge: Color, step: Float, edgeWidth: Float = 0.02f) {
    val radius = step * BoardMetrics.CORNER
    val w = step * edgeWidth
    drawRoundRect(fill, cornerRadius = CornerRadius(radius))
    drawRoundRect(edge, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(radius - w / 2), Stroke(w))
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

/** Shrinks until its longest word fits on one line, so words are never broken in the middle. */
@Composable
private fun ClueText(text: String, step: Dp, max: Dp) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(contentAlignment = Alignment.Center) {
        val style = remember(text, max, constraints, density) {
            val full = with(density) { max.toSp() }
            val style = TextStyle(Color.White, full, FontWeight.Bold, textAlign = TextAlign.Center)
            // A hyphen stays at the end of its line, so it is measured with the part before it.
            val parts = text.replace("-", "- ").split(' ')
            // Letters do not shrink exactly with the font size, so the result is measured again.
            var fitted = style
            repeat(3) {
                val longest = parts.maxOf { measurer.measure(it, fitted, softWrap = false).size.width }
                val share = min(1f, constraints.maxWidth * 0.98f / longest.coerceAtLeast(1))
                fitted = fitted.copy(fontSize = fitted.fontSize * share)
            }
            fitted
        }
        val smallest = with(density) { (step * BoardMetrics.MIN_CLUE).toSp() }
        BasicText(
            text = text,
            style = style.copy(lineHeight = 1.05.em),
            autoSize = TextAutoSize.StepBased(minFontSize = if (smallest < style.fontSize) smallest else style.fontSize * 0.9f, maxFontSize = style.fontSize),
            maxLines = 3,
        )
    }
}

/** Round arrows between each clue and its first letter (docs/GAMEPLAY.md §2). */
@Composable
private fun Arrows(state: BoardState, step: Dp, modifier: Modifier) {
    Canvas(modifier) {
        val s = step.toPx()
        for (word in state.grid.puzzle.words) {
            val clue = state.grid.cellAt(word.cluePosition) as? PuzzleCell.Clue ?: continue
            val arrow = word.arrowType ?: continue
            val left = word.cluePosition.column * s
            val top = word.cluePosition.row * s
            val half = when {
                clue.wordIds.size == 1 -> 0.5f
                clue.wordIds.indexOf(word.id) == 0 -> 0.25f
                else -> 0.75f
            }
            val startsRight = word.startPosition.column > word.cluePosition.column
            drawArrow(arrow, if (startsRight) Offset(left + s, top + s * half) else Offset(left + s / 2, top + s), s * BoardMetrics.ARROW)
        }
    }
}

/** Half the side of the square the arrow lines are given in. */
private const val ARROW_HALF = 20f
private val RightLines = listOf(listOf(4f to 20f, 30f to 20f), listOf(20f to 9f, 32f to 20f, 20f to 31f))
private val RightThenDownLines = listOf(listOf(5f to 10f, 22f to 10f, 22f to 29f), listOf(12f to 20f, 22f to 31f, 32f to 20f))

private fun DrawScope.drawArrow(arrow: ArrowType, center: Offset, diameter: Float) {
    drawCircle(Color.White, diameter / 2, center)
    drawCircle(GameColors.Arrow, diameter * 0.43f, center)
    // The downward arrows are the rightward ones mirrored on the diagonal.
    val (lines, mirrored) = when (arrow) {
        ArrowType.RIGHT -> RightLines to false
        ArrowType.DOWN -> RightLines to true
        ArrowType.RIGHT_THEN_DOWN -> RightThenDownLines to false
        ArrowType.DOWN_THEN_RIGHT -> RightThenDownLines to true
    }
    val scale = diameter / 76f
    val path = Path().apply {
        for (line in lines) {
            line.forEachIndexed { i, (a, b) ->
                val x = center.x + ((if (mirrored) b else a) - ARROW_HALF) * scale
                val y = center.y + ((if (mirrored) a else b) - ARROW_HALF) * scale
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
    }
    drawPath(path, GameColors.Ink, style = Stroke(7 * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
