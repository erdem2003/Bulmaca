package com.wordala.app.data.mapper

import com.wordala.app.data.model.LevelDto
import com.wordala.app.data.model.PositionDto
import com.wordala.app.data.model.WordDto
import com.wordala.app.domain.model.ClueType
import com.wordala.app.domain.model.Direction
import com.wordala.app.domain.model.Position
import com.wordala.app.domain.model.Puzzle
import com.wordala.app.domain.model.PuzzleWord

/** Thrown when a level's JSON parses but holds a value the domain cannot represent. */
class LevelFormatException(message: String) : IllegalArgumentException(message)

/**
 * Maps level DTOs to the domain. Normalizes answers with [String.uppercase], which is
 * locale-independent (a Turkish device must not turn `i` into `İ`), and fills the default
 * [ClueType]. Rule checks (bounds, arrows, intersections) belong to LevelValidator.
 */
object LevelMapper {
    const val SUPPORTED_SCHEMA_VERSION = 1

    fun toDomain(dto: LevelDto): Puzzle {
        if (dto.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            throw LevelFormatException("Unsupported schemaVersion ${dto.schemaVersion} in level ${dto.id}")
        }
        return Puzzle(
            id = dto.id,
            title = dto.title,
            difficulty = dto.difficulty,
            rows = dto.rows,
            columns = dto.columns,
            words = dto.words.map { it.toDomain(dto.id) },
        )
    }

    fun normalizeAnswer(raw: String): String = raw.trim().uppercase()

    private fun WordDto.toDomain(levelId: Int) = PuzzleWord(
        id = id,
        clue = clue,
        clueType = clueType?.let { parseEnum<ClueType>(it, "clueType", levelId) } ?: ClueType.DEFAULT,
        answer = normalizeAnswer(answer),
        direction = parseEnum<Direction>(direction, "direction", levelId),
        cluePosition = cluePosition.toDomain(),
        startPosition = startPosition.toDomain(),
    )

    private fun PositionDto.toDomain() = Position(row = row, column = column)

    private inline fun <reified T : Enum<T>> WordDto.parseEnum(value: String, field: String, levelId: Int): T =
        enumValues<T>().firstOrNull { it.name == value }
            ?: throw LevelFormatException("Level $levelId, word $id: unknown $field \"$value\"")
}
