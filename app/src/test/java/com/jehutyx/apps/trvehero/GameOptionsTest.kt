package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.GameSound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameOptionsTest {
    private fun heard(options: GameOptions) = GameSound.entries.filter(options::hears).toSet()

    @Test
    fun allSoundsAreHeardAtFirst() {
        assertEquals(GameSound.entries.toSet(), heard(GameOptions()))
        assertTrue(GameOptions().dipsSong)
    }

    @Test
    fun oneSwitchTurnsOffAllOfThem() {
        val options = GameOptions(hasSounds = false)
        assertEquals(emptySet<GameSound>(), heard(options))
        assertFalse(options.dipsSong || options.vibratesSong)
    }

    @Test
    fun eachKindHasItsOwn() {
        val all = GameSound.entries.toSet()
        assertEquals(all - setOf(GameSound.COUNT, GameSound.GO), heard(GameOptions(counts = false)))
        assertEquals(all - setOf(GameSound.BOO, GameSound.CHEER), heard(GameOptions(crowdSounds = false)))
        assertEquals(all - GameSound.CROW, heard(GameOptions(crows = false)))
        // It doesn't crow if it doesn't come out
        assertEquals(all - GameSound.CROW, heard(GameOptions(hasRooster = false)))
        assertFalse(GameOptions(dips = false).dipsSong)
        assertFalse(GameOptions(vibrates = false).vibratesSong)
    }
}
