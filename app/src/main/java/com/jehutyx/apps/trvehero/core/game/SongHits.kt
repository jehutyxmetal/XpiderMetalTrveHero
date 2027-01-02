package com.jehutyx.apps.trvehero.core.game

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * The hits of a song as they are kept in a file. [hits] are of all the instruments together, which the guitar plays.
 *
 * @property bass only what sounds low
 * @property wave how loud it is, as [WaveFinder] tells it
 */
class SongHits(
    val durationMs: Long, val hits: List<SoundHit>, val drums: Map<Drum, List<SoundHit>>, val beats: List<Int>, val wave: ByteArray = ByteArray(0), val bass: List<SoundHit> = emptyList()
) {

    fun notes(instrument: Instrument, level: GameLevel, frets: Frets = Frets.AUTO): List<GameNote> = when (instrument) {
        Instrument.GUITAR -> NoteChart.of(hits, level, instrument.lanes(level, frets))
        // A song that has almost no low notes is played with all of them
        Instrument.BASS -> NoteChart.of(if (bass.size * LEAST_BASS >= hits.size) bass else hits, level, instrument.lanes(level, frets))
        Instrument.DRUMS -> DrumChart.of(drums, level)
    }

    fun write(output: OutputStream) = DataOutputStream(output.buffered()).run {
        writeInt(VERSION)
        writeLong(durationMs)
        for (part in listOf(hits) + Drum.entries.map { drums[it].orEmpty() } + listOf(bass)) {
            writeInt(part.size)
            for (hit in part) {
                writeInt(hit.timeMs)
                writeFloat(hit.strength)
                writeFloat(hit.height)
                writeInt(hit.sustainMs)
            }
        }
        writeInt(beats.size)
        beats.forEach(::writeInt)
        writeInt(wave.size)
        write(wave)
        flush()
    }

    companion object {
        /** Raise it when [HitFinder], [BassFinder] or [DrumFinder] find other hits: the old ones are measured again. */
        private const val VERSION = 9

        /** One of each this many hits has to be low for the bass to have its own notes. */
        private const val LEAST_BASS = 8

        /** The sound can be a little longer than what the phone says. */
        private const val MORE_WAVE = 6_000

        /** More than any song, for what is not one. */
        private const val DAY_MS = 86_400_000L

        /** Whether [read] can be used, without reading it all. */
        fun isCurrent(input: InputStream): Boolean = try {
            DataInputStream(input).readInt() == VERSION
        } catch (_: IOException) {
            false
        }

        /** Null if it is damaged or of another version. */
        fun read(input: InputStream): SongHits? = try {
            DataInputStream(input.buffered()).run {
                if (readInt() != VERSION) return null
                val durationMs = readLong()
                val parts = List(2 + Drum.entries.size) {
                    val count = readInt()
                    if (count < 0) return null
                    val hits = ArrayList<SoundHit>()
                    repeat(count) { hits += SoundHit(readInt(), readFloat(), readFloat(), readInt()) }
                    hits
                }
                val beats = ArrayList<Int>()
                repeat(readInt()) { beats += readInt() }
                val size = readInt()
                // Never more than what the song lasts, in a damaged file
                if (size < 0 || size > durationMs.coerceAtMost(DAY_MS) / WaveFinder.STEP_MS + MORE_WAVE) return null
                val wave = ByteArray(size).also(::readFully)
                SongHits(durationMs, parts.first(), Drum.entries.associateWith { parts[1 + it.ordinal] }, beats, wave, parts.last())
            }
        } catch (_: IOException) {
            null
        }
    }
}
