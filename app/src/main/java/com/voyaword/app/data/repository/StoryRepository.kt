package com.voyaword.app.data.repository

import android.content.res.AssetManager
import com.voyaword.app.domain.model.Story
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Reads the postcards in `assets/stories.json`, made by `tools/make_stories.py`. */
class StoryRepository(private val assets: AssetManager) {

    /** @param city name of the `City` entry. Null when the city has no postcard yet. */
    suspend fun load(city: String, language: String): Story? = withContext(Dispatchers.IO) {
        runCatching { decode(assets.open(FILE).bufferedReader(Charsets.UTF_8).use { it.readText() })[city]?.let { of(it, language) } }.getOrNull()
    }

    companion object {
        const val FILE = "stories.json"
        const val ENGLISH = "en"

        /** City name, then language, then text. */
        fun decode(text: String): Map<String, Map<String, String>> = Json.decodeFromString(text)

        fun of(texts: Map<String, String>, language: String): Story =
            Story.parse(texts.getValue(ENGLISH), if (language == ENGLISH) null else texts[language])
    }
}
