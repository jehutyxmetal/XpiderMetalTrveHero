package com.jehutyx.apps.trvehero.core.game

import java.util.TreeMap
import kotlin.math.abs

/** Turns the drums of a song into notes for two thumbs, or for whoever can in the last level. The same song always has the same ones. */
object DrumChart {
    /** What sounds as one hit is touched as one. */
    private const val TOGETHER_MS = 45

    /** Snares that are closer than this, and at least so many, are a blast beat. */
    private const val BLAST_GAP_MS = 240
    private const val SHORTEST_BLAST = 4

    /**
     * @property laneGapMs the closest that two notes of a drum can be, which are of the same thumb
     * @property cymbalGapMs the same for the cymbals, which never stop. 0 if there are none
     * @property gapMs the closest of any two that are not together
     */
    private enum class Rules(val laneGapMs: Int, val cymbalGapMs: Int, val gapMs: Int, val atOnce: Int) {
        EASY(laneGapMs = 330, cymbalGapMs = 0, gapMs = 330, atOnce = 1),
        NORMAL(laneGapMs = 240, cymbalGapMs = 440, gapMs = 220, atOnce = 2),
        HARD(laneGapMs = 120, cymbalGapMs = 150, gapMs = 90, atOnce = 2),
        EXPERT(laneGapMs = 1, cymbalGapMs = 1, gapMs = 1, atOnce = 3)
    }

    fun of(drums: Map<Drum, List<SoundHit>>, level: GameLevel): List<GameNote> {
        val rules = Rules.valueOf(level.name)
        /** The notes that are together, by their time. */
        val chosen = TreeMap<Int, MutableSet<Drum>>()
        // The snare leads the rhythm, and the cymbals fill what is left
        for (drum in listOf(Drum.SNARE, Drum.KICK, Drum.CYMBAL)) {
            val laneGapMs = if (drum == Drum.CYMBAL) rules.cymbalGapMs else rules.laneGapMs
            if (laneGapMs == 0) continue
            var last = Int.MIN_VALUE / 2
            // In order: of a roll that is too fast, one of every two or three is left, and it keeps its pulse
            for (hit in drums[drum].orEmpty()) {
                val near = listOfNotNull(chosen.floorKey(hit.timeMs), chosen.ceilingKey(hit.timeMs)).minByOrNull { abs(it - hit.timeMs) }
                val isTogether = near != null && abs(near - hit.timeMs) <= TOGETHER_MS
                val timeMs = if (isTogether) near!! else hit.timeMs
                if (timeMs - last < laneGapMs) continue
                if (isTogether) {
                    val others = chosen.getValue(timeMs)
                    if (others.size >= rules.atOnce) continue
                    others += drum
                } else {
                    if (near != null && abs(near - timeMs) < rules.gapMs) continue
                    chosen[timeMs] = mutableSetOf(drum)
                }
                last = timeMs
            }
        }
        // An expert plays each hit with its own drum
        if (level != GameLevel.EXPERT) shareBlasts(chosen)
        return chosen.flatMap { (timeMs, together) -> together.sorted().map { GameNote(timeMs, it.ordinal) } }
    }

    /**
     * The snares of a blast beat are too many for a thumb. One of every two is left for the other thumb, as the kick or the
     * cymbals that sound along with it, and nothing else is touched meanwhile: each thumb goes at half the speed.
     */
    private fun shareBlasts(chosen: TreeMap<Int, MutableSet<Drum>>) {
        val snares = chosen.filterValues { Drum.SNARE in it }.keys.toList()
        var first = 0
        while (first < snares.size) {
            var last = first
            while (last < snares.lastIndex && snares[last + 1] - snares[last] < BLAST_GAP_MS) last++
            val blast = snares.subList(first, last + 1)
            first = last + 1
            if (blast.size < SHORTEST_BLAST) continue
            // Always the same one in each blast, to be read at a glance
            val others = blast.filterIndexed { index, _ -> index % 2 == 1 }
            val other = if (others.count { Drum.KICK in chosen.getValue(it) } * 2 > others.size) Drum.KICK else Drum.CYMBAL
            chosen.subMap(blast.first(), blast.last() + 1).clear()
            blast.forEachIndexed { index, timeMs -> chosen[timeMs] = mutableSetOf(if (index % 2 == 0) Drum.SNARE else other) }
        }
    }
}
