package com.voyaword.app.presentation.splash

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import com.voyaword.app.R
import com.voyaword.app.VoyawordApp
import com.voyaword.app.domain.model.GameSettings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The opening music for as long as it is needed: it stops when the app leaves the screen and is
 * freed once its last note has faded, [SplashSound.TAIL_MS] after the scene is [finished].
 */
@Composable
fun rememberSplashSound(finished: Boolean): SplashSound? {
    val context = LocalContext.current
    var sound by remember { mutableStateOf(if (finished) null else SplashSound(context)) }
    val current = sound ?: return null
    DisposableEffect(current) { onDispose { current.release() } }
    LaunchedEffect(current) {
        current.load((context.applicationContext as VoyawordApp).container.settings.settings.first())
    }
    LifecycleStartEffect(current) { onStopOrDispose { current.pause() } }
    LaunchedEffect(finished) {
        if (finished) {
            delay(SplashSound.TAIL_MS)
            sound = null
        }
    }
    return current
}

/**
 * Music of the opening scene ("Oyuncak kutusu" with effects), composed to the times in
 * [SplashTimeline]. The final chord is a sound of its own, so it falls exactly on the opening
 * tiles even when a slow phone falls behind the music.
 *
 * Stays silent when the phone is muted or set to vibrate, and when the user is already
 * listening to something, or has turned music and effects off.
 */
class SplashSound(private val context: Context) {
    private var pool: SoundPool? = null
    private var released = false
    private val loaded = CompletableDeferred<Boolean>()
    private var scene = 0
    private var opening = 0
    private var playing = false

    /** Loads the recording that fits the [settings]. */
    fun load(settings: GameSettings) {
        val recording = Recording.of(settings)
        val audio = context.getSystemService(AudioManager::class.java)
        if (!released && recording != null && mayPlay(audio.ringerMode, audio.isMusicActive)) {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attributes).build().apply {
                var waiting = 2
                setOnLoadCompleteListener { _, _, status ->
                    if (status != 0) loaded.complete(false) else if (--waiting == 0) loaded.complete(true)
                }
                scene = load(context, recording.scene, 1)
                opening = load(context, recording.opening, 1)
            }
        } else {
            loaded.complete(false)
        }
    }

    /** Starts the music. False when the scene must go on without it. */
    suspend fun start(): Boolean {
        val ready = withTimeoutOrNull(LOAD_TIMEOUT_MS) { loaded.await() } ?: false
        playing = ready && pool?.play(scene, VOLUME, VOLUME, 1, 0, 1f) != 0
        return playing
    }

    /** The final chord; only follows music that was started. */
    fun open() {
        if (playing) pool?.play(opening, VOLUME, VOLUME, 1, 0, 1f)
    }

    fun pause() {
        pool?.autoPause()
        playing = false
    }

    fun release() {
        released = true
        pool?.release()
        pool = null
    }

    /** The same scene with music and effects, or with only one of them. */
    enum class Recording(@RawRes val scene: Int, @RawRes val opening: Int) {
        FULL(R.raw.splash_scene, R.raw.splash_opening),
        MUSIC(R.raw.splash_scene_music, R.raw.splash_opening_music),
        EFFECTS(R.raw.splash_scene_effects, R.raw.splash_opening_effects),
        ;

        companion object {
            fun of(settings: GameSettings): Recording? = when {
                settings.music && settings.effects -> FULL
                settings.music -> MUSIC
                settings.effects -> EFFECTS
                else -> null
            }
        }
    }

    companion object {
        private const val LOAD_TIMEOUT_MS = 600L
        private const val VOLUME = 0.8f

        /** The final chord lasts 3 s from the opening of the tiles; the scene ends 0.9 s into it. */
        const val TAIL_MS = 2_500L

        fun mayPlay(ringerMode: Int, otherMusicActive: Boolean): Boolean =
            ringerMode == AudioManager.RINGER_MODE_NORMAL && !otherMusicActive
    }
}
