package com.jehutyx.apps.trvehero.ui.career

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Setlist
import com.jehutyx.apps.trvehero.core.career.SongLength
import com.jehutyx.apps.trvehero.core.game.Frets
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.PlayStyle
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.data.career.BandImages
import com.jehutyx.apps.trvehero.data.career.Career
import com.jehutyx.apps.trvehero.data.career.CareerRepository
import com.jehutyx.apps.trvehero.data.career.FoundImage
import com.jehutyx.apps.trvehero.data.career.ImageSearch
import com.jehutyx.apps.trvehero.data.career.SongPool
import com.jehutyx.apps.trvehero.data.career.SongPreparer
import com.jehutyx.apps.trvehero.data.library.LibraryRepository
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** @property band null if there is none yet */
data class CareerState(val band: Band?, val stars: Map<Gig, Int>, val pool: SongPool, val careers: List<Career>) {
    val allStars: Int = stars.values.sum()
}

@HiltViewModel
class CareerViewModel @Inject constructor(private val career: CareerRepository, private val preparer: SongPreparer, private val images: BandImages, library: LibraryRepository) : ViewModel() {
    /** Null until it is read. */
    val state: StateFlow<CareerState?> = combine(career.band, career.stars, career.pool, career.careers, ::CareerState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** While the band is made, for the career to begin sooner. */
    fun prepareSongs() = preparer.begin()

    /** The songs that the player chose for each concert. */
    val chosen: StateFlow<Map<Gig, List<Track>>> = career.chosen.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** The concerts that can be played before all the songs are ready. */
    val prepared: StateFlow<Set<Gig>> = career.prepared.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** The genre of each concert that is about one. */
    val themes: StateFlow<Map<Gig, String>> = career.themes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** How hard the songs that were listened to are, from 1 to 5. */
    val ratings: StateFlow<Map<Long, Int>> = career.ratings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** All of the phone, for the player to choose. */
    val tracks: StateFlow<List<Track>> = library.tracks.filterNotNull().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** How many songs there are for the concerts by chance, with each limit. */
    val fitting: StateFlow<Map<SongLength, Int>> = library.tracks.filterNotNull().map { tracks -> SongLength.entries.associateWith { Setlist.candidates(tracks, it).size } }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun add(band: Band) {
        viewModelScope.launch { career.add(band) }
    }

    fun saveLook(look: Band) {
        viewModelScope.launch { career.saveLook(look) }
    }

    /** @param onOpened when the other career is already the one that is played */
    fun open(band: Band, onOpened: () -> Unit) {
        viewModelScope.launch {
            career.open(band.id)
            onOpened()
        }
    }

    fun delete(band: Band) {
        viewModelScope.launch { career.delete(band.id) }
    }

    fun suggest(gig: Gig, onSongs: (List<Long>) -> Unit) {
        viewModelScope.launch { onSongs(career.suggest(gig)) }
    }

    fun setSongs(gig: Gig, songs: List<Long>) {
        viewModelScope.launch { career.setSongs(gig, songs) }
    }

    fun start() {
        viewModelScope.launch { career.start() }
    }

    /** What was found last. Null before searching. */
    var found by mutableStateOf<ImageSearch?>(null)
        private set

    /** While a picture is searched, copied or downloaded. */
    var isBusy by mutableStateOf(false)
        private set

    /** Whether the last picture could not be used. */
    var isImageBad by mutableStateOf(false)
        private set

    fun search(words: String) = work { found = images.search(words) }

    /** @param onKept gets the name of its file */
    fun keep(picture: Uri, onKept: (String) -> Unit) = work { images.keep(picture).let { name -> if (name == null) isImageBad = true else onKept(name) } }

    fun keep(picture: FoundImage, onKept: (String) -> Unit) = work { images.keep(picture).let { name -> if (name == null) isImageBad = true else onKept(name) } }

    private fun work(what: suspend () -> Unit) {
        if (isBusy) return
        isBusy = true
        isImageBad = false
        viewModelScope.launch {
            try {
                what()
            } finally {
                isBusy = false
            }
        }
    }

    fun buy(gear: Gear) {
        viewModelScope.launch { career.buy(gear) }
    }

    fun use(gear: Gear) {
        viewModelScope.launch { career.use(gear) }
    }
}

@HiltViewModel
class GigViewModel @Inject constructor(private val career: CareerRepository, private val settings: GameSettingsRepository, savedState: SavedStateHandle) : ViewModel() {
    val gig: Gig = Gig.of(savedState.get<String>(GIG).orEmpty()) ?: Gig.all.first()

    /** Null until they are chosen. */
    var songs by mutableStateOf<List<PosterSong>?>(null)
        private set
    val stars: StateFlow<Int> = career.stars.map { it[gig] ?: 0 }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Who will play there. */
    val band: StateFlow<Band?> = career.band.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val instrument: StateFlow<Instrument> = settings.options.map { it.instrument }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Instrument.GUITAR)

    val frets: StateFlow<Frets> = settings.options.map { it.frets }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Frets.AUTO)

    val style: StateFlow<PlayStyle> = settings.options.map { it.style }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayStyle.TAPS)

    /** The genre that it is about. Empty if there is none. */
    var theme by mutableStateOf("")
        private set

    /** Whether the songs are the ones that the player chose. */
    var isChosen by mutableStateOf(false)
        private set

    fun load() {
        viewModelScope.launch {
            val chosen = career.setlist(gig)
            val ratings = career.ratings.first()
            isChosen = chosen.isChosen
            theme = chosen.theme
            songs = chosen.tracks.map { PosterSong(it, ratings[it.id]) }
        }
    }

    fun choose(instrument: Instrument) {
        viewModelScope.launch { settings.setOptions(settings.options.first().copy(instrument = instrument)) }
    }

    fun choose(style: PlayStyle) {
        viewModelScope.launch { settings.setOptions(settings.options.first().copy(style = style)) }
    }

    fun choose(frets: Frets) {
        viewModelScope.launch { settings.setOptions(settings.options.first().copy(frets = frets)) }
    }

    companion object {
        const val GIG = "gig"
    }
}
