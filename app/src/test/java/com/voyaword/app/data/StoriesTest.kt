package com.voyaword.app.data

import com.voyaword.app.data.local.LevelJson
import com.voyaword.app.data.mapper.LevelMapper
import com.voyaword.app.data.repository.StoryRepository
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.Tour
import com.voyaword.app.presentation.city.City
import com.voyaword.app.presentation.city.cities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StoriesTest {

    private val assets = File("src/main/assets")
    private val stories = StoryRepository.decode(File(assets, StoryRepository.FILE).readText(Charsets.UTF_8))

    @Test
    fun `every city with levels has a postcard in every language`() {
        val playable = Tour.entries.flatMap { it.cities.take(it.levelCount / MapProgress.LEVELS_PER_WORLD) }.map { it.name }
        assertEquals(playable.toSet(), stories.keys)
        stories.forEach { (city, texts) ->
            assertEquals(city, LevelMapper.CLUE_LANGUAGES.toSet(), texts.keys)
            texts.forEach { (language, text) -> assertTrue("$city $language", text.isNotBlank() && (language == "en" || '*' !in text)) }
        }
    }

    @Test
    fun `marked words were learned in that city`() {
        for (tour in Tour.entries) for (city in tour.cities) {
            val texts = stories[city.name] ?: continue
            val first = city.stop * MapProgress.LEVELS_PER_WORLD + 1
            val words = (first until first + MapProgress.LEVELS_PER_WORLD).flatMap { level ->
                val file = File(assets, "levels/level_%03d.json".format(tour.levelId(level)))
                LevelJson.decode(file.readText(Charsets.UTF_8)).words.map { it.answer }
            }.toSet()
            val learned = StoryRepository.of(texts, "tr").parts.filter { it.learned }.map { it.text.uppercase() }
            assertTrue("$city has too few learned words", learned.size >= 6)
            assertEquals(city.name, emptyList<String>(), learned.filter { it !in words })
        }
    }

    @Test
    fun `english readers get no translation and the spoken text has no marks`() {
        val texts = stories.getValue(City.LONDON.name)
        assertNull(StoryRepository.of(texts, "en").translation)
        assertTrue('*' !in StoryRepository.of(texts, "en").english)
    }
}
