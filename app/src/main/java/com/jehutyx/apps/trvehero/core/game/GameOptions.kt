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

/** What the game is drawn with. */
enum class ArtStyle {
    /** Threads of yarn in bright colors. */
    HUICHOL,

    /** Black, white and red. */
    NOTHING
}

/** What a note looks like with [ArtStyle.HUICHOL]. */
enum class NoteStyle {
    /** Its [TapShape], with the figure of its lane inside. */
    OUTLINED,

    /** The figure itself. */
    FIGURES
}

/** How the user likes to play, and what. [breaksNotes] is whether the ones that are touched fall to pieces, and
 * [movesStage] whether the stage sways, shakes and has lights that beat. With [startsFury] the fury begins by itself as
 * soon as it can. */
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
    val art: ArtStyle = ArtStyle.HUICHOL,
    val notes: NoteStyle = NoteStyle.OUTLINED
)
