package com.voyaword.app.domain.monetization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterstitialPolicyTest {
    private fun solved(levels: Int, start: InterstitialPolicy = InterstitialPolicy()) =
        (1..levels).fold(start) { policy, _ -> policy.levelSolved() }

    @Test
    fun `ad comes after the fourth level in a row`() {
        assertFalse(solved(3).canShow(0, cityFinished = false))
        assertTrue(solved(4).canShow(0, cityFinished = false))
    }

    @Test
    fun `counting starts again after an ad`() {
        val shown = solved(4).interstitialShown(0)
        assertEquals(0, shown.levelsSinceAd)
        assertFalse(solved(3, shown).canShow(1_000_000, cityFinished = false))
        assertTrue(solved(4, shown).canShow(1_000_000, cityFinished = false))
    }

    @Test
    fun `finished city waits for the next level`() {
        val policy = solved(4)
        assertFalse(policy.canShow(0, cityFinished = true))
        assertTrue(policy.levelSolved().canShow(0, cityFinished = false))
    }

    @Test
    fun `no ad within two minutes of an ad for hints`() {
        val policy = solved(4).rewardedShown(10_000)
        assertFalse(policy.canShow(10_000 + InterstitialPolicy.MIN_GAP_MS - 1, cityFinished = false))
        assertTrue(policy.canShow(10_000 + InterstitialPolicy.MIN_GAP_MS, cityFinished = false))
    }
}
