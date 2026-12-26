package com.voyaword.app.data.repository

import android.content.res.AssetManager
import com.voyaword.app.data.local.LevelJson
import com.voyaword.app.data.mapper.LevelMapper
import com.voyaword.app.domain.engine.PuzzleGridBuilder
import com.voyaword.app.domain.model.PuzzleGrid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loads the levels shipped in `assets/levels`. A missing or broken level becomes a failure, never a crash. */
class LevelRepository(private val assets: AssetManager) {

    /** @param language ISO 639-1 code of the app language; clues fall back to English. */
    suspend fun load(levelId: Int, language: String): Result<PuzzleGrid> = withContext(Dispatchers.IO) {
        runCatching {
            val text = assets.open(fileName(levelId)).bufferedReader(Charsets.UTF_8).use { it.readText() }
            LevelMapper.toDomain(LevelJson.decode(text), language)
        }.mapCatching { PuzzleGridBuilder.build(it).getOrThrow() }
    }

    private fun fileName(levelId: Int) = "levels/level_%03d.json".format(levelId)
}
