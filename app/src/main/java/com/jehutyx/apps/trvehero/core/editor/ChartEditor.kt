package com.jehutyx.apps.trvehero.core.editor

import com.jehutyx.apps.trvehero.core.game.GameNote
import kotlin.math.abs

/** What is changed by hand in the notes of a song. The lists are always in order, and the ones that are given don't change. */
object ChartEditor {
    /** Two notes of a lane that are nearer can't be told apart by the game. */
    const val LEAST_APART_MS = 100

    /** To lift the finger before the next note of the lane. */
    const val REST_MS = 100
    const val LEAST_LONG_MS = 250

    /** To have time to touch the last one. */
    const val LAST_TOUCH_MS = 300

    val ORDER: Comparator<GameNote> = compareBy({ it.timeMs }, { it.lane })

    /** @property note as it was left, which can be shorter */
    data class Placed(val notes: List<GameNote>, val note: GameNote)

    /**
     * Puts [note], in the place of [instead] if there is one. The long notes of its lane that would reach the next one are
     * shortened. Null if there is another note there.
     */
    fun put(notes: List<GameNote>, note: GameNote, songMs: Int, instead: GameNote? = null): Placed? {
        val timeMs = note.timeMs.coerceIn(0, maxOf(0, songMs - LAST_TOUCH_MS))
        val others = if (instead == null) notes else notes - instead
        val lane = others.filter { it.lane == note.lane }
        if (lane.any { abs(it.timeMs - timeMs) < LEAST_APART_MS }) return null
        val next = lane.firstOrNull { it.timeMs > timeMs }
        val placed = note.copy(timeMs = timeMs).endingBefore(next?.let { it.timeMs - REST_MS } ?: songMs)
        val before = lane.lastOrNull { it.timeMs < timeMs }
        val rest = if (before == null) others else others.map { if (it == before) it.endingBefore(timeMs - REST_MS) else it }
        return Placed((rest + placed).sortedWith(ORDER), placed)
    }

    private fun GameNote.endingBefore(limitMs: Int): GameNote {
        val length = minOf(lengthMs, limitMs - timeMs)
        return copy(lengthMs = if (length < LEAST_LONG_MS) 0 else length)
    }
}

/** What was there before each change, and after it if it was undone. */
class EditHistory<T>(first: T) {
    private val before = ArrayDeque<T>()
    private val after = ArrayDeque<T>()
    var current: T = first
        private set
    val canUndo: Boolean get() = before.isNotEmpty()
    val canRedo: Boolean get() = after.isNotEmpty()

    fun add(new: T) {
        if (new == current) return
        before.addLast(current)
        if (before.size > MOST) before.removeFirst()
        after.clear()
        current = new
    }

    fun undo() {
        val last = before.removeLastOrNull() ?: return
        after.addLast(current)
        current = last
    }

    fun redo() {
        val next = after.removeLastOrNull() ?: return
        before.addLast(current)
        current = next
    }

    private companion object {
        const val MOST = 300
    }
}

/** The notes as text, to keep them. */
object SavedNotes {
    fun write(notes: List<GameNote>): String = notes.joinToString(";") { "${it.timeMs},${it.lane},${it.lengthMs}" }

    /** What is damaged is left out. */
    fun read(text: String, lanes: Int): List<GameNote> = text.split(';').mapNotNull { note ->
        val numbers = note.split(',').mapNotNull(String::toIntOrNull)
        if (numbers.size != 3 || numbers[0] < 0 || numbers[1] !in 0 until lanes || numbers[2] < 0) null else GameNote(numbers[0], numbers[1], numbers[2])
    }.distinctBy { it.timeMs to it.lane }.sortedWith(ChartEditor.ORDER)
}
