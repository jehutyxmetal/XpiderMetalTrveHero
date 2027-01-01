package com.jehutyx.apps.trvehero.core.career

/**
 * How long the songs that the chance chooses for the concerts can be. The player says it when a career begins.
 *
 * @property minutes 0 if there is no limit
 */
enum class SongLength(val minutes: Int) {
    THREE(3), FOUR(4), FIVE(5), SEVEN(7), ANY(0);

    /** As it is shown: one of 4:00 and a bit is of four minutes. */
    fun fits(durationMs: Long): Boolean = this == ANY || durationMs / 1_000 <= minutes * 60L

    companion object {
        fun of(minutes: Int): SongLength = entries.find { it.minutes == minutes } ?: ANY
    }
}
