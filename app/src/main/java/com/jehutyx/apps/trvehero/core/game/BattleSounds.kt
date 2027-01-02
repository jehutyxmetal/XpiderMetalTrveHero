package com.jehutyx.apps.trvehero.core.game

import com.jehutyx.apps.trvehero.core.battle.Roulette
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/** What is heard in a battle, made of noise and waves as the other sounds. All of them begin and end in silence. */
internal object BattleSounds {
    private const val RATE = GameSound.RATE
    private const val TURN = 2f * PI.toFloat()

    /** When the mirror of a parry breaks, as it is seen. */
    private const val BREAKS_AT = 0.95f

    private fun make(seconds: Float, sample: (Float) -> Float) = FloatArray((seconds * RATE).toInt()) {
        val time = it / RATE.toFloat()
        sample(time) * (time / 0.002f).coerceAtMost(1f) * ((seconds - time) / 0.06f).coerceIn(0f, 1f)
    }

    /** Noise with only what is around a pitch, which can change. */
    private class Wind(seed: Int, private val sharpness: Float) {
        private val noise = Random(seed)
        private var low = 0f
        private var band = 0f

        fun next(pitch: Float): Float {
            val step = (2f * sin(PI.toFloat() * pitch / RATE)).coerceAtMost(0.9f)
            low += step * band
            band += step * (noise.nextFloat() * 2f - 1f - low - band / sharpness)
            return band / sharpness
        }
    }

    /** A wave whose pitch falls, as the skin of a drum. */
    private fun thump(time: Float, from: Float, to: Float, falls: Float, lasts: Float) =
        sin(TURN * (to * time + (from - to) / falls * (1f - exp(-falls * time)))) * exp(-time / lasts)

    /** The walls give it back, softer each time. */
    private fun FloatArray.inAHall(amount: Float): FloatArray {
        for ((delay, share) in listOf(0.031f to 0.5f, 0.047f to 0.42f, 0.071f to 0.36f, 0.113f to 0.3f)) {
            val back = (delay * RATE).toInt()
            for (index in back until size) this[index] += this[index - back] * share * amount
        }
        // The end can't be cut
        val end = (0.25f * RATE).toInt().coerceAtMost(size)
        for (index in 0 until end) this[size - 1 - index] *= index / end.toFloat()
        return this
    }

    /** A fist: the thud of the body and the crack of the skin. Most of it is not low, for the speaker of a phone to give it. */
    fun blow(): FloatArray {
        val crack = Wind(3, 1.2f)
        return make(0.3f) { time -> tanh(2.4f * (thump(time, 190f, 62f, 38f, 0.07f) + 0.8f * thump(time, 760f, 210f, 45f, 0.045f) + 1.8f * crack.next(1_300f) * exp(-time * 34f))) }
    }

    /** The same with a crash, a lower boom and metal. */
    fun critical(): FloatArray {
        val crack = Wind(5, 0.9f)
        val crash = Wind(6, 0.8f)
        return make(0.95f) { time ->
            tanh(3.2f * (thump(time, 240f, 44f, 22f, 0.2f) + 1.3f * crack.next(2_300f) * exp(-time * 42f))) +
                0.75f * crash.next(5_200f) * exp(-time * 6f) + 0.16f * (sin(TURN * 1_318f * time) + sin(TURN * 1_867f * time)) * exp(-time * 9f)
        }.inAHall(0.35f)
    }

    /** Metal against metal: one blow of several that was stopped. */
    fun clang() = make(0.4f) { time -> (sin(TURN * 2_093f * time) + 0.7f * sin(TURN * 3_137f * time) + 0.5f * sin(TURN * 4_699f * time)) * exp(-time * 13f) }

    /**
     * Two swords that meet, the ground that answers, a great chord of distorted guitars with a choir over it, and the mirror that
     * breaks when the blow goes back.
     */
    fun parry(): FloatArray {
        val crash = Wind(21, 0.7f)
        val shine = Wind(22, 3f)
        // Loose bells, as metal doesn't ring in tune
        val metal = listOf(1_046f, 1_571f, 2_217f, 2_943f, 3_870f, 5_113f)
        val chord = listOf(82.41f, 123.47f, 164.81f, 246.94f)
        val voices = listOf(329.63f, 493.88f, 659.26f, 987.77f)
        val chance = Random(23)
        val shards = List(46) { Triple(BREAKS_AT + chance.nextFloat().pow(2) * 0.6f, 2_400f + chance.nextFloat() * 5_200f, 0.25f + chance.nextFloat() * 0.75f) }
        val glass = Wind(24, 0.9f)
        return make(2.6f) { time ->
            var sound = 0f
            for ((index, pitch) in metal.withIndex()) sound += sin(TURN * pitch * time) * exp(-time * (2.2f + index * 0.9f)) * 0.34f / (1f + index * 0.25f)
            sound += 1.1f * crash.next(4_600f) * exp(-time * 9f)
            sound += 1.5f * tanh(1.8f * thump(time, 150f, 36f, 9f, 0.5f))
            // The guitars come in right after the swords
            val since = time - 0.07f
            if (since > 0f) {
                var strings = 0f
                for (pitch in chord) for (off in listOf(0.997f, 1.003f)) strings += 2f * (pitch * off * since % 1f) - 1f
                sound += 0.62f * tanh(strings * 0.9f) * (since / 0.03f).coerceAtMost(1f) * exp(-since * 1.15f)
                var choir = 0f
                for (pitch in voices) for (off in listOf(0.996f, 1f, 1.005f)) choir += sin(TURN * pitch * off * since + 0.9f * sin(TURN * 5.2f * since))
                sound += 0.1f * choir * (since / 0.3f).coerceAtMost(1f) * exp(-since * 0.7f)
                // It rises up to where it breaks
                if (time < BREAKS_AT) sound += 0.8f * shine.next(900f + 5_200f * (time / BREAKS_AT).pow(2)) * (time / BREAKS_AT).pow(3)
            }
            val broken = time - BREAKS_AT
            if (broken > 0f) {
                sound += 1.1f * glass.next(6_400f) * exp(-broken * 16f) + 1.2f * thump(broken, 170f, 42f, 20f, 0.16f)
                for ((at, pitch, loudness) in shards) if (time > at) sound += 0.3f * loudness * sin(TURN * pitch * (time - at)) * exp(-(time - at) * 26f)
            }
            sound
        }.inAHall(0.4f)
    }

    /** A flame that grows, and crackles. */
    fun fire(): FloatArray {
        val roar = Wind(31, 0.9f)
        val hiss = Wind(32, 0.8f)
        val chance = Random(33)
        var spark = 0f
        return make(1.1f) { time ->
            if (chance.nextFloat() < 0.0016f) spark = 1f
            spark *= 0.985f
            val breath = (time / 0.12f).coerceAtMost(1f) * exp(-time * 2.4f)
            1.9f * roar.next(260f + 420f * exp(-time * 4f)) * breath * (1f + 0.35f * sin(TURN * 17f * time)) + 0.5f * hiss.next(3_000f) * breath + 0.55f * spark * (chance.nextFloat() * 2f - 1f) + 0.7f * thump(time, 130f, 46f, 14f, 0.16f)
        }
    }

    /** A wave that breaks, and its drops. */
    fun water(): FloatArray {
        val wave = Wind(41, 1.1f)
        val chance = Random(42)
        val drops = List(20) { Triple(0.1f + chance.nextFloat() * 0.75f, 420f + chance.nextFloat() * 900f, 0.4f + chance.nextFloat() * 0.6f) }
        return make(1.15f) { time ->
            val swell = (time / 0.16f).coerceAtMost(1f) * exp(-time * 3f)
            var sound = 1.5f * wave.next(1_500f * exp(-time * 1.6f) + 350f) * swell
            // Each drop goes up as it sinks
            for ((at, pitch, loudness) in drops) (time - at).let { if (it in 0f..0.12f) sound += 0.4f * loudness * sin(TURN * pitch * (1f + 4f * it) * it) * exp(-it * 32f) }
            sound
        }.inAHall(0.25f)
    }

    /** Rocks that crash and roll. */
    fun earth(): FloatArray {
        val rumble = Wind(51, 1.4f)
        val grit = Wind(52, 1f)
        val chance = Random(53)
        val rocks = List(9) { Triple(if (it == 0) 0f else chance.nextFloat() * 0.7f, 90f + chance.nextFloat() * 90f, if (it == 0) 1.4f else 0.4f + chance.nextFloat() * 0.5f) }
        return make(1.2f) { time ->
            var sound = 2.2f * rumble.next(95f) * exp(-time * 2.6f) + 0.45f * grit.next(900f) * exp(-time * 5f) * (0.6f + 0.4f * sin(TURN * 23f * time))
            for ((at, pitch, loudness) in rocks) if (time > at) sound += loudness * thump(time - at, pitch * 1.9f, pitch * 0.45f, 30f, 0.09f)
            tanh(1.6f * sound)
        }
    }

    /** A gust that whistles as it turns. */
    fun air(): FloatArray {
        val gust = Wind(61, 2.4f)
        val whistle = Wind(62, 14f)
        return make(1.15f) { time ->
            val swell = sin(PI.toFloat() * (time / 1.15f).pow(0.6f)).coerceAtLeast(0f)
            val turn = sin(TURN * 2.6f * time)
            (1.3f * gust.next(900f + 650f * turn + 900f * time) + 1.4f * whistle.next(1_900f + 700f * turn)) * swell
        }
    }

    /** Bells that go up, in a light. */
    fun sacred(): FloatArray {
        val notes = listOf(523.25f, 659.26f, 783.99f, 1_046.5f, 1_318.5f)
        return make(1.5f) { time ->
            var sound = 0f
            for ((step, pitch) in notes.withIndex()) (time - step * 0.07f).let { if (it > 0f) sound += (sin(TURN * pitch * it) + 0.45f * sin(TURN * pitch * 2.76f * it) * exp(-it * 7f) + 0.2f * sin(TURN * pitch * 5.4f * it) * exp(-it * 14f)) * exp(-it * 3.2f) }
            sound
        }.inAHall(0.45f)
    }

    /** A choir of angels that opens as the sky, for who comes down from it. */
    fun summon(): FloatArray {
        val voices = listOf(261.63f, 329.63f, 392f, 523.25f, 659.26f, 783.99f)
        val chance = Random(71)
        val each = voices.flatMapIndexed { index, pitch -> List(3) { Triple(pitch * (0.995f + chance.nextFloat() * 0.01f), index * 0.13f, 4.4f + chance.nextFloat() * 1.4f) } }
        val lights = List(22) { Pair(0.2f + chance.nextFloat() * 1.7f, 1_568f * 2f.pow(listOf(0, 4, 7, 12, 16).random(chance) / 12f)) }
        return make(2.6f) { time ->
            var sound = 0f
            for ((pitch, at, shake) in each) (time - at).let {
                if (it > 0f) {
                    val turn = TURN * pitch * it + 0.5f * sin(TURN * shake * it)
                    sound += (sin(turn) + 0.4f * sin(2f * turn) + 0.16f * sin(3f * turn)) * (it / 0.22f).coerceAtMost(1f) * ((2.6f - time) / 0.9f).coerceIn(0f, 1f)
                }
            }
            for ((at, pitch) in lights) (time - at).let { if (it > 0f) sound += 1.1f * sin(TURN * pitch * it) * exp(-it * 11f) }
            sound
        }.inAHall(0.4f)
    }

    /** When the bone goes back to its place, as it is seen. */
    const val BONE_AT = 1.75f

    /** He feels where it is and pushes three times, and it creaks. Then it cracks, as many dry branches. */
    fun bones(): FloatArray {
        val creak = Wind(75, 9f)
        val snap = Wind(76, 0.8f)
        val click = Wind(77, 3f)
        val chance = Random(78)
        // Little cracks, closer as it gives in
        val small = listOf(0.02f, 0.45f, 0.85f, 1.25f).flatMap { at -> List(7) { at + chance.nextFloat() * 0.24f to 0.25f + chance.nextFloat() * 0.35f } }
        val great = listOf(0f to 1.6f, 0.022f to 1f, 0.05f to 1.3f, 0.09f to 0.7f).map { (at, loudness) -> BONE_AT + at to loudness }
        return make(2.5f) { time ->
            var sound = 0f
            val grain = creak.next(640f + 260f * sin(TURN * 7f * time))
            for (push in listOf(0f, 0.45f, 0.85f, 1.25f)) (time - push).let { if (it in 0f..0.3f) sound += (if (push == 0f) 2.6f else 1.6f) * grain * sin(PI.toFloat() * it / 0.3f) }
            val dry = click.next(2_300f)
            for ((at, loudness) in small) if (time > at) sound += loudness * dry * exp(-(time - at) * 170f)
            val crack = snap.next(1_900f)
            for ((at, loudness) in great) (time - at).let { if (it > 0f) sound += loudness * tanh(3f * (2.4f * crack * exp(-it * 75f) + 0.9f * thump(it, 620f, 170f, 60f, 0.03f))) }
            sound
        }.inAHall(0.25f)
    }

    /** How long each round of the wheel is heard. */
    const val ROULETTE_S = 16 * Roulette.EACH_MS / 1_000

    /** A card after another against a peg, and a low hum. */
    fun roulette(): FloatArray {
        val paper = Wind(101, 1.1f)
        val each = Roulette.EACH_MS / 1_000
        return make(ROULETTE_S) { time ->
            val since = time % each
            val isHigh = (time / each).toInt() % 4 == 0
            3f * paper.next(3_100f) * exp(-since * 130f) + 0.5f * sin(TURN * (if (isHigh) 1_480f else 1_110f) * since) * exp(-since * 90f) + 0.16f * sin(TURN * 155.56f * time) * (1f + 0.5f * sin(TURN * 6.25f * time))
        }
    }

    /** When the card that came out is before all the others, as it is seen. */
    const val CARD_AT = 0.7f

    /** The wheel stops with a knock, loose bells go up, and there is a gong when the card is seen. */
    fun tarot(): FloatArray {
        val hush = Wind(102, 5f)
        val bells = listOf(329.63f, 466.16f, 622.25f, 783.99f, 932.33f).mapIndexed { index, pitch -> 0.08f + index * 0.11f to pitch }
        // Most of it is not low, for the speaker of a phone to give it
        val gong = listOf(0.5f to 0.45f, 1f to 1f, 1.48f to 0.8f, 2.09f to 0.7f, 2.94f to 0.5f, 4.3f to 0.35f)
        return make(2.4f) { time ->
            var sound = 1.3f * thump(time, 520f, 120f, 40f, 0.06f)
            for ((at, pitch) in bells) (time - at).let { if (it > 0f) sound += 0.3f * (sin(TURN * pitch * it) + 0.5f * sin(TURN * pitch * 1.004f * it) + 0.3f * sin(TURN * pitch * 2.76f * it) * exp(-it * 6f)) * exp(-it * 2.6f) }
            val since = time - CARD_AT
            if (since < 0f) sound += 0.9f * hush.next(500f + 2_600f * (time / CARD_AT).pow(2)) * (time / CARD_AT).pow(3)
            else for ((many, loudness) in gong) sound += 0.6f * loudness * sin(TURN * 261.63f * many * since + 0.6f * sin(TURN * 3f * since)) * (since / 0.01f).coerceAtMost(1f) * exp(-since * (1.3f + many * 0.4f))
            sound
        }.inAHall(0.4f)
    }

    /** Distorted strings that run up and hold the last note. */
    fun shred(): FloatArray {
        val notes = listOf(329.63f, 392f, 440f, 493.88f, 587.33f, 659.26f)
        return make(0.95f) { time ->
            val step = (time / 0.06f).toInt().coerceAtMost(notes.lastIndex)
            val since = time - step * 0.06f
            val pitch = notes[step] * (1f + 0.008f * sin(TURN * 6f * time) * (time - 0.4f).coerceIn(0f, 0.3f) * 3f)
            var strings = 0f
            for (many in listOf(0.5f, 1f, 1.004f, 1.5f)) strings += 2f * (pitch * many * time % 1f) - 1f
            tanh(strings * 1.6f) * exp(-since * if (step == notes.lastIndex) 3.2f else 5f) * 0.8f
        }.inAHall(0.3f)
    }

    /** Low strings that make all shake. */
    fun rumble(): FloatArray {
        val snap = Wind(131, 1f)
        return make(1f) { time ->
            var strings = 0f
            for (many in listOf(1f, 2.003f, 2.997f, 4.01f)) strings += (2f * (73.42f * many * time % 1f) - 1f) / many.coerceAtMost(2f)
            tanh(1.8f * strings) * exp(-time * 2.8f) * (0.8f + 0.2f * sin(TURN * 9f * time)) + 0.9f * snap.next(2_400f) * exp(-time * 50f) + 0.8f * thump(time, 210f, 55f, 20f, 0.15f)
        }
    }

    /** A call of two notes. */
    fun brass() = make(0.9f) { time ->
        var sound = 0f
        for ((at, pitch) in listOf(0f to 440f, 0.13f to 659.26f)) (time - at).let {
            if (it > 0f && (at > 0f || it < 0.13f)) for (many in 1..6) sound += sin(TURN * pitch * many * it + 0.4f * sin(TURN * 5.5f * it)) / many * (it / 0.02f).coerceAtMost(1f) * exp(-it * 2.6f)
        }
        sound
    }.inAHall(0.3f)

    /** A roll that ends in a crash. */
    fun drums(): FloatArray {
        val skin = Wind(141, 1f)
        val crash = Wind(142, 0.7f)
        return make(1f) { time ->
            val rattle = skin.next(1_700f)
            var sound = 0f
            for (hit in 0 until 8) (time - hit * 0.05f).let { if (it > 0f) sound += (0.5f + 0.08f * hit) * (thump(it, 260f - hit * 14f, 90f, 40f, 0.05f) + 0.9f * rattle * exp(-it * 48f)) }
            (time - 0.4f).let { if (it > 0f) sound += 1.1f * crash.next(4_800f) * exp(-it * 6f) + 1.3f * thump(it, 190f, 46f, 24f, 0.16f) }
            tanh(1.5f * sound)
        }
    }

    /** A voice from the throat, that opens and closes. */
    fun growl(): FloatArray {
        val throat = Wind(151, 2.5f)
        val breath = Wind(152, 1f)
        return make(1.05f) { time ->
            val open = sin(PI.toFloat() * (time / 1.05f).pow(0.55f)).coerceAtLeast(0f)
            val cords = (2f * ((92f - 24f * time) * time % 1f) - 1f) * (0.6f + 0.4f * sin(TURN * 31f * time))
            tanh(2.6f * (cords + 1.1f * throat.next(520f + 480f * open) + 0.5f * breath.next(2_100f))) * open
        }.inAHall(0.35f)
    }

    /** Steps that come near and stop, and a question of two notes. */
    fun gossip(): FloatArray {
        val floor = Wind(111, 1.2f)
        return make(1.3f) { time ->
            var sound = 0f
            val grit = floor.next(1_500f)
            for ((step, at) in listOf(0f, 0.2f, 0.4f).withIndex()) (time - at).let { if (it > 0f) sound += (0.7f + 0.2f * step) * (thump(it, 420f, 110f, 50f, 0.05f) + 1.2f * grit * exp(-it * 55f)) }
            // It goes up at the end, as who asks
            for ((at, from, to) in listOf(Triple(0.66f, 440f, 415f), Triple(0.86f, 523f, 784f))) (time - at).let {
                val lasts = if (at < 0.8f) 0.17f else 0.4f
                if (it in 0f..lasts) {
                    val turn = TURN * (from * it + (to - from) / lasts * it * it / 2)
                    sound += 0.75f * (sin(turn) + 0.5f * sin(2f * turn) + 0.35f * sin(3f * turn)) * sin(PI.toFloat() * it / lasts)
                }
            }
            sound
        }
    }

    /** A beast that wakes up: a heart that runs, guitars that climb and the air that is sucked in. */
    fun wrath(): FloatArray {
        val air = Wind(81, 4f)
        val whole = 2.7f
        // Closer and closer
        val hearts = generateSequence(0f to 0.46f) { (at, gap) -> at + gap to gap * 0.84f }.map { it.first }.takeWhile { it < 2.5f }.take(24).toList()
        var phase = 0f
        return make(whole) { time ->
            val part = time / whole
            val pitch = 55f * 2f.pow(part * part * 1.5f)
            phase += pitch / RATE
            var strings = 0f
            for (many in listOf(1f, 1.006f, 1.498f, 2.004f)) strings += 2f * (phase * many % 1f) - 1f
            val growl = tanh(strings * 1.4f) * (0.7f + 0.3f * sin(TURN * (11f + 16f * part) * time))
            var heart = 0f
            for (at in hearts) if (time > at) heart += thump(time - at, 150f, 48f, 30f, 0.09f)
            0.55f * growl * (0.25f + 0.75f * part) + 1.3f * air.next(350f + 5_500f * part.pow(3)) * part * part + 0.9f * tanh(1.5f * heart)
        }
    }

    /** The end of the world: three booms that fall on each other, a wall of guitars, a low bell and stones. */
    fun doom(): FloatArray {
        val crash = Wind(91, 0.7f)
        val rumble = Wind(92, 1.3f)
        val debris = Wind(93, 1f)
        val chord = listOf(41.2f, 82.41f, 123.47f, 164.81f, 174.61f)
        val bell = listOf(1f to 1f, 2.02f to 0.6f, 2.76f to 0.5f, 5.4f to 0.25f)
        return make(3f) { time ->
            var sound = 1.3f * crash.next(3_800f) * exp(-time * 3.6f) + 1.6f * rumble.next(110f) * exp(-time * 1.3f)
            for ((at, loudness) in listOf(0f to 1.5f, 0.14f to 1.1f, 0.3f to 0.9f)) if (time > at) sound += loudness * tanh(2f * thump(time - at, 210f, 30f, 11f, 0.4f))
            var strings = 0f
            for (pitch in chord) for (off in listOf(0.996f, 1.004f)) strings += 2f * (pitch * off * time % 1f) - 1f
            sound += 0.75f * tanh(strings) * (time / 0.02f).coerceAtMost(1f) * exp(-time * 1.2f)
            for ((many, loudness) in bell) sound += 0.45f * loudness * sin(TURN * 196f * many * time) * exp(-time * (0.9f + many * 0.5f))
            sound + 0.6f * debris.next(1_400f) * exp(-time * 2f) * (if (sin(TURN * 13f * time + 3f * sin(TURN * 2.3f * time)) > 0.3f) 1f else 0.15f)
        }.inAHall(0.45f)
    }

    /** How long each eighth of the tune is. */
    private const val EIGHTH = 0.19f

    /** Two trumpets that go up together, as in the festivals of the towns, over guitars and drums that answer them. */
    fun victory(): FloatArray {
        // When each note begins and how long it is, in eighths, and its pitch for both
        val tune = listOf(
            Triple(0f, 1f, 440f to 370f), Triple(1f, 1f, 587.33f to 440f), Triple(2f, 1f, 739.99f to 587.33f), Triple(3f, 2f, 880f to 739.99f),
            Triple(5f, 1f, 739.99f to 587.33f), Triple(6f, 1f, 783.99f to 659.26f), Triple(7f, 1f, 987.77f to 783.99f), Triple(8f, 1f, 880f to 739.99f), Triple(9f, 1f, 783.99f to 659.26f),
            Triple(10f, 1f, 880f to 739.99f), Triple(11f, 7f, 1_174.66f to 880f)
        )
        val chords = listOf(Triple(0f, 3f, 73.42f), Triple(3f, 3f, 73.42f), Triple(6f, 2f, 98f), Triple(8f, 3f, 110f), Triple(11f, 7f, 73.42f))
        val crash = Wind(121, 0.7f)
        val snare = Wind(122, 1f)
        val whole = 18 * EIGHTH
        return make(whole) { time ->
            var sound = 0f
            for ((at, lasts, pitches) in tune) (time - at * EIGHTH).let { since ->
                val long = lasts * EIGHTH
                if (since in 0f..long) for (pitch in listOf(pitches.first, pitches.second)) {
                    // It shakes once the note has settled
                    val turn = TURN * pitch * since + 0.9f * sin(TURN * 5.6f * since) * (since - 0.2f).coerceIn(0f, 0.3f)
                    var brass = 0f
                    for (many in 1..7) brass += sin(turn * many) / many * (if (many < 4) 1f else exp(-since * 3f))
                    sound += 0.34f * brass * (since / 0.018f).coerceAtMost(1f) * ((long - since) / 0.05f).coerceIn(0f, 1f) * (0.75f + 0.25f * exp(-since * 8f))
                }
            }
            for ((at, lasts, root) in chords) (time - at * EIGHTH).let { since ->
                if (since in 0f..lasts * EIGHTH) {
                    var strings = 0f
                    for (many in listOf(1f, 1.498f, 2f)) for (off in listOf(0.997f, 1.003f)) strings += 2f * (root * many * off * since % 1f) - 1f
                    sound += 0.42f * tanh(strings * 0.9f) * (since / 0.01f).coerceAtMost(1f) * exp(-since * 0.9f) * ((lasts * EIGHTH - since) / 0.03f).coerceIn(0f, 1f)
                    sound += 0.9f * thump(since, 190f, 52f, 24f, 0.14f)
                }
            }
            val noise = snare.next(1_900f)
            for (at in listOf(2f, 5f, 9f, 9.5f, 10f, 10.5f)) (time - at * EIGHTH).let { if (it > 0f) sound += 0.9f * noise * exp(-it * 24f) }
            val ringing = crash.next(5_000f)
            for (at in listOf(0f, 11f)) (time - at * EIGHTH).let { if (it > 0f) sound += 0.55f * ringing * exp(-it * 2.6f) }
            sound
        }.inAHall(0.3f)
    }
}
