package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.EditedLevel
import com.jehutyx.apps.trvehero.core.game.RhythmBackup
import com.jehutyx.apps.trvehero.core.game.RhythmName
import com.jehutyx.apps.trvehero.core.game.SavedCareer
import com.jehutyx.apps.trvehero.core.game.SavedGame
import com.jehutyx.apps.trvehero.core.game.SongHits
import com.jehutyx.apps.trvehero.core.game.SoundHit
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RhythmBackupTest {
    @get:Rule val folder = TemporaryFolder()

    private val name = RhythmName.of("0123456789abcdef0123456789abcdef.rhythm")!!
    private val hits = List(500) { SoundHit(it * 400, 0.5f, 0.3f, 0) }
    private val song = SongHits(215_000, hits, Drum.entries.associateWith { hits }, listOf(0, 400, 800), ByteArray(2_000) { it.toByte() })
    // More than 64 KB, with letters that are not English
    private val edited = EditedLevel("Años de Hielo", "Mörk", 215_000, "DRUMS", "HARD", List(9_000) { "${it * 20},1,0" }.joinToString(";"))

    private val game = SavedGame(
        mapOf("hold" to "TAP", "recent_songs" to "7,8", "beaten_bosses" to "KEKAS\nUBER"),
        listOf(
            SavedCareer(mapOf("id" to "1", "name" to "Años de Hielo", "image" to "123.png"), listOf(mapOf("bandId" to "1", "gig" to "GARAGE-0", "songs" to "7")), mapOf("bandId" to "1", "endings" to "a:WON")),
            SavedCareer(mapOf("id" to "4", "name" to "Otra"), emptyList(), null)
        ),
        listOf(mapOf("trackId" to "8", "level" to "HARD", "score" to "900")), listOf(mapOf("id" to "7", "title" to "Uno", "artist" to "A", "durationMs" to "1000"))
    )
    private val picture = ByteArray(300) { (it * 7).toByte() }

    private fun SongHits.bytes() = ByteArrayOutputStream().also(::write).toByteArray()

    private fun backup(content: ByteArray = song.bytes(), pictureName: String = "123.png"): ByteArray {
        val drawn = folder.root.resolve(pictureName).apply { writeBytes(picture) }
        val file = folder.root.resolve("$name").apply { writeBytes(content) }
        return ByteArrayOutputStream().also { RhythmBackup.write(it, listOf(file), listOf(edited), game, listOf(drawn)) }.toByteArray()
    }

    private class Found {
        val rhythms = ArrayList<Pair<RhythmName, SongHits?>>()
        val edited = ArrayList<EditedLevel>()

        var game: SavedGame? = null
        val pictures = HashMap<String, ByteArray>()

        fun read(bytes: ByteArray) = RhythmBackup.read(bytes.inputStream(), { name, hits -> rhythms += name to hits }, edited::add, { game = it }, pictures::put)
    }

    @Test
    fun allComesBackAsItWas() {
        val found = Found().apply { read(backup()) }
        assertEquals(listOf(edited), found.edited)
        assertEquals(name, found.rhythms.single().first)
        assertArrayEquals(song.bytes(), found.rhythms.single().second!!.bytes())
        assertEquals(game, found.game)
        assertArrayEquals(picture, found.pictures.getValue("123.png"))
    }

    @Test
    fun theOnesOfAnotherVersionAreToldApart() {
        val old = song.bytes().also { it[3] = (it[3] - 1).toByte() }
        assertTrue(SongHits.isCurrent(song.bytes().inputStream()))
        assertTrue(!SongHits.isCurrent(old.inputStream()))
        assertNull(Found().apply { read(backup(old)) }.rhythms.single().second)
    }

    @Test
    fun otherFilesAreNotTaken() {
        for (other in listOf(ByteArray(0), "just some text".toByteArray(), song.bytes())) assertThrows(IOException::class.java) { Found().read(other) }
        // A cut one gives nothing that is not whole
        val whole = backup()
        val found = Found()
        // In the middle of the rhythm, which is the last one
        val cut = String(whole, Charsets.ISO_8859_1).indexOf("$name") + 100
        assertThrows(IOException::class.java) { found.read(whole.copyOf(cut)) }
        assertTrue(found.rhythms.isEmpty())
        // And what was before is not lost
        assertEquals(game, found.game)
    }

    @Test
    fun aPictureGoesOnlyWhereTheyAre() {
        for (name in listOf("other.png", "1.txt")) assertTrue(Found().apply { read(backup(pictureName = name)) }.pictures.isEmpty())
    }

    @Test
    fun aSongIsKnownByItsSound() {
        fun nameOf(sound: ByteArray) = folder.newFile().apply { writeBytes(sound) }.inputStream().use { RhythmName.of(it.channel) }
        val sound = ByteArray(500_000) { (it * 31 / 7).toByte() }
        assertEquals(nameOf(sound), nameOf(sound.copyOf()))
        // Another one that takes the same, and with another title
        assertNotEquals(nameOf(sound), nameOf(sound.copyOf().also { it[250_000]++ }))
        assertEquals(nameOf(sound), nameOf(sound.copyOf().also { it[10]++ }))
        for (size in listOf(0, 100)) assertEquals(nameOf(ByteArray(size)), RhythmName.of("${nameOf(ByteArray(size))}"))
    }

    @Test
    fun onlyTheNamesOfTheGameAreRead() {
        assertEquals(name, RhythmName.of("$name"))
        for (other in listOf("../../$name", "rhythm123.tmp", "12.rhythm", "$name.zip", "")) assertNull(other, RhythmName.of(other))
    }
}
