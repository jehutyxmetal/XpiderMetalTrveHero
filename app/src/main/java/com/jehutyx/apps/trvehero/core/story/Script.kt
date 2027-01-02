package com.jehutyx.apps.trvehero.core.story

import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Venue

/** How a battle ended. A skipped one goes on as if it was won, but nothing is won with it. */
enum class Ending { WON, LOST, SKIPPED }

/** Who says something. */
sealed interface Speaker {
    /** Nobody: it tells what happens. */
    data object Narrator : Speaker

    /** Whoever leads the band of the player. */
    data object Leader : Speaker

    data class Player(val post: Post) : Speaker

    /** One of the [Guest]s, by its id. */
    data class Other(val id: String) : Speaker
}

/** Somebody that is not in the band. @property figure one of the Cast */
data class Guest(val id: String, val name: String, val figure: Int)

/** One line of the script. */
sealed interface Step {
    data class Say(val who: Speaker, val text: String) : Step

    /**
     * @property rivals their ids
     * @property ways the scene that comes after each ending
     */
    data class Battle(val rivals: List<String>, val ways: Map<Ending, String>) : Step {
        fun after(ending: Ending): String = ways[ending] ?: ways.getValue(Ending.WON)
    }

    data class GoTo(val scene: String) : Step

    /** The concerts come now. */
    data object End : Step
}

/** @property place what is seen behind: the one of a concert */
data class Scene(val id: String, val place: Gig?, val steps: List<Step>)

/** What is told before a concert, from its first [scene]. @property isAfter whether it is told after the concert instead */
data class Chapter(val gig: Gig, val scene: String, val isAfter: Boolean = false) {
    /** To keep it. */
    val key: String get() = if (isAfter) "${gig.key}-AFTER" else gig.key
}

/** A fight with a boss. @property scene the one that ends with it */
data class Encounter(val scene: String, val boss: Boss, val rival: Rival, val venue: Venue)

/** Where the story is. @property chapter its key */
data class StoryPlace(val chapter: String, val scene: String, val line: Int = 0)

/**
 * The story as its author writes it, with a line for each thing. What can't be read is left out, and said in [Reading.problems].
 *
 * ```
 * capitulo: GARAGE-0 | empieza: ensayo
 * personaje: vecino | nombre: El vecino | figura: 19
 * rival: vecino | vida: 200 | ataque: 18 | velocidad: 11 | turnos: 2
 *
 * # ensayo
 * fondo: GARAGE-0
 * NARRADOR: Es de noche.
 * LIDER: ¡Otra vez!
 * pelea: vecino | gana: silencio | pierde: desvelo
 * ```
 *
 * A chapter with `cuando: despues` is told once its concert was played.
 * A scene ends with `pelea`, with `sigue` and the name of another one, or with `fin`. What begins with // is a note.
 */
class Script(val chapters: List<Chapter>, val guests: Map<String, Guest>, val scenes: Map<String, Scene>, val rivals: Map<String, Rival> = emptyMap()) {
    fun stepAt(place: StoryPlace): Step? = scenes[place.scene]?.steps?.getOrNull(place.line)

    /** The first lines of a chapter. Null if it has none. */
    fun begin(chapter: Chapter): StoryPlace? = settle(StoryPlace(chapter.key, chapter.scene))

    /** After what is said at a place. Null when the chapter is over. */
    fun next(place: StoryPlace): StoryPlace? = settle(place.copy(line = place.line + 1))

    fun after(place: StoryPlace, ending: Ending): StoryPlace? {
        val battle = stepAt(place) as? Step.Battle ?: return next(place)
        return settle(StoryPlace(place.chapter, battle.after(ending)))
    }

    /** The next battle, or null if there is none before the end of the chapter. */
    fun nextBattle(from: StoryPlace): StoryPlace? {
        val seen = HashSet<StoryPlace>()
        var place: StoryPlace? = from
        while (place != null && seen.add(place)) {
            if (stepAt(place) is Step.Battle) return place
            place = next(place)
        }
        return null
    }

    /** Only what is said and the battles are seen: the rest is passed by. */
    private fun settle(from: StoryPlace): StoryPlace? {
        val seen = HashSet<String>()
        var place = from
        while (true) {
            when (val step = stepAt(place)) {
                is Step.GoTo -> {
                    if (!seen.add(step.scene)) return null
                    place = StoryPlace(place.chapter, step.scene)
                }
                null, Step.End -> return null
                else -> return place
            }
        }
    }

    /** The last one of the band and the last guest that spoke in the scene, up to a place. */
    fun figuresAt(place: StoryPlace): Pair<Speaker?, Speaker.Other?> {
        val steps = scenes[place.scene]?.steps?.take(place.line + 1).orEmpty()
        val speakers = steps.mapNotNull { (it as? Step.Say)?.who }
        val rival = (steps.lastOrNull() as? Step.Battle)?.let { Speaker.Other(it.rivals.first()) }
        return speakers.lastOrNull { it is Speaker.Leader || it is Speaker.Player } to (rival ?: speakers.filterIsInstance<Speaker.Other>().lastOrNull())
    }

    /** All the bosses, in the order in which they come. */
    val bosses: List<Pair<Boss, Rival>>
        get() = scenes.values.flatMap { scene -> (scene.steps.lastOrNull() as? Step.Battle)?.rivals.orEmpty() }.mapNotNull { id -> Boss.of(guests[id]?.figure)?.let { boss -> rivals[id]?.let { boss to it } } }.distinctBy { it.first }

    /** All the fights with a boss, and where each one is. */
    val encounters: List<Encounter> by lazy {
        chapters.flatMap { chapter ->
            val reached = LinkedHashSet<String>()
            val left = ArrayDeque(listOf(chapter.scene))
            while (left.isNotEmpty()) left.removeFirst().let { id ->
                if (reached.add(id)) when (val last = scenes[id]?.steps?.lastOrNull()) {
                    is Step.Battle -> left += last.ways.values
                    is Step.GoTo -> left += last.scene
                    else -> Unit
                }
            }
            reached.mapNotNull { id -> (scenes[id]?.steps?.lastOrNull() as? Step.Battle)?.rivals?.firstNotNullOfOrNull { name -> Boss.of(guests[name]?.figure)?.let { boss -> rivals[name]?.let { Encounter(id, boss, it, chapter.gig.venue) } } } }
        }.distinctBy { it.scene }
    }

    /** All but the words, to know whether it is the same in two languages. */
    val outline: List<String>
        get() = chapters.map { it.toString() } + guests.values.map { "${it.id} ${it.figure}" } + rivals.values.map { it.toString() } + scenes.values.flatMap { scene ->
            listOf("${scene.id} ${scene.place?.key}") + scene.steps.map { if (it is Step.Say) "${scene.id} ${it.who}" else "${scene.id} $it" }
        }

    companion object {
        private val mark = Regex("""\{([^{}]*)\}""")

        /** @param names what goes instead of {banda}, {lider}… What is not there stays as it was */
        fun fill(text: String, names: Map<String, String>): String = mark.replace(text) { names[ScriptReader.plain(it.groupValues[1])] ?: it.value }

        internal fun marksOf(text: String): List<String> = mark.findAll(text).map { ScriptReader.plain(it.groupValues[1]) }.toList()
    }
}
