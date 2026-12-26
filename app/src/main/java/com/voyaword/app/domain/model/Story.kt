package com.voyaword.app.domain.model

/** A piece of a postcard text; [learned] marks a word from the puzzles of that city. */
data class StoryPart(val text: String, val learned: Boolean)

/** The postcard of a city: English text and its translation (null when the player reads English). */
data class Story(val parts: List<StoryPart>, val translation: String?) {

    /** The English text without marks, for reading aloud. */
    val english: String get() = parts.joinToString("") { it.text }

    companion object {
        /** Splits `The *clock* is old.` at its marks. */
        fun parse(marked: String, translation: String?): Story =
            Story(marked.split('*').mapIndexed { i, text -> StoryPart(text, i % 2 == 1) }.filter { it.text.isNotEmpty() }, translation)
    }
}
