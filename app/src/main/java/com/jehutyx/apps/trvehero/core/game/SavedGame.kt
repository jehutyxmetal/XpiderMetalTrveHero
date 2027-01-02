package com.jehutyx.apps.trvehero.core.game

import com.jehutyx.apps.trvehero.core.model.Track
import kotlin.math.abs

/** Each value by its name. What another version of the game doesn't know is left out, and what it misses has its usual value. */
typealias Row = Map<String, String>

/** One career, with all that it has. @property story null for a band that only gives concerts */
data class SavedCareer(val band: Row, val gigs: List<Row>, val story: Row?) {
    /** Whether it has come to the same. Its songs may be others by now, as the chance gives them. */
    fun isSameAs(other: SavedCareer): Boolean =
        (band - ONLY_HERE).agreesWith(other.band - ONLY_HERE) && played() == other.played() && (story == null) == (other.story == null) && (story.orEmpty() - "bandId").agreesWith(other.story.orEmpty() - "bandId")

    private fun played() = gigs.filter { (it["stars"]?.toIntOrNull() ?: 0) > 0 }.map { Triple(it["gig"], it["stars"], it["score"]) }.toSet()

    /** In what both of them know. */
    private fun Row.agreesWith(other: Row) = all { (name, value) -> other[name].let { it == null || it == value } }

    /** As another one of the phone. */
    fun withId(id: Int): SavedCareer = SavedCareer(band + ("id" to "$id"), gigs.map { it + ("bandId" to "$id") }, story?.let { it + ("bandId" to "$id") })

    private companion object {
        val ONLY_HERE = setOf("id", "openedAtMs", "image")
    }
}

/**
 * All that the player has done and chosen, to be kept out of the phone.
 *
 * @property songs the ones that are named in it. The phone gives other ids to the songs when they are copied again
 */
data class SavedGame(val settings: Row, val careers: List<SavedCareer>, val records: List<Row>, val songs: List<Row>) {
    /** The ids of the songs that are named in it. */
    val named: Set<Long> get() = (careers.flatMap { it.gigs }.flatMap { it["songs"].ids() } + records.mapNotNull { it["trackId"]?.toLongOrNull() } + settings[RECENT].ids()).toSet()

    /** With the ids of the songs of this phone. The ones that are not here are left out. */
    fun on(tracks: List<Track>): SavedGame {
        val here = idsOn(tracks)
        fun Row.moved(name: String): Row = this[name]?.let { old -> this + (name to old.ids().mapNotNull(here::get).joinToString(",")) } ?: this
        return copy(
            settings = settings.moved(RECENT),
            careers = careers.map { career -> career.copy(gigs = career.gigs.map { it.moved("songs") }) },
            records = records.mapNotNull { record -> here[record["trackId"]?.toLongOrNull()]?.let { record + ("trackId" to "$it") } }
        )
    }

    /** The new id of each song that is here too. */
    fun idsOn(tracks: List<Track>): Map<Long, Long> {
        val byTitle = tracks.groupBy { it.title }
        return songs.mapNotNull { song ->
            val id = song["id"]?.toLongOrNull() ?: return@mapNotNull null
            val length = song["durationMs"]?.toLongOrNull() ?: return@mapNotNull null
            val alike = byTitle[song["title"]].orEmpty().filter { abs(it.durationMs - length) < 1_000L }
            // The ones without an artist say so in the language of the game
            val one = alike.find { it.id == id } ?: alike.find { it.artist == song["artist"] } ?: alike.singleOrNull()
            one?.let { id to it.id }
        }.toMap()
    }

    internal fun toTables(): Map<String, List<Row>> = mapOf(
        "settings" to listOf(settings), "bands" to careers.map { it.band }, "gigs" to careers.flatMap { it.gigs }, "stories" to careers.mapNotNull { it.story }, "records" to records, "songs" to songs
    )

    companion object {
        /** Its name in the settings. */
        const val RECENT = "recent_songs"

        fun songOf(track: Track): Row = mapOf("id" to "${track.id}", "title" to track.title, "artist" to track.artist, "durationMs" to "${track.durationMs}")

        /** Puts together what is of each band. */
        fun careersOf(bands: List<Row>, gigs: List<Row>, stories: List<Row>): List<SavedCareer> = bands.map { band ->
            SavedCareer(band, gigs.filter { it["bandId"] == band["id"] }, stories.find { it["bandId"] == band["id"] })
        }

        internal fun of(tables: Map<String, List<Row>>): SavedGame {
            fun rows(name: String) = tables[name].orEmpty()
            return SavedGame(rows("settings").firstOrNull().orEmpty(), careersOf(rows("bands"), rows("gigs"), rows("stories")), rows("records"), rows("songs"))
        }

        private fun String?.ids(): List<Long> = this?.split(',')?.mapNotNull(String::toLongOrNull).orEmpty()
    }
}
