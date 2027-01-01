package com.jehutyx.apps.trvehero.core.util

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** One channel of [samples] as a WAV file. */
fun wavOf(samples: ShortArray, rate: Int): ByteArray {
    val size = samples.size * 2
    val file = ByteBuffer.allocate(44 + size).order(ByteOrder.LITTLE_ENDIAN)
    file.put("RIFF".toByteArray()).putInt(36 + size).put("WAVEfmt ".toByteArray()).putInt(16)
    file.putShort(1).putShort(1).putInt(rate).putInt(rate * 2).putShort(2).putShort(16)
    file.put("data".toByteArray()).putInt(size)
    samples.forEach(file::putShort)
    return file.array()
}
