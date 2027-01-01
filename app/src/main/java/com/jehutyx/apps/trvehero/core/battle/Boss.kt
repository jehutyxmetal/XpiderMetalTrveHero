package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Cast

/** What flies when a boss attacks. */
enum class Blast { SPARKS, SLASH, SOUND, FIRE, SMOKE, WATER, PAPERS, MONEY, LIGHT, LIGHTNING, WIND }

/**
 * The bosses of the story, in the order of their drawings. What they are called and what they say of them is in the texts.
 *
 * @property key what each one is called in the script
 * @property blasts what flies in each one of its final attacks
 */
enum class Boss(val key: String, vararg val blasts: Blast) {
    CHILAQUIL("chilaquil", Blast.SPARKS, Blast.SOUND, Blast.SLASH, Blast.WIND),
    MOTOSIMIO("motosimio", Blast.SOUND, Blast.SPARKS, Blast.FIRE, Blast.SMOKE),
    BRYAN("bryan", Blast.SLASH, Blast.SLASH, Blast.SMOKE, Blast.WIND),
    NOTAS("notas", Blast.SOUND, Blast.SPARKS, Blast.SOUND, Blast.WIND),
    KEKAS("kekas", Blast.SPARKS, Blast.FIRE, Blast.SMOKE, Blast.FIRE),
    VIENE_VIENE("vieneviene", Blast.SLASH, Blast.SPARKS, Blast.WATER, Blast.WIND),
    ANASOFI("anasofi", Blast.MONEY, Blast.WATER, Blast.SPARKS, Blast.MONEY),
    UBER("uber", Blast.SMOKE, Blast.SPARKS, Blast.SPARKS, Blast.SOUND),
    COBRON("cobron", Blast.PAPERS, Blast.SPARKS, Blast.SMOKE, Blast.MONEY),
    MADRE("madre", Blast.LIGHT, Blast.WATER, Blast.SOUND, Blast.LIGHT),
    ROMINA("romina", Blast.LIGHTNING, Blast.FIRE, Blast.LIGHT, Blast.WIND),
    IKER("iker", Blast.PAPERS, Blast.WATER, Blast.SMOKE, Blast.WIND),
    IZQUIERDA("izquierda", Blast.SPARKS, Blast.FIRE, Blast.SMOKE, Blast.PAPERS),
    MORENO("moreno", Blast.PAPERS, Blast.MONEY, Blast.LIGHTNING, Blast.SOUND);

    companion object {
        /** How many final attacks each one has. It uses them in turns. */
        const val ATTACKS = 4

        /** @param figure one of the Cast. Null for who is not a boss */
        fun of(figure: Int?): Boss? = figure?.let { entries.getOrNull(it - Cast.BOSSES) }
    }
}
