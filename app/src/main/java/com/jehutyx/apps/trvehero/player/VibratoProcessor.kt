package com.jehutyx.apps.trvehero.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.jehutyx.apps.trvehero.core.game.Vibrato
import java.nio.ByteBuffer

/** The [Vibrato] of the song that is played. It works in the thread of the sound. */
@OptIn(UnstableApi::class)
class VibratoProcessor : BaseAudioProcessor() {
    /** How strong it is, from 0 to 1. Changed from any thread. */
    @Volatile
    var depth = 0f
    private var vibrato: Vibrato? = null
    private var frame = FloatArray(0)

    /** A song with another kind of sound is heard as it is. */
    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat =
        if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) inputAudioFormat else AudioFormat.NOT_SET

    override fun queueInput(inputBuffer: ByteBuffer) {
        val current = vibrato ?: return
        val output = replaceOutputBuffer(inputBuffer.remaining())
        val wanted = depth
        while (inputBuffer.remaining() >= frame.size * 2) {
            for (channel in frame.indices) frame[channel] = inputBuffer.getShort().toFloat()
            current.next(frame, wanted)
            for (sample in frame) output.putShort(sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
        }
        output.flip()
    }

    override fun onFlush() {
        if (!isActive) return
        frame = FloatArray(inputAudioFormat.channelCount)
        vibrato = Vibrato(inputAudioFormat.sampleRate, inputAudioFormat.channelCount)
    }

    override fun onReset() {
        vibrato = null
        depth = 0f
    }
}
