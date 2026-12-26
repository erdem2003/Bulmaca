package com.voyaword.app.data

import com.voyaword.app.data.local.LevelJson
import com.voyaword.app.data.mapper.LevelMapper
import com.voyaword.app.domain.engine.GameAction
import com.voyaword.app.domain.engine.GameEngine
import com.voyaword.app.domain.engine.PuzzleGridBuilder
import com.voyaword.app.domain.model.Direction
import com.voyaword.app.domain.model.Position
import com.voyaword.app.domain.model.Tour
import com.voyaword.app.domain.validator.LevelValidator
import com.voyaword.app.domain.validator.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.text.Normalizer

/** Every level shipped in the app must pass; a level that fails here must not be released. */
class BundledLevelsTest {

    private val files = File("src/main/assets/levels").listFiles { f -> f.name.matches(Regex("level_\\d+\\.json")) }
        .orEmpty().sortedBy { it.nameWithoutExtension.substringAfter('_').toInt() }
    private val levels = files.map { LevelJson.decode(it.readText(Charsets.UTF_8)) }

    @Test
    fun `ids follow the file names and match the tours`() {
        assertTrue("No levels found", files.isNotEmpty())
        assertEquals(Tour.entries.flatMap { t -> List(t.levelCount) { t.levelId(it + 1) } }, levels.map { it.id })
        assertEquals(levels.map { "level_%03d.json".format(it.id) }, files.map { it.name })
    }

    @Test
    fun `every level is valid in every language`() {
        for (level in levels) for (language in LevelMapper.CLUE_LANGUAGES) {
            val result = LevelValidator.validate(LevelMapper.toDomain(level, language), level.id)
            assertEquals("Level ${level.id} ($language)", ValidationResult.Valid, result)
        }
    }

    @Test
    fun `every clue exists in all languages and never contains the answer`() {
        for (level in levels) for (word in level.words) {
            val where = "Level ${level.id} ${word.answer}"
            assertEquals(where, LevelMapper.CLUE_LANGUAGES.toSet(), word.clues.keys)
            word.clues.forEach { (language, clue) ->
                val plain = Normalizer.normalize(clue.uppercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
                assertTrue("$where ($language): $clue", word.answer !in plain.split(Regex("[^A-Z]+")))
            }
        }
    }

    /**
     * Letters that touch read as one run, so every run of two or more letters, across or down,
     * must be exactly one answer. Otherwise the player sees strings like "MOONT" that are no word.
     */
    @Test
    fun `every run of letters on the board is exactly one word`() {
        for (level in levels) {
            val puzzle = LevelMapper.toDomain(level, "en")
            val letters = puzzle.words.flatMap { it.cells }.toSet()
            for (direction in Direction.entries) {
                val words = puzzle.words.filter { it.direction == direction }.map { it.cells }.toSet()
                val back = { p: Position -> Position(p.row - direction.rowStep, p.column - direction.columnStep) }
                val ahead = { p: Position -> Position(p.row + direction.rowStep, p.column + direction.columnStep) }
                for (start in letters.filter { back(it) !in letters && ahead(it) in letters }) {
                    val run = generateSequence(start) { ahead(it).takeIf { next -> next in letters } }.toList()
                    assertTrue("Level ${level.id}: letters at $run ($direction) are not one word", run in words)
                }
            }
        }
    }

    @Test
    fun `no answer repeats in the first 30 levels`() {
        val repeated = levels.take(30).flatMap { it.words }.groupingBy { it.answer }.eachCount().filterValues { it > 1 }
        assertEquals(emptyMap<String, Int>(), repeated)
    }

    @Test
    fun `every level can be solved through the engine`() {
        for (level in levels) {
            val grid = PuzzleGridBuilder.build(LevelMapper.toDomain(level, "en")).getOrThrow()
            val done = grid.puzzle.words.fold(GameEngine.start(grid)) { state, word ->
                word.cells.foldIndexed(state) { i, s, cell ->
                    if (cell in s.entries) {
                        s
                    } else {
                        GameEngine.reduce(
                            GameEngine.reduce(s, GameAction.SelectCell(cell)),
                            GameAction.InputLetter(word.answer[i]),
                        )
                    }
                }
            }
            assertTrue("Level ${level.id}", done.isCompleted)
        }
    }
}
