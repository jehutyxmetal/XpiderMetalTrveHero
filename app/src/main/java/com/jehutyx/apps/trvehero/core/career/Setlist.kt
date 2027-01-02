package com.jehutyx.apps.trvehero.core.career

import com.jehutyx.apps.trvehero.core.model.Track
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.sqrt
import kotlin.random.Random

/** A song that was listened to. @property difficulty the one of [Difficulty] */
data class MeasuredSong(val id: Long, val difficulty: Float, val genres: Set<String> = emptySet()) {
    val isExtreme: Boolean get() = genres.any(Genres::isExtreme)
}

/** What each concert of a career is about, and its songs. A theme is a genre, or empty if the concert has none. */
object Setlist {
    /** Of the songs of the right difficulty, how many more than needed there are for the chance to choose. */
    private const val CHOICE = 3

    /** One of the street is played many times. */
    private const val STREET_CHOICE = 12

    /** A song of the concert before is the last choice, as if it were this much harder. */
    private const val JUST_PLAYED = 1f

    /** From a minute to twelve. */
    private val USUAL_MS = 60_000L..720_000L

    /** To tell the easy ones from the hard ones. */
    const val FEWEST = 6

    /** Ringtones and hours of talking are not for a concert, unless there is little else. Never one longer than [length]. */
    fun candidates(tracks: List<Track>, length: SongLength): List<Track> {
        val short = tracks.filter { length.fits(it.durationMs) && it.durationMs <= USUAL_MS.last }
        return short.filter { it.durationMs >= USUAL_MS.first }.takeIf { it.size >= FEWEST } ?: short
    }

    /** How hard the songs of a concert are: easy in the first one of all, and very hard in the last one. */
    fun wantedOf(gig: Gig): Float = 0.25f + 0.6f * gig.place

    /**
     * What each of the [free] concerts will be about. The genres with more songs come out more, and the hard ones later. The
     * festival chooses first, and only among black metal, death metal and what came from them.
     *
     * @param songs the genres of each song of the phone
     * @param taken the themes that other concerts already have
     */
    fun themes(songs: Collection<Set<String>>, free: List<Gig>, taken: Map<Gig, String>, chance: Random): Map<Gig, String> {
        val counts = songs.flatten().groupingBy { it }.eachCount().toSortedMap()
        val left = HashMap(counts)
        val themes = HashMap(taken)
        var songsLeft = songs.size
        fun take(gig: Gig, theme: String) {
            left.computeIfPresent(theme) { _, count -> count - gig.songs }
            songsLeft -= gig.songs
        }
        taken.forEach(::take)
        for (gig in free.sortedWith(compareBy({ it.venue != Venue.FESTIVAL }, { it.place }))) {
            fun withSongs(of: Map<String, Int>) = counts.keys.filter { (of[it] ?: 0) >= gig.songs && (gig.venue != Venue.FESTIVAL || Genres.isExtreme(it)) }
            // Once all the songs are in some concert, they have to be repeated anyway
            val options = withSongs(left).ifEmpty { if (songsLeft < gig.songs) withSongs(counts) else emptyList() }
            val near = themes.filterKeys { it.venue == gig.venue }.values
            val theme = draw(options.filter { it !in near }.ifEmpty { options }, chance) { genre ->
                val off = (Genres.levelOf(genre) ?: 0.5f) - wantedOf(gig)
                sqrt(counts.getValue(genre).toFloat()) * exp(-off * off / 0.08f)
            }.orEmpty()
            themes[gig] = theme
            take(gig, theme)
        }
        return free.associateWith { themes.getValue(it) }
    }

    private fun draw(options: List<String>, chance: Random, weightOf: (String) -> Float): String? {
        var place = chance.nextFloat() * options.map(weightOf).sum()
        return options.firstOrNull { option -> (place - weightOf(option)).also { place = it } <= 0f } ?: options.lastOrNull()
    }

    /** What some songs are about, if most of them share a genre. */
    fun themeOf(songs: List<Set<String>>): String {
        val best = songs.flatten().groupingBy { it }.eachCount().maxByOrNull { it.value } ?: return ""
        return if (best.value * 2 > songs.size) best.key else ""
    }

    /**
     * The songs for a concert by chance, the easiest one first: those of its [theme] that are about as hard as its place asks
     * for. No song is in two concerts while there are others, although they are not of the theme. If they have to be repeated,
     * better the ones of the concerts that are far.
     *
     * @param played the songs of the other concerts
     * @param reserved the themes of the concerts that have no songs yet, which are left for them if possible
     */
    fun choose(
        all: List<MeasuredSong>, gig: Gig, theme: String, played: Map<Gig, List<Long>>, chance: Random, count: Int = gig.songs, reserved: Set<String> = emptySet()
    ): List<Long> {
        val isFestival = gig.venue == Venue.FESTIVAL
        /** How near the nearest concert with each song is: 1 for the one beside this, and a half for the next one. */
        val near = HashMap<Long, Float>()
        for ((other, songs) in played) for (id in songs) near.merge(id, 1f / abs(other.order - gig.order).coerceAtLeast(1), ::maxOf)
        val isNew = { song: MeasuredSong -> song.id !in near }
        val isThemed = { song: MeasuredSong -> theme in song.genres }
        val groups = listOf<(MeasuredSong) -> Boolean>(
            { isNew(it) && isThemed(it) },
            { isFestival && isNew(it) && it.isExtreme },
            { isFestival && isNew(it) && it.genres.any(Genres::isMetal) },
            { isNew(it) && it.genres.none(reserved::contains) },
            isNew,
            isThemed,
            { isFestival && it.isExtreme },
            { true }
        )
        val chosen = LinkedHashSet<MeasuredSong>()
        for (belongs in groups) {
            val wanted = count - chosen.size
            if (wanted <= 0) break
            val group = all.filter { it !in chosen && belongs(it) }
                .sortedWith(compareBy({ abs(it.difficulty - wantedOf(gig)) + (near[it.id] ?: 0f) * JUST_PLAYED }, { it.id }))
            // Of the repeated ones, only the best
            val choice = if (group.any(isNew)) wanted * (if (gig.isMain) CHOICE else STREET_CHOICE) else wanted
            chosen += group.take(choice).shuffled(chance).take(wanted)
        }
        return chosen.sortedWith(compareBy({ it.difficulty }, { it.id })).map { it.id }
    }

    /**
     * Which songs to listen to, and in which order, for the first concerts to have theirs soon.
     *
     * @param left the ones that nobody has listened to, with their genres
     * @param ready the ones that are not in any concert and can already be
     * @param concerts the ones that have no songs yet, with their themes, from the first one
     */
    fun listeningOrder(left: Map<Long, Set<String>>, ready: Collection<Set<String>>, concerts: List<Pair<Gig, String>>, most: Int, chance: Random): List<Long> {
        val waiting = left.keys.shuffled(chance)
        val order = LinkedHashSet<Long>()
        fun isOf(genres: Set<String>, theme: String) = theme.isEmpty() || theme in genres
        // First what is needed, and then some more, for the difficulty to have something to choose
        for (more in floatArrayOf(1f, 1.5f)) {
            val needed = HashMap<String, Int>()
            for ((gig, theme) in concerts) {
                val count = needed.merge(theme, gig.songs, Int::plus)!!
                val missing = ceil(count * more).toInt() - ready.count { isOf(it, theme) } - order.count { isOf(left.getValue(it), theme) }
                if (missing > 0) order += waiting.filter { it !in order && isOf(left.getValue(it), theme) }.take(missing)
            }
        }
        return order.toList() + waiting.filter { it !in order }.take((most - order.size).coerceAtLeast(0))
    }
}
