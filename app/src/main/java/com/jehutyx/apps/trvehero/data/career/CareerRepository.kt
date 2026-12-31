package com.jehutyx.apps.trvehero.data.career

import androidx.room.withTransaction
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.Genres
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.GigRun
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.MeasuredSong
import com.jehutyx.apps.trvehero.core.career.Reward
import com.jehutyx.apps.trvehero.core.career.Rewards
import com.jehutyx.apps.trvehero.core.career.Setlist
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.data.db.BandEntity
import com.jehutyx.apps.trvehero.data.db.CareerDao
import com.jehutyx.apps.trvehero.data.db.GameDatabase
import com.jehutyx.apps.trvehero.data.db.GigEntity
import com.jehutyx.apps.trvehero.data.db.SongDifficultyEntity
import com.jehutyx.apps.trvehero.data.game.SongHitsRepository
import com.jehutyx.apps.trvehero.data.library.LibraryRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** @property wanted how many songs have to be measured before there are concerts */
data class SongPool(val songs: List<MeasuredSong>, val wanted: Int) {
    val isEnough: Boolean get() = songs.size >= wanted

    /** Whether any concert can have its songs by chance. */
    val canPlay: Boolean get() = isEnough && songs.isNotEmpty()
}

/** @property isChosen whether the player chose them, and not the chance */
data class GigSongs(val tracks: List<Track>, val isChosen: Boolean)

/** What a concert gave, once it is over. */
data class GigEnd(val stars: Int, val before: Int, val reward: Reward, val timesOut: Int)

/** One of the careers of the player. The first one of all is the one that is played. */
data class Career(val band: Band, val stars: Int)

/** The bands of the player with their careers, and the songs that they can play. All that is not told apart is of the last band that was opened. */
@Singleton
class CareerRepository @Inject constructor(
    private val database: GameDatabase, private val dao: CareerDao, private val library: LibraryRepository, private val songHits: SongHitsRepository,
    private val images: BandImages
) {
    /** Null until there is one. */
    val band: Flow<Band?> = dao.observeBand().map { it?.toBand() }.distinctUntilChanged()

    val careers: Flow<List<Career>> = combine(dao.observeBands(), dao.observeStars()) { bands, stars ->
        val byBand = stars.associate { it.bandId to it.stars }
        bands.map { Career(it.toBand(), byBand[it.id] ?: 0) }
    }.distinctUntilChanged()

    /** The songs that the player chose for each concert. */
    val chosen: Flow<Map<Gig, List<Track>>> = combine(dao.observeGigs(), library.tracks.filterNotNull()) { gigs, tracks ->
        val byId = tracks.associateBy { it.id }
        gigs.filter { it.isChosen }.mapNotNull { row -> Gig.of(row.gig)?.let { it to row.songs.ids().mapNotNull(byId::get) } }.filter { it.second.isNotEmpty() }.toMap()
    }.distinctUntilChanged()

    /** The best stars of each concert that was finished. */
    val stars: Flow<Map<Gig, Int>> = dao.observeGigs().map { gigs -> gigs.mapNotNull { row -> Gig.of(row.gig)?.let { it to row.stars } }.filter { it.second > 0 }.toMap() }
        .distinctUntilChanged()

    val pool: Flow<SongPool> = combine(dao.observeDifficulties(), library.tracks.filterNotNull(), ::poolOf).flowOn(Dispatchers.Default).distinctUntilChanged()

    /** Only the songs that are still in the phone. */
    private fun poolOf(rows: List<SongDifficultyEntity>, tracks: List<Track>): SongPool {
        val byId = rows.associateBy { it.trackId }
        val playable = candidates(tracks)
        val known = playable.mapNotNull { track -> byId[track.id]?.takeIf { it.isOf(track) } }
        val unreadable = known.count { it.difficulty == null }
        val genres = playable.associate { it.id to Genres.of(it.genre) }
        return SongPool(known.mapNotNull { row -> row.difficulty?.let { MeasuredSong(row.trackId, it, genres[row.trackId].orEmpty()) } }, wanted = (playable.size - unreadable).coerceIn(0, FEWEST))
    }

    private fun SongDifficultyEntity.isOf(track: Track) = abs(durationMs - track.durationMs) < 1_000L

    /** Ringtones and hours of talking are not for a concert, unless there is little else. */
    private fun candidates(tracks: List<Track>): List<Track> = tracks.filter { it.durationMs in USUAL_MS }.takeIf { it.size >= FEWEST } ?: tracks.filter { it.durationMs <= USUAL_MS.last }

    /**
     * Listens to some of the songs, chosen by chance, until there are enough of them. It takes long: cancel it when something else needs the phone.
     *
     * @param onProgress of each song, from 0 to 1, in another thread
     */
    suspend fun measureSongs(onProgress: (Float) -> Unit) {
        val tracks = library.tracks.filterNotNull().first()
        val known = dao.difficulties().associateBy { it.trackId }
        val all = candidates(tracks)
        val left = all.filter { track -> known[track.id]?.isOf(track) != true }.shuffled()
        // The festival needs its own ones, although there are already enough of the others
        fun List<Track>.extreme() = filter { track -> Genres.of(track.genre).any(Genres::isExtreme) }
        val forFestival = left.extreme().take((EXTREME - (all.extreme().size - left.extreme().size)).coerceAtLeast(0))
        val usual = (left - forFestival.toSet()).take((MOST - (all.size - left.size) - forFestival.size).coerceAtLeast(0))
        // First a few of any kind, for the career to begin soon
        for (track in usual.take(FEWEST) + forFestival + usual.drop(FEWEST)) {
            val difficulty = songHits.hitsOf(track, onProgress)?.let(Setlist::difficultyOf)
            dao.putDifficulty(SongDifficultyEntity(track.id, track.durationMs, difficulty))
            onProgress(0f)
        }
    }

    /** Begins another career, which is the one that is played from now on. */
    suspend fun add(band: Band) = withContext(NonCancellable) {
        database.withTransaction {
            val id = (dao.bands().maxOfOrNull { it.id } ?: 0) + 1
            dao.deleteGigs(id)
            dao.putBand(band.copy(id = id).toEntity(openedAtMs = System.currentTimeMillis()))
        }
        cleanImages()
    }

    /** Only how it looks: what it has won, and its songs, stay. */
    suspend fun saveLook(look: Band) = withContext(NonCancellable) {
        change { it.copy(name = look.name, logo = look.logo, color = look.color, image = look.image, imageCredit = look.imageCredit) }
        cleanImages()
    }

    suspend fun open(id: Int) = dao.openBand(id, System.currentTimeMillis())

    /** With all its concerts. It can't be undone. */
    suspend fun delete(id: Int) = withContext(NonCancellable) {
        database.withTransaction {
            dao.deleteGigs(id)
            dao.deleteBand(id)
        }
        cleanImages()
    }

    private suspend fun cleanImages() = images.keepOnly(dao.bands().mapTo(HashSet()) { it.image })

    /** The songs can't be changed any more. */
    suspend fun start() = change { it.copy(hasStarted = true) }

    suspend fun buy(gear: Gear) = change { it.buy(gear) }

    suspend fun use(gear: Gear) = change { it.use(gear) }

    private suspend fun change(how: (Band) -> Band) = database.withTransaction {
        val row = dao.band() ?: return@withTransaction
        dao.putBand(how(row.toBand()).toEntity(row.openedAtMs))
    }

    /**
     * The songs of a concert, which are always the same: the ones that the player chose before the career began, or else some by
     * chance. If they are not in the phone any more, others take their place.
     */
    suspend fun setlist(gig: Gig): GigSongs {
        val tracks = library.tracks.filterNotNull().first()
        val byId = tracks.associateBy { it.id }
        return database.withTransaction {
            val band = dao.band() ?: return@withTransaction GigSongs(emptyList(), isChosen = false)
            val songs = poolOf(dao.difficulties(), tracks).songs
            val gigs = dao.gigs(band.id)
            val row = gigs.find { it.gig == gig.key }
            val before = row?.songs.ids()
            val here = before.mapNotNull(byId::get)
            if (row?.isChosen == true && here.isNotEmpty()) return@withTransaction GigSongs(here, isChosen = true)
            val playable = songs.mapTo(HashSet()) { it.id }
            val kept = before.filter { it in playable }.take(Gig.SONGS)
            val count = minOf(Gig.SONGS, songs.size)
            val all = if (kept.size >= count) kept else {
                val new = Setlist.choose(songs.filter { it.id !in kept }, gig, gigs.othersThan(gig), Random.Default, count - kept.size)
                val difficulty = songs.associate { it.id to it.difficulty }
                (kept + new).sortedBy { difficulty[it] }
            }
            if (all != before) dao.putGig((row ?: GigEntity(band.id, gig.key, "")).copy(songs = all.joinToString(","), isChosen = false))
            GigSongs(all.mapNotNull(byId::get), isChosen = false)
        }
    }

    private fun List<GigEntity>.othersThan(gig: Gig): Set<Long> = filter { it.gig != gig.key }.flatMap { it.songs.ids() }.toSet()

    /** Three by chance, for the player to begin with. Empty if no song was listened to yet. */
    suspend fun suggest(gig: Gig): List<Long> {
        val band = dao.band() ?: return emptyList()
        return Setlist.choose(pool.first().songs, gig, dao.gigs(band.id).othersThan(gig), Random.Default)
    }

    /** The ones that the player wants, as many as they are and in their order. Without any, they are by chance. Only until the career begins. */
    suspend fun setSongs(gig: Gig, songs: List<Long>) = database.withTransaction {
        val band = dao.band()?.takeIf { !it.hasStarted } ?: return@withTransaction
        if (songs.isEmpty()) dao.deleteGig(band.id, gig.key) else dao.putGig(GigEntity(band.id, gig.key, songs.joinToString(","), isChosen = true))
    }

    /** Pays the band. Call it only once for each concert. */
    suspend fun finish(run: GigRun): GigEnd = database.withTransaction {
        val bandRow = dao.band()
        val band = bandRow?.toBand()
        val row = bandRow?.let { dao.gigs(it.id).find { gig -> gig.gig == run.gig.key } } ?: GigEntity(bandRow?.id ?: 0, run.gig.key, run.songs.joinToString(","))
        val stars = run.stars
        val reward = Rewards.of(run.gig, stars, row.stars, run.level, run.timesOut, band?.bonus ?: 0, run.songs.size)
        if (bandRow != null) dao.putGig(row.copy(stars = maxOf(row.stars, stars), score = maxOf(row.score, run.score)))
        if (band != null) dao.putBand(band.copy(money = band.money + reward.money, fans = band.fans + reward.fans).toEntity(bandRow.openedAtMs))
        GigEnd(stars, row.stars, reward, run.timesOut)
    }

    private fun String?.ids(): List<Long> = this?.split(',')?.mapNotNull(String::toLongOrNull).orEmpty()

    private fun BandEntity.toBand(): Band {
        fun gears(names: String) = names.split(',').mapNotNull { name -> Gear.entries.find { it.name == name } }
        return Band(
            name, Logo(logo), BandColor.entries.find { it.name == color } ?: BandColor.RED, money, fans,
            Gear.first + gears(owned), (Gear.first + gears(used)).associateBy { it.kind }, image, imageCredit, picksSongs, hasStarted, id
        )
    }

    private fun Band.toEntity(openedAtMs: Long) = BandEntity(
        id = id, name = name, logo = logo.text, color = color.name, money = money, fans = fans,
        owned = owned.joinToString(",") { it.name }, used = used.values.joinToString(",") { it.name },
        image = image, imageCredit = imageCredit, picksSongs = picksSongs, hasStarted = hasStarted, openedAtMs = openedAtMs
    )

    private companion object {
        /** From a minute to twelve. */
        val USUAL_MS = 60_000L..720_000L

        /** To tell the easy ones from the hard ones. */
        const val FEWEST = 6

        /** Enough for all the concerts to be different. */
        const val MOST = 48

        /** Of black and death metal, for the three concerts of the festival to change. */
        const val EXTREME = 15
    }
}
