package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.DrumChart
import com.jehutyx.apps.trvehero.core.game.DrumFinder
import com.jehutyx.apps.trvehero.core.game.GameLevel
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * How well the drums of real songs are found. The songs are not in the project: DRUM_SONGS is a folder with some of the
 * "full_mix" files of MDB Drums (github.com/CarlSouthall/MDBDrums), each NAME.wav next to its "class" annotations, NAME.txt.
 */
class DrumEvaluationTest {
    private class Song(val name: String, val found: Map<Drum, List<Int>>, val real: Map<Drum, List<Int>>, val seconds: Int, val notes: List<Int>)

    private class Score(val right: Int, val found: Int, val real: Int) {
        val f get() = 2f * right / (found + real).coerceAtLeast(1)
        override fun toString() = "%.2f (%d right of %d found, %d real)".format(f, right, found, real)
    }

    @Test
    fun theDrumsOfRealSongsAreFound() {
        val folder = System.getenv("DRUM_SONGS")?.let(::File)
        assumeTrue("DRUM_SONGS is not set", folder != null)
        val files = folder!!.listFiles { file -> file.extension == "wav" }!!.sorted()
        val songs = files.parallelStream().map(::listen).toList()
        for (song in songs) {
            println("DRUMS ${song.name}: " + Drum.entries.joinToString { "$it ${score(listOf(song), it)}" })
            println("DRUMS   notes a second: " + song.notes.zip(GameLevel.entries) { notes, level -> "$level %.1f".format(notes.toFloat() / song.seconds) }.joinToString())
        }
        val all = Drum.entries.associateWith { score(songs, it) }
        all.forEach { (drum, score) -> println("DRUMS ALL $drum $score") }
        assertTrue(all.getValue(Drum.KICK).f > 0.85f && all.getValue(Drum.SNARE).f > 0.6f && all.getValue(Drum.CYMBAL).f > 0.7f)
    }

    private fun listen(file: File): Song {
        val data = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        var at = 12
        while (String(data.array(), at, 4) != "data") at += 8 + data.getInt(at + 4)
        // Two channels of 16 bits
        val count = data.getInt(at + 4) / 4
        fun sample(index: Int, channel: Int) = data.getShort(at + 8 + index * 4 + channel * 2) / 32_768f
        val finder = DrumFinder(44_100f)
        finder.add(FloatArray(count) { (sample(it, 0) + sample(it, 1)) / 2 }, count, FloatArray(count) { (sample(it, 0) - sample(it, 1)) / 2 })
        val drums = finder.finish()
        val real = File(file.path.removeSuffix("wav") + "txt").readLines().map { it.trim().split(Regex("\\s+")) }.filter { it.size == 2 }
            .mapNotNull { (time, name) -> NAMES[name]?.let { it to (time.toFloat() * 1000).toInt() } }
            .groupBy({ it.first }, { it.second })
            // Two cymbals at once are one note
            .mapValues { (_, times) -> times.sorted().fold(emptyList<Int>()) { kept, time -> if (kept.isEmpty() || time - kept.last() > 30) kept + time else kept } }
        return Song(file.nameWithoutExtension, drums.mapValues { (_, hits) -> hits.map { it.timeMs } }, real, count / 44_100, GameLevel.entries.map { DrumChart.of(drums, it).size })
    }

    /** One is right if it is within 50 ms, as usual when this is measured. */
    private fun score(songs: List<Song>, drum: Drum): Score {
        var right = 0
        for (song in songs) {
            val found = song.found[drum].orEmpty()
            val real = song.real[drum].orEmpty()
            var one = 0
            var other = 0
            while (one < found.size && other < real.size) {
                val off = found[one] - real[other]
                if (off < -50) one++ else if (off > 50) other++ else {
                    right++
                    one++
                    other++
                }
            }
        }
        return Score(right, songs.sumOf { it.found[drum].orEmpty().size }, songs.sumOf { it.real[drum].orEmpty().size })
    }

    private companion object {
        val NAMES = mapOf("KD" to Drum.KICK, "SD" to Drum.SNARE, "HH" to Drum.CYMBAL, "CY" to Drum.CYMBAL)
    }
}
