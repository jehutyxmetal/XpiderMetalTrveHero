package com.jehutyx.apps.trvehero.core.story

import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Tour

/**
 * What a band has lived.
 *
 * @property place where it stopped. Null between two chapters
 * @property done the keys of the chapters that are over
 * @property endings how each battle ended, by its scene, for what comes later to remember it
 */
data class StoryProgress(val place: StoryPlace? = null, val done: Set<String> = emptySet(), val endings: Map<String, Ending> = emptyMap()) {
    /**
     * The one that comes now, or null if the band has to play before it, or has seen them all. They are always told in order, and
     * each one waits for the concert that goes before it.
     *
     * @param stars the ones of each concert
     */
    fun due(script: Script, stars: Map<Gig, Int>): Chapter? = script.chapters.find { it.key !in done }?.takeIf { chapter ->
        val at = Gig.all.indexOf(chapter.gig)
        // Who began with a later one is not left behind
        fun isPlayedFrom(first: Int) = Gig.all.drop(first).any { (stars[it] ?: 0) > 0 }
        if (chapter.isAfter) isPlayedFrom(at) else chapter.gig.venue.ordinal < Tour.open(stars, isStory = true) && (at == 0 || isPlayedFrom(at - 1))
    }

    /** What has to be told before playing a concert, also if the band goes ahead to it. Null if all of it was, and for those of the street. */
    fun before(script: Script, gig: Gig): Chapter? = if (!gig.isMain) null else script.chapters.find { it.key !in done }?.takeIf { if (it.isAfter) it.gig.place < gig.place else it.gig.place <= gig.place }

    /** Where it stopped, or the beginning if the script has changed since. A chapter with nothing in it is over at once. */
    fun open(script: Script, chapter: Chapter): StoryProgress {
        val isThere = place != null && place.chapter == chapter.key && script.stepAt(place).let { it is Step.Say || it is Step.Battle }
        return if (isThere) this else go(script.begin(chapter), chapter.key)
    }

    fun advance(script: Script): StoryProgress = if (place == null || script.stepAt(place) is Step.Battle) this else go(script.next(place), place.chapter)

    fun finishBattle(script: Script, ending: Ending): StoryProgress =
        if (place == null || script.stepAt(place) !is Step.Battle) this
        else copy(endings = endings + (place.scene to ending)).go(script.after(place, ending), place.chapter)

    /** What is said goes up to the next battle, and a battle is left behind. */
    fun skip(script: Script): StoryProgress = when {
        place == null -> this
        script.stepAt(place) is Step.Battle -> finishBattle(script, Ending.SKIPPED)
        else -> go(script.nextBattle(place), place.chapter)
    }

    private fun go(next: StoryPlace?, chapter: String) = copy(place = next, done = if (next == null) done + chapter else done)

    /** The bosses that the band has beaten, in the order of the story. One that was skipped was not. */
    fun beaten(script: Script): List<Boss> = script.scenes.values.filter { endings[it.id] == Ending.WON }
        .flatMap { (it.steps.lastOrNull() as? Step.Battle)?.rivals.orEmpty() }.mapNotNull { Boss.of(script.guests[it]?.figure) }.distinct()

    /** The bosses that were not beaten when they came, and wait for the band in the map. */
    fun waiting(script: Script): List<Encounter> = script.encounters.filter { endings[it.scene].let { ending -> ending == Ending.LOST || ending == Ending.SKIPPED } }

    /** One of them was beaten later. What was told because of it doesn't change. */
    fun avenge(scene: String): StoryProgress = if (scene in endings) copy(endings = endings + (scene to Ending.WON)) else this

    val doneText: String get() = done.joinToString(",")
    val endingsText: String get() = endings.entries.joinToString(",") { "${it.key}:${it.value}" }

    companion object {
        /** What can't be read is left out. */
        fun of(place: StoryPlace?, done: String, endings: String) = StoryProgress(
            place, done.split(',').filterTo(LinkedHashSet()) { it.isNotEmpty() },
            endings.split(',').mapNotNull { text -> Ending.entries.find { it.name == text.substringAfterLast(':') }?.let { text.substringBeforeLast(':') to it } }.toMap()
        )
    }
}
