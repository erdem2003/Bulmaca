package com.voyaword.app.domain.validator

import com.voyaword.app.domain.model.Position

/** One broken level rule; the V-xx codes are described in docs/LEVEL_DATA_FORMAT.md §6. */
sealed interface LevelValidationError {
    /** V-02 */
    data class LevelIdMismatch(val expected: Int?, val id: Int) : LevelValidationError

    /** V-03 */
    data class InvalidDimensions(val rows: Int, val columns: Int) : LevelValidationError

    /** V-05 */
    data class DuplicateWordId(val wordId: String) : LevelValidationError

    /** V-06 */
    data class InvalidAnswer(val wordId: String, val answer: String) : LevelValidationError

    /** V-07 */
    data class ClueOutOfBounds(val wordId: String, val position: Position) : LevelValidationError

    /** V-08 */
    data class WordOutOfBounds(val wordId: String, val position: Position) : LevelValidationError

    /** V-09 */
    data class InvalidArrow(val wordId: String, val clue: Position, val start: Position) : LevelValidationError

    /** V-10 */
    data class ClueLetterOverlap(val position: Position, val wordId: String) : LevelValidationError

    /** V-11 */
    data class ConflictingLetters(val position: Position, val wordA: String, val wordB: String) : LevelValidationError

    /** V-12 */
    data class TooManyClues(val position: Position, val count: Int) : LevelValidationError

    /** V-12 */
    data class DuplicateStart(val position: Position) : LevelValidationError

    /** V-13 */
    data class InvalidClue(val wordId: String) : LevelValidationError

    /** V-14 */
    data class SameDirectionOverlap(val wordA: String, val wordB: String, val position: Position) : LevelValidationError

    /** V-15 */
    data class DuplicateAnswer(val answer: String) : LevelValidationError

    /** V-16 */
    data class TooFewWords(val count: Int) : LevelValidationError
}

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(val errors: List<LevelValidationError>) : ValidationResult
}
