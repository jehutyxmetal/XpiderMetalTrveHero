package com.jehutyx.apps.trvehero.player

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.jehutyx.apps.trvehero.core.game.GameSound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Plays the sounds of the game over the song. They are made before, because the first number can't wait for them. Everything here runs in the main thread. */
class GameSoundPlayer @Inject constructor() {
    private var samples: Map<GameSound, ShortArray> = emptyMap()

    /** @param isForBattle whether those of the battles are needed. They need others too, as the cheers */
    suspend fun prepare(isForBattle: Boolean = false) {
        if (samples.isNotEmpty()) return
        samples = withContext(Dispatchers.Default) { GameSound.entries.filter { isForBattle || !it.isOfBattle }.associateWith { it.samples() } }
        // The ones that have to be in time
        for (sound in if (isForBattle) Hits else samples.keys) track(sound)
    }

    /** Null if it can't be made: without them the game is played all the same. */
    private fun track(sound: GameSound): AudioTrack? {
        val key = this to sound
        alive[key]?.let { return it }
        val data = samples[sound] ?: return null
        // Before, so that there are never too many
        while (alive.size >= MOST) alive.remove(alive.keys.first())?.release()
        return runCatching { trackOf(data) }.getOrNull()?.also { alive[key] = it }
    }

    private fun trackOf(samples: ShortArray): AudioTrack = AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .setAudioFormat(
            AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(GameSound.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
        )
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(samples.size * 2)
        .build()
        .apply { write(samples, 0, samples.size) }

    fun play(sound: GameSound) {
        val track = track(sound) ?: return
        runCatching {
            // From its beginning, if it was played before
            track.stop()
            track.reloadStaticData()
            track.play()
        }
    }

    fun stop() = alive.filterKeys { it.first === this }.values.forEach { track -> runCatching { track.pause() } }

    fun release() {
        alive.keys.filter { it.first === this }.forEach { alive.remove(it)?.release() }
        samples = emptyMap()
    }

    private companion object {
        /** The phone gives 40 to an app, and the song needs its own: with more of these the song could not be heard. */
        const val MOST = 14
        val Hits = listOf(GameSound.BLOW, GameSound.CRITICAL, GameSound.CLANG, GameSound.PARRY)

        /** Those of all the screens, the one that was heard longest ago first. */
        val alive = LinkedHashMap<Pair<GameSoundPlayer, GameSound>, AudioTrack>(MOST, 0.75f, true)
    }
}
