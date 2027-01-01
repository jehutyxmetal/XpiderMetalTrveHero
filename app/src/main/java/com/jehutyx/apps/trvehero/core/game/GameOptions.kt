package com.jehutyx.apps.trvehero.core.game

/** What the buttons of the game, and its notes, look like. */
enum class TapShape { BAR, ROUND, SQUARE, DIAMOND }

/** @property heightDp of a [TapShape.BAR]. The others are as wide as they fit */
enum class TapSize(val heightDp: Int) { NORMAL(32), LARGE(60), HUGE(92) }

/** Where a finger counts. */
enum class TapArea {
    /** Anywhere over its button, from the top of the neck. */
    LANE,

    /** Only on the button, or very near. Touching somewhere else is not a mistake. */
    BUTTON
}

/** How the phone is held. */
enum class Hold { AUTO, UPRIGHT, LYING }

/** How much there is on the stage. The less, the easier for the phone. */
enum class StageQuality { LOW, MEDIUM, HIGH }

/** How full its bar has to be for the fury to begin. @property part from 0 to 1 */
enum class FuryStart(val part: Float) { HALF(0.5f), FULL(1f) }

/** What a note looks like. */
enum class NoteStyle {
    /** Its [TapShape], with the figure of its lane inside. */
    OUTLINED,

    /** The figure itself. */
    FIGURES
}

/** How the user likes to play, and what. [breaksNotes] is whether the ones that are touched fall to pieces, and
 * [movesStage] whether the stage sways, shakes and has lights that beat. With [startsFury] the fury begins by itself as
 * soon as it can, which [furyStart] says, and [hasRooster] is whether the rooster comes out then.
 *
 * Without [hasSounds] only the song is heard. With it, each kind has its own: [counts] before the song, the [crowdSounds],
 * the rooster if it [crows], whether the song [dips] after a mistake, and whether it [vibrates] with a finger that moves.
 *
 * In the battles of the story, [battlesToTheBeat] is whether blows are touched to the beat, and [battleMusic] whether they
 * have music.
 *
 * [endsSong] is whether a song alone ends when the crowd has had enough, and [endsGig] the same in a concert. */
data class GameOptions(
    val instrument: Instrument = Instrument.GUITAR,
    val shape: TapShape = TapShape.BAR,
    val size: TapSize = TapSize.LARGE,
    val area: TapArea = TapArea.LANE,
    val breaksNotes: Boolean = true,
    val hold: Hold = Hold.AUTO,
    val quality: StageQuality = StageQuality.MEDIUM,
    val movesStage: Boolean = true,
    val startsFury: Boolean = false,
    val furyStart: FuryStart = FuryStart.FULL,
    val hasRooster: Boolean = true,
    val notes: NoteStyle = NoteStyle.OUTLINED,
    val hasSounds: Boolean = true,
    val counts: Boolean = true,
    val crowdSounds: Boolean = true,
    val crows: Boolean = true,
    val dips: Boolean = true,
    val endsSong: Boolean = false,
    val endsGig: Boolean = true,
    val frets: Frets = Frets.AUTO,
    val vibrates: Boolean = true,
    val style: PlayStyle = PlayStyle.TAPS,
    val battlesToTheBeat: Boolean = true,
    val battleMusic: Boolean = true
) {
    val dipsSong: Boolean get() = hasSounds && dips
    val hearsBattleMusic: Boolean get() = hasSounds && battleMusic
    val vibratesSong: Boolean get() = hasSounds && vibrates

    fun hears(sound: GameSound): Boolean = hasSounds && when (sound) {
        GameSound.COUNT, GameSound.GO -> counts
        GameSound.CROW -> crows && hasRooster
        GameSound.BOO, GameSound.CHEER -> crowdSounds
        // The editor has its own button for it
        GameSound.TICK, GameSound.BLOW, GameSound.PARRY -> true
    }
}
