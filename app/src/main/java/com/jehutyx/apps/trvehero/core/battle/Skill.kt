package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Tool
import com.jehutyx.apps.trvehero.core.career.Venue

/**
 * What can be done with each instrument: three for each one, in the order in which they are learned. They cost no energy, but each one
 * rests for a while. They use the attack, and have no element unless what is played is full of one.
 *
 * @property blast what flies where it lands
 * @property isBlow whether it hits, and can be touched to the beat
 */
enum class Skill(val tool: Tool, val reach: Reach, val blast: Blast, val isBlow: Boolean = true) {
    /** A strong blow. */
    RIFF(Tool.GUITAR, Reach.RIVAL, Blast.SOUND),

    /** A light blow, and it hurts less for a while. */
    MUTE(Tool.GUITAR, Reach.RIVAL, Blast.SOUND),

    /** Five blows in a row. */
    SOLO(Tool.GUITAR, Reach.RIVAL, Blast.SPARKS),

    /** It is critical very often. */
    BOW(Tool.VIOLIN, Reach.RIVAL, Blast.SLASH),

    /** It leaves who it hits for the end. */
    TREMOLO(Tool.VIOLIN, Reach.RIVAL, Blast.SOUND),

    /** Hits all, and heals who plays. */
    DANCE(Tool.VIOLIN, Reach.RIVALS, Blast.SLASH),

    /** Light blows for all. */
    STRINGS(Tool.HARP, Reach.RIVALS, Blast.LIGHT),

    /** One sleeps for a turn. */
    LULLABY(Tool.HARP, Reach.RIVAL, Blast.SOUND, isBlow = false),

    /** Heals all the band. */
    ARPEGGIO(Tool.HARP, Reach.BAND, Blast.LIGHT, isBlow = false),

    /** All hurts it more for a while. */
    SLAP(Tool.BASS, Reach.RIVAL, Blast.SOUND),

    /** All the band is hurt less. */
    LINE(Tool.BASS, Reach.BAND, Blast.SOUND, isBlow = false),

    /** Hits all, and all hurts them more. */
    DEPTHS(Tool.BASS, Reach.RIVALS, Blast.SOUND),

    /** It leaves who it hits for the end. */
    BELLOWS(Tool.ACCORDION, Reach.RIVAL, Blast.WIND),

    /** The band acts before anybody in the next round. */
    REDOVA(Tool.ACCORDION, Reach.BAND, Blast.SOUND, isBlow = false),

    /** Two blows for each rival. */
    STOMP(Tool.ACCORDION, Reach.RIVALS, Blast.STONES),

    /** A strong blow, and it hurts less for a while. */
    DIRGE(Tool.ORGAN, Reach.RIVAL, Blast.SMOKE),

    /** The band is healed little by little. */
    CHORALE(Tool.ORGAN, Reach.BAND, Blast.LIGHT, isBlow = false),

    /** The strongest one for all. */
    TOCCATA(Tool.ORGAN, Reach.RIVALS, Blast.LIGHTNING),

    /** Two fast blows. */
    BREEZE(Tool.FLUTE, Reach.RIVAL, Blast.WIND),

    /** One hits another. Who is alone hurts less. */
    HYPNOSIS(Tool.FLUTE, Reach.RIVAL, Blast.SOUND, isBlow = false),

    /** Heals the band and gives it energy. */
    SONG(Tool.FLUTE, Reach.BAND, Blast.WIND, isBlow = false),

    /** It may leave it without its turn. */
    BLARE(Tool.TRUMPET, Reach.RIVAL, Blast.SOUND),

    /** The blows of the band are stronger. */
    CHARGE(Tool.TRUMPET, Reach.BAND, Blast.SPARKS, isBlow = false),

    /** Hits all, and the blows of the band are critical more often. */
    FANFARE(Tool.TRUMPET, Reach.RIVALS, Blast.SOUND),

    /** Three blows. */
    DOUBLE_KICK(Tool.DRUMS, Reach.RIVAL, Blast.STONES),

    /** The next blow of each one is critical. */
    ROLL(Tool.DRUMS, Reach.BAND, Blast.SPARKS, isBlow = false),

    /** Many blows, among all. */
    BLAST_BEAT(Tool.DRUMS, Reach.RIVALS, Blast.SPARKS),

    /** It bounces on another one. */
    BUCKET(Tool.CANS, Reach.RIVAL, Blast.SPARKS),

    /** They all go for who plays, who is hurt less. */
    RACKET(Tool.CANS, Reach.SELF, Blast.SOUND, isBlow = false),

    /** Hits all, and may leave them without their turn. */
    CRASH(Tool.CANS, Reach.RIVALS, Blast.STONES),

    /** Stronger for who is already in trouble. */
    MALLET(Tool.XYLOPHONE, Reach.RIVAL, Blast.SPARKS),

    /** The skills of the others stop resting. */
    BELLS(Tool.XYLOPHONE, Reach.BAND, Blast.LIGHT, isBlow = false),

    /** Six blows, by chance. */
    BONE_DANCE(Tool.XYLOPHONE, Reach.RIVALS, Blast.STONES),

    /** Hits all, and they hurt less. */
    GROWL(Tool.MICROPHONE, Reach.RIVALS, Blast.SOUND),

    /** The people sing: some life and energy for the band. */
    CHOIR(Tool.MICROPHONE, Reach.BAND, Blast.LIGHT, isBlow = false),

    /** All the band hits at once. */
    WALL_OF_DEATH(Tool.MICROPHONE, Reach.RIVAL, Blast.STONES);

    /** Which one of its instrument it is. */
    val step: Int get() = ordinal - entries.first { it.tool == tool }.ordinal

    /** How many rounds it rests after the one when it is used. */
    val rest: Int get() = 2 + step

    companion object {
        const val EACH = 3

        fun of(tool: Tool): List<Skill> = entries.filter { it.tool == tool }

        /** Who learns another one in each place, once its concerts were played. */
        private val lessons: Map<Venue, List<Post>> = mapOf(
            Venue.GARAGE to listOf(Post.GUITARIST, Post.DRUMMER, Post.SINGER),
            Venue.BAR to listOf(Post.BASSIST, Post.WINDS, Post.GUITARIST),
            Venue.CLUB to listOf(Post.DRUMMER, Post.SINGER, Post.BASSIST),
            Venue.THEATER to listOf(Post.WINDS, Post.GUITARIST, Post.DRUMMER),
            Venue.ARENA to listOf(Post.SINGER, Post.BASSIST, Post.WINDS)
        )

        /** Where somebody learns the one of that [step]. */
        fun placeOf(post: Post, step: Int): Venue = lessons.entries.filter { post in it.value }[step].key

        /** @param played the places with all their concerts played */
        fun learned(played: Set<Venue>, post: Post, tool: Tool): List<Skill> = of(tool).filter { placeOf(post, it.step) in played }

        /** @param stars of each concert */
        fun placesPlayed(stars: Map<Gig, Int>): Set<Venue> = Venue.entries.filterTo(HashSet()) { venue -> Gig.all.filter { it.venue == venue }.all { (stars[it] ?: 0) > 0 } }
    }
}
