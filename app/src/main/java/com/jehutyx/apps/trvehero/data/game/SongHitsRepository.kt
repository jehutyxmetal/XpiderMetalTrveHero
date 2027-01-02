package com.jehutyx.apps.trvehero.data.game

import android.content.Context
import android.net.Uri
import com.jehutyx.apps.trvehero.core.game.BassFinder
import com.jehutyx.apps.trvehero.core.game.DrumFinder
import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.HitFinder
import com.jehutyx.apps.trvehero.core.game.RhythmName
import com.jehutyx.apps.trvehero.core.game.SongHits
import com.jehutyx.apps.trvehero.core.game.WaveFinder
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.data.audio.PcmDecoder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

/** Finds the hits of the songs of the phone, and keeps them: each song is only measured once. */
@Singleton
class SongHitsRepository @Inject constructor(@ApplicationContext private val context: Context) {
    /** Not in the cache, which Android empties when it needs room. */
    private val folder = File(context.filesDir, "rhythms")

    /** One song at a time. */
    private val worker = Dispatchers.IO.limitedParallelism(1)

    /**
     * Null if the song can't be read.
     *
     * @param onProgress from 0 to 1, in another thread
     */
    suspend fun hitsOf(track: Track, onProgress: (Float) -> Unit = {}): SongHits? {
        val name = withContext(Dispatchers.IO) { nameOf(track) } ?: return null
        // What is known doesn't wait for a song that is being measured
        withContext(Dispatchers.IO) { saved(name) }?.let { return it }
        return withContext(worker) {
            // It may have been the one that was being measured
            saved(name)?.let { return@withContext it }
            val hits = try {
                find(track, onProgress)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                return@withContext null
            }
            save(name, hits)
            hits
        }
    }

    /** Those of this version of the game. */
    suspend fun files(): List<File> = withContext(Dispatchers.IO) {
        folder.listFiles().orEmpty().filter { file -> RhythmName.of(file.name) != null && file.inputStream().use(SongHits::isCurrent) }.sortedBy { it.name }
    }

    private fun nameOf(track: Track): RhythmName? = try {
        context.contentResolver.openFileDescriptor(Uri.parse(track.contentUri), "r")?.use { file -> FileInputStream(file.fileDescriptor).use { RhythmName.of(it.channel) } }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }

    private fun saved(name: RhythmName): SongHits? = try {
        File(folder, "$name").takeIf { it.exists() }?.inputStream()?.use(SongHits::read)
    } catch (_: IOException) {
        null
    }

    /** Returns false if there is no room: the song is only measured again. */
    fun save(name: RhythmName, hits: SongHits): Boolean = try {
        folder.mkdirs()
        val unfinished = File.createTempFile("rhythm", null, folder)
        try {
            unfinished.outputStream().use(hits::write)
            unfinished.renameTo(File(folder, "$name"))
        } finally {
            unfinished.delete()
        }
    } catch (_: IOException) {
        false
    }

    private suspend fun find(track: Track, onProgress: (Float) -> Unit): SongHits =
        PcmDecoder(context, Uri.parse(track.contentUri)).use { decoder ->
            val durationMs = decoder.durationMs.takeIf { it > 0L } ?: track.durationMs
            var finder: HitFinder? = null
            var drums: DrumFinder? = null
            var wave: WaveFinder? = null
            var bass: BassFinder? = null
            var mono = FloatArray(0)
            // What is different at each side
            var side = FloatArray(0)
            var difference = 0f
            var joined = 1
            var sum = 0f
            var summed = 0
            while (true) {
                coroutineContext.ensureActive()
                val piece = decoder.read() ?: break
                val channels = decoder.channels
                val current = finder ?: run {
                    // High resolution files are brought near 48 kHz, so that every window lasts about the same
                    joined = (decoder.sampleRate / 48_000f).roundToInt().coerceAtLeast(1)
                    val rate = decoder.sampleRate.toFloat() / joined
                    drums = DrumFinder(rate, piece.timeUs / 1000f)
                    wave = WaveFinder(rate, piece.timeUs / 1000f)
                    bass = BassFinder(rate, piece.timeUs / 1000f)
                    HitFinder(rate, piece.timeUs / 1000f).also { finder = it }
                }
                val samples = piece.count / channels
                if (mono.size < samples) {
                    mono = FloatArray(samples)
                    side = FloatArray(samples)
                }
                var size = 0
                for (sample in 0 until samples) {
                    for (channel in 0 until channels) sum += piece.samples[sample * channels + channel]
                    if (channels >= 2) difference += piece.samples[sample * channels] - piece.samples[sample * channels + 1]
                    if (++summed == joined) {
                        side[size] = difference / (joined * 2)
                        mono[size++] = sum / (joined * channels)
                        difference = 0f
                        sum = 0f
                        summed = 0
                    }
                }
                current.add(mono, size)
                wave?.add(mono, size)
                bass?.add(mono, size)
                drums?.add(mono, size, side.takeIf { channels >= 2 })
                if (durationMs > 0L) onProgress((piece.timeUs / 1000f / durationMs).coerceIn(0f, 1f))
            }
            val hits = finder?.finish() ?: throw IOException("No sound")
            coroutineContext.ensureActive()
            val struck = drums?.finish().orEmpty()
            SongHits(track.durationMs, hits, struck, finder?.beats.orEmpty(), wave?.finish() ?: ByteArray(0), bass?.finish(struck[Drum.KICK].orEmpty()).orEmpty())
        }
}
