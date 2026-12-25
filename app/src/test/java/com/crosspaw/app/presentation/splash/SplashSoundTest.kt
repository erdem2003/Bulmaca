package com.crosspaw.app.presentation.splash

import android.media.AudioManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashSoundTest {
    @Test
    fun `music plays only when the phone rings and nothing else is playing`() {
        assertTrue(SplashSound.mayPlay(AudioManager.RINGER_MODE_NORMAL, otherMusicActive = false))
        assertFalse(SplashSound.mayPlay(AudioManager.RINGER_MODE_NORMAL, otherMusicActive = true))
        assertFalse(SplashSound.mayPlay(AudioManager.RINGER_MODE_VIBRATE, otherMusicActive = false))
        assertFalse(SplashSound.mayPlay(AudioManager.RINGER_MODE_SILENT, otherMusicActive = false))
    }
}
