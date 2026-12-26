package com.voyaword.app.data.local

import com.voyaword.app.data.model.LevelDto
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Decodes level JSON text. Unknown fields are ignored; missing required fields fail. */
object LevelJson {
    private val json = Json { ignoreUnknownKeys = true }

    /** @throws SerializationException if the text is not valid level JSON. */
    fun decode(text: String): LevelDto = json.decodeFromString(LevelDto.serializer(), text)
}
