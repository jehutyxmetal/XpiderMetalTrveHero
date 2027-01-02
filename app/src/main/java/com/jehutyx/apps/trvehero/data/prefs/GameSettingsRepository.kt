package com.jehutyx.apps.trvehero.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jehutyx.apps.trvehero.core.game.Frets
import com.jehutyx.apps.trvehero.core.game.FuryStart
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.Hold
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.NoteStyle
import com.jehutyx.apps.trvehero.core.game.PlayStyle
import com.jehutyx.apps.trvehero.core.game.Row
import com.jehutyx.apps.trvehero.core.game.SavedGame
import com.jehutyx.apps.trvehero.core.game.StageQuality
import com.jehutyx.apps.trvehero.core.game.TapArea
import com.jehutyx.apps.trvehero.core.game.TapShape
import com.jehutyx.apps.trvehero.core.game.TapSize
import com.jehutyx.apps.trvehero.core.library.FolderRules
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settings by preferencesDataStore("game_settings")

@Singleton
class GameSettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {

    /** How much later the song is heard than the phone says. Bluetooth has its own. */
    fun delayMs(isBluetooth: Boolean): Flow<Int> =
        context.settings.data.map { it[delayKey(isBluetooth)] ?: 0 }.distinctUntilChanged()

    suspend fun setDelayMs(isBluetooth: Boolean, delayMs: Int) {
        context.settings.edit { it[delayKey(isBluetooth)] = delayMs }
    }

    private fun delayKey(isBluetooth: Boolean) = if (isBluetooth) DELAY_BLUETOOTH else DELAY

    val options: Flow<GameOptions> = context.settings.data.map { prefs ->
        val usual = GameOptions()
        GameOptions(
            instrument = Instrument.entries.find { it.name == prefs[INSTRUMENT] } ?: usual.instrument,
            shape = TapShape.entries.find { it.name == prefs[TAP_SHAPE] } ?: usual.shape,
            size = TapSize.entries.find { it.name == prefs[TAP_SIZE] } ?: usual.size,
            area = TapArea.entries.find { it.name == prefs[TAP_AREA] } ?: usual.area,
            breaksNotes = prefs[BREAKS_NOTES] ?: usual.breaksNotes,
            hold = Hold.entries.find { it.name == prefs[HOLD] } ?: usual.hold,
            quality = StageQuality.entries.find { it.name == prefs[QUALITY] } ?: usual.quality,
            movesStage = prefs[MOVES_STAGE] ?: usual.movesStage,
            startsFury = prefs[STARTS_FURY] ?: usual.startsFury,
            furyStart = FuryStart.entries.find { it.name == prefs[FURY_START] } ?: usual.furyStart,
            hasRooster = prefs[HAS_ROOSTER] ?: usual.hasRooster,
            notes = NoteStyle.entries.find { it.name == prefs[NOTES] } ?: usual.notes,
            hasSounds = prefs[HAS_SOUNDS] ?: usual.hasSounds,
            counts = prefs[COUNTS] ?: usual.counts,
            crowdSounds = prefs[CROWD_SOUNDS] ?: usual.crowdSounds,
            crows = prefs[CROWS] ?: usual.crows,
            dips = prefs[DIPS] ?: usual.dips,
            endsSong = prefs[ENDS_SONG] ?: usual.endsSong,
            endsGig = prefs[ENDS_GIG] ?: usual.endsGig,
            frets = Frets.entries.find { it.name == prefs[FRETS] } ?: usual.frets,
            vibrates = prefs[VIBRATES] ?: usual.vibrates,
            style = PlayStyle.entries.find { it.name == prefs[STYLE] } ?: usual.style,
            battlesToTheBeat = prefs[BATTLE_BEAT] ?: usual.battlesToTheBeat,
            battleMusic = prefs[BATTLE_MUSIC] ?: usual.battleMusic
        )
    }.distinctUntilChanged()

    suspend fun setOptions(options: GameOptions) {
        context.settings.edit {
            it[INSTRUMENT] = options.instrument.name
            it[TAP_SHAPE] = options.shape.name
            it[TAP_SIZE] = options.size.name
            it[TAP_AREA] = options.area.name
            it[BREAKS_NOTES] = options.breaksNotes
            it[HOLD] = options.hold.name
            it[QUALITY] = options.quality.name
            it[MOVES_STAGE] = options.movesStage
            it[STARTS_FURY] = options.startsFury
            it[FURY_START] = options.furyStart.name
            it[HAS_ROOSTER] = options.hasRooster
            it[NOTES] = options.notes.name
            it[HAS_SOUNDS] = options.hasSounds
            it[COUNTS] = options.counts
            it[CROWD_SOUNDS] = options.crowdSounds
            it[CROWS] = options.crows
            it[DIPS] = options.dips
            it[ENDS_SONG] = options.endsSong
            it[ENDS_GIG] = options.endsGig
            it[FRETS] = options.frets.name
            it[VIBRATES] = options.vibrates
            it[STYLE] = options.style.name
            it[BATTLE_BEAT] = options.battlesToTheBeat
            it[BATTLE_MUSIC] = options.battleMusic
        }
    }

    /** The folders that the songs of the game come from. */
    val folders: Flow<FolderRules> = context.settings.data.map { FolderRules.of(it[FOLDERS].orEmpty()) }.distinctUntilChanged()

    suspend fun changeFolders(how: (FolderRules) -> FolderRules) {
        context.settings.edit { it[FOLDERS] = how(FolderRules.of(it[FOLDERS].orEmpty())).texts }
    }

    /** The ids of the songs that were played, the last one first. */
    val recent: Flow<List<Long>> = context.settings.data.map { it.recent() }.distinctUntilChanged()

    suspend fun addRecent(trackId: Long) {
        context.settings.edit { it[RECENT] = (listOf(trackId) + it.recent()).distinct().take(MAX_RECENT).joinToString(",") }
    }

    private fun Preferences.recent(): List<Long> = this[RECENT]?.split(',')?.mapNotNull(String::toLongOrNull).orEmpty()

    /** The names of the bosses that were ever beaten, also by a band that is not here any more. */
    val beaten: Flow<Set<String>> = context.settings.data.map { it[BEATEN].orEmpty() }.distinctUntilChanged()

    suspend fun addBeaten(names: Set<String>) {
        if (!beaten.first().containsAll(names)) context.settings.edit { it[BEATEN] = it[BEATEN].orEmpty() + names }
    }

    /** All of them as text, for the backup. */
    suspend fun saved(): Row = context.settings.data.first().asMap().entries.filter { it.key.name in kept }.associate { (key, value) -> key.name to if (value is Set<*>) value.joinToString("\n") else "$value" }

    /** Changes the ones that [saved] has. The songs that were played here stay before those, and no boss is forgotten. */
    suspend fun restore(saved: Row) {
        context.settings.edit { prefs ->
            val recent = prefs.recent()
            val beaten = prefs[BEATEN].orEmpty()
            for ((name, value) in saved) kept[name]?.invoke(prefs, value)
            prefs[RECENT] = (recent + prefs.recent()).distinct().take(MAX_RECENT).joinToString(",")
            prefs[BEATEN] = prefs[BEATEN].orEmpty() + beaten
        }
    }

    private companion object {
        /** How each setting is put back from its text, by its name. All of them are made here, for the backup to have them all. */
        val kept = HashMap<String, (MutablePreferences, String) -> Unit>()

        fun number(name: String) = intPreferencesKey(name).also { key -> kept[name] = { prefs, text -> text.toIntOrNull()?.let { prefs[key] = it } } }
        fun switch(name: String) = booleanPreferencesKey(name).also { key -> kept[name] = { prefs, text -> text.toBooleanStrictOrNull()?.let { prefs[key] = it } } }
        fun text(name: String) = stringPreferencesKey(name).also { key -> kept[name] = { prefs, text -> prefs[key] = text } }
        fun texts(name: String) = stringSetPreferencesKey(name).also { key -> kept[name] = { prefs, text -> prefs[key] = text.lines().filterTo(HashSet()) { it.isNotEmpty() } } }

        val DELAY = number("delay_ms")
        val DELAY_BLUETOOTH = number("delay_bluetooth_ms")
        val INSTRUMENT = text("instrument")
        val TAP_SHAPE = text("tap_shape")
        val TAP_SIZE = text("tap_size")
        val TAP_AREA = text("tap_area")
        val BREAKS_NOTES = switch("breaks_notes")
        val HOLD = text("hold")
        val QUALITY = text("stage_quality")
        val MOVES_STAGE = switch("moves_stage")
        val STARTS_FURY = switch("starts_fury")
        val FURY_START = text("fury_start")
        val HAS_ROOSTER = switch("has_rooster")
        val NOTES = text("note_style")
        val HAS_SOUNDS = switch("has_sounds")
        val COUNTS = switch("sound_count")
        val CROWD_SOUNDS = switch("sound_crowd")
        val CROWS = switch("sound_crow")
        val DIPS = switch("sound_dip")
        val ENDS_SONG = switch("ends_song")
        val ENDS_GIG = switch("ends_gig")
        val FRETS = text("frets")
        val STYLE = text("play_style")
        val BATTLE_BEAT = switch("battle_beat")
        val BATTLE_MUSIC = switch("battle_music")
        val VIBRATES = switch("sound_vibrato")
        val RECENT = text(SavedGame.RECENT)
        val FOLDERS = texts("music_folders")
        val BEATEN = texts("beaten_bosses")
        const val MAX_RECENT = 60
    }
}
