package com.jehutyx.apps.trvehero.core.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** The sounds of the game itself, made here so that no recording is needed. */
enum class GameSound {
    /** Each number before the song. */
    COUNT,

    /** The song begins. */
    GO,

    /** A note goes by, in the editor. */
    TICK,

    /** The rooster, when the fury begins. */
    CROW,

    /** The song was left before its end. */
    BOO,

    /** The song was played to its end. */
    CHEER,

    /** A blow lands, in a battle. */
    BLOW,

    /** And a critical one, or what is as strong. */
    CRITICAL,

    /** One of several blows was stopped. */
    CLANG,

    /** All of it was, just in time, and it goes back. */
    PARRY,

    /** The magic of each element. */
    FIRE, WATER, EARTH, AIR, SACRED,

    /** A boss comes from the sky. */
    SUMMON,

    /** A bone creaks until it goes back to its place. */
    BONES,

    /** The cards go round in their wheel. It is heard again and again until it stops. */
    ROULETTE,

    /** It stopped, and a card comes out. */
    TAROT,

    /** Somebody comes to look where nobody called them. */
    GOSSIP,

    /** A boss gathers all that it has, and then all of it bursts. */
    WRATH, DOOM,

    /** The skills of each kind of instrument. */
    SHRED, RUMBLE, BRASS, DRUMS, GROWL,

    /** The tune of the band when it wins a battle. */
    VICTORY;

    /** Whether it is only heard in the battles of the story. */
    val isOfBattle: Boolean get() = this >= BLOW

    /** One channel of [RATE] samples a second. */
    fun samples(): ShortArray = toSamples(
        when (this) {
            COUNT -> beep(880f, 0.16f)
            GO -> beep(1_320f, 0.34f)
            TICK -> beep(1_760f, 0.045f)
            CROW -> crow()
            BOO -> boo()
            CHEER -> cheer()
            BLOW -> BattleSounds.blow()
            CRITICAL -> BattleSounds.critical()
            CLANG -> BattleSounds.clang()
            PARRY -> BattleSounds.parry()
            FIRE -> BattleSounds.fire()
            WATER -> BattleSounds.water()
            EARTH -> BattleSounds.earth()
            AIR -> BattleSounds.air()
            SACRED -> BattleSounds.sacred()
            SUMMON -> BattleSounds.summon()
            BONES -> BattleSounds.bones()
            ROULETTE -> BattleSounds.roulette()
            TAROT -> BattleSounds.tarot()
            SHRED -> BattleSounds.shred()
            RUMBLE -> BattleSounds.rumble()
            BRASS -> BattleSounds.brass()
            DRUMS -> BattleSounds.drums()
            GROWL -> BattleSounds.growl()
            GOSSIP -> BattleSounds.gossip()
            WRATH -> BattleSounds.wrath()
            DOOM -> BattleSounds.doom()
            VICTORY -> BattleSounds.victory()
        },
        // The crow is heard over the song, which has to go on being heard
        peak = if (this == PARRY || this == CRITICAL || this == DOOM) 0.95f else if (this == BOO || this == CHEER || isOfBattle && this != CLANG) 0.75f else 0.5f
    )

    companion object {
        const val RATE = 22_050
        private const val CROW_SECONDS = 1.25f
        private const val TURN = 2f * PI.toFloat()

        private fun toSamples(sound: FloatArray, peak: Float): ShortArray {
            val loudest = sound.maxOf { abs(it) }.coerceAtLeast(1e-6f)
            return ShortArray(sound.size) { (sound[it] / loudest * peak * Short.MAX_VALUE).roundToInt().toShort() }
        }

        private fun beep(pitch: Float, seconds: Float) = FloatArray((seconds * RATE).toInt()) {
            val time = it / RATE.toFloat()
            // Rises at once but not from one sample to the next, which would be a click
            (time / 0.004f).coerceAtMost(1f) * exp(-time * 5f / seconds) * (sin(TURN * pitch * time) + 0.3f * sin(TURN * pitch * 2 * time))
        }

        /** Three short cries and a long one that falls: "ki-ki-ri-kí". */
        private fun crow(): FloatArray {
            val sound = FloatArray((CROW_SECONDS * RATE).toInt())
            // When it begins, how long it lasts, and its pitch at the beginning, at its highest and at the end
            val cries = listOf(
                floatArrayOf(0f, 0.12f, 520f, 640f, 600f),
                floatArrayOf(0.15f, 0.11f, 620f, 760f, 700f),
                floatArrayOf(0.29f, 0.13f, 680f, 820f, 760f),
                floatArrayOf(0.45f, 0.75f, 700f, 960f, 520f)
            )
            for ((begins, lasts, first, highest, last) in cries) {
                var phase = 0f
                for (index in 0 until (lasts * RATE).toInt()) {
                    val time = index / RATE.toFloat()
                    val part = time / lasts
                    val pitch = if (part < 0.25f) first + (highest - first) * part / 0.25f else highest + (last - highest) * ((part - 0.25f) / 0.75f).let { it * it }
                    phase += pitch * (1f + 0.012f * sin(TURN * 27f * time)) / RATE
                    var voice = 0f
                    for (harmonic in 1..9) {
                        // An open beak: what is near these two pitches is what is heard
                        val low = (pitch * harmonic - 1_500f) / 600f
                        val high = (pitch * harmonic - 3_000f) / 700f
                        voice += (exp(-low * low) + 0.55f * exp(-high * high) + 0.12f) * sin(TURN * phase * harmonic)
                    }
                    // Hoarse
                    val rasp = 1f - 0.35f * (0.5f + 0.5f * sin(TURN * 74f * time))
                    sound[(begins * RATE).toInt() + index] += voice * rasp * swell(time, 0.018f, lasts, lasts * 0.4f)
                }
            }
            return sound
        }

        /** Many low voices with the mouth closed as in an "oo", each one with its own pitch, that go down. */
        private fun boo(): FloatArray {
            val chance = Random(7)
            val seconds = 1.9f
            val sound = FloatArray((seconds * RATE).toInt())
            repeat(14) {
                val pitch = 105f + chance.nextFloat() * 95f
                val begins = chance.nextFloat() * 0.18f
                val shake = 4f + chance.nextFloat() * 2f
                val loudness = 0.6f + chance.nextFloat() * 0.4f
                var phase = chance.nextFloat()
                for (index in (begins * RATE).toInt() until sound.size) {
                    val time = index / RATE.toFloat() - begins
                    val now = pitch * (1f - 0.16f * time / seconds) * (1f + 0.012f * sin(TURN * shake * time))
                    phase += now / RATE
                    var voice = 0f
                    for (harmonic in 1..6) {
                        val off = (now * harmonic - 320f) / 170f
                        voice += (exp(-off * off) + 0.06f) * sin(TURN * phase * harmonic)
                    }
                    sound[index] += voice * loudness * swell(time, 0.07f, seconds - begins, 0.5f)
                }
            }
            return sound
        }

        /** A crowd that goes wild over a few rising notes. */
        private fun cheer(): FloatArray {
            val chance = Random(11)
            val seconds = 3f
            val sound = FloatArray((seconds * RATE).toInt())
            var low = 0f
            var lower = 0f
            for (index in sound.indices) {
                val time = index / RATE.toFloat()
                low += 0.35f * (chance.nextFloat() * 2f - 1f - low)
                lower += 0.08f * (low - lower)
                val waves = 0.75f + 0.25f * sin(TURN * 3.1f * time) * sin(TURN * 0.7f * time)
                sound[index] = (low - lower) * 0.9f * waves * swell(time, 0.35f, seconds, 1.4f)
            }
            listOf(392f, 523.25f, 659.25f, 784f).forEachIndexed { step, pitch ->
                val begins = step * 0.13f
                val lasts = if (step == 3) 1.3f else 0.3f
                for (index in 0 until (lasts * RATE).toInt()) {
                    val time = index / RATE.toFloat()
                    var note = 0f
                    for (harmonic in 1..5) note += sin(TURN * pitch * harmonic * time) / harmonic
                    sound[(begins * RATE).toInt() + index] += note * 0.32f * swell(time, 0.01f, lasts, lasts * 0.7f)
                }
            }
            return sound
        }

        private fun swell(time: Float, rise: Float, lasts: Float, fall: Float): Float =
            (time / rise).coerceIn(0f, 1f) * ((lasts - time) / fall).coerceIn(0f, 1f)
    }
}
