package com.voyaword.app.presentation.game

import com.voyaword.app.domain.model.MapProgress
import org.junit.Assert.assertEquals
import org.junit.Test

class CityResultTest {
    private fun solved(count: Int, levels: Int = MapProgress.LEVEL_COUNT) = MapProgress(List(count) { 2 }, levels)

    @Test
    fun `a level in the middle fills one more part`() =
        assertEquals(CityResult(solved = 7, finished = false, flight = false), CityResult.of(solved(16), 17))

    @Test
    fun `the tenth level finishes the city and starts the flight`() =
        assertEquals(CityResult(solved = 10, finished = true, flight = true), CityResult.of(solved(9), 10))

    @Test
    fun `playing an old level again changes nothing`() {
        assertEquals(CityResult(solved = 10, finished = false, flight = false), CityResult.of(solved(12), 10))
        assertEquals(CityResult(solved = 5, finished = false, flight = false), CityResult.of(solved(5), 2))
    }

    @Test
    fun `the last city with levels is finished without a flight`() =
        assertEquals(CityResult(solved = 10, finished = true, flight = false), CityResult.of(solved(9, levels = 10), 10))
}
