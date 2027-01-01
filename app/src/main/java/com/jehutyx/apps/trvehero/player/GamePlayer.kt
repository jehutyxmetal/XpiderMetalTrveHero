package com.jehutyx.apps.trvehero.player

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioTrackBufferSizeProvider
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Plays the song of the game. Everything here runs in the main thread. */
@Singleton
class GamePlayer @Inject constructor(@ApplicationContext private val context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: ExoPlayer? = null
    private var dipJob: Job? = null
    private var vibrato: VibratoProcessor? = null

    val positionMs: Long get() = player?.currentPosition ?: 0L

    /** False also when a call, or another app, takes the sound. */
    val isWanted: Boolean
        get() = player?.let { it.playWhenReady && it.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE } == true

    val isAtEnd: Boolean get() = player?.let { it.playbackState == Player.STATE_ENDED } ?: true
    val hasFailed: Boolean get() = player?.let { it.playerError != null } ?: true

    /** Gets [uri] ready in silence, to play it from [fromMs]. @param canVibrate for [vibrate] to do something @param goesRound whether it begins again at its end */
    @OptIn(UnstableApi::class)
    fun begin(uri: String, fromMs: Long, canVibrate: Boolean = false, goesRound: Boolean = false) {
        release()
        // The place of a second in an MP3 is usually only a guess, and the notes would not match
        val extractors = DefaultExtractorsFactory().setMp3ExtractorFlags(Mp3Extractor.FLAG_ENABLE_INDEX_SEEKING)
        val attributes = AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build()
        vibrato = if (canVibrate) VibratoProcessor() else null
        player = ExoPlayer.Builder(context, vibrato?.let(::TremblingRenderers) ?: DefaultRenderersFactory(context))
            .setMediaSourceFactory(DefaultMediaSourceFactory(context, extractors))
            .setAudioAttributes(attributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(uri), fromMs)
                if (goesRound) repeatMode = Player.REPEAT_MODE_ONE
                prepare()
            }
    }

    /** With little sound waiting to be heard: what the finger does would come too late after the usual half a second. */
    @OptIn(UnstableApi::class)
    private inner class TremblingRenderers(private val vibrato: VibratoProcessor) : DefaultRenderersFactory(context) {
        override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean): AudioSink {
            val waiting = DefaultAudioTrackBufferSizeProvider.Builder().setMinPcmBufferDurationUs(WAITING_US).setMaxPcmBufferDurationUs(WAITING_US).build()
            return DefaultAudioSink.Builder(context).setAudioProcessors(arrayOf(vibrato)).setAudioTrackBufferSizeProvider(waiting).build()
        }
    }

    /** The song trembles, from 0 to 1, until it is told something else. */
    fun vibrate(depth: Float) {
        vibrato?.depth = depth
    }

    fun play() {
        player?.play()
    }

    fun pause() {
        restoreVolume()
        vibrate(0f)
        player?.pause()
    }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
    }

    /** The music goes down for a moment, after a mistake. Again from the beginning if it was already low. */
    fun dip() {
        val current = player ?: return
        dipJob?.cancel()
        current.volume = LOW
        dipJob = scope.launch {
            delay(DIP_MS)
            for (step in 1..STEPS) {
                current.volume = LOW + (1f - LOW) * step / STEPS
                delay(STEP_MS)
            }
        }
    }

    private fun restoreVolume() {
        dipJob?.cancel()
        dipJob = null
        player?.volume = 1f
    }

    fun release() {
        dipJob?.cancel()
        dipJob = null
        player?.release()
        player = null
        vibrato = null
    }

    /** Whether it sounds through Bluetooth, which takes longer to be heard. */
    fun isBluetooth(): Boolean =
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in BLUETOOTH }

    private companion object {
        val BLUETOOTH = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_HEARING_AID, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER
        )

        /** Less would stop the sound in a phone that is busy. */
        const val WAITING_US = 120_000
        const val LOW = 0.3f
        const val DIP_MS = 140L
        const val STEPS = 6
        const val STEP_MS = 20L
    }
}
