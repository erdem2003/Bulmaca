package com.voyaword.app.presentation.city

private const val VOWELS = "aeıioöuü"

/** Names whose ending is spoken differently from how the last vowel suggests. */
private val FRONT_EXCEPTIONS = setOf("Seul", "Stockholm")

/** "Roma" becomes "Roma’ya", "Paris" becomes "Paris’e": the Turkish "to" form of a city name. */
fun turkishDative(name: String): String {
    val lower = name.map { if (it == 'I') 'ı' else if (it == 'İ') 'i' else it.lowercaseChar() }
    val vowel = lower.lastOrNull { it in VOWELS } ?: 'e'
    val ending = if (name !in FRONT_EXCEPTIONS && vowel in "aıou") "a" else "e"
    return name + "’" + (if (lower.last() in VOWELS) "y" else "") + ending
}
