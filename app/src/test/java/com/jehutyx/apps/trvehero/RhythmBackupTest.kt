package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.EditedLevel
import com.jehutyx.apps.trvehero.core.game.RhythmBackup
import com.jehutyx.apps.trvehero.core.game.RhythmName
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

    private fun SongHits.bytes() = ByteArrayOutputStream().also(::write).toByteArray()

    private fun backup(content: ByteArray = song.bytes()): ByteArray {
        val file = folder.root.resolve("$name").apply { writeBytes(content) }
        return ByteArrayOutputStream().also { RhythmBackup.write(it, listOf(file), listOf(edited)) }.toByteArray()
    }

    private class Found {
        val rhythms = ArrayList<Pair<RhythmName, SongHits?>>()
        val edited = ArrayList<EditedLevel>()

        fun read(bytes: ByteArray) = RhythmBackup.read(bytes.inputStream(), { name, hits -> rhythms += name to hits }, edited::add)
    }

    @Test
    fun allComesBackAsItWas() {
        val found = Found().apply { read(backup()) }
        assertEquals(listOf(edited), found.edited)
        assertEquals(name, found.rhythms.single().first)
        assertArrayEquals(song.bytes(), found.rhythms.single().second!!.bytes())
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
        assertThrows(IOException::class.java) { found.read(whole.copyOf(whole.size * 3 / 4)) }
        assertTrue(found.rhythms.isEmpty())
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
