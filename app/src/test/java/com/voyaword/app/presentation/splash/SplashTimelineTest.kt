package com.voyaword.app.presentation.splash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashTimelineTest {
    private val phone = WipeGrid(columns = 7, rows = 17)
    private val grids = listOf(phone, WipeGrid(7, 15), WipeGrid(23, 15), WipeGrid(12, 15))

    private fun WipeGrid.poses(timeMs: Float) =
        (0 until rows).flatMap { r -> (0 until columns).map { c -> SplashTimeline.wipePose(beat(r, c).progress(timeMs)) } }

    @Test
    fun `transition tiles hide the whole screen when home is placed underneath`() {
        for (grid in grids) for (pose in grid.poses(SplashTimeline.COVERED_MS)) {
            assertTrue(pose.scale >= 1f)
            assertEquals(0f, pose.rotation, 0f)
            assertEquals(0f, pose.roundness, 0f)
        }
    }

    @Test
    fun `no transition tile is left at the end`() {
        for (grid in grids) for (pose in grid.poses(SplashTimeline.END_MS)) assertEquals(0f, pose.scale, 0.001f)
    }

    @Test
    fun `globe starts below the screen and lands exactly in place`() {
        assertEquals(1_500f, SplashTimeline.jumpPose(0f).offsetY, 0.01f)
        assertEquals(JumpPose(0f, 1f, 1f), SplashTimeline.jumpPose(1f))
    }

    @Test
    fun `picture is complete before the transition starts and in the still version`() {
        val start = SplashTimeline.wipeTile(0f).startMs
        val lastLetter = SplashTimeline.letter(780).endMs
        for (end in listOf(lastLetter, SplashTimeline.Globe.endMs, SplashTimeline.globeTile(3).endMs, SplashTimeline.landmark(4).endMs, SplashTimeline.Flight.endMs, SplashTimeline.BarFill.endMs)) {
            assertTrue(end <= start)
        }
        assertTrue(SplashTimeline.Flight.endMs <= SplashTimeline.STILL_MS)
    }
}
