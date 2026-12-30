package com.jehutyx.apps.trvehero.data.career

import androidx.room.withTransaction
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Gear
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** @property wanted how many songs have to be measured before there are concerts */
data class SongPool(val songs: List<MeasuredSong>, val wanted: Int) {
    val isEnough: Boolean get() = songs.size >= wanted
}

/** What a concert gave, once it is over. */
data class GigEnd(val stars: Int, val before: Int, val reward: Reward, val timesOut: Int)

/** The band of the player, its concerts, and the songs that it can play. */
@Singleton
class CareerRepository @Inject constructor(
    private val database: GameDatabase, private val dao: CareerDao, private val library: LibraryRepository, private val songHits: SongHitsRepository
) {
    /** Null until there is one. */
    val band: Flow<Band?> = dao.observeBand().map { it?.toBand() }.distinctUntilChanged()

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
        return SongPool(known.mapNotNull { row -> row.difficulty?.let { MeasuredSong(row.trackId, it) } }, wanted = (playable.size - unreadable).coerceIn(0, FEWEST))
    }

    private fun SongDifficultyEntity.isOf(track: Track) = abs(durationMs - track.durationMs) < 1_000L

    /** Ringtones and hours of talking are not for a concert, unless there is little else. */
    private fun candidates(tracks: List<Track>): List<Track> = tracks.filter { it.durationMs in USUAL_MS }.takeIf { it.size >= FEWEST } ?: tracks.filter { it.durationMs <= USUAL_MS.last }

    /** Listens to some of the songs, chosen by chance, until there are enough of them. It takes long: cancel it when something else needs the phone. */
    suspend fun measureSongs() {
        val tracks = library.tracks.filterNotNull().first()
        val known = dao.difficulties().associateBy { it.trackId }
        val all = candidates(tracks)
        val left = all.filter { track -> known[track.id]?.isOf(track) != true }.shuffled()
        for (track in left.take((MOST - (all.size - left.size)).coerceAtLeast(0))) {
            val difficulty = songHits.hitsOf(track)?.let(Setlist::difficultyOf)
            dao.putDifficulty(SongDifficultyEntity(track.id, track.durationMs, difficulty))
        }
    }

    suspend fun saveBand(name: String, logo: Logo, color: BandColor) = change { (it ?: Band(name, logo, color)).copy(name = name, logo = logo, color = color) }

    suspend fun buy(gear: Gear) = change { it?.buy(gear) }

    suspend fun use(gear: Gear) = change { it?.use(gear) }

    private suspend fun change(how: (Band?) -> Band?) = database.withTransaction { how(dao.band()?.toBand())?.let { dao.putBand(it.toEntity()) } }

    /**
     * The songs of a concert, which are always the same. If some are not in the phone any more, others take their place.
     *
     * @param isOther to change all of them
     */
    suspend fun setlist(gig: Gig, isOther: Boolean = false): List<Track> {
        val tracks = library.tracks.filterNotNull().first()
        val byId = tracks.associateBy { it.id }
        return database.withTransaction {
            val songs = poolOf(dao.difficulties(), tracks).songs
            val gigs = dao.gigs()
            val row = gigs.find { it.gig == gig.key }
            val before = row?.songs.ids()
            val playable = songs.mapTo(HashSet()) { it.id }
            val kept = if (isOther) emptyList() else before.filter { it in playable }
            val count = minOf(gig.venue.songs, songs.size)
            val chosen = if (kept.size >= count) kept else {
                val others = gigs.filter { it.gig != gig.key }.flatMap { it.songs.ids() }.toSet()
                // The ones to change don't come back, unless there are too few
                val left = songs.filter { it.id !in before }.takeIf { it.size >= count - kept.size } ?: songs.filter { it.id !in kept }
                val new = Setlist.choose(left, gig, others, Random.Default)
                val difficulty = songs.associate { it.id to it.difficulty }
                (kept + new).take(count).sortedBy { difficulty[it] }
            }
            if (chosen != before) dao.putGig((row ?: GigEntity(gig.key, "")).copy(songs = chosen.joinToString(",")))
            chosen.mapNotNull(byId::get)
        }
    }

    /** Pays the band. Call it only once for each concert. */
    suspend fun finish(run: GigRun): GigEnd = database.withTransaction {
        val row = dao.gigs().find { it.gig == run.gig.key } ?: GigEntity(run.gig.key, run.songs.joinToString(","))
        val stars = run.stars
        val band = dao.band()?.toBand()
        val reward = Rewards.of(run.gig, stars, row.stars, run.level, run.timesOut, band?.bonus ?: 0)
        dao.putGig(row.copy(stars = maxOf(row.stars, stars), score = maxOf(row.score, run.score)))
        if (band != null) dao.putBand(band.copy(money = band.money + reward.money, fans = band.fans + reward.fans).toEntity())
        GigEnd(stars, row.stars, reward, run.timesOut)
    }

    private fun String?.ids(): List<Long> = this?.split(',')?.mapNotNull(String::toLongOrNull).orEmpty()

    private fun BandEntity.toBand(): Band {
        fun gears(names: String) = names.split(',').mapNotNull { name -> Gear.entries.find { it.name == name } }
        return Band(
            name, Logo(logo), BandColor.entries.find { it.name == color } ?: BandColor.RED, money, fans,
            Gear.first + gears(owned), (Gear.first + gears(used)).associateBy { it.kind }
        )
    }

    private fun Band.toEntity() = BandEntity(
        name = name, logo = logo.text, color = color.name, money = money, fans = fans,
        owned = owned.joinToString(",") { it.name }, used = used.values.joinToString(",") { it.name }
    )

    private companion object {
        /** From a minute to twelve. */
        val USUAL_MS = 60_000L..720_000L

        /** To tell the easy ones from the hard ones. */
        const val FEWEST = 6

        /** Enough for all the concerts to be different. */
        const val MOST = 48
    }
}
