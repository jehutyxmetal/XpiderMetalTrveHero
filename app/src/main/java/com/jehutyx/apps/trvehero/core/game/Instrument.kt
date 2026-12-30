package com.jehutyx.apps.trvehero.core.game

/** What is played. */
enum class Instrument {
    GUITAR,

    /** Its lanes are always those of [Drum], in their order. */
    DRUMS;

    fun lanes(level: GameLevel): Int = if (this == DRUMS) Drum.entries.size else level.lanes
}
