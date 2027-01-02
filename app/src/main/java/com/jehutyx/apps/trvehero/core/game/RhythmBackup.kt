package com.jehutyx.apps.trvehero.core.game

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * The name of the file with the rhythm of a song. The phone gives other ids to the songs when they are copied again, and
 * different songs can have the same title, size and length, so a song is known by its own sound.
 */
@JvmInline
value class RhythmName private constructor(private val name: String) {
    override fun toString() = name

    companion object {
        private val SHAPE = Regex("[0-9a-f]{32}\\.rhythm")
        private const val PIECE_BYTES = 128 * 1024

        /** Null if it is another file. */
        fun of(name: String): RhythmName? = if (SHAPE.matches(name)) RhythmName(name) else null

        /** Of the file of a song: its size and a piece of its middle, far from the title and the cover. */
        fun of(song: FileChannel): RhythmName {
            val size = song.size()
            val piece = ByteBuffer.allocate(PIECE_BYTES)
            song.position((size - PIECE_BYTES).coerceAtLeast(0L) / 2)
            while (piece.hasRemaining() && song.read(piece) >= 0) Unit
            piece.flip()
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(size.toString().toByteArray())
            digest.update(piece)
            return RhythmName(digest.digest().take(16).joinToString("") { "%02x".format(Locale.ROOT, it) } + ".rhythm")
        }
    }
}

/** The notes of a level that were changed by hand. The names are those of [Instrument] and [GameLevel]. */
data class EditedLevel(val title: String, val artist: String, val durationMs: Long, val instrument: String, val level: String, val notes: String)

/** All that the game keeps in one file, to be out of the phone: the rhythms, the notes changed by hand, the careers and the settings. */
object RhythmBackup {
    private const val MARK = "trve-hero"
    private const val EDITED = "edited"
    private const val GAME = "game"
    private const val PICTURES = "pictures/"
    private const val RHYTHMS = "rhythms/"
    private const val VERSION = 1

    /** Hours of music take less. More than this is not of the game. */
    private const val MOST_BYTES = 16 * 1024 * 1024

    /** What the game calls the pictures of the bands. */
    private val PICTURE = Regex("[0-9]{1,20}\\.png")

    /**
     * @param rhythms with a [RhythmName] each
     * @param pictures the ones of the bands
     */
    fun write(output: OutputStream, rhythms: List<File>, edited: List<EditedLevel>, game: SavedGame, pictures: List<File>) = ZipOutputStream(output.buffered()).run {
        fun entry(name: String, content: () -> Unit) {
            putNextEntry(ZipEntry(name))
            content()
            closeEntry()
        }
        entry(MARK) { DataOutputStream(this).writeInt(VERSION) }
        entry(EDITED) {
            val data = DataOutputStream(this)
            data.writeInt(edited.size)
            for (level in edited) {
                data.writeText(level.title)
                data.writeText(level.artist)
                data.writeLong(level.durationMs)
                data.writeText(level.instrument)
                data.writeText(level.level)
                data.writeText(level.notes)
            }
        }
        // What takes little goes first, and is there although the file is cut. The versions that don't know it pass it by
        entry(GAME) {
            val data = DataOutputStream(this)
            val tables = game.toTables()
            data.writeInt(tables.size)
            for ((name, rows) in tables) {
                data.writeText(name)
                data.writeInt(rows.size)
                for (row in rows) {
                    data.writeInt(row.size)
                    for ((column, value) in row) {
                        data.writeText(column)
                        data.writeText(value)
                    }
                }
            }
        }
        for (file in pictures) entry(PICTURES + file.name) { file.inputStream().use { it.copyTo(this) } }
        for (file in rhythms) entry(RHYTHMS + file.name) { file.inputStream().use { it.copyTo(this) } }
        finish()
        flush()
    }

    /**
     * Tells of each thing as it is read, once it is known to be whole.
     *
     * @param onRhythm null instead of the hits if they are of another version of the game, and have to be found again
     * @param onPicture with the name that its band knows
     * @throws IOException if it is not a backup, or from where it is damaged
     */
    fun read(input: InputStream, onRhythm: (RhythmName, SongHits?) -> Unit, onEdited: (EditedLevel) -> Unit, onGame: (SavedGame) -> Unit, onPicture: (String, ByteArray) -> Unit) {
        val zip = ZipInputStream(input.buffered())
        if (zip.nextEntry?.name != MARK || DataInputStream(zip).readInt() > VERSION) throw IOException("Not a backup")
        while (true) {
            val name = zip.nextEntry?.name ?: break
            val bytes = zip.readEntry()
            if (name == EDITED) readEdited(bytes).forEach(onEdited)
            else if (name == GAME) onGame(readGame(bytes))
            else if (name.startsWith(PICTURES)) name.removePrefix(PICTURES).let { if (PICTURE.matches(it)) onPicture(it, bytes) }
            else if (name.startsWith(RHYTHMS)) RhythmName.of(name.removePrefix(RHYTHMS))?.let { onRhythm(it, SongHits.read(ByteArrayInputStream(bytes))) }
        }
    }

    private fun readEdited(bytes: ByteArray): List<EditedLevel> = DataInputStream(ByteArrayInputStream(bytes)).run {
        val levels = ArrayList<EditedLevel>()
        repeat(readInt()) { levels += EditedLevel(readText(), readText(), readLong(), readText(), readText(), readText()) }
        levels
    }

    private fun readGame(bytes: ByteArray): SavedGame = DataInputStream(ByteArrayInputStream(bytes)).run {
        val tables = HashMap<String, List<Row>>()
        repeat(readInt()) {
            val name = readText()
            val rows = ArrayList<Row>()
            repeat(readInt()) {
                val row = HashMap<String, String>()
                repeat(readInt()) { row[readText()] = readText() }
                rows += row
            }
            tables[name] = rows
        }
        SavedGame.of(tables)
    }

    /** Whole, which also checks that it is not damaged. */
    private fun ZipInputStream.readEntry(): ByteArray {
        val bytes = ByteArrayOutputStream()
        val piece = ByteArray(16 * 1024)
        while (true) {
            val count = read(piece)
            if (count < 0) return bytes.toByteArray()
            bytes.write(piece, 0, count)
            if (bytes.size() > MOST_BYTES) throw IOException("Too big")
        }
    }

    /** writeUTF has no room for the notes of a long song. */
    private fun DataOutputStream.writeText(text: String) {
        val bytes = text.toByteArray()
        writeInt(bytes.size)
        write(bytes)
    }

    private fun DataInputStream.readText(): String {
        val size = readInt()
        if (size < 0 || size > available()) throw IOException("Damaged")
        return String(ByteArray(size).also(::readFully))
    }
}
