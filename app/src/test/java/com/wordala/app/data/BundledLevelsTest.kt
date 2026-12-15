package com.wordala.app.data

import com.wordala.app.data.local.LevelJson
import com.wordala.app.data.mapper.LevelMapper
import com.wordala.app.domain.engine.GameAction
import com.wordala.app.domain.engine.GameEngine
import com.wordala.app.domain.engine.PuzzleGridBuilder
import com.wordala.app.domain.validator.LevelValidator
import com.wordala.app.domain.validator.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.text.Normalizer

/** Every level shipped in the app must pass; a level that fails here must not be released. */
class BundledLevelsTest {

    private val files = File("src/main/assets/levels").listFiles { f -> f.name.matches(Regex("level_\\d+\\.json")) }
        .orEmpty().sortedBy { it.name }
    private val levels = files.map { LevelJson.decode(it.readText(Charsets.UTF_8)) }

    @Test
    fun `ids follow the file names and have no gaps`() {
        assertTrue("No levels found", files.isNotEmpty())
        assertEquals(List(files.size) { it + 1 }, levels.map { it.id })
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
