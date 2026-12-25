package com.crosspaw.app.domain.model

/** State of one level on the map. */
enum class LevelState { COMPLETED, CURRENT, LOCKED }

/**
 * The player's position on the level map. Levels are numbered from 1; every
 * [LEVELS_PER_WORLD] levels form one world, and a world opens when the one before it is finished.
 *
 * @property stars best star count of each completed level, level 1 first.
 */
data class MapProgress(val stars: List<Int> = emptyList()) {

    init {
        require(stars.size <= LEVEL_COUNT) { "More results than levels: ${stars.size}" }
        require(stars.all { it in 1..MAX_STARS }) { "Stars must be 1..$MAX_STARS: $stars" }
    }

    val currentLevel: Int get() = stars.size + 1
    val totalStars: Int get() = stars.sum()
    val isFinished: Boolean get() = stars.size == LEVEL_COUNT

    /** The level the map focuses on: the current one, or the last one when all are done. */
    val focusLevel: Int get() = currentLevel.coerceAtMost(LEVEL_COUNT)

    /** Index of the furthest world the player may see. */
    val openWorld: Int get() = worldOf(focusLevel)

    fun stateOf(level: Int): LevelState = when {
        level < currentLevel -> LevelState.COMPLETED
        level == currentLevel -> LevelState.CURRENT
        else -> LevelState.LOCKED
    }

    fun starsOf(level: Int): Int = stars.getOrElse(level - 1) { 0 }

    /** Records the result of the current level and unlocks the next one. */
    fun completeCurrent(earned: Int): MapProgress = if (isFinished) this else copy(stars = stars + earned)

    /**
     * Records a solved level: the current one unlocks the next, a replayed one keeps its best
     * result. Locked levels cannot be solved and are ignored.
     */
    fun record(level: Int, earned: Int): MapProgress = when (stateOf(level)) {
        LevelState.CURRENT -> completeCurrent(earned)
        LevelState.COMPLETED -> copy(stars = stars.mapIndexed { i, s -> if (i == level - 1) maxOf(s, earned) else s })
        LevelState.LOCKED -> this
    }

    companion object {
        const val LEVELS_PER_WORLD = 10
        const val WORLD_COUNT = 10
        const val LEVEL_COUNT = LEVELS_PER_WORLD * WORLD_COUNT
        const val MAX_STARS = 3

        fun worldOf(level: Int): Int = (level - 1) / LEVELS_PER_WORLD
    }
}
