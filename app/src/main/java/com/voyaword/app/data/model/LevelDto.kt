package com.voyaword.app.data.model

import kotlinx.serialization.Serializable

/** Level JSON as stored in assets/levels (docs/LEVEL_DATA_FORMAT.md §4). */
@Serializable
data class LevelDto(
    val schemaVersion: Int,
    val id: Int,
    val difficulty: Int,
    val rows: Int,
    val columns: Int,
    val words: List<WordDto>,
)

@Serializable
data class WordDto(
    val id: String,
    /** Clue text per language code (`en`, `tr`, ...); `en` is the fallback. */
    val clues: Map<String, String>,
    /** Optional emoji asked instead of the text clue. */
    val picture: String? = null,
    val clueType: String? = null,
    val answer: String,
    val direction: String,
    val cluePosition: PositionDto,
    val startPosition: PositionDto,
)

@Serializable
data class PositionDto(
    val row: Int,
    val column: Int,
)
