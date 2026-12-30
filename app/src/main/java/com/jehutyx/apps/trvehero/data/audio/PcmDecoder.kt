package com.jehutyx.apps.trvehero.data.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.io.Closeable
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Interleaved samples from -1 to 1. Reused by the decoder: only valid until the next one. */
class PcmPiece {
    var samples = FloatArray(0)
    var count = 0
    var timeUs = 0L
}

/** Reads the sound of a file of the phone. It blocks. */
class PcmDecoder(context: Context, uri: Uri) : Closeable {
    private val extractor = MediaExtractor()
    private val codec: MediaCodec
    private val info = MediaCodec.BufferInfo()
    private val piece = PcmPiece()
    private var isInputDone = false
    private var isOutputDone = false
    private var encoding = AudioFormat.ENCODING_PCM_16BIT

    /** They can change once it begins to decode: only sure after the first piece. */
    var sampleRate: Int
        private set
    var channels: Int
        private set
    val durationMs: Long

    init {
        var created: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")
            } ?: throw IOException("No audio")
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            durationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) / 1000 else 0L
            created = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
            created.configure(format, null, null, 0)
            created.start()
            codec = created
        } catch (e: Exception) {
            created?.release()
            extractor.release()
            throw e as? IOException ?: IOException(e)
        }
    }

    /** Null at the end. */
    fun read(): PcmPiece? {
        var idle = 0
        while (!isOutputDone) {
            if (!isInputDone) feed()
            val index = codec.dequeueOutputBuffer(info, WAIT_US)
            when {
                index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    val format = codec.outputFormat
                    sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                    if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) encoding = format.getInteger(MediaFormat.KEY_PCM_ENCODING)
                }
                index >= 0 -> {
                    idle = 0
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) isOutputDone = true
                    val hasSound = info.size > 0
                    if (hasSound) copy(codec.getOutputBuffer(index)!!)
                    codec.releaseOutputBuffer(index, false)
                    if (hasSound) return piece
                }
                // A damaged file can leave the codec waiting for ever
                ++idle > MAX_IDLE -> throw IOException("The decoder does not answer")
            }
        }
        return null
    }

    private fun feed() {
        val index = codec.dequeueInputBuffer(WAIT_US)
        if (index < 0) return
        val size = extractor.readSampleData(codec.getInputBuffer(index)!!, 0)
        if (size < 0) {
            codec.queueInputBuffer(index, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            isInputDone = true
        } else {
            codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
            extractor.advance()
        }
    }

    private fun copy(buffer: ByteBuffer) {
        buffer.position(info.offset)
        buffer.limit(info.offset + info.size)
        buffer.order(ByteOrder.nativeOrder())
        val isFloat = encoding == AudioFormat.ENCODING_PCM_FLOAT
        val count = info.size / if (isFloat) 4 else 2
        if (piece.samples.size < count) piece.samples = FloatArray(count)
        if (isFloat) {
            buffer.asFloatBuffer().get(piece.samples, 0, count)
        } else {
            val shorts = buffer.asShortBuffer()
            for (index in 0 until count) piece.samples[index] = shorts.get() / 32_768f
        }
        piece.count = count
        piece.timeUs = info.presentationTimeUs
    }

    override fun close() {
        runCatching { codec.stop() }
        codec.release()
        extractor.release()
    }

    private companion object {
        const val WAIT_US = 10_000L
        const val MAX_IDLE = 500
    }
}
