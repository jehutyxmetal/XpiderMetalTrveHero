package com.jehutyx.apps.trvehero.core.battle

/** What is bought in the stores of the town, for those who look for trouble. It is of no use in a battle. */
enum class Good(val price: Int) {
    CIGARETTE(3), BEER(8), FOOD(6);

    companion object {
        /** Of each one. */
        const val MOST = 9

        /** To keep them in one line. */
        fun textOf(goods: Map<Good, Int>): String = goods.filterValues { it > 0 }.entries.joinToString(",") { "${it.key}:${it.value}" }

        /** What can't be read is left out. */
        fun of(text: String): Map<Good, Int> = text.split(',').mapNotNull { one ->
            entries.find { it.name == one.substringBefore(':') }?.let { good -> one.substringAfter(':').toIntOrNull()?.takeIf { it > 0 }?.let { good to it.coerceAtMost(MOST) } }
        }.toMap()
    }
}

/** What somebody takes to leave the band alone. */
sealed interface Deal {
    /** From what the band has won. */
    data class Pesos(val amount: Int) : Deal

    data class Gift(val good: Good) : Deal

    /** Somebody who likes the band will buy from him. It costs nothing, but there has to be somebody. */
    data object Client : Deal
}

/** What each one takes. Empty for those who only want to fight. */
val Foe.deals: List<Deal>
    get() = when (this) {
        Foe.GANGSTER, Foe.CHOLO -> listOf(Deal.Pesos(5), Deal.Gift(Good.CIGARETTE))
        Foe.DRUNK -> listOf(Deal.Gift(Good.BEER))
        Foe.MARIACHI, Foe.REGGAETONERO -> listOf(Deal.Pesos(1))
        Foe.DOG, Foe.CAT -> listOf(Deal.Gift(Good.FOOD))
        Foe.BUTCHER -> listOf(Deal.Client)
        Foe.HUACHICOLERO, Foe.HOODED, Foe.SCALPER, Foe.BOUNCER, Foe.COLLECTOR, Foe.COWBOY, Foe.CHARRO -> emptyList()
    }
