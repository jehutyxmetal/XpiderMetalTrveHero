package com.jehutyx.apps.trvehero.core.game

/** What is played. */
enum class Instrument {
    GUITAR,

    /** Played as the guitar, with the low notes of the song. */
    BASS,

    /** Its lanes are always those of [Drum], in their order. */
    DRUMS;

    /** Whether it has notes that are held, and as many buttons as the player wants. */
    val hasFrets: Boolean get() = this != DRUMS

    fun lanes(level: GameLevel, frets: Frets = Frets.AUTO): Int = if (this == DRUMS) Drum.entries.size else frets.count ?: level.lanes
}

/** How many buttons the guitar and the bass have. It changes where the notes are, and not how many. @property count null for those of each level */
enum class Frets(val count: Int?) {
    AUTO(null), THREE(3), FOUR(4), FIVE(5);

    /** What it means there: [AUTO] if it changes nothing, for the records to be the same ones. */
    fun on(instrument: Instrument, level: GameLevel): Frets = if (instrument == Instrument.DRUMS || count == level.lanes) AUTO else this

    /** The name to keep something of a level. Without other frets it is only that of the level, as it always was. */
    fun keyOf(instrument: Instrument, level: GameLevel): String = level.name + on(instrument, level).count?.let { "_$it" }.orEmpty()
}
