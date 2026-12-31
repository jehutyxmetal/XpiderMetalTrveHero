package com.jehutyx.apps.trvehero.core.career

/** The genres that are written in a song, as each one likes to write them. */
object Genres {
    private val BETWEEN = Regex("[;/,|]")

    /** Those of the family of black and death metal that don't say so. */
    private val EXTREME = listOf("death", "blackened", "blackgaze", "grind", "gore", "war metal")

    /** "Black Metal; Doom" are two. */
    fun of(text: String?): Set<String> = text.orEmpty().split(BETWEEN).map { it.trim().lowercase() }.filterTo(LinkedHashSet()) { it.isNotEmpty() }

    /** Black metal, death metal and what came from them, but not the other music that is called black. */
    fun isExtreme(genre: String): Boolean = genre == "black" || ("black" in genre && "metal" in genre) || EXTREME.any { it in genre }

    fun isMetal(genre: String): Boolean = "metal" in genre || isExtreme(genre)
}
