package com.voyaword.app.domain.monetization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HintWalletTest {
    @Test
    fun `a new player has three hints`() = assertEquals(3, HintWallet().hints)

    @Test
    fun `spending never goes below zero`() {
        assertEquals(2, HintWallet(3).spend().hints)
        assertEquals(0, HintWallet(0).spend().hints)
    }

    @Test
    fun `an ad gives two hints`() = assertEquals(HintWallet(2, adDay = 5, adsOnDay = 1), HintWallet(0).rewarded(5))

    @Test
    fun `the tenth ad is the last of the day`() {
        var wallet = HintWallet(0)
        repeat(9) { wallet = wallet.rewarded(5) }
        assertTrue(wallet.canWatchAd(5))
        wallet = wallet.rewarded(5)
        assertFalse(wallet.canWatchAd(5))
        assertEquals(20, wallet.hints)
    }

    @Test
    fun `a new day starts counting again`() {
        val full = HintWallet(0, adDay = 5, adsOnDay = 10)
        assertTrue(full.canWatchAd(6))
        assertEquals(1, full.rewarded(6).adsOnDay)
    }
}
