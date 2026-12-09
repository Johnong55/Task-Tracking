package com.kinetic.app.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.kinetic.app.R
import com.kinetic.app.domain.model.AmbientSoundscape

/**
 * 100% offline audio engine combining:
 * - [SoundPool] for zero-latency tactile mechanical ticks, ignition thumps, and milestone chimes.
 * - Media3 [ExoPlayer] for gapless looping procedural ambient soundscapes bundled in `res/raw`.
 */
class AmbientSoundEngine(context: Context) {

    private val appContext = context.applicationContext

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val tickSoundId: Int = soundPool.load(appContext, R.raw.sfx_tick, 1)
    private val igniteSoundId: Int = soundPool.load(appContext, R.raw.sfx_ignite, 1)
    private val completeSoundId: Int = soundPool.load(appContext, R.raw.sfx_complete, 1)

    private var exoPlayer: ExoPlayer? = null
    private var activeSoundscape: AmbientSoundscape = AmbientSoundscape.OFF

    fun playRotaryTick(isMajorDetent: Boolean) {
        val volume = if (isMajorDetent) 0.55f else 0.30f
        val rate = if (isMajorDetent) 1.0f else 1.18f
        soundPool.play(tickSoundId, volume, volume, 1, 0, rate)
    }

    fun playIgnitionCommit() {
        soundPool.play(igniteSoundId, 0.85f, 0.85f, 1, 0, 1.0f)
    }

    fun playMilestoneComplete() {
        soundPool.play(completeSoundId, 0.80f, 0.80f, 1, 0, 1.0f)
    }

    fun setAmbientSoundscape(soundscape: AmbientSoundscape, volume: Float = 0.65f) {
        if (soundscape == activeSoundscape && exoPlayer?.isPlaying == true) {
            exoPlayer?.volume = volume.coerceIn(0f, 1f)
            return
        }
        activeSoundscape = soundscape

        if (soundscape == AmbientSoundscape.OFF) {
            stopAmbient()
            return
        }

        val rawResId = when (soundscape) {
            AmbientSoundscape.RAIN -> R.raw.ambient_rain
            AmbientSoundscape.CLOCKWORK -> R.raw.ambient_clockwork
            AmbientSoundscape.BROWN_NOISE -> R.raw.ambient_brown_noise
            AmbientSoundscape.OFF -> return
        }

        val player = exoPlayer ?: ExoPlayer.Builder(appContext).build().also { created ->
            created.repeatMode = Player.REPEAT_MODE_ONE
            exoPlayer = created
        }

        val uri = Uri.parse("android.resource://${appContext.packageName}/$rawResId")
        player.setMediaItem(MediaItem.fromUri(uri))
        player.volume = volume.coerceIn(0f, 1f)
        player.prepare()
        player.playWhenReady = true
    }

    fun setAmbientVolume(volume: Float) {
        exoPlayer?.volume = volume.coerceIn(0f, 1f)
    }

    fun stopAmbient() {
        activeSoundscape = AmbientSoundscape.OFF
        exoPlayer?.pause()
        exoPlayer?.clearMediaItems()
    }

    fun release() {
        stopAmbient()
        exoPlayer?.release()
        exoPlayer = null
        soundPool.release()
    }
}
