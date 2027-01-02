package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.core.battle.Stats
import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.story.Ending
import com.jehutyx.apps.trvehero.core.story.Script
import com.jehutyx.apps.trvehero.core.story.ScriptReader
import com.jehutyx.apps.trvehero.core.story.Speaker
import com.jehutyx.apps.trvehero.core.story.Step
import com.jehutyx.apps.trvehero.core.story.StoryPlace
import com.jehutyx.apps.trvehero.core.story.StoryProgress
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryTest {
    private val files = File("src/main/assets/story").listFiles { file -> file.extension == "txt" }!!.sortedBy { it.name }
    private val small = """
        capitulo: GARAGE-0 | empieza: uno
        capitulo: BAR-0 | empieza: dos
        personaje: vecino | nombre: Don Chuy | figura: 19
        rival: vecino | vida: 90 | ataque: 10 | velocidad: 8
        # Uno
        fondo: GARAGE-0
        LÍDER: Hola: somos {banda}
        vecino: ¡No!
        pelea: vecino | gana: dos | pierde: tres
        # dos
        fondo: BAR-0
        NARRADOR: Dos
        fin
        # tres
        fondo: GARAGE-0
        BATERISTA: Tres
        sigue: dos
    """.trimIndent()

    private fun problemsOf(text: String) = ScriptReader.read(text).problems

    @Test
    fun theScriptOfTheGameHasNoProblems() {
        assertTrue(files.size >= 2)
        for (file in files) assertEquals(file.name, emptyList<String>(), problemsOf(file.readText()))
    }

    @Test
    fun itIsTheSameStoryInAllTheLanguages() {
        val outlines = files.map { ScriptReader.read(it.readText()).script.outline }
        for (one in outlines) assertEquals(outlines.first(), one)
    }

    /** A whole career: each chapter is told, its battles end as asked, and its concert is played. */
    @Test
    fun everyWayOfTheGameGetsToTheLastConcert() {
        val script = ScriptReader.read(files.first().readText()).script
        val bosses = script.scenes.values.flatMap { it.steps }.filterIsInstance<Step.Battle>().flatMap { it.rivals }.mapNotNull { Boss.of(script.guests.getValue(it).figure) }
        assertEquals(Boss.entries.toSet(), bosses.toSet())
        assertEquals(Boss.entries.size, bosses.size)
        // Each boss brings its weakness, and every element is good against some
        for ((id, rival) in script.rivals) assertEquals(Boss.of(script.guests.getValue(id).figure)?.weakness, rival.weakness)
        assertEquals(Element.entries.toSet(), Boss.entries.map { it.weakness }.toSet())
        for (ending in Ending.entries) {
            var now = StoryProgress()
            val stars = HashMap<Gig, Int>()
            fun tell() {
                val chapter = now.due(script, stars)!!
                now = now.open(script, chapter)
                var steps = 0
                while (now.place != null && steps++ < 200) now = if (script.stepAt(now.place!!) is Step.Battle) now.finishBattle(script, ending) else now.advance(script)
                assertNull(now.place)
                assertTrue(chapter.key in now.done)
            }
            for (gig in Gig.all) {
                assertEquals(gig, now.due(script, stars)?.gig)
                tell()
                // One is enough: the next one waits until this is played
                assertNull("$gig", now.due(script, stars))
                assertNull("$gig", now.before(script, gig))
                stars[gig] = 3
            }
            assertTrue(now.due(script, stars)!!.isAfter)
            // It is not needed to play the last concert again
            assertNull(now.before(script, Gig.all.last()))
            tell()
            assertNull(now.due(script, stars))
            assertEquals(script.scenes.values.count { it.steps.last() is Step.Battle }, now.endings.size)
        }
    }

    @Test
    fun onlyTheBossesThatWereBeatenCanBeSummoned() {
        val script = ScriptReader.read(files.first().readText()).script
        fun sceneOf(who: String) = script.scenes.values.first { (it.steps.last() as? Step.Battle)?.rivals == listOf(who) }.id
        val lived = StoryProgress(endings = mapOf(sceneOf("vecino") to Ending.WON, sceneOf("kekas") to Ending.WON, sceneOf("iker") to Ending.LOST, sceneOf("bryan") to Ending.SKIPPED, sceneOf("chilaquil") to Ending.WON))
        assertEquals(setOf(Boss.KEKAS, Boss.CHILAQUIL), lived.beaten(script).toSet())
        assertEquals(emptyList<Boss>(), StoryProgress().beaten(script))
        // It is not lost when it is kept
        assertEquals(lived.beaten(script), StoryProgress.of(null, "", lived.endingsText).beaten(script))
        assertEquals(Boss.entries.toSet(), script.bosses.map { it.first }.toSet())
        assertEquals(Boss.entries.size, script.bosses.size)
        assertEquals(Boss.entries.toSet(), StoryProgress(endings = script.scenes.keys.associateWith { Ending.WON }).beaten(script).toSet())
    }

    @Test
    fun whatIsWrittenIsRead() {
        val reading = ScriptReader.read(small)
        assertEquals(emptyList<String>(), reading.problems)
        val script = reading.script
        // Only the first colon parts who speaks from what is said
        assertEquals(Step.Say(Speaker.Leader, "Hola: somos {banda}"), script.scenes.getValue("uno").steps.first())
        assertEquals(18, script.guests.getValue("vecino").figure)
        assertEquals(Rival("vecino", Stats(90, 10, 0, 8)), script.rivals.getValue("vecino"))
        assertEquals(listOf("vecino"), (script.scenes.getValue("uno").steps.last() as Step.Battle).rivals)
        assertEquals(Speaker.Player(Post.DRUMMER), (script.scenes.getValue("tres").steps.first() as Step.Say).who)
        assertEquals(Gig(Venue.BAR, 0), script.scenes.getValue("dos").place)
    }

    @Test
    fun theNamesGoWhereTheyAreWritten() {
        assertEquals("Hola, Xpider. {otro}", Script.fill("Hola, {Banda}. {otro}", mapOf("banda" to "Xpider")))
    }

    @Test
    fun whatIsWrongIsSaidWithItsLine() {
        fun assertWrong(before: String, after: String, line: Int, words: String) {
            val problems = problemsOf(small.replace(before, after))
            assertTrue("$words: $problems", problems.any { it.startsWith("Línea $line:") && words in it })
        }
        assertWrong("vecino: ¡No!", "vecina: ¡No!", 8, "quién es")
        assertWrong("{banda}", "{bnda}", 7, "{bnda}")
        assertWrong("pierde: tres", "pierde: cuatro", 9, "cuatro")
        assertWrong("pierde: tres", "pierde: dos", 14, "nada lleva")
        assertWrong(" | pierde: tres", "", 9, "necesita")
        assertWrong("sigue: dos", "sigue: tres", 14, "nunca llega")
        assertWrong("sigue: dos", "", 14, "no termina")
        assertWrong("fin", "fin\nNARRADOR: Más", 14, "ya terminó")
        assertWrong("figura: 19", "figura: 99", 3, "figura")
        assertWrong("fondo: BAR-0", "fondo: BAR-9", 11, "fondo")
        assertWrong("vida: 90", "vida: nada", 4, "vida")
        assertWrong("figura: 19", "figura: ${Cast.ALL + 1}", 3, "figura")
        assertWrong("rival: vecino", "rival: vecina", 9, "rival «vecino»")
        assertWrong("capitulo: BAR-0", "capitulo: LUNA-0", 2, "concierto")
    }

    @Test
    fun skippingStopsAtTheBattleAndThenGoesOnAsIfItWasWon() {
        val script = ScriptReader.read(small).script
        val begun = StoryProgress().open(script, script.chapters.first())
        val battle = begun.skip(script)
        assertEquals(StoryPlace("GARAGE-0", "uno", 2), battle.place)
        // What is said can't pass over a battle
        assertSame(battle, battle.advance(script))
        val after = battle.skip(script)
        assertEquals("dos", after.place!!.scene)
        assertEquals(Ending.SKIPPED, after.endings["uno"])
        assertNull(after.skip(script).place)
    }

    @Test
    fun aChapterWaitsForItsPlace() {
        val script = ScriptReader.read(small).script
        val first = StoryProgress(done = setOf("GARAGE-0"))
        val garage = List(3) { Gig(Venue.GARAGE, it) }
        // Its three concerts, and not the stars
        assertNull(first.due(script, garage.drop(1).associateWith { 5 }))
        assertEquals(Venue.BAR, first.due(script, garage.associateWith { 1 })!!.gig.venue)
        // Nothing is told before one of the street
        assertNull(StoryProgress().before(script, Gig.street.last()))
    }

    @Test
    fun theChaptersGoInOrderAndWithTheirConcerts() {
        val text = small.replace("capitulo: BAR-0 | empieza: dos", "capitulo: BAR-0 | empieza: dos\ncapitulo: GARAGE-0 | empieza: dos | cuando: después\ncapitulo: GARAGE-2 | empieza: dos")
        val reading = ScriptReader.read(text)
        assertEquals(emptyList<String>(), reading.problems)
        val script = reading.script
        assertEquals(listOf("GARAGE-0", "GARAGE-0-AFTER", "GARAGE-2", "BAR-0"), script.chapters.map { it.key })
        val (one, two, three) = List(3) { Gig(Venue.GARAGE, it) }
        fun due(done: Set<String>, vararg stars: Pair<Gig, Int>) = StoryProgress(done = done).due(script, mapOf(*stars))?.key
        assertEquals("GARAGE-0", due(emptySet(), one to 5))
        assertNull(due(setOf("GARAGE-0")))
        assertEquals("GARAGE-0-AFTER", due(setOf("GARAGE-0"), one to 1))
        val told = setOf("GARAGE-0", "GARAGE-0-AFTER")
        // The bar is open, but what comes first is not told yet
        assertNull(due(told, one to 5))
        assertEquals("GARAGE-2", due(told, one to 5, two to 1))
        assertEquals("GARAGE-2", due(told, three to 1))
        // Who goes ahead hears what was left, and only that
        assertNull(StoryProgress(done = told).before(script, two))
        assertEquals("GARAGE-2", StoryProgress(done = told).before(script, Gig(Venue.BAR, 1))?.key)
        assertNull(StoryProgress(done = setOf("GARAGE-0")).before(script, one))
        assertTrue(problemsOf(text.replace("después", "luego")).any { "cuando" in it })
        assertTrue(problemsOf(text.replace(" | cuando: después", "")).any { "ya hay un capítulo antes" in it })
    }

    @Test
    fun itGoesOnWhereItStoppedUnlessTheScriptChanged() {
        val script = ScriptReader.read(small).script
        val chapter = script.chapters.first()
        val kept = StoryProgress(StoryPlace("GARAGE-0", "tres", 0), setOf("X"), mapOf("uno" to Ending.LOST))
        val read = StoryProgress.of(kept.place, kept.doneText, kept.endingsText)
        assertEquals(kept, read)
        assertSame(read, read.open(script, chapter))
        for (gone in listOf(StoryPlace("GARAGE-0", "nada", 0), StoryPlace("GARAGE-0", "tres", 1), StoryPlace("BAR-0", "dos", 0)))
            assertEquals(StoryPlace("GARAGE-0", "uno", 0), kept.copy(place = gone).open(script, chapter).place)
        assertEquals(StoryProgress(), StoryProgress.of(null, "", "nada"))
        // Before 0.6.0 a battle could end with a friend
        assertEquals(mapOf("dos" to Ending.WON), StoryProgress.of(null, "", "uno:FRIENDS,dos:WON").endings)
    }

    @Test
    fun theOnesThatSpokeAreSeen() {
        val script = ScriptReader.read(small).script
        assertEquals(Speaker.Leader to null, script.figuresAt(StoryPlace("GARAGE-0", "uno", 0)))
        assertEquals(Speaker.Leader to Speaker.Other("vecino"), script.figuresAt(StoryPlace("GARAGE-0", "uno", 2)))
        assertEquals(null to null, script.figuresAt(StoryPlace("GARAGE-0", "dos", 0)))
    }
}
