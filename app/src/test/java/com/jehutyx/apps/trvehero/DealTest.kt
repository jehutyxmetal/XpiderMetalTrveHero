package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.battle.Deal
import com.jehutyx.apps.trvehero.core.battle.Foe
import com.jehutyx.apps.trvehero.core.battle.Good
import com.jehutyx.apps.trvehero.core.battle.deals
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.map.Walk
import com.jehutyx.apps.trvehero.core.map.World
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DealTest {
    private val band = Band("Los Tratos", Logo.samples.first(), BandColor.RED)

    @Test
    fun whatIsGivenIsSpent() {
        val rich = band.copy(money = 20)
        assertEquals(15L, rich.give(Deal.Pesos(5)).money)
        val ready = rich.buy(Good.CIGARETTE)
        assertEquals(17L to 1, ready.money to ready.goods[Good.CIGARETTE])
        val after = ready.give(Deal.Gift(Good.CIGARETTE))
        assertEquals(17L to emptyMap<Good, Int>(), after.money to after.goods)
        // What it doesn't have can't be given, nor what it can't pay bought
        assertEquals(band, band.give(Deal.Pesos(1)))
        assertEquals(after, after.give(Deal.Gift(Good.CIGARETTE)))
        assertEquals(band, band.buy(Good.BEER))
        assertEquals(Good.MOST, (1..20).fold(band.copy(money = 900)) { now, _ -> now.buy(Good.FOOD) }.goods[Good.FOOD])
        assertFalse(band.canGive(Deal.Client))
        assertEquals(3L, band.copy(fans = 3).also { assertTrue(it.canGive(Deal.Client)) }.give(Deal.Client).fans)
    }

    @Test
    fun theGoodsAreKept() {
        val goods = mapOf(Good.BEER to 2, Good.FOOD to 1)
        assertEquals(goods, Good.of(Good.textOf(goods)))
        assertEquals(emptyMap<Good, Int>(), Good.of("") + Good.of("WINE:3,BEER:x"))
    }

    @Test
    fun eachKindWantsItsOwn() {
        assertEquals(listOf(Deal.Pesos(5), Deal.Gift(Good.CIGARETTE)), Foe.GANGSTER.deals)
        assertEquals(listOf(Deal.Gift(Good.BEER)), Foe.DRUNK.deals)
        assertEquals(listOf(Deal.Pesos(1)), Foe.MARIACHI.deals)
        assertEquals(listOf(Deal.Client), Foe.BUTCHER.deals)
        for (foe in Foe.entries) if (foe.figure in Cast.PEOPLE until Cast.HERO) assertEquals(listOf(Deal.Gift(Good.FOOD)), foe.deals)
        assertTrue(Foe.BOUNCER.deals.isEmpty())
        assertEquals(Foe.entries.size, Foe.entries.distinctBy { it.figure }.size)
    }

    @Test
    fun eachQuarterHasAStore() {
        assertEquals(Venue.entries.toSet(), World.stores.keys)
        for ((venue, store) in World.stores) {
            val walk = Walk(World.doorOf(venue), Venue.entries.size, hasFoes = false, Random(3))
            walk.goTo(store)
            repeat(1_500) { walk.pass(16f) }
            assertTrue("$venue", walk.isAtStore && !walk.isAtStand)
        }
    }
}
