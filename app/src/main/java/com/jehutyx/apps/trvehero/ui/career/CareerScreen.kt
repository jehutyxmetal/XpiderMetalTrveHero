package com.jehutyx.apps.trvehero.ui.career

import androidx.compose.ui.res.stringArrayResource
import androidx.compose.material.icons.outlined.SportsMma
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.GearKind
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Lineup
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Rewards
import com.jehutyx.apps.trvehero.core.career.SongLength
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.ui.components.Action
import com.jehutyx.apps.trvehero.ui.components.ActionRow
import com.jehutyx.apps.trvehero.ui.components.Badge
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.LineField
import com.jehutyx.apps.trvehero.ui.components.Page
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.Segments
import com.jehutyx.apps.trvehero.ui.components.SelectableChip
import com.jehutyx.apps.trvehero.ui.components.SmallButton
import com.jehutyx.apps.trvehero.ui.components.Stars
import com.jehutyx.apps.trvehero.ui.components.Tag
import com.jehutyx.apps.trvehero.ui.components.beadFrame
import com.jehutyx.apps.trvehero.ui.components.lit
import com.jehutyx.apps.trvehero.ui.components.neonPanel
import com.jehutyx.apps.trvehero.ui.components.neonRow
import com.jehutyx.apps.trvehero.ui.game.FretsPicker
import com.jehutyx.apps.trvehero.ui.game.StylePicker
import com.jehutyx.apps.trvehero.ui.game.label
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import com.jehutyx.apps.trvehero.ui.game.sightOf

/** The career begins in the [map]. Without a band, the first thing is to make one. */
@Composable
fun CareerScreen(viewModel: CareerViewModel, onOpenBand: () -> Unit, onOpenCareers: () -> Unit, onBeginStory: () -> Unit, onBack: () -> Unit, map: @Composable () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.prepareSongs() }
    val now = state ?: return
    val band = now.band ?: return BandScreen(viewModel, isNew = true, onBack = onBack, onSaved = { if (it) onBeginStory() })
    if (!band.hasStarted) SetupScreen(viewModel, band, now, onOpenBand, onOpenCareers, onBeginStory, onBack) else map()
}

/** The band and all its concerts, one after another. */
@Composable
fun TourScreen(viewModel: CareerViewModel, onOpenGig: (Gig) -> Unit, onOpenShop: () -> Unit, onOpenBand: () -> Unit, onOpenCareers: () -> Unit, onOpenStory: (Gig?) -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val prepared by viewModel.prepared.collectAsStateWithLifecycle()
    val themes by viewModel.themes.collectAsStateWithLifecycle()
    val now = state ?: return
    val band = now.band ?: return
    // Another career begins at the top
    key(band.id) {
        // The first one that was never finished, not to look for it
        val next = Gig.all.find { it.venue.ordinal < now.open && (now.stars[it] ?: 0) == 0 && (now.pool.canPlay || it in prepared) }
        val chapter = now.chapter
        var isStrengthShown by rememberSaveable { mutableStateOf(false) }
        if (isStrengthShown) StrengthSheet(band, now.allStars, now.known) { isStrengthShown = false }
        val footer: (@Composable ColumnScope.() -> Unit)? = if (chapter != null) {
            { Choice(stringResource(if (now.isStoryBegun) R.string.story_continue else R.string.story_begin), isMain = true, icon = Icons.Outlined.AutoStories) { onOpenStory(null) } }
        } else if (next == null) null else {
            { Choice(stringResource(R.string.career_next, stringResource(next.venue.label), next.number + 1), isMain = true, icon = Icons.Outlined.PlayArrow) { if (now.isToldBefore(next)) onOpenStory(next) else onOpenGig(next) } }
        }
        Page(stringResource(R.string.tour), onBack, footer = footer) {
            item { BandCard(band, now.allStars, viewModel::raise, onOpenShop, onOpenBand, onOpenCareers, onOpenStrength = if (now.hasStory) ({ isStrengthShown = true }) else null) }
            if (now.pool.wanted == 0) item { Text(stringResource(R.string.career_no_songs), Modifier.padding(bottom = 40.dp)) }
            Venue.entries.forEach { venue ->
                item(key = venue.name) {
                    VenueRows(venue, now.stars, themes, isOpen = venue.ordinal < now.open, canPlay = { now.pool.canPlay || it in prepared }, closed = now.whyClosed(venue), sightOf = now::sightOf) { gig ->
                        // What is told before it goes first
                        if (now.isToldBefore(gig)) onOpenStory(gig) else onOpenGig(gig)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BandCard(band: Band, stars: Int, onRaise: (Post) -> Unit, onOpenShop: () -> Unit, onOpenBand: () -> Unit, onOpenCareers: () -> Unit, onOpenStrength: (() -> Unit)?) = Column(Modifier.fillMaxWidth().padding(bottom = 40.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
    BandFace(band.image, band.logo, band.color, Modifier.size(if (band.isClassic) 172.dp else 120.dp))
    if (!band.isClassic) BandOnStage(band.lineup, Modifier.height(150.dp), band.absent)
    Text(band.name.uppercase(), style = MaterialTheme.typography.headlineLarge.lit(), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    Text(
        (if (band.isClassic) Post.entries - Post.WINDS else Post.entries).joinToString(" · ") { band.lineup.of(it).name.replace(' ', '\u00A0') },
        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Tag(stringResource(R.string.career_stars, stars), Neon.Solar)
        Tag(stringResource(R.string.career_fans, band.fans.withThousands()), Neon.Turquoise)
        Tag(stringResource(R.string.career_money, band.money.withThousands()), Neon.Green)
        if (band.songLength != SongLength.ANY) Tag(stringResource(R.string.length_tag, band.songLength.minutes), Neon.Marigold)
    }
    FallenCard(band, onRaise)
    ActionRow(listOfNotNull(
        Action(Icons.Outlined.ShoppingCart, stringResource(R.string.shop), Neon.Solar, onClick = onOpenShop),
        Action(Icons.Outlined.Groups, stringResource(R.string.band_edit), onClick = onOpenBand),
        onOpenStrength?.let { Action(Icons.Outlined.SportsMma, stringResource(R.string.strength_short), Neon.Crimson, onClick = it) },
        Action(Icons.Outlined.SwapHoriz, stringResource(R.string.careers), Neon.Marigold, onClick = onOpenCareers)
    ), Modifier.padding(top = 4.dp))
}

/** What the band has to do to play there. */
@Composable
internal fun CareerState.whyClosed(venue: Venue): String =
    if (!hasStory) stringResource(R.string.career_locked, venue.stars - allStars) else Venue.entries[(venue.ordinal - 1).coerceAtLeast(0)].let { before -> stringResource(R.string.career_locked_story, stringResource(before.label)) }

@Composable
private fun VenueRows(venue: Venue, stars: Map<Gig, Int>, themes: Map<Gig, String>, isOpen: Boolean, canPlay: (Gig) -> Boolean, closed: String, sightOf: (Gig) -> Int, onOpenGig: (Gig) -> Unit) = Column(Modifier.padding(bottom = if (isOpen) 32.dp else 16.dp)) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    // A stop of the tour: the next concert there is the one that is seen
    val shown = (0 until Gig.IN_EACH).map { Gig(venue, it) }.let { gigs -> gigs.find { (stars[it] ?: 0) == 0 } ?: gigs.last() }
    val shape = RoundedCornerShape(16.dp)
    Box(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(shape).border(2.dp, if (isOpen) Neon.Solar else MaterialTheme.colorScheme.outlineVariant, shape)) {
        PlaceView(shown, sightOf(shown), Modifier.matchParentSize(), isOpen, isAlive = isOpen, fadesTo = Neon.Obsidian.copy(alpha = 0.92f))
        Column(Modifier.fillMaxWidth().heightIn(min = if (isOpen) 190.dp else 120.dp).padding(start = 14.dp, end = 14.dp, top = 84.dp, bottom = 6.dp), Arrangement.Bottom) {
            FlowRowOfTwo(
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Badge(venue.ordinal, 40.dp, Modifier.padding(end = 12.dp), isQuiet = !isOpen)
                        Text(stringResource(venue.label).uppercase(), Modifier.semantics { heading() }, if (!isOpen) quiet else Neon.Solar, style = MaterialTheme.typography.headlineMedium)
                    }
                },
                { Label(if (isOpen) "${(0 until Gig.IN_EACH).sumOf { stars[Gig(venue, it)] ?: 0 }}/${Gig.IN_EACH * 5}" else closed, color = Neon.Text) }
            )
        }
    }
    if (isOpen) GigRows(venue, stars, themes, canPlay, sightOf, onOpenGig)
}

/** The concerts of a place. */
@Composable
internal fun GigRows(venue: Venue, stars: Map<Gig, Int>, themes: Map<Gig, String>, canPlay: (Gig) -> Boolean, sightOf: (Gig) -> Int, onOpenGig: (Gig) -> Unit) = Column {
    for (number in 0 until Gig.IN_EACH) {
        val gig = Gig(venue, number)
        val isReady = canPlay(gig)
        Row(
            (Modifier.alpha(if (isReady) 1f else 0.5f).padding(vertical = 4.dp).neonRow(isReady) { onOpenGig(gig) }.padding(horizontal = 14.dp)).heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlaceView(gig, sightOf(gig), Modifier.padding(end = 12.dp).size(64.dp, 44.dp).clip(RoundedCornerShape(8.dp)))
            Column(Modifier.weight(1f).padding(top = 8.dp, bottom = 8.dp, end = 12.dp)) {
                Text(gig.said())
                gigName(gig, themes[gig].orEmpty())?.let { Hint(it) }
            }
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

/**
 * To make a band for another career, and to change how the one that is played looks.
 *
 * @param onSaved gets whether its story begins now
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BandScreen(viewModel: CareerViewModel, isNew: Boolean, onBack: () -> Unit, onSaved: (Boolean) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val now = state ?: return
    val band = if (isNew) null else now.band
    var name by rememberSaveable { mutableStateOf(band?.name.orEmpty()) }
    var dots by rememberSaveable { mutableStateOf((band?.logo ?: Logo.samples.first()).text) }
    var color by rememberSaveable { mutableStateOf(band?.color ?: BandColor.RED) }
    var sample by rememberSaveable { mutableIntStateOf(0) }
    var image by rememberSaveable { mutableStateOf(band?.image.orEmpty()) }
    var credit by rememberSaveable { mutableStateOf(band?.imageCredit.orEmpty()) }
    var picksSongs by rememberSaveable { mutableStateOf(false) }
    var hasStory by rememberSaveable { mutableStateOf(true) }
    val saver = listSaver<Lineup, String>({ listOf(it.membersText, it.wonText) }, { Lineup.of(it[0], it[1]) })
    var lineup by rememberSaveable(stateSaver = saver) { mutableStateOf(band?.lineup ?: Lineup().named(Random.Default)) }
    // The player has to say it: nothing is chosen at first
    var length by rememberSaveable { mutableStateOf<SongLength?>(null) }
    val fitting by viewModel.fitting.collectAsStateWithLifecycle()
    var isClassic by rememberSaveable { mutableStateOf(band?.isClassic ?: false) }
    var changing by rememberSaveable { mutableStateOf<Post?>(null) }
    val stars = if (isNew) 0 else now.allStars
    changing?.let { post -> MemberSheet(post, lineup, stars, { lineup = it }, onDismiss = { changing = null }) }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    fun use(name: String, from: String = "") {
        image = name
        credit = from
        isSearching = false
    }
    // Android shows the pictures, and gives only the one that is touched: no permission is needed
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked -> if (picked != null) viewModel.keep(picked) { use(it) } }
    if (isSearching) ImageSearchSheet(viewModel, onPick = { found -> viewModel.keep(found) { use(it, found.credit) } }, onDismiss = { isSearching = false })
    val footer: @Composable ColumnScope.() -> Unit = {
        val usual = stringResource(R.string.band_usual_name)
        val others = now.careers.filter { it.band.id != band?.id }.mapTo(HashSet()) { it.band.name.lowercase() }
        val called = name.trim().ifEmpty { (listOf(usual) + (2..others.size + 2).map { "$usual $it" }).first { it.lowercase() !in others } }
        val isTaken = called.lowercase() in others
        val isEmpty = length.let { it != null && it != SongLength.ANY && fitting[it] == 0 }
        val isWrong = isTaken || isNew && (length == null || isEmpty)
        if (isTaken) Text(stringResource(R.string.band_taken), color = Neon.Solar)
        else if (isWrong) Text(stringResource(if (isEmpty) R.string.length_none else R.string.length_missing), color = Neon.Solar)
        Choice(
            stringResource(if (!isNew) R.string.band_save else if (picksSongs) R.string.gig_choose else R.string.career_start),
            Modifier.alpha(if (isWrong) 0.5f else 1f), isMain = true, icon = if (isNew && picksSongs) Icons.Outlined.LibraryMusic else Icons.Outlined.Check
        ) {
            if (isWrong) return@Choice
            val look = Band(called, Logo(dots), color, image = image, imageCredit = credit, picksSongs = picksSongs, hasStarted = !picksSongs, lineup = lineup.named(Random.Default), isClassic = isClassic, songLength = length ?: SongLength.ANY)
            // The songs are chosen before the story
            if (isNew) viewModel.add(look, hasStory) { onSaved(hasStory && !picksSongs) } else {
                viewModel.saveLook(look)
                onSaved(false)
            }
        }
    }
    Page(stringResource(if (band == null) R.string.band_new else R.string.band_edit), onBack, footer = footer) {
        item { LineField(name, { name = it.take(Band.LONGEST_NAME) }, stringResource(R.string.band_name)) }
        if (isNew) item {
            Column(Modifier.padding(top = 32.dp), Arrangement.spacedBy(8.dp)) {
                Label(R.string.story)
                Segments(listOf(true, false), hasStory, { stringResource(if (it) R.string.story_with else R.string.story_without) }) { hasStory = it }
                Hint(stringResource(if (hasStory) R.string.story_with_desc else R.string.story_without_desc))
            }
        }
        if (isNew) item {
            Column(Modifier.padding(top = 32.dp), Arrangement.spacedBy(8.dp)) {
                Label(R.string.career_songs)
                Segments(listOf(false, true), picksSongs, { stringResource(if (it) R.string.career_songs_mine else R.string.career_songs_chance) }) { picksSongs = it }
                Hint(stringResource(if (picksSongs) R.string.career_songs_mine_desc else R.string.career_songs_chance_desc))
                LengthPicker(length, fitting, picksSongs) { length = it }
            }
        }
        item {
            Column(Modifier.padding(top = 32.dp), Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(R.string.lineup, Modifier.weight(1f))
                    if (!isClassic) RoundButton(Icons.Outlined.Casino, stringResource(R.string.lineup_random)) { lineup = lineup.shuffled(Random.Default) }
                }
                Segments(listOf(false, true), isClassic, { stringResource(if (it) R.string.lineup_classic else R.string.lineup_pixel) }) { isClassic = it }
                Hint(stringResource(if (isClassic) R.string.lineup_classic_desc else R.string.lineup_how))
                if (!isClassic) LineupView(lineup) { changing = it }
                // There are only four in that one
                else for (post in Post.entries - Post.WINDS) NameField(post, lineup) { lineup = it }
            }
        }
        item {
            Column(Modifier.padding(top = 32.dp), Arrangement.spacedBy(12.dp)) {
                Label(R.string.band_image)
                if (image.isNotEmpty()) {
                    BandFace(image, Logo(dots), color, Modifier.widthIn(max = 312.dp).fillMaxWidth().aspectRatio(1f))
                    if (credit.isNotEmpty()) Hint(credit)
                } else {
                    Box(Modifier.widthIn(max = 312.dp).fillMaxWidth().aspectRatio(1f).beadFrame().background(Neon.Panel, RoundedCornerShape(16.dp)).padding(20.dp)) {
                        LogoEditor(Logo(dots), color, Modifier.fillMaxSize()) { dots = it.text }
                    }
                    Hint(stringResource(R.string.band_logo_how))
                }
                ActionRow(listOf(
                    Action(Icons.Outlined.Image, stringResource(R.string.image_from_phone), isEnabled = !viewModel.isBusy) { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    Action(Icons.Outlined.Search, stringResource(R.string.image_search_short), isEnabled = !viewModel.isBusy) { isSearching = true }
                ) + if (image.isNotEmpty()) listOf(Action(Icons.Outlined.Delete, stringResource(R.string.image_remove), Neon.Crimson) { use("") }) else listOf(
                    Action(Icons.Outlined.Casino, stringResource(R.string.band_logo_other), Neon.Solar) {
                        sample = (sample + 1) % Logo.samples.size
                        dots = Logo.samples[sample].text
                    },
                    Action(Icons.Outlined.Delete, stringResource(R.string.band_logo_clear), Neon.Crimson) { dots = Logo("").text }
                ))
                if (viewModel.isImageBad) Hint(stringResource(R.string.image_bad))
            }
        }
        item {
            Label(R.string.band_color, Modifier.padding(top = 32.dp, bottom = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { BandColor.entries.forEach { SelectableChip(it == color, stringResource(it.label)) { color = it } } }
        }
    }
}

/** How long the songs by chance can be, and how many of the phone are so. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LengthPicker(length: SongLength?, fitting: Map<SongLength, Int>, picksSongs: Boolean, onChoose: (SongLength) -> Unit) = Column(Modifier.padding(top = 16.dp), Arrangement.spacedBy(4.dp)) {
    Label(R.string.length)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (one in SongLength.entries) SelectableChip(one == length, if (one == SongLength.ANY) stringResource(R.string.length_any) else stringResource(R.string.length_minutes, one.minutes)) { onChoose(one) }
    }
    val count = length?.let(fitting::get)
    if (count != null) Hint(stringResource(R.string.length_fitting, count) + if (count < Gig.all.sumOf { it.songs }) " " + stringResource(R.string.length_few, Gig.all.sumOf { it.songs }) else "")
    if (picksSongs) Hint(stringResource(R.string.length_mine))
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
    // What there is to spend is always in sight
    Page(stringResource(R.string.shop), onBack, end = { Tag(stringResource(R.string.career_money, band.money.withThousands()), Neon.Green) }) {
        // Who came for one before a concert finds it first
        if (state?.hasStory == true) {
            item(key = "beers") {
                Row(Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Badge(GearKind.entries.size, 32.dp, Modifier.padding(end = 12.dp))
                    Text(stringResource(R.string.shop_beers).uppercase(), Modifier.semantics { heading() }, Neon.Solar, style = MaterialTheme.typography.headlineSmall)
                }
                BeerRow(band, viewModel::buyBeer)
                FallenCard(band, viewModel::raise)
            }
        }
        item { Hint(stringResource(R.string.shop_why), Modifier.padding(top = if (state?.hasStory == true) 40.dp else 0.dp)) }
        GearKind.entries.forEach { kind ->
            item(key = kind.name) {
                Row(Modifier.padding(top = 40.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Badge(kind.ordinal, 32.dp, Modifier.padding(end = 12.dp))
                    Text(stringResource(kind.label).uppercase(), Modifier.semantics { heading() }, Neon.Solar, style = MaterialTheme.typography.headlineSmall)
                }
                if (kind != GearKind.BACKDROP) Hint(stringResource(R.string.shop_classic), Modifier.padding(bottom = 8.dp))
            }
            items(Gear.entries.filter { it.kind == kind }, key = { it.name }) { gear -> GearRow(band, gear, { viewModel.buy(gear) }, { viewModel.use(gear) }) }
        }
    }
}

@Composable
private fun BeerRow(band: Band, onBuy: () -> Unit) = Column(Modifier.padding(vertical = 4.dp).neonPanel()) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        BeerIcon(Modifier.size(30.dp, 52.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.beer))
            Hint(stringResource(R.string.shop_beers_why))
            Text(pluralStringResource(R.plurals.beer_count, band.beers, band.beers), color = Neon.Turquoise, style = MaterialTheme.typography.labelLarge)
        }
        if (band.beers >= Band.MOST_BEERS) Tag(stringResource(R.string.beer_full), Neon.Green)
        else SmallButton(stringResource(R.string.career_money, Band.BEER), color = Neon.Solar, isEnabled = band.canBuyBeer, onClick = onBuy)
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
    val frets by viewModel.frets.collectAsStateWithLifecycle()
    val style by viewModel.style.collectAsStateWithLifecycle()
    val band by viewModel.band.collectAsStateWithLifecycle()
    var level by rememberSaveable { mutableStateOf(GameLevel.NORMAL) }
    // Again each time: a song may have been taken out of the phone
    LaunchedEffect(Unit) { viewModel.load() }
    val songs = viewModel.songs ?: return
    val footer: @Composable ColumnScope.() -> Unit = {
        if (!gig.isMain) Hint(stringResource(R.string.gig_street_pay)) else {
            val best = Rewards.of(gig, stars = 5, before = stars, level, timesOut = 0, bonus = 0, songs.size)
            Hint(stringResource(R.string.gig_pay, best.money.withThousands()))
        }
        Choice(stringResource(R.string.gig_play), isMain = true, icon = Icons.Outlined.PlayArrow) { onPlay(gig, level) }
    }
    Page(stringResource(gig.venue.label), onBack, end = { if (gig.isMain) Stars(stars, stringResource(R.string.stars_said, stars)) }, footer = footer.takeIf { songs.isNotEmpty() }) {
        if (songs.isEmpty()) item { Text(stringResource(R.string.career_no_songs)) } else item {
            Box(contentAlignment = Alignment.TopCenter) {
                val shape = RoundedCornerShape(16.dp)
                Box(Modifier.fillMaxWidth().height(300.dp).clip(shape), Alignment.BottomCenter) {
                    PlaceView(gig, band?.sightOf(gig) ?: 0, Modifier.fillMaxSize(), isAlive = true, fadesTo = Neon.Obsidian)
                    band?.takeIf { !it.isClassic }?.let { BandOnStage(it.lineup, Modifier.padding(bottom = 84.dp).height(150.dp), it.absent) }
                }
                Poster(gig, viewModel.theme, songs, Modifier.padding(top = 218.dp))
            }
        }
        band?.takeIf { it.fallen.isNotEmpty() && songs.isNotEmpty() }?.let { item { Box(Modifier.padding(top = 16.dp)) { FallenCard(it, viewModel::raise) } } }
        if (songs.isNotEmpty()) item {
            Hint(stringResource(if (!gig.isMain) R.string.gig_how_street else if (viewModel.isChosen) R.string.gig_how_mine else if (gig.venue == Venue.FESTIVAL) R.string.gig_how_festival else R.string.gig_how_chance), Modifier.padding(top = 16.dp))
        }
        if (songs.isEmpty()) return@Page
        item {
            Column(Modifier.padding(top = 32.dp), Arrangement.spacedBy(12.dp)) {
                Segments(Instrument.entries, instrument, { stringResource(it.label) }) { viewModel.choose(it) }
                Segments(GameLevel.entries, level, { stringResource(it.label) }) { level = it }
                FretsPicker(instrument, frets) { viewModel.choose(it) }
                StylePicker(instrument, style) { viewModel.choose(it) }
            }
        }
    }
}
