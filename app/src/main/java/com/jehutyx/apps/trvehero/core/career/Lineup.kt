package com.jehutyx.apps.trvehero.core.career

import java.net.URLDecoder
import java.net.URLEncoder
import kotlin.random.Random

/** What surrounds somebody of the band while the fury lasts, and the magic that they have in the battles. */
enum class Element { FIRE, WATER, EARTH, AIR, SACRED }

/**
 * The five of a band: four that play, each one with its own kind of instruments and its element of nature, and the one that sings,
 * whose element is the sacred one.
 *
 * @property element the one it has until the player gives it another
 */
enum class Post(val element: Element) {
    GUITARIST(Element.FIRE), BASSIST(Element.WATER), SINGER(Element.SACRED), DRUMMER(Element.EARTH), WINDS(Element.AIR)
}

/**
 * What an instrument becomes the more it is played.
 *
 * @property stars the ones that the band needs to win with that instrument
 * @property bonus how many more fans come when it is on the stage, in hundredths
 */
enum class Evolution(val stars: Int, val bonus: Int) {
    COMMON(0, 0), HUICHOL(6, 3), NORDIC(16, 6), BONE(30, 10), CELESTIAL(50, 15);

    val next: Evolution? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun of(stars: Int): Evolution = entries.last { stars >= it.stars }
    }
}

/**
 * What the band plays on the stage, in the order of its drawing.
 *
 * @property from the place whose stars open it
 */
enum class Tool(val post: Post, val from: Venue) {
    GUITAR(Post.GUITARIST, Venue.GARAGE),
    BASS(Post.BASSIST, Venue.GARAGE),
    VIOLIN(Post.GUITARIST, Venue.BAR),
    HARP(Post.GUITARIST, Venue.THEATER),
    FLUTE(Post.WINDS, Venue.GARAGE),
    TRUMPET(Post.WINDS, Venue.BAR),
    CANS(Post.DRUMMER, Venue.BAR),
    XYLOPHONE(Post.DRUMMER, Venue.THEATER),
    DRUMS(Post.DRUMMER, Venue.GARAGE),
    ACCORDION(Post.BASSIST, Venue.CLUB),
    ORGAN(Post.BASSIST, Venue.ARENA),
    MICROPHONE(Post.SINGER, Venue.GARAGE);

    fun isOpen(stars: Int): Boolean = stars >= from.stars

    companion object {
        /** From the one that is open first. */
        fun of(post: Post): List<Tool> = entries.filter { it.post == post }.sortedBy { it.from }
    }
}

/** Everybody that can be in a band, in the order of their drawing. */
object Cast {
    const val PEOPLE = 30
    const val ANIMALS = 16
    private const val OWN = PEOPLE + ANIMALS

    /** The ones of the game: the hero, the rooster, the axolotl, and the band of the beginning. */
    const val HERO = OWN
    const val AXOLOTL = OWN + 2
    const val GUITARIST = OWN + 3

    /** The ones of the towns: ten men and ten women. */
    const val FOLK = OWN + 7
    const val SIZE = FOLK + 20

    /** The bosses come after all of them: they are only in the story, and nobody can have them in a band. */
    const val BOSSES = SIZE
    const val ALL = BOSSES + 14

    /** The ones of the game first, for they are the best known. */
    val order: List<Int> = (OWN until FOLK) + (0 until OWN) + (FOLK until SIZE)
}

/**
 * @property who one of [Cast]
 * @property name what the player calls them. Empty until there is one
 * @property element any of them, also one that somebody else has
 */
data class Member(val who: Int, val tool: Tool, val evolution: Evolution = Evolution.COMMON, val name: String = "", val element: Element = tool.post.element)

/**
 * Who is in the band and what each one plays.
 *
 * @property won the stars that the band won with each instrument, which make it evolve
 * @property leader the one that the people come to see: what they play brings twice as many fans
 */
data class Lineup(val members: Map<Post, Member> = Usual, val won: Map<Tool, Int> = emptyMap(), val leader: Post = Post.SINGER) {
    /** One for each post, whatever was kept. */
    fun of(post: Post): Member = members[post] ?: Usual.getValue(post)

    fun best(tool: Tool): Evolution = Evolution.of(won[tool] ?: 0)

    val bonus: Int get() = bonusWithout(emptySet())

    /** Only what is on the stage brings people. */
    fun bonusWithout(absent: Set<Post>): Int = (Post.entries - absent).sumOf { of(it).evolution.bonus * if (it == leader) 2 else 1 }

    /** Nobody is in the band twice: who was there takes the other place, with their name and their element. */
    fun cast(post: Post, who: Int): Lineup {
        val before = of(post).who
        val other = Post.entries.find { it != post && of(it).who == who }
        if (other == null) return put(post, of(post).copy(who = who))
        return put(post, of(post).copy(who = who, name = of(other).name, element = of(other).element)).put(other, of(other).copy(who = before, name = of(post).name, element = of(post).element))
    }

    fun give(post: Post, element: Element): Lineup = put(post, of(post).copy(element = element))

    val elements: Map<Post, Element> get() = Post.entries.associateWith { of(it).element }

    /** Others in all the places, which keep their names. */
    fun shuffled(chance: Random): Lineup {
        val all = (0 until Cast.SIZE).shuffled(chance)
        return copy(members = Post.entries.associateWith { of(it).copy(who = all[it.ordinal]) })
    }

    fun call(post: Post, name: String): Lineup = put(post, of(post).copy(name = name.take(StageNames.LONGEST)))

    /** Another name by chance. */
    fun rename(post: Post, chance: Random): Lineup = call(post, StageNames.draw(chance, Post.entries.map { of(it).name }))

    /** Whoever has no name gets one. */
    fun named(chance: Random): Lineup = Post.entries.fold(this) { made, post ->
        made.of(post).name.trim().let { if (it.isEmpty()) made.rename(post, chance) else made.call(post, it) }
    }

    /** The same one if it is not for that post, or is not open yet. */
    fun play(post: Post, tool: Tool, evolution: Evolution, stars: Int): Lineup =
        if (tool.post != post || !tool.isOpen(stars) || evolution > best(tool)) this else put(post, of(post).copy(tool = tool, evolution = evolution))

    private fun put(post: Post, member: Member) = copy(members = members + (post to member))

    /** After a concert. Who was playing the best one that there was, gets the new one. */
    fun after(stars: Int): Lineup {
        val played = Post.entries.map(::of)
        val later = copy(won = won + played.associate { it.tool to (won[it.tool] ?: 0) + stars })
        return later.copy(members = Post.entries.associateWith { post -> of(post).let { if (it.evolution == best(it.tool)) it.copy(evolution = later.best(it.tool)) else it } })
    }

    /** To keep them in one line, with the leader at the end. */
    val membersText: String get() = Post.entries.joinToString(",") { of(it).run { "$who:$tool:$evolution:${URLEncoder.encode(name, CODE)}:$element" } } + ",$LEADER:$leader"
    val wonText: String get() = won.entries.filter { it.value > 0 }.joinToString(",") { "${it.key}:${it.value}" }

    companion object {
        private const val LEADER = "LEADER"

        /** A name can have what parts one member from another. */
        private const val CODE = "UTF-8"

        /** Empty if it can't be read. */
        private fun nameOf(text: String): String = runCatching { URLDecoder.decode(text, CODE) }.getOrDefault("").take(StageNames.LONGEST)

        val Usual: Map<Post, Member> = mapOf(
            Post.GUITARIST to Member(Cast.GUITARIST, Tool.GUITAR), Post.BASSIST to Member(Cast.GUITARIST + 1, Tool.BASS), Post.SINGER to Member(Cast.GUITARIST + 2, Tool.MICROPHONE),
            Post.DRUMMER to Member(Cast.GUITARIST + 3, Tool.DRUMS), Post.WINDS to Member(Cast.AXOLOTL, Tool.FLUTE)
        )

        /** What can't be read is as in the beginning. */
        fun of(members: String, won: String): Lineup {
            val stars = won.split(',').mapNotNull { text ->
                val parts = text.split(':')
                val tool = Tool.entries.find { it.name == parts[0] } ?: return@mapNotNull null
                parts.getOrNull(1)?.toIntOrNull()?.let { tool to it }
            }.toMap()
            val kept = members.split(',').mapIndexedNotNull { index, text ->
                // The name came later, and then the element
                val parts = text.split(':').takeIf { it.size in 3..5 } ?: return@mapIndexedNotNull null
                val (who, tool, evolution) = parts
                val post = Post.entries.getOrNull(index) ?: return@mapIndexedNotNull null
                val played = Tool.entries.find { it.name == tool && it.post == post } ?: return@mapIndexedNotNull null
                val number = who.toIntOrNull()?.takeIf { it in 0 until Cast.SIZE } ?: return@mapIndexedNotNull null
                post to Member(number, played, Evolution.entries.find { it.name == evolution } ?: Evolution.COMMON, nameOf(parts.getOrElse(3) { "" }), Element.entries.find { it.name == parts.getOrNull(4) } ?: post.element)
            }.toMap()
            val leader = members.split(',').firstNotNullOfOrNull { text -> text.split(':').takeIf { it.size == 2 && it[0] == LEADER }?.let { parts -> Post.entries.find { it.name == parts[1] } } }
            return Lineup(Usual + kept, stars, leader ?: Post.SINGER)
        }
    }
}
