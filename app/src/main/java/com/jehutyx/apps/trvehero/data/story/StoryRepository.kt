package com.jehutyx.apps.trvehero.data.story

import android.content.Context
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.story.Chapter
import com.jehutyx.apps.trvehero.core.story.Script
import com.jehutyx.apps.trvehero.core.story.ScriptReader
import com.jehutyx.apps.trvehero.core.story.StoryPlace
import com.jehutyx.apps.trvehero.core.story.StoryProgress
import com.jehutyx.apps.trvehero.data.db.StoryDao
import com.jehutyx.apps.trvehero.data.db.StoryEntity
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import com.jehutyx.apps.trvehero.data.prefs.Languages
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The story of a band, in the language of the game. */
data class BandStory(val bandId: Int, val script: Script, val progress: StoryProgress) {
    fun due(stars: Map<Gig, Int>): Chapter? = progress.due(script, stars)

    fun before(gig: Gig): Chapter? = progress.before(script, gig)
}

@Singleton
class StoryRepository @Inject constructor(@ApplicationContext private val context: Context, private val dao: StoryDao, private val settings: GameSettingsRepository) {
    @Volatile
    private var read: Pair<String, Script>? = null
    private val saving = Mutex()

    /** Of the band that is played now. Null if it only gives concerts. */
    val current: Flow<BandStory?> = dao.observe().distinctUntilChanged().map { row -> row?.let { BandStory(it.bandId, script(), it.toProgress()) } }

    /** In the order in which they are asked for, also if the screen is left at once. */
    suspend fun save(bandId: Int, progress: StoryProgress) = withContext(NonCancellable) {
        saving.withLock {
            val place = progress.place
            dao.put(StoryEntity(bandId, place?.chapter.orEmpty(), place?.scene.orEmpty(), place?.line ?: 0, progress.doneText, progress.endingsText))
            keepBeaten(listOf(progress))
        }
    }

    /** The bosses that any band has ever beaten. */
    val beaten: Flow<Set<Boss>> = combine(settings.beaten, dao.observeAll()) { names, rows ->
        val script = script()
        Boss.entries.filterTo(HashSet()) { it.name in names } + rows.flatMap { it.toProgress().beaten(script) }
    }.distinctUntilChanged()

    /** For them to be known also when their band is not here any more. */
    suspend fun keepBeaten() = keepBeaten(dao.observeAll().first().map { it.toProgress() })

    private suspend fun keepBeaten(lived: List<StoryProgress>) {
        val script = script()
        settings.addBeaten(lived.flatMapTo(HashSet()) { progress -> progress.beaten(script).map { it.name } })
    }

    /** In the language that the game has now. */
    suspend fun script(): Script {
        val file = Languages.dressed(context).getString(R.string.story_file)
        read?.let { if (it.first == file) return it.second }
        return withContext(Dispatchers.IO) { ScriptReader.read(context.assets.open(file).bufferedReader().use { it.readText() }).script }.also { read = file to it }
    }

    private fun StoryEntity.toProgress() = StoryProgress.of(StoryPlace(chapter, scene, line).takeIf { scene.isNotEmpty() }, done, endings)
}
