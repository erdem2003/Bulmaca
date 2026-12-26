package com.crosspaw.app.data.local

import com.crosspaw.app.domain.model.MapProgress
import com.crosspaw.app.domain.model.Position
import com.crosspaw.app.domain.model.SavedBoard

/**
 * Turns progress into short strings for storage and back. Reading is forgiving: anything that
 * does not parse is dropped instead of crashing, so a damaged save at worst loses that part.
 */
object ProgressCodec {

    fun encodeStars(progress: MapProgress): String = progress.stars.joinToString(",")

    fun decodeStars(text: String?, levelCount: Int = MapProgress.LEVEL_COUNT): MapProgress {
        // Levels are solved in order, so reading stops at the first value that is not a star count.
        val stars = text.orEmpty().split(",").map { it.trim().toIntOrNull() }
            .takeWhile { it != null && it in 1..MapProgress.MAX_STARS }
            .map { it!! }
            .take(levelCount)
        return MapProgress(stars, levelCount)
    }

    /** `level|row,col,X;row,col,Y|row,col;...|hints` */
    fun encodeBoard(board: SavedBoard): String = listOf(
        board.levelId.toString(),
        board.entries.entries.joinToString(";") { "${it.key.row},${it.key.column},${it.value}" },
        board.revealed.joinToString(";") { "${it.row},${it.column}" },
        board.hintsUsed.toString(),
    ).joinToString("|")

    fun decodeBoard(text: String?): SavedBoard? = runCatching {
        val parts = text!!.split("|")
        require(parts.size == 4)
        val entries = parts[1].split(";").filter { it.isNotBlank() }.associate { item ->
            val p = item.split(",")
            val letter = p[2].single()
            require(letter in 'A'..'Z')
            Position(p[0].toInt(), p[1].toInt()) to letter
        }
        val revealed = parts[2].split(";").filter { it.isNotBlank() }.map { item ->
            val p = item.split(",")
            Position(p[0].toInt(), p[1].toInt())
        }.toSet()
        SavedBoard(parts[0].toInt(), entries, revealed, parts[3].toInt().coerceAtLeast(0))
    }.getOrNull()
}
