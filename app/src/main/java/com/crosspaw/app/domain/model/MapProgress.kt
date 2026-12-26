package com.crosspaw.app.domain.model

/** State of one level on the map. */
enum class LevelState { COMPLETED, CURRENT, LOCKED }

/**
 * The player's position in one [Tour]. Levels are numbered from 1; every
 * [LEVELS_PER_WORLD] levels form one world (shown as a city), and a world opens when the one before it is finished.
 *
 * @property stars best star count of each completed level, level 1 first.
 * @property levelCount levels that exist so far; the worlds after them stay locked.
 */
data class MapProgress(val stars: List<Int> = emptyList(), val levelCount: Int = LEVEL_COUNT) {

    init {
        require(stars.size <= levelCount) { "More results than levels: ${stars.size}" }
        require(stars.all { it in 1..MAX_STARS }) { "Stars must be 1..$MAX_STARS: $stars" }
    }

    val currentLevel: Int get() = stars.size + 1
    val totalStars: Int get() = stars.sum()
    val isFinished: Boolean get() = stars.size == levelCount

    /** The level the map focuses on: the current one, or the last one when all are done. */
    val focusLevel: Int get() = currentLevel.coerceAtMost(levelCount)

    /** Index of the furthest world the player may see. */
    val openWorld: Int get() = worldOf(focusLevel)

    fun stateOf(level: Int): LevelState = when {
        level < currentLevel -> LevelState.COMPLETED
        level == currentLevel && !isFinished -> LevelState.CURRENT
        else -> LevelState.LOCKED
    }

    fun starsOf(level: Int): Int = stars.getOrElse(level - 1) { 0 }

    /** False for a world whose levels do not exist yet. */
    fun hasLevels(world: Int): Boolean = firstLevelOf(world) <= levelCount

    /** Same three states for a whole world. */
    fun stateOfWorld(world: Int): LevelState = when {
        world < openWorld || (isFinished && world == openWorld) -> LevelState.COMPLETED
        world == openWorld -> LevelState.CURRENT
        else -> LevelState.LOCKED
    }

    fun starsOfWorld(world: Int): Int = stars.drop(world * LEVELS_PER_WORLD).take(LEVELS_PER_WORLD).sum()

    fun completedInWorld(world: Int): Int = (stars.size - world * LEVELS_PER_WORLD).coerceIn(0, LEVELS_PER_WORLD)

    /** The level of a finished world to play again: the first one with a star missing, or its first level. */
    fun nextToImprove(world: Int): Int {
        val levels = firstLevelOf(world) until firstLevelOf(world) + LEVELS_PER_WORLD
        return levels.firstOrNull { starsOf(it) < MAX_STARS } ?: levels.first
    }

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

        fun firstLevelOf(world: Int): Int = world * LEVELS_PER_WORLD + 1

        /** Position of a level inside its world, 1..[LEVELS_PER_WORLD]. */
        fun numberInWorld(level: Int): Int = (level - 1) % LEVELS_PER_WORLD + 1
    }
}
