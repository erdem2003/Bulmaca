package com.voyaword.app.presentation.city

private const val VOWELS = "aeıioöuü"

/** Names whose ending is spoken differently from how the last vowel suggests. */
private val FRONT_EXCEPTIONS = setOf("Seul", "Stockholm")

/** "Roma" becomes "Roma’ya", "Paris" becomes "Paris’e": the Turkish "to" form of a city name. */
fun turkishDative(name: String): String =
    name + "’" + (if (turkishLower(name).last() in VOWELS) "y" else "") + turkishVowel(name)

/** "Roma" becomes "Roma’dan", "Paris" becomes "Paris’ten": the Turkish "from" form of a city name. */
fun turkishAblative(name: String): String =
    name + "’" + (if (turkishLower(name).last() in VOICELESS) "t" else "d") + turkishVowel(name) + "n"

private const val VOICELESS = "fstkçşhp"

private fun turkishLower(name: String) = name.map { if (it == 'I') 'ı' else if (it == 'İ') 'i' else it.lowercaseChar() }

/** The a or e of the ending, after the last vowel of the name. */
private fun turkishVowel(name: String): String {
    val vowel = turkishLower(name).lastOrNull { it in VOWELS } ?: 'e'
    return if (name !in FRONT_EXCEPTIONS && vowel in "aıou") "a" else "e"
}
