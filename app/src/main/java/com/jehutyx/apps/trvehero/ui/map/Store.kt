package com.jehutyx.apps.trvehero.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SportsMma
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Deal
import com.jehutyx.apps.trvehero.core.battle.Foe
import com.jehutyx.apps.trvehero.core.battle.Good
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Sheet
import com.jehutyx.apps.trvehero.ui.components.SmallButton
import com.jehutyx.apps.trvehero.ui.components.Tag
import com.jehutyx.apps.trvehero.ui.components.neonCard
import com.jehutyx.apps.trvehero.ui.components.neonPanel
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.ui.theme.Neon

/** What is sold in the town, for those who look for trouble. */
@Composable
internal fun StoreSheet(band: Band, onBuy: (Good) -> Unit, onDismiss: () -> Unit) = Sheet(stringResource(R.string.store), Neon.Crimson, onDismiss) {
    val names = stringArrayResource(R.array.good_names)
    val uses = stringArrayResource(R.array.good_uses)
    Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(24.dp), Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Hint(stringResource(R.string.store_how), Modifier.weight(1f))
            Tag(stringResource(R.string.career_money, band.money.withThousands()), Neon.Green)
        }
        for (good in Good.entries) Row(Modifier.fillMaxWidth().neonPanel(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            GoodIcon(good, Modifier.size(40.dp))
            Column(Modifier.weight(1f)) {
                Text(names[good.ordinal])
                Hint(uses[good.ordinal])
                Text(stringResource(R.string.store_have, band.goods[good] ?: 0, Good.MOST), color = Neon.Turquoise, style = MaterialTheme.typography.labelLarge)
            }
            SmallButton(stringResource(R.string.career_money, good.price.toString()), color = Neon.Solar, isEnabled = band.canBuy(good)) { onBuy(good) }
        }
    }
}

/** Somebody has come, and would leave for something that the band has. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DealCard(foe: Foe, band: Band, deals: List<Deal>, onGive: (Deal) -> Unit, onFight: () -> Unit) = Column(Modifier.widthIn(max = 480.dp).neonCard(), Arrangement.spacedBy(10.dp)) {
    val given = stringArrayResource(R.array.good_given)
    Text(stringResource(R.string.deal_who, stringArrayResource(R.array.foe_names)[foe.ordinal]), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, Neon.Marigold, style = MaterialTheme.typography.titleMedium)
    Hint(stringResource(if (Deal.Client in deals) R.string.deal_why_client else R.string.deal_why))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (deal in deals) SmallButton(when (deal) {
            is Deal.Pesos -> stringResource(R.string.deal_pesos, deal.amount)
            is Deal.Gift -> stringResource(R.string.deal_gift, given[deal.good.ordinal], band.goods[deal.good] ?: 0)
            Deal.Client -> stringResource(R.string.deal_client)
        }, color = Neon.Green) { onGive(deal) }
        SmallButton(stringResource(R.string.deal_fight), color = Neon.Crimson, icon = Icons.Outlined.SportsMma, onClick = onFight)
    }
}

/** In dots, as all that is in the map. */
@Composable
private fun GoodIcon(good: Good, modifier: Modifier) = Canvas(modifier) {
    val dot = size.minDimension / 16
    fun box(x: Int, y: Int, wide: Int, tall: Int, color: Color) = drawRect(color, Offset(x * dot, y * dot), Size(wide * dot, tall * dot))
    when (good) {
        Good.CIGARETTE -> {
            box(1, 9, 14, 4, Neon.Obsidian)
            box(2, 10, 3, 2, Neon.Marigold)
            box(5, 10, 8, 2, Color.White)
            box(13, 10, 1, 2, Neon.Crimson)
            for (puff in 0 until 4) box(13 - puff % 2, 7 - puff * 2, 1, 2, Color(0xFFB9B2C4))
        }
        Good.BEER -> {
            box(4, 2, 8, 13, Neon.Obsidian)
            box(5, 3, 6, 11, Neon.Solar)
            box(5, 3, 6, 1, Color(0xFFD9D2C3))
            box(5, 6, 6, 4, Neon.Crimson)
            box(7, 7, 2, 2, Color.White)
            box(5, 13, 6, 1, Color(0xFFD9D2C3))
        }
        Good.FOOD -> {
            box(3, 2, 10, 13, Neon.Obsidian)
            box(4, 3, 8, 11, Neon.Green)
            box(4, 3, 8, 2, Color.White)
            // A bone
            box(6, 8, 4, 2, Color.White)
            for (x in listOf(5, 10)) for (y in listOf(7, 10)) box(x, y, 1, 1, Color.White)
        }
    }
}
