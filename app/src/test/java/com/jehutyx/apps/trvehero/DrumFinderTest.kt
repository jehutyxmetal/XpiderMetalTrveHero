package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.DrumChart
import com.jehutyx.apps.trvehero.core.game.DrumFinder
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.SongHits
import com.jehutyx.apps.trvehero.core.game.SoundHit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class DrumFinderTest {
    private val noise = Random(3)
    private fun tone(hz: Float, time: Float) = sin(2 * PI.toFloat() * hz * time)
    private fun hiss() = noise.nextFloat() * 2 - 1
    private fun kick(since: Float) = if (since < 0f) 0f else 0.5f * tone(58f, since) * exp(-since * 22f)
    private fun snare(since: Float) = if (since < 0f) 0f else (0.25f * tone(210f, since) + 0.2f * hiss()) * exp(-since * 28f)

    private fun find(seconds: Int, rate: Int = 44_100, sound: (Float) -> Float) = DrumFinder(rate.toFloat()).run {
        val samples = FloatArray(rate * seconds) { sound(it / rate.toFloat()) }
        add(samples, samples.size)
        finish()
    }

    private fun List<SoundHit>.near(timeMs: Int) = any { abs(it.timeMs - timeMs) <= 40 }

    @Test
    fun aKickAndASnareAreToldApart() {
        for (rate in listOf(44_100, 48_000, 22_050)) {
            val found = find(12, rate) { time -> kick(time % 1f) + snare((time + 0.5f) % 1f) + 0.05f * tone(330f, time) }
            val kicks = found.getValue(Drum.KICK)
            val snares = found.getValue(Drum.SNARE)
            assertTrue("$rate $kicks", (2..9).all { kicks.near(it * 1000) && !kicks.near(it * 1000 + 500) })
            assertTrue("$rate $snares", (2..9).all { snares.near(it * 1000 + 500) && !snares.near(it * 1000) })
        }
    }

    /** 16 kicks a second, as in the fastest metal. */
    @Test
    fun aBlastBeatIsHeardWhole() {
        val every = 0.0625f
        val kicks = find(10) { time -> kick(time % every) }.getValue(Drum.KICK).filter { it.timeMs in 2_000..8_000 }
        assertTrue("${kicks.size}", kicks.size in 90..98)
        // An expert plays all of them
        assertEquals(kicks.map { it.timeMs }, DrumChart.of(mapOf(Drum.KICK to kicks), GameLevel.EXPERT).map { it.timeMs })
        for (level in GameLevel.entries - GameLevel.EXPERT) {
            val notes = DrumChart.of(mapOf(Drum.KICK to kicks), level)
            val gaps = notes.zipWithNext { one, next -> next.timeMs - one.timeMs }
            // It keeps its pulse, and a thumb can follow it
            assertTrue("$gaps", gaps.min() >= 120 && gaps.max() - gaps.min() <= 63)
        }
    }

    /** Two pedals under a slow snare: the clicks of the kicks are not more snares. */
    @Test
    fun twoKicksAreNotABlastBeat() {
        val every = 0.1f
        val found = find(16) { time ->
            val since = time % every
            val click = (0.12f * hiss() + 0.1f * tone(230f, since)) * exp(-since * 60f)
            val guitars = 0.12f * sin(5f * (tone(110f, time) + tone(165f, time)))
            0.7f * kick(since) + click + snare((time + 0.4f) % 0.8f) + guitars
        }
        val snares = found.getValue(Drum.SNARE).count { it.timeMs in 2_000..14_000 }
        assertTrue("$snares, and there are 15", snares in 12..20)
        val kicks = found.getValue(Drum.KICK).count { it.timeMs in 2_000..14_000 }
        assertTrue("$kicks, and there are 120", kicks in 95..125)
    }

    /** The usual one of black metal: six of each a second by turns, under guitars that never stop. */
    @Test
    fun theSnaresOfABlastBeatAreHeardToo() {
        val every = 1 / 6f
        val found = find(12) { time ->
            val guitars = 0.12f * sin(5f * (tone(110f, time) + tone(165f, time) + 0.4f * hiss()))
            // No drummer hits always as hard
            val hard = if ((time / every).toInt() % 3 == 0) 1f else 0.75f
            hard * (0.6f * kick(time % every) + 0.7f * snare((time + every / 2) % every)) + guitars
        }
        for ((drum, late) in listOf(Drum.KICK to 0f, Drum.SNARE to every / 2)) {
            val right = (12..59).count { found.getValue(drum).near(((it * every + late) * 1000).toInt()) }
            assertTrue("$drum $right of 48", right >= 40)
        }
    }

    @Test
    fun silenceHasNoDrums() {
        assertTrue(find(3) { 0f }.values.all { it.isEmpty() })
        assertTrue(DrumFinder(44_100f).finish().values.all { it.isEmpty() })
    }

    private fun hits(vararg times: Int) = times.map { SoundHit(it, 0.5f, 0f, 0) }

    @Test
    fun twoThumbsAreEnough() {
        val drums = mapOf(Drum.SNARE to hits(1_000, 2_000), Drum.CYMBAL to hits(1_010, 1_500, 2_500), Drum.KICK to hits(980, 1_490, 2_060))
        val hard = DrumChart.of(drums, GameLevel.HARD)
        assertTrue("$hard", hard.groupBy { it.timeMs }.values.all { it.size <= 2 })
        // What sounds together is touched together, and of three the cymbal is left out
        assertEquals(setOf(Drum.SNARE.ordinal, Drum.KICK.ordinal), hard.filter { it.timeMs == 1_000 }.map { it.lane }.toSet())
        assertEquals(setOf(Drum.CYMBAL.ordinal, Drum.KICK.ordinal), hard.filter { it.timeMs == 1_490 }.map { it.lane }.toSet())
        // Too near to be another touch, and too far to be the same
        assertTrue(hard.none { it.timeMs == 2_060 })
        assertEquals(hard.sortedBy { it.timeMs }, hard)
        // Whoever can plays the three of them, and the one that is near
        val expert = DrumChart.of(drums, GameLevel.EXPERT)
        assertEquals(drums.values.sumOf { it.size }, expert.size)
        val easy = DrumChart.of(drums, GameLevel.EASY)
        assertTrue("$easy", easy.none { it.lane == Drum.CYMBAL.ordinal } && easy.map { it.timeMs }.distinct().size == easy.size)
    }

    @Test
    fun aBlastBeatIsForBothThumbs() {
        val times = IntArray(8) { 1_000 + it * 167 }
        fun lanes(drums: Map<Drum, List<SoundHit>>) = DrumChart.of(drums, GameLevel.HARD).map { Drum.entries[it.lane] }
        // The kick that sounds with them, or the cymbals if there is none
        assertEquals(List(4) { listOf(Drum.SNARE, Drum.KICK) }.flatten(), lanes(mapOf(Drum.SNARE to hits(*times), Drum.KICK to hits(*times))))
        assertEquals(List(4) { listOf(Drum.SNARE, Drum.CYMBAL) }.flatten(), lanes(mapOf(Drum.SNARE to hits(*times))))
        // A few of them are only a fill, and the slow ones are the usual rhythm
        assertEquals(List(3) { Drum.SNARE }, lanes(mapOf(Drum.SNARE to hits(1_000, 1_167, 1_334))))
        assertEquals(List(5) { Drum.SNARE }, lanes(mapOf(Drum.SNARE to hits(1_000, 1_400, 1_800, 2_200, 2_600))))
    }

    @Test
    fun theDrumsAreKeptInTheFile() {
        val song = SongHits(9_000L, hits(5), mapOf(Drum.SNARE to hits(1_000), Drum.CYMBAL to emptyList(), Drum.KICK to hits(2_000, 3_000)), listOf(500, 1_000))
        val bytes = ByteArrayOutputStream().also(song::write).toByteArray()
        val read = SongHits.read(ByteArrayInputStream(bytes))!!
        assertEquals(song.hits, read.hits)
        assertEquals(song.drums, read.drums)
        assertEquals(song.beats, read.beats)
        assertEquals(3, read.notes(Instrument.DRUMS, GameLevel.HARD).size)
        assertNull(SongHits.read(ByteArrayInputStream(bytes.copyOf(bytes.size - 3))))
    }
}
