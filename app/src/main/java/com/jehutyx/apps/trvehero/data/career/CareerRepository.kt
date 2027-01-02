package com.jehutyx.apps.trvehero.data.career

import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.battle.Lesson
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import com.jehutyx.apps.trvehero.core.battle.Item
import com.jehutyx.apps.trvehero.core.battle.Spoils
import com.jehutyx.apps.trvehero.core.battle.Worn
import com.jehutyx.apps.trvehero.core.map.Stops
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Difficulty
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.Evolution
import com.jehutyx.apps.trvehero.core.career.Genres
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.GigRun
import com.jehutyx.apps.trvehero.core.career.Lineup
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.MeasuredSong
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Reward
import com.jehutyx.apps.trvehero.core.career.Rewards
import com.jehutyx.apps.trvehero.core.career.Setlist
import com.jehutyx.apps.trvehero.core.career.SongLength
import com.jehutyx.apps.trvehero.core.career.Tool
import com.jehutyx.apps.trvehero.core.game.Row
import com.jehutyx.apps.trvehero.core.game.SavedGame
import com.jehutyx.apps.trvehero.core.game.SongHits
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.data.db.BandEntity
import com.jehutyx.apps.trvehero.data.db.CareerDao
import com.jehutyx.apps.trvehero.data.db.GameDatabase
import com.jehutyx.apps.trvehero.data.db.GigEntity
import com.jehutyx.apps.trvehero.data.db.SongDifficultyEntity
import com.jehutyx.apps.trvehero.data.db.StoryDao
import com.jehutyx.apps.trvehero.data.db.StoryEntity
import com.jehutyx.apps.trvehero.data.game.SongHitsRepository
import com.jehutyx.apps.trvehero.data.library.LibraryRepository
import com.jehutyx.apps.trvehero.data.story.StoryRepository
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
import com.jehutyx.apps.trvehero.core.battle.Deal
import com.jehutyx.apps.trvehero.core.battle.Good

/** @property wanted how many songs have to be measured before there are concerts */
data class SongPool(val songs: List<MeasuredSong>, val wanted: Int) {
    val isEnough: Boolean get() = songs.size >= wanted

    /** Whether any concert can have its songs by chance. */
    val canPlay: Boolean get() = isEnough && songs.isNotEmpty()
}

/**
 * @property isChosen whether the player chose them, and not the chance
 * @property theme the genre that they are about. Empty if there is none
 */
data class GigSongs(val tracks: List<Track>, val isChosen: Boolean, val theme: String = "")

/** What a concert gave, once it is over. */
data class GigEnd(
    val stars: Int, val before: Int, val reward: Reward, val timesOut: Int,
    /** The instruments that became something better, and those that can be played from now on. */
    val evolved: List<Pair<Tool, Evolution>> = emptyList(), val opened: List<Tool> = emptyList(),
    /** Only for one of the street, which is not paid. */
    val lesson: Lesson? = null, val item: Item? = null
)

/** One of the careers of the player. The first one of all is the one that is played. */
data class Career(val band: Band, val stars: Int)

/** The bands of the player with their careers, and the songs that they can play. All that is not told apart is of the last band that was opened. */
@Singleton
class CareerRepository @Inject constructor(
    private val database: GameDatabase, private val dao: CareerDao, private val library: LibraryRepository, private val songHits: SongHitsRepository,
    private val images: BandImages, private val stories: StoryDao, private val told: StoryRepository
) {
    /** Null until there is one. */
    val band: Flow<Band?> = dao.observeBand().map { it?.toBand() }.distinctUntilChanged()

    val careers: Flow<List<Career>> = combine(dao.observeBands(), dao.observeStars()) { bands, stars ->
        val byBand = stars.associate { it.bandId to it.stars }
        bands.map { Career(it.toBand(), byBand[it.id] ?: 0) }
    }.distinctUntilChanged()

    /** The songs that the player chose for each concert. */
    val chosen: Flow<Map<Gig, List<Track>>> = combine(dao.observeGigs(), library.all.filterNotNull()) { gigs, tracks ->
        val byId = tracks.associateBy { it.id }
        gigs.filter { it.isChosen }.mapNotNull { row -> Gig.of(row.gig)?.let { it to row.songs.ids().mapNotNull(byId::get) } }.filter { it.second.isNotEmpty() }.toMap()
    }.distinctUntilChanged()

    /** The concerts that already have their songs, which can be played although the others are not ready. */
    val prepared: Flow<Set<Gig>> = combine(dao.observeGigs(), library.tracks.filterNotNull(), library.all.filterNotNull()) { gigs, tracks, all ->
        val here = tracks.mapTo(HashSet()) { it.id }
        val anywhere = all.mapTo(HashSet()) { it.id }
        gigs.filter { row -> row.songs.ids().any((if (row.isChosen) anywhere else here)::contains) }.mapNotNullTo(HashSet()) { Gig.of(it.gig) }
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    /** The best stars of each concert that was finished. */
    val stars: Flow<Map<Gig, Int>> = dao.observeGigs().map { gigs -> gigs.mapNotNull { row -> Gig.of(row.gig)?.let { it to row.stars } }.filter { it.second > 0 }.toMap() }
        .distinctUntilChanged()

    val pool: Flow<SongPool> = combine(dao.observeDifficulties(), library.tracks.filterNotNull(), band.map { it.length }.distinctUntilChanged(), ::poolOf).flowOn(Dispatchers.Default).distinctUntilChanged()

    /** How hard each song is, from 1 to 5. Only those that were listened to. */
    val ratings: Flow<Map<Long, Int>> = combine(dao.observeDifficulties(), library.all.filterNotNull()) { rows, tracks ->
        val byId = rows.associateBy { it.trackId }
        tracks.mapNotNull { track ->
            byId[track.id]?.takeIf { it.isKnown(track) }?.difficulty?.let { track.id to Difficulty.stars(Difficulty.of(it, Genres.of(track.genre))) }
        }.toMap()
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    /** What each concert is about. Those that are about nothing are not here. */
    val themes: Flow<Map<Gig, String>> = combine(dao.observeGigs(), library.all.filterNotNull()) { gigs, tracks ->
        val byId = tracks.associateBy { it.id }
        gigs.mapNotNull { row -> Gig.of(row.gig)?.let { it to row.shownTheme(byId) } }.filter { it.second.isNotEmpty() }.toMap()
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    private val Band?.length: SongLength get() = this?.songLength ?: SongLength.ANY

    /** Only the songs that are still in the phone, and can be as long as the band wants. */
    private fun poolOf(rows: List<SongDifficultyEntity>, tracks: List<Track>, length: SongLength): SongPool {
        val byId = rows.associateBy { it.trackId }
        val playable = Setlist.candidates(tracks, length)
        val known = playable.mapNotNull { track -> byId[track.id]?.takeIf { it.isKnown(track) }?.let { track to it.difficulty } }
        val unreadable = known.count { (_, difficulty) -> difficulty == null }
        val songs = known.mapNotNull { (track, heard) -> heard?.let { Genres.of(track.genre).let { genres -> MeasuredSong(track.id, Difficulty.of(it, genres), genres) } } }
        // After an update all of them are measured again, which is fast: with only some, the concerts would choose badly
        val old = playable.count { track -> byId[track.id]?.let { it.isOf(track) && it.version != Difficulty.VERSION } == true }
        return SongPool(songs, wanted = if (old > 0) songs.size + old else (playable.size - unreadable).coerceIn(0, Setlist.FEWEST))
    }

    private fun SongDifficultyEntity.isOf(track: Track) = abs(durationMs - track.durationMs) < 1_000L

    private fun SongDifficultyEntity.isKnown(track: Track) = version == Difficulty.VERSION && isOf(track)

    /** The one that it was made for, unless its songs ended up being of others. */
    private fun GigEntity.shownTheme(tracks: Map<Long, Track>): String {
        val genres = songs.ids().mapNotNull(tracks::get).map { Genres.of(it.genre) }
        return if (theme.isNotEmpty() && genres.count { theme in it } * 2 >= genres.size) theme else Setlist.themeOf(genres)
    }

    /**
     * Listens to some of the songs, until there are enough for all the concerts of the career. The first concerts are ready first.
     * It takes long: cancel it when something else needs the phone.
     *
     * @param onProgress of each song, from 0 to 1, in another thread
     */
    suspend fun measureSongs(onProgress: (Float) -> Unit) {
        val tracks = library.tracks.filterNotNull().first()
        val byId = tracks.associateBy { it.id }
        val known = dao.difficulties().associateBy { it.trackId }
        // The concerts have their names from the beginning
        val length = dao.band()?.toBand().length
        val rows = database.withTransaction { dao.band()?.let { rowsWithThemes(it, tracks) } }.orEmpty().associateBy { it.gig }
        // Their hits are kept, so it takes a moment
        val all = Setlist.candidates(tracks, length)
        val old = (all + tracks).distinct().filter { track -> known[track.id]?.let { it.isOf(track) && it.version != Difficulty.VERSION } == true }
        for (track in old) measure(track, onProgress)
        val left = all.filter { track -> known[track.id]?.isOf(track) != true }
        val inConcerts = rows.values.flatMapTo(HashSet()) { it.songs.ids() }
        val concerts = if (rows.isEmpty()) emptyList() else Gig.all.filter { rows[it.key]?.songs.isNullOrEmpty() }.map { it to rows[it.key]?.theme.orEmpty() }
        val order = Setlist.listeningOrder(
            left = left.associate { it.id to Genres.of(it.genre) },
            ready = poolOf(dao.difficulties(), tracks, length).songs.filter { it.id !in inConcerts }.map { it.genres },
            concerts, most = MOST - (all.size - left.size), Random.Default
        )
        for (id in order) measure(byId.getValue(id), onProgress)
    }

    private suspend fun measure(track: Track, onProgress: (Float) -> Unit) {
        keepDifficulty(track, songHits.hitsOf(track, onProgress))
        onProgress(0f)
    }

    /** @param hits null for a song that can't be read */
    suspend fun keepDifficulty(track: Track, hits: SongHits?) =
        dao.putDifficulty(SongDifficultyEntity(track.id, track.durationMs, withContext(Dispatchers.Default) { hits?.let(Difficulty::heard) }, Difficulty.VERSION))

    /** Begins another career, which is the one that is played from now on. Only now it can have a story. */
    suspend fun add(band: Band, hasStory: Boolean) = withContext(NonCancellable) {
        database.withTransaction {
            val id = (dao.bands().maxOfOrNull { it.id } ?: 0) + 1
            dao.deleteGigs(id)
            stories.delete(id)
            if (hasStory) stories.put(StoryEntity(id))
            dao.putBand(band.copy(id = id).toEntity(openedAtMs = System.currentTimeMillis()))
        }
        cleanImages()
    }

    /** Only how it looks: what it has won, and its songs, stay. */
    suspend fun saveLook(look: Band) = withContext(NonCancellable) {
        change { it.copy(name = look.name, logo = look.logo, color = look.color, image = look.image, imageCredit = look.imageCredit, lineup = look.lineup.copy(won = it.lineup.won), isClassic = look.isClassic) }
        cleanImages()
    }

    suspend fun open(id: Int) = dao.openBand(id, System.currentTimeMillis())

    /** With all its concerts. It can't be undone. */
    suspend fun delete(id: Int) = withContext(NonCancellable) {
        told.keepBeaten()
        database.withTransaction {
            dao.deleteGigs(id)
            stories.delete(id)
            dao.deleteBand(id)
        }
        cleanImages()
    }

    /** All the careers, and the songs that they and the records name. @param settings the ones of the game */
    suspend fun saved(settings: Row): SavedGame {
        val tracks = library.all.filterNotNull().first()
        val game = database.withTransaction { SavedGame(settings, savedCareers(), rowsOf("game_records"), emptyList()) }
        val named = game.named
        return game.copy(songs = tracks.filter { it.id in named }.map(SavedGame::songOf))
    }

    private fun savedCareers() = SavedGame.careersOf(rowsOf("band"), rowsOf("gigs"), rowsOf("stories"))

    /**
     * Adds the careers of [game], which already has the songs of this phone. None of the ones that are here is changed.
     * Returns how many there were not.
     */
    suspend fun restore(game: SavedGame): Int = withContext(NonCancellable) {
        val pictures = images.files().mapTo(HashSet()) { it.name }
        database.withTransaction {
            val here = savedCareers()
            var id = dao.bands().maxOfOrNull { it.id } ?: 0
            val new = game.careers.filter { saved -> here.none(saved::isSameAs) }
            for (career in new) with(career.withId(++id)) {
                put("band", if (band["image"].orEmpty() in pictures) band else band + mapOf("image" to "", "imageCredit" to ""))
                for (gig in gigs) put("gigs", gig)
                story?.let { put("stories", it) }
            }
            new.size
        }
    }

    /** With all its columns, also those that a later version adds. */
    private fun rowsOf(table: String): List<Row> = database.openHelper.writableDatabase.query("SELECT * FROM $table").use { cursor ->
        buildList { while (cursor.moveToNext()) this += cursor.columnNames.withIndex().filter { !cursor.isNull(it.index) }.associate { it.value to cursor.getString(it.index).orEmpty() } }
    }

    /** What the table doesn't have is left out. */
    private fun put(table: String, row: Row) {
        val columns = database.openHelper.writableDatabase.query("SELECT * FROM $table LIMIT 0").use { it.columnNames.toSet() }
        val values = ContentValues().apply { for ((name, value) in row) if (name in columns) put(name, value) }
        database.openHelper.writableDatabase.insert(table, SQLiteDatabase.CONFLICT_REPLACE, values)
    }

    private suspend fun cleanImages() = images.keepOnly(dao.bands().mapTo(HashSet()) { it.image })

    /** The songs can't be changed any more. */
    suspend fun start() = change { it.copy(hasStarted = true) }

    suspend fun buy(gear: Gear) = change { it.buy(gear) }

    suspend fun buyBeer() = change { it.buyBeer() }

    suspend fun buy(good: Good) = change { it.buy(good) }

    /** Somebody of the street leaves the band alone. */
    suspend fun give(deal: Deal) = withContext(NonCancellable) { change { it.give(deal) } }

    suspend fun raise(post: Post) = change { it.raise(post) }

    /** Call it only once for each battle. */
    suspend fun finishBattle(spoils: Spoils) = withContext(NonCancellable) { change { it.after(spoils) } }

    /**
     * After each whole song, in a concert or not. Null if this career has no fights to learn for.
     *
     * @param isGig whether those who fell are missing in it, and learn nothing
     */
    suspend fun learn(accuracy: Float, level: GameLevel, isGig: Boolean): Lesson? = withContext(NonCancellable) {
        val story = told.current.first()
        database.withTransaction {
            val band = dao.band()?.toBand()?.takeIf { it.id == story?.bandId } ?: return@withTransaction null
            val spoils = Spoils(Post.entries.filter { !isGig || it !in band.fallen }.associateWith { Lesson.of(accuracy, level) })
            if (spoils.experience.values.all { it == 0 }) return@withTransaction Lesson(0)
            change { it.after(spoils) }
            Lesson(Lesson.of(accuracy, level), band.levelsUp(spoils))
        }
    }

    /** Somebody in the map did something for it. */
    suspend fun saveHelp(slots: Collection<Int>, gift: Spoils? = null) = withContext(NonCancellable) { change { it.helpedBy(slots, gift) } }

    /** Where its leader stopped in the map. */
    suspend fun saveSpot(spot: String) = withContext(NonCancellable) { change { it.copy(spot = spot) } }

    /** How it goes out of a fight that it left, or rested when it is empty. */
    suspend fun saveWorn(worn: Map<Post, Worn>) = withContext(NonCancellable) { change { it.copy(worn = worn) } }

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
        // What the player chose is played although its folder is not in the game any more
        val anywhere = library.all.filterNotNull().first().associateBy { it.id }
        return database.withTransaction {
            val band = dao.band() ?: return@withTransaction GigSongs(emptyList(), isChosen = false)
            val difficulties = dao.difficulties()
            val rows = rowsWithThemes(band, tracks)
            val row = rows.find { it.gig == gig.key } ?: GigEntity(band.id, gig.key, "")
            val before = row.songs.ids()
            val chosen = if (row.isChosen) before.mapNotNull(anywhere::get) else emptyList()
            if (chosen.isNotEmpty()) return@withTransaction GigSongs(chosen, isChosen = true, row.shownTheme(anywhere))
            // One that nobody has listened to with the last rules is still good
            val unreadable = difficulties.filter { it.difficulty == null }.mapTo(HashSet()) { it.trackId }
            val kept = before.filter { it in byId && it !in unreadable }
            // A concert that already had its songs stays as long as it was
            val wanted = if (before.isEmpty() || row.isChosen) gig.songs else before.size
            val songs = poolOf(difficulties, tracks, band.toBand().length).songs
            val new = if (kept.size >= wanted) emptyList() else songs.filter { it.id !in kept }.choose(gig, row.theme, rows, wanted - kept.size)
            val difficulty = songs.associate { it.id to it.difficulty }
            val all = if (new.isEmpty()) kept else (kept + new).sortedBy { difficulty[it] ?: 0f }
            val now = row.copy(songs = all.joinToString(","), isChosen = false)
            if (all != before) dao.putGig(now)
            GigSongs(all.mapNotNull(byId::get), isChosen = false, now.shownTheme(byId))
        }
    }

    private fun List<MeasuredSong>.choose(gig: Gig, theme: String, rows: List<GigEntity>, count: Int): List<Long> {
        val others = rows.filter { it.gig != gig.key }
        val played = others.mapNotNull { row -> Gig.of(row.gig)?.let { it to row.songs.ids() } }.filter { it.second.isNotEmpty() }.toMap()
        val reserved = others.filter { it.songs.isEmpty() && it.theme.isNotEmpty() }.mapTo(HashSet()) { it.theme }
        return Setlist.choose(this, gig, theme, played, Random.Default, count, reserved)
    }

    /** The concerts of a band. Those that have no songs yet get what they are about, all at once, for them to be different. */
    private suspend fun rowsWithThemes(band: BandEntity, tracks: List<Track>): List<GigEntity> {
        val bandId = band.id
        val rows = dao.gigs(bandId)
        val byKey = rows.associateBy { it.gig }
        val free = Gig.all.filter { gig -> byKey[gig.key].let { it == null || (it.songs.isEmpty() && it.theme.isEmpty()) } }
        if (free.isEmpty()) return rows
        val byId = tracks.associateBy { it.id }
        val taken = rows.mapNotNull { row -> Gig.of(row.gig)?.takeIf { it.isMain && it !in free }?.let { it to row.shownTheme(byId) } }.toMap()
        val themes = Setlist.themes(Setlist.candidates(tracks, band.toBand().length).map { Genres.of(it.genre) }, free, taken, Random.Default)
        for ((gig, theme) in themes) if (theme.isNotEmpty()) dao.putGig((byKey[gig.key] ?: GigEntity(bandId, gig.key, "")).copy(theme = theme))
        return dao.gigs(bandId)
    }

    /** Some by chance, for the player to begin with. Empty if no song was listened to yet. */
    suspend fun suggest(gig: Gig): List<Long> {
        val tracks = library.tracks.filterNotNull().first()
        return database.withTransaction {
            val band = dao.band() ?: return@withTransaction emptyList()
            val rows = rowsWithThemes(band, tracks)
            poolOf(dao.difficulties(), tracks, band.toBand().length).songs.choose(gig, rows.find { it.gig == gig.key }?.theme.orEmpty(), rows, gig.songs)
        }
    }

    /** The ones that the player wants, as many as they are and in their order. Without any, they are by chance. Only until the career begins. */
    suspend fun setSongs(gig: Gig, songs: List<Long>) = database.withTransaction {
        val band = dao.band()?.takeIf { !it.hasStarted } ?: return@withTransaction
        if (songs.isEmpty()) dao.deleteGig(band.id, gig.key) else dao.putGig(GigEntity(band.id, gig.key, songs.joinToString(","), isChosen = true))
    }

    /** Pays the band. Call it only once for each concert. */
    suspend fun finish(run: GigRun): GigEnd = if (run.gig.isMain) finishMain(run) else finishStreet(run)

    /** It has no stars to keep, and the next one will have another song. */
    private suspend fun finishStreet(run: GigRun): GigEnd = database.withTransaction {
        val end = GigEnd(run.stars, before = 0, Reward(0, 0), run.timesOut)
        val row = dao.band() ?: return@withTransaction end
        val band = row.toBand()
        val spoils = Spoils.ofStreetGig(run.gig.venue, run.stars, Post.entries - band.fallen, Random.Default)
        dao.deleteGig(row.id, run.gig.key)
        dao.putBand(band.rested(run.gig, Random.Default).let { if (spoils == null) it else it.after(spoils) }.toEntity(row.openedAtMs))
        if (spoils == null) end else end.copy(lesson = Lesson(spoils.experience.values.maxOrNull() ?: 0, band.levelsUp(spoils)), item = spoils.item)
    }

    private suspend fun finishMain(run: GigRun): GigEnd = database.withTransaction {
        val bandRow = dao.band()
        val band = bandRow?.toBand()
        val row = bandRow?.let { dao.gigs(it.id).find { gig -> gig.gig == run.gig.key } } ?: GigEntity(bandRow?.id ?: 0, run.gig.key, run.songs.joinToString(","))
        val stars = run.stars
        val reward = Rewards.of(run.gig, stars, row.stars, run.level, run.timesOut, band?.bonus ?: 0, run.songs.size)
        val starsBefore = bandRow?.let { dao.gigs(it.id).sumOf { gig -> gig.stars } } ?: 0
        val starsNow = starsBefore + (stars - row.stars).coerceAtLeast(0)
        if (bandRow != null) dao.putGig(row.copy(stars = maxOf(row.stars, stars), score = maxOf(row.score, run.score)))
        if (band == null) return@withTransaction GigEnd(stars, row.stars, reward, run.timesOut)
        val lineup = band.lineup.after(stars)
        dao.putBand(band.rested(run.gig, Random.Default).copy(money = band.money + reward.money, fans = band.fans + reward.fans, lineup = lineup).toEntity(bandRow.openedAtMs))
        GigEnd(
            stars, row.stars, reward, run.timesOut,
            evolved = Tool.entries.filter { lineup.best(it) > band.lineup.best(it) }.map { it to lineup.best(it) },
            opened = Tool.entries.filter { it.isOpen(starsNow) && !it.isOpen(starsBefore) }
        )
    }

    private fun String?.ids(): List<Long> = this?.split(',')?.mapNotNull(String::toLongOrNull).orEmpty()

    private fun BandEntity.toBand(): Band {
        fun gears(names: String) = names.split(',').mapNotNull { name -> Gear.entries.find { it.name == name } }
        return Band(
            name, Logo(logo), BandColor.entries.find { it.name == color } ?: BandColor.RED, money, fans,
            Gear.first + gears(owned), (Gear.first + gears(used)).associateBy { it.kind }, image, imageCredit, picksSongs, hasStarted, 
            // The bands of before had no names: always the same ones, until they are kept
            Lineup.of(members, won).named(Random(id)), isClassic, SongLength.of(maxMinutes),
            beers, fallen.split(',').mapNotNullTo(HashSet()) { name -> Post.entries.find { it.name == name } }, experience.split(',').mapNotNull { one -> Post.entries.find { it.name == one.substringBefore(':') }?.let { post -> one.substringAfter(':').toIntOrNull()?.let { post to it } } }.toMap(), Item.of(items), spot, Worn.of(worn), Stops.of(stops), helped.split(',').mapNotNullTo(HashSet(), String::toIntOrNull), Good.of(goods), id
        )
    }

    private fun Band.toEntity(openedAtMs: Long) = BandEntity(
        id = id, name = name, logo = logo.text, color = color.name, money = money, fans = fans,
        owned = owned.joinToString(",") { it.name }, used = used.values.joinToString(",") { it.name },
        image = image, imageCredit = imageCredit, picksSongs = picksSongs, hasStarted = hasStarted,
        members = lineup.membersText, won = lineup.wonText, isClassic = isClassic, maxMinutes = songLength.minutes, openedAtMs = openedAtMs,
        beers = beers, fallen = fallen.joinToString(",") { it.name }, experience = experience.entries.joinToString(",") { "${it.key}:${it.value}" },
        items = Item.textOf(items), spot = spot, worn = Worn.textOf(worn), stops = Stops.textOf(stops), helped = helped.joinToString(","), goods = Good.textOf(goods)
    )

    private companion object {
        /** Enough for all the concerts to be different. */
        const val MOST = 90
    }
}
