package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.ui.map.MapRoads
import com.jehutyx.apps.trvehero.ui.career.TourScreen
import com.jehutyx.apps.trvehero.ui.career.CareerViewModel
import com.jehutyx.apps.trvehero.core.career.Gig
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jehutyx.apps.trvehero.data.career.Preparation
import com.jehutyx.apps.trvehero.data.career.SongPreparer
import com.jehutyx.apps.trvehero.data.library.LibraryRepository
import com.jehutyx.apps.trvehero.data.library.SongRequests
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import com.jehutyx.apps.trvehero.data.prefs.Languages
import com.jehutyx.apps.trvehero.ui.career.BandScreen
import com.jehutyx.apps.trvehero.ui.career.CareerScreen
import com.jehutyx.apps.trvehero.ui.career.CareersScreen
import com.jehutyx.apps.trvehero.ui.career.GigScreen
import com.jehutyx.apps.trvehero.ui.career.GigViewModel
import com.jehutyx.apps.trvehero.ui.career.PreparationBar
import com.jehutyx.apps.trvehero.ui.career.ShopScreen
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.SacredBackground
import com.jehutyx.apps.trvehero.ui.editor.EditorScreen
import com.jehutyx.apps.trvehero.ui.editor.EditorViewModel
import com.jehutyx.apps.trvehero.ui.game.BackupScreen
import com.jehutyx.apps.trvehero.ui.game.FoldersScreen
import com.jehutyx.apps.trvehero.ui.game.GameRecordsScreen
import com.jehutyx.apps.trvehero.ui.game.GameScreen
import com.jehutyx.apps.trvehero.ui.game.GameViewModel
import com.jehutyx.apps.trvehero.ui.game.OptionsScreen
import com.jehutyx.apps.trvehero.ui.game.Wordmark
import com.jehutyx.apps.trvehero.ui.story.BossScreen
import com.jehutyx.apps.trvehero.ui.story.BossesScreen
import com.jehutyx.apps.trvehero.ui.map.MapScreen
import com.jehutyx.apps.trvehero.ui.story.StoryScreen
import com.jehutyx.apps.trvehero.ui.story.StoryViewModel
import com.jehutyx.apps.trvehero.ui.theme.LocalBackstage
import com.jehutyx.apps.trvehero.ui.theme.TrveHeroTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var library: LibraryRepository
    @Inject lateinit var requests: SongRequests
    @Inject lateinit var settings: GameSettingsRepository
    @Inject lateinit var preparer: SongPreparer

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(Languages.dressed(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Otherwise it was already taken, before the activity was made again
        if (savedInstanceState == null) requests.take(intent)
        // What the songs without an artist say may be in another language now
        else library.refresh()
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            // Nothing until it is read, or what decorates would move for an instant
            val asked by remember { settings.options.map { it.movesStage }.distinctUntilChanged() }.collectAsStateWithLifecycle(null)
            val moves = asked ?: return@setContent
            TrveHeroTheme(moves) {
                HideBarsLyingDown(window)
                val backstage = LocalBackstage.current
                // Android has no blur before 12, and there it is only darker
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).graphicsLayer { renderEffect = if (backstage.windows > 0) BlurEffect(8.dp.toPx(), 8.dp.toPx()) else null }) {
                    MusicPermission(onGranted = library::refresh) { Screens(requests, preparer, onExit = ::finish) }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        requests.take(intent)
    }
}

/** There is little height then, and the thumbs are where the bars would be. */
@Composable
private fun HideBarsLyingDown(window: Window) {
    val isWide = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(isWide) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isWide) hide(WindowInsetsCompat.Type.systemBars()) else show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
private fun Screens(requests: SongRequests, preparer: SongPreparer, onExit: () -> Unit) {
    val navigation = rememberNavController()
    val wanted by requests.wanted.collectAsStateWithLifecycle()
    // The first screen takes the song. What was edited is already saved
    LaunchedEffect(wanted) { if (wanted != null && navigation.currentDestination != null) navigation.popBackStack(GAME, inclusive = false) }
    fun open(route: String) = navigation.navigate(route) { launchSingleTop = true }
    val prepared by preparer.state.collectAsStateWithLifecycle()
    val isStageBusy by preparer.isWaiting.collectAsStateWithLifecycle(true)
    val told = if (isStageBusy) Preparation.None else prepared
    // The bar is already over the buttons of Android
    val under = if (told == Preparation.None) Modifier else Modifier.consumeWindowInsets(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).then(under)) { Destinations(navigation, ::open, onExit) }
        PreparationBar(told, preparer.progress, onPlay = {
            preparer.onSeen()
            if (!navigation.popBackStack(CAREER, inclusive = false)) open(CAREER)
        }, onClose = preparer::onSeen)
    }
}

@Composable
private fun Destinations(navigation: NavHostController, open: (String) -> Unit, onExit: () -> Unit) {
    // After a concert the band is in the map
    val toMap: () -> Unit = { navigation.popBackStack(CAREER, inclusive = false) }
    val toStory: (Gig?) -> Unit = { gig -> open(if (gig == null) STORY else "$STORY?${StoryViewModel.GIG}=${gig.key}") }
    val toGig: (Gig) -> Unit = { open("$GIG/${it.key}") }
    NavHost(navigation, startDestination = GAME) {
        composable(GAME) { GameScreen(hiltViewModel(), onExit = onExit, onOpenOptions = { open(OPTIONS) }, onOpenRecords = { open(RECORDS) }, onOpenBosses = { open(BOSSES) }, onOpenCareer = { open(CAREER) }, onEdit = { track, instrument, level -> open("$EDITOR/${track.id}/${instrument.name}/${level.name}") }) }
        composable("$EDITOR/{${EditorViewModel.TRACK}}/{${EditorViewModel.INSTRUMENT}}/{${EditorViewModel.LEVEL}}") {
            EditorScreen(
                hiltViewModel(),
                onTest = { track, instrument, level, fromMs -> open("$TEST/${track.id}/${instrument.name}/${level.name}/$fromMs") },
                onBack = { navigation.popBackStack(GAME, inclusive = false) }
            )
        }
        composable("$TEST/{${GameViewModel.TRACK}}/{${GameViewModel.INSTRUMENT}}/{${GameViewModel.LEVEL}}/{${GameViewModel.FROM}}") {
            GameScreen(hiltViewModel(), onExit = { if (navigation.currentDestination?.route?.startsWith(TEST) == true) navigation.popBackStack() }, onOpenOptions = {}, onOpenRecords = {}, onOpenBosses = {}, onOpenCareer = {}, onEdit = { _, _, _ -> })
        }
        composable(CAREER) {
            val career = hiltViewModel<CareerViewModel>()
            val onBack: () -> Unit = { navigation.popBackStack(CAREER, inclusive = true) }
            CareerScreen(career, onOpenBand = { open(BAND) }, onOpenCareers = { open(CAREERS) }, onBeginStory = { toStory(null) }, onBack) {
                MapScreen(hiltViewModel(), career, MapRoads(toGig, toStory, toTour = { open(TOUR) }, toShop = { open(SHOP) }, toBand = { open(BAND) }, toCareers = { open(CAREERS) }, onBack))
            }
        }
        composable(TOUR) {
            TourScreen(hiltViewModel(), toGig, onOpenShop = { open(SHOP) }, onOpenBand = { open(BAND) }, onOpenCareers = { open(CAREERS) }, toStory, onBack = { navigation.popBackStack(TOUR, inclusive = true) })
        }
        composable(SHOP) { ShopScreen(hiltViewModel(), onBack = { navigation.popBackStack(SHOP, inclusive = true) }) }
        composable(BAND) {
            val onBack: () -> Unit = { navigation.popBackStack(BAND, inclusive = true) }
            BandScreen(hiltViewModel(), isNew = false, onBack = onBack, onSaved = { onBack() })
        }
        composable(CAREERS) {
            val toCareer: () -> Unit = { navigation.popBackStack(CAREER, inclusive = false) }
            CareersScreen(hiltViewModel(), onOpened = toCareer, onNew = { open(NEW_BAND) }, onBack = toCareer)
        }
        composable(NEW_BAND) {
            BandScreen(hiltViewModel(), isNew = true, onBack = { navigation.popBackStack(NEW_BAND, inclusive = true) }, onSaved = { hasStory ->
                navigation.popBackStack(CAREER, inclusive = false)
                if (hasStory) open(STORY)
            })
        }
        composable("$STORY?${StoryViewModel.GIG}={${StoryViewModel.GIG}}", listOf(navArgument(StoryViewModel.GIG) { nullable = true })) {
            StoryScreen(hiltViewModel(), onExit = { if (navigation.currentDestination?.route?.startsWith(STORY) == true) navigation.popBackStack() })
        }
        composable("$GIG/{${GigViewModel.GIG}}") {
            GigScreen(hiltViewModel(), onPlay = { gig, level -> open("$STAGE/${gig.key}/${level.name}") }, onBack = { navigation.popBackStack("$GIG/{${GigViewModel.GIG}}", inclusive = true) })
        }
        composable("$STAGE/{${GameViewModel.GIG}}/{${GameViewModel.LEVEL}}") {
            GameScreen(hiltViewModel(), onExit = toMap, onOpenOptions = {}, onOpenRecords = {}, onOpenBosses = {}, onOpenCareer = {}, onEdit = { _, _, _ -> })
        }
        composable(OPTIONS) { OptionsScreen(hiltViewModel(), onOpenFolders = { open(FOLDERS) }, onOpenBackup = { open(BACKUP) }, onBack = { navigation.popBackStack(OPTIONS, inclusive = true) }) }
        composable(RECORDS) { GameRecordsScreen(hiltViewModel(), onBack = { navigation.popBackStack(RECORDS, inclusive = true) }) }
        composable(BOSSES) { BossesScreen(hiltViewModel(), onOpen = { open("$BOSS/${it.name}") }, onBack = { navigation.popBackStack(BOSSES, inclusive = true) }) }
        composable("$BOSS/{$BOSS}") { BossScreen(hiltViewModel(), it.arguments?.getString(BOSS), onBack = { navigation.popBackStack(BOSSES, inclusive = false) }) }
        composable(FOLDERS) { FoldersScreen(hiltViewModel(), onBack = { navigation.popBackStack(FOLDERS, inclusive = true) }) }
        composable(BACKUP) { BackupScreen(hiltViewModel(), onBack = { navigation.popBackStack(BACKUP, inclusive = true) }) }
    }
}

/** Shows [content] once the songs of the phone can be read. */
@Composable
private fun MusicPermission(onGranted: () -> Unit, content: @Composable () -> Unit) {
    val context = LocalContext.current
    var isGranted by remember { mutableStateOf(context.canReadMusic()) }
    var wasDenied by rememberSaveable { mutableStateOf(false) }
    fun check() {
        val isNow = context.canReadMusic()
        if (isNow && !isGranted) onGranted()
        isGranted = isNow
    }
    // It may have been allowed in the settings of Android
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { check() }
    val asker = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        wasDenied = !it
        check()
    }
    if (isGranted) return content()
    SacredBackground()
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp).widthIn(max = 480.dp), Arrangement.spacedBy(24.dp)) {
        Wordmark(Modifier.padding(top = 48.dp, bottom = 24.dp), 96)
        Text(stringResource(if (wasDenied) R.string.permission_denied else R.string.permission_why))
        Choice(stringResource(if (wasDenied) R.string.permission_settings else R.string.permission_allow), isMain = true, icon = Icons.Outlined.LibraryMusic) { if (wasDenied) context.openAppSettings() else asker.launch(MUSIC) }
    }
}

private val MUSIC = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

private fun Context.canReadMusic() = checkSelfPermission(MUSIC) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() =
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))

private const val GAME = "game"
private const val OPTIONS = "options"
private const val RECORDS = "records"
private const val BOSSES = "bosses"
private const val BOSS = "boss"
private const val FOLDERS = "folders"
private const val BACKUP = "backup"
private const val CAREER = "career"
private const val TOUR = "tour"
private const val SHOP = "shop"
private const val BAND = "band"
private const val CAREERS = "careers"
private const val NEW_BAND = "new_band"
private const val STORY = "story"
private const val GIG = "gig"
private const val STAGE = "stage"
private const val EDITOR = "editor"
private const val TEST = "test"
