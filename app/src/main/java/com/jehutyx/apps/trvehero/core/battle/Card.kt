package com.jehutyx.apps.trvehero.core.battle

import kotlin.math.floor

/** What the lady of the tarot can draw. @property life what part of it those who fell get back */
enum class Card(val life: Float) { MOON(0.2f), WHEEL(0.5f), STAR(0.8f), SUN(1f) }

/** The cards turn in a wheel until the player stops it. The one under the hand of the lady is the one that comes out. */
object Roulette {
    /** Twice each one, so that what is good and what is bad are never far. */
    val slots = listOf(Card.MOON, Card.STAR, Card.WHEEL, Card.SUN, Card.MOON, Card.SUN, Card.WHEEL, Card.STAR)

    /** How long each card is under the hand: too short to choose it calmly. */
    const val EACH_MS = 65f

    /** Which one is under the hand after it has turned for a time. */
    fun slotAt(ms: Float): Int = floor(ms.coerceAtLeast(0f) / EACH_MS).toInt() % slots.size
}
