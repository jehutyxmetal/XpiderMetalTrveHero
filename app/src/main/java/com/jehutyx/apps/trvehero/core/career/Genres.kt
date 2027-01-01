package com.jehutyx.apps.trvehero.core.career

/** The genres that are written in a song, as each one likes to write them. */
object Genres {
    private val BETWEEN = Regex("[;/,|]")
    private val SPACES = Regex("[-_\\s]+")

    /** What some programs write when they don't know it. */
    private val NOTHING = setOf("", "genre", "género", "genero", "unknown", "<unknown>", "unknown genre", "desconocido", "other", "otro", "none", "misc")

    /** Those of the family of black and death metal that don't say so. */
    private val EXTREME = listOf("death", "blackened", "blackgaze", "grind", "gore", "war metal")

    /** How hard its songs usually are, from 0 to 1. Of those that are in a name, the longest one says it. */
    private val LEVELS = mapOf(
        "ambient" to 0.1f, "acoustic" to 0.15f, "ballad" to 0.15f, "balada" to 0.15f, "bolero" to 0.15f, "new age" to 0.1f,
        "pop" to 0.25f, "reggae" to 0.25f, "country" to 0.25f, "blues" to 0.3f, "soul" to 0.25f, "folk" to 0.3f, "classical" to 0.35f, "jazz" to 0.45f,
        "hip hop" to 0.3f, "rap" to 0.3f, "electronic" to 0.4f, "techno" to 0.4f, "industrial" to 0.45f, "drum and bass" to 0.65f,
        "rock" to 0.35f, "hard rock" to 0.4f, "alternative" to 0.4f, "indie" to 0.35f, "grunge" to 0.4f, "glam" to 0.4f, "post rock" to 0.35f,
        "progressive" to 0.55f, "ska" to 0.45f, "punk" to 0.5f, "hardcore" to 0.6f, "stoner" to 0.35f,
        "metal" to 0.55f, "heavy metal" to 0.5f, "nu metal" to 0.5f, "gothic" to 0.4f, "doom" to 0.3f, "funeral doom" to 0.15f, "sludge" to 0.4f,
        "folk metal" to 0.55f, "viking" to 0.55f, "groove metal" to 0.6f, "symphonic" to 0.6f, "power metal" to 0.6f, "metalcore" to 0.65f,
        "progressive metal" to 0.7f, "neoclassical" to 0.8f, "speed metal" to 0.75f, "thrash" to 0.75f, "djent" to 0.8f, "mathcore" to 0.9f,
        "black" to 0.8f, "black metal" to 0.8f, "post black metal" to 0.65f, "blackgaze" to 0.6f, "atmospheric black metal" to 0.65f, "depressive" to 0.45f,
        "war metal" to 0.9f, "death" to 0.85f, "death doom" to 0.5f, "melodic death metal" to 0.72f, "blackened" to 0.85f, "deathcore" to 0.85f,
        "technical death metal" to 0.98f, "tech death" to 0.98f, "brutal death metal" to 0.95f, "grind" to 0.95f, "goregrind" to 0.95f
    )

    /** "Black Metal; Doom" are two. */
    fun of(text: String?): Set<String> = text.orEmpty().split(BETWEEN).map { it.trim().lowercase() }.filterTo(LinkedHashSet()) { it !in NOTHING }

    /** Black metal, death metal and what came from them, but not the other music that is called black. */
    fun isExtreme(genre: String): Boolean = genre == "black" || ("black" in genre && "metal" in genre) || EXTREME.any { it in genre }

    fun isMetal(genre: String): Boolean = "metal" in genre || isExtreme(genre)

    /** Null for one that is not known. */
    fun levelOf(genre: String): Float? {
        val words = " ${genre.replace(SPACES, " ").trim()} "
        // Whole words, or a trap song would be rap. "grind" and a few more are also parts of others
        return LEVELS.entries.filter { (name, _) -> " $name " in words || (name in PARTS && name in words) }.maxByOrNull { it.key.length }?.value
    }

    fun levelOf(genres: Set<String>): Float? = genres.mapNotNull(::levelOf).takeIf { it.isNotEmpty() }?.average()?.toFloat()

    private val PARTS = setOf("grind", "death", "black", "thrash", "punk", "doom")
}
