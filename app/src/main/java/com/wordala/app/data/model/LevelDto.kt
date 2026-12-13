package com.wordala.app.data.model

import kotlinx.serialization.Serializable

/** Level JSON as stored in assets/levels (docs/LEVEL_DATA_FORMAT.md §4). */
@Serializable
data class LevelDto(
    val schemaVersion: Int,
    val id: Int,
    val title: String,
    val difficulty: Int,
    val rows: Int,
    val columns: Int,
    val words: List<WordDto>,
)

@Serializable
data class WordDto(
    val id: String,
    val clue: String,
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
