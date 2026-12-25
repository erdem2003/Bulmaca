package com.crosspaw.app.domain.validator

import com.crosspaw.app.domain.model.Position
import com.crosspaw.app.domain.model.Puzzle
import com.crosspaw.app.domain.model.PuzzleWord
import com.crosspaw.app.domain.validator.LevelValidationError.ClueLetterOverlap
import com.crosspaw.app.domain.validator.LevelValidationError.ClueOutOfBounds
import com.crosspaw.app.domain.validator.LevelValidationError.ConflictingLetters
import com.crosspaw.app.domain.validator.LevelValidationError.DuplicateAnswer
import com.crosspaw.app.domain.validator.LevelValidationError.DuplicateStart
import com.crosspaw.app.domain.validator.LevelValidationError.DuplicateWordId
import com.crosspaw.app.domain.validator.LevelValidationError.InvalidAnswer
import com.crosspaw.app.domain.validator.LevelValidationError.InvalidArrow
import com.crosspaw.app.domain.validator.LevelValidationError.InvalidClue
import com.crosspaw.app.domain.validator.LevelValidationError.InvalidDimensions
import com.crosspaw.app.domain.validator.LevelValidationError.LevelIdMismatch
import com.crosspaw.app.domain.validator.LevelValidationError.SameDirectionOverlap
import com.crosspaw.app.domain.validator.LevelValidationError.TooFewWords
import com.crosspaw.app.domain.validator.LevelValidationError.TooManyClues
import com.crosspaw.app.domain.validator.LevelValidationError.WordOutOfBounds

/** Limits a level must respect. */
object LevelLimits {
    val ROWS = 2..12
    val COLUMNS = 2..9
    const val MIN_ANSWER_LENGTH = 2
    const val MAX_CLUE_LENGTH = 40
    const val MAX_CLUES_PER_CELL = 2
    const val MIN_WORDS = 2
}

/** Checks a level against every rule and reports all problems at once, not just the first. */
object LevelValidator {

    /** @param expectedId the number in the file name, when known. */
    fun validate(puzzle: Puzzle, expectedId: Int? = null): ValidationResult {
        val errors = buildList {
            checkLevel(puzzle, expectedId)
            puzzle.words.forEach { checkWord(puzzle, it) }
            checkClueCells(puzzle.words)
            checkLetterCells(puzzle.words)
        }
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    private fun MutableList<LevelValidationError>.checkLevel(puzzle: Puzzle, expectedId: Int?) {
        if (puzzle.id < 1 || (expectedId != null && puzzle.id != expectedId)) add(LevelIdMismatch(expectedId, puzzle.id))
        if (puzzle.rows !in LevelLimits.ROWS || puzzle.columns !in LevelLimits.COLUMNS) {
            add(InvalidDimensions(puzzle.rows, puzzle.columns))
        }
        if (puzzle.words.size < LevelLimits.MIN_WORDS) add(TooFewWords(puzzle.words.size))
        repeated(puzzle.words.map { it.id }).forEach { add(DuplicateWordId(it)) }
        repeated(puzzle.words.map { it.answer }).forEach { add(DuplicateAnswer(it)) }
    }

    private fun MutableList<LevelValidationError>.checkWord(puzzle: Puzzle, word: PuzzleWord) {
        if (word.answer.length < LevelLimits.MIN_ANSWER_LENGTH || word.answer.any { it !in 'A'..'Z' }) {
            add(InvalidAnswer(word.id, word.answer))
        }
        if (word.clue.isBlank() || word.clue.length > LevelLimits.MAX_CLUE_LENGTH) add(InvalidClue(word.id))
        if (!puzzle.contains(word.cluePosition)) add(ClueOutOfBounds(word.id, word.cluePosition))
        word.cells.firstOrNull { !puzzle.contains(it) }?.let { add(WordOutOfBounds(word.id, it)) }
        if (word.arrowType == null) add(InvalidArrow(word.id, word.cluePosition, word.startPosition))
    }

    private fun MutableList<LevelValidationError>.checkClueCells(words: List<PuzzleWord>) {
        val clueCells = words.groupBy { it.cluePosition }
        for ((position, sharing) in clueCells) {
            if (sharing.size > LevelLimits.MAX_CLUES_PER_CELL) add(TooManyClues(position, sharing.size))
            if (repeated(sharing.map { it.startPosition }).isNotEmpty()) add(DuplicateStart(position))
        }
        for (word in words) {
            word.cells.filter { it in clueCells }.forEach { add(ClueLetterOverlap(it, word.id)) }
        }
    }

    private fun MutableList<LevelValidationError>.checkLetterCells(words: List<PuzzleWord>) {
        val seen = mutableMapOf<Position, MutableList<Pair<PuzzleWord, Char>>>()
        for (word in words) {
            word.cells.forEachIndexed { i, position ->
                val letter = word.answer[i]
                val others = seen.getOrPut(position) { mutableListOf() }
                for ((other, otherLetter) in others) {
                    if (otherLetter != letter) add(ConflictingLetters(position, other.id, word.id))
                    if (other.direction == word.direction) add(SameDirectionOverlap(other.id, word.id, position))
                }
                others += word to letter
            }
        }
    }

    private fun <T> repeated(values: List<T>): Set<T> = values.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
}
