package com.crosspaw.app.domain.validator

import com.crosspaw.app.TestLevels.sample
import com.crosspaw.app.TestLevels.sampleWith
import com.crosspaw.app.TestLevels.word
import com.crosspaw.app.domain.model.Direction.DOWN
import com.crosspaw.app.domain.model.Direction.RIGHT
import com.crosspaw.app.domain.model.Position
import com.crosspaw.app.domain.model.Puzzle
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelValidatorTest {

    private fun errorsOf(puzzle: Puzzle, expectedId: Int? = null): List<LevelValidationError> =
        when (val result = LevelValidator.validate(puzzle, expectedId)) {
            ValidationResult.Valid -> emptyList()
            is ValidationResult.Invalid -> result.errors
        }

    private fun assertReports(error: LevelValidationError, puzzle: Puzzle) {
        val errors = errorsOf(puzzle)
        assertTrue("Expected $error in $errors", error in errors)
    }

    @Test
    fun `sample level is valid`() = assertEquals(emptyList<LevelValidationError>(), errorsOf(sample, expectedId = 1))

    @Test
    fun `V-02 id must be positive and match the file`() {
        assertEquals(listOf(LevelIdMismatch(3, 1)), errorsOf(sample, expectedId = 3))
        assertReports(LevelIdMismatch(null, 0), sample.copy(id = 0))
    }

    @Test
    fun `V-03 dimensions are limited`() {
        assertReports(InvalidDimensions(13, 6), sample.copy(rows = 13))
        assertReports(InvalidDimensions(4, 10), sample.copy(columns = 10))
    }

    @Test
    fun `V-05 word ids are unique`() =
        assertReports(DuplicateWordId("w01"), sampleWith("w02") { it.copy(id = "w01") })

    @Test
    fun `V-06 answers are A-Z and at least two letters`() {
        assertReports(InvalidAnswer("w06", "TÜNA"), sampleWith("w06") { it.copy(answer = "TÜNA") })
        assertReports(InvalidAnswer("w06", "T"), sampleWith("w06") { it.copy(answer = "T") })
    }

    @Test
    fun `V-07 clue cell is inside the grid`() =
        assertReports(
            ClueOutOfBounds("w01", Position(-1, 1)),
            sampleWith("w01") { it.copy(cluePosition = Position(-1, 1), startPosition = Position(0, 1)) },
        )

    @Test
    fun `V-09 only four clue to start offsets are allowed`() =
        assertReports(
            InvalidArrow("w01", Position(0, 1), Position(2, 1)),
            sampleWith("w01") { it.copy(startPosition = Position(2, 1)) },
        )

    @Test
    fun `V-08 V-10 V-11 are all reported for one misplaced word`() {
        val errors = errorsOf(
            sampleWith("w07") { it.copy(cluePosition = Position(3, 3), startPosition = Position(3, 4)) },
        )
        assertTrue(WordOutOfBounds("w07", Position(3, 6)) in errors)
        assertTrue(ClueLetterOverlap(Position(3, 3), "w02") in errors)
        assertTrue(ConflictingLetters(Position(3, 4), "w03", "w07") in errors)
    }

    @Test
    fun `V-11 crossing words agree on the letter`() =
        assertReports(
            ConflictingLetters(Position(1, 3), "w02", "w05"),
            sampleWith("w05") { it.copy(answer = "SAT") },
        )

    @Test
    fun `V-12 a clue cell holds at most two clues with different starts`() {
        val third = word("w08", "TO", RIGHT, Position(1, 0), Position(2, 0))
        val errors = errorsOf(sample.copy(words = sample.words + third))
        assertTrue(TooManyClues(Position(1, 0), 3) in errors)
        assertTrue(DuplicateStart(Position(1, 0)) in errors)
    }

    @Test
    fun `V-13 clue text is present and short`() {
        assertReports(InvalidClue("w01"), sampleWith("w01") { it.copy(clue = " ") })
        assertReports(InvalidClue("w01"), sampleWith("w01") { it.copy(clue = "a".repeat(41)) })
    }

    @Test
    fun `V-14 words in the same direction do not share cells`() {
        val puzzle = Puzzle(
            1, 1, 5, 2,
            listOf(
                word("a", "TEA", DOWN, Position(0, 0), Position(1, 0)),
                word("b", "AS", DOWN, Position(2, 0), Position(3, 0)),
            ),
        )
        assertReports(SameDirectionOverlap("a", "b", Position(3, 0)), puzzle)
    }

    @Test
    fun `V-15 an answer is used once`() =
        assertReports(DuplicateAnswer("SUN"), sampleWith("w04") { it.copy(answer = "SUN") })

    @Test
    fun `V-16 a level has at least two words`() =
        assertReports(TooFewWords(1), sample.copy(words = sample.words.take(1)))
}
