package com.jehutyx.apps.trvehero.core.model

/** A song of the phone. */
data class Track(
    /** The one of MediaStore. */
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: String,
    val albumArtUri: String,
    /** As it is written in the file. Empty if it is not. */
    val genre: String = "",
    /** Where its file is: the storage, and then each folder. */
    val folder: String = ""
)
