package com.jehutyx.apps.trvehero.data.prefs

import android.content.Context
import androidx.compose.foundation.layout.size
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

    private companion object {
        val DELAY = intPreferencesKey("delay_ms")
        val DELAY_BLUETOOTH = intPreferencesKey("delay_bluetooth_ms")
        val INSTRUMENT = stringPreferencesKey("instrument")
        val TAP_SHAPE = stringPreferencesKey("tap_shape")
        val TAP_SIZE = stringPreferencesKey("tap_size")
        val TAP_AREA = stringPreferencesKey("tap_area")
        val BREAKS_NOTES = booleanPreferencesKey("breaks_notes")
        val HOLD = stringPreferencesKey("hold")
        val QUALITY = stringPreferencesKey("stage_quality")
        val MOVES_STAGE = booleanPreferencesKey("moves_stage")
        val STARTS_FURY = booleanPreferencesKey("starts_fury")
        val FURY_START = stringPreferencesKey("fury_start")
        val HAS_ROOSTER = booleanPreferencesKey("has_rooster")
        val NOTES = stringPreferencesKey("note_style")
        val HAS_SOUNDS = booleanPreferencesKey("has_sounds")
        val COUNTS = booleanPreferencesKey("sound_count")
        val CROWD_SOUNDS = booleanPreferencesKey("sound_crowd")
        val CROWS = booleanPreferencesKey("sound_crow")
        val DIPS = booleanPreferencesKey("sound_dip")
        val ENDS_SONG = booleanPreferencesKey("ends_song")
        val ENDS_GIG = booleanPreferencesKey("ends_gig")
        val FRETS = stringPreferencesKey("frets")
        val STYLE = stringPreferencesKey("play_style")
        val BATTLE_BEAT = booleanPreferencesKey("battle_beat")
        val BATTLE_MUSIC = booleanPreferencesKey("battle_music")
        val VIBRATES = booleanPreferencesKey("sound_vibrato")
        val RECENT = stringPreferencesKey("recent_songs")
        val FOLDERS = stringSetPreferencesKey("music_folders")
        const val MAX_RECENT = 60
    }
}
