package com.jehutyx.apps.trvehero.data.game

import android.content.Context
import android.net.Uri
import com.jehutyx.apps.trvehero.core.game.EditedLevel
import com.jehutyx.apps.trvehero.core.game.RhythmBackup
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** @property edited levels whose notes were changed by hand */
data class Saved(val rhythms: Int, val edited: Int)

/**
 * @property old rhythms of another version of the game, which will be found again
 * @property kept edited levels that were also in the phone, where they stay as they were
 * @property isDamaged whether something could not be read
 */
data class Restored(val rhythms: Int, val old: Int, val edited: Int, val kept: Int, val isDamaged: Boolean)

/** Takes the rhythms out of the phone, and brings them back. */
@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context, private val songHits: SongHitsRepository, private val charts: ChartRepository
) {
    /** Null if it can't be written there. */
    suspend fun save(to: Uri): Saved? = withContext(NonCancellable + Dispatchers.IO) {
        try {
            val rhythms = songHits.files()
            val edited = charts.all()
            // What was there is cut, or its end would stay after a shorter one
            context.contentResolver.openOutputStream(to, "wt")?.use { RhythmBackup.write(it, rhythms, edited) } ?: return@withContext null
            Saved(rhythms.size, edited.size)
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    /** What is already in the phone is not lost. */
    suspend fun restore(from: Uri): Restored = withContext(NonCancellable + Dispatchers.IO) {
        var rhythms = 0
        var old = 0
        val levels = ArrayList<EditedLevel>()
        val isDamaged = try {
            context.contentResolver.openInputStream(from)?.use { input ->
                RhythmBackup.read(input, onRhythm = { name, hits -> if (hits == null) old++ else if (songHits.save(name, hits)) rhythms++ }, onEdited = levels::add)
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
        Restored(rhythms, old, edited, levels.size - edited, isDamaged)
    }
}
