package com.jehutyx.apps.trvehero.data.game

import android.content.Context
import android.database.SQLException
import android.net.Uri
import com.jehutyx.apps.trvehero.core.game.EditedLevel
import com.jehutyx.apps.trvehero.core.game.RhythmBackup
import com.jehutyx.apps.trvehero.core.game.SavedGame
import com.jehutyx.apps.trvehero.data.career.BandImages
import com.jehutyx.apps.trvehero.data.career.CareerRepository
import com.jehutyx.apps.trvehero.data.library.LibraryRepository
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import com.jehutyx.apps.trvehero.data.prefs.Language
import com.jehutyx.apps.trvehero.data.prefs.Languages
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** @property edited levels whose notes were changed by hand */
data class Saved(val rhythms: Int, val edited: Int, val careers: Int, val records: Int)

/** What the file had of the player. @property same careers that were already here. @property away songs that are not in this phone */
data class RestoredGame(val careers: Int, val same: Int, val records: Int, val away: Int, val language: Language?)

/**
 * @property old rhythms of another version of the game, which will be found again
 * @property kept edited levels that were also in the phone, where they stay as they were
 * @property isDamaged whether something could not be read
 * @property game null if it only has rhythms, as the first backups
 */
data class Restored(val rhythms: Int, val old: Int, val edited: Int, val kept: Int, val isDamaged: Boolean, val game: RestoredGame? = null)

/** Takes what the game keeps out of the phone, and brings it back. */
@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context, private val songHits: SongHitsRepository, private val charts: ChartRepository, private val career: CareerRepository,
    private val records: GameRecordsRepository, private val settings: GameSettingsRepository, private val images: BandImages, private val library: LibraryRepository
) {
    /** Null if it can't be written there. */
    suspend fun save(to: Uri): Saved? = withContext(NonCancellable + Dispatchers.IO) {
        try {
            val rhythms = songHits.files()
            val edited = charts.all()
            val game = career.saved(settings.saved() + (LANGUAGE to Languages.of(context).name))
            // What was there is cut, or its end would stay after a shorter one
            context.contentResolver.openOutputStream(to, "wt")?.use { RhythmBackup.write(it, rhythms, edited, game, images.files()) } ?: return@withContext null
            Saved(rhythms.size, edited.size, game.careers.size, game.records.size)
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    /** What is already in the phone is not lost, but for the settings. */
    suspend fun restore(from: Uri): Restored = withContext(NonCancellable + Dispatchers.IO) {
        var rhythms = 0
        var old = 0
        var game: SavedGame? = null
        val levels = ArrayList<EditedLevel>()
        var isDamaged = try {
            context.contentResolver.openInputStream(from)?.use { input ->
                RhythmBackup.read(
                    input, onRhythm = { name, hits -> if (hits == null) old++ else if (songHits.save(name, hits)) rhythms++ }, onEdited = levels::add,
                    onGame = { game = it }, onPicture = images::restore
                )
            } == null
        } catch (_: IOException) {
            true
        } catch (_: SecurityException) {
            true
        } catch (_: IllegalArgumentException) {
            // A name that is not text, for some versions of Android
            true
        }
        val edited = levels.count { charts.restore(it) }
        val restored = game?.let {
            try {
                restore(it)
            } catch (_: SQLException) {
                isDamaged = true
                null
            }
        }
        Restored(rhythms, old, edited, levels.size - edited, isDamaged, restored)
    }

    private suspend fun restore(game: SavedGame): RestoredGame {
        val tracks = library.all.filterNotNull().first()
        val here = game.on(tracks)
        val careers = career.restore(here)
        val count = records.restore(here.records)
        settings.restore(here.settings)
        return RestoredGame(careers, game.careers.size - careers, count, game.named.size - game.idsOn(tracks).size, Language.entries.find { it.name == game.settings[LANGUAGE] })
    }

    private companion object {
        const val LANGUAGE = "language"
    }
}
