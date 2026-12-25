package com.crosspaw.app.presentation.splash

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import com.crosspaw.app.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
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
 * listening to something.
 */
class SplashSound(context: Context) {
    private val pool: SoundPool?
    private val loaded = CompletableDeferred<Boolean>()
    private var scene = 0
    private var opening = 0
    private var playing = false

    init {
        val audio = context.getSystemService(AudioManager::class.java)
        if (mayPlay(audio.ringerMode, audio.isMusicActive)) {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attributes).build().apply {
                var waiting = 2
                setOnLoadCompleteListener { _, _, status ->
                    if (status != 0) loaded.complete(false) else if (--waiting == 0) loaded.complete(true)
                }
                scene = load(context, R.raw.splash_scene, 1)
                opening = load(context, R.raw.splash_opening, 1)
            }
        } else {
            pool = null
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
        pool?.release()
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
