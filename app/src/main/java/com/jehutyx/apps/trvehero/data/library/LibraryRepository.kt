package com.jehutyx.apps.trvehero.data.library

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.provider.MediaStore
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.model.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/** The songs that Android knows of. */
@Singleton
class LibraryRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val asked = MutableStateFlow(0)

    /** By title. Null until they are read. */
    @OptIn(FlowPreview::class)
    val tracks: StateFlow<List<Track>?> = combine(asked, changes().debounce(SETTLE_MS).onStart { emit(Unit) }) { _, _ -> }
        .conflate()
        .map { read() }
        .flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    /** After the user lets the app read them, which Android doesn't count as a change. */
    fun refresh() = asked.update { it + 1 }

    private fun changes(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        context.contentResolver.registerContentObserver(SONGS, true, observer)
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }

    /** Empty without the permission. */
    private fun read(): List<Track> = try {
        val columns = arrayOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.DURATION
        )
        val chosen = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= $SHORTEST_MS"
        context.contentResolver.query(SONGS, columns, chosen, null, null)?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    this += Track(
                        id = id,
                        title = cursor.getString(1).orEmpty().trim(),
                        artist = known(cursor.getString(2), R.string.unknown_artist),
                        album = known(cursor.getString(3), R.string.unknown_album),
                        durationMs = cursor.getLong(5),
                        contentUri = ContentUris.withAppendedId(SONGS, id).toString(),
                        albumArtUri = ContentUris.withAppendedId(COVERS, cursor.getLong(4)).toString()
                    )
                }
            }.sortedBy { it.title.lowercase() }
        }.orEmpty()
    } catch (_: SecurityException) {
        emptyList()
    }

    private fun known(name: String?, unknown: Int): String =
        name?.takeIf { it.isNotBlank() && it != MediaStore.UNKNOWN_STRING } ?: context.getString(unknown)

    private companion object {
        val SONGS: Uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val COVERS: Uri = Uri.parse("content://media/external/audio/albumart")
        const val SHORTEST_MS = 5_000

        /** Many songs that are copied at once tell of each one. */
        const val SETTLE_MS = 1_000L
    }
}
