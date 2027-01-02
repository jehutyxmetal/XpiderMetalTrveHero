package com.jehutyx.apps.trvehero.data.career

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.URL
import java.net.URLEncoder
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.HttpsURLConnection
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

/** @property credit who made it and how it can be used, which has to be told */
data class FoundImage(val id: String, val title: String, val credit: String, val smallUrl: String)

sealed interface ImageSearch {
    data class Found(val images: List<FoundImage>) : ImageSearch

    /** Openverse gives only a few searches a day to who has no account. */
    data object TooMany : ImageSearch
    data object NoAnswer : ImageSearch
}

/**
 * The picture of the band: a copy that is only of the game. It can come from Openverse, which has free pictures, and that is
 * the only thing in the whole game that uses the internet: what is written to search is sent there, and only then.
 */
@Singleton
class BandImages @Inject constructor(@ApplicationContext private val context: Context) {
    private val folder = folderOf(context)

    /** The name of the file, for the band. Null if [picture] can't be read. */
    suspend fun keep(picture: Uri): String? = keep { ImageDecoder.createSource(context.contentResolver, picture) }

    suspend fun keep(found: FoundImage): String? = keep { ImageDecoder.createSource(ByteBuffer.wrap(read(found.smallUrl, LARGEST_FILE))) }

    /** Only the middle, as a square. */
    private suspend fun keep(source: () -> ImageDecoder.Source): String? = orNull {
        val image = ImageDecoder.decodeBitmap(source()) { decoder, info, _ ->
            val scale = SIDE / minOf(info.size.width, info.size.height).toFloat()
            val width = max(SIDE, (info.size.width * scale).roundToInt())
            val height = max(SIDE, (info.size.height * scale).roundToInt())
            decoder.setTargetSize(width, height)
            decoder.crop = Rect((width - SIDE) / 2, (height - SIDE) / 2, (width + SIDE) / 2, (height + SIDE) / 2)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        folder.mkdirs()
        val file = File(folder, "${System.currentTimeMillis()}.png")
        file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        file.name
    }

    fun files(): List<File> = folder.listFiles().orEmpty().filter { it.extension == "png" }

    /** One of a backup, if it is not here. */
    fun restore(name: String, picture: ByteArray) {
        folder.mkdirs()
        File(folder, name).let { if (!it.exists()) it.writeBytes(picture) }
    }

    /** Deletes the ones that no band uses. */
    suspend fun keepOnly(names: Set<String>) = withContext(Dispatchers.IO) { folder.listFiles().orEmpty().filter { it.name !in names }.forEach(File::delete) }

    suspend fun search(words: String): ImageSearch = withContext(Dispatchers.IO) {
        try {
            // Only the ones that can be changed, since they are cut
            val answer = read("$SEARCH?q=${URLEncoder.encode(words, "UTF-8")}&page_size=$MOST&license_type=modification", LARGEST_FILE)
            val rows = JSONObject(answer.decodeToString()).getJSONArray("results")
            ImageSearch.Found((0 until rows.length()).map(rows::getJSONObject).mapNotNull { row ->
                val url = row.optString("thumbnail").takeIf { it.startsWith(HOST) } ?: return@mapNotNull null
                val title = row.optString("title").ifBlank { words }
                val author = row.optString("creator").takeIf { it.isNotBlank() && it != "null" }
                val license = "CC ${row.optString("license").uppercase()} ${row.optString("license_version")}".trim()
                FoundImage(row.getString("id"), title, listOfNotNull(title, author, license).joinToString(" · "), url)
            })
        } catch (_: TooManyException) {
            ImageSearch.TooMany
        } catch (_: IOException) {
            ImageSearch.NoAnswer
        } catch (_: JSONException) {
            ImageSearch.NoAnswer
        }
    }

    private class TooManyException : IOException()

    /** Says only that it is this game. */
    private fun read(url: String, most: Int): ByteArray {
        val connection = URL(url).openConnection() as HttpsURLConnection
        connection.connectTimeout = WAIT_MS
        connection.readTimeout = WAIT_MS
        connection.setRequestProperty("User-Agent", "TrveHero")
        try {
            if (connection.responseCode == TOO_MANY) throw TooManyException()
            if (connection.responseCode != HttpsURLConnection.HTTP_OK) throw IOException("${connection.responseCode}")
            return connection.inputStream.use { input ->
                val bytes = input.readNBytesOf(most + 1)
                if (bytes.size > most) throw IOException("Too long")
                bytes
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun InputStream.readNBytesOf(most: Int): ByteArray {
        val all = ByteArrayOutputStream()
        val piece = ByteArray(16_384)
        while (all.size() < most) {
            val count = read(piece)
            if (count < 0) break
            all.write(piece, 0, count)
        }
        return all.toByteArray()
    }

    private suspend fun <T> orNull(work: () -> T): T? = withContext(Dispatchers.IO) {
        try {
            work()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // Other apps give the pictures, and anything can go wrong in them
            null
        }
    }

    companion object {
        fun folderOf(context: Context) = File(context.filesDir, "band")

        private const val HOST = "https://api.openverse.org/"
        private const val SEARCH = "${HOST}v1/images/"

        /** The most that is given without an account. */
        private const val MOST = 20
        private const val SIDE = 512
        private const val WAIT_MS = 15_000
        private const val TOO_MANY = 429
        private const val LARGEST_FILE = 8_000_000
    }
}
