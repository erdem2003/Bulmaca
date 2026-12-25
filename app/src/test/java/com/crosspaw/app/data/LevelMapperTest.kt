package com.crosspaw.app.data

import com.crosspaw.app.data.mapper.LevelFormatException
import com.crosspaw.app.data.mapper.LevelMapper
import com.crosspaw.app.data.model.LevelDto
import com.crosspaw.app.data.model.PositionDto
import com.crosspaw.app.data.model.WordDto
import com.crosspaw.app.domain.model.ClueType
import com.crosspaw.app.domain.model.Direction
import com.crosspaw.app.domain.model.Position
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class LevelMapperTest {

    private val originalLocale = Locale.getDefault()

    @After
    fun restoreLocale() = Locale.setDefault(originalLocale)

    private fun wordDto(
        answer: String = "sun",
        clueType: String? = null,
        direction: String = "DOWN",
    ) = WordDto(
        id = "w01",
        clues = mapOf("en" to "It shines in the day", "tr" to "Güneş"),
        clueType = clueType,
        answer = answer,
        direction = direction,
        cluePosition = PositionDto(0, 1),
        startPosition = PositionDto(1, 1),
    )

    private fun levelDto(vararg words: WordDto, schemaVersion: Int = 2) = LevelDto(
        schemaVersion = schemaVersion,
        id = 1,
        difficulty = 1,
        rows = 4,
        columns = 6,
        words = words.toList(),
    )

    @Test
    fun `answer is upper-cased`() {
        assertEquals("SUN", LevelMapper.toDomain(levelDto(wordDto(answer = "sun")), "tr").words.single().answer)
    }

    @Test
    fun `answer normalization ignores a Turkish default locale`() {
        Locale.setDefault(Locale.forLanguageTag("tr-TR"))
        assertEquals("ICE", LevelMapper.normalizeAnswer("ice"))
        assertEquals("QUIZ", LevelMapper.normalizeAnswer(" quiz "))
    }

    @Test
    fun `missing clueType defaults to TRANSLATION`() {
        assertEquals(ClueType.TRANSLATION, LevelMapper.toDomain(levelDto(wordDto(clueType = null)), "tr").words.single().clueType)
    }

    @Test
    fun `explicit clueType is kept`() {
        val word = LevelMapper.toDomain(levelDto(wordDto(clueType = "EN_SYNONYM")), "tr").words.single()
        assertEquals(ClueType.EN_SYNONYM, word.clueType)
    }

    @Test
    fun `positions and direction are mapped`() {
        val word = LevelMapper.toDomain(levelDto(wordDto()), "tr").words.single()
        assertEquals(Direction.DOWN, word.direction)
        assertEquals(Position(0, 1), word.cluePosition)
        assertEquals(Position(1, 1), word.startPosition)
    }

    @Test
    fun `clue is taken in the requested language with its characters intact`() {
        assertEquals("Güneş", LevelMapper.toDomain(levelDto(wordDto()), "tr").words.single().clue)
    }

    @Test
    fun `unsupported language falls back to English`() {
        assertEquals("It shines in the day", LevelMapper.toDomain(levelDto(wordDto()), "ja").words.single().clue)
    }

    @Test(expected = LevelFormatException::class)
    fun `clue without the language or English is rejected`() {
        LevelMapper.toDomain(levelDto(wordDto().copy(clues = mapOf("tr" to "Güneş"))), "de")
    }

    @Test(expected = LevelFormatException::class)
    fun `unknown direction is rejected`() {
        LevelMapper.toDomain(levelDto(wordDto(direction = "LEFT")), "tr")
    }

    @Test(expected = LevelFormatException::class)
    fun `unknown clueType is rejected`() {
        LevelMapper.toDomain(levelDto(wordDto(clueType = "RIDDLE")), "tr")
    }

    @Test(expected = LevelFormatException::class)
    fun `unsupported schema version is rejected`() {
        LevelMapper.toDomain(levelDto(wordDto(), schemaVersion = 1), "tr")
    }
}
