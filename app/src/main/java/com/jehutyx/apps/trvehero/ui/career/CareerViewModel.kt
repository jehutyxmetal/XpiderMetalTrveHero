package com.jehutyx.apps.trvehero.ui.career

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.Setlist
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.data.career.CareerRepository
import com.jehutyx.apps.trvehero.data.career.SongPool
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** @property band null if there is none yet */
data class CareerState(val band: Band?, val stars: Map<Gig, Int>, val pool: SongPool) {
    val allStars: Int = stars.values.sum()
}

@HiltViewModel
class CareerViewModel @Inject constructor(private val career: CareerRepository) : ViewModel() {
    /** Null until it is read. */
    val state: StateFlow<CareerState?> = combine(career.band, career.stars, career.pool, ::CareerState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun measureSongs() = career.measureSongs()

    fun saveBand(name: String, logo: Logo, color: BandColor) {
        viewModelScope.launch { career.saveBand(name, logo, color) }
    }

    fun buy(gear: Gear) {
        viewModelScope.launch { career.buy(gear) }
    }

    fun use(gear: Gear) {
        viewModelScope.launch { career.use(gear) }
    }
}

/** @property rating from 1 to 5, how hard it is next to the others of the phone */
data class GigSong(val track: Track, val rating: Int)

@HiltViewModel
class GigViewModel @Inject constructor(private val career: CareerRepository, private val settings: GameSettingsRepository, savedState: SavedStateHandle) : ViewModel() {
    val gig: Gig = Gig.of(savedState.get<String>(GIG).orEmpty()) ?: Gig.all.first()

    /** Null until they are chosen. */
    var songs by mutableStateOf<List<GigSong>?>(null)
        private set
    val stars: StateFlow<Int> = career.stars.map { it[gig] ?: 0 }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Whether there are more songs than the ones of the concert. */
    var hasOthers by mutableStateOf(false)
        private set
    val instrument: StateFlow<Instrument> = settings.options.map { it.instrument }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Instrument.GUITAR)

    fun load(isOther: Boolean = false) {
        viewModelScope.launch {
            val chosen = career.setlist(gig, isOther)
            val pool = career.pool.first().songs
            val byId = pool.associateBy { it.id }
            hasOthers = pool.size > chosen.size
            songs = chosen.map { track -> GigSong(track, byId[track.id]?.let { Setlist.rating(it, pool) } ?: 3) }
        }
    }

    fun choose(instrument: Instrument) {
        viewModelScope.launch { settings.setOptions(settings.options.first().copy(instrument = instrument)) }
    }

    companion object {
        const val GIG = "gig"
    }
}
