package com.crosspaw.app.presentation.splash

import android.media.AudioManager
import com.crosspaw.app.domain.model.GameSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun `the recording follows the settings`() {
        fun of(music: Boolean, effects: Boolean) = SplashSound.Recording.of(GameSettings(music, effects))
        assertEquals(SplashSound.Recording.FULL, of(music = true, effects = true))
        assertEquals(SplashSound.Recording.MUSIC, of(music = true, effects = false))
        assertEquals(SplashSound.Recording.EFFECTS, of(music = false, effects = true))
        assertNull(of(music = false, effects = false))
    }
}
