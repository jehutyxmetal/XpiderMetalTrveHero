package com.jehutyx.apps.trvehero.ui.career

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.GearKind
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.Rewards
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.data.career.SongPool
import com.jehutyx.apps.trvehero.ui.components.Badge
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Hero
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.Level
import com.jehutyx.apps.trvehero.ui.components.LineField
import com.jehutyx.apps.trvehero.ui.components.Page
import com.jehutyx.apps.trvehero.ui.components.SegmentBar
import com.jehutyx.apps.trvehero.ui.components.Segments
import com.jehutyx.apps.trvehero.ui.components.SelectableChip
import com.jehutyx.apps.trvehero.ui.components.SmallButton
import com.jehutyx.apps.trvehero.ui.components.SongLabel
import com.jehutyx.apps.trvehero.ui.components.Stars
import com.jehutyx.apps.trvehero.ui.components.Tag
import com.jehutyx.apps.trvehero.ui.components.beadFrame
import com.jehutyx.apps.trvehero.ui.components.lit
import com.jehutyx.apps.trvehero.ui.components.neonPanel
import com.jehutyx.apps.trvehero.ui.components.neonRow
import com.jehutyx.apps.trvehero.ui.game.label
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlinx.coroutines.flow.first

/** The band and its concerts. Without a band, the first thing is to make one. */
@Composable
fun CareerScreen(viewModel: CareerViewModel, onOpenGig: (Gig) -> Unit, onOpenShop: () -> Unit, onOpenBand: () -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Never while a song is played: it would take the phone from it
    val owner = LocalLifecycleOwner.current
    val songs = state?.pool?.wanted
    LaunchedEffect(owner, songs) { if (songs != null) owner.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.measureSongs() } }
    val now = state ?: return
    val band = now.band ?: return BandScreen(viewModel, onBack = onBack, onSaved = {})
    Page(stringResource(R.string.career), onBack) {
        item { BandCard(band, now.allStars, onOpenShop, onOpenBand) }
        if (!now.pool.isEnough || now.pool.songs.isEmpty()) item { Measuring(now.pool) }
        Venue.entries.forEach { venue ->
            item(key = venue.name) {
                VenueRows(venue, now.stars, isOpen = now.allStars >= venue.stars, canPlay = now.pool.isEnough && now.pool.songs.isNotEmpty(), missing = venue.stars - now.allStars, onOpenGig)
            }
        }
    }
}

@Composable
private fun Measuring(pool: SongPool) = Column(Modifier.padding(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (pool.wanted == 0) return@Column Text(stringResource(R.string.career_no_songs))
    val said = stringResource(R.string.career_measuring, pool.songs.size, pool.wanted)
    SegmentBar({ pool.songs.size / pool.wanted.toFloat() })
    Hint(said)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BandCard(band: Band, stars: Int, onOpenShop: () -> Unit, onOpenBand: () -> Unit) = Column(Modifier.fillMaxWidth().padding(bottom = 40.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
    LogoView(band.logo, band.color, Modifier.size(172.dp).beadFrame().background(Neon.Panel, RoundedCornerShape(16.dp)).padding(24.dp))
    Text(band.name.uppercase(), style = MaterialTheme.typography.headlineLarge.lit(), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Tag(stringResource(R.string.career_stars, stars), Neon.Solar)
        Tag(stringResource(R.string.career_fans, band.fans.withThousands()), Neon.Turquoise)
        Tag(stringResource(R.string.career_money, band.money.withThousands()), Neon.Green)
    }
    Choice(stringResource(R.string.shop), Modifier.padding(top = 8.dp), color = Neon.Solar, onClick = onOpenShop)
    Choice(stringResource(R.string.band_edit), onClick = onOpenBand)
}

@Composable
private fun VenueRows(venue: Venue, stars: Map<Gig, Int>, isOpen: Boolean, canPlay: Boolean, missing: Int, onOpenGig: (Gig) -> Unit) = Column(Modifier.padding(bottom = if (isOpen) 32.dp else 16.dp)) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    FlowRowOfTwo(
        {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(venue.ordinal, 40.dp, Modifier.padding(end = 12.dp), isQuiet = !isOpen)
                Text(stringResource(venue.label).uppercase(), Modifier.semantics { heading() }, if (!isOpen) quiet else Neon.Solar, style = MaterialTheme.typography.headlineMedium)
            }
        },
        { Label(if (isOpen) "${(0 until Gig.IN_EACH).sumOf { stars[Gig(venue, it)] ?: 0 }}/${Gig.IN_EACH * 5}" else stringResource(R.string.career_locked, missing)) }
    )
    if (!isOpen) return@Column
    for (number in 0 until Gig.IN_EACH) {
        val gig = Gig(venue, number)
        Row(
            (Modifier.alpha(if (canPlay) 1f else 0.5f).padding(vertical = 4.dp).neonRow(canPlay) { onOpenGig(gig) }.padding(horizontal = 14.dp)).heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.gig_number, number + 1), Modifier.weight(1f))
            val won = stars[gig] ?: 0
            Stars(won, stringResource(R.string.stars_said, won))
        }
    }
}

/** At both ends of a line, or one under the other if they don't fit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowOfTwo(first: @Composable () -> Unit, second: @Composable () -> Unit) =
    FlowRow(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.SpaceBetween, Arrangement.spacedBy(4.dp)) {
        first()
        Box(Modifier.align(Alignment.CenterVertically)) { second() }
    }

/** To make the band, and to change it later. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BandScreen(viewModel: CareerViewModel, onBack: () -> Unit, onSaved: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val now = state ?: return
    val band = now.band
    var name by rememberSaveable { mutableStateOf(band?.name.orEmpty()) }
    var dots by rememberSaveable { mutableStateOf((band?.logo ?: Logo.samples.first()).text) }
    var color by rememberSaveable { mutableStateOf(band?.color ?: BandColor.RED) }
    var sample by rememberSaveable { mutableIntStateOf(0) }
    Page(stringResource(if (band == null) R.string.band_new else R.string.band_edit), onBack) {
        item { LineField(name, { name = it.take(Band.LONGEST_NAME) }, stringResource(R.string.band_name)) }
        item {
            Column(Modifier.padding(top = 32.dp), Arrangement.spacedBy(12.dp)) {
                Box(Modifier.widthIn(max = 312.dp).fillMaxWidth().aspectRatio(1f).beadFrame().background(Neon.Panel, RoundedCornerShape(16.dp)).padding(20.dp)) {
                    LogoEditor(Logo(dots), color, Modifier.fillMaxSize()) { dots = it.text }
                }
                Hint(stringResource(R.string.band_logo_how))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallButton(stringResource(R.string.band_logo_other).uppercase()) {
                        sample = (sample + 1) % Logo.samples.size
                        dots = Logo.samples[sample].text
                    }
                    SmallButton(stringResource(R.string.band_logo_clear).uppercase(), color = Neon.Crimson) { dots = Logo("").text }
                }
            }
        }
        item {
            Label(R.string.band_color, Modifier.padding(top = 32.dp, bottom = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { BandColor.entries.forEach { SelectableChip(it == color, stringResource(it.label)) { color = it } } }
        }
        item {
            val usual = stringResource(R.string.band_usual_name)
            Choice(stringResource(R.string.band_save), Modifier.padding(top = 32.dp), isMain = true) {
                viewModel.saveBand(name.trim().ifEmpty { usual }, Logo(dots), color)
                onSaved()
            }
        }
    }
}

@Composable
private fun LogoEditor(logo: Logo, color: BandColor, modifier: Modifier, onChange: (Logo) -> Unit) {
    val current by rememberUpdatedState(logo)
    val said = stringResource(R.string.band_logo)
    LogoView(logo, color, modifier.semantics { contentDescription = said }.pointerInput(Unit) {
        awaitEachGesture {
            val place = awaitFirstDown().position
            val up = awaitPointerEvent()
            // A finger that moves is scrolling the page
            if (up.changes.all { !it.pressed || (it.position - place).getDistance() < viewConfiguration.touchSlop }) {
                onChange(current.toggle((place.x / size.width * Logo.SIDE).toInt().coerceIn(0, Logo.SIDE - 1), (place.y / size.height * Logo.SIDE).toInt().coerceIn(0, Logo.SIDE - 1)))
            }
        }
    })
}

@Composable
fun ShopScreen(viewModel: CareerViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val band = state?.band ?: return
    Page(stringResource(R.string.shop), onBack) {
        item {
            Hero("${band.money.withThousands()} $", Modifier.padding(top = 16.dp, bottom = 12.dp))
            Hint(stringResource(R.string.shop_why))
        }
        GearKind.entries.forEach { kind ->
            item(key = kind.name) {
                Row(Modifier.padding(top = 40.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Badge(kind.ordinal, 32.dp, Modifier.padding(end = 12.dp))
                    Text(stringResource(kind.label).uppercase(), Modifier.semantics { heading() }, Neon.Solar, style = MaterialTheme.typography.headlineSmall)
                }
            }
            items(Gear.entries.filter { it.kind == kind }, key = { it.name }) { gear -> GearRow(band, gear, { viewModel.buy(gear) }, { viewModel.use(gear) }) }
        }
    }
}

@Composable
private fun GearRow(band: Band, gear: Gear, onBuy: () -> Unit, onUse: () -> Unit) = Column(Modifier.padding(vertical = 4.dp).neonPanel()) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 0.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(gear.label))
            if (gear.bonus > 0) Hint(stringResource(R.string.shop_bonus, gear.bonus))
        }
        when {
            band.used[gear.kind] == gear -> Tag(stringResource(R.string.shop_used), Neon.Green)
            gear in band.owned -> SmallButton(stringResource(R.string.shop_use).uppercase(), onClick = onUse)
            else -> SmallButton(stringResource(R.string.career_money, gear.price.withThousands()), color = Neon.Solar, isEnabled = band.canBuy(gear), onClick = onBuy)
        }
    }
}

/** What will be played, before going to the stage. */
@Composable
fun GigScreen(viewModel: GigViewModel, onPlay: (Gig, GameLevel) -> Unit, onBack: () -> Unit) {
    val gig = viewModel.gig
    val stars by viewModel.stars.collectAsStateWithLifecycle()
    val instrument by viewModel.instrument.collectAsStateWithLifecycle()
    var level by rememberSaveable { mutableStateOf(GameLevel.NORMAL) }
    // Again each time: a song may have been taken out of the phone
    LaunchedEffect(Unit) { viewModel.load() }
    val songs = viewModel.songs ?: return
    Page(stringResource(R.string.gig_number, gig.number + 1), onBack) {
        item {
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Badge(gig.venue.ordinal, 56.dp, Modifier.padding(end = 16.dp))
                Text(stringResource(gig.venue.label).uppercase(), style = MaterialTheme.typography.headlineLarge.lit())
            }
            Stars(stars, stringResource(R.string.stars_said, stars), Modifier.padding(top = 12.dp, bottom = 32.dp), size = 20.dp)
        }
        if (songs.isEmpty()) return@Page item { Text(stringResource(R.string.career_no_songs)) }
        items(songs, key = { it.track.id }) { song ->
            Row(Modifier.padding(vertical = 4.dp).neonPanel(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                SongLabel(song.track.title, song.track.artist, song.track.albumArtUri, Modifier.weight(1f))
                Level(song.rating, stringResource(R.string.difficulty_said, song.rating))
            }
        }
        if (viewModel.hasOthers) item { SmallButton(stringResource(R.string.gig_other_songs).uppercase(), Modifier.padding(top = 8.dp)) { viewModel.load(isOther = true) } }
        item {
            Column(Modifier.padding(top = 32.dp), Arrangement.spacedBy(12.dp)) {
                Segments(Instrument.entries, instrument, { stringResource(it.label) }) { viewModel.choose(it) }
                Segments(GameLevel.entries, level, { stringResource(it.label) }) { level = it }
                val best = Rewards.of(gig, stars = 5, before = stars, level, timesOut = 0, bonus = 0)
                Hint(stringResource(R.string.gig_pay, best.money.withThousands()))
                Choice(stringResource(R.string.gig_play), Modifier.padding(top = 12.dp), isMain = true) { onPlay(gig, level) }
            }
        }
    }
}
