package com.jehutyx.apps.trvehero.core.game

import kotlin.math.abs

/** How the guitar is played. */
enum class PlayStyle {
    /** A touch for each note. */
    TAPS,

    /** One finger follows a [SlidePath] through all of them, without being lifted. */
    PATH,

    /** The same in stretches, with a rest between them: the finger comes down in time for each one. */
    STRETCHES,

    /** Touches, and a slide for each quick passage. */
    MIXED;

    /** What it means there: the kick of the drums goes across all the neck, so nothing can be followed in it. */
    fun on(instrument: Instrument): PlayStyle = if (instrument == Instrument.DRUMS) TAPS else this

    /** What the name of a record has after its level. The ones of the taps are as they always were. */
    val suffix: String get() = if (this == TAPS) "" else "_$name"
}

/** A ribbon that goes through [notes], which are one after the other: it waits on the long ones, and bends between them. */
class SlidePath private constructor(val notes: List<GameNote>) {
    /** The place of its first note among all the ones of the song. */
    var first = 0
        internal set
    val startMs: Int get() = notes.first().timeMs
    val endMs: Int get() = notes.last().endMs

    /** The note that it goes to at that time, or the one that it is on. */
    fun indexAt(timeMs: Float): Int {
        val found = notes.binarySearch { it.endMs.toFloat().compareTo(timeMs) }
        return (if (found >= 0) found else -found - 1).coerceAtMost(notes.lastIndex)
    }

    /** Where it is, in lanes from the left: 0.5 is the middle of the first one. */
    fun at(timeMs: Float): Float {
        val index = indexAt(timeMs)
        val note = notes[index]
        val before = notes.getOrNull(index - 1)
        if (before == null || timeMs >= note.timeMs) return note.lane + 0.5f
        val gone = ((timeMs - before.endMs) / (note.timeMs - before.endMs)).coerceIn(0f, 1f)
        // It leaves and arrives slowly, to be in the middle when the note comes
        return before.lane + 0.5f + (note.lane - before.lane) * gone * gone * (3f - 2f * gone)
    }

    companion object {
        /** What a finger needs to go from a lane to the next one. */
        const val LANE_MS = 100

        /** To leave a long note before the next one, and the shortest that is still held. */
        private const val REST_MS = 130
        private const val MIN_LONG_MS = 300

        /** Of each chord only the nearest note is left, and what is too far for the time that there is comes nearer. */
        fun of(notes: List<GameNote>): SlidePath? {
            val times = notes.groupBy { it.timeMs }.toSortedMap().values.toList()
            val path = ArrayList<GameNote>(times.size)
            times.forEachIndexed { index, together ->
                val before = path.lastOrNull()
                val note = if (before == null) together.first() else together.minBy { abs(it.lane - before.lane) }
                val reach = if (before == null) Int.MAX_VALUE else (note.timeMs - before.endMs) / LANE_MS
                val lane = if (before == null) note.lane else before.lane + (note.lane - before.lane).coerceIn(-reach, reach)
                val room = times.getOrNull(index + 1)?.let { it.first().timeMs - note.timeMs - REST_MS } ?: Int.MAX_VALUE
                path += GameNote(note.timeMs, lane, minOf(note.lengthMs, room).takeIf { it >= MIN_LONG_MS } ?: 0)
            }
            return if (path.isEmpty()) null else SlidePath(path)
        }
    }
}

/**
 * All the notes of a song for a style that slides. The ones that are in none of the [paths] are only touched.
 *
 * @property startsWithTouch whether the first note of each path is touched in time, as if it were alone
 */
class SlideChart private constructor(val notes: List<GameNote>, val paths: List<SlidePath>, val startsWithTouch: Boolean) {
    /** The path of each note. Null for the others. */
    private val owners = arrayOfNulls<SlidePath>(notes.size)

    init {
        for (path in paths) for (index in path.notes.indices) owners[path.first + index] = path
    }

    fun pathOf(index: Int): SlidePath? = owners[index]

    /** Whether the finger only has to go through it, without touching it again. */
    fun isSlid(index: Int): Boolean = owners[index].let { it != null && !(startsWithTouch && it.first == index) }

    /** The path that is under the finger at that time. */
    fun pathAt(timeMs: Float): SlidePath? = paths.lastOrNull { it.startMs <= timeMs }?.takeIf { timeMs <= it.endMs }

    companion object {
        /** What is farther than this from the note before begins another stretch. */
        const val STRETCH_GAP_MS = 600

        /** The longest that a stretch is wanted, and the least that a finger needs to go up and come down again. */
        const val LONG_STRETCH_MS = 6_000
        const val SHORTEST_REST_MS = 220

        /** Fewer quick notes than these are touched. */
        const val SHORTEST_PASSAGE = 4

        /** Null if the style doesn't slide, or if there is nothing to play. */
        fun of(notes: List<GameNote>, style: PlayStyle, level: GameLevel): SlideChart? = if (notes.isEmpty()) null else when (style) {
            PlayStyle.TAPS -> null
            PlayStyle.PATH -> SlidePath.of(notes)?.let { SlideChart(it.notes, listOf(it), startsWithTouch = false) }
            PlayStyle.STRETCHES -> SlidePath.of(notes)?.let { join(stretches(it.notes)) }
            PlayStyle.MIXED -> join(passages(notes, level.quickMs))
        }

        /** Each part with more than one time is a path. Chords are only left where they are touched. */
        private fun join(parts: List<List<GameNote>>): SlideChart {
            val all = ArrayList<GameNote>()
            val paths = ArrayList<SlidePath>()
            for (part in parts) {
                val path = if (part.first().timeMs == part.last().timeMs) null else SlidePath.of(part)
                path?.first = all.size
                all += path?.notes ?: part
                if (path != null) paths += path
            }
            return SlideChart(all, paths, startsWithTouch = true)
        }

        private fun gap(before: GameNote, note: GameNote) = note.timeMs - before.endMs

        private fun stretches(notes: List<GameNote>): List<List<GameNote>> {
            val parts = ArrayList<List<GameNote>>()
            var from = 0
            for (index in 1..notes.size) if (index == notes.size || gap(notes[index - 1], notes[index]) > STRETCH_GAP_MS) {
                parts += shorten(notes.subList(from, index))
                from = index
            }
            return parts
        }

        /** What never stops has its rests too: where there is most room for them, and not near the ends. */
        private fun shorten(part: List<GameNote>): List<List<GameNote>> {
            val start = part.first().timeMs
            val end = part.last().endMs
            if (end - start <= LONG_STRETCH_MS) return listOf(part)
            val edge = LONG_STRETCH_MS / 4
            val cut = (1 until part.size).filter { part[it].timeMs - start >= edge && end - part[it].timeMs >= edge && gap(part[it - 1], part[it]) >= SHORTEST_REST_MS }
                .maxByOrNull { gap(part[it - 1], part[it]) } ?: return listOf(part)
            return shorten(part.subList(0, cut)) + shorten(part.subList(cut, part.size))
        }

        /** The quick notes that come one by one are together, and a long one can only be the last of them. */
        private fun passages(notes: List<GameNote>, quickMs: Int): List<List<GameNote>> {
            val parts = ArrayList<List<GameNote>>()
            val run = ArrayList<GameNote>()
            fun endRun() {
                if (run.size >= SHORTEST_PASSAGE) parts += shorten(run.toList()) else run.mapTo(parts) { listOf(it) }
                run.clear()
            }
            for (together in notes.groupBy { it.timeMs }.toSortedMap().values) {
                val before = run.lastOrNull()
                if (before != null && (together.size > 1 || before.isLong || gap(before, together.first()) > quickMs)) endRun()
                if (together.size > 1) parts += together else run += together
            }
            endRun()
            return parts
        }
    }
}
