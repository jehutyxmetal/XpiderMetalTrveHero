package com.jehutyx.apps.trvehero.data.career

import com.jehutyx.apps.trvehero.data.library.LibraryRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the player is told about the songs of the concerts. */
sealed interface Preparation {
    /** There is nothing to say. */
    data object None : Preparation

    data class Working(val done: Int, val wanted: Int) : Preparation

    /** They have just been ready, and the player doesn't know it yet. */
    data object Ready : Preparation

    companion object {
        /** What comes after [before]. Only who waited for the songs is told that they are ready. */
        fun next(before: Preparation, hasBand: Boolean, pool: SongPool): Preparation = when {
            !hasBand || pool.wanted == 0 -> None
            !pool.canPlay -> Working(pool.songs.size, pool.wanted)
            before is Working -> Ready
            else -> before
        }
    }
}

/** Listens to the songs for the concerts while the player does something else in the game, once there is a band. */
@Singleton
class SongPreparer @Inject constructor(private val career: CareerRepository, library: LibraryRepository) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val isAsked = MutableStateFlow(false)

    /** Who needs the whole phone now. */
    private val busy = MutableStateFlow(emptySet<Any>())
    private val told = MutableStateFlow<Preparation>(Preparation.None)
    private val songProgress = MutableStateFlow(0f)

    val state: StateFlow<Preparation> = told

    /** How much of the song that is listened to now, from 0 to 1. */
    val progress: StateFlow<Float> = songProgress

    /** Whether it waits for a song that is played, or for something else like it. */
    val isWaiting: Flow<Boolean> = busy.map { it.isNotEmpty() }.distinctUntilChanged()

    init {
        val bandId = career.band.map { it?.id }.distinctUntilChanged()
        val hasBand = bandId.map { it != null }.distinctUntilChanged()
        // Again if there are other songs in the phone
        val songs = library.tracks.filterNotNull().map { tracks -> tracks.map { it.id } }.distinctUntilChanged()
        val canWork = combine(hasBand, isAsked, isWaiting) { has, asked, waits -> (has || asked) && !waits }.distinctUntilChanged()
        scope.launch {
            // Each career has its own concerts, which are the ones to prepare
            combine(canWork, songs, bandId, ::Triple).collectLatest { (can, _, _) ->
                songProgress.value = 0f
                if (can) career.measureSongs { songProgress.value = it }
            }
        }
        scope.launch { combine(hasBand, career.pool, ::Pair).collect { (has, pool) -> told.update { Preparation.next(it, has, pool) } } }
    }

    /** Begins although there is no band yet, because one is being made. */
    fun begin() {
        isAsked.value = true
    }

    /** It never works while a song is played: it would take the phone from it. */
    fun hold(owner: Any, isBusy: Boolean) = busy.update { if (isBusy) it + owner else it - owner }

    /** The player already knows that the songs are ready. */
    fun onSeen() = told.update { if (it == Preparation.Ready) Preparation.None else it }
}
