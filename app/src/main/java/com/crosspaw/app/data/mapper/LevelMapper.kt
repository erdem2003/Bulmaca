package com.crosspaw.app.data.mapper

import com.crosspaw.app.data.model.LevelDto
import com.crosspaw.app.data.model.PositionDto
import com.crosspaw.app.data.model.WordDto
import com.crosspaw.app.domain.model.ClueType
import com.crosspaw.app.domain.model.Direction
import com.crosspaw.app.domain.model.Position
import com.crosspaw.app.domain.model.Puzzle
import com.crosspaw.app.domain.model.PuzzleWord

/** Thrown when a level's JSON parses but holds a value the domain cannot represent. */
class LevelFormatException(message: String) : IllegalArgumentException(message)

/**
 * Maps level DTOs to the domain. Normalizes answers with [String.uppercase], which is
 * locale-independent (a Turkish device must not turn `i` into `İ`), and fills the default
 * [ClueType]. Rule checks (bounds, arrows, intersections) belong to LevelValidator.
 */
object LevelMapper {
    const val SUPPORTED_SCHEMA_VERSION = 2

    /** Languages every clue must be written in; the first one is the fallback. */
    val CLUE_LANGUAGES = listOf("en", "tr", "es", "pt", "fr", "de", "it")

    /** @param language ISO 639-1 code of the app language, e.g. `tr`; unsupported ones get English clues. */
    fun toDomain(dto: LevelDto, language: String): Puzzle {
        if (dto.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            throw LevelFormatException("Unsupported schemaVersion ${dto.schemaVersion} in level ${dto.id}")
        }
        return Puzzle(
            id = dto.id,
            difficulty = dto.difficulty,
            rows = dto.rows,
            columns = dto.columns,
            words = dto.words.map { it.toDomain(dto.id, language) },
        )
    }

    fun normalizeAnswer(raw: String): String = raw.trim().uppercase()

    private fun WordDto.toDomain(levelId: Int, language: String) = PuzzleWord(
        id = id,
        clue = clues[language] ?: clues[CLUE_LANGUAGES.first()]
            ?: throw LevelFormatException("Level $levelId, word $id: no clue for \"$language\" or English"),
        clueType = clueType?.let { parseEnum<ClueType>(it, "clueType", levelId) } ?: ClueType.DEFAULT,
        answer = normalizeAnswer(answer),
        direction = parseEnum<Direction>(direction, "direction", levelId),
        cluePosition = cluePosition.toDomain(),
        startPosition = startPosition.toDomain(),
        picture = picture?.takeIf { it.isNotBlank() },
    )

    private fun PositionDto.toDomain() = Position(row = row, column = column)

    private inline fun <reified T : Enum<T>> WordDto.parseEnum(value: String, field: String, levelId: Int): T =
        enumValues<T>().firstOrNull { it.name == value }
            ?: throw LevelFormatException("Level $levelId, word $id: unknown $field \"$value\"")
}
