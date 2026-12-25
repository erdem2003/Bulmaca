package com.crosspaw.app.domain.engine

import com.crosspaw.app.domain.model.Position
import com.crosspaw.app.domain.model.Puzzle
import com.crosspaw.app.domain.model.PuzzleCell
import com.crosspaw.app.domain.model.PuzzleGrid
import com.crosspaw.app.domain.validator.LevelValidationError
import com.crosspaw.app.domain.validator.LevelValidator
import com.crosspaw.app.domain.validator.ValidationResult

/** Thrown (inside [Result]) when a level breaks the rules; carries every problem found. */
class InvalidLevelException(val levelId: Int, val errors: List<LevelValidationError>) :
    IllegalArgumentException("Level $levelId is invalid: ${errors.joinToString()}")

/** Turns a level definition into the board that is played. Never builds an invalid level. */
object PuzzleGridBuilder {

    fun build(puzzle: Puzzle): Result<PuzzleGrid> {
        val result = LevelValidator.validate(puzzle)
        if (result is ValidationResult.Invalid) {
            return Result.failure(InvalidLevelException(puzzle.id, result.errors))
        }
        val clues = puzzle.words.groupBy { it.cluePosition }
        val letters = mutableMapOf<Position, PuzzleCell.Letter>()
        for (word in puzzle.words) {
            word.cells.forEachIndexed { i, position ->
                val ids = letters[position]?.wordIds.orEmpty() + word.id
                letters[position] = PuzzleCell.Letter(position, word.answer[i], ids)
            }
        }
        val cells = List(puzzle.rows) { row ->
            List(puzzle.columns) { column ->
                val position = Position(row, column)
                letters[position]
                    ?: clues[position]?.let { words ->
                        // The word starting to the right is the top clue, the one starting below the bottom clue.
                        PuzzleCell.Clue(position, words.sortedBy { it.startPosition.row }.map { it.id })
                    }
                    ?: PuzzleCell.Empty(position)
            }
        }
        return Result.success(PuzzleGrid(puzzle, cells, puzzle.words.associateBy { it.id }))
    }
}
