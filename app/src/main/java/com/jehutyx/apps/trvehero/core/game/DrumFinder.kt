package com.jehutyx.apps.trvehero.core.game

import java.util.TreeSet
import com.jehutyx.apps.trvehero.core.util.SpectrumAnalyzer
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/** The pieces of a drum kit that can be told apart in a whole song. The toms can't: they are taken for guitars and basses. */
enum class Drum { SNARE, CYMBAL, KICK }

/**
 * Finds the drums of a whole song, which comes in pieces. What grows in each moment is explained as a sum of a few sounds:
 * the drums, which are more or less known, and others that are learned from the song, for all the other instruments.
 *
 * Measured with real songs whose drums were written down by people: see DrumEvaluationTest.
 *
 * @param startMs the moment of the song of the first sample
 */
class DrumFinder(sampleRate: Float, private val startMs: Float = 0f) {
    /** The old recordings of few samples are filled in, so that every window lasts about the same. */
    private val repeats = (USUAL_RATE / sampleRate).roundToInt().coerceAtLeast(1)
    private val rate = sampleRate * repeats
    private val hopMs = HOP * 1000f / rate
    private val binHz = rate / WINDOW

    private val analyzer = SpectrumAnalyzer(1)
    private val unused = FloatArray(1)
    private val ring = FloatArray(WINDOW)
    private val sideRing = FloatArray(WINDOW)
    private var lastSample = 0f
    private var lastSide = 0f
    private var written = 0L

    /** The first bin of each band, and the end of the last one. The low ones have one each, and then they are wider and wider. */
    private val edges: IntArray = sortedSetOf<Int>().apply {
        addAll(1..NARROW)
        var hz = (NARROW + 1) * binHz
        while (hz < min(HIGHEST_HZ, rate / 2 - binHz)) {
            add((hz / binHz).toInt())
            hz *= WIDER
        }
    }.toIntArray()
    private val bands = edges.size - 1

    private var all = FloatArray(bands * 4_096)

    /** Without what is at the sides, where the guitars usually are. The drums are in the middle. */
    private var middle = FloatArray(all.size)
    private var frames = 0
    private var framesBefore = 0
    private val found = Drum.entries.associateWith { ArrayList<SoundHit>() }

    /**
     * Mono samples, from -1 to 1.
     *
     * @param side half of what the left has and the right doesn't. Null for a song that is the same at both
     */
    fun add(samples: FloatArray, count: Int, side: FloatArray? = null) {
        for (index in 0 until count) {
            val sample = samples[index]
            val other = side?.get(index) ?: 0f
            for (step in 1..repeats) {
                val place = (written++ and (WINDOW - 1L)).toInt()
                ring[place] = lastSample + (sample - lastSample) * step / repeats
                sideRing[place] = lastSide + (other - lastSide) * step / repeats
                if (written % HOP == 0L) addFrame(hasSides = side != null)
            }
            lastSample = sample
            lastSide = other
        }
    }

    private fun addFrame(hasSides: Boolean) {
        val from = frames * bands
        if (from + bands > all.size) {
            all = all.copyOf(all.size * 2)
            middle = middle.copyOf(all.size)
        }
        measure(ring, all, from)
        if (hasSides) measure(sideRing, middle, from) else middle.fill(0f, from, from + bands)
        for (at in from until from + bands) middle[at] = max(0f, all[at] - middle[at])
        // A song of an hour would not fit
        if (++frames == MOST_FRAMES) findHits()
    }

    private fun measure(ring: FloatArray, into: FloatArray, from: Int) {
        analyzer.analyze(ring, (written and (WINDOW - 1L)).toInt(), rate, unused)
        for (band in 0 until bands) {
            var sum = 0f
            for (bin in edges[band] until edges[band + 1]) sum += analyzer.amplitude(bin)
            into[from + band] = sum.pow(LOUDNESS)
        }
    }

    /** The hits of each drum, in order. */
    fun finish(): Map<Drum, List<SoundHit>> {
        findHits()
        return found
    }

    /** In what was heard since the last time. */
    private fun findHits() {
        if (frames > LAG) {
            keepGrowth(all)
            keepGrowth(middle)
            val levels = explain()
            val snare = levels.getValue(Drum.SNARE)
            val body = growth(SNARE_BODY)
            val noise = growth(SNARE_NOISE)
            // It has a body and a noise at once: a guitar has more of the first, and a cymbal of the second
            for (frame in snare.indices) snare[frame] = sqrt(near(body, frame) * near(noise, frame))
            for ((drum, hits) in found) hits += peaks(levels.getValue(drum), Blast.entries.find { it.drum == drum })
        }
        framesBefore += frames
        frames = 0
    }

    /** Leaves only how much louder each band is than a moment before, there or in the ones beside it: a voice that moves is not a hit. */
    private fun keepGrowth(of: FloatArray) {
        // From the end, because each one needs the ones before as they were
        for (frame in frames - 1 downTo 0) for (band in 0 until bands) {
            val at = frame * bands + band
            if (frame < LAG) {
                of[at] = 0f
                continue
            }
            var before = 0f
            for (beside in max(0, band - 1)..min(bands - 1, band + 1)) before = max(before, of[(frame - LAG) * bands + beside])
            of[at] = max(0f, of[at] - before)
        }
    }

    /** How much of each drum there is in each frame. A non-negative factorization, where the drums can change only a little. */
    private fun explain(): Map<Drum, FloatArray> {
        val chance = Random(1)
        val sounds = Known.entries.map(::soundOf) + List(OTHERS) { FloatArray(bands) { 0.2f + chance.nextFloat() } }
        sounds.forEach(::normalize)
        val known = sounds.take(Known.entries.size).map { it.copyOf() }
        val parts = sounds.size
        val amounts = FloatArray(frames * parts) { 0.1f }
        val ratio = FloatArray(bands)
        val gains = List(parts) { FloatArray(bands) }
        val sums = FloatArray(parts)
        repeat(ROUNDS) {
            gains.forEach { it.fill(0f) }
            sums.fill(0f)
            for (frame in 0 until frames) {
                val row = frame * parts
                compare(frame, sounds, amounts, ratio)
                for (part in 0 until parts) {
                    val sound = sounds[part]
                    var sum = 0f
                    for (band in 0 until bands) sum += sound[band] * ratio[band]
                    amounts[row + part] = amounts[row + part] * sum + TINY
                }
                compare(frame, sounds, amounts, ratio)
                for (part in 0 until parts) {
                    val amount = amounts[row + part]
                    val gain = gains[part]
                    for (band in 0 until bands) gain[band] += amount * ratio[band]
                    sums[part] += amount
                }
            }
            for (part in 0 until parts) {
                val sound = sounds[part]
                for (band in 0 until bands) sound[band] *= gains[part][band] / (sums[part] + TINY)
                normalize(sound)
                if (part < known.size) for (band in 0 until bands) sound[band] = ADAPTS * sound[band] + (1 - ADAPTS) * known[part][band]
            }
        }
        fun levels(of: Known) = FloatArray(frames) { amounts[it * parts + of.ordinal] }
        return mapOf(Drum.SNARE to levels(Known.SNARE), Drum.CYMBAL to levels(Known.CYMBAL), Drum.KICK to levels(Known.KICK))
    }

    /** What is really there, next to what the [sounds] explain. */
    private fun compare(frame: Int, sounds: List<FloatArray>, amounts: FloatArray, ratio: FloatArray) {
        ratio.fill(1e-6f)
        for (part in sounds.indices) {
            val amount = amounts[frame * sounds.size + part]
            val sound = sounds[part]
            for (band in 0 until bands) ratio[band] += amount * sound[band]
        }
        for (band in 0 until bands) ratio[band] = all[frame * bands + band] / ratio[band]
    }

    /**
     * How the drums that can play a blast beat are told from the noise.
     *
     * @property fastestMs from one hit to the next. A snare is played with the hands, and a kick can have two pedals
     * @property steady how much a piece has to be like itself one hit later, from 0 to 1. The snare is always blurred by the guitars
     * @property least how strong its usual hit has to be, where 1 is a loud one of the song. Two kicks leave a weak echo in the
     * snare, which is not one
     * @property sure how many hits of a piece have to stand out by themselves
     */
    private enum class Blast(val drum: Drum, val split: Float, val fastestMs: Float, val steady: Float, val least: Float, val sure: Int) {
        SNARE(Drum.SNARE, split = 0.7f, fastestMs = 110f, steady = 0.24f, least = 0.55f, sure = 2),
        KICK(Drum.KICK, split = 0.8f, fastestMs = 70f, steady = 0.3f, least = 0.3f, sure = 4)
    }

    /** The toms are here only so that they are not taken for another drum. */
    private enum class Known { KICK, SNARE, TOM, CYMBAL }

    private fun soundOf(drum: Known) = FloatArray(bands) { band ->
        val hz = (edges[band] + edges[band + 1]) / 2f * binHz
        when (drum) {
            Known.KICK -> bell(hz, 62f, 0.55f) + 0.10f * bell(hz, 3_500f, 0.8f)
            Known.SNARE -> 0.6f * bell(hz, 200f, 0.4f) + 0.35f * bell(hz, 2_500f, 1.5f)
            Known.TOM -> bell(hz, 120f, 0.5f) + 0.05f * bell(hz, 2_000f, 1f)
            Known.CYMBAL -> sqrt((edges[band + 1] - edges[band]).toFloat()) / (1f + (5_000f / hz).pow(4))
        }
    }

    private fun bell(hz: Float, at: Float, octaves: Float): Float {
        val off = ln(hz / at) / ln(2f) / octaves
        return exp(-0.5f * off * off)
    }

    private fun normalize(values: FloatArray) {
        val sum = values.sum() + TINY
        for (index in values.indices) values[index] /= sum
    }

    /** How much some frequencies of the middle grow, where 1 is a loud hit of this song. */
    private fun growth(hz: ClosedFloatingPointRange<Float>): FloatArray {
        val inside = (0 until bands).filter { edges[it] * binHz >= hz.start && edges[it + 1] * binHz <= hz.endInclusive }
        val sums = FloatArray(frames) { frame ->
            var sum = 0f
            for (band in inside) sum += middle[frame * bands + band]
            sum
        }
        val loud = loud(sums)
        for (frame in sums.indices) sums[frame] /= loud
        return sums
    }

    private fun loud(values: FloatArray): Float = values.sortedArray()[(values.size * 0.98f).toInt().coerceAtMost(values.size - 1)] + TINY

    /** The low part of a drum can be heard a frame before or after its noise. */
    private fun near(of: FloatArray, at: Int): Float = max(of[at], max(of[max(0, at - 1)], of[min(of.size - 1, at + 1)]))

    /** Where there is more than around it. Of those, only the ones over [Blast.split] times what best tells the strong from the weak. */
    private fun peaks(levels: FloatArray, blast: Blast?): List<SoundHit> {
        val loud = loud(levels)
        val sums = DoubleArray(levels.size + 1)
        for (index in levels.indices) sums[index + 1] = sums[index] + levels[index]
        val around = (AROUND_MS / hopMs).roundToInt()
        val apart = (APART_MS / hopMs).roundToInt()
        val peaks = levels.indices.filter { frame ->
            val value = levels[frame]
            val from = max(0, frame - around)
            val to = min(levels.size, frame + around + 1)
            value > (sums[to] - sums[from]) / (to - from) * ABOVE + loud * LEAST &&
                (max(0, frame - apart) until frame).all { levels[it] < value } &&
                (frame + 1..min(levels.size - 1, frame + apart)).all { levels[it] <= value }
        }
        val strengths = peaks.map { min(1f, levels[it] / loud) }
        val least = if (blast == null || peaks.size < 8) 0f else border(strengths) * blast.split
        val strong = peaks.filterIndexed { index, _ -> strengths[index] >= least }
        // The cymbals are never missed for being fast
        val all = if (blast == null) strong else withBlasts(levels, strong, apart, blast, loud)
        return all.map {
            val timeMs = startMs + (framesBefore + it + 1) * hopMs - LATE_MS
            // Nobody holds a drum
            SoundHit(timeMs.roundToInt().coerceAtLeast(0), min(1f, levels[it] / loud), height = 0f, sustainMs = 0)
        }
    }

    /**
     * In a blast beat, or with two kicks, the hits come so close that they don't stand out over what is around them. But they
     * have a pulse that nothing else has: where there is one, the weak ones that follow it are hits too.
     */
    private fun withBlasts(levels: FloatArray, strong: List<Int>, apart: Int, blast: Blast, loud: Float): List<Int> {
        val hits = TreeSet(strong)
        val length = (BLAST_MS / hopMs).roundToInt()
        for (from in 0..levels.size - length step length / 2) {
            // Some of them have to be sure
            if (hits.subSet(from, from + length).size < blast.sure) continue
            val period = pulse(levels, from, length, blast) ?: continue
            val phases = (period * 2).toInt()
            fun places(phase: Int) = generateSequence(from + phase / 2f) { it + period }.takeWhile { it < from + length - 1 }.map { it.roundToInt() }
            fun around(at: Int) = max(levels[at], max(levels[max(0, at - 1)], levels[min(levels.size - 1, at + 1)]))
            val phase = (0 until phases).maxBy { places(it).sumOf { at -> around(at).toDouble() } }
            val usual = places(phase).map(::around).sorted().toList().let { it[it.size / 2] }
            if (usual < loud * blast.least) continue
            for (place in places(phase)) {
                val at = (max(from, place - NEAR)..min(from + length - 1, place + NEAR)).maxBy { levels[it] }
                if (levels[at] < usual * WEAKEST) continue
                if (hits.subSet(at - apart, true, at + apart, true).isEmpty()) hits += at
            }
        }
        return hits.toList()
    }

    /** How many frames there are from one hit to the next in a piece that is fast and steady, or null if it isn't. */
    private fun pulse(levels: FloatArray, from: Int, length: Int, blast: Blast): Float? {
        val mean = (from until from + length).sumOf { levels[it].toDouble() }.toFloat() / length
        // A hit is seldom in the same frame of its pulse, so each one is made a little wider
        val wide = FloatArray(length) { index ->
            val at = from + index
            (levels[max(0, at - 1)] + 2 * levels[at] + levels[min(levels.size - 1, at + 1)]) / 4 - mean
        }
        var power = TINY
        for (value in wide) power += value * value
        fun likeness(lag: Int): Float {
            var sum = 0f
            for (index in lag until length) sum += wide[index] * wide[index - lag]
            return sum / power * length / (length - lag)
        }
        val shortest = (blast.fastestMs / hopMs).roundToInt()
        val longest = (SLOWEST_MS / hopMs).roundToInt()
        val same = FloatArray(longest * 2 + 3) { if (it < shortest - 1) 0f else likeness(it) }
        val tops = (shortest..longest * 2).filter { same[it] >= same[it - 1] && same[it] > same[it + 1] }
        val best = tops.maxOfOrNull { same[it] } ?: return null
        if (best < blast.steady) return null
        // The first of its multiples, unless it is much less alike: then there are two different hits by turns
        val lag = tops.first { same[it] >= best * 0.75f }
        if (lag > longest) return null
        // Between frames, as told by a later one
        val far = (lag * 4 - 3..lag * 4 + 3).filter { it < length / 2 }.maxByOrNull(::likeness) ?: return lag.toFloat()
        return far / 4f
    }

    /** What parts the [values] in two groups that are as different as possible. */
    private fun border(values: List<Float>): Float {
        val sorted = values.sorted()
        val total = sorted.sum()
        var low = 0f
        var best = 0f
        var border = 0f
        for (index in 1 until sorted.size) {
            low += sorted[index - 1]
            val gap = low / index - (total - low) / (sorted.size - index)
            val score = gap * gap * index * (sorted.size - index)
            if (score > best) {
                best = score
                border = (sorted[index - 1] + sorted[index]) / 2
            }
        }
        return border
    }

    private companion object {
        const val USUAL_RATE = 44_100f
        const val WINDOW = SpectrumAnalyzer.WINDOW
        const val HOP = 512

        /** About ten minutes. */
        const val MOST_FRAMES = 52_000

        const val NARROW = 14
        const val WIDER = 1.13f
        const val HIGHEST_HZ = 16_000f

        /** Between the amplitude, where only the loudest counts, and what is heard. */
        const val LOUDNESS = 0.7f

        /** In frames. A sound takes more than one to grow. */
        const val LAG = 2

        const val ROUNDS = 20
        const val OTHERS = 10

        /** How much a drum can become as those of the song, from 0 to 1. */
        const val ADAPTS = 0.3f
        const val TINY = 1e-9f

        val SNARE_BODY = 180f..600f
        val SNARE_NOISE = 2_300f..8_000f

        /** In which pieces a blast beat is looked for. */
        const val BLAST_MS = 2_400f
        const val SLOWEST_MS = 200f
        const val NEAR = 2

        /** Next to the usual one of its pulse. */
        const val WEAKEST = 0.4f

        const val AROUND_MS = 500f
        const val APART_MS = 45f
        const val ABOVE = 1.6f
        const val LEAST = 0.2f

        /** A hit is noticed when this much of it is already in the window, as measured with the songs. */
        const val LATE_MS = 27f
    }
}
