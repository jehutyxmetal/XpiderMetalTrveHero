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
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Setlist
import com.jehutyx.apps.trvehero.core.career.SongLength
import com.jehutyx.apps.trvehero.core.story.Chapter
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
import com.jehutyx.apps.trvehero.data.story.BandStory
import com.jehutyx.apps.trvehero.data.story.StoryRepository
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
import com.jehutyx.apps.trvehero.core.battle.Known
import com.jehutyx.apps.trvehero.core.career.Tour
import com.jehutyx.apps.trvehero.ui.game.sightOf

/** @property band null if there is none yet */
data class CareerState(val band: Band?, val stars: Map<Gig, Int>, val pool: SongPool, val careers: List<Career>, private val story: BandStory? = null) {
    val allStars: Int = stars.values.sum()

    /** How many places are open. */
    val open: Int get() = Tour.open(stars, hasStory)

    /** How its place is seen now. */
    fun sightOf(gig: Gig): Int = band?.sightOf(gig) ?: 0

    /** Whether it has battles, and not only concerts. */
    val hasStory: Boolean get() = story != null && story.bandId == band?.id

    /** What the band has learned. Null if it has no battles. */
    val known: Known? by lazy { if (band == null || story == null || !hasStory) null else Known.of(story.progress.beaten(story.script), stars, band.lineup) }

    /** What has to be told before going on with the concerts. Null if there is nothing, or if this career has no story. */
    val chapter: Chapter? = story?.takeIf { it.bandId == band?.id }?.due(stars)

    /** Whether something has to be told before playing a concert. */
    fun isToldBefore(gig: Gig): Boolean = hasStory && story?.before(gig) != null

    /** Whether some of it was already told. */
    val isStoryBegun: Boolean get() = story?.progress?.let { it.place != null || it.done.isNotEmpty() } == true
}

@HiltViewModel
class CareerViewModel @Inject constructor(private val career: CareerRepository, private val preparer: SongPreparer, private val images: BandImages, library: LibraryRepository, stories: StoryRepository) : ViewModel() {
    /** Null until it is read. */
    val state: StateFlow<CareerState?> = combine(career.band, career.stars, career.pool, career.careers, stories.current, ::CareerState)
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

    private var isAdding = false

    /** @param onAdded when it is already the one that is played */
    fun add(band: Band, hasStory: Boolean, onAdded: () -> Unit) {
        // Another touch would make another one
        if (isAdding) return
        isAdding = true
        viewModelScope.launch {
            try {
                career.add(band, hasStory)
                onAdded()
            } finally {
                isAdding = false
            }
        }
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

    fun start(onStarted: () -> Unit) {
        viewModelScope.launch {
            career.start()
            onStarted()
        }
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

    fun buyBeer() {
        viewModelScope.launch { career.buyBeer() }
    }

    fun raise(post: Post) {
        viewModelScope.launch { career.raise(post) }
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

    fun raise(post: Post) {
        viewModelScope.launch { career.raise(post) }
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
