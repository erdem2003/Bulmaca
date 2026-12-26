package com.voyaword.app.domain.engine

/** Star thresholds: the most hints that still earn the given number of stars. */
object StarRules {
    const val MAX_HINTS_FOR_THREE_STARS = 0
    const val MAX_HINTS_FOR_TWO_STARS = 2
}

/** Stars depend only on the hints used, so the check mode and the time taken never matter. */
object StarCalculator {
    fun starsFor(hintsUsed: Int): Int = when {
        hintsUsed <= StarRules.MAX_HINTS_FOR_THREE_STARS -> 3
        hintsUsed <= StarRules.MAX_HINTS_FOR_TWO_STARS -> 2
        else -> 1
    }
}
