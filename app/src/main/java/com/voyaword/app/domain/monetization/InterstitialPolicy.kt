package com.voyaword.app.domain.monetization

/**
 * When a full-screen ad may appear between two levels. Only levels played in a row count: the
 * counter lives as long as the app runs. Times are milliseconds of any clock that only goes forward.
 */
data class InterstitialPolicy(val levelsSinceAd: Int = 0, val lastFullScreenAd: Long? = null) {

    fun levelSolved(): InterstitialPolicy = copy(levelsSinceAd = levelsSinceAd + 1)

    /** [cityFinished]: the postcard and the flight follow, and an ad must not cut into them. */
    fun canShow(now: Long, cityFinished: Boolean): Boolean =
        !cityFinished && levelsSinceAd >= LEVELS_BETWEEN_ADS &&
            (lastFullScreenAd == null || now - lastFullScreenAd >= MIN_GAP_MS)

    fun interstitialShown(now: Long): InterstitialPolicy = InterstitialPolicy(0, now)

    /** An ad for hints keeps the next interstitial away for a while, but not the count of levels. */
    fun rewardedShown(now: Long): InterstitialPolicy = copy(lastFullScreenAd = now)

    companion object {
        const val LEVELS_BETWEEN_ADS = 4
        const val MIN_GAP_MS = 120_000L
    }
}
