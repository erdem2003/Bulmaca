package com.crosspaw.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MapProgressTest {

    private fun completed(count: Int) = MapProgress(List(count) { 3 })

    @Test
    fun `new player can only play level 1`() {
        val p = MapProgress()
        assertEquals(LevelState.CURRENT, p.stateOf(1))
        (2..MapProgress.LEVEL_COUNT).forEach { assertEquals(LevelState.LOCKED, p.stateOf(it)) }
        assertEquals(0, p.totalStars)
    }

    @Test
    fun `completing a level unlocks only the next one`() {
        val p = MapProgress().completeCurrent(2)
        assertEquals(LevelState.COMPLETED, p.stateOf(1))
        assertEquals(2, p.starsOf(1))
        assertEquals(LevelState.CURRENT, p.stateOf(2))
        assertEquals(LevelState.LOCKED, p.stateOf(3))
    }

    @Test
    fun `next world opens after its last level is completed, not before`() {
        assertEquals(0, completed(9).openWorld)
        assertEquals(1, completed(10).openWorld)
        assertEquals(9, completed(99).openWorld)
    }

    @Test
    fun `finishing every level keeps the last world open and changes nothing more`() {
        val p = completed(MapProgress.LEVEL_COUNT)
        assertTrue(p.isFinished)
        assertEquals(MapProgress.LEVEL_COUNT, p.focusLevel)
        assertEquals(MapProgress.WORLD_COUNT - 1, p.openWorld)
        assertEquals(p, p.completeCurrent(3))
    }

    @Test
    fun `invalid star counts are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { MapProgress(listOf(0)) }
        assertThrows(IllegalArgumentException::class.java) { MapProgress(listOf(4)) }
    }

    @Test
    fun `record unlocks the current level and keeps the best result of a replay`() {
        val p = MapProgress().record(1, 2)
        assertEquals(LevelState.CURRENT, p.stateOf(2))
        assertEquals(3, p.record(1, 3).starsOf(1))
        assertEquals(2, p.record(1, 1).starsOf(1))
        assertEquals(p, p.record(5, 3))
    }
}
