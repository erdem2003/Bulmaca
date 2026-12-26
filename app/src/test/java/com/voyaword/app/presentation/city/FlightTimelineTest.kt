package com.voyaword.app.presentation.city

import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.Tour
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FlightTimelineTest {
    private val legs = Tour.entries.flatMap { it.cities.zipWithNext() }

    private fun timeline(leg: Pair<City, City>) = FlightTimeline(leg.first.point, leg.second.point)

    @Test
    fun `every flight starts at the old city and ends at the new one`() = legs.forEach { leg ->
        val t = timeline(leg)
        assertEquals(leg.first.point, t.at(0f).plane)
        assertEquals(t.to.x, t.at(t.totalMs).plane.x, 0.5f)
        assertEquals(t.to.y, t.at(t.totalMs).plane.y, 0.5f)
    }

    @Test
    fun `everything has settled at the end`() = legs.forEach { leg ->
        val end = timeline(leg).let { it.at(it.totalMs) }
        assertEquals(1f, end.card, 0.001f)
        assertEquals(1f, end.title, 0.001f)
        assertEquals(1f, end.arrival, 0.001f)
        assertEquals(0f, end.planeScale, 0.001f)
        assertEquals(0f, end.stampAlpha, 0.001f)
    }

    @Test
    fun `a pause in the middle does not skip the rest of the flight`() {
        val t = timeline(legs.first())
        assertEquals(1000f + FlightTimeline.MAX_FRAME_MS, t.advance(1000f, 60_000f), 0.001f)
        assertEquals(1016f, t.advance(1000f, 16f), 0.001f)
        assertEquals(t.totalMs, t.advance(t.totalMs - 1f, 16f), 0.001f)
    }

    @Test
    fun `title and card are off screen at the start`() {
        val start = timeline(legs.first()).at(0f)
        assertTrue(start.title <= 0.001f)
        assertTrue(start.card <= 0.001f)
    }

    @Test
    fun `sydney to new york crosses the pacific`() {
        val t = FlightTimeline(City.SYDNEY.point, City.NEW_YORK.point)
        assertTrue(t.to.x > City.SYDNEY.point.x)
        assertEquals(City.NEW_YORK.point.x + WorldMap.WIDTH, t.to.x, 0.01f)
    }

    @Test
    fun `cities are grouped by tour`() = Tour.entries.forEach { tour ->
        assertEquals(List(MapProgress.WORLD_COUNT) { tour }, tour.cities.map { it.tour })
        assertEquals(tour.cities.first(), City.ofLevel(tour.levelId(1)))
        assertEquals(tour.cities.first(), City.ofLevel(tour.levelId(10)))
    }

    @Test
    fun `every city with levels has a country outline`() {
        val outlines = File("src/main/res/raw/city_countries.txt").readLines().size
        val flown = Tour.entries.flatMap { t -> t.cities.filter { it.stop > 0 && MapProgress(levelCount = t.levelCount).hasLevels(it.stop) } }
        assertTrue(flown.all { it.ordinal < outlines })
    }

    @Test
    fun `flights stay short`() = legs.forEach { assertTrue(timeline(it).totalMs <= 6_700f) }

    @Test
    fun `the camera needs few map tiles`() = legs.forEach { leg ->
        val tiles = visibleTiles(timeline(leg), DesignUnits.WIDTH, DesignUnits.HEIGHT)
        assertTrue("$leg: $tiles", tiles.size in 1..8)
    }
}
