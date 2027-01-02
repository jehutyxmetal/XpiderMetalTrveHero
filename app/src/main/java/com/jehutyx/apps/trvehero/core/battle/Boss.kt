package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Element

/** What flies in an attack, of a boss or with magic. @property element null for what only hits */
enum class Blast(val element: Element? = null) {
    SPARKS, SLASH, SOUND(Element.AIR), FIRE(Element.FIRE), SMOKE(Element.AIR), WATER(Element.WATER), PAPERS, MONEY, LIGHT(Element.SACRED), LIGHTNING(Element.SACRED), WIND(Element.AIR), STONES(Element.EARTH)
}

/**
 * The bosses of the story, in the order of their drawings. What they are called and what they say of them is in the texts.
 *
 * @property key what each one is called in the script
 * @property weakness the element that hurts it the most, for how it is
 * @property blasts what flies in each one of its final attacks
 */
enum class Boss(val key: String, val weakness: Element, vararg val blasts: Blast) {
    CHILAQUIL("chilaquil", Element.WATER, Blast.SPARKS, Blast.SOUND, Blast.SLASH, Blast.WIND),
    MOTOSIMIO("motosimio", Element.EARTH, Blast.SOUND, Blast.SPARKS, Blast.FIRE, Blast.SMOKE),
    BRYAN("bryan", Element.SACRED, Blast.SLASH, Blast.SLASH, Blast.SMOKE, Blast.WIND),
    NOTAS("notas", Element.AIR, Blast.SOUND, Blast.SPARKS, Blast.SOUND, Blast.WIND),
    KEKAS("kekas", Element.WATER, Blast.SPARKS, Blast.FIRE, Blast.SMOKE, Blast.FIRE),
    VIENE_VIENE("vieneviene", Element.AIR, Blast.SLASH, Blast.SPARKS, Blast.WATER, Blast.WIND),
    ANASOFI("anasofi", Element.EARTH, Blast.MONEY, Blast.WATER, Blast.SPARKS, Blast.MONEY),
    UBER("uber", Element.WATER, Blast.SMOKE, Blast.SPARKS, Blast.SPARKS, Blast.SOUND),
    COBRON("cobron", Element.FIRE, Blast.PAPERS, Blast.SPARKS, Blast.SMOKE, Blast.MONEY),
    MADRE("madre", Element.FIRE, Blast.LIGHT, Blast.WATER, Blast.SOUND, Blast.LIGHT),
    ROMINA("romina", Element.EARTH, Blast.LIGHTNING, Blast.FIRE, Blast.LIGHT, Blast.WIND),
    IKER("iker", Element.FIRE, Blast.PAPERS, Blast.WATER, Blast.SMOKE, Blast.WIND),
    IZQUIERDA("izquierda", Element.SACRED, Blast.SPARKS, Blast.FIRE, Blast.SMOKE, Blast.PAPERS),
    MORENO("moreno", Element.AIR, Blast.PAPERS, Blast.MONEY, Blast.LIGHTNING, Blast.SOUND);

    companion object {
        /** How many final attacks each one has. It uses them in turns. */
        const val ATTACKS = 4

        /** @param figure one of the Cast. Null for who is not a boss */
        fun of(figure: Int?): Boss? = figure?.let { entries.getOrNull(it - Cast.BOSSES) }
    }
}
