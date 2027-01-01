package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.library.FolderRules
import com.jehutyx.apps.trvehero.core.library.MusicFolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicFoldersTest {
    private val songs = listOf("sd/Music/Rock", "sd/Music/Rock", "sd/Music/Metal/Death", "sd/Download")

    @Test
    fun aFolderDoesAsTheNearestOneOverIt() {
        val rules = FolderRules().set("sd/Music", false).set("sd/Music/Metal", true)
        assertFalse(rules.isOn("sd/Music/Rock"))
        assertTrue(rules.isOn("sd/Music/Metal/Death"))
        // Its name only begins the same
        assertTrue(rules.isOn("sd/Music2"))
        assertTrue(rules.isOn("sd"))
    }

    @Test
    fun changingAFolderChangesAllThatIsInside() {
        val rules = FolderRules().set("sd/Music", false).set("sd/Music/Metal", true)
        assertEquals(FolderRules(), rules.set("sd/Music", true))
        assertFalse(rules.set("sd/Music", false).isOn("sd/Music/Metal"))
        assertEquals(FolderRules(), FolderRules().set("sd/Music", true))
    }

    @Test
    fun theRulesAreReadAsTheyWereKept() {
        val rules = FolderRules().set("sd/Música, +rara", false).set("sd/Música, +rara/-b", true)
        assertEquals(rules, FolderRules.of(rules.texts))
    }

    @Test
    fun theTreeCountsTheSongsAndSkipsWhatHasNone() {
        val tree = MusicFolder.tree(songs, FolderRules().set("sd/Music/Rock", false))
        assertEquals(listOf("Download", "Music"), tree.map { it.name })
        val music = tree[1]
        assertEquals(3 to 1, music.songs to music.used)
        assertEquals(listOf("Metal/Death", "Rock"), music.inside.map { it.name })
        assertEquals("sd/Music/Metal/Death", music.inside[0].path)
    }

    @Test
    fun theStoragesAreShownOnlyIfTheyAreNeeded() {
        assertEquals(listOf("card", "sd"), MusicFolder.tree(songs + "card/Music", FolderRules()).map { it.path })
        // A song in no folder
        val loose = MusicFolder.tree(songs + "sd", FolderRules())
        assertEquals(listOf("sd"), loose.map { it.path })
        assertEquals(5, loose[0].songs)
        assertEquals(emptyList<MusicFolder>(), MusicFolder.tree(emptyList(), FolderRules()))
    }
}
