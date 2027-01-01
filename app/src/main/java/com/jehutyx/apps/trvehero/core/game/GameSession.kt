package com.jehutyx.apps.trvehero.core.game

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class Touch { PERFECT, GOOD, MISS }

enum class NoteState {
    WAITING, HIT, MISSED,

    /** A long one with its finger still on it. */
    HELD,

    /** A long one whose finger was lifted too early: what was held counts. */
    LET_GO
}

/** A note that the finger went through or, if it [isEnd], a long one that was held until there. */
class SlideTouch(val lane: Int, val touch: Touch, val isEnd: Boolean = false)

/** @property accuracy from 0 to 1 */
data class GameResult(
    val score: Long,
    val accuracy: Float,
    val bestCombo: Int,
    val perfect: Int,
    val good: Int,
    val missed: Int,
    /** How late the notes were touched, or how early if it is negative. Null if there are too few to know. */
    val latenessMs: Int?
)

/**
 * A song being played. All the times are of the song as it is heard. Each lane is on its own: a chord is two notes that
 * come at the same time.
 *
 * @param demand how hard the crowd is to please. With 0 it never leaves
 * @param furyStart how full the bar has to be for the fury to begin
 * @param slides the same [notes], if a finger slides through some of them. Null if all of them are touched
 */
class GameSession(
    val notes: List<GameNote>, lanes: Int, private val demand: Float = 0f, private val furyStart: FuryStart = FuryStart.FULL, private val slides: SlideChart? = null
) {
    private val states = Array(notes.size) { NoteState.WAITING }
    private val held = IntArray(lanes) { NONE }

    /** Until when the held note of each lane is already counted. */
    private val countedMs = FloatArray(lanes)

    /** How much the finger of each lane is moving, from 0 to 1, and all that it has moved, which the bar of the note follows. */
    private val bends = FloatArray(lanes)
    private val moved = FloatArray(lanes)

    /** Where the finger that slides is, in lanes from the left, and until when that is known. Null if it is lifted. */
    var finger: Float? = null
        private set
    private var fingerMs = Float.NEGATIVE_INFINITY

    /** How near the finger was to each note while it came. */
    private val nearest = FloatArray(if (slides != null) notes.size else 0) { Float.POSITIVE_INFINITY }
    private val slid = ArrayList<SlideTouch>()

    /** All the notes before it are over. */
    private var firstOpen = 0
    private var lastMs = 0f
    private var points = 0.0
    private var lateness = 0.0

    var combo = 0
        private set
    var bestCombo = 0
        private set
    private var perfect = 0
    private var good = 0
    private var missed = 0

    /** The ones that have a lateness. */
    private var pressed = 0

    /** From 0 to 1. It fills with notes in a row, and empties while it is used. */
    var fury = 0f
        private set
    var isFurious = false
        private set

    /** How much the crowd likes it, from 0 to 1. At 0 it throws the band out. */
    var crowd = FIRST_CROWD
        private set
    val isOut: Boolean get() = demand > 0f && crowd <= 0f

    private fun please(by: Float) {
        crowd = (crowd + if (by < 0f) by * demand else by).coerceIn(0f, 1f)
    }

    // Its steps don't add up to exactly 1
    val canStartFury: Boolean get() = !isFurious && fury >= furyStart.part - FURY_STEP / 2
    val score: Long get() = points.roundToLong()
    val multiplier: Int get() = (1 + combo / COMBO_STEP).coerceAtMost(MAX_MULTIPLIER) * if (isFurious) 2 else 1

    fun stateOf(index: Int): NoteState = states[index]

    private fun isInPath(index: Int): Boolean = slides?.pathOf(index) != null

    private fun isSlid(index: Int): Boolean = slides?.isSlid(index) == true

    /** A finger that slides can leave a long note and come back to it. */
    fun isHeld(lane: Int): Boolean = held[lane].let { it != NONE && (!isInPath(it) || finger?.let { at -> abs(at - lane - 0.5f) <= IN_LANE } == true) }

    /** How much the held note of a lane is bent, from 0 to 1. */
    fun bendOf(lane: Int): Float = if (isHeld(lane)) ((bends[lane] - STILL) / (1f - STILL)).coerceAtLeast(0f) else 0f

    fun movedOf(lane: Int): Float = moved[lane]

    /** The strongest of all. */
    val bend: Float get() = held.indices.maxOfOrNull(::bendOf) ?: 0f

    /** The finger that holds a note has moved, in any direction. @param byDp how far */
    fun bend(lane: Int, byDp: Float) {
        if (!isHeld(lane)) return
        bends[lane] = (bends[lane] + byDp / BEND_DP).coerceAtMost(1f)
        moved[lane] += byDp
    }

    /**
     * A finger comes down. Where there is no note it is a mistake, or touching all the time would always work. But it can
     * take a path that has begun, which is neither: then this is null.
     */
    fun press(lane: Int, timeMs: Float): Touch? {
        var nearest = NONE
        for (index in firstOpen until notes.size) {
            val note = notes[index]
            if (note.timeMs > timeMs + GOOD_MS) break
            if (note.lane != lane || states[index] != NoteState.WAITING || isSlid(index) || abs(note.timeMs - timeMs) > GOOD_MS) continue
            if (nearest == NONE || abs(note.timeMs - timeMs) < abs(notes[nearest].timeMs - timeMs)) nearest = index
        }
        if (nearest == NONE) {
            if (slides?.pathAt(timeMs) != null) return null
            combo = 0
            please(-CROWD_MISTAKE)
            return Touch.MISS
        }
        val off = timeMs - notes[nearest].timeMs
        lateness += off
        pressed++
        return hit(nearest, isPerfect = abs(off) <= PERFECT_MS)
    }

    private fun hit(index: Int, isPerfect: Boolean): Touch {
        val note = notes[index]
        val lane = note.lane
        if (isPerfect) perfect++ else good++
        please(if (isPerfect) CROWD_PERFECT else CROWD_GOOD)
        combo++
        bestCombo = maxOf(bestCombo, combo)
        points += (if (isPerfect) PERFECT_POINTS else GOOD_POINTS) * multiplier
        if (!isFurious && combo >= FURY_COMBO) fury = (fury + FURY_STEP).coerceAtMost(1f)
        if (note.isLong) {
            finishHeld(lane)
            states[index] = NoteState.HELD
            held[lane] = index
            countedMs[lane] = note.timeMs.toFloat()
            bends[lane] = 0f
            moved[lane] = 0f
        } else {
            states[index] = NoteState.HIT
        }
        return if (isPerfect) Touch.PERFECT else Touch.GOOD
    }

    /** The finger that slides is there now. Null if it was lifted, which ends nothing: only what comes meanwhile is lost. */
    fun follow(at: Float?, timeMs: Float) {
        val until = maxOf(timeMs, fingerMs)
        val before = finger
        // Between two places it went straight
        if (before != null) pass(before, at ?: before, until)
        fingerMs = until
        finger = at
        if (at != null) pass(at, at, until)
    }

    /** Keeps how near the notes the finger was while it went from one place to the other. */
    private fun pass(from: Float, to: Float, until: Float) {
        for (index in firstOpen until notes.size) {
            val note = notes[index]
            if (note.timeMs - SLIDE_MS > until) break
            if (states[index] != NoteState.WAITING || !isSlid(index)) continue
            val first = maxOf(fingerMs, note.timeMs - SLIDE_MS)
            val last = minOf(until, note.timeMs + SLIDE_MS)
            if (first > last) continue
            fun off(timeMs: Float) = from + (if (until > fingerMs) (to - from) * (timeMs - fingerMs) / (until - fingerMs) else 0f) - note.lane - 0.5f
            val one = off(first)
            val other = off(last)
            nearest[index] = minOf(nearest[index], if (one * other <= 0f) 0f else minOf(abs(one), abs(other)))
        }
    }

    /** The notes that came while the finger was in their lane. One that was not in the middle has still a moment to be better. */
    private fun slide(timeMs: Float) {
        finger?.let { pass(it, it, timeMs) }
        fingerMs = maxOf(fingerMs, timeMs)
        for (index in firstOpen until notes.size) {
            val note = notes[index]
            if (note.timeMs > timeMs) break
            if (states[index] != NoteState.WAITING || !isSlid(index)) continue
            val isPerfect = nearest[index] <= IN_MIDDLE
            if (isPerfect || nearest[index] <= IN_LANE && timeMs > note.timeMs + SLIDE_MS) slid += SlideTouch(note.lane, hit(index, isPerfect))
        }
    }

    /** What the finger has gone through since the last time that this was asked. */
    fun takeSlid(): List<SlideTouch> = if (slid.isEmpty()) emptyList() else slid.toList().also { slid.clear() }

    /** The last finger of a lane goes up. In a path it ends nothing. */
    fun release(lane: Int, timeMs: Float) {
        val index = held[lane]
        if (index == NONE || isInPath(index)) return
        if (timeMs >= notes[index].endMs - RELEASE_MS) return finishHeld(lane)
        countHeld(lane, timeMs)
        states[index] = NoteState.LET_GO
        held[lane] = NONE
    }

    private fun finishHeld(lane: Int) {
        val index = held[lane]
        if (index == NONE) return
        if (isHeld(lane)) countHeld(lane, notes[index].endMs.toFloat())
        states[index] = NoteState.HIT
        held[lane] = NONE
    }

    private fun countHeld(lane: Int, timeMs: Float) {
        val until = timeMs.coerceAtMost(notes[held[lane]].endMs.toFloat())
        if (until <= countedMs[lane]) return
        val gone = until - countedMs[lane]
        val bend = bendOf(lane)
        // Never more than half of what holding it gives, so that touching well is always worth more
        points += gone * HELD_POINTS_PER_MS * (1f + BEND_SHARE * bend) * multiplier
        if (!isFurious) fury = (fury + gone * bend * FURY_STEP / BEND_FURY_MS).coerceAtMost(1f)
        countedMs[lane] = until
    }

    /** Goes on until [timeMs]. Returns how many notes went by without being touched. */
    fun advance(timeMs: Float): Int {
        if (timeMs <= lastMs) return 0
        for (lane in held.indices) {
            val index = held[lane]
            if (index == NONE) continue
            if (timeMs >= notes[index].endMs) {
                if (isHeld(lane)) slid += SlideTouch(lane, Touch.PERFECT, isEnd = true)
                finishHeld(lane)
            } else if (isHeld(lane)) countHeld(lane, timeMs)
            // What goes by without the finger is not paid later
            else countedMs[lane] = maxOf(countedMs[lane], timeMs)
            bends[lane] *= exp(-(timeMs - lastMs) / BEND_LASTS_MS)
        }
        if (slides != null) slide(timeMs)
        if (isFurious) {
            fury -= (timeMs - lastMs) / FURY_LASTS_MS
            if (fury <= 0f) {
                fury = 0f
                isFurious = false
            }
        }
        lastMs = timeMs
        var lost = 0
        for (index in firstOpen until notes.size) {
            if (notes[index].timeMs + SLIDE_MS >= timeMs) break
            if (states[index] == NoteState.WAITING && (isSlid(index) || notes[index].timeMs + GOOD_MS < timeMs)) {
                states[index] = NoteState.MISSED
                lost++
            }
        }
        while (firstOpen < notes.size && states[firstOpen] != NoteState.WAITING) firstOpen++
        if (lost > 0) {
            missed += lost
            combo = 0
            please(-CROWD_LOST * lost)
        }
        return lost
    }

    fun startFury(): Boolean {
        if (!canStartFury) return false
        isFurious = true
        return true
    }

    fun result(): GameResult {
        val touched = perfect + good
        val all = touched + missed
        return GameResult(
            score = score,
            accuracy = if (all == 0) 0f else (perfect + good * 0.5f) / all,
            bestCombo = bestCombo,
            perfect = perfect,
            good = good,
            missed = missed,
            latenessMs = if (pressed < ENOUGH_TOUCHES) null else (lateness / pressed).roundToInt()
        )
    }

    companion object {
        const val PERFECT_MS = 50f
        const val GOOD_MS = 110f

        /** How long before and after a note the finger can be in its place. */
        const val SLIDE_MS = 60f

        /** How far from the middle of the lane it is still perfect, and where it is still in the lane, for a finger that is not exact. */
        private const val IN_MIDDLE = 0.28f
        private const val IN_LANE = 0.6f

        /** Nobody lifts the finger exactly at the end. */
        private const val RELEASE_MS = 150f

        private const val PERFECT_POINTS = 100
        private const val GOOD_POINTS = 50
        private const val HELD_POINTS_PER_MS = 0.1

        /** A finger that moves about this much in [BEND_LASTS_MS] bends the note all that it can. */
        private const val BEND_DP = 60f
        private const val BEND_LASTS_MS = 200f

        /** No finger is completely still. */
        private const val STILL = 0.1f
        private const val BEND_SHARE = 0.5f

        /** How long a note has to be bent for the fury to grow as with a note. */
        private const val BEND_FURY_MS = 600f
        private const val COMBO_STEP = 10
        private const val MAX_MULTIPLIER = 4

        private const val FURY_COMBO = 5
        private const val FURY_STEP = 1f / 50
        private const val FURY_LASTS_MS = 12_000f

        private const val FIRST_CROWD = 0.6f
        private const val CROWD_PERFECT = 0.02f
        private const val CROWD_GOOD = 0.012f
        private const val CROWD_LOST = 0.028f
        private const val CROWD_MISTAKE = 0.008f

        /** Under this, the crowd is about to throw the band out. */
        const val ANGRY_CROWD = 0.25f

        private const val ENOUGH_TOUCHES = 20
        private const val NONE = -1
    }
}
