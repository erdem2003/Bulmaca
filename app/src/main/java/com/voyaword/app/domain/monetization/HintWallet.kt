package com.voyaword.app.domain.monetization

/**
 * The player's hints and how many of them came from rewarded ads today (docs/MONETIZATION.md §4).
 * Days are plain numbers that grow by one at local midnight.
 */
data class HintWallet(val hints: Int = STARTING_HINTS, val adDay: Long = 0, val adsOnDay: Int = 0) {

    fun spend(): HintWallet = copy(hints = (hints - 1).coerceAtLeast(0))

    fun canWatchAd(today: Long): Boolean = adsWatched(today) < MAX_ADS_PER_DAY

    /** An ad watched to its reward. It counts even at the limit, because the player did watch it. */
    fun rewarded(today: Long): HintWallet = HintWallet(hints + HINTS_PER_AD, today, adsWatched(today) + 1)

    private fun adsWatched(today: Long) = if (adDay == today) adsOnDay else 0

    companion object {
        /** Hints a new player starts with. */
        const val STARTING_HINTS = 3
        const val HINTS_PER_AD = 2
        const val MAX_ADS_PER_DAY = 10
    }
}
