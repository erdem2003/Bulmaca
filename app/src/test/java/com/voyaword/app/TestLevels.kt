package com.voyaword.app

import com.voyaword.app.data.local.LevelJson
import com.voyaword.app.data.mapper.LevelMapper
import com.voyaword.app.domain.engine.PuzzleGridBuilder
import com.voyaword.app.domain.model.ClueType
import com.voyaword.app.domain.model.Direction
import com.voyaword.app.domain.model.Position
import com.voyaword.app.domain.model.Puzzle
import com.voyaword.app.domain.model.PuzzleGrid
import com.voyaword.app.domain.model.PuzzleWord

/**
 * The example from docs/LEVEL_DATA_FORMAT.md §7:
 * ```
 *      0 1 2 3 4 5
 * r0   . # . # # #
 * r1   # S A D I B
 * r2   T U N A C U
 * r3   . N # Y E S
 * ```
 */
object TestLevels {
    val sampleText: String =
        checkNotNull(javaClass.getResource("/sample_level.json")) { "sample_level.json is missing" }.readText()

    val sample: Puzzle = LevelMapper.toDomain(LevelJson.decode(sampleText), "tr")
    val sampleGrid: PuzzleGrid = PuzzleGridBuilder.build(sample).getOrThrow()

    /** The sample with one word changed. */
    fun sampleWith(wordId: String, change: (PuzzleWord) -> PuzzleWord): Puzzle =
        sample.copy(words = sample.words.map { if (it.id == wordId) change(it) else it })

    fun word(id: String, answer: String, direction: Direction, clue: Position, start: Position, text: String = "x") =
        PuzzleWord(id, text, ClueType.TRANSLATION, answer, direction, clue, start)
}
