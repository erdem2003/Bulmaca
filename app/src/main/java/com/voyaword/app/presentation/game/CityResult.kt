package com.voyaword.app.presentation.game

import androidx.compose.runtime.saveable.Saver
import com.voyaword.app.domain.model.MapProgress

/**
 * What solving a level means for its city.
 *
 * @property solved levels of the city solved once this one is.
 * @property finished this level completes the city and earns its stamp.
 * @property flight the flight to the next city follows.
 */
data class CityResult(val solved: Int, val finished: Boolean, val flight: Boolean) {
    companion object {
        val Saver = Saver<CityResult, List<Any>>(
            save = { listOf(it.solved, it.finished, it.flight) },
            restore = { CityResult(it[0] as Int, it[1] as Boolean, it[2] as Boolean) },
        )

        /** [level] counts from 1 inside the tour of [progress]. */
        fun of(progress: MapProgress, level: Int): CityResult {
            val world = MapProgress.worldOf(level)
            // The stars make no difference here.
            val after = progress.record(level, MapProgress.MAX_STARS)
            val solved = after.completedInWorld(world)
            return CityResult(
                solved = solved,
                finished = solved == MapProgress.LEVELS_PER_WORLD && progress.completedInWorld(world) < solved,
                flight = after.openWorld > progress.openWorld,
            )
        }
    }
}
