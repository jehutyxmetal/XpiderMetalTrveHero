package com.jehutyx.apps.trvehero.core.story

import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Gift
import com.jehutyx.apps.trvehero.core.battle.GiftKind
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.core.battle.Stats
import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Post
import java.text.Normalizer

/** @property problems what is wrong, with its line, in Spanish as the script: they are for who writes it, and not for the player */
class Reading(val script: Script, val problems: List<String>)

/** Reads what [Script] says. Neither capital letters nor accents matter in what is not said. */
object ScriptReader {
    const val BAND = "banda"
    private const val CHAPTER = "capitulo"
    private const val GUEST = "personaje"
    private const val RIVAL = "rival"
    private const val PLACE = "fondo"
    private const val BATTLE = "pelea"
    private const val GO_TO = "sigue"
    private const val END = "fin"
    private const val AFTER = "despues"

    /** What each place of the band is called in the script. */
    val posts: Map<Post, String> = mapOf(
        Post.GUITARIST to "guitarrista", Post.BASSIST to "bajista", Post.SINGER to "vocalista", Post.DRUMMER to "baterista", Post.WINDS to "vientos"
    )
    const val LEADER = "lider"
    private const val MOST_RIVALS = 3
    private val own: Map<String, Speaker> = mapOf("narrador" to Speaker.Narrator, LEADER to Speaker.Leader) + posts.map { (post, name) -> name to Speaker.Player(post) }
    private val reserved = own.keys + setOf(BAND, CHAPTER, GUEST, RIVAL, PLACE, BATTLE, GO_TO, END)
    private val ways = mapOf("gana" to Ending.WON, "amigo" to Ending.FRIENDS, "pierde" to Ending.LOST)
    private val accents = Regex("\\p{Mn}+")

    internal fun plain(text: String): String = accents.replace(Normalizer.normalize(text.trim(), Normalizer.Form.NFD), "").lowercase()

    private class Draft(val id: String, val line: Int) {
        var place: Gig? = null
        val steps = ArrayList<Pair<Int, Step>>()
        val isOver: Boolean get() = steps.lastOrNull()?.second.let { it != null && it !is Step.Say }
    }

    fun read(text: String): Reading {
        val problems = ArrayList<String>()
        fun wrong(line: Int, what: String) {
            problems += "Línea $line: $what"
        }
        val lines = text.removePrefix("\uFEFF").lines().mapIndexed { index, line -> index + 1 to line.trim() }.filter { it.second.isNotEmpty() && !it.second.startsWith("//") }

        // Somebody can speak before the line that says who it is
        val guests = LinkedHashMap<String, Guest>()
        for ((number, line) in lines) {
            if (line.startsWith("#") || plain(line.substringBefore(':')) != GUEST) continue
            val (id, more) = parts(line)
            val figure = more["figura"]?.toIntOrNull()
            when {
                id.isEmpty() || id in reserved || id in guests -> wrong(number, "el personaje «$id» no tiene nombre propio o se repite")
                more["nombre"].isNullOrEmpty() -> wrong(number, "falta el nombre de «$id»")
                figure == null || figure !in 1..Cast.ALL -> wrong(number, "la figura de «$id» va de 1 a ${Cast.ALL}")
                else -> guests[id] = Guest(id, more.getValue("nombre"), figure - 1)
            }
        }
        val rivals = LinkedHashMap<String, Rival>()
        for ((number, line) in lines) {
            if (line.startsWith("#") || plain(line.substringBefore(':')) != RIVAL) continue
            val (id, more) = parts(line)
            if (id !in guests || id in rivals) wrong(number, "el rival «$id» no es un personaje o se repite")
            fun number(name: String, usual: Int? = null): Int {
                val text = more[name]
                val value = if (text == null) usual else text.toIntOrNull()?.takeIf { it > 0 }
                if (value == null) wrong(number, "«$name» de «$id» tiene que ser un número mayor que 0")
                return value ?: 1
            }
            val likes = more["gusta"].orEmpty().split(',').map(::plain).filter { it.isNotEmpty() }.mapNotNull { name ->
                Gift.entries.find { it.key == name && it.kind == GiftKind.FRIENDLY }.also { if (it == null) wrong(number, "a un rival no le puede gustar «$name»") }
            }.toSet()
            val prize = more["premio"]?.takeIf { it.isNotEmpty() }?.let { name -> Gift.entries.find { it.key == name }.also { if (it == null) wrong(number, "no hay un regalo «$name»") } }
            val isBoss = Boss.of(guests[id]?.figure) != null
            val final = more["final"]?.takeIf { it.isNotEmpty() }
            if (isBoss && final != null) wrong(number, "«$id» es un jefe y ya trae sus ataques: no lleva «final»")
            rivals[id] = Rival(id, Stats(number("vida"), number("ataque"), magic = 0, number("velocidad"), number("turnos", 1)), number("simpatia", 100), likes, final.takeIf { !isBoss }, number("cada", 3), prize, if (isBoss) Boss.ATTACKS else if (final != null) 1 else 0)
        }
        val marks = own.keys - "narrador" + BAND + guests.keys

        val chapters = ArrayList<Pair<Int, Chapter>>()
        val drafts = LinkedHashMap<String, Draft>()
        var scene: Draft? = null
        for ((number, line) in lines) {
            if (line.startsWith("#")) {
                val id = plain(line.trimStart('#'))
                if (id.isEmpty() || id in drafts) wrong(number, "la escena «$id» no tiene nombre o se repite")
                // They part what is kept
                if (',' in id || ':' in id) wrong(number, "el nombre de una escena no lleva comas ni dos puntos")
                scene = Draft(id, number).also { if (id.isNotEmpty() && id !in drafts) drafts[id] = it }
                continue
            }
            val key = plain(line.substringBefore(':'))
            if (key == GUEST || key == RIVAL) continue
            val (first, more) = parts(line)
            if (key == CHAPTER) {
                val gig = Gig.of(first.uppercase())
                val start = plain(more["empieza"].orEmpty())
                val isAfter = more["cuando"]?.let(::plain) == AFTER
                if ("cuando" in more && !isAfter) wrong(number, "«cuando» solo puede ser «$AFTER»")
                when {
                    gig == null -> wrong(number, "no hay un concierto «$first»")
                    start.isEmpty() -> wrong(number, "falta la escena con la que empieza")
                    chapters.any { it.second.gig == gig && it.second.isAfter == isAfter } -> wrong(number, "ya hay un capítulo ${if (isAfter) "después" else "antes"} de ese concierto")
                    else -> chapters += number to Chapter(gig, start, isAfter)
                }
                continue
            }
            val now = scene
            if (now == null) {
                wrong(number, "va antes de la primera escena")
                continue
            }
            if (key == PLACE) {
                now.place = Gig.of(first.uppercase())
                if (now.place == null) wrong(number, "no hay un fondo «$first»")
                continue
            }
            if (now.isOver) {
                wrong(number, "la escena «${now.id}» ya terminó")
                continue
            }
            val step: Step? = when (key) {
                END -> Step.End
                GO_TO -> Step.GoTo(first)
                BATTLE -> {
                    val after = ways.mapNotNull { (name, ending) -> more[name]?.let(::plain)?.takeIf { it.isNotEmpty() }?.let { ending to it } }.toMap()
                    val all = first.split(',').map { it.trim() }
                    for (id in all) if (id !in rivals) wrong(number, "no hay un rival «$id»")
                    if (all.size > MOST_RIVALS) wrong(number, "en una pelea caben $MOST_RIVALS rivales")
                    if (after.size < ways.size) wrong(number, "la pelea necesita gana, amigo y pierde")
                    if (all.all { it in rivals } && all.size <= MOST_RIVALS && after.size == ways.size) Step.Battle(all, after) else null
                }
                else -> {
                    val who = own[key] ?: guests[key]?.let { Speaker.Other(key) }
                    val said = line.substringAfter(':', "").trim()
                    if (who == null) wrong(number, "no se sabe quién es «$key»") else if (said.isEmpty()) wrong(number, "«$key» no dice nada")
                    for (mark in Script.marksOf(said) - marks) wrong(number, "no se sabe qué es {$mark}")
                    if (who != null && said.isNotEmpty()) Step.Say(who, said) else null
                }
            }
            if (step != null) now.steps += number to step
        }
        val script = Script(chapters.map { it.second }.sortedWith(compareBy({ it.gig.place }, { it.isAfter })), guests, drafts.mapValues { (_, draft) -> Scene(draft.id, draft.place, draft.steps.map { it.second }) }, rivals)
        checkWays(script, chapters, drafts, ::wrong)
        return Reading(script, problems)
    }

    /** That every way goes somewhere, and to the end. */
    private fun checkWays(script: Script, chapters: List<Pair<Int, Chapter>>, drafts: Map<String, Draft>, wrong: (Int, String) -> Unit) {
        fun Step?.next(): Collection<String> = when (this) {
            is Step.GoTo -> listOf(scene)
            is Step.Battle -> ways.values
            else -> emptyList()
        }
        for ((number, chapter) in chapters) if (chapter.scene !in drafts) wrong(number, "no hay una escena «${chapter.scene}»")
        for (draft in drafts.values) {
            if (draft.place == null) wrong(draft.line, "la escena «${draft.id}» no tiene fondo")
            if (!draft.isOver) wrong(draft.line, "la escena «${draft.id}» no termina con pelea, sigue o fin")
            val (number, last) = draft.steps.lastOrNull() ?: continue
            for (scene in last.next()) if (scene !in drafts) wrong(number, "no hay una escena «$scene»")
        }
        val reached = LinkedHashSet<String>()
        val waiting = ArrayDeque(script.chapters.map { it.scene })
        while (waiting.isNotEmpty()) {
            val id = waiting.removeFirst()
            if (id in drafts && reached.add(id)) waiting += drafts.getValue(id).steps.lastOrNull()?.second.next()
        }
        // From the end backwards, until nothing more is found
        val ending = drafts.values.filterTo(HashSet()) { it.steps.lastOrNull()?.second == Step.End }.mapTo(HashSet()) { it.id }
        while (ending.addAll(drafts.values.filter { draft -> draft.steps.lastOrNull()?.second.next().any { it in ending } }.map { it.id })) Unit
        for (draft in drafts.values) {
            if (draft.id !in reached) wrong(draft.line, "nada lleva a la escena «${draft.id}»")
            else if (draft.isOver && draft.id !in ending) wrong(draft.line, "la escena «${draft.id}» nunca llega a un fin")
        }
    }

    /** What is after the first colon, and then each name with what it has: `a: b | c: d`. */
    private fun parts(line: String): Pair<String, Map<String, String>> {
        val all = line.substringAfter(':', "").split('|')
        return plain(all.first()) to all.drop(1).associate { plain(it.substringBefore(':')) to it.substringAfter(':', "").trim() }
    }
}
