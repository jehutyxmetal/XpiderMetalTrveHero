package com.jehutyx.apps.trvehero.data.library

import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The songs that other apps ask to play, such as XpiderMetal. */
@Singleton
class SongRequests @Inject constructor() {
    private val _wanted = MutableStateFlow<Long?>(null)

    /** The id of the song. It waits here until the songs of the phone can be read. */
    val wanted: StateFlow<Long?> = _wanted

    fun take(intent: Intent) {
        if (intent.action != ACTION) return
        // From the recent apps comes the one that opened the game back then
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        _wanted.value = intent.data?.let(::idOf) ?: NONE
    }

    fun onTaken() {
        _wanted.value = null
    }

    /** Only of the songs that Android knows of: nothing else is opened for another app. */
    private fun idOf(uri: Uri): Long? {
        val path = uri.pathSegments
        if (uri.scheme != "content" || uri.authority != MediaStore.AUTHORITY || path.size != 4 || path[1] != "audio" || path[2] != "media") return null
        return path[3].toLongOrNull()
    }

    private companion object {
        /** XpiderMetal knows it too: it can't change. */
        const val ACTION = "com.jehutyx.apps.trvehero.action.PLAY_SONG"

        /** Of no song. */
        const val NONE = -1L
    }
}
